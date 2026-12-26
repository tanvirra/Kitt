package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val KittDarkColorScheme = darkColorScheme(
    primary = KittCrimson,
    onPrimary = CockpitVoid,
    primaryContainer = KittCrimsonDim,
    onPrimaryContainer = KittCrimsonHot,
    secondary = KittAmber,
    onSecondary = CockpitVoid,
    secondaryContainer = KittAmberDim,
    onSecondaryContainer = KittAmber,
    background = CockpitVoid,
    onBackground = HudTextPrimary,
    surface = BezelInner,
    onSurface = HudTextPrimary,
    surfaceVariant = BezelMid,
    onSurfaceVariant = HudTextSecondary,
    outline = DividerMetal,
    outlineVariant = DividerSubtle,
    error = KittCrimsonBright,
    onError = CockpitVoid
)

private val KittShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(16.dp)
)

@Composable
fun KittVoiceboxTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KittDarkColorScheme,
        typography = KittTypography,
        shapes = KittShapes,
        content = content
    )
}
