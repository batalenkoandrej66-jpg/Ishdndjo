package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val KeyVrLightColorScheme = lightColorScheme(
    primary = MetaBlue,
    onPrimary = KeyWhite,
    primaryContainer = SoftBlueContainer,
    onPrimaryContainer = InkPrimary,
    secondary = IceCyan,
    onSecondary = InkPrimary,
    tertiary = KeyPink,
    background = SkyZenith,
    onBackground = InkPrimary,
    surface = LightSurface,
    onSurface = InkPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = LightOutline,
    outlineVariant = PlatformEdge
)

val KeyVrShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun KeyVrTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = KeyVrLightColorScheme,
        typography = KeyVrTypography,
        shapes = KeyVrShapes,
        content = content
    )
}
