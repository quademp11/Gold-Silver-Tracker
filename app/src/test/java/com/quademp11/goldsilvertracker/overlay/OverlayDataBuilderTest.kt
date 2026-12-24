package com.quademp11.goldsilvertracker.overlay

import com.quademp11.goldsilvertracker.data.model.Currency
import com.quademp11.goldsilvertracker.data.model.GoldPurity
import com.quademp11.goldsilvertracker.data.model.Market
import com.quademp11.goldsilvertracker.data.model.MetalPrice
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.data.model.Purchase
import com.quademp11.goldsilvertracker.data.model.Sale
import com.quademp11.goldsilvertracker.data.model.WeightUnit
import com.quademp11.goldsilvertracker.domain.ExchangeRateSnapshot
import com.quademp11.goldsilvertracker.domain.UnitConverter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OverlayDataBuilderTest {

    private fun purchase(
        id: Long = 1L,
        metal: MetalType = MetalType.GOLD,
        grams: Double = 10.0,
        rate: Double = 100.0,
        currency: Currency = Currency.PKR,
        purity: GoldPurity? = GoldPurity.K24,
        factor: Double = 1.0,
        date: Long = 1000L
    ) = Purchase(
        id = id,
        metal = metal,
        quantity = grams,
        unit = WeightUnit.GRAM,
        quantityGrams = grams,
        purity = if (metal == MetalType.GOLD) purity else null,
        customPurityPercent = null,
        purityFactor = if (metal == MetalType.GOLD) factor else 1.0,
        fineGrams = grams * (if (metal == MetalType.GOLD) factor else 1.0),
        rate = rate,
        rateUnit = WeightUnit.GRAM,
        currency = currency,
        totalCost = grams * rate,
        purchaseDateEpochDay = date
    )

    private fun sale(
        id: Long = 1L,
        metal: MetalType = MetalType.GOLD,
        grams: Double = 4.0,
        rate: Double = 150.0,
        currency: Currency = Currency.PKR,
        purity: GoldPurity? = GoldPurity.K24,
        factor: Double = 1.0,
        date: Long = 2000L
    ) = Sale(
        id = id,
        transactionId = "sale-$id",
        metal = metal,
        quantity = grams,
        unit = WeightUnit.GRAM,
        quantityGrams = grams,
        purity = if (metal == MetalType.GOLD) purity else null,
        customPurityPercent = null,
        purityFactor = if (metal == MetalType.GOLD) factor else 1.0,
        fineGrams = grams * (if (metal == MetalType.GOLD) factor else 1.0),
        rate = rate,
        rateUnit = WeightUnit.GRAM,
        currency = currency,
        grossAmount = grams * rate,
        fees = 0.0,
        netAmount = grams * rate,
        saleDateEpochDay = date
    )

    private fun price(
        metal: MetalType,
        perGram: Double?,
        perTola: Double? = perGram?.let { it * UnitConverter.GRAMS_PER_TOLA },
        currency: String = "PKR",
        stale: Boolean = false,
        updated: Long? = 1_700_000_000_000L
    ) = MetalPrice(
        metal = metal,
        pricePerGram = perGram,
        pricePerTola = perTola,
        lastUpdatedEpochMillis = updated,
        currencyCode = currency,
        source = "test",
        isStale = stale
    )

    @Test
    fun `portfolio uses remaining cost basis after a partial sale`() {
        val state = OverlayDataBuilder.build(
            purchases = listOf(purchase(grams = 10.0, rate = 100.0)),
            sales = listOf(sale(grams = 4.0, rate = 150.0)),
            prices = listOf(price(MetalType.GOLD, 150.0)),
            status = OverlayRateStatus.LIVE
        )

        assertEquals("PKR", state.portfolio.currencyCode)
        assertEquals(1000.0, state.portfolio.totalInvestment, 0.001)
        assertEquals(600.0, state.portfolio.remainingCostBasis!!, 0.001)
        assertEquals(900.0, state.portfolio.totalValue!!, 0.001)
        assertEquals(300.0, state.portfolio.profitLoss!!, 0.001)
        assertEquals(50.0, state.portfolio.profitLossPercent!!, 0.001)
        assertEquals(6.0, state.gold.heldGrams, 0.001)
        assertEquals(900.0, state.gold.marketValue!!, 0.001)
        assertEquals(300.0, state.gold.profitLoss!!, 0.001)
        assertEquals(150.0 * UnitConverter.GRAMS_PER_TOLA, state.goldRatePerTola!!, 0.001)
        assertTrue(state.portfolio.hasHoldings)
    }

    @Test
    fun `gold and silver are valued separately with correct holdings`() {
        val state = OverlayDataBuilder.build(
            purchases = listOf(
                purchase(id = 1L, metal = MetalType.GOLD, grams = 10.0, rate = 100.0, date = 1000L),
                purchase(id = 2L, metal = MetalType.SILVER, grams = 100.0, rate = 1.0, date = 1001L)
            ),
            sales = emptyList(),
            prices = listOf(
                price(MetalType.GOLD, 150.0),
                price(MetalType.SILVER, 2.0)
            ),
            status = OverlayRateStatus.LIVE
        )

        assertEquals(10.0, state.gold.heldGrams, 0.001)
        assertEquals(100.0, state.silver.heldGrams, 0.001)
        assertEquals(1500.0, state.gold.marketValue!!, 0.001)
        assertEquals(200.0, state.silver.marketValue!!, 0.001)
        assertEquals(1700.0, state.portfolio.totalValue!!, 0.001)
        assertEquals(1100.0, state.portfolio.remainingCostBasis!!, 0.001)
        assertEquals(600.0, state.portfolio.profitLoss!!, 0.001)
        assertEquals(600.0 / 1100.0 * 100.0, state.portfolio.profitLossPercent!!, 0.001)
        assertEquals(1500.0 - 1000.0, state.gold.profitLoss!!, 0.001)
        assertEquals(200.0 - 100.0, state.silver.profitLoss!!, 0.001)
    }

    @Test
    fun `zero cost basis is handled safely`() {
        val state = OverlayDataBuilder.build(
            purchases = listOf(purchase(grams = 10.0, rate = 0.0)),
            sales = emptyList(),
            prices = listOf(price(MetalType.GOLD, 150.0)),
            status = OverlayRateStatus.LIVE
        )

        assertEquals(0.0, state.portfolio.remainingCostBasis!!, 0.001)
        assertEquals(1500.0, state.portfolio.totalValue!!, 0.001)
        assertEquals(1500.0, state.portfolio.profitLoss!!, 0.001)
        assertNull(state.portfolio.profitLossPercent)
        assertEquals(1500.0, state.gold.profitLoss!!, 0.001)
        assertNull(state.gold.profitLossPercent)
    }

    @Test
    fun `unavailable rates never invent values`() {
        val state = OverlayDataBuilder.build(
            purchases = listOf(purchase(grams = 10.0, rate = 100.0)),
            sales = emptyList(),
            prices = emptyList(),
            status = null
        )

        assertEquals(OverlayRateStatus.UNAVAILABLE, state.status)
        assertEquals(1000.0, state.portfolio.totalInvestment, 0.001)
        assertNull(state.portfolio.totalValue)
        assertNull(state.portfolio.profitLoss)
        assertNull(state.portfolio.profitLossPercent)
        assertNull(state.gold.marketValue)
        assertNull(state.gold.profitLoss)
        assertNull(state.gold.ratePerTola)
        assertNull(state.goldRatePerTola)
        assertFalse(state.hasStaleRates)
        assertEquals(10.0, state.gold.heldGrams, 0.001)
    }

    @Test
    fun `cached rates keep values and report stale status`() {
        val state = OverlayDataBuilder.build(
            purchases = listOf(purchase(grams = 10.0, rate = 100.0)),
            sales = emptyList(),
            prices = listOf(price(MetalType.GOLD, 150.0, stale = true)),
            status = OverlayRateStatus.OFFLINE
        )

        assertEquals(OverlayRateStatus.OFFLINE, state.status)
        assertTrue(state.hasStaleRates)
        assertEquals(1500.0, state.portfolio.totalValue!!, 0.001)
        assertEquals(1500.0, state.gold.marketValue!!, 0.001)

        val derivedCached = OverlayDataBuilder.build(
            purchases = listOf(purchase(grams = 10.0, rate = 100.0)),
            sales = emptyList(),
            prices = listOf(price(MetalType.GOLD, 150.0, stale = true)),
            status = null
        )
        assertEquals(OverlayRateStatus.CACHED, derivedCached.status)
        assertTrue(derivedCached.hasStaleRates)
    }

    @Test
    fun `fully sold holdings have zero value and no percentage`() {
        val state = OverlayDataBuilder.build(
            purchases = listOf(purchase(grams = 10.0, rate = 100.0)),
            sales = listOf(sale(grams = 10.0, rate = 120.0)),
            prices = listOf(price(MetalType.GOLD, 150.0)),
            status = OverlayRateStatus.LIVE
        )

        assertEquals(0.0, state.gold.heldGrams, 0.001)
        assertEquals(1000.0, state.portfolio.totalInvestment, 0.001)
        assertEquals(0.0, state.portfolio.remainingCostBasis!!, 0.001)
        assertEquals(0.0, state.portfolio.totalValue!!, 0.001)
        assertEquals(0.0, state.portfolio.profitLoss!!, 0.001)
        assertNull(state.portfolio.profitLossPercent)
    }

    @Test
    fun `usd holdings convert to pkr display with a saved exchange rate`() {
        val state = OverlayDataBuilder.build(
            purchases = listOf(purchase(grams = 1.0, rate = 100.0, currency = Currency.USD)),
            sales = emptyList(),
            prices = listOf(price(MetalType.GOLD, 25000.0, currency = "PKR")),
            market = Market.PAKISTAN_LOCAL,
            displayCurrency = Currency.PKR,
            exchangeRate = ExchangeRateSnapshot(
                from = Currency.USD,
                to = Currency.PKR,
                rate = 280.0
            ),
            status = OverlayRateStatus.LIVE
        )

        assertEquals("PKR", state.portfolio.currencyCode)
        assertEquals(25_000.0, state.portfolio.totalValue!!, 0.01)
        assertEquals(28_000.0, state.portfolio.totalInvestment, 0.01)
        assertEquals(28_000.0, state.portfolio.remainingCostBasis!!, 0.01)
        assertEquals(-3_000.0, state.portfolio.profitLoss!!, 0.01)
        assertEquals(-3000.0 / 28000.0 * 100.0, state.portfolio.profitLossPercent!!, 0.01)
        assertEquals(25_000.0, state.gold.marketValue!!, 0.01)
        assertEquals(-3_000.0, state.gold.profitLoss!!, 0.01)
        assertFalse(state.portfolio.mixedCurrenciesUnavailable)
    }

    @Test
    fun `mixed currencies are not added together without an exchange rate`() {
        val state = OverlayDataBuilder.build(
            purchases = listOf(
                purchase(id = 1L, metal = MetalType.GOLD, grams = 10.0, rate = 100.0, currency = Currency.PKR, date = 1000L),
                purchase(id = 2L, metal = MetalType.SILVER, grams = 10.0, rate = 2.0, currency = Currency.USD, date = 1001L)
            ),
            sales = emptyList(),
            prices = listOf(
                price(MetalType.GOLD, 150.0, currency = "PKR"),
                price(MetalType.SILVER, 2.0, currency = "PKR")
            ),
            market = Market.PAKISTAN_LOCAL,
            displayCurrency = Currency.PKR,
            exchangeRate = null,
            status = OverlayRateStatus.LIVE
        )

        assertEquals("PKR", state.portfolio.currencyCode)
        assertTrue(state.portfolio.mixedCurrenciesUnavailable)
        assertEquals(1000.0, state.portfolio.totalInvestment, 0.001)
        assertEquals(1500.0, state.portfolio.totalValue!!, 0.001)
        assertEquals(500.0, state.portfolio.profitLoss!!, 0.001)
        assertNull(state.silver.marketValue)
        assertNull(state.silver.profitLoss)
    }

    @Test
    fun `international market values usd holdings in usd`() {
        val state = OverlayDataBuilder.build(
            purchases = listOf(purchase(grams = 10.0, rate = 100.0, currency = Currency.USD)),
            sales = emptyList(),
            prices = listOf(price(MetalType.GOLD, 200.0, currency = "USD")),
            market = Market.INTERNATIONAL,
            displayCurrency = Currency.USD,
            status = OverlayRateStatus.LIVE
        )

        assertEquals("USD", state.portfolio.currencyCode)
        assertEquals("USD", state.marketCurrencyCode)
        assertEquals(2000.0, state.portfolio.totalValue!!, 0.001)
        assertEquals(1000.0, state.portfolio.profitLoss!!, 0.001)
        assertEquals(100.0, state.portfolio.profitLossPercent!!, 0.001)
        assertEquals(200.0 * UnitConverter.GRAMS_PER_TOLA, state.goldRatePerTola!!, 0.001)
        assertEquals(200.0 * UnitConverter.GRAMS_PER_TOLA, state.gold.ratePerTola!!, 0.001)
    }

    @Test
    fun `price per gram falls back to the per tola price`() {
        val perTola = 200.0 * UnitConverter.GRAMS_PER_TOLA
        val state = OverlayDataBuilder.build(
            purchases = listOf(purchase(grams = 10.0, rate = 100.0)),
            sales = emptyList(),
            prices = listOf(price(MetalType.GOLD, perGram = null, perTola = perTola)),
            status = OverlayRateStatus.LIVE
        )

        assertEquals(2000.0, state.portfolio.totalValue!!, 0.001)
        assertEquals(1000.0, state.portfolio.profitLoss!!, 0.001)
        assertEquals(perTola, state.goldRatePerTola!!, 0.001)
    }

    @Test
    fun `status is derived from offline and fresh inputs`() {
        val purchases = listOf(purchase(grams = 10.0, rate = 100.0))
        val fresh = listOf(price(MetalType.GOLD, 150.0))
        val stale = listOf(price(MetalType.GOLD, 150.0, stale = true))

        assertEquals(
            OverlayRateStatus.LIVE,
            OverlayDataBuilder.build(purchases, emptyList(), fresh, status = null).status
        )
        assertEquals(
            OverlayRateStatus.OFFLINE,
            OverlayDataBuilder.build(purchases, emptyList(), stale, status = null, isOffline = true).status
        )
    }
}
