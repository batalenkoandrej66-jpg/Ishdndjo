package com.example.ui

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.VrPreferencesRepository
import com.example.data.VrSettings
import com.example.tracking.CalibrationTarget
import com.example.tracking.HeadOrientation
import com.example.tracking.HeadOrientationTracker
import com.example.tracking.KeyId
import com.example.tracking.KeyPressState
import com.example.tracking.KeychainAnalyzer
import com.example.tracking.KeychainTrackingState
import com.example.ui.components.QuestMenuTab
import com.example.vr.ClickRipple
import com.example.vr.Vec3
import com.example.vr.VrMath
import com.example.vr.VrSceneRenderState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.hypot

data class VrUiState(
    val enteredVr: Boolean = false,
    val isCameraGranted: Boolean = false,
    val settings: VrSettings = VrSettings(),
    val tracking: KeychainTrackingState = KeychainTrackingState(),
    val headOrientation: HeadOrientation = HeadOrientation(),
    val isMenuOpen: Boolean = false,
    val activeMenuTab: QuestMenuTab = QuestMenuTab.OVERVIEW,
    val calibrationTarget: CalibrationTarget = CalibrationTarget.NONE,
    val playerX: Float = 0f,
    val playerZ: Float = 2.4f,
    val baseYawDeg: Float = 0f,
    val manualPitchDeg: Float = -6f,
    val manualYawOffsetDeg: Float = 0f,
    val rayOffsetYawDeg: Float = 0f,
    val rayOffsetPitchDeg: Float = -14f,
    val clickCount: Int = 0,
    val ripples: List<ClickRipple> = emptyList(),
    val manualWhiteDown: Boolean = false,
    val manualBlackDown: Boolean = false,
    val manualPinkDown: Boolean = false,
    val manualGreenDown: Boolean = false
) {
    val effectiveBlackDown: Boolean get() = tracking.black.isDown || manualBlackDown
    val effectivePinkDown: Boolean get() = tracking.pink.isDown || manualPinkDown
    val effectiveGreenDown: Boolean get() = tracking.green.isDown || manualGreenDown
    val effectiveWhiteDown: Boolean get() = tracking.white.isDown || manualWhiteDown

    val cameraYawDeg: Float
        get() = HeadOrientationTracker.wrapDegrees(
            baseYawDeg + manualYawOffsetDeg + (if (settings.useHeadTracking) headOrientation.yawDeg else 0f)
        )

    val cameraPitchDeg: Float
        get() = (manualPitchDeg + (if (settings.useHeadTracking) headOrientation.pitchDeg else 0f))
            .coerceIn(-70f, 70f)

    val cameraRollDeg: Float
        get() = if (settings.useHeadTracking) headOrientation.rollDeg else 0f

    val rayYawDeg: Float
        get() = HeadOrientationTracker.wrapDegrees(cameraYawDeg + rayOffsetYawDeg)

    val rayPitchDeg: Float
        get() = (cameraPitchDeg + rayOffsetPitchDeg).coerceIn(-72f, 45f)

    fun toRenderState(): VrSceneRenderState {
        val eyePos = Vec3(playerX, settings.eyeHeight, playerZ)
        val rayDir = VrMath.directionFromAngles(rayYawDeg, rayPitchDeg)
        val hit = VrMath.intersectFloor(eyePos, rayDir, 0f)
        return VrSceneRenderState(
            playerX = playerX,
            playerZ = playerZ,
            eyeHeight = settings.eyeHeight,
            cameraYawDeg = cameraYawDeg,
            cameraPitchDeg = cameraPitchDeg,
            cameraRollDeg = cameraRollDeg,
            rayYawDeg = rayYawDeg,
            rayPitchDeg = rayPitchDeg,
            stereoMode = settings.stereoMode,
            ipdSeparation = settings.ipdSeparation,
            showGrid = settings.showPlatformGrid,
            showEdgeGlow = settings.showEdgeGlow,
            isWalkingPink = effectivePinkDown,
            isTrackingBlack = effectiveBlackDown,
            isGreenPressed = effectiveGreenDown,
            isMenuOpen = isMenuOpen,
            isKeychainLocked = tracking.isKeychainLocked,
            hitPoint = hit,
            ripples = ripples
        )
    }
}

