package com.quademp11.goldsilvertracker.domain

import com.quademp11.goldsilvertracker.data.model.Currency
import com.quademp11.goldsilvertracker.data.model.WeightUnit
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.data.model.Purchase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyticsCalculatorTest {

    private fun purchase(metal: MetalType, grams: Double, cost: Double, currency: Currency = Currency.PKR, day: Long = 1) = Purchase(
        metal = metal,
        quantity = grams,
        unit = WeightUnit.GRAM,
        quantityGrams = grams,
        purity = null,
        customPurityPercent = null,
        purityFactor = 1.0,
        fineGrams = grams,
        rate = if (grams > 0) cost / grams else 0.0,
        rateUnit = WeightUnit.GRAM,
        currency = currency,
        totalCost = cost,
        purchaseDateEpochDay = day
    )

    @Test
    fun `metal analytics basic`() {
        val purchases = listOf(purchase(MetalType.GOLD, 10.0, 1000.0))
        val m = AnalyticsCalculator.metalAnalytics(purchases, emptyList(), MetalType.GOLD, Currency.PKR, 120.0)
        assertEquals(10.0, m.totalPurchasedGrams, 0.001)
        assertEquals(0.0, m.totalSoldGrams, 0.001)
        assertEquals(10.0, m.remainingGrams, 0.001)
        assertEquals(100.0, m.averagePurchaseCost!!, 0.001)
        assertEquals(1200.0, m.currentMarketValue!!, 0.001)
    }

    @Test
    fun `currency separation`() {
        val purchases = listOf(purchase(MetalType.GOLD, 10.0, 1000.0, Currency.PKR), purchase(MetalType.GOLD, 5.0, 250.0, Currency.USD))
        val pkr = AnalyticsCalculator.metalAnalytics(purchases, emptyList(), MetalType.GOLD, Currency.PKR, null)
        val usd = AnalyticsCalculator.metalAnalytics(purchases, emptyList(), MetalType.GOLD, Currency.USD, null)
        assertEquals(10.0, pkr.totalPurchasedGrams, 0.001)
        assertEquals(5.0, usd.totalPurchasedGrams, 0.001)
    }

    @Test
    fun `empty portfolio`() {
        val m = AnalyticsCalculator.metalAnalytics(emptyList(), emptyList(), MetalType.GOLD, Currency.PKR, null)
        assertEquals(0.0, m.totalPurchasedGrams, 0.001)
        assertEquals(null, m.currentMarketValue)
    }

    @Test
    fun `monthly aggregation`() {
        val purchases = listOf(purchase(MetalType.GOLD, 10.0, 1000.0, day = 1))
        val buckets = AnalyticsCalculator.monthlyBuckets(purchases, emptyList())
        assertEquals(1, buckets.size)
        assertEquals(1000.0, buckets[0].purchaseTotal, 0.001)
    }

    @Test
    fun `purity breakdown`() {
        val purchases = listOf(purchase(MetalType.GOLD, 10.0, 1000.0))
        val breakdown = AnalyticsCalculator.purityBreakdown(purchases, MetalType.GOLD)
        assertTrue(breakdown.isNotEmpty())
    }

    @Test
    fun `allocation`() {
        val purchases = listOf(purchase(MetalType.GOLD, 10.0, 1000.0), purchase(MetalType.SILVER, 5.0, 50.0))
        val (g, s) = AnalyticsCalculator.allocationGrams(purchases, emptyList())
        assertEquals(10.0, g, 0.001)
        assertEquals(5.0, s, 0.001)
    }

    @Test
    fun `missing historical data returns empty`() {
        val series = AnalyticsCalculator.performanceSeries(emptyList(), emptyList(), emptyList())
        assertTrue(series.isEmpty())
    }
}
