package com.quademp11.goldsilvertracker.domain

import com.quademp11.goldsilvertracker.data.model.Currency
import com.quademp11.goldsilvertracker.data.model.GoldPurity
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.data.model.Purchase
import com.quademp11.goldsilvertracker.data.model.Sale
import com.quademp11.goldsilvertracker.data.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Test

class PortfolioSummarySalesTest {

    private fun purchase(
        metal: MetalType = MetalType.GOLD,
        grams: Double,
        factor: Double = 1.0,
        purity: GoldPurity? = if (metal == MetalType.GOLD) GoldPurity.K24 else null
    ) = Purchase(
        metal = metal,
        quantity = grams,
        unit = WeightUnit.GRAM,
        quantityGrams = grams,
        purity = purity,
        customPurityPercent = null,
        purityFactor = factor,
        fineGrams = grams * factor,
        rate = 1.0,
        rateUnit = WeightUnit.GRAM,
        currency = Currency.PKR,
        totalCost = grams,
        purchaseDateEpochDay = 1_000
    )

    private fun sale(
        metal: MetalType = MetalType.GOLD,
        grams: Double,
        factor: Double = 1.0,
        purity: GoldPurity? = if (metal == MetalType.GOLD) GoldPurity.K24 else null
    ) = Sale(
        metal = metal,
        quantity = grams,
        unit = WeightUnit.GRAM,
        quantityGrams = grams,
        purity = purity,
        customPurityPercent = null,
        purityFactor = factor,
        fineGrams = grams * factor,
        rate = 1.0,
        rateUnit = WeightUnit.GRAM,
        currency = Currency.PKR,
        grossAmount = grams,
        netAmount = grams,
        saleDateEpochDay = 2_000
    )

    @Test
    fun `a partial sale lowers the remaining gold grams`() {
        val summary = listOf(purchase(grams = 10.0))
            .toPortfolioSummary(listOf(sale(grams = 4.0)))

        assertEquals(6.0, summary.goldGrams, 0.0)
        assertEquals(6.0, summary.goldFineGrams, 0.0)
        assertEquals(4.0, summary.goldSoldGrams, 0.0)
        assertEquals(1, summary.saleCount)
        assertEquals(1, summary.purchaseCount)
    }

    @Test
    fun `a full sale leaves no remaining gold`() {
        val summary = listOf(purchase(grams = 10.0))
            .toPortfolioSummary(listOf(sale(grams = 10.0)))

        assertEquals(0.0, summary.goldGrams, 0.0)
        assertEquals(0.0, summary.goldFineGrams, 0.0)
        assertEquals(10.0, summary.goldSoldGrams, 0.0)
    }

    @Test
    fun `a sale keeps the fine weight in step`() {
        val factor = 22.0 / 24.0
        val summary = listOf(purchase(grams = 12.0, factor = factor, purity = GoldPurity.K22))
            .toPortfolioSummary(
                listOf(sale(grams = 6.0, factor = factor, purity = GoldPurity.K22))
            )

        assertEquals(6.0, summary.goldGrams, 0.0000001)
        assertEquals(6.0 * factor, summary.goldFineGrams, 0.0000001)
    }

    @Test
    fun `a gold sale does not change silver holdings`() {
        val summary = listOf(
            purchase(grams = 10.0),
            purchase(metal = MetalType.SILVER, grams = 200.0)
        ).toPortfolioSummary(listOf(sale(grams = 5.0)))

        assertEquals(5.0, summary.goldGrams, 0.0)
        assertEquals(200.0, summary.silverGrams, 0.0)
        assertEquals(5.0, summary.goldSoldGrams, 0.0)
        assertEquals(0.0, summary.silverSoldGrams, 0.0)
    }

    @Test
    fun `a sale of a different purity does not change the bucket`() {
        val summary = listOf(purchase(grams = 10.0, purity = GoldPurity.K24))
            .toPortfolioSummary(listOf(sale(grams = 4.0, purity = GoldPurity.K22)))

        assertEquals(10.0, summary.goldGrams, 0.0)
        assertEquals(4.0, summary.goldSoldGrams, 0.0)
    }

    @Test
    fun `total invested stays the purchase cost`() {
        val summary = listOf(purchase(grams = 10.0))
            .toPortfolioSummary(listOf(sale(grams = 5.0)))

        assertEquals(10.0, summary.costFor("PKR"), 0.0)
    }
}
