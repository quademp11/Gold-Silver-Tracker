package com.quademp11.goldsilvertracker.domain

import com.quademp11.goldsilvertracker.data.model.GoldPurity
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.testing.SaleTestData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HoldingsCalculatorTest {

    @Test
    fun `a partial sale leaves the rest of the grams`() {
        val purchases = listOf(SaleTestData.purchase(grams = 10.0))
        val sales = listOf(SaleTestData.sale(grams = 4.0))

        val remaining = HoldingsCalculator.remainingGramsFor(
            purchases, sales, MetalType.GOLD, GoldPurity.K24, null
        )

        assertEquals(6.0, remaining, 0.0)
    }

    @Test
    fun `a full sale leaves zero grams`() {
        val purchases = listOf(SaleTestData.purchase(grams = 10.0))
        val sales = listOf(SaleTestData.sale(grams = 10.0))

        val remaining = HoldingsCalculator.remainingGramsFor(
            purchases, sales, MetalType.GOLD, GoldPurity.K24, null
        )

        assertEquals(0.0, remaining, 0.0)
    }

    @Test
    fun `gold and silver are matched apart`() {
        val purchases = listOf(
            SaleTestData.purchase(grams = 10.0),
            SaleTestData.purchase(metal = MetalType.SILVER, grams = 200.0, purity = null)
        )
        val sales = listOf(SaleTestData.sale(metal = MetalType.SILVER, grams = 50.0, purity = null))

        assertEquals(
            10.0,
            HoldingsCalculator.remainingGramsFor(purchases, sales, MetalType.GOLD, GoldPurity.K24, null),
            0.0
        )
        assertEquals(
            150.0,
            HoldingsCalculator.remainingGramsFor(purchases, sales, MetalType.SILVER, null, null),
            0.0
        )
    }

    @Test
    fun `different gold purities keep their own grams`() {
        val purchases = listOf(
            SaleTestData.purchase(grams = 10.0, purity = GoldPurity.K24),
            SaleTestData.purchase(grams = 8.0, purity = GoldPurity.K22)
        )
        val sales = listOf(SaleTestData.sale(grams = 3.0, purity = GoldPurity.K22))

        assertEquals(
            10.0,
            HoldingsCalculator.remainingGramsFor(purchases, sales, MetalType.GOLD, GoldPurity.K24, null),
            0.0
        )
        assertEquals(
            5.0,
            HoldingsCalculator.remainingGramsFor(purchases, sales, MetalType.GOLD, GoldPurity.K22, null),
            0.0
        )
    }

    @Test
    fun `custom purity matches on the same percentage`() {
        val purchases = listOf(
            SaleTestData.purchase(grams = 10.0, purity = GoldPurity.CUSTOM, customPurityPercent = 91.6)
        )
        val sales = listOf(
            SaleTestData.sale(grams = 4.0, purity = GoldPurity.CUSTOM, customPurityPercent = 91.6)
        )

        val remaining = HoldingsCalculator.remainingGramsFor(
            purchases, sales, MetalType.GOLD, GoldPurity.CUSTOM, 91.6
        )

        assertEquals(6.0, remaining, 0.0)
    }

    @Test
    fun `the sale being edited is not counted against itself`() {
        val purchases = listOf(SaleTestData.purchase(grams = 10.0))
        val sales = listOf(SaleTestData.sale(id = 7, grams = 10.0))

        val available = HoldingsCalculator.remainingGramsFor(
            purchases, sales, MetalType.GOLD, GoldPurity.K24, null, excludingSaleId = 7
        )

        assertEquals(10.0, available, 0.0)
    }

    @Test
    fun `too many sales never show negative grams`() {
        val purchases = listOf(SaleTestData.purchase(grams = 10.0))
        val sales = listOf(SaleTestData.sale(grams = 12.0))

        val remaining = HoldingsCalculator.remainingGramsFor(
            purchases, sales, MetalType.GOLD, GoldPurity.K24, null
        )

        assertEquals(0.0, remaining, 0.0)
    }

    @Test
    fun `a sale within the holdings passes the gram check`() {
        assertTrue(HoldingsCalculator.isWithinHoldings(10.0, 10.0))
        assertTrue(HoldingsCalculator.isWithinHoldings(9.999, 10.0))
        assertFalse(HoldingsCalculator.isWithinHoldings(10.001, 10.0))
    }
}
