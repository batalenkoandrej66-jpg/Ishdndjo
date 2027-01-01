package com.example.tracking

import android.os.SystemClock
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Real-time axis-based HSV optical tracker for a 4-key transparent mechanical keychain
 * ordered: White (clear) - Black (smoke) - Pink (red) - Green.
 *
 * Uses zero-allocation grid sampling over YUV_420_888 frames, solves the 1D keychain axis
 * from Green + Pink centroids, predicts Black and White ROI boxes along that axis, and
 * detects button presses by sharp finger occlusion drops relative to an adaptive EMA baseline.
 */
class KeychainAnalyzer(
    private val onResult: (KeychainTrackingState) -> Unit
) : ImageAnalysis.Analyzer {

    @Volatile
    var greenTarget: HsvTarget = DEFAULT_GREEN_TARGET

    @Volatile
    var pinkTarget: HsvTarget = DEFAULT_PINK_TARGET

    @Volatile
    var occlusionSensitivity: Float = 0.55f

    private val gridW = 80
    private val gridH = 60
    private val gridSize = gridW * gridH

    private val hBuf = FloatArray(gridSize)
    private val sBuf = FloatArray(gridSize)
    private val vBuf = FloatArray(gridSize)

    // Rolling smoothed coordinates & baselines
    private var greenX = 0.68f
    private var greenY = 0.60f
    private var pinkX = 0.54f
    private var pinkY = 0.60f
    private var blackX = 0.40f
    private var blackY = 0.60f
    private var whiteX = 0.26f
    private var whiteY = 0.60f

    private var axisAngle = 0f
    private var axisSpacing = 0.12f

    private var greenBaseline = 0f
    private var pinkBaseline = 0f
    private var blackBaseline = 0f
    private var whiteBaseline = 0f

    private val keyHoldFrames = IntArray(4)
    private val keyDownPrev = BooleanArray(4)

    private var frameCounter = 0
    private var fpsStartMs = SystemClock.elapsedRealtime()
    private var currentFps = 0
    private var framesSinceLock = 0

    @Volatile
    private var hasSampledGrid = false

    fun sampleAtNormalizedPoint(nx: Float, ny: Float, target: CalibrationTarget): HsvTarget? {
        if (!hasSampledGrid || target == CalibrationTarget.NONE) return null
        val cx = (nx * (gridW - 1)).toInt().coerceIn(2, gridW - 3)
        val cy = (ny * (gridH - 1)).toInt().coerceIn(2, gridH - 3)

        var sinSum = 0.0
        var cosSum = 0.0
        var satSum = 0f
        var valSum = 0f
        var count = 0

        for (dy in -2..2) {
            for (dx in -2..2) {
                val idx = (cy + dy) * gridW + (cx + dx)
                val sat = sBuf[idx]
                val lum = vBuf[idx]
                if (lum > 0.12f && sat > 0.12f) {
                    val rad = hBuf[idx] * PI / 180.0
                    sinSum += sin(rad)
                    cosSum += cos(rad)
                    satSum += sat
                    valSum += lum
                    count++
                }
            }
        }
        if (count == 0) return null

        var avgHue = Math.toDegrees(atan2(sinSum, cosSum)).toFloat()
        if (avgHue < 0f) avgHue += 360f
        val avgSat = (satSum / count).coerceIn(0.18f, 0.95f)
        val avgVal = (valSum / count).coerceIn(0.15f, 0.95f)

        return HsvTarget(
            hue = avgHue,
            hueTolerance = if (target == CalibrationTarget.GREEN) 34f else 28f,
            minSaturation = (avgSat * 0.56f).coerceIn(0.15f, 0.55f),
            minValue = (avgVal * 0.42f).coerceIn(0.14f, 0.45f)
        )
    }

    override fun analyze(image: ImageProxy) {
        try {
            processFrame(image)
        } finally {
            image.close()
        }
    }

    private fun processFrame(image: ImageProxy) {
        val now = SystemClock.elapsedRealtime()
        frameCounter++
        if (now - fpsStartMs >= 1000L) {
            currentFps = frameCounter
            frameCounter = 0
            fpsStartMs = now
        }

        val yPlane = image.planes[0]
        val uPlane = image.planes[1]
        val vPlane = image.planes[2]

        val yPlaneBuf = yPlane.buffer
        val uPlaneBuf = uPlane.buffer
        val vPlaneBuf = vPlane.buffer

        val yRowStride = yPlane.rowStride
        val yPixStride = yPlane.pixelStride
        val uRowStride = uPlane.rowStride
        val uPixStride = uPlane.pixelStride
        val vRowStride = vPlane.rowStride
        val vPixStride = vPlane.pixelStride

        val imgW = image.width
        val imgH = image.height
        val rot = image.imageInfo.rotationDegrees

        val gTarget = greenTarget
        val pTarget = pinkTarget

        var gSumX = 0f
        var gSumY = 0f
        var gWeight = 0f
        var pSumX = 0f
        var pSumY = 0f
        var pWeight = 0f

        for (gy in 0 until gridH) {
            val ny = (gy + 0.5f) / gridH
            for (gx in 0 until gridW) {
                val nx = (gx + 0.5f) / gridW

                // Map upright normalized coordinates back into raw sensor buffer coordinates
                val (sx, sy) = when (rot) {
                    90 -> Pair(ny, 1f - nx)
                    180 -> Pair(1f - nx, 1f - ny)
                    270 -> Pair(1f - ny, nx)
                    else -> Pair(nx, ny)
                }

                val px = (sx * (imgW - 1)).toInt().coerceIn(0, imgW - 1)
                val py = (sy * (imgH - 1)).toInt().coerceIn(0, imgH - 1)

                val yIdx = py * yRowStride + px * yPixStride
                val uvX = px / 2
                val uvY = py / 2
                val uIdx = uvY * uRowStride + uvX * uPixStride
                val vIdx = uvY * vRowStride + uvX * vPixStride

                val yVal = (yPlaneBuf.get(yIdx).toInt() and 0xFF).toFloat()
                val uVal = (uPlaneBuf.get(uIdx).toInt() and 0xFF) - 128f
                val vVal = (vPlaneBuf.get(vIdx).toInt() and 0xFF) - 128f

                // Fast BT.601 YUV -> RGB
                val r = (yVal + 1.402f * vVal).coerceIn(0f, 255f) / 255f
                val g = (yVal - 0.344136f * uVal - 0.714136f * vVal).coerceIn(0f, 255f) / 255f
                val b = (yVal + 1.772f * uVal).coerceIn(0f, 255f) / 255f

                val maxC = max(r, max(g, b))
                val minC = min(r, min(g, b))
                val delta = maxC - minC

                val sat = if (maxC <= 0.0001f) 0f else delta / maxC
                val hue = when {
                    delta <= 0.0001f -> 0f
                    maxC == r -> 60f * (((g - b) / delta) % 6f)
                    maxC == g -> 60f * (((b - r) / delta) + 2f)
                    else -> 60f * (((r - g) / delta) + 4f)
                }.let { if (it < 0f) it + 360f else it }

                val idx = gy * gridW + gx
                hBuf[idx] = hue
                sBuf[idx] = sat
                vBuf[idx] = maxC

                // Score green & pink color matches
                if (sat >= gTarget.minSaturation && maxC >= gTarget.minValue) {
                    val dh = hueDistance(hue, gTarget.hue)
                    if (dh <= gTarget.hueTolerance) {
                        val w = (1f - dh / gTarget.hueTolerance) * sat
                        gSumX += nx * w
                        gSumY += ny * w
                        gWeight += w
                    }
                }
                if (sat >= pTarget.minSaturation && maxC >= pTarget.minValue) {
                    val dh = hueDistance(hue, pTarget.hue)
                    if (dh <= pTarget.hueTolerance) {
                        val w = (1f - dh / pTarget.hueTolerance) * sat
                        pSumX += nx * w
                        pSumY += ny * w
                        pWeight += w
                    }
                }
            }
        }
        hasSampledGrid = true

        val rawGConf = (gWeight / 18f).coerceIn(0f, 1f)
        val rawPConf = (pWeight / 16f).coerceIn(0f, 1f)

        val alphaPos = 0.32f
        if (rawGConf > 0.22f) {
            val gx = gSumX / gWeight
            val gy = gSumY / gWeight
            greenX += (gx - greenX) * alphaPos
            greenY += (gy - greenY) * alphaPos
        }
        if (rawPConf > 0.20f) {
            val px = pSumX / pWeight
            val py = pSumY / pWeight
            pinkX += (px - pinkX) * alphaPos
            pinkY += (py - pinkY) * alphaPos
        }

        // Solve keychain axis: Green -> Pink -> Black -> White
        val bothVisible = rawGConf > 0.20f && rawPConf > 0.18f
        val distGP = hypot(pinkX - greenX, pinkY - greenY)

        if (bothVisible && distGP in 0.045f..0.42f) {
            val targetAngle = atan2(pinkY - greenY, pinkX - greenX)
            axisAngle = lerpAngle(axisAngle, targetAngle, 0.3f)
            axisSpacing += (distGP - axisSpacing) * 0.25f
            framesSinceLock = 0
        } else if (rawGConf > 0.20f || rawPConf > 0.18f) {
            framesSinceLock = (framesSinceLock + 1).coerceAtMost(45)
        } else {
            framesSinceLock = (framesSinceLock + 1).coerceAtMost(90)
        }

        val ux = cos(axisAngle)
        val uy = sin(axisAngle)
        val isLocked = (bothVisible && distGP in 0.045f..0.42f) ||
            ((rawGConf > 0.22f || rawPConf > 0.20f) && framesSinceLock < 24)

        // Predict Black (1 spacing past pink) and White (2 spacings past pink)
        val baseX = if (rawPConf > 0.20f) pinkX else greenX + ux * axisSpacing
        val baseY = if (rawPConf > 0.20f) pinkY else greenY + uy * axisSpacing

        blackX = (baseX + ux * axisSpacing).coerceIn(0.05f, 0.95f)
        blackY = (baseY + uy * axisSpacing).coerceIn(0.05f, 0.95f)
        whiteX = (baseX + ux * axisSpacing * 2f).coerceIn(0.05f, 0.95f)
        whiteY = (baseY + uy * axisSpacing * 2f).coerceIn(0.05f, 0.95f)

        val roiRadius = (axisSpacing * 0.42f).coerceIn(0.03f, 0.09f)
        val blackScore = measureDarkRatio(blackX, blackY, roiRadius)
        val whiteScore = measureClearWhiteRatio(whiteX, whiteY, roiRadius)

        val blackConf = if (isLocked) (blackScore * 1.8f).coerceIn(0.15f, 0.95f) else 0f
        val whiteConf = if (isLocked) (whiteScore * 1.8f).coerceIn(0.15f, 0.95f) else 0f

        // Adaptive EMA baseline + finger occlusion press detection
        val dropThreshold = (0.58f - occlusionSensitivity * 0.34f).coerceIn(0.18f, 0.56f)
        val gOcc = computeOcclusionAndUpdateBaseline(
            score = gWeight,
            currentBaseline = greenBaseline,
            isLocked = isLocked,
            minBaseline = 4.5f,
            dropThreshold = dropThreshold
        ) { greenBaseline = it }

        val pOcc = computeOcclusionAndUpdateBaseline(
            score = pWeight,
            currentBaseline = pinkBaseline,
            isLocked = isLocked,
            minBaseline = 3.5f,
            dropThreshold = dropThreshold
        ) { pinkBaseline = it }

        val bOcc = computeOcclusionAndUpdateBaseline(
            score = blackScore,
            currentBaseline = blackBaseline,
            isLocked = isLocked,
            minBaseline = 0.20f,
            dropThreshold = dropThreshold * 0.85f
        ) { blackBaseline = it }

        val wOcc = computeOcclusionAndUpdateBaseline(
            score = whiteScore,
            currentBaseline = whiteBaseline,
            isLocked = isLocked,
            minBaseline = 0.20f,
            dropThreshold = dropThreshold * 0.85f
        ) { whiteBaseline = it }

        val gState = resolvePressState(KeyId.GREEN, isLocked && gOcc >= 1f)
        val pState = resolvePressState(KeyId.PINK, isLocked && pOcc >= 1f)
        val bState = resolvePressState(KeyId.BLACK, isLocked && bOcc >= 1f)
        val wState = resolvePressState(KeyId.WHITE, isLocked && wOcc >= 1f)

        val centerX = (greenX + pinkX + blackX + whiteX) * 0.25f
        val centerY = (greenY + pinkY + blackY + whiteY) * 0.25f

        onResult(
            KeychainTrackingState(
                isCameraActive = true,
                isKeychainLocked = isLocked,
                axisAngleRad = axisAngle,
                axisLengthNorm = axisSpacing * 3f,
                centerX = centerX,
                centerY = centerY,
                fps = currentFps,
                white = Keypoint(whiteX, whiteY, whiteConf, whiteScore, wState, wOcc.coerceIn(0f, 1f)),
                black = Keypoint(blackX, blackY, blackConf, blackScore, bState, bOcc.coerceIn(0f, 1f)),
                pink = Keypoint(pinkX, pinkY, rawPConf, pWeight, pState, pOcc.coerceIn(0f, 1f)),
                green = Keypoint(greenX, greenY, rawGConf, gWeight, gState, gOcc.coerceIn(0f, 1f)),
                greenTarget = gTarget,
                pinkTarget = pTarget
            )
        )
    }

    private fun measureDarkRatio(nx: Float, ny: Float, rNorm: Float): Float {
        val cx = (nx * gridW).toInt()
        val cy = (ny * gridH).toInt()
        val rx = max(2, (rNorm * gridW).toInt())
        val ry = max(2, (rNorm * gridH).toInt())
        var total = 0
        var hits = 0
        for (y in (cy - ry).coerceAtLeast(0)..(cy + ry).coerceAtMost(gridH - 1)) {
            for (x in (cx - rx).coerceAtLeast(0)..(cx + rx).coerceAtMost(gridW - 1)) {
                val idx = y * gridW + x
                if (vBuf[idx] < 0.38f && sBuf[idx] < 0.55f) hits++
                total++
            }
        }
        return if (total == 0) 0f else hits.toFloat() / total.toFloat()
    }

    private fun measureClearWhiteRatio(nx: Float, ny: Float, rNorm: Float): Float {
        val cx = (nx * gridW).toInt()
        val cy = (ny * gridH).toInt()
        val rx = max(2, (rNorm * gridW).toInt())
        val ry = max(2, (rNorm * gridH).toInt())
        var total = 0
        var hits = 0
        for (y in (cy - ry).coerceAtLeast(0)..(cy + ry).coerceAtMost(gridH - 1)) {
            for (x in (cx - rx).coerceAtLeast(0)..(cx + rx).coerceAtMost(gridW - 1)) {
                val idx = y * gridW + x
                if (vBuf[idx] > 0.62f && sBuf[idx] < 0.28f) hits++
                total++
            }
        }
        return if (total == 0) 0f else hits.toFloat() / total.toFloat()
    }

    private inline fun computeOcclusionAndUpdateBaseline(
        score: Float,
        currentBaseline: Float,
        isLocked: Boolean,
        minBaseline: Float,
        dropThreshold: Float,
        setBaseline: (Float) -> Unit
    ): Float {
        if (!isLocked) {
            setBaseline(currentBaseline * 0.94f)
            return 0f
        }
        var baseline = currentBaseline
        if (score > baseline) {
            baseline = baseline + (score - baseline) * 0.20f
            setBaseline(baseline)
        } else if (score >= baseline * (1f - dropThreshold * 0.6f)) {
            baseline = baseline + (score - baseline) * 0.03f
            setBaseline(baseline)
        }
        if (baseline < minBaseline) return 0f
        val relativeDrop = ((baseline - score) / baseline).coerceIn(0f, 1f)
        return (relativeDrop / dropThreshold).coerceIn(0f, 1.4f)
    }

    private fun resolvePressState(id: KeyId, isOccludedNow: Boolean): KeyPressState {
        val idx = id.ordinal
        if (isOccludedNow) {
            keyHoldFrames[idx] = (keyHoldFrames[idx] + 1).coerceAtMost(1000)
        } else {
            keyHoldFrames[idx] = 0
        }
        val active = keyHoldFrames[idx] >= 2
        val prev = keyDownPrev[idx]
        keyDownPrev[idx] = active
        return when {
            active && !prev -> KeyPressState.PRESSED
            active && prev -> KeyPressState.HELD
            else -> KeyPressState.IDLE
        }
    }

    private fun hueDistance(h1: Float, h2: Float): Float {
        val d = abs(h1 - h2) % 360f
        return if (d > 180f) 360f - d else d
    }

    private fun lerpAngle(a: Float, b: Float, t: Float): Float {
        var diff = (b - a) % (2f * PI.toFloat())
        if (diff > PI) diff -= 2f * PI.toFloat()
        if (diff < -PI) diff += 2f * PI.toFloat()
        return a + diff * t
    }
}
