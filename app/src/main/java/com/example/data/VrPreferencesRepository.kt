package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.tracking.DEFAULT_GREEN_TARGET
import com.example.tracking.DEFAULT_PINK_TARGET
import com.example.tracking.HsvTarget
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vrDataStore: DataStore<Preferences> by preferencesDataStore(name = "keyvr_settings")

data class VrSettings(
    val stereoMode: Boolean = false,
    val showCameraPip: Boolean = true,
    val useHeadTracking: Boolean = true,
    val showPlatformGrid: Boolean = true,
    val showEdgeGlow: Boolean = true,
    val showManualPad: Boolean = false,
    val occlusionSensitivity: Float = 0.55f,
    val walkSpeed: Float = 2.6f,
    val turnSpeed: Float = 72f,
    val ipdSeparation: Float = 0.064f,
    val eyeHeight: Float = 1.65f,
    val greenHue: Float = DEFAULT_GREEN_TARGET.hue,
    val greenSatMin: Float = DEFAULT_GREEN_TARGET.minSaturation,
    val pinkHue: Float = DEFAULT_PINK_TARGET.hue,
    val pinkSatMin: Float = DEFAULT_PINK_TARGET.minSaturation
) {
    val greenTarget: HsvTarget
        get() = HsvTarget(
            hue = greenHue,
            hueTolerance = 34f,
            minSaturation = greenSatMin.coerceIn(0.14f, 0.7f),
            minValue = 0.18f
        )

    val pinkTarget: HsvTarget
        get() = HsvTarget(
            hue = pinkHue,
            hueTolerance = 28f,
            minSaturation = pinkSatMin.coerceIn(0.14f, 0.7f),
            minValue = 0.22f
        )
}

class VrPreferencesRepository(private val context: Context) {

    private object Keys {
        val STEREO_MODE = booleanPreferencesKey("stereo_mode")
        val SHOW_CAMERA_PIP = booleanPreferencesKey("show_camera_pip")
        val USE_HEAD_TRACKING = booleanPreferencesKey("use_head_tracking")
        val SHOW_PLATFORM_GRID = booleanPreferencesKey("show_platform_grid")
        val SHOW_EDGE_GLOW = booleanPreferencesKey("show_edge_glow")
        val SHOW_MANUAL_PAD = booleanPreferencesKey("show_manual_pad")
        val OCCLUSION_SENSITIVITY = floatPreferencesKey("occlusion_sensitivity")
        val WALK_SPEED = floatPreferencesKey("walk_speed")
        val TURN_SPEED = floatPreferencesKey("turn_speed")
        val IPD_SEPARATION = floatPreferencesKey("ipd_separation")
        val EYE_HEIGHT = floatPreferencesKey("eye_height")
        val GREEN_HUE = floatPreferencesKey("green_hue")
        val GREEN_SAT_MIN = floatPreferencesKey("green_sat_min")
        val PINK_HUE = floatPreferencesKey("pink_hue")
        val PINK_SAT_MIN = floatPreferencesKey("pink_sat_min")
    }

    val settingsFlow: Flow<VrSettings> = context.vrDataStore.data.map { prefs ->
        VrSettings(
            stereoMode = prefs[Keys.STEREO_MODE] ?: false,
            showCameraPip = prefs[Keys.SHOW_CAMERA_PIP] ?: true,
            useHeadTracking = prefs[Keys.USE_HEAD_TRACKING] ?: true,
            showPlatformGrid = prefs[Keys.SHOW_PLATFORM_GRID] ?: true,
            showEdgeGlow = prefs[Keys.SHOW_EDGE_GLOW] ?: true,
            showManualPad = prefs[Keys.SHOW_MANUAL_PAD] ?: false,
            occlusionSensitivity = prefs[Keys.OCCLUSION_SENSITIVITY] ?: 0.55f,
            walkSpeed = prefs[Keys.WALK_SPEED] ?: 2.6f,
            turnSpeed = prefs[Keys.TURN_SPEED] ?: 72f,
            ipdSeparation = prefs[Keys.IPD_SEPARATION] ?: 0.064f,
            eyeHeight = prefs[Keys.EYE_HEIGHT] ?: 1.65f,
            greenHue = prefs[Keys.GREEN_HUE] ?: DEFAULT_GREEN_TARGET.hue,
            greenSatMin = prefs[Keys.GREEN_SAT_MIN] ?: DEFAULT_GREEN_TARGET.minSaturation,
            pinkHue = prefs[Keys.PINK_HUE] ?: DEFAULT_PINK_TARGET.hue,
            pinkSatMin = prefs[Keys.PINK_SAT_MIN] ?: DEFAULT_PINK_TARGET.minSaturation
        )
    }

