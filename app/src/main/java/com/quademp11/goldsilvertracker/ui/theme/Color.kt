package com.quademp11.goldsilvertracker.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val GoldPrimary = Color(0xFFB08D2B)
val GoldOnPrimary = Color(0xFFFFFFFF)
val GoldContainer = Color(0xFFF4E3B0)
val GoldOnContainer = Color(0xFF3C2F00)
val GoldDark = Color(0xFFE3C377)

val SilverSecondary = Color(0xFF5F6368)
val SilverContainer = Color(0xFFE2E2E6)
val SilverOnContainer = Color(0xFF1B1B1F)
val SilverDark = Color(0xFFC7CBD1)

val AppBackgroundLight = Color(0xFFFBF7F0)
val AppSurfaceLight = Color(0xFFFFFDF9)
val AppBackgroundDark = Color(0xFF121110)
val AppSurfaceDark = Color(0xFF1B1915)

val PositiveGreen = Color(0xFF1B7F53)
val NegativeRed = Color(0xFFB3261E)
val PositiveGreenDark = Color(0xFF5FD39A)
val NegativeRedDark = Color(0xFFF2B8B5)

val HeroTop = Color(0xFF26200F)
val HeroBottom = Color(0xFF16130C)
val HeroBorder = Color(0xFF3B321D)
val HeroText = Color(0xFFF8F2E4)
val HeroMuted = Color(0xFFCFC2A6)

val LightBorder = Color(0xFFE8E1D4)
val DarkBorder = Color(0xFF2F2B23)

/**
 * Extra colours that Material 3 has no slot for: metal accents, profit and loss
 * shades, and the dark hero card used by the portfolio overview.
 */
@Immutable
data class AppColors(
    val gold: Color,
    val onGold: Color,
    val goldSoft: Color,
    val silver: Color,
    val onSilver: Color,
    val silverSoft: Color,
    val positive: Color,
    val negative: Color,
    val border: Color,
    val elevatedSurface: Color,
    val heroGradient: List<Color>,
    val onHero: Color,
    val onHeroMuted: Color
)

val LightAppColors = AppColors(
    gold = GoldPrimary,
    onGold = GoldOnPrimary,
    goldSoft = GoldContainer,
    silver = SilverSecondary,
    onSilver = Color.White,
    silverSoft = SilverContainer,
    positive = PositiveGreen,
    negative = NegativeRed,
    border = LightBorder,
    elevatedSurface = AppSurfaceLight,
    heroGradient = listOf(HeroTop, HeroBottom),
    onHero = HeroText,
    onHeroMuted = HeroMuted
)

val DarkAppColors = AppColors(
    gold = GoldDark,
    onGold = Color(0xFF221A00),
    goldSoft = Color(0xFF3B3117),
    silver = SilverDark,
    onSilver = Color(0xFF1B1B1F),
    silverSoft = Color(0xFF2A2C30),
    positive = PositiveGreenDark,
    negative = NegativeRedDark,
    border = DarkBorder,
    elevatedSurface = Color(0xFF232019),
    heroGradient = listOf(Color(0xFF2B2414), Color(0xFF17140C)),
    onHero = HeroText,
    onHeroMuted = HeroMuted
)

val LocalAppColors = staticCompositionLocalOf { LightAppColors }

val AppThemeColors: AppColors
    @ReadOnlyComposable
    @androidx.compose.runtime.Composable
    get() = LocalAppColors.current
