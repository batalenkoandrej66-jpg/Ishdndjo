package com.example.tracking

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI

data class HeadOrientation(
    val yawDeg: Float = 0f,
    val pitchDeg: Float = 0f,
    val rollDeg: Float = 0f,
    val hasSensor: Boolean = false
)

/**
 * Tracks 3DOF head orientation using Sensor.TYPE_ROTATION_VECTOR (with accelerometer +
 * magnetometer fallback) and remaps axes via DisplayManager so it never retains an Activity.
 */
class HeadOrientationTracker(private val context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val displayManager = context.getSystemService(DisplayManager::class.java)

    private val rotationVectorSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    private val rotationMatrix = FloatArray(9)
    private val remappedMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)
    private val gravity = FloatArray(3)
    private val geomagnetic = FloatArray(3)
    private var hasGravity = false
    private var hasMag = false

    private var rawYawDeg = 0f
    private var rawPitchDeg = 0f
    private var zeroYawDeg = 0f
    private var zeroPitchDeg = 0f
    private var hasInitializedZero = false

    private var smoothedYaw = 0f
    private var smoothedPitch = 0f
    private var smoothedRoll = 0f

    private val _orientation = MutableStateFlow(
        HeadOrientation(hasSensor = rotationVectorSensor != null || (accelSensor != null && magSensor != null))
    )
    val orientation: StateFlow<HeadOrientation> = _orientation.asStateFlow()

    fun start() {
        hasInitializedZero = false
        if (rotationVectorSensor != null) {
            sensorManager.registerListener(this, rotationVectorSensor, SensorManager.SENSOR_DELAY_GAME)
        } else {
            accelSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
            magSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
        }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
    }

    fun recenter() {
        zeroYawDeg = rawYawDeg
        zeroPitchDeg = rawPitchDeg
        smoothedYaw = 0f
        smoothedPitch = 0f
        _orientation.value = _orientation.value.copy(yawDeg = 0f, pitchDeg = 0f)
    }

    override fun onSensorChanged(event: SensorEvent) {
        val valid = when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                true
            }
            Sensor.TYPE_ACCELEROMETER -> {
                System.arraycopy(event.values, 0, gravity, 0, 3)
                hasGravity = true
                if (hasMag) {
                    SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)
                } else false
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                hasMag = true
                if (hasGravity) {
                    SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)
                } else false
            }
            else -> false
        }
        if (!valid) return

        val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
        val (axisX, axisY) = when (rotation) {
            Surface.ROTATION_90 -> SensorManager.AXIS_Z to SensorManager.AXIS_MINUS_X
            Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Z
            Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Z to SensorManager.AXIS_X
            else -> SensorManager.AXIS_X to SensorManager.AXIS_Z
        }
        SensorManager.remapCoordinateSystem(rotationMatrix, axisX, axisY, remappedMatrix)
        SensorManager.getOrientation(remappedMatrix, orientationAngles)

        val yaw = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
        val pitch = (-Math.toDegrees(orientationAngles[1].toDouble())).toFloat()
        val roll = Math.toDegrees(orientationAngles[2].toDouble()).toFloat()

        rawYawDeg = yaw
        rawPitchDeg = pitch

        if (!hasInitializedZero) {
            zeroYawDeg = yaw
            zeroPitchDeg = pitch
            hasInitializedZero = true
        }

        val targetYaw = wrapDegrees(yaw - zeroYawDeg)
        val targetPitch = (pitch - zeroPitchDeg).coerceIn(-75f, 75f)
        val targetRoll = roll.coerceIn(-45f, 45f)

        val alpha = 0.22f
        smoothedYaw = wrapDegrees(smoothedYaw + wrapDegrees(targetYaw - smoothedYaw) * alpha)
        smoothedPitch += (targetPitch - smoothedPitch) * alpha
        smoothedRoll += (targetRoll - smoothedRoll) * alpha

        _orientation.value = HeadOrientation(
            yawDeg = smoothedYaw,
            pitchDeg = smoothedPitch,
            rollDeg = smoothedRoll,
            hasSensor = true
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    companion object {
        fun wrapDegrees(angle: Float): Float {
            var a = angle % 360f
            if (a > 180f) a -= 360f
            if (a < -180f) a += 360f
            return a
        }

        fun degToRad(deg: Float): Float = (deg * PI / 180.0).toFloat()
    }
}
