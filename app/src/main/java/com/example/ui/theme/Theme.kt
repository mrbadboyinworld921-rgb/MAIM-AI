package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MaimHudColorScheme = darkColorScheme(
    primary = ArcCyan,
    onPrimary = ObsidianVoid,
    primaryContainer = HoloBlueDeep,
    onPrimaryContainer = IceWhite,
    secondary = HoloBlue,
    onSecondary = IceWhite,
    secondaryContainer = HoloSurfaceElevated,
    onSecondaryContainer = SoftIce,
    tertiary = TacticalAmber,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = IceWhite,
    surface = TelemetrySurface,
    onSurface = IceWhite,
    surfaceVariant = HoloSurfaceElevated,
    onSurfaceVariant = SoftIce,
    outline = CyanBorder,
    outlineVariant = HoloSurfaceHighlight,
    error = CriticalCrimson,
    onError = ObsidianVoid
)

private val MaimHudShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MaimHudTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MaimHudColorScheme,
        typography = Typography,
        shapes = MaimHudShapes,
        content = content
    )
}