sealed interface VrHapticEvent {
    data object KeyClick : VrHapticEvent
    data object MenuToggle : VrHapticEvent
}

class VrViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = VrPreferencesRepository(application)
    val headTracker = HeadOrientationTracker(application)

    private val _uiState = MutableStateFlow(VrUiState())
    val uiState: StateFlow<VrUiState> = _uiState.asStateFlow()

    private val _haptics = MutableSharedFlow<VrHapticEvent>(extraBufferCapacity = 8)
    val haptics: SharedFlow<VrHapticEvent> = _haptics.asSharedFlow()

    private var lastWhiteToggleMs = 0L
    private var lastGreenClickMs = 0L
    private var lastTickMs = SystemClock.elapsedRealtime()
    private val platformWalkRadius = 8.2f

    val keychainAnalyzer = KeychainAnalyzer { rawTracking ->
        handleTrackingFrame(rawTracking)
    }

    init {
        viewModelScope.launch {
            repository.settingsFlow.collect { loaded ->
                keychainAnalyzer.greenTarget = loaded.greenTarget
                keychainAnalyzer.pinkTarget = loaded.pinkTarget
                keychainAnalyzer.occlusionSensitivity = loaded.occlusionSensitivity
                _uiState.update { it.copy(settings = loaded) }
            }
        }
        viewModelScope.launch {
            headTracker.orientation.collect { ori ->
                _uiState.update { it.copy(headOrientation = ori) }
            }
        }
        startSimulationLoop()
    }

    private fun handleTrackingFrame(raw: KeychainTrackingState) {
        val now = SystemClock.elapsedRealtime()
        var fireMenu = false
        var fireClick = false

        _uiState.update { state ->
            val targetRayYaw = if (raw.isKeychainLocked) {
                ((raw.green.x - 0.5f) * 68f).coerceIn(-38f, 38f)
            } else {
                state.rayOffsetYawDeg
            }
            val targetRayPitch = if (raw.isKeychainLocked) {
                (-(raw.green.y - 0.52f) * 62f - 12f).coerceIn(-48f, 18f)
            } else {
                state.rayOffsetPitchDeg
            }

            // Smooth ray pointer EMA
            val nextRayYaw = state.rayOffsetYawDeg + (targetRayYaw - state.rayOffsetYawDeg) * 0.28f
            val nextRayPitch = state.rayOffsetPitchDeg + (targetRayPitch - state.rayOffsetPitchDeg) * 0.28f

            var nextMenu = state.isMenuOpen
            if (raw.white.pressState == KeyPressState.PRESSED && now - lastWhiteToggleMs > 550L) {
                lastWhiteToggleMs = now
                nextMenu = !nextMenu
                fireMenu = true
            }

            var nextClicks = state.clickCount
            var nextRipples = state.ripples
            if (raw.green.pressState == KeyPressState.PRESSED && now - lastGreenClickMs > 280L) {
                lastGreenClickMs = now
                nextClicks += 1
                nextRipples = addClickRipple(state)
                fireClick = true
            }

            state.copy(
                tracking = raw.copy(lastCalibratedHint = state.tracking.lastCalibratedHint),
                rayOffsetYawDeg = nextRayYaw,
                rayOffsetPitchDeg = nextRayPitch,
                isMenuOpen = nextMenu,
                clickCount = nextClicks,
                ripples = nextRipples
            )
        }

        if (fireMenu) _haptics.tryEmit(VrHapticEvent.MenuToggle)
        if (fireClick) _haptics.tryEmit(VrHapticEvent.KeyClick)
    }

    private fun startSimulationLoop() {
        viewModelScope.launch {
            while (true) {
                val now = SystemClock.elapsedRealtime()
                val dt = ((now - lastTickMs).coerceIn(1L, 50L)) / 1000f
                lastTickMs = now

                _uiState.update { state ->
                    var nextX = state.playerX
                    var nextZ = state.playerZ
                    var nextBaseYaw = state.baseYawDeg

                    // Pink keycap: Walk smoothly along the green ray direction
                    if (state.effectivePinkDown) {
                        val rayDir = VrMath.directionFromAngles(state.rayYawDeg, 0f)
                        val step = state.settings.walkSpeed * dt
                        nextX += rayDir.x * step
                        nextZ += rayDir.z * step
                        val dist = hypot(nextX, nextZ)
                        if (dist > platformWalkRadius) {
                            val scale = platformWalkRadius / dist
                            nextX *= scale
                            nextZ *= scale
                        }
                    }

                    // Black keycap: Smooth turn + active keychain tracking steering when held
                    if (state.effectiveBlackDown) {
                        val turnRate = if (state.tracking.isKeychainLocked && !state.manualBlackDown) {
                            // Steer proportionally by keychain horizontal offset & tilt angle
                            val offsetNorm = ((state.tracking.centerX - 0.5f) * 2f).coerceIn(-1f, 1f)
                            val tiltNorm = (state.tracking.axisAngleRad / 0.8f).coerceIn(-1f, 1f)
                            val combined = (offsetNorm * 0.7f + tiltNorm * 0.3f)
                            val steering = if (kotlin.math.abs(combined) < 0.12f) 0.45f else combined
                            steering * state.settings.turnSpeed * 1.45f
                        } else {
                            state.settings.turnSpeed * 0.85f
                        }
                        nextBaseYaw = HeadOrientationTracker.wrapDegrees(nextBaseYaw + turnRate * dt)
                    }

                    // Advance expanding floor click ripples
                    val updatedRipples = if (state.ripples.isEmpty()) {
                        state.ripples
                    } else {
                        state.ripples
                            .map { it.copy(progress = it.progress + dt * 1.4f) }
                            .filter { it.progress < 1f }
                    }

                    if (
                        nextX == state.playerX &&
                        nextZ == state.playerZ &&
                        nextBaseYaw == state.baseYawDeg &&
                        updatedRipples === state.ripples
                    ) {
                        state
                    } else {
                        state.copy(
                            playerX = nextX,
                            playerZ = nextZ,
                            baseYawDeg = nextBaseYaw,
                            ripples = updatedRipples
                        )
                    }
                }
                delay(16L)
            }
        }
    }

    private fun addClickRipple(state: VrUiState): List<ClickRipple> {
        val eyePos = Vec3(state.playerX, state.settings.eyeHeight, state.playerZ)
        val rayDir = VrMath.directionFromAngles(state.rayYawDeg, state.rayPitchDeg)
        val hit = VrMath.intersectFloor(eyePos, rayDir, 0f)
            ?: Vec3(state.playerX + rayDir.x * 2.5f, 0f, state.playerZ + rayDir.z * 2.5f)
        return (state.ripples + ClickRipple(hit.x, hit.z, 0f)).takeLast(6)
    }

    fun enterVr() {
        headTracker.start()
        _uiState.update { it.copy(enteredVr = true) }
    }

    fun exitToWelcome() {
        _uiState.update { it.copy(enteredVr = false, isMenuOpen = false) }
    }

    fun setCameraGranted(granted: Boolean) {
        _uiState.update { it.copy(isCameraGranted = granted) }
    }

    fun toggleMenu() {
        _haptics.tryEmit(VrHapticEvent.MenuToggle)
        _uiState.update { it.copy(isMenuOpen = !it.isMenuOpen, calibrationTarget = CalibrationTarget.NONE) }
    }

    fun closeMenu() {
        _uiState.update { it.copy(isMenuOpen = false, calibrationTarget = CalibrationTarget.NONE) }
    }

    fun selectMenuTab(tab: QuestMenuTab) {
        _uiState.update { it.copy(activeMenuTab = tab, calibrationTarget = CalibrationTarget.NONE) }
    }

    fun toggleStereoMode() {
        updateSettings { it.copy(stereoMode = !it.stereoMode) }
    }

    fun toggleCameraPip() {
        updateSettings { it.copy(showCameraPip = !it.showCameraPip) }
    }

    fun recenter() {
        headTracker.recenter()
        _uiState.update {
            it.copy(
                baseYawDeg = 0f,
                manualYawOffsetDeg = 0f,
                manualPitchDeg = -6f,
                rayOffsetYawDeg = 0f,
                rayOffsetPitchDeg = -14f
            )
        }
    }

    fun onTouchLookDrag(deltaX: Float, deltaY: Float) {
        _uiState.update { state ->
            state.copy(
                manualYawOffsetDeg = HeadOrientationTracker.wrapDegrees(state.manualYawOffsetDeg + deltaX * 0.22f),
                manualPitchDeg = (state.manualPitchDeg - deltaY * 0.18f).coerceIn(-62f, 55f)
            )
        }
    }

    fun updateSettings(transform: (VrSettings) -> VrSettings) {
        viewModelScope.launch {
            repository.updateSettings(transform)
        }
    }

    fun setCalibrationTarget(target: CalibrationTarget) {
        _uiState.update { it.copy(calibrationTarget = target) }
    }

    fun calibrateAt(nx: Float, ny: Float) {
        val target = _uiState.value.calibrationTarget
        val sampled = keychainAnalyzer.sampleAtNormalizedPoint(nx, ny, target) ?: return
        viewModelScope.launch {
            repository.updateSettings { s ->
                when (target) {
                    CalibrationTarget.GREEN -> s.copy(greenHue = sampled.hue, greenSatMin = sampled.minSaturation)
                    CalibrationTarget.PINK -> s.copy(pinkHue = sampled.hue, pinkSatMin = sampled.minSaturation)
                    CalibrationTarget.NONE -> s
                }
            }
        }
        val label = if (target == CalibrationTarget.GREEN) "Зелёный" else "Розовый"
        _uiState.update {
            it.copy(
                calibrationTarget = CalibrationTarget.NONE,
                tracking = it.tracking.copy(
                    lastCalibratedHint = "$label откалиброван (${sampled.hue.toInt()}°)"
                )
            )
        }
        _haptics.tryEmit(VrHapticEvent.KeyClick)
    }

    fun resetCalibration() {
        viewModelScope.launch {
            repository.resetCalibration()
        }
        _uiState.update {
            it.copy(
                tracking = it.tracking.copy(lastCalibratedHint = "Цвета сброшены по умолчанию"),
                calibrationTarget = CalibrationTarget.NONE
            )
        }
    }

    // Explicit manual on-screen test pad actions (distinct from live camera tracking)
    fun setManualKeyDown(keyId: KeyId, isDown: Boolean) {
        when (keyId) {
            KeyId.WHITE -> {
                if (isDown) toggleMenu()
                _uiState.update { it.copy(manualWhiteDown = isDown) }
            }
            KeyId.BLACK -> {
                _uiState.update { it.copy(manualBlackDown = isDown) }
            }
            KeyId.PINK -> {
                _uiState.update { it.copy(manualPinkDown = isDown) }
            }
            KeyId.GREEN -> {
                if (isDown) {
                    _haptics.tryEmit(VrHapticEvent.KeyClick)
                    _uiState.update { s ->
                        s.copy(
                            manualGreenDown = true,
                            clickCount = s.clickCount + 1,
                            ripples = addClickRipple(s)
                        )
                    }
                } else {
                    _uiState.update { it.copy(manualGreenDown = false) }
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        headTracker.stop()
    }
}
