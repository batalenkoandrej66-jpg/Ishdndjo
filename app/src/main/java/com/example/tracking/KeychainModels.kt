package com.example.tracking

import androidx.compose.runtime.Immutable

enum class KeyId {
    WHITE,
    BLACK,
    PINK,
    GREEN
}

enum class KeyPressState {
    IDLE,
    PRESSED,
    HELD
}

enum class CalibrationTarget {
    NONE,
    GREEN,
    PINK
}

@Immutable
data class HsvTarget(
    val hue: Float,
    val hueTolerance: Float,
    val minSaturation: Float,
    val minValue: Float
)

@Immutable
data class Keypoint(
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    val confidence: Float = 0f,
    val mass: Float = 0f,
    val pressState: KeyPressState = KeyPressState.IDLE,
    val occlusionRatio: Float = 0f
) {
    val isDown: Boolean
        get() = pressState == KeyPressState.PRESSED || pressState == KeyPressState.HELD
}

@Immutable
data class KeychainTrackingState(
    val isCameraActive: Boolean = false,
    val isKeychainLocked: Boolean = false,
    val axisAngleRad: Float = 0f,
    val axisLengthNorm: Float = 0f,
    val centerX: Float = 0.5f,
    val centerY: Float = 0.6f,
    val fps: Int = 0,
    val white: Keypoint = Keypoint(0.28f, 0.6f),
    val black: Keypoint = Keypoint(0.42f, 0.6f),
    val pink: Keypoint = Keypoint(0.56f, 0.6f),
    val green: Keypoint = Keypoint(0.70f, 0.6f),
    val greenTarget: HsvTarget = DEFAULT_GREEN_TARGET,
    val pinkTarget: HsvTarget = DEFAULT_PINK_TARGET,
    val lastCalibratedHint: String? = null
) {
    fun keypointFor(id: KeyId): Keypoint = when (id) {
        KeyId.WHITE -> white
        KeyId.BLACK -> black
        KeyId.PINK -> pink
        KeyId.GREEN -> green
    }

    val overallConfidence: Float
        get() = (green.confidence * 0.45f + pink.confidence * 0.35f +
            black.confidence * 0.1f + white.confidence * 0.1f).coerceIn(0f, 1f)
}

val DEFAULT_GREEN_TARGET = HsvTarget(
    hue = 138f,
    hueTolerance = 34f,
    minSaturation = 0.28f,
    minValue = 0.20f
)

val DEFAULT_PINK_TARGET = HsvTarget(
    hue = 342f,
    hueTolerance = 28f,
    minSaturation = 0.24f,
    minValue = 0.26f
)
