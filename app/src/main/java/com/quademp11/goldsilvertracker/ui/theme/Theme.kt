package com.quademp11.goldsilvertracker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = GoldPrimary,
    onPrimary = GoldOnPrimary,
    primaryContainer = GoldContainer,
    onPrimaryContainer = GoldOnContainer,
    secondary = SilverSecondary,
    onSecondary = Color.White,
    secondaryContainer = SilverContainer,
    onSecondaryContainer = SilverOnContainer,
    background = AppBackgroundLight,
    onBackground = Color(0xFF1E1B16),
    surface = AppSurfaceLight,
    onSurface = Color(0xFF1E1B16),
    surfaceVariant = Color(0xFFF1EBE1),
    onSurfaceVariant = Color(0xFF5D5649),
    outline = Color(0xFF8C8474),
    outlineVariant = LightBorder,
    error = NegativeRed,
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = GoldDark,
    onPrimary = Color(0xFF241B00),
    primaryContainer = Color(0xFF3B3117),
    onPrimaryContainer = Color(0xFFF6E3AF),
    secondary = SilverDark,
    onSecondary = Color(0xFF1B1B1F),
    secondaryContainer = Color(0xFF2A2C30),
    onSecondaryContainer = Color(0xFFE4E5E9),
    background = AppBackgroundDark,
    onBackground = Color(0xFFEDE7DC),
    surface = AppSurfaceDark,
    onSurface = Color(0xFFEDE7DC),
    surfaceVariant = Color(0xFF26231D),
    onSurfaceVariant = Color(0xFFBAB2A3),
    outline = Color(0xFF8C8474),
    outlineVariant = DarkBorder,
    error = NegativeRedDark,
    onError = Color(0xFF601410)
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
