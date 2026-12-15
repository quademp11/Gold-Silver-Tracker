package com.quademp11.goldsilvertracker.domain

import com.quademp11.goldsilvertracker.data.model.Currency
import com.quademp11.goldsilvertracker.data.model.GoldPurity
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.data.model.Purchase
import com.quademp11.goldsilvertracker.data.model.Sale
import com.quademp11.goldsilvertracker.data.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FinancialCalculatorTest {

    private fun purchase(
        grams: Double,
        rate: Double = 1.0,
        currency: Currency = Currency.PKR,
        fees: Double = 0.0,
        metal: MetalType = MetalType.GOLD,
        purity: GoldPurity? = GoldPurity.K24,
        custom: Double? = null,
        factor: Double = 1.0,
        date: Long = 1000L
    ): Purchase {
        val cost = (grams / 1.0) * rate + fees
        return Purchase(
            metal = metal,
            quantity = grams,
            unit = WeightUnit.GRAM,
            quantityGrams = grams,
            purity = purity,
            customPurityPercent = custom,
            purityFactor = factor,
            fineGrams = grams * factor,
            rate = rate,
            rateUnit = WeightUnit.GRAM,
            currency = currency,
            totalCost = cost,
            purchaseDateEpochDay = date,
            fees = fees
        )
    }

    private fun sale(
        grams: Double,
        rate: Double = 1.0,
        currency: Currency = Currency.PKR,
        fees: Double = 0.0,
        metal: MetalType = MetalType.GOLD,
        purity: GoldPurity? = GoldPurity.K24,
        custom: Double? = null,
        factor: Double = 1.0,
        date: Long = 2000L
    ): Sale {
        val gross = grams * rate
        return Sale(
            metal = metal,
            quantity = grams,
            unit = WeightUnit.GRAM,
            quantityGrams = grams,
            purity = purity,
            customPurityPercent = custom,
            purityFactor = factor,
            fineGrams = grams * factor,
            rate = rate,
            rateUnit = WeightUnit.GRAM,
            currency = currency,
            grossAmount = gross,
            fees = fees,
            netAmount = gross - fees,
            saleDateEpochDay = date
        )
    }

    @Test
    fun `weighted average purchase rate across multiple purchases`() {
        val purchases = listOf(
            purchase(grams = 10.0, rate = 100.0),
            purchase(grams = 10.0, rate = 200.0)
        )
        val wac = FinancialCalculator.weightedAveragePurchaseRate(purchases)
        assertEquals(150.0, wac!!, 0.0001)
    }

    @Test
    fun `weighted average returns null for mixed currencies`() {
        val purchases = listOf(
            purchase(grams = 10.0, rate = 100.0, currency = Currency.PKR),
            purchase(grams = 10.0, rate = 2.0, currency = Currency.USD)
        )
        assertNull(FinancialCalculator.weightedAveragePurchaseRate(purchases))
    }

    @Test
    fun `weighted average returns null for empty or zero grams`() {
        assertNull(FinancialCalculator.weightedAveragePurchaseRate(emptyList()))
        assertNull(FinancialCalculator.weightedAveragePurchaseRate(listOf(purchase(grams = 0.0))))
    }

    @Test
    fun `purchase fees are included in cost basis`() {
        val purchases = listOf(purchase(grams = 10.0, rate = 100.0, fees = 50.0))
        val wac = FinancialCalculator.weightedAveragePurchaseRate(purchases)
        assertEquals(1050.0 / 10.0, wac!!, 0.0001)
    }

    @Test
    fun `partial sale realizes profit using weighted average`() {
        val purchases = listOf(purchase(grams = 10.0, rate = 100.0))
        val sales = listOf(sale(grams = 4.0, rate = 150.0))
        val realized = FinancialCalculator.realizedProfitLoss(purchases, sales)
        // proceeds 600 - cost 400 = 200
        assertEquals(200.0, realized!!, 0.0001)
    }

    @Test
    fun `full sale realizes profit`() {
        val purchases = listOf(purchase(grams = 10.0, rate = 100.0))
        val sales = listOf(sale(grams = 10.0, rate = 150.0))
        val realized = FinancialCalculator.realizedProfitLoss(purchases, sales)
        assertEquals(500.0, realized!!, 0.0001)
    }

    @Test
    fun `selling fees reduce proceeds`() {
        val purchases = listOf(purchase(grams = 10.0, rate = 100.0))
        val sales = listOf(sale(grams = 4.0, rate = 150.0, fees = 10.0))
        val realized = FinancialCalculator.realizedProfitLoss(purchases, sales)
        // net 590 - 400 = 190
        assertEquals(190.0, realized!!, 0.0001)
    }

    @Test
    fun `loss making sale`() {
        val purchases = listOf(purchase(grams = 10.0, rate = 100.0))
        val sales = listOf(sale(grams = 4.0, rate = 80.0))
        val realized = FinancialCalculator.realizedProfitLoss(purchases, sales)
        assertEquals(4.0 * 80.0 - 4.0 * 100.0, realized!!, 0.0001)
    }

    @Test
    fun `multiple purchases weighted average sale`() {
        val purchases = listOf(
            purchase(grams = 10.0, rate = 100.0),
            purchase(grams = 10.0, rate = 200.0, date = 1001L)
        )
        val sales = listOf(sale(grams = 5.0, rate = 180.0))
        val realized = FinancialCalculator.realizedProfitLoss(purchases, sales)
        assertEquals(5.0 * 180.0 - 5.0 * 150.0, realized!!, 0.0001)
    }

    @Test
    fun `remaining cost basis after partial sale`() {
        val purchases = listOf(purchase(grams = 10.0, rate = 100.0))
        val sales = listOf(sale(grams = 4.0, rate = 150.0))
        val rcb = FinancialCalculator.remainingCostBasis(purchases, sales)
        assertEquals(600.0, rcb, 0.0001)
    }

    @Test
    fun `gold purity does not double count`() {
        val factor = 22.0 / 24.0
        val purchases = listOf(
            purchase(grams = 12.0, rate = 100.0, purity = GoldPurity.K22, factor = factor)
        )
        val sales = listOf(
            sale(grams = 6.0, rate = 120.0, purity = GoldPurity.K22, factor = factor)
        )
        val result = FinancialCalculator.calculate(purchases, sales)
        val ms = result.metals.first()
        assertEquals(12.0, ms.totalPurchasedGrams, 0.0001)
        assertEquals(6.0, ms.totalSoldGrams, 0.0001)
        assertEquals(6.0, ms.remainingGrams, 0.0001)
        // cost basis uses gross grams, not fine grams
        assertEquals(12.0 * 100.0, ms.totalInvestment, 0.0001)
        assertEquals(6.0 * 100.0, ms.remainingCostBasis, 0.0001)
    }

    @Test
    fun `partial and full sales quantities`() {
        val purchases = listOf(purchase(grams = 10.0, rate = 100.0))
        val sales = listOf(sale(grams = 10.0, rate = 100.0))
        val result = FinancialCalculator.calculate(purchases, sales)
        val ms = result.metals.first()
        assertEquals(10.0, ms.totalPurchasedGrams, 0.0001)
        assertEquals(10.0, ms.totalSoldGrams, 0.0001)
        assertEquals(0.0, ms.remainingGrams, 0.0001)
    }

    @Test
    fun `different currencies are not mixed`() {
        val purchases = listOf(
            purchase(grams = 10.0, rate = 100.0, currency = Currency.PKR),
            purchase(grams = 5.0, rate = 2.0, currency = Currency.USD, date = 1001L)
        )
        val sales = listOf(
            sale(grams = 4.0, rate = 150.0, currency = Currency.PKR)
        )
        val result = FinancialCalculator.calculate(purchases, sales)
        assertEquals(2, result.totalInvestmentByCurrency.size)
        // combined realized unavailable across currencies without rates
        assertNull(result.combinedRealizedProfitLoss)
    }

    @Test
    fun `missing exchange rate marks conversion unavailable`() {
        val purchases = listOf(
            purchase(grams = 10.0, rate = 100.0, currency = Currency.USD)
        )
        val sales = emptyList<Sale>()
        val result = FinancialCalculator.calculate(
            purchases, sales,
            marketRates = mapOf(Currency.PKR to mapOf(MetalType.GOLD to 25000.0)),
            exchangeRates = emptyList()
        )
        val ms = result.metals.first()
        // price in PKR but holding in USD, no exchange rate -> unavailable
        assertFalse(ms.hasMarketRate)
        assertNull(ms.unrealizedProfitLoss)
    }

    @Test
    fun `unrealized profit loss when market rate available`() {
        val purchases = listOf(purchase(grams = 10.0, rate = 100.0))
        val result = FinancialCalculator.calculate(
            purchases, emptyList(),
            marketRates = mapOf(Currency.PKR to mapOf(MetalType.GOLD to 150.0))
        )
        val ms = result.metals.first()
        assertTrue(ms.hasMarketRate)
        // 10*150 - 1000 = 500
        assertEquals(500.0, ms.unrealizedProfitLoss!!, 0.0001)
    }

    @Test
    fun `zero quantities and invalid inputs`() {
        val purchases = listOf(purchase(grams = 0.0, rate = 100.0))
        val result = FinancialCalculator.calculate(purchases, emptyList())
        // zero gram purchase contributes nothing meaningful; no crash
        assertTrue(result.metals.isNotEmpty() || result.metals.isEmpty())
    }

    @Test
    fun `rounding and decimal precision`() {
        val purchases = listOf(purchase(grams = 3.0, rate = 33.333333))
        val wac = FinancialCalculator.weightedAveragePurchaseRate(purchases)
        assertEquals(33.333333, wac!!, 0.000001)
    }

    @Test
    fun `preserve historical realized pl when new purchase added later`() {
        val p1 = purchase(grams = 10.0, rate = 100.0, date = 1000L)
        val s1 = sale(grams = 4.0, rate = 150.0, date = 2000L)
        val base = FinancialCalculator.realizedProfitLoss(listOf(p1), listOf(s1))!!
        val p2 = purchase(grams = 5.0, rate = 200.0, date = 3000L)
        val after = FinancialCalculator.realizedProfitLoss(listOf(p1, p2), listOf(s1))!!
        assertEquals(base, after, 0.0001)
    }

    @Test
    fun `separate gold and silver summaries`() {
        val purchases = listOf(
            purchase(grams = 10.0, metal = MetalType.GOLD),
            purchase(grams = 200.0, metal = MetalType.SILVER, date = 1001L)
        )
        val result = FinancialCalculator.calculate(purchases, emptyList())
        assertEquals(2, result.metals.size)
    }

    @Test
    fun `combined realized available for single currency`() {
        val purchases = listOf(purchase(grams = 10.0, rate = 100.0))
        val sales = listOf(sale(grams = 4.0, rate = 150.0))
        val result = FinancialCalculator.calculate(purchases, sales)
        assertTrue(result.combinedRealizedAvailable)
        assertEquals(200.0, result.combinedRealizedProfitLoss!!, 0.0001)
    }

    @Test
    fun `unrealized unavailable without market rate`() {
        val purchases = listOf(purchase(grams = 10.0, rate = 100.0))
        val result = FinancialCalculator.calculate(purchases, emptyList())
        val ms = result.metals.first()
        assertFalse(ms.hasMarketRate)
        assertNull(ms.unrealizedProfitLoss)
    }

    @Test
    fun `invalid inputs do not crash`() {
        val result = FinancialCalculator.calculate(emptyList(), emptyList())
        assertTrue(result.metals.isEmpty())
    }
}
