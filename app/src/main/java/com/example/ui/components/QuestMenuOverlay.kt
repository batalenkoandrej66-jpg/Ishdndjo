package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.VrSettings
import com.example.tracking.CalibrationTarget
import com.example.tracking.KeyId
import com.example.tracking.KeychainAnalyzer
import com.example.tracking.KeychainTrackingState
import com.example.ui.theme.IceCyan
import com.example.ui.theme.KeyBlack
import com.example.ui.theme.KeyBlackEdge
import com.example.ui.theme.KeyGreen
import com.example.ui.theme.KeyPink
import com.example.ui.theme.KeyWhite
import com.example.ui.theme.MetaBlue
import com.example.ui.theme.QuestGlassBorder
import com.example.ui.theme.QuestGlassBorderActive
import com.example.ui.theme.QuestGlassDark
import com.example.ui.theme.QuestGlassElevated
import com.example.ui.theme.QuestGlassSurface
import com.example.ui.theme.QuestTextMuted
import com.example.ui.theme.QuestTextPrimary
import com.example.ui.theme.QuestTextSecondary

enum class QuestMenuTab {
    OVERVIEW,
    CALIBRATION,
    SETTINGS
}

@Composable
fun QuestMenuOverlay(
    isOpen: Boolean,
    activeTab: QuestMenuTab,
    settings: VrSettings,
    trackingState: KeychainTrackingState,
    analyzer: KeychainAnalyzer,
    isCameraGranted: Boolean,
    calibrationTarget: CalibrationTarget,
    clickCount: Int,
    onSelectTab: (QuestMenuTab) -> Unit,
    onClose: () -> Unit,
    onToggleStereo: () -> Unit,
    onTogglePip: () -> Unit,
    onRecenter: () -> Unit,
    onUpdateSettings: ((VrSettings) -> VrSettings) -> Unit,
    onSetCalibrationTarget: (CalibrationTarget) -> Unit,
    onCalibrateAt: (Float, Float) -> Unit,
    onResetCalibration: () -> Unit,
    onRequestCameraPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Floating Quest 3S Main Glass Panel
        AnimatedVisibility(
            visible = isOpen,
            enter = fadeIn(spring(stiffness = 500f)) + scaleIn(
                initialScale = 0.90f,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f)
            ),
            exit = fadeOut(spring(stiffness = 650f)) + scaleOut(
                targetScale = 0.92f,
                animationSpec = spring(stiffness = 650f)
            )
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .border(1.dp, QuestGlassBorder, RoundedCornerShape(28.dp)),
                shape = RoundedCornerShape(28.dp),
                color = QuestGlassDark,
                tonalElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    // Window Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(
                                    color = if (trackingState.isKeychainLocked) KeyGreen else IceCyan,
                                    shape = CircleShape
                                )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "KeyVR • Меню Horizon",
                                style = MaterialTheme.typography.titleMedium,
                                color = QuestTextPrimary
                            )
                            Text(
                                text = when {
                                    trackingState.black.isDown -> "Активный трекинг и поворот"
                                    trackingState.isKeychainLocked -> "Брелок отслеживается • кликов: $clickCount"
                                    isCameraGranted -> "Поиск брелока в кадре…"
                                    else -> "Камера отключена"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = QuestTextSecondary
                            )
                        }
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("quest_menu_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Закрыть меню",
                                tint = QuestTextSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Segmented tab pills inside window
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(QuestGlassSurface, RoundedCornerShape(50))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        QuestSegmentTab(
                            label = "Обзор",
                            icon = Icons.Rounded.Dashboard,
                            selected = activeTab == QuestMenuTab.OVERVIEW,
                            onClick = { onSelectTab(QuestMenuTab.OVERVIEW) },
                            tag = "tab_overview",
                            modifier = Modifier.weight(1f)
                        )
                        QuestSegmentTab(
                            label = "Калибровка",
                            icon = Icons.Rounded.Colorize,
                            selected = activeTab == QuestMenuTab.CALIBRATION,
                            onClick = { onSelectTab(QuestMenuTab.CALIBRATION) },
                            tag = "tab_calibration",
                            modifier = Modifier.weight(1f)
                        )
                        QuestSegmentTab(
                            label = "Настройки",
                            icon = Icons.Rounded.Settings,
                            selected = activeTab == QuestMenuTab.SETTINGS,
                            onClick = { onSelectTab(QuestMenuTab.SETTINGS) },
                            tag = "tab_settings",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    when (activeTab) {
                        QuestMenuTab.OVERVIEW -> OverviewTabContent(
                            settings = settings,
                            trackingState = trackingState,
                            isCameraGranted = isCameraGranted,
                            onToggleStereo = onToggleStereo,
                            onTogglePip = onTogglePip,
                            onRecenter = onRecenter,
                            onUpdateSettings = onUpdateSettings,
                            onRequestCameraPermission = onRequestCameraPermission
                        )
                        QuestMenuTab.CALIBRATION -> CalibrationTabContent(
                            settings = settings,
                            trackingState = trackingState,
                            analyzer = analyzer,
                            isCameraGranted = isCameraGranted,
                            calibrationTarget = calibrationTarget,
                            onSetCalibrationTarget = onSetCalibrationTarget,
                            onCalibrateAt = onCalibrateAt,
                            onUpdateSettings = onUpdateSettings,
                            onResetCalibration = onResetCalibration,
                            onRequestCameraPermission = onRequestCameraPermission
                        )
                        QuestMenuTab.SETTINGS -> SettingsTabContent(
                            settings = settings,
                            onUpdateSettings = onUpdateSettings
                        )
                    }
                }
            }
        }

        // Meta Quest 3S Floating Pill Navigator Dock
        AnimatedVisibility(
            visible = isOpen,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 })
        ) {
            Surface(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .border(1.dp, QuestGlassBorder, RoundedCornerShape(50)),
                shape = RoundedCornerShape(50),
                color = QuestGlassDark,
                tonalElevation = 10.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    DockIconButton(
                        icon = Icons.Rounded.Apps,
                        contentDescription = "Обзор",
                        active = activeTab == QuestMenuTab.OVERVIEW,
                        onClick = { onSelectTab(QuestMenuTab.OVERVIEW) },
                        tag = "dock_overview"
                    )
                    DockIconButton(
                        icon = Icons.Outlined.ViewInAr,
                        contentDescription = "Режим стерео VR",
                        active = settings.stereoMode,
                        onClick = onToggleStereo,
                        tag = "dock_stereo"
                    )
                    DockIconButton(
                        icon = Icons.Outlined.Videocam,
                        contentDescription = "Окно камеры",
                        active = settings.showCameraPip,
                        onClick = onTogglePip,
                        tag = "dock_pip"
                    )
                    DockIconButton(
                        icon = Icons.Rounded.GpsFixed,
                        contentDescription = "Калибровка",
                        active = activeTab == QuestMenuTab.CALIBRATION,
                        onClick = { onSelectTab(QuestMenuTab.CALIBRATION) },
                        tag = "dock_calibration"
                    )
                    DockIconButton(
                        icon = Icons.Outlined.CenterFocusWeak,
                        contentDescription = "Центрировать взгляд",
                        active = false,
                        onClick = onRecenter,
                        tag = "dock_recenter"
                    )
                    DockIconButton(
                        icon = Icons.Outlined.Settings,
                        contentDescription = "Настройки",
                        active = activeTab == QuestMenuTab.SETTINGS,
                        onClick = { onSelectTab(QuestMenuTab.SETTINGS) },
                        tag = "dock_settings"
                    )
                }
            }
        }
    }
}

@Composable
private fun OverviewTabContent(
    settings: VrSettings,
    trackingState: KeychainTrackingState,
    isCameraGranted: Boolean,
    onToggleStereo: () -> Unit,
    onTogglePip: () -> Unit,
    onRecenter: () -> Unit,
    onUpdateSettings: ((VrSettings) -> VrSettings) -> Unit,
    onRequestCameraPermission: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Live Keychain Status Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = QuestGlassSurface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, QuestGlassBorder, RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                KeychainDiagram(
                    trackingState = trackingState,
                    darkLabels = true,
                    keySize = 46.dp,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    KeyStatusPill("Белая", trackingState.white.isDown, KeyWhite, Modifier.weight(1f))
                    KeyStatusPill("Чёрная", trackingState.black.isDown, KeyBlackEdge, Modifier.weight(1f))
                    KeyStatusPill("Розовая", trackingState.pink.isDown, KeyPink, Modifier.weight(1f))
                    KeyStatusPill("Зелёная", trackingState.green.isDown, KeyGreen, Modifier.weight(1f))
                }
            }
        }

        if (!isCameraGranted) {
            Button(
                onClick = onRequestCameraPermission,
                colors = ButtonDefaults.buttonColors(containerColor = MetaBlue),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("menu_request_camera_button")
            ) {
                Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Разрешить камеру для трекинга")
            }
        }

        // Quick Action Tiles (Quest 3S Control Center style)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuestQuickTile(
                icon = Icons.Outlined.ViewInAr,
                title = if (settings.stereoMode) "Стерео VR" else "Один экран",
                subtitle = "Очки / экран",
                active = settings.stereoMode,
                onClick = onToggleStereo,
                tag = "tile_stereo",
                modifier = Modifier.weight(1f)
            )
            QuestQuickTile(
                icon = Icons.Outlined.Videocam,
                title = "Окно камеры",
                subtitle = if (settings.showCameraPip) "Показано" else "Скрыто",
                active = settings.showCameraPip,
                onClick = onTogglePip,
                tag = "tile_pip",
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuestQuickTile(
                icon = Icons.Outlined.GridOn,
                title = "Сетка пола",
                subtitle = if (settings.showPlatformGrid) "Видна" else "Чистый пол",
                active = settings.showPlatformGrid,
                onClick = { onUpdateSettings { it.copy(showPlatformGrid = !it.showPlatformGrid) } },
                tag = "tile_grid",
                modifier = Modifier.weight(1f)
            )
            QuestQuickTile(
                icon = Icons.Outlined.TouchApp,
                title = "Экранный пульт",
                subtitle = "Ручной тест",
                active = settings.showManualPad,
                onClick = { onUpdateSettings { it.copy(showManualPad = !it.showManualPad) } },
                tag = "tile_manual_pad",
                modifier = Modifier.weight(1f)
            )
        }

        TextButton(
            onClick = onRecenter,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .height(48.dp)
                .testTag("recenter_view_button")
        ) {
            Icon(Icons.Outlined.CenterFocusWeak, contentDescription = null, tint = IceCyan, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Центрировать взгляд на платформе", color = IceCyan)
        }
    }
}

