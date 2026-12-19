package com.quademp11.goldsilvertracker.domain

import com.quademp11.goldsilvertracker.data.model.Currency
import com.quademp11.goldsilvertracker.data.model.GoldPurity
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.data.model.Purchase
import com.quademp11.goldsilvertracker.data.model.Sale
import com.quademp11.goldsilvertracker.data.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PurchaseSafetyTest {

    private fun purchase(
        id: Long,
        grams: Double = 10.0,
        metal: MetalType = MetalType.GOLD,
        purity: GoldPurity? = GoldPurity.K24,
        currency: Currency = Currency.PKR
    ) = Purchase(
        id = id,
        metal = metal,
        quantity = grams,
        unit = WeightUnit.GRAM,
        quantityGrams = grams,
        purity = purity,
        customPurityPercent = null,
        purityFactor = 1.0,
        fineGrams = grams,
        rate = 100.0,
        rateUnit = WeightUnit.GRAM,
        currency = currency,
        totalCost = grams * 100.0,
        purchaseDateEpochDay = 1_000L,
        fees = 0.0,
        notes = "",
        createdAt = 1L,
        updatedAt = 1L
    )

    private fun sale(
        id: Long,
        grams: Double = 5.0,
        metal: MetalType = MetalType.GOLD,
        purity: GoldPurity? = GoldPurity.K24,
        currency: Currency = Currency.PKR
    ) = Sale(
        id = id,
        transactionId = "sale-$id",
        metal = metal,
        quantity = grams,
        unit = WeightUnit.GRAM,
        quantityGrams = grams,
        purity = purity,
        customPurityPercent = null,
        purityFactor = 1.0,
        fineGrams = grams,
        rate = 150.0,
        rateUnit = WeightUnit.GRAM,
        currency = currency,
        grossAmount = grams * 150.0,
        fees = 0.0,
        netAmount = grams * 150.0,
        saleDateEpochDay = 2_000L,
        notes = "",
        createdAt = 2L,
        updatedAt = 2L
    )

    @Test
    fun `deleting an unused purchase is safe`() {
        val check = PurchaseSafety.checkDelete(
            purchase = purchase(1),
            purchases = listOf(purchase(1)),
            sales = emptyList()
        )

        assertTrue(check.isSafe)
    }

    @Test
    fun `deleting a purchase used by a sale is blocked`() {
        val check = PurchaseSafety.checkDelete(
            purchase = purchase(1, grams = 10.0),
            purchases = listOf(purchase(1, grams = 10.0)),
            sales = listOf(sale(1, grams = 5.0))
        )

        assertFalse(check.isSafe)
        assertEquals(PurchaseSafetyIssue.DELETE_BLOCKED_BY_SALES, check.issue)
        assertEquals(5.0, check.soldGrams, 0.0)
        assertEquals(0.0, check.availableAfterGrams, 0.0)
        assertEquals(1, check.relatedSaleCount)
    }

    @Test
    fun `deleting one of two purchases is safe when the other covers the sale`() {
        val check = PurchaseSafety.checkDelete(
            purchase = purchase(1, grams = 10.0),
            purchases = listOf(purchase(1, grams = 10.0), purchase(2, grams = 10.0)),
            sales = listOf(sale(1, grams = 5.0))
        )

        assertTrue(check.isSafe)
    }

    @Test
    fun `deleting a purchase with sales of another metal is safe`() {
        val check = PurchaseSafety.checkDelete(
            purchase = purchase(1, metal = MetalType.GOLD),
            purchases = listOf(purchase(1, metal = MetalType.GOLD)),
            sales = listOf(sale(1, metal = MetalType.SILVER, purity = null, grams = 100.0))
        )

        assertTrue(check.isSafe)
    }

    @Test
    fun `reducing quantity below sold grams is blocked`() {
        val updated = purchase(1, grams = 4.0)
        val check = PurchaseSafety.checkUpdate(
            updated = updated,
            purchases = listOf(purchase(1, grams = 10.0)),
            sales = listOf(sale(1, grams = 5.0))
        )

        assertFalse(check.isSafe)
        assertEquals(PurchaseSafetyIssue.UPDATE_BLOCKED_BY_SALES, check.issue)
        assertEquals(5.0, check.soldGrams, 0.0)
        assertEquals(4.0, check.availableAfterGrams, 0.0)
    }

    @Test
    fun `changing rate fees or notes with the same grams is safe`() {
        val updated = purchase(1, grams = 10.0).copy(
            rate = 120.0,
            fees = 50.0,
            notes = "updated",
            totalCost = 1250.0
        )
        val check = PurchaseSafety.checkUpdate(
            updated = updated,
            purchases = listOf(purchase(1, grams = 10.0)),
            sales = listOf(sale(1, grams = 5.0))
        )

        assertTrue(check.isSafe)
    }

    @Test
    fun `changing purity away from a bucket with existing sales is blocked`() {
        val updated = purchase(1, grams = 10.0, purity = GoldPurity.K22)
        val check = PurchaseSafety.checkUpdate(
            updated = updated,
            purchases = listOf(purchase(1, grams = 10.0, purity = GoldPurity.K24)),
            sales = listOf(sale(1, grams = 5.0, purity = GoldPurity.K24))
        )

        assertFalse(check.isSafe)
    }
}
