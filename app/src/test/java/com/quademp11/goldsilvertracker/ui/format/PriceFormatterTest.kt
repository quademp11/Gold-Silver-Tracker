package com.quademp11.goldsilvertracker.ui.format

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale
import java.util.TimeZone

class PriceFormatterTest {

    @Test
    fun `missing amount shows placeholder`() {
        assertEquals("\u2014", PriceFormatter.formatAmount(null, "PKR", Locale.US))
    }

    @Test
    fun `amount shows currency and grouping`() {
        assertEquals("PKR 1,234.50", PriceFormatter.formatAmount(1234.5, "PKR", Locale.US))
    }

    @Test
    fun `missing percent shows placeholder`() {
        assertEquals("\u2014", PriceFormatter.formatPercent(null, Locale.US))
    }

    @Test
    fun `percent keeps its sign`() {
        assertEquals("+1.25%", PriceFormatter.formatPercent(1.25, Locale.US))
        assertEquals("-0.40%", PriceFormatter.formatPercent(-0.4, Locale.US))
    }

    @Test
    fun `missing timestamp stays null`() {
        assertNull(PriceFormatter.formatTimestamp(null, Locale.US, TimeZone.getTimeZone("UTC")))
    }

    @Test
    fun `timestamp is formatted with date and time`() {
        assertEquals(
            "1 Jan, 12:00 AM",
            PriceFormatter.formatTimestamp(0L, Locale.US, TimeZone.getTimeZone("UTC"))
        )
    }

    @Test
    fun `tola value uses the standard weight`() {
        assertEquals(116.638, PriceFormatter.pricePerTola(10.0)!!, 0.0005)
        assertNull(PriceFormatter.pricePerTola(null))
    }
}
