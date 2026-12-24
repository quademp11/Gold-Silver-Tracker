package com.quademp11.goldsilvertracker.overlay

import android.content.Context
import com.quademp11.goldsilvertracker.data.model.Currency
import com.quademp11.goldsilvertracker.data.model.Market
import kotlin.math.abs

enum class OverlayMode { OFF, BUBBLE, EXPANDED }

enum class OverlaySize(val scale: Float, val label: String) {
    SMALL(0.86f, "Small"),
    MEDIUM(1.0f, "Medium"),
    LARGE(1.18f, "Large");

    companion object {
        fun fromScale(scale: Float): OverlaySize =
            entries.minByOrNull { abs(it.scale - scale) } ?: MEDIUM
    }
}

object OverlayPrefs {
    const val PREFS_NAME = "overlay_prefs"
    const val KEY_ENABLED = "enabled"
    const val KEY_MODE = "mode"
    const val KEY_X = "x"
    const val KEY_Y = "y"
    const val KEY_ALPHA = "alpha"
    const val KEY_SIZE = "size"
    const val KEY_DEFAULT_EXPANDED = "default_expanded"
    const val KEY_MARKET = "market"
    const val KEY_DISPLAY_CURRENCY = "display_currency"
    const val KEY_SHOW_GOLD = "show_gold"
    const val KEY_SHOW_SILVER = "show_silver"
    const val KEY_SHOW_PORTFOLIO = "show_portfolio"
    const val KEY_SHOW_PL = "show_pl"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean(KEY_ENABLED, value).apply()

    fun mode(context: Context): OverlayMode =
        try {
            OverlayMode.valueOf(prefs(context).getString(KEY_MODE, OverlayMode.OFF.name)!!)
        } catch (e: Exception) {
            OverlayMode.OFF
        }

    fun setMode(context: Context, mode: OverlayMode) =
        prefs(context).edit().putString(KEY_MODE, mode.name).apply()

    fun position(context: Context): Pair<Int, Int> {
        val p = prefs(context)
        return p.getInt(KEY_X, 100) to p.getInt(KEY_Y, 100)
    }

    fun setPosition(context: Context, x: Int, y: Int) =
        prefs(context).edit().putInt(KEY_X, x).putInt(KEY_Y, y).apply()

    fun alpha(context: Context): Float =
        prefs(context).getFloat(KEY_ALPHA, 0.96f).coerceIn(0.3f, 1f)

    fun setAlpha(context: Context, value: Float) =
        prefs(context).edit().putFloat(KEY_ALPHA, value.coerceIn(0.3f, 1f)).apply()

    /** Scale factor kept for backward compatibility with older backups. */
    fun size(context: Context): Float =
        prefs(context).getFloat(KEY_SIZE, 1.0f).coerceIn(0.7f, 1.4f)

    fun setSize(context: Context, value: Float) =
        prefs(context).edit().putFloat(KEY_SIZE, value.coerceIn(0.7f, 1.4f)).apply()

    fun sizePreset(context: Context): OverlaySize = OverlaySize.fromScale(size(context))

    fun setSizePreset(context: Context, preset: OverlaySize) = setSize(context, preset.scale)

    fun defaultExpanded(context: Context): Boolean =
        prefs(context).getBoolean(KEY_DEFAULT_EXPANDED, false)

    fun setDefaultExpanded(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean(KEY_DEFAULT_EXPANDED, value).apply()

    fun market(context: Context): Market =
        runCatching {
            Market.valueOf(prefs(context).getString(KEY_MARKET, Market.PAKISTAN_LOCAL.name)!!)
        }.getOrDefault(Market.PAKISTAN_LOCAL)

    fun setMarket(context: Context, market: Market) =
        prefs(context).edit().putString(KEY_MARKET, market.name).apply()

    fun displayCurrency(context: Context): Currency =
        runCatching {
            Currency.valueOf(prefs(context).getString(KEY_DISPLAY_CURRENCY, Currency.PKR.name)!!)
        }.getOrDefault(Currency.PKR)

    fun setDisplayCurrency(context: Context, currency: Currency) =
        prefs(context).edit().putString(KEY_DISPLAY_CURRENCY, currency.name).apply()

    fun showGold(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SHOW_GOLD, true)

    fun setShowGold(context: Context, v: Boolean) =
        prefs(context).edit().putBoolean(KEY_SHOW_GOLD, v).apply()

    fun showSilver(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SHOW_SILVER, true)

    fun setShowSilver(context: Context, v: Boolean) =
        prefs(context).edit().putBoolean(KEY_SHOW_SILVER, v).apply()

    fun showPortfolio(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SHOW_PORTFOLIO, true)

    fun setShowPortfolio(context: Context, v: Boolean) =
        prefs(context).edit().putBoolean(KEY_SHOW_PORTFOLIO, v).apply()

    fun showPl(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SHOW_PL, true)

    fun setShowPl(context: Context, v: Boolean) =
        prefs(context).edit().putBoolean(KEY_SHOW_PL, v).apply()
}
