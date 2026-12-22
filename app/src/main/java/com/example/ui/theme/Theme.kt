package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val KarenDarkColorScheme = darkColorScheme(
    primary = PhosphorLime,
    onPrimary = OceanicVoid,
    primaryContainer = PhosphorLimeDim.copy(alpha = 0.28f),
    onPrimaryContainer = PhosphorLime,
    secondary = BioCyan,
    onSecondary = OceanicVoid,
    secondaryContainer = SteelElevated,
    onSecondaryContainer = BioCyan,
    tertiary = SarcasticAmber,
    onTertiary = OceanicVoid,
    tertiaryContainer = SarcasticAmber.copy(alpha = 0.16f),
    onTertiaryContainer = SarcasticAmber,
    background = OceanicVoid,
    onBackground = TextPrimary,
    surface = SteelChassis,
    onSurface = TextPrimary,
    surfaceVariant = SteelElevated,
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle,
    outlineVariant = SteelBezel,
    error = CriticalCoral,
    onError = OceanicVoid,
    errorContainer = CriticalCoral.copy(alpha = 0.18f),
    onErrorContainer = CriticalCoral,
)

private val KarenShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun KarenOsTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = KarenDarkColorScheme,
        typography = KarenTypography,
        shapes = KarenShapes,
        content = content,
    )
}
