package com.quademp11.goldsilvertracker.ui.format

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Formats money, percentages, weights and timestamps. A null value always
 * becomes the placeholder, so the UI never shows an invented rate.
 */
object PriceFormatter {

    const val PLACEHOLDER = "\u2014"
    const val GRAMS_PER_TOLA = 11.6638038

    fun formatAmount(
        value: Double?,
        currencyCode: String?,
        locale: Locale = Locale.getDefault()
    ): String {
        if (value == null) return PLACEHOLDER
        val number = NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
            isGroupingUsed = true
        }
        val text = number.format(value)
        return if (currencyCode.isNullOrBlank()) text else "$currencyCode $text"
    }

    /** One entry per currency, for example "PKR 1,000.00 · USD 25.00". */
    fun formatCostByCurrency(
        costs: Map<String, Double>,
        locale: Locale = Locale.getDefault()
    ): String {
        val active = costs.filterValues { it > 0.0 }.toSortedMap()
        if (active.isEmpty()) return PLACEHOLDER
        return active.entries.joinToString(" \u00b7 ") { (code, value) ->
            formatAmount(value, code, locale)
        }
    }

    fun formatPercent(value: Double?, locale: Locale = Locale.getDefault()): String {
        if (value == null) return PLACEHOLDER
        val number = NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        val sign = if (value > 0) "+" else ""
        return "$sign${number.format(value)}%"
    }

    fun formatGrams(
        grams: Double?,
        decimals: Int = 3,
        locale: Locale = Locale.getDefault()
    ): String {
        if (grams == null) return PLACEHOLDER
        val number = NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = decimals
            maximumFractionDigits = decimals
            isGroupingUsed = true
        }
        return "${number.format(grams)} g"
    }

    fun formatWeight(
        value: Double?,
        unitLabel: String,
        decimals: Int = 3,
        locale: Locale = Locale.getDefault()
    ): String {
        if (value == null) return PLACEHOLDER
        val number = NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = decimals
            maximumFractionDigits = decimals
            isGroupingUsed = true
        }
        return "${number.format(value)} $unitLabel"
    }

    fun formatTimestamp(
        epochMillis: Long?,
        locale: Locale = Locale.getDefault(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): String? {
        if (epochMillis == null) return null
        val formatter = SimpleDateFormat("d MMM, h:mm a", locale).apply {
            this.timeZone = timeZone
        }
        return formatter.format(Date(epochMillis))
    }

    fun pricePerTola(pricePerGram: Double?): Double? =
        pricePerGram?.let { it * GRAMS_PER_TOLA }
}
