package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.KeychainDiagram
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.KeyBlack
import com.example.ui.theme.KeyGreen
import com.example.ui.theme.KeyPink
import com.example.ui.theme.KeyWhite
import com.example.ui.theme.KeyWhiteEdge
import com.example.ui.theme.LightOutline
import com.example.ui.theme.MetaBlue
import com.example.ui.theme.SkyHorizon
import com.example.ui.theme.SkyMid
import com.example.ui.theme.SkyZenith

@Composable
fun WelcomeScreen(
    isCameraGranted: Boolean,
    cameraDeniedOnce: Boolean,
    onRequestCamera: () -> Unit,
    onOpenSettings: () -> Unit,
    onEnterVr: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(SkyZenith, SkyMid, SkyHorizon)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.border(1.dp, LightOutline.copy(alpha = 0.6f), RoundedCornerShape(50))
            ) {
                Text(
                    text = "Horizon Light • CameraX 3DOF",
                    style = MaterialTheme.typography.labelMedium,
                    color = MetaBlue,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "KeyVR",
                style = MaterialTheme.typography.displaySmall,
                color = InkPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Оптический мобильный VR с трекингом 4-кнопочного брелока и стеклянным меню в стиле Meta Quest 3S",
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Hero Keychain Illustration Card
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color.White.copy(alpha = 0.90f),
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color.White, RoundedCornerShape(28.dp))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    KeychainDiagram(
                        darkLabels = false,
                        showLegend = true,
                        keySize = 54.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Compact Role Breakdown Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White.copy(alpha = 0.78f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, LightOutline.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KeyRoleRow(KeyGreen, "Зелёная клавиша", "Направляет 3D-луч; нажатие делает клик")
                    KeyRoleRow(KeyPink, "Розовая клавиша", "Удерживайте для ходьбы по лучу")
                    KeyRoleRow(KeyBlack, "Чёрная клавиша", "Плавный поворот и активный трекинг брелока")
                    KeyRoleRow(KeyWhite, "Белая клавиша", "Открывает меню Meta Quest 3S", KeyWhiteEdge)
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            if (isCameraGranted) {
                Button(
                    onClick = onEnterVr,
                    colors = ButtonDefaults.buttonColors(containerColor = MetaBlue),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("enter_vr_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Войти на платформу", style = MaterialTheme.typography.titleSmall)
                }
            } else {
                Text(
                    text = if (cameraDeniedOnce) {
                        "Доступ к камере отклонён. Откройте настройки для трекинга брелока или войдите с экранным пультом."
                    } else {
                        "Камера нужна для отслеживания цветных колпачков брелока и распознавания нажатий в реальном времени."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onRequestCamera,
                    colors = ButtonDefaults.buttonColors(containerColor = MetaBlue),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("grant_camera_button")
                ) {
                    Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Разрешить камеру", style = MaterialTheme.typography.titleSmall)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                ) {
                    if (cameraDeniedOnce) {
                        TextButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("open_app_settings_button")
                        ) {
                            Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Настройки")
                        }
                    }
                    OutlinedButton(
                        onClick = onEnterVr,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("continue_without_camera_button")
                    ) {
                        Text("Войти без камеры")
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyRoleRow(
    color: Color,
    title: String,
    description: String,
    borderColor: Color = Color.Transparent
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .background(color, CircleShape)
                .border(1.dp, borderColor, CircleShape)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
            Text(description, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
        }
    }
}
