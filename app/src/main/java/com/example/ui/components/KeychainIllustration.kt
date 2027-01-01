package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.tracking.KeyId
import com.example.tracking.KeychainTrackingState
import com.example.ui.theme.IceCyan
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.KeyBlack
import com.example.ui.theme.KeyBlackEdge
import com.example.ui.theme.KeyGreen
import com.example.ui.theme.KeyPink
import com.example.ui.theme.KeyWhite
import com.example.ui.theme.KeyWhiteEdge
import com.example.ui.theme.QuestTextPrimary
import com.example.ui.theme.QuestTextSecondary

/**
 * Custom vector illustration matching the user's 4-key transparent mechanical switch keychain:
 * White (clear) -> Black (smoke) -> Pink (coral) -> Green (emerald), with blue switch stems.
 */
@Composable
fun KeychainDiagram(
    trackingState: KeychainTrackingState? = null,
    darkLabels: Boolean = false,
    showLegend: Boolean = true,
    keySize: Dp = 56.dp,
    modifier: Modifier = Modifier
) {
    val labelColor = if (darkLabels) QuestTextPrimary else InkPrimary
    val subColor = if (darkLabels) QuestTextSecondary else InkSecondary

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            // Subtle keychain clasp ring on the White key side
            Canvas(modifier = Modifier.size(width = 20.dp, height = keySize)) {
                val cy = size.height * 0.56f
                drawCircle(
                    color = if (darkLabels) Color(0xFF94A3B8) else Color(0xFF64748B),
                    radius = 7.dp.toPx(),
                    center = Offset(size.width * 0.48f, cy),
                    style = Stroke(width = 2.5.dp.toPx())
                )
                drawLine(
                    color = if (darkLabels) Color(0xFF94A3B8) else Color(0xFF64748B),
                    start = Offset(size.width * 0.72f, cy),
                    end = Offset(size.width, cy),
                    strokeWidth = 2.5.dp.toPx()
                )
            }

            // Acrylic housing bar holding the 4 transparent mechanical switches
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (darkLabels) Color(0x33FFFFFF) else Color(0x66CBD5E1),
                modifier = Modifier.padding(2.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val keys = listOf(
                        Triple(KeyId.WHITE, KeyWhite, KeyWhiteEdge),
                        Triple(KeyId.BLACK, KeyBlack, KeyBlackEdge),
                        Triple(KeyId.PINK, KeyPink, Color(0xFFBE185D)),
                        Triple(KeyId.GREEN, KeyGreen, Color(0xFF15803D))
                    )
                    keys.forEach { (id, fill, edge) ->
                        val kp = trackingState?.keypointFor(id)
                        val isDown = kp?.isDown == true
                        val pressOffset by animateDpAsState(
                            targetValue = if (isDown) 4.dp else 0.dp,
                            animationSpec = spring(stiffness = 700f),
                            label = "key_press_${id.name}"
                        )
                        Box(
                            modifier = Modifier
                                .size(width = keySize, height = keySize * 1.06f),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .size(width = keySize, height = keySize * 1.06f)
                                    .offset(y = pressOffset)
                            ) {
                                val w = size.width
                                val h = size.height
                                // Clear acrylic base socket
                                drawRoundRect(
                                    color = Color(0x45FFFFFF),
                                    topLeft = Offset(w * 0.04f, h * 0.56f),
                                    size = Size(w * 0.92f, h * 0.40f),
                                    cornerRadius = CornerRadius(6.dp.toPx())
                                )
                                // Metal contact disc underneath
                                drawOval(
                                    color = Color(0xFF94A3B8),
                                    topLeft = Offset(w * 0.25f, h * 0.72f),
                                    size = Size(w * 0.50f, h * 0.16f)
                                )
                                // Sky-blue mechanical switch stem inside housing
                                drawRoundRect(
                                    color = IceCyan,
                                    topLeft = Offset(w * 0.34f, h * 0.34f),
                                    size = Size(w * 0.32f, h * 0.30f),
                                    cornerRadius = CornerRadius(3.dp.toPx())
                                )
                                // Translucent colored keycap dome
                                drawRoundRect(
                                    color = fill.copy(alpha = if (id == KeyId.WHITE) 0.88f else 0.82f),
                                    topLeft = Offset(w * 0.06f, h * 0.08f),
                                    size = Size(w * 0.88f, h * 0.56f),
                                    cornerRadius = CornerRadius(10.dp.toPx())
                                )
                                // Keycap top highlight
                                drawRoundRect(
                                    color = Color.White.copy(alpha = if (isDown) 0.6f else 0.34f),
                                    topLeft = Offset(w * 0.16f, h * 0.15f),
                                    size = Size(w * 0.68f, h * 0.16f),
                                    cornerRadius = CornerRadius(5.dp.toPx())
                                )
                                // Outer luminous rim when pressed
                                drawRoundRect(
                                    color = if (isDown) IceCyan else edge.copy(alpha = 0.78f),
                                    topLeft = Offset(w * 0.06f, h * 0.08f),
                                    size = Size(w * 0.88f, h * 0.56f),
                                    cornerRadius = CornerRadius(10.dp.toPx()),
                                    style = Stroke(width = if (isDown) 2.5.dp.toPx() else 1.4.dp.toPx())
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showLegend) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val legends = listOf(
                    Triple("Белая", "Меню", KeyId.WHITE),
                    Triple("Чёрная", "Поворот", KeyId.BLACK),
                    Triple("Розовая", "Ходьба", KeyId.PINK),
                    Triple("Зелёная", "Луч/клик", KeyId.GREEN)
                )
                legends.forEach { (title, role, id) ->
                    val isDown = trackingState?.keypointFor(id)?.isDown == true
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isDown) FontWeight.Bold else FontWeight.SemiBold
                            ),
                            color = if (isDown) IceCyan else labelColor,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = role,
                            style = MaterialTheme.typography.bodySmall,
                            color = subColor,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