@Composable
private fun CalibrationTabContent(
    settings: VrSettings,
    trackingState: KeychainTrackingState,
    analyzer: KeychainAnalyzer,
    isCameraGranted: Boolean,
    calibrationTarget: CalibrationTarget,
    onSetCalibrationTarget: (CalibrationTarget) -> Unit,
    onCalibrateAt: (Float, Float) -> Unit,
    onUpdateSettings: ((VrSettings) -> VrSettings) -> Unit,
    onResetCalibration: () -> Unit,
    onRequestCameraPermission: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = when (calibrationTarget) {
                CalibrationTarget.GREEN -> "Коснитесь зелёного колпачка в окне камеры"
                CalibrationTarget.PINK -> "Коснитесь розового колпачка в окне камеры"
                CalibrationTarget.NONE -> "Нажмите «Зелёный» или «Розовый», затем коснитесь нужной клавиши в кадре для точной подстройки под освещение."
            },
            style = MaterialTheme.typography.bodySmall,
            color = if (calibrationTarget == CalibrationTarget.NONE) QuestTextSecondary else IceCyan
        )

        if (isCameraGranted) {
            CameraTrackerView(
                analyzer = analyzer,
                trackingState = trackingState,
                isCameraGranted = true,
                calibrationTarget = calibrationTarget,
                onTapCalibrate = onCalibrateAt,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
            )
        } else {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = QuestGlassSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Button(
                        onClick = onRequestCameraPermission,
                        colors = ButtonDefaults.buttonColors(containerColor = MetaBlue),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Включить камеру для калибровки")
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CalibrationChoiceButton(
                label = "Зелёный (${settings.greenHue.toInt()}°)",
                dotColor = KeyGreen,
                selected = calibrationTarget == CalibrationTarget.GREEN,
                onClick = {
                    onSetCalibrationTarget(
                        if (calibrationTarget == CalibrationTarget.GREEN) CalibrationTarget.NONE
                        else CalibrationTarget.GREEN
                    )
                },
                tag = "calibrate_green_button",
                modifier = Modifier.weight(1f)
            )
            CalibrationChoiceButton(
                label = "Розовый (${settings.pinkHue.toInt()}°)",
                dotColor = KeyPink,
                selected = calibrationTarget == CalibrationTarget.PINK,
                onClick = {
                    onSetCalibrationTarget(
                        if (calibrationTarget == CalibrationTarget.PINK) CalibrationTarget.NONE
                        else CalibrationTarget.PINK
                    )
                },
                tag = "calibrate_pink_button",
                modifier = Modifier.weight(1f)
            )
        }

        trackingState.lastCalibratedHint?.let { hint ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = KeyGreen, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(hint, style = MaterialTheme.typography.bodySmall, color = KeyGreen)
            }
        }

        QuestSliderRow(
            label = "Чувствительность нажатий (перекрытие)",
            valueText = "${(settings.occlusionSensitivity * 100).toInt()}%",
            value = settings.occlusionSensitivity,
            range = 0.2f..0.9f,
            onValueChange = { v -> onUpdateSettings { it.copy(occlusionSensitivity = v) } }
        )

        TextButton(
            onClick = onResetCalibration,
            modifier = Modifier
                .align(Alignment.End)
                .height(48.dp)
                .testTag("reset_calibration_button")
        ) {
            Icon(Icons.Outlined.Refresh, contentDescription = null, tint = QuestTextSecondary, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Сбросить цвета", color = QuestTextSecondary)
        }
    }
}

