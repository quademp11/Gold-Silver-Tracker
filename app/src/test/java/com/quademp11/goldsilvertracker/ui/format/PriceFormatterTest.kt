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
    fun `costs are grouped per currency`() {
        assertEquals(
            "PKR 1,500.00 \u00b7 USD 25.00",
            PriceFormatter.formatCostByCurrency(
                mapOf("USD" to 25.0, "PKR" to 1500.0),
                Locale.US
            )
        )
        assertEquals("\u2014", PriceFormatter.formatCostByCurrency(emptyMap(), Locale.US))
        assertEquals("\u2014", PriceFormatter.formatCostByCurrency(mapOf("PKR" to 0.0), Locale.US))
    }

    @Test
    fun `grams keep three decimals`() {
        assertEquals("11.664 g", PriceFormatter.formatGrams(11.6638, 3, Locale.US))
        assertEquals("\u2014", PriceFormatter.formatGrams(null, 3, Locale.US))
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