    suspend fun updateSettings(transform: (VrSettings) -> VrSettings) {
        context.vrDataStore.edit { prefs ->
            val current = VrSettings(
                stereoMode = prefs[Keys.STEREO_MODE] ?: false,
                showCameraPip = prefs[Keys.SHOW_CAMERA_PIP] ?: true,
                useHeadTracking = prefs[Keys.USE_HEAD_TRACKING] ?: true,
                showPlatformGrid = prefs[Keys.SHOW_PLATFORM_GRID] ?: true,
                showEdgeGlow = prefs[Keys.SHOW_EDGE_GLOW] ?: true,
                showManualPad = prefs[Keys.SHOW_MANUAL_PAD] ?: false,
                occlusionSensitivity = prefs[Keys.OCCLUSION_SENSITIVITY] ?: 0.55f,
                walkSpeed = prefs[Keys.WALK_SPEED] ?: 2.6f,
                turnSpeed = prefs[Keys.TURN_SPEED] ?: 72f,
                ipdSeparation = prefs[Keys.IPD_SEPARATION] ?: 0.064f,
                eyeHeight = prefs[Keys.EYE_HEIGHT] ?: 1.65f,
                greenHue = prefs[Keys.GREEN_HUE] ?: DEFAULT_GREEN_TARGET.hue,
                greenSatMin = prefs[Keys.GREEN_SAT_MIN] ?: DEFAULT_GREEN_TARGET.minSaturation,
                pinkHue = prefs[Keys.PINK_HUE] ?: DEFAULT_PINK_TARGET.hue,
                pinkSatMin = prefs[Keys.PINK_SAT_MIN] ?: DEFAULT_PINK_TARGET.minSaturation
            )
            val updated = transform(current)
            prefs[Keys.STEREO_MODE] = updated.stereoMode
            prefs[Keys.SHOW_CAMERA_PIP] = updated.showCameraPip
            prefs[Keys.USE_HEAD_TRACKING] = updated.useHeadTracking
            prefs[Keys.SHOW_PLATFORM_GRID] = updated.showPlatformGrid
            prefs[Keys.SHOW_EDGE_GLOW] = updated.showEdgeGlow
            prefs[Keys.SHOW_MANUAL_PAD] = updated.showManualPad
            prefs[Keys.OCCLUSION_SENSITIVITY] = updated.occlusionSensitivity
            prefs[Keys.WALK_SPEED] = updated.walkSpeed
            prefs[Keys.TURN_SPEED] = updated.turnSpeed
            prefs[Keys.IPD_SEPARATION] = updated.ipdSeparation
            prefs[Keys.EYE_HEIGHT] = updated.eyeHeight
            prefs[Keys.GREEN_HUE] = updated.greenHue
            prefs[Keys.GREEN_SAT_MIN] = updated.greenSatMin
            prefs[Keys.PINK_HUE] = updated.pinkHue
            prefs[Keys.PINK_SAT_MIN] = updated.pinkSatMin
        }
    }

    suspend fun resetCalibration() {
        updateSettings {
            it.copy(
                greenHue = DEFAULT_GREEN_TARGET.hue,
                greenSatMin = DEFAULT_GREEN_TARGET.minSaturation,
                pinkHue = DEFAULT_PINK_TARGET.hue,
                pinkSatMin = DEFAULT_PINK_TARGET.minSaturation,
                occlusionSensitivity = 0.55f
            )
        }
    }
}
