package com.quademp11.goldsilvertracker.overlay

import android.content.Context

enum class OverlayMode { OFF, BUBBLE, EXPANDED }

object OverlayPrefs {
    private const val PREFS = "overlay_prefs"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_MODE = "mode"
    private const val KEY_X = "x"
    private const val KEY_Y = "y"
    private const val KEY_ALPHA = "alpha"
    private const val KEY_SIZE = "size"
    private const val KEY_SHOW_GOLD = "show_gold"
    private const val KEY_SHOW_SILVER = "show_silver"
    private const val KEY_SHOW_PORTFOLIO = "show_portfolio"
    private const val KEY_SHOW_PL = "show_pl"

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, value: Boolean) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_ENABLED, value).apply()

    fun mode(context: Context): OverlayMode =
        try { OverlayMode.valueOf(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_MODE, OverlayMode.OFF.name)!!) }
        catch (e: Exception) { OverlayMode.OFF }

    fun setMode(context: Context, mode: OverlayMode) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_MODE, mode.name).apply()

    fun position(context: Context): Pair<Int, Int> {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return p.getInt(KEY_X, 100) to p.getInt(KEY_Y, 100)
    }

    fun setPosition(context: Context, x: Int, y: Int) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_X, x).putInt(KEY_Y, y).apply()

    fun alpha(context: Context): Float =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getFloat(KEY_ALPHA, 0.9f)

    fun setAlpha(context: Context, value: Float) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putFloat(KEY_ALPHA, value).apply()

    fun size(context: Context): Float =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getFloat(KEY_SIZE, 1.0f)

    fun setSize(context: Context, value: Float) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putFloat(KEY_SIZE, value).apply()

    fun showGold(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_SHOW_GOLD, true)

    fun setShowGold(context: Context, v: Boolean) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_SHOW_GOLD, v).apply()

    fun showSilver(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_SHOW_SILVER, true)

    fun setShowSilver(context: Context, v: Boolean) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_SHOW_SILVER, v).apply()

    fun showPortfolio(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_SHOW_PORTFOLIO, true)

    fun setShowPortfolio(context: Context, v: Boolean) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_SHOW_PORTFOLIO, v).apply()

    fun showPl(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_SHOW_PL, true)

    fun setShowPl(context: Context, v: Boolean) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_SHOW_PL, v).apply()
}