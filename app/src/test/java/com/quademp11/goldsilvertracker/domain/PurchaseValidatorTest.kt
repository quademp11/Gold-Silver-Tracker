package com.quademp11.goldsilvertracker.domain

import com.quademp11.goldsilvertracker.data.model.Currency
import com.quademp11.goldsilvertracker.data.model.GoldPurity
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.data.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PurchaseValidatorTest {

    private fun input(
        metal: MetalType = MetalType.GOLD,
        quantity: String = "10",
        unit: WeightUnit = WeightUnit.GRAM,
        purity: GoldPurity = GoldPurity.K24,
        customPurity: String = "",
        rate: String = "100",
        rateUnit: WeightUnit = WeightUnit.GRAM,
        currency: Currency = Currency.PKR,
        date: Long = 1_000,
        today: Long = 1_000,
        fees: String = "",
        notes: String = ""
    ) = PurchaseFormInput(
        metal = metal,
        quantityText = quantity,
        unit = unit,
        purity = purity,
        customPurityText = customPurity,
        rateText = rate,
        rateUnit = rateUnit,
        currency = currency,
        purchaseDateEpochDay = date,
        todayEpochDay = today,
        feesText = fees,
        notes = notes
    )

    @Test
    fun `valid gram purchase builds a saved record`() {
        val result = PurchaseValidator.validate(input())

        assertTrue(result.isValid)
        val purchase = result.purchase!!
        assertEquals(10.0, purchase.quantityGrams, 0.0)
        assertEquals(10.0, purchase.fineGrams, 0.0)
        assertEquals(1000.0, purchase.totalCost, 0.0)
        assertEquals(WeightUnit.GRAM, purchase.unit)
        assertEquals(Currency.PKR, purchase.currency)
    }

    @Test
    fun `tola quantity converts to grams and cost uses the rate unit`() {
        val result = PurchaseValidator.validate(
            input(quantity = "1", unit = WeightUnit.TOLA, rate = "285000", rateUnit = WeightUnit.TOLA)
        )

        val purchase = result.purchase!!
        assertEquals(11.6638038, purchase.quantityGrams, 0.0)
        assertEquals(285000.0, purchase.totalCost, 0.001)
    }

    @Test
    fun `troy ounce quantity converts to grams`() {
        val result = PurchaseValidator.validate(
            input(
                quantity = "1",
                unit = WeightUnit.TROY_OUNCE,
                rate = "2000",
                rateUnit = WeightUnit.TROY_OUNCE,
                currency = Currency.USD
            )
        )

        val purchase = result.purchase!!
        assertEquals(31.1034768, purchase.quantityGrams, 0.0)
        assertEquals(2000.0, purchase.totalCost, 0.001)
    }

    @Test
    fun `22 karat gold uses a 22 over 24 fine weight`() {
        val purchase = PurchaseValidator.validate(input(purity = GoldPurity.K22)).purchase!!

        assertEquals(22.0 / 24.0, purchase.purityFactor, 0.0000001)
        assertEquals(10.0 * 22.0 / 24.0, purchase.fineGrams, 0.0000001)
    }

    @Test
    fun `custom purity uses the entered percentage`() {
        val purchase = PurchaseValidator.validate(
            input(purity = GoldPurity.CUSTOM, customPurity = "91.6")
        ).purchase!!

        assertEquals(0.916, purchase.purityFactor, 0.0000001)
        assertEquals(9.16, purchase.fineGrams, 0.0000001)
        assertEquals(91.6, purchase.customPurityPercent!!, 0.0)
    }

    @Test
    fun `silver has no purity and keeps the full weight`() {
        val purchase = PurchaseValidator.validate(
            input(metal = MetalType.SILVER, purity = GoldPurity.K18)
        ).purchase!!

        assertNull(purchase.purity)
        assertEquals(1.0, purchase.purityFactor, 0.0)
        assertEquals(10.0, purchase.fineGrams, 0.0)
    }

    @Test
    fun `fees are added to the total cost`() {
        val purchase = PurchaseValidator.validate(input(fees = "50")).purchase!!

        assertEquals(1050.0, purchase.totalCost, 0.0)
        assertEquals(50.0, purchase.fees, 0.0)
    }

    @Test
    fun `quantity and rate are required and must be positive`() {
        assertEquals(
            PurchaseError.REQUIRED,
            PurchaseValidator.validate(input(quantity = " ")).errors[PurchaseField.QUANTITY]
        )
        assertEquals(
            PurchaseError.MUST_BE_POSITIVE,
            PurchaseValidator.validate(input(quantity = "0")).errors[PurchaseField.QUANTITY]
        )
        assertEquals(
            PurchaseError.NOT_A_NUMBER,
            PurchaseValidator.validate(input(quantity = "abc")).errors[PurchaseField.QUANTITY]
        )
        assertEquals(
            PurchaseError.MUST_BE_POSITIVE,
            PurchaseValidator.validate(input(rate = "0")).errors[PurchaseField.RATE]
        )
        assertEquals(
            PurchaseError.REQUIRED,
            PurchaseValidator.validate(input(rate = "")).errors[PurchaseField.RATE]
        )
    }

    @Test
    fun `fees cannot be negative or text`() {
        assertEquals(
            PurchaseError.MUST_BE_ZERO_OR_MORE,
            PurchaseValidator.validate(input(fees = "-5")).errors[PurchaseField.FEES]
        )
        assertEquals(
            PurchaseError.NOT_A_NUMBER,
            PurchaseValidator.validate(input(fees = "fees")).errors[PurchaseField.FEES]
        )
    }

    @Test
    fun `custom purity must be between zero and one hundred`() {
        assertEquals(
            PurchaseError.REQUIRED,
            PurchaseValidator.validate(
                input(purity = GoldPurity.CUSTOM, customPurity = "")
            ).errors[PurchaseField.PURITY]
        )
        assertEquals(
            PurchaseError.OUT_OF_RANGE,
            PurchaseValidator.validate(
                input(purity = GoldPurity.CUSTOM, customPurity = "120")
            ).errors[PurchaseField.PURITY]
        )
    }

    @Test
    fun `a future date is rejected`() {
        assertEquals(
            PurchaseError.IN_FUTURE,
            PurchaseValidator.validate(input(date = 1_001, today = 1_000)).errors[PurchaseField.DATE]
        )
    }

    @Test
    fun `long notes are rejected`() {
        val result = PurchaseValidator.validate(input(notes = "a".repeat(501)))

        assertFalse(result.isValid)
        assertEquals(PurchaseError.TOO_LONG, result.errors[PurchaseField.NOTES])
    }
}
