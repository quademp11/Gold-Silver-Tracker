package com.quademp11.goldsilvertracker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = BrandWhite,
    primaryContainer = WarmIvory,
    onPrimaryContainer = EmeraldPrimary,
    secondary = MetallicGold,
    onSecondary = EmeraldPrimary,
    secondaryContainer = LightGold,
    onSecondaryContainer = EmeraldPrimary,
    tertiary = SilverMetal,
    background = WarmIvory,
    onBackground = EmeraldPrimary,
    surface = BrandWhite,
    onSurface = EmeraldPrimary,
    surfaceVariant = Color(0xFFE8E2D6),
    onSurfaceVariant = EmeraldSecondary,
    outline = MetallicGold,
    outlineVariant = LightBorder,
    error = LossRed,
    onError = BrandWhite
)

private val DarkColors = darkColorScheme(
    primary = LightGold,
    onPrimary = EmeraldPrimary,
    primaryContainer = EmeraldSecondary,
    onPrimaryContainer = WarmIvory,
    secondary = MetallicGold,
    onSecondary = EmeraldPrimary,
    secondaryContainer = EmeraldSecondary,
    onSecondaryContainer = WarmIvory,
    tertiary = SilverMetal,
    background = EmeraldPrimary,
    onBackground = WarmIvory,
    surface = EmeraldSecondary,
    onSurface = WarmIvory,
    surfaceVariant = Color(0xFF1A3A2E),
    onSurfaceVariant = SilverMetal,
    outline = MetallicGold,
    outlineVariant = DarkBorder,
    error = LossRed,
    onError = BrandWhite
)

@Composable
fun GoldSilverTrackerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val appColors = if (darkTheme) DarkAppColors else LightAppColors

    CompositionLocalProvider(LocalAppColors provides appColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content
        )
    }
}
