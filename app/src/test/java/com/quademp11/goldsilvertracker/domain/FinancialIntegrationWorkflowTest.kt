package com.quademp11.goldsilvertracker.domain

import com.quademp11.goldsilvertracker.data.model.Currency
import com.quademp11.goldsilvertracker.data.model.GoldPurity
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.data.model.Purchase
import com.quademp11.goldsilvertracker.data.model.Sale
import com.quademp11.goldsilvertracker.data.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FinancialIntegrationWorkflowTest {

    @Test
    fun `mixed purchases sales currencies and purity`() {
        val p1 = Purchase(
            id = 1, metal = MetalType.GOLD, quantity = 10.0, unit = WeightUnit.GRAM, quantityGrams = 10.0,
            purity = GoldPurity.K24, customPurityPercent = null, purityFactor = 1.0, fineGrams = 10.0,
            rate = 100.0, rateUnit = WeightUnit.GRAM, currency = Currency.PKR, totalCost = 1000.0,
            purchaseDateEpochDay = 1
        )
        val p2 = Purchase(
            id = 2, metal = MetalType.GOLD, quantity = 1.0, unit = WeightUnit.TOLA, quantityGrams = 11.6638038,
            purity = GoldPurity.K22, customPurityPercent = null, purityFactor = 0.916, fineGrams = 10.684,
            rate = 120000.0, rateUnit = WeightUnit.TOLA, currency = Currency.PKR, totalCost = 120000.0,
            purchaseDateEpochDay = 2
        )
        val sale = Sale(
            id = 1, transactionId = "s1", metal = MetalType.GOLD, quantity = 5.0, unit = WeightUnit.GRAM,
            quantityGrams = 5.0, purity = GoldPurity.K24, customPurityPercent = null, purityFactor = 1.0,
            fineGrams = 5.0, rate = 150.0, rateUnit = WeightUnit.GRAM, currency = Currency.PKR,
            grossAmount = 750.0, fees = 10.0, netAmount = 740.0, saleDateEpochDay = 3,
            notes = "", createdAt = 0, updatedAt = 0
        )
        val summary = FinancialCalculator.calculate(listOf(p1, p2), listOf(sale))
        val gold = summary.metals.first { it.metal == MetalType.GOLD }
        assertEquals(16.6638038, gold.remainingGrams, 0.001)
        assertTrue(gold.realizedProfitLoss > 0.0)
        assertEquals(1, summary.metals.size)
    }
}