@Composable
private fun SettingsTabContent(
    settings: VrSettings,
    onUpdateSettings: ((VrSettings) -> VrSettings) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        QuestToggleRow(
            title = "Гироскоп (обзор головой)",
            subtitle = "Поворот камеры наклоном смартфона",
            checked = settings.useHeadTracking,
            onCheckedChange = { v -> onUpdateSettings { it.copy(useHeadTracking = v) } }
        )
        QuestToggleRow(
            title = "Свечение контура платформы",
            subtitle = "Цвет меняется при ходьбе и трекинге",
            checked = settings.showEdgeGlow,
            onCheckedChange = { v -> onUpdateSettings { it.copy(showEdgeGlow = v) } }
        )
        QuestSliderRow(
            label = "Скорость ходьбы (розовая)",
            valueText = String.format("%.1f м/с", settings.walkSpeed),
            value = settings.walkSpeed,
            range = 1.0f..5.0f,
            onValueChange = { v -> onUpdateSettings { it.copy(walkSpeed = v) } }
        )
        QuestSliderRow(
            label = "Скорость поворота (чёрная)",
            valueText = "${settings.turnSpeed.toInt()}°/с",
            value = settings.turnSpeed,
            range = 30f..130f,
            onValueChange = { v -> onUpdateSettings { it.copy(turnSpeed = v) } }
        )
        QuestSliderRow(
            label = "Межзрачковое расстояние (IPD)",
            valueText = "${(settings.ipdSeparation * 1000).toInt()} мм",
            value = settings.ipdSeparation,
            range = 0.052f..0.076f,
            onValueChange = { v -> onUpdateSettings { it.copy(ipdSeparation = v) } }
        )
        QuestSliderRow(
            label = "Высота глаз над платформой",
            valueText = String.format("%.2f м", settings.eyeHeight),
            value = settings.eyeHeight,
            range = 1.25f..2.10f,
            onValueChange = { v -> onUpdateSettings { it.copy(eyeHeight = v) } }
        )
    }
}

@Composable
private fun QuestSegmentTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .background(if (selected) QuestGlassElevated else Color.Transparent)
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) QuestGlassBorderActive else Color.Transparent,
                shape = RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) IceCyan else QuestTextMuted,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) QuestTextPrimary else QuestTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DockIconButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (active) MetaBlue.copy(alpha = 0.28f) else Color.Transparent)
            .border(
                width = if (active) 1.dp else 0.dp,
                color = if (active) IceCyan else Color.Transparent,
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) IceCyan else QuestTextPrimary,
            modifier = Modifier.size(21.dp)
        )
    }
}

@Composable
private fun QuestQuickTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    active: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(62.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (active) MetaBlue.copy(alpha = 0.28f) else QuestGlassSurface)
            .border(
                width = 1.dp,
                color = if (active) QuestGlassBorderActive else QuestGlassBorder,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) IceCyan else QuestTextSecondary,
            modifier = Modifier.size(21.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = QuestTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (active) IceCyan else QuestTextMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun KeyStatusPill(
    label: String,
    isDown: Boolean,
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .background(
                color = if (isDown) dotColor.copy(alpha = 0.28f) else Color(0x26FFFFFF),
                shape = RoundedCornerShape(50)
            )
            .border(
                width = 1.dp,
                color = if (isDown) dotColor else Color.Transparent,
                shape = RoundedCornerShape(50)
            )
            .padding(horizontal = 6.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .background(if (isDown) dotColor else dotColor.copy(alpha = 0.65f), CircleShape)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isDown) QuestTextPrimary else QuestTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CalibrationChoiceButton(
    label: String,
    dotColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) dotColor.copy(alpha = 0.24f) else QuestGlassSurface)
            .border(
                width = 1.dp,
                color = if (selected) dotColor else QuestGlassBorder,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(dotColor, CircleShape)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = QuestTextPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun QuestSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = QuestTextSecondary)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = IceCyan)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = QuestTextPrimary,
                activeTrackColor = MetaBlue,
                inactiveTrackColor = Color(0x44FFFFFF)
            )
        )
    }
}

@Composable
private fun QuestToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = QuestTextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = QuestTextMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = QuestTextPrimary,
                checkedTrackColor = MetaBlue,
                uncheckedThumbColor = QuestTextSecondary,
                uncheckedTrackColor = Color(0x33FFFFFF)
            )
        )
    }
}
