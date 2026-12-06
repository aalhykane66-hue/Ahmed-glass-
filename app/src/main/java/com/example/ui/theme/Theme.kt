package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val AhmedGlassColorScheme = darkColorScheme(
    primary = GlassBluePrimary,
    onPrimary = GlassBlueOnPrimary,
    primaryContainer = GlassBlueContainer,
    onPrimaryContainer = GlassBlueOnContainer,
    secondary = GlassElectricBlue,
    onSecondary = Color.White,
    secondaryContainer = GlassCardHigh,
    onSecondaryContainer = GlassTextPrimary,
    tertiary = GlassCyanGlow,
    onTertiary = GlassBlueOnPrimary,
    background = GlassBgDeep,
    onBackground = GlassTextPrimary,
    surface = GlassBgSurface,
    onSurface = GlassTextPrimary,
    surfaceVariant = GlassCardLow,
    onSurfaceVariant = GlassTextSecondary,
    surfaceContainerLowest = GlassBgDeep,
    surfaceContainerLow = GlassBgSurface,
    surfaceContainer = GlassCardLow,
    surfaceContainerHigh = GlassCardHigh,
    surfaceContainerHighest = GlassCardHighest,
    outline = GlassOutline,
    outlineVariant = GlassOutlineSubtle,
    error = UnassignedRed,
    onError = Color(0xFF450A0A),
    errorContainer = UnassignedRedBg,
    onErrorContainer = Color(0xFFFECACA)
)

private val AhmedGlassShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AhmedGlassTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AhmedGlassColorScheme,
        typography = AhmedGlassTypography,
        shapes = AhmedGlassShapes,
        content = content
    )
}
