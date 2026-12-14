package com.quademp11.goldsilvertracker.domain

import com.quademp11.goldsilvertracker.data.model.Currency
import com.quademp11.goldsilvertracker.data.model.GoldPurity
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.data.model.Purchase
import com.quademp11.goldsilvertracker.data.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PortfolioSummaryMapperTest {

    private fun purchase(
        metal: MetalType,
        grams: Double,
        fineGrams: Double,
        cost: Double,
        currency: Currency = Currency.PKR
    ) = Purchase(
        metal = metal,
        quantity = grams,
        unit = WeightUnit.GRAM,
        quantityGrams = grams,
        purity = if (metal == MetalType.GOLD) GoldPurity.K24 else null,
        customPurityPercent = null,
        purityFactor = if (grams == 0.0) 1.0 else fineGrams / grams,
        fineGrams = fineGrams,
        rate = 1.0,
        rateUnit = WeightUnit.GRAM,
        currency = currency,
        totalCost = cost,
        purchaseDateEpochDay = 1_000
    )

    @Test
    fun `empty list gives an empty summary`() {
        val summary = emptyList<Purchase>().toPortfolioSummary()

        assertFalse(summary.hasHoldings)
        assertEquals(0, summary.purchaseCount)
        assertEquals(0.0, summary.goldGrams, 0.0)
        assertEquals(0.0, summary.silverGrams, 0.0)
    }

    @Test
    fun `gold and silver grams are added separately`() {
        val purchases = listOf(
            purchase(MetalType.GOLD, grams = 10.0, fineGrams = 9.0, cost = 1000.0),
            purchase(MetalType.GOLD, grams = 5.0, fineGrams = 5.0, cost = 500.0),
            purchase(MetalType.SILVER, grams = 200.0, fineGrams = 200.0, cost = 300.0)
        )

        val summary = purchases.toPortfolioSummary()

        assertTrue(summary.hasHoldings)
        assertEquals(3, summary.purchaseCount)
        assertEquals(15.0, summary.goldGrams, 0.0)
        assertEquals(14.0, summary.goldFineGrams, 0.0)
        assertEquals(200.0, summary.silverGrams, 0.0)
    }

    @Test
    fun `costs stay separate per currency`() {
        val purchases = listOf(
            purchase(MetalType.GOLD, grams = 1.0, fineGrams = 1.0, cost = 1000.0),
            purchase(MetalType.SILVER, grams = 1.0, fineGrams = 1.0, cost = 200.0, currency = Currency.USD)
        )

        val summary = purchases.toPortfolioSummary()

        assertEquals(1000.0, summary.costFor("PKR"), 0.0)
        assertEquals(200.0, summary.costFor("USD"), 0.0)
        assertEquals(0.0, summary.costFor("EUR"), 0.0)
    }
}
