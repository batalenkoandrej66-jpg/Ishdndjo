package com.example.vr

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    fun dot(o: Vec3): Float = x * o.x + y * o.y + z * o.z
    fun length(): Float = sqrt(x * x + y * y + z * z)
    fun normalized(): Vec3 {
        val l = length()
        return if (l > 1e-6f) Vec3(x / l, y / l, z / l) else Vec3(0f, 0f, -1f)
    }
}

data class CameraBasis(
    val position: Vec3,
    val forward: Vec3,
    val right: Vec3,
    val up: Vec3,
    val focalLength: Float,
    val centerX: Float,
    val centerY: Float
) {
    fun toCameraSpace(world: Vec3): Vec3 {
        val d = world - position
        return Vec3(d.dot(right), d.dot(up), d.dot(forward))
    }

    fun projectCameraSpace(cam: Vec3, nearPlane: Float = 0.08f): Offset? {
        if (cam.z <= nearPlane) return null
        val sx = centerX + (cam.x / cam.z) * focalLength
        val sy = centerY - (cam.y / cam.z) * focalLength
        return Offset(sx, sy)
    }

    fun projectWorld(world: Vec3, nearPlane: Float = 0.08f): Offset? {
        return projectCameraSpace(toCameraSpace(world), nearPlane)
    }

    /**
     * Clips a 3D line segment against the camera near plane and projects both endpoints.
     */
    fun projectLineClipped(a: Vec3, b: Vec3, nearPlane: Float = 0.08f): Pair<Offset, Offset>? {
        val ca = toCameraSpace(a)
        val cb = toCameraSpace(b)
        if (ca.z <= nearPlane && cb.z <= nearPlane) return null
        val p1 = if (ca.z < nearPlane) {
            val t = (nearPlane - ca.z) / (cb.z - ca.z)
            Vec3(ca.x + (cb.x - ca.x) * t, ca.y + (cb.y - ca.y) * t, nearPlane)
        } else ca
        val p2 = if (cb.z < nearPlane) {
            val t = (nearPlane - cb.z) / (ca.z - cb.z)
            Vec3(cb.x + (ca.x - cb.x) * t, cb.y + (ca.y - cb.y) * t, nearPlane)
        } else cb
        val s1 = projectCameraSpace(p1, nearPlane * 0.5f) ?: return null
        val s2 = projectCameraSpace(p2, nearPlane * 0.5f) ?: return null
        return s1 to s2
    }
}

object VrMath {
    fun degToRad(deg: Float): Float = (deg * PI / 180.0).toFloat()

    fun buildCameraBasis(
        eyePos: Vec3,
        yawDeg: Float,
        pitchDeg: Float,
        rollDeg: Float,
        viewportLeft: Float,
        viewportTop: Float,
        viewportWidth: Float,
        viewportHeight: Float,
        fovVerticalDeg: Float = 66f,
        eyeOffsetX: Float = 0f
    ): CameraBasis {
        val yaw = degToRad(yawDeg)
        val pitch = degToRad(pitchDeg.coerceIn(-78f, 78f))
        val roll = degToRad(rollDeg.coerceIn(-35f, 35f))

        val cp = cos(pitch)
        val sp = sin(pitch)
        val cy = cos(yaw)
        val sy = sin(yaw)

        val forward = Vec3(sy * cp, sp, -cy * cp).normalized()
        val worldRight = Vec3(cy, 0f, sy).normalized()
        val baseUp = Vec3(-sy * sp, cp, cy * sp).normalized()

        val cr = cos(roll)
        val sr = sin(roll)
        val right = (worldRight * cr + baseUp * sr).normalized()
        val up = (baseUp * cr - worldRight * sr).normalized()

        val shiftedEye = eyePos + right * eyeOffsetX
        val focal = (viewportHeight * 0.5f) / tan(degToRad(fovVerticalDeg) * 0.5f)

        return CameraBasis(
            position = shiftedEye,
            forward = forward,
            right = right,
            up = up,
            focalLength = focal,
            centerX = viewportLeft + viewportWidth * 0.5f,
            centerY = viewportTop + viewportHeight * 0.5f
        )
    }

    fun directionFromAngles(yawDeg: Float, pitchDeg: Float): Vec3 {
        val yaw = degToRad(yawDeg)
        val pitch = degToRad(pitchDeg.coerceIn(-75f, 75f))
        val cp = cos(pitch)
        return Vec3(sin(yaw) * cp, sin(pitch), -cos(yaw) * cp).normalized()
    }

    fun intersectFloor(origin: Vec3, dir: Vec3, floorY: Float = 0f): Vec3? {
        if (dir.y >= -0.02f) return null
        val t = (floorY - origin.y) / dir.y
        if (t <= 0.2f || t > 35f) return null
        return origin + dir * t
    }
}
