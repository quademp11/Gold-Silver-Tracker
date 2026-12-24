package com.quademp11.goldsilvertracker.overlay

import com.quademp11.goldsilvertracker.domain.UnitConverter
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/** Compact, predictable display formatting for the floating dashboard. */
object OverlayFormat {
    const val UNAVAILABLE = "Rate unavailable"
    const val PLACEHOLDER = "\u2014"

    fun decimalsFor(currencyCode: String): Int =
        if (currencyCode.equals("PKR", ignoreCase = true)) 0 else 2

    fun money(
        value: Double?,
        currencyCode: String,
        locale: Locale = Locale.getDefault()
    ): String {
        if (value == null) return UNAVAILABLE
        return "$currencyCode ${number(value, decimalsFor(currencyCode), locale)}"
    }

    fun signedMoney(
        value: Double?,
        currencyCode: String,
        locale: Locale = Locale.getDefault()
    ): String {
        if (value == null) return UNAVAILABLE
        val normalized = if (abs(value) < 1e-9) 0.0 else value
        val sign = when {
            normalized > 0.0 -> "+"
            normalized < 0.0 -> "-"
            else -> ""
        }
        return "$sign$currencyCode ${number(abs(normalized), decimalsFor(currencyCode), locale)}"
    }

    fun percent(value: Double?, locale: Locale = Locale.getDefault()): String {
        if (value == null) return PLACEHOLDER
        val normalized = if (abs(value) < 1e-9) 0.0 else value
        val sign = if (normalized > 0.0) "+" else ""
        val nf = NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        return "$sign${nf.format(normalized)}%"
    }

    fun grams(value: Double?, locale: Locale = Locale.getDefault()): String {
        if (value == null) return PLACEHOLDER
        return "${number(value, 3, locale)} g"
    }

    fun tola(grams: Double?, locale: Locale = Locale.getDefault()): String {
        if (grams == null) return PLACEHOLDER
        return "${number(UnitConverter.tolaFromGrams(grams), 3, locale)} tola"
    }

    fun updatedTime(
        epochMillis: Long?,
        nowMillis: Long = System.currentTimeMillis(),
        locale: Locale = Locale.getDefault()
    ): String? {
        if (epochMillis == null) return null
        val pattern = if (isSameLocalDay(epochMillis, nowMillis)) "h:mm a" else "d MMM, h:mm a"
        return SimpleDateFormat(pattern, locale).format(Date(epochMillis))
    }

    private fun isSameLocalDay(a: Long, b: Long): Boolean {
        val ca = Calendar.getInstance().apply { timeInMillis = a }
        val cb = Calendar.getInstance().apply { timeInMillis = b }
        return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR) &&
            ca.get(Calendar.DAY_OF_YEAR) == cb.get(Calendar.DAY_OF_YEAR)
    }

    private fun number(value: Double, decimals: Int, locale: Locale): String {
        val nf = NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = decimals
            maximumFractionDigits = decimals
            isGroupingUsed = true
        }
        return nf.format(value)
    }
}
