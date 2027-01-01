package com.example.vr

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import com.example.ui.theme.IceCyan
import com.example.ui.theme.KeyBlackEdge
import com.example.ui.theme.KeyGreen
import com.example.ui.theme.KeyGreenGlow
import com.example.ui.theme.KeyPink
import com.example.ui.theme.KeyPinkGlow
import com.example.ui.theme.MetaBlue
import com.example.ui.theme.PlatformEdge
import com.example.ui.theme.PlatformGrid
import com.example.ui.theme.PlatformGridAccent
import com.example.ui.theme.PlatformTop
import com.example.ui.theme.PlatformUnderside
import com.example.ui.theme.SkyHorizon
import com.example.ui.theme.SkyMid
import com.example.ui.theme.SkyZenith
import com.example.ui.theme.VoidLower
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

data class ClickRipple(
    val x: Float,
    val z: Float,
    val progress: Float // 0..1
)

data class VrSceneRenderState(
    val playerX: Float,
    val playerZ: Float,
    val eyeHeight: Float,
    val cameraYawDeg: Float,
    val cameraPitchDeg: Float,
    val cameraRollDeg: Float,
    val rayYawDeg: Float,
    val rayPitchDeg: Float,
    val stereoMode: Boolean,
    val ipdSeparation: Float,
    val showGrid: Boolean,
    val showEdgeGlow: Boolean,
    val isWalkingPink: Boolean,
    val isTrackingBlack: Boolean,
    val isGreenPressed: Boolean,
    val isMenuOpen: Boolean,
    val isKeychainLocked: Boolean,
    val hitPoint: Vec3?,
    val ripples: List<ClickRipple>,
    val platformRadius: Float = 9.0f
)

@Composable
fun VrWorldCanvas(
    state: VrSceneRenderState,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        if (state.stereoMode) {
            val halfW = size.width * 0.5f
            val halfIpd = state.ipdSeparation * 0.5f
            // Left Eye
            clipRect(0f, 0f, halfW, size.height) {
                renderEyeViewport(
                    state = state,
                    left = 0f,
                    top = 0f,
                    width = halfW,
                    height = size.height,
                    eyeOffsetX = -halfIpd,
                    isStereo = true
                )
            }
            // Right Eye
            clipRect(halfW, 0f, size.width, size.height) {
                renderEyeViewport(
                    state = state,
                    left = halfW,
                    top = 0f,
                    width = halfW,
                    height = size.height,
                    eyeOffsetX = halfIpd,
                    isStereo = true
                )
            }
            // Cardboard center divider & subtle optical rim
            drawLine(
                color = Color(0xFF0F172A).copy(alpha = 0.72f),
                start = Offset(halfW, 0f),
                end = Offset(halfW, size.height),
                strokeWidth = 4f
            )
            drawStereoLensMask(0f, halfW, size.height)
            drawStereoLensMask(halfW, halfW, size.height)
        } else {
            renderEyeViewport(
                state = state,
                left = 0f,
                top = 0f,
                width = size.width,
                height = size.height,
                eyeOffsetX = 0f,
                isStereo = false
            )
        }
    }
}

private fun DrawScope.drawStereoLensMask(left: Float, width: Float, height: Float) {
    val cx = left + width * 0.5f
    val cy = height * 0.5f
    val radius = min(width, height) * 0.62f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.Transparent, Color.Transparent, Color(0x550B1120)),
            center = Offset(cx, cy),
            radius = radius * 1.15f
        ),
        radius = radius * 1.3f,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.25f),
        radius = 4f,
        center = Offset(cx, cy)
    )
}

private fun DrawScope.renderEyeViewport(
    state: VrSceneRenderState,
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    eyeOffsetX: Float,
    isStereo: Boolean
) {
    val eyePos = Vec3(state.playerX, state.eyeHeight, state.playerZ)
    val fov = if (isStereo) 74f else 64f
    val cam = VrMath.buildCameraBasis(
        eyePos = eyePos,
        yawDeg = state.cameraYawDeg,
        pitchDeg = state.cameraPitchDeg,
        rollDeg = state.cameraRollDeg,
        viewportLeft = left,
        viewportTop = top,
        viewportWidth = width,
        viewportHeight = height,
        fovVerticalDeg = fov,
        eyeOffsetX = eyeOffsetX
    )

    // 1. Sky gradient shifted with pitch angle for Horizon Light Minimalism void
    val horizonY = (top + height * 0.5f + state.cameraPitchDeg * (height * 0.0115f))
        .coerceIn(top - height * 0.5f, top + height * 1.5f)
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(SkyZenith, SkyMid, SkyHorizon, VoidLower),
            startY = top,
            endY = top + height
        ),
        topLeft = Offset(left, top),
        size = androidx.compose.ui.geometry.Size(width, height)
    )

    // Soft atmospheric solar glow in distance
    val glowPos = cam.projectWorld(Vec3(0f, 9f, -40f))
    if (glowPos != null) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.85f), Color.Transparent),
                center = glowPos,
                radius = width * 0.55f
            ),
            radius = width * 0.55f,
            center = glowPos
        )
    }

    // Subtle distant horizon line
    drawLine(
        brush = Brush.horizontalGradient(
            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.7f), Color.Transparent),
            startX = left,
            endX = left + width
        ),
        start = Offset(left, horizonY),
        end = Offset(left + width, horizonY),
        strokeWidth = 2f
    )

    // 2. Empty Architectural Platform (octagonal/circular slab floating in bright space)
    val radius = state.platformRadius
    val thickness = 0.42f
    val segments = 32

    // Soft underside shadow ring floating below the platform
    val shadowPts = mutableListOf<Offset>()
    for (i in 0 until segments) {
        val a = (i.toFloat() / segments) * (2f * PI.toFloat())
        val p = cam.projectWorld(Vec3(cos(a) * (radius + 0.9f), -thickness - 1.15f, sin(a) * (radius + 0.9f)))
        if (p != null) shadowPts.add(p)
    }
    if (shadowPts.size >= 3) {
        val path = Path().apply {
            moveTo(shadowPts[0].x, shadowPts[0].y)
            for (i in 1 until shadowPts.size) lineTo(shadowPts[i].x, shadowPts[i].y)
            close()
        }
        drawPath(path, color = Color(0xFF94A3B8).copy(alpha = 0.14f))
    }

    // Platform side thickness skirt (draw back-to-front quads)
    for (i in 0 until segments) {
        val a0 = (i.toFloat() / segments) * (2f * PI.toFloat())
        val a1 = ((i + 1).toFloat() / segments) * (2f * PI.toFloat())
        val p0Top = Vec3(cos(a0) * radius, 0f, sin(a0) * radius)
        val p1Top = Vec3(cos(a1) * radius, 0f, sin(a1) * radius)
        val p0Bot = Vec3(p0Top.x, -thickness, p0Top.z)
        val p1Bot = Vec3(p1Top.x, -thickness, p1Top.z)

        val s0t = cam.projectWorld(p0Top)
        val s1t = cam.projectWorld(p1Top)
        val s0b = cam.projectWorld(p0Bot)
        val s1b = cam.projectWorld(p1Bot)
        if (s0t != null && s1t != null && s0b != null && s1b != null) {
            val sidePath = Path().apply {
                moveTo(s0t.x, s0t.y)
                lineTo(s1t.x, s1t.y)
                lineTo(s1b.x, s1b.y)
                lineTo(s0b.x, s0b.y)
                close()
            }
            val shade = if (i % 2 == 0) PlatformEdge else PlatformUnderside.copy(alpha = 0.68f)
            drawPath(sidePath, color = shade)
        }
    }

    // Platform top white slab polygon
    val topScreenPts = buildProjectedRing(cam, radius, 0f, 48)
    if (topScreenPts.size >= 3) {
        val topPath = Path().apply {
            moveTo(topScreenPts[0].x, topScreenPts[0].y)
            for (i in 1 until topScreenPts.size) lineTo(topScreenPts[i].x, topScreenPts[i].y)
            close()
        }
        drawPath(
            path = topPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFF6F9FD), PlatformTop),
                startY = horizonY,
                endY = top + height
            )
        )
    }

    // 3. Minimalist Horizon grid lines clipped inside circular platform
    if (state.showGrid) {
        val step = 1.5f
        val maxLine = (radius - 0.1f)
        var coord = -9f
        while (coord <= 9.01f) {
            val spanSq = maxLine * maxLine - coord * coord
            if (spanSq > 0.1f) {
                val span = kotlin.math.sqrt(spanSq)
                val isAxis = kotlin.math.abs(coord) < 0.05f
                val gridColor = if (isAxis) {
                    PlatformGridAccent.copy(alpha = 0.55f)
                } else {
                    PlatformGrid.copy(alpha = 0.42f)
                }
                val strokeW = if (isAxis) 2.2f else 1.4f

                cam.projectLineClipped(Vec3(coord, 0.005f, -span), Vec3(coord, 0.005f, span))?.let { (a, b) ->
                    drawLine(gridColor, a, b, strokeWidth = strokeW)
                }
                cam.projectLineClipped(Vec3(-span, 0.005f, coord), Vec3(span, 0.005f, coord))?.let { (a, b) ->
                    drawLine(gridColor, a, b, strokeWidth = strokeW)
                }
            }
            coord += step
        }

        // Subtle inner concentric rings for architectural scale
        drawWorldRing(cam, 3.0f, 0.008f, PlatformGridAccent.copy(alpha = 0.28f), 1.6f)
        drawWorldRing(cam, 6.0f, 0.008f, PlatformGrid.copy(alpha = 0.30f), 1.5f)
    }

    // 4. Platform perimeter bevel & optional luminous accent glow
    val rimColor = when {
        state.isTrackingBlack -> IceCyan.copy(alpha = 0.92f)
        state.isWalkingPink -> KeyPink.copy(alpha = 0.85f)
        state.showEdgeGlow -> MetaBlue.copy(alpha = 0.60f)
        else -> PlatformGridAccent.copy(alpha = 0.6f)
    }
    drawWorldRing(cam, radius, 0.015f, rimColor, if (state.showEdgeGlow) 4.2f else 2.4f)
    if (state.showEdgeGlow) {
        drawWorldRing(cam, radius - 0.14f, 0.014f, rimColor.copy(alpha = 0.22f), 8f)
    }

    // 5. Distant floating Horizon guide rings (gives rich spatial depth without cluttering platform)
    drawWorldRing(cam, 22f, -3.2f, Color.White.copy(alpha = 0.32f), 2f, segments = 48)
    drawWorldRing(cam, 30f, -5.5f, IceCyan.copy(alpha = 0.16f), 1.8f, segments = 48)

    // Small cardinal reference beacons right on the outer edge so player feels smooth rotation
    val beaconAngles = listOf(0f, 90f, 180f, 270f)
    beaconAngles.forEachIndexed { idx, deg ->
        val rad = VrMath.degToRad(deg)
        val bx = sin(rad) * (radius - 0.25f)
        val bz = -cos(rad) * (radius - 0.25f)
        val pBase = Vec3(bx, 0.02f, bz)
        val pTip = Vec3(bx, if (idx == 0) 0.55f else 0.32f, bz)
        cam.projectLineClipped(pBase, pTip)?.let { (a, b) ->
            drawLine(
                color = if (idx == 0) MetaBlue.copy(alpha = 0.85f) else PlatformGridAccent.copy(alpha = 0.55f),
                start = a,
                end = b,
                strokeWidth = if (idx == 0) 5f else 3.2f,
                cap = StrokeCap.Round
            )
        }
    }

    // 6. Expanding click ripples on platform floor
    for (ripple in state.ripples) {
        val r = 0.15f + ripple.progress * 1.45f
        val alpha = (1f - ripple.progress).coerceIn(0f, 1f) * 0.75f
        drawWorldRingAt(
            cam = cam,
            centerX = ripple.x,
            centerZ = ripple.z,
            radius = r,
            y = 0.025f,
            color = KeyGreen.copy(alpha = alpha),
            strokeWidth = (1f - ripple.progress) * 6f + 1.5f,
            segments = 28
        )
    }

    // 7. Subtle holographic anchor ring for open Meta Quest 3S menu (in stereo mode)
    if (state.isMenuOpen && isStereo) {
        val menuCenter = eyePos + cam.forward * 2.8f + Vec3(0f, -0.05f, 0f)
        val menuRight = cam.right
        val menuUp = cam.up
        val hw = 0.92f
        val hh = 0.54f
        val tl = cam.projectWorld(menuCenter - menuRight * hw + menuUp * hh)
        val tr = cam.projectWorld(menuCenter + menuRight * hw + menuUp * hh)
        val br = cam.projectWorld(menuCenter + menuRight * hw - menuUp * hh)
        val bl = cam.projectWorld(menuCenter - menuRight * hw - menuUp * hh)
        if (tl != null && tr != null && br != null && bl != null) {
            val frame = Path().apply {
                moveTo(tl.x, tl.y); lineTo(tr.x, tr.y); lineTo(br.x, br.y); lineTo(bl.x, bl.y); close()
            }
            drawPath(frame, color = Color(0xCC141923))
            drawPath(frame, color = IceCyan.copy(alpha = 0.75f), style = Stroke(width = 3f))
        }
    }

    // 8. 3D Keychain Laser Pointer Ray (driven by Green keycap)
    val handOffset = cam.right * 0.28f + cam.up * (-0.34f) + cam.forward * 0.48f
    val rayOrigin = eyePos + handOffset
    val rayDir = VrMath.directionFromAngles(state.rayYawDeg, state.rayPitchDeg)
    val rayEnd = state.hitPoint ?: (rayOrigin + rayDir * 7.5f)

    val rayColor = when {
        state.isGreenPressed -> KeyGreenGlow
        state.isWalkingPink -> KeyPink
        state.isTrackingBlack -> IceCyan
        state.isKeychainLocked -> KeyGreen
        else -> KeyGreen.copy(alpha = 0.65f)
    }

    // Tracking aura ring around keychain emitter when holding Black key
    cam.projectWorld(rayOrigin)?.let { originScreen ->
        if (state.isTrackingBlack) {
            drawCircle(
                color = IceCyan.copy(alpha = 0.30f),
                radius = 30f,
                center = originScreen,
                style = Stroke(width = 3.5f)
            )
            drawCircle(
                color = KeyBlackEdge.copy(alpha = 0.8f),
                radius = 16f,
                center = originScreen
            )
        }
        drawCircle(
            color = rayColor,
            radius = if (state.isGreenPressed) 13f else 9f,
            center = originScreen
        )
    }

    cam.projectLineClipped(rayOrigin, rayEnd)?.let { (a, b) ->
        // Soft outer laser glow
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(rayColor.copy(alpha = 0.38f), rayColor.copy(alpha = 0.08f)),
                start = a,
                end = b
            ),
            start = a,
            end = b,
            strokeWidth = if (state.isGreenPressed) 14f else 9f,
            cap = StrokeCap.Round
        )
        // Sharp inner laser core
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.92f), rayColor),
                start = a,
                end = b
            ),
            start = a,
            end = b,
            strokeWidth = if (state.isGreenPressed) 4.8f else 3f,
            cap = StrokeCap.Round
        )
    }

    // 9. Floor / Surface Hit Reticle Ring
    val hit = state.hitPoint
    if (hit != null && hypot(hit.x, hit.z) <= radius + 0.5f) {
        val reticleColor = when {
            state.isGreenPressed -> KeyGreen
            state.isWalkingPink -> KeyPinkGlow
            else -> KeyGreen
        }
        val baseR = if (state.isGreenPressed) 0.24f else 0.16f
        drawWorldRingAt(cam, hit.x, hit.z, baseR, 0.025f, reticleColor.copy(alpha = 0.95f), 4f, 20)
        drawWorldRingAt(cam, hit.x, hit.z, baseR * 1.9f, 0.022f, reticleColor.copy(alpha = 0.32f), 2f, 20)
        cam.projectWorld(hit + Vec3(0f, 0.03f, 0f))?.let { p ->
            drawCircle(color = Color.White, radius = 4.5f, center = p)
        }
    }
}

