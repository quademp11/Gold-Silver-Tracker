package com.quademp11.goldsilvertracker.ui.format

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Calendar day helpers. Purchase dates are stored as a day number so they do
 * not shift with time zones.
 */
object DateUtils {

    const val MILLIS_PER_DAY = 86_400_000L

    fun todayEpochDay(nowMillis: Long = System.currentTimeMillis()): Long {
        val local = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                local.get(Calendar.YEAR),
                local.get(Calendar.MONTH),
                local.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
        }
        return utc.timeInMillis / MILLIS_PER_DAY
    }

    fun toEpochDay(utcMillis: Long): Long = utcMillis / MILLIS_PER_DAY

    fun toUtcMillis(epochDay: Long): Long = epochDay * MILLIS_PER_DAY

    fun formatDay(epochDay: Long, locale: Locale = Locale.getDefault()): String {
        val formatter = SimpleDateFormat("d MMM yyyy", locale).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return formatter.format(Date(toUtcMillis(epochDay)))
    }
}
