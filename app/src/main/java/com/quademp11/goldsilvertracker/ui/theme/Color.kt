package com.quademp11.goldsilvertracker.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Official brand palette
val EmeraldPrimary = Color(0xFF06291D)
val EmeraldSecondary = Color(0xFF102F25)
val MetallicGold = Color(0xFFD5A936)
val LightGold = Color(0xFFF5C84C)
val SilverMetal = Color(0xFFC8D0D5)
val WarmIvory = Color(0xFFF5F1E7)
val ProfitGreen = Color(0xFF20B875)
val LossRed = Color(0xFFD95757)
val BrandWhite = Color(0xFFFFFFFF)

// Compatibility aliases used by the existing UI
val GoldPrimary = MetallicGold
val GoldOnPrimary = BrandWhite
val GoldContainer = LightGold
val GoldOnContainer = EmeraldPrimary
val GoldDark = LightGold

val SilverSecondary = SilverMetal
val SilverContainer = Color(0xFFE5E9EC)
val SilverOnContainer = EmeraldPrimary
val SilverDark = SilverMetal

val AppBackgroundLight = WarmIvory
val AppSurfaceLight = BrandWhite
val AppBackgroundDark = EmeraldPrimary
val AppSurfaceDark = EmeraldSecondary

val PositiveGreen = ProfitGreen
val NegativeRed = LossRed
val PositiveGreenDark = ProfitGreen
val NegativeRedDark = LossRed

val HeroTop = EmeraldPrimary
val HeroBottom = EmeraldSecondary
val HeroBorder = MetallicGold
val HeroText = WarmIvory
val HeroMuted = SilverMetal

val LightBorder = Color(0xFFD9D2C3)
val DarkBorder = Color(0xFF1F3B31)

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
    onSilver = EmeraldPrimary,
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
    onGold = EmeraldPrimary,
    goldSoft = Color(0xFF3B3117),
    silver = SilverDark,
    onSilver = EmeraldPrimary,
    silverSoft = Color(0xFF1F3B31),
    positive = PositiveGreenDark,
    negative = NegativeRedDark,
    border = DarkBorder,
    elevatedSurface = AppSurfaceDark,
    heroGradient = listOf(EmeraldPrimary, EmeraldSecondary),
    onHero = WarmIvory,
    onHeroMuted = SilverMetal
)

val LocalAppColors = staticCompositionLocalOf { LightAppColors }

val AppThemeColors: AppColors
    @ReadOnlyComposable
    @androidx.compose.runtime.Composable
    get() = LocalAppColors.current