private fun buildProjectedRing(cam: CameraBasis, radius: Float, y: Float, segments: Int): List<Offset> {
    val result = ArrayList<Offset>(segments)
    for (i in 0 until segments) {
        val a = (i.toFloat() / segments) * (2f * PI.toFloat())
        val p = cam.projectWorld(Vec3(cos(a) * radius, y, sin(a) * radius))
        if (p != null) result.add(p)
    }
    return result
}

private fun DrawScope.drawWorldRing(
    cam: CameraBasis,
    radius: Float,
    y: Float,
    color: Color,
    strokeWidth: Float,
    segments: Int = 48
) {
    drawWorldRingAt(cam, 0f, 0f, radius, y, color, strokeWidth, segments)
}

private fun DrawScope.drawWorldRingAt(
    cam: CameraBasis,
    centerX: Float,
    centerZ: Float,
    radius: Float,
    y: Float,
    color: Color,
    strokeWidth: Float,
    segments: Int
) {
    for (i in 0 until segments) {
        val a0 = (i.toFloat() / segments) * (2f * PI.toFloat())
        val a1 = ((i + 1).toFloat() / segments) * (2f * PI.toFloat())
        val p0 = Vec3(centerX + cos(a0) * radius, y, centerZ + sin(a0) * radius)
        val p1 = Vec3(centerX + cos(a1) * radius, y, centerZ + sin(a1) * radius)
        cam.projectLineClipped(p0, p1)?.let { (s0, s1) ->
            drawLine(color = color, start = s0, end = s1, strokeWidth = strokeWidth, cap = StrokeCap.Round)
        }
    }
}
