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

private val DyeProLightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = ForestSecondary,
    onSecondary = Color.White,
    secondaryContainer = ForestContainer,
    onSecondaryContainer = OnForestContainer,
    tertiary = CrimsonAccent,
    onTertiary = Color.White,
    tertiaryContainer = CrimsonContainer,
    onTertiaryContainer = OnCrimsonContainer,
    background = LabBackgroundLight,
    onBackground = LabCharcoal,
    surface = LabSurfaceLight,
    onSurface = LabCharcoal,
    surfaceVariant = LabSurfaceVariantLight,
    onSurfaceVariant = LabCharcoalMuted,
    outline = LabOutlineLight,
    outlineVariant = Color(0xFFE4EEEA),
    error = Color(0xFFC4434B),
    onError = Color.White,
    errorContainer = Color(0xFFFEECEE),
    onErrorContainer = Color(0xFF5B161B),
)

private val DyeProDarkColorScheme = darkColorScheme(
    primary = EmeraldPrimaryDark,
    onPrimary = OnEmeraldDark,
    primaryContainer = EmeraldContainerDark,
    onPrimaryContainer = OnEmeraldContainerDark,
    secondary = ForestSecondaryDark,
    onSecondary = OnForestDark,
    secondaryContainer = ForestContainerDark,
    onSecondaryContainer = OnForestContainerDark,
    tertiary = CrimsonAccentDark,
    onTertiary = OnCrimsonDark,
    tertiaryContainer = CrimsonContainerDark,
    onTertiaryContainer = OnCrimsonContainerDark,
    background = LabBackgroundDark,
    onBackground = LabTextDark,
    surface = LabSurfaceDark,
    onSurface = LabTextDark,
    surfaceVariant = LabSurfaceVariantDark,
    onSurfaceVariant = LabTextMutedDark,
    outline = LabOutlineDark,
    outlineVariant = Color(0xFF2B3B36),
    error = Color(0xFFF2A4AB),
    onError = Color(0xFF60141A),
    errorContainer = Color(0xFF7D242C),
    onErrorContainer = Color(0xFFFFDCE0),
)

val DyeProShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun DyeProTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DyeProDarkColorScheme else DyeProLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = DyeProShapes,
        content = content
    )
}
