package com.quademp11.goldsilvertracker.domain

// placeholder to keep package; actual tests in data.remote? Use domain package for JUnit.
import com.quademp11.goldsilvertracker.data.remote.MarketPriceProviders
import com.quademp11.goldsilvertracker.data.remote.SarafaRateResponse
import com.quademp11.goldsilvertracker.data.remote.GoldPriceResponse
import com.quademp11.goldsilvertracker.data.remote.GoldPriceSymbol
import com.quademp11.goldsilvertracker.data.remote.ExchangeRateResponse
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.data.model.Currency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Test

class MarketPriceProvidersTest {

    @Test
    fun `sarafa parses gold and silver per gram`() {
        val resp = SarafaRateResponse(gold24Tola = 392736.0, silverTola = 4751.0, updatedAt = "2026-12-15T11:14:17.604Z")
        val prices = MarketPriceProviders.parseSarafa(resp, 1000L)
        assertEquals(2, prices.size)
        val gold = prices.first { it.metal == MetalType.GOLD }
        assertEquals("PKR", gold.currencyCode)
        assertEquals(392736.0 / 11.6638038, gold.pricePerGram!!, 0.001)
        assertEquals(392736.0, gold.pricePerTola!!, 0.001)
    }

    @Test
    fun `sarafa invalid returns empty`() {
        val resp = SarafaRateResponse(gold24Tola = null, silverTola = null)
        val prices = MarketPriceProviders.parseSarafa(resp, 1000L)
        assertTrue(prices.isEmpty())
    }

    @Test
    fun `goldprice parses XAU string and converts units`() {
        val resp = GoldPriceResponse(
            symbols = listOf(
                GoldPriceSymbol(symbol = "XAU", quoteCurrency = "USD", unit = "troy_ounce", price = "4164.22", isStale = false, computedAt = "2026-10-19T12:45:06.720397+00:00")
            ),
            delayedMinutes = 15
        )
        val price = MarketPriceProviders.parseGoldPrice(resp, MetalType.GOLD, 1000L)
        assertEquals("USD", price!!.currencyCode)
        assertEquals(4164.22 / 31.1034768, price.pricePerGram!!, 0.001)
        assertEquals(15, price.delayedMinutes)
    }

    @Test
    fun `goldprice stale invalid price returns null`() {
        val resp = GoldPriceResponse(
            symbols = listOf(
                GoldPriceSymbol(symbol = "XAU", quoteCurrency = "USD", unit = "troy_ounce", price = "0", isStale = true)
            )
        )
        val price = MarketPriceProviders.parseGoldPrice(resp, MetalType.GOLD, 1000L)
        assertNull(price)
    }

    @Test
    fun `exchange rate parses PKR`() {
        val resp = ExchangeRateResponse(result = "success", baseCode = "USD", timeLastUpdateUnix = 100L, rates = mapOf("PKR" to 278.5))
        val snap = MarketPriceProviders.parseExchangeRate(resp)
        assertEquals(Currency.USD, snap!!.from)
        assertEquals(Currency.PKR, snap.to)
        assertEquals(278.5, snap.rate, 0.001)
    }

    @Test
    fun `goldprice prefers USD symbol among multiple`() {
        val resp = GoldPriceResponse(
            symbols = listOf(
                GoldPriceSymbol(symbol = "XAU", quoteCurrency = "AUD", price = "5771.63"),
                GoldPriceSymbol(symbol = "XAU", quoteCurrency = "USD", price = "3720.64")
            )
        )
        val price = MarketPriceProviders.parseGoldPrice(resp, MetalType.GOLD, 1000L)
        assertEquals("USD", price!!.currencyCode)
        assertEquals(3720.64 / 31.1034768, price.pricePerGram!!, 0.001)
    }

    @Test
    fun `exchange rate missing PKR returns null`() {
        val resp = ExchangeRateResponse(result = "success", baseCode = "USD", rates = emptyMap())
        assertNull(MarketPriceProviders.parseExchangeRate(resp))
    }
}