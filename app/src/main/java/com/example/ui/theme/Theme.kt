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

enum class ThemeMode {
    DARK,
    LIGHT,
    SYSTEM
}

private val EarnVerseDarkColorScheme = darkColorScheme(
    primary = VioletBright,
    onPrimary = Color(0xFF140736),
    primaryContainer = VioletContainer,
    onPrimaryContainer = Color(0xFFEDE9FE),
    secondary = CyanBright,
    onSecondary = Color(0xFF04222A),
    secondaryContainer = CyanContainer,
    onSecondaryContainer = Color(0xFFCFFAFE),
    tertiary = GoldCoin,
    onTertiary = Color(0xFF2B1800),
    tertiaryContainer = Color(0xFF422600),
    onTertiaryContainer = GoldLight,
    background = NavyDeep,
    onBackground = Color(0xFFF1F5F9),
    surface = NavySurface,
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = NavyCard,
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainerLowest = NavyDeep,
    surfaceContainerLow = NavySurface,
    surfaceContainer = NavyCard,
    surfaceContainerHigh = NavyElevated,
    outline = Color(0xFF334173),
    outlineVariant = Color(0xFF1E2952),
    error = RoseAlert,
    onError = Color.White,
    errorContainer = RoseContainer,
    onErrorContainer = Color(0xFFFFD9DF)
)

private val EarnVerseLightColorScheme = lightColorScheme(
    primary = VioletPrimary,
    onPrimary = Color.White,
    primaryContainer = LightVioletContainer,
    onPrimaryContainer = Color(0xFF2E1065),
    secondary = CyanAccent,
    onSecondary = Color.White,
    secondaryContainer = LightCyanContainer,
    onSecondaryContainer = Color(0xFF083344),
    tertiary = GoldCoin,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF451A03),
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = Color(0xFFF8FAFF),
    surfaceContainer = LightSurfaceVariant,
    surfaceContainerHigh = Color(0xFFDCE3F3),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
    error = RoseAlert,
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF881337)
)

val EarnVerseShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun EarnVerseTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDark) EarnVerseDarkColorScheme else EarnVerseLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = EarnVerseTypography,
        shapes = EarnVerseShapes,
        content = content
    )
}
