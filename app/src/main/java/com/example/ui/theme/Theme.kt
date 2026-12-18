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

private val DyeLabLightColorScheme = lightColorScheme(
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
    outlineVariant = Color(0xFFDDE6E2),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
)

private val DyeLabDarkColorScheme = darkColorScheme(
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
    outlineVariant = Color(0xFF283733),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)

val DyeLabShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun DyeLabTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DyeLabDarkColorScheme else DyeLabLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = DyeLabShapes,
        content = content
    )
}
