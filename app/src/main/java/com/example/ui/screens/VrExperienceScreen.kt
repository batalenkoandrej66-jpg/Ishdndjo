package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.VideocamOff
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.tracking.KeyId
import com.example.ui.VrUiState
import com.example.ui.VrViewModel
import com.example.ui.components.CameraTrackerView
import com.example.ui.components.KeychainHeadlessCameraBinder
import com.example.ui.components.QuestMenuOverlay
import com.example.ui.components.QuestMenuTab
import com.example.ui.theme.IceCyan
import com.example.ui.theme.KeyBlack
import com.example.ui.theme.KeyBlackEdge
import com.example.ui.theme.KeyGreen
import com.example.ui.theme.KeyPink
import com.example.ui.theme.KeyWhite
import com.example.ui.theme.MetaBlue
import com.example.ui.theme.QuestGlassBorder
import com.example.ui.theme.QuestGlassDark
import com.example.ui.theme.QuestTextPrimary
import com.example.ui.theme.QuestTextSecondary
import com.example.vr.VrWorldCanvas

@Composable
fun VrExperienceScreen(
    state: VrUiState,
    viewModel: VrViewModel,
    onRequestCameraPermission: () -> Unit
) {
    val renderState = state.toRenderState()
    val hidePipForCalibration = state.isMenuOpen && state.activeMenuTab == QuestMenuTab.CALIBRATION
    val showingPip = !state.settings.stereoMode && state.settings.showCameraPip && !hidePipForCalibration

    if (!showingPip && !hidePipForCalibration && state.isCameraGranted) {
        KeychainHeadlessCameraBinder(
            analyzer = viewModel.keychainAnalyzer,
            isCameraGranted = true
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Full-screen 3D Light Horizon Platform (Mono or Dual-Eye Stereo VR)
        VrWorldCanvas(
            state = renderState,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(state.isMenuOpen) {
                    if (!state.isMenuOpen) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            viewModel.onTouchLookDrag(dragAmount.x, dragAmount.y)
                        }
                    }
                }
        )

        // 2. Top Minimalist Horizon HUD Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .align(Alignment.TopCenter)
        ) {
            if (!state.settings.stereoMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Live Keychain Tracking Status Pill
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = QuestGlassDark,
                        modifier = Modifier.border(1.dp, QuestGlassBorder, RoundedCornerShape(50))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(
                                        color = when {
                                            state.effectiveBlackDown -> IceCyan
                                            state.tracking.isKeychainLocked -> KeyGreen
                                            state.isCameraGranted -> Color(0xFFF59E0B)
                                            else -> Color(0xFF94A3B8)
                                        },
                                        shape = CircleShape
                                    )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when {
                                    state.effectiveBlackDown -> "Трекинг и поворот"
                                    state.effectivePinkDown -> "Ходьба по лучу"
                                    state.tracking.isKeychainLocked -> "Брелок найден • ${state.tracking.fps} FPS"
                                    state.isCameraGranted -> "Поиск брелока…"
                                    else -> "Камера выкл."
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = QuestTextPrimary
                            )
                        }
                    }

                    // Right quick toggle buttons (all 48.dp touch targets)
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = QuestGlassDark,
                        modifier = Modifier.border(1.dp, QuestGlassBorder, RoundedCornerShape(50))
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { viewModel.recenter() },
                                modifier = Modifier.testTag("hud_recenter_button")
                            ) {
                                Icon(
                                    Icons.Outlined.CenterFocusWeak,
                                    contentDescription = "Центрировать взгляд",
                                    tint = QuestTextPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = { viewModel.toggleCameraPip() },
                                modifier = Modifier.testTag("hud_pip_button")
                            ) {
                                Icon(
                                    if (state.settings.showCameraPip) Icons.Outlined.Videocam else Icons.Outlined.VideocamOff,
                                    contentDescription = "Показать или скрыть камеру",
                                    tint = if (state.settings.showCameraPip) IceCyan else QuestTextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = { viewModel.toggleStereoMode() },
                                modifier = Modifier.testTag("hud_stereo_button")
                            ) {
                                Icon(
                                    Icons.Outlined.ViewInAr,
                                    contentDescription = "Включить стерео VR",
                                    tint = QuestTextPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                // Ultra-clean exit button in Stereo VR mode so view stays unobstructed for Cardboard lenses
                Surface(
                    shape = RoundedCornerShape(50),
                    color = QuestGlassDark,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .border(1.dp, QuestGlassBorder, RoundedCornerShape(50))
                ) {
                    IconButton(
                        onClick = { viewModel.toggleStereoMode() },
                        modifier = Modifier.testTag("exit_stereo_button")
                    ) {
                        Icon(
                            Icons.Outlined.FullscreenExit,
                            contentDescription = "Выйти из стерео VR",
                            tint = QuestTextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        // 3. Compact Picture-in-Picture Live Camera Tracker (bottom-left when not calibrating or in stereo)
        AnimatedVisibility(
            visible = !state.settings.stereoMode && state.settings.showCameraPip && !hidePipForCalibration,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(start = 14.dp, bottom = 78.dp)
        ) {
            CameraTrackerView(
                analyzer = viewModel.keychainAnalyzer,
                trackingState = state.tracking,
                isCameraGranted = state.isCameraGranted,
                modifier = Modifier.size(width = 148.dp, height = 112.dp)
            )
        }

        // 4. Optional On-Screen Manual Test Pad (only shown when explicitly enabled in menu)
        AnimatedVisibility(
            visible = !state.settings.stereoMode && state.settings.showManualPad && !state.isMenuOpen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(end = 14.dp, bottom = 78.dp)
        ) {
            ManualTestKeyPad(
                state = state,
                onKeyChanged = { keyId, down -> viewModel.setManualKeyDown(keyId, down) }
            )
        }

        // 5. Floating Meta Quest 3S Glass Menu & Navigator Pill Dock
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 56.dp, bottom = 12.dp)
        ) {
            QuestMenuOverlay(
                isOpen = state.isMenuOpen && !state.settings.stereoMode,
                activeTab = state.activeMenuTab,
                settings = state.settings,
                trackingState = state.tracking,
                analyzer = viewModel.keychainAnalyzer,
                isCameraGranted = state.isCameraGranted,
                calibrationTarget = state.calibrationTarget,
                clickCount = state.clickCount,
                onSelectTab = { viewModel.selectMenuTab(it) },
                onClose = { viewModel.closeMenu() },
                onToggleStereo = { viewModel.toggleStereoMode() },
                onTogglePip = { viewModel.toggleCameraPip() },
                onRecenter = { viewModel.recenter() },
                onUpdateSettings = { viewModel.updateSettings(it) },
                onSetCalibrationTarget = { viewModel.setCalibrationTarget(it) },
                onCalibrateAt = { nx, ny -> viewModel.calibrateAt(nx, ny) },
                onResetCalibration = { viewModel.resetCalibration() },
                onRequestCameraPermission = onRequestCameraPermission
            )
        }

        // 6. Always-accessible bottom Horizon pill trigger when menu is closed (mirrors White key)
        if (!state.isMenuOpen && !state.settings.stereoMode) {
            Surface(
                shape = RoundedCornerShape(50),
                color = QuestGlassDark,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(bottom = 12.dp)
                    .border(1.dp, QuestGlassBorder, RoundedCornerShape(50))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { viewModel.toggleMenu() },
                        modifier = Modifier.testTag("bottom_menu_button")
                    ) {
                        Icon(
                            Icons.Rounded.Apps,
                            contentDescription = "Открыть меню Quest 3S",
                            tint = IceCyan,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    // Tiny 4-LED live keychain indicator bar
                    Row(
                        modifier = Modifier.padding(end = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiveDot(KeyWhite, state.effectiveWhiteDown)
                        LiveDot(KeyBlackEdge, state.effectiveBlackDown)
                        LiveDot(KeyPink, state.effectivePinkDown)
                        LiveDot(KeyGreen, state.effectiveGreenDown)
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveDot(color: Color, active: Boolean) {
    Box(
        modifier = Modifier
            .size(if (active) 10.dp else 7.dp)
            .background(if (active) color else color.copy(alpha = 0.45f), CircleShape)
    )
}

@Composable
private fun ManualTestKeyPad(
    state: VrUiState,
    onKeyChanged: (KeyId, Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = QuestGlassDark,
        modifier = Modifier.border(1.dp, QuestGlassBorder, RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Ручной тест",
                style = MaterialTheme.typography.labelSmall,
                color = QuestTextSecondary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                HoldableTestKey("Белая", KeyWhite, state.manualWhiteDown, "manual_white") { down ->
                    onKeyChanged(KeyId.WHITE, down)
                }
                HoldableTestKey("Чёрная", KeyBlack, state.manualBlackDown, "manual_black") { down ->
                    onKeyChanged(KeyId.BLACK, down)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                HoldableTestKey("Розовая", KeyPink, state.manualPinkDown, "manual_pink") { down ->
                    onKeyChanged(KeyId.PINK, down)
                }
                HoldableTestKey("Зелёная", KeyGreen, state.manualGreenDown, "manual_green") { down ->
                    onKeyChanged(KeyId.GREEN, down)
                }
            }
        }
    }
}

@Composable
private fun HoldableTestKey(
    label: String,
    color: Color,
    isDown: Boolean,
    tag: String,
    onPressChange: (Boolean) -> Unit
) {
    Box(
        modifier = Modifier
            .size(width = 72.dp, height = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isDown) MetaBlue.copy(alpha = 0.65f) else color.copy(alpha = 0.30f))
            .border(1.dp, if (isDown) IceCyan else color.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
            .pointerInput(tag) {
                detectTapGestures(
                    onPress = {
                        onPressChange(true)
                        try {
                            awaitRelease()
                        } finally {
                            onPressChange(false)
                        }
                    }
                )
            }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = QuestTextPrimary
        )
    }
}
