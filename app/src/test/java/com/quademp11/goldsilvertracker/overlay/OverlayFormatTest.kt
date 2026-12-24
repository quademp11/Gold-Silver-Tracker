package com.quademp11.goldsilvertracker.overlay

import com.quademp11.goldsilvertracker.domain.UnitConverter
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class OverlayFormatTest {

    private val us = Locale.US

    @Test
    fun `money uses no decimals for pkr and two for usd`() {
        assertEquals("PKR 1,234,567", OverlayFormat.money(1_234_566.6, "PKR", us))
        assertEquals("USD 1,234.50", OverlayFormat.money(1_234.5, "USD", us))
        assertEquals("Rate unavailable", OverlayFormat.money(null, "PKR", us))
    }

    @Test
    fun `signed money shows direction safely`() {
        assertEquals("+PKR 500", OverlayFormat.signedMoney(500.0, "PKR", us))
        assertEquals("-PKR 500", OverlayFormat.signedMoney(-500.0, "PKR", us))
        assertEquals("PKR 0", OverlayFormat.signedMoney(0.0, "PKR", us))
        assertEquals("-USD 10.50", OverlayFormat.signedMoney(-10.5, "USD", us))
        assertEquals("Rate unavailable", OverlayFormat.signedMoney(null, "USD", us))
    }

    @Test
    fun `percent handles null zero and sign`() {
        assertEquals("\u2014", OverlayFormat.percent(null, us))
        assertEquals("+5.00%", OverlayFormat.percent(5.0, us))
        assertEquals("-2.35%", OverlayFormat.percent(-2.345, us))
        assertEquals("0.00%", OverlayFormat.percent(0.0, us))
    }

    @Test
    fun `weights show grams and tola`() {
        assertEquals("11.664 g", OverlayFormat.grams(UnitConverter.GRAMS_PER_TOLA, us))
        assertEquals("1.000 tola", OverlayFormat.tola(UnitConverter.GRAMS_PER_TOLA, us))
        assertEquals("\u2014", OverlayFormat.grams(null, us))
    }
}
