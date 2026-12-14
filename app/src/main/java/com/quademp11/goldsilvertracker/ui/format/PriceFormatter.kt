package com.quademp11.goldsilvertracker.ui.format

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Formats money, percentages and timestamps. A null value always becomes the
 * placeholder, so the UI never shows an invented rate.
 */
object PriceFormatter {

    const val PLACEHOLDER = "\u2014"
    const val GRAMS_PER_TOLA = 11.6638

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

    fun formatPercent(value: Double?, locale: Locale = Locale.getDefault()): String {
        if (value == null) return PLACEHOLDER
        val number = NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        val sign = if (value > 0) "+" else ""
        return "$sign${number.format(value)}%"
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
