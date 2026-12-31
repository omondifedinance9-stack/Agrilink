package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = ForestPrimary,
    onPrimary = Color.White,
    primaryContainer = ForestContainer,
    onPrimaryContainer = OnForestContainer,
    secondary = HarvestAmber,
    onSecondary = Color.White,
    secondaryContainer = HarvestAmberContainer,
    onSecondaryContainer = OnHarvestAmberContainer,
    tertiary = Terracotta,
    onTertiary = Color.White,
    tertiaryContainer = TerracottaContainer,
    onTertiaryContainer = OnTerracottaContainer,
    background = LinenBackground,
    onBackground = InkPrimary,
    surface = IvorySurface,
    onSurface = InkPrimary,
    surfaceVariant = SoftSageSurface,
    onSurfaceVariant = InkSecondary,
    outline = SurfaceBorder,
    outlineVariant = SoftSageSurface,
    error = ErrorCrimson,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = InkPrimary
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkForestPrimary,
    onPrimary = Color(0xFF062916),
    primaryContainer = DarkForestContainer,
    onPrimaryContainer = DarkOnForestContainer,
    secondary = DarkAmber,
    onSecondary = Color(0xFF2B1900),
    secondaryContainer = DarkAmberContainer,
    onSecondaryContainer = Color(0xFFFFDEA8),
    tertiary = DarkTerracotta,
    onTertiary = Color(0xFF3E1608),
    tertiaryContainer = Color(0xFF5C2412),
    onTertiaryContainer = Color(0xFFFFDBD0),
    background = DarkPineBackground,
    onBackground = DarkInkPrimary,
    surface = DarkPineSurface,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkPineSurfaceHigh,
    onSurfaceVariant = DarkInkSecondary,
    outline = DarkOutline,
    outlineVariant = DarkPineSurfaceHigh,
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410)
)

val AgrilinkShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AgrilinkTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AgrilinkTypography,
        shapes = AgrilinkShapes,
        content = content
    )
}
