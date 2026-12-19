package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ConcertDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = MidnightVoid,
    primaryContainer = ColorContainerCyan,
    onPrimaryContainer = StarWhite,
    secondary = NeonViolet,
    onSecondary = MidnightVoid,
    secondaryContainer = GlassSurfaceElevated,
    onSecondaryContainer = StarWhite,
    tertiary = NeonMagenta,
    onTertiary = MidnightVoid,
    background = MidnightVoid,
    onBackground = StarWhite,
    surface = DeepObsidian,
    onSurface = StarWhite,
    surfaceVariant = GlassSurface,
    onSurfaceVariant = MistSilver,
    outline = HairlineGlow,
    outlineVariant = StageNavy,
    error = StatusMiss,
    onError = MidnightVoid
)

private val ColorContainerCyan
    get() = NeonCyanDeep.copy(alpha = 0.25f)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RhythmPianoTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ConcertDarkColorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
