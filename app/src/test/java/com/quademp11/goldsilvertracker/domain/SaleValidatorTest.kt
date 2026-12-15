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

class SaleValidatorTest {

    private fun input(
        metal: MetalType = MetalType.GOLD,
        quantity: String = "5",
        unit: WeightUnit = WeightUnit.GRAM,
        purity: GoldPurity = GoldPurity.K24,
        customPurity: String = "",
        rate: String = "100",
        rateUnit: WeightUnit = WeightUnit.GRAM,
        currency: Currency = Currency.PKR,
        date: Long = 1_000,
        today: Long = 1_000,
        fees: String = "",
        notes: String = "",
        available: Double = 10.0
    ) = SaleFormInput(
        metal = metal,
        quantityText = quantity,
        unit = unit,
        purity = purity,
        customPurityText = customPurity,
        rateText = rate,
        rateUnit = rateUnit,
        currency = currency,
        saleDateEpochDay = date,
        todayEpochDay = today,
        feesText = fees,
        notes = notes,
        availableGrams = available
    )

    @Test
    fun `valid gram sale builds a saved record`() {
        val result = SaleValidator.validate(input(quantity = "4", rate = "250"))

        assertTrue(result.isValid)
        val sale = result.sale!!
        assertEquals(4.0, sale.quantityGrams, 0.0)
        assertEquals(1000.0, sale.grossAmount, 0.0)
        assertEquals(1000.0, sale.netAmount, 0.0)
        assertEquals(Currency.PKR, sale.currency)
    }

    @Test
    fun `tola sale converts to grams and gross uses the rate unit`() {
        val sale = SaleValidator.validate(
            input(
                quantity = "1",
                unit = WeightUnit.TOLA,
                rate = "285000",
                rateUnit = WeightUnit.TOLA,
                available = 100.0
            )
        ).sale!!

        assertEquals(11.6638038, sale.quantityGrams, 0.0)
        assertEquals(285000.0, sale.grossAmount, 0.001)
    }

    @Test
    fun `troy ounce sale converts to grams`() {
        val sale = SaleValidator.validate(
            input(
                quantity = "1",
                unit = WeightUnit.TROY_OUNCE,
                rate = "2000",
                rateUnit = WeightUnit.TROY_OUNCE,
                currency = Currency.USD,
                available = 100.0
            )
        ).sale!!

        assertEquals(31.1034768, sale.quantityGrams, 0.0)
        assertEquals(2000.0, sale.grossAmount, 0.001)
    }

    @Test
    fun `22 karat sale keeps the purchase fine weight factor`() {
        val sale = SaleValidator.validate(input(purity = GoldPurity.K22)).sale!!

        assertEquals(22.0 / 24.0, sale.purityFactor, 0.0000001)
        assertEquals(5.0 * 22.0 / 24.0, sale.fineGrams, 0.0000001)
    }

    @Test
    fun `custom purity uses the entered percentage`() {
        val sale = SaleValidator.validate(
            input(purity = GoldPurity.CUSTOM, customPurity = "91.6")
        ).sale!!

        assertEquals(0.916, sale.purityFactor, 0.0000001)
        assertEquals(91.6, sale.customPurityPercent!!, 0.0)
    }

    @Test
    fun `silver has no purity and keeps its full weight`() {
        val sale = SaleValidator.validate(
            input(metal = MetalType.SILVER, purity = GoldPurity.K22)
        ).sale!!

        assertNull(sale.purity)
        assertEquals(1.0, sale.purityFactor, 0.0)
        assertEquals(5.0, sale.fineGrams, 0.0)
    }

    @Test
    fun `fees are taken out of the gross amount`() {
        val sale = SaleValidator.validate(input(quantity = "5", rate = "100", fees = "50")).sale!!

        assertEquals(500.0, sale.grossAmount, 0.0)
        assertEquals(450.0, sale.netAmount, 0.0)
        assertEquals(50.0, sale.fees, 0.0)
    }

    @Test
    fun `selling exactly the available grams is allowed`() {
        val result = SaleValidator.validate(input(quantity = "10", available = 10.0))

        assertTrue(result.isValid)
        assertEquals(10.0, result.sale!!.quantityGrams, 0.0)
    }

    @Test
    fun `selling more than the available grams is rejected`() {
        val result = SaleValidator.validate(input(quantity = "10.5", available = 10.0))

        assertFalse(result.isValid)
        assertEquals(SaleError.EXCEEDS_HOLDINGS, result.errors[SaleField.QUANTITY])
        assertNull(result.sale)
    }

    @Test
    fun `selling with no holdings is rejected`() {
        val result = SaleValidator.validate(input(quantity = "1", available = 0.0))

        assertEquals(SaleError.EXCEEDS_HOLDINGS, result.errors[SaleField.QUANTITY])
    }

    @Test
    fun `tola sale is checked against the available grams`() {
        val result = SaleValidator.validate(
            input(quantity = "1", unit = WeightUnit.TOLA, available = 10.0)
        )

        assertEquals(SaleError.EXCEEDS_HOLDINGS, result.errors[SaleField.QUANTITY])
    }

    @Test
    fun `quantity and rate are required and must be positive`() {
        assertEquals(
            SaleError.REQUIRED,
            SaleValidator.validate(input(quantity = " ")).errors[SaleField.QUANTITY]
        )
        assertEquals(
            SaleError.MUST_BE_POSITIVE,
            SaleValidator.validate(input(quantity = "0")).errors[SaleField.QUANTITY]
        )
        assertEquals(
            SaleError.NOT_A_NUMBER,
            SaleValidator.validate(input(quantity = "abc")).errors[SaleField.QUANTITY]
        )
        assertEquals(
            SaleError.MUST_BE_POSITIVE,
            SaleValidator.validate(input(rate = "0")).errors[SaleField.RATE]
        )
        assertEquals(
            SaleError.REQUIRED,
            SaleValidator.validate(input(rate = "")).errors[SaleField.RATE]
        )
    }

    @Test
    fun `fees cannot be negative, text or above the gross amount`() {
        assertEquals(
            SaleError.MUST_BE_ZERO_OR_MORE,
            SaleValidator.validate(input(fees = "-5")).errors[SaleField.FEES]
        )
        assertEquals(
            SaleError.NOT_A_NUMBER,
            SaleValidator.validate(input(fees = "fees")).errors[SaleField.FEES]
        )
        assertEquals(
            SaleError.FEES_TOO_HIGH,
            SaleValidator.validate(input(quantity = "1", rate = "100", fees = "200"))
                .errors[SaleField.FEES]
        )
    }

    @Test
    fun `custom purity must be between zero and one hundred`() {
        assertEquals(
            SaleError.REQUIRED,
            SaleValidator.validate(
                input(purity = GoldPurity.CUSTOM, customPurity = "")
            ).errors[SaleField.PURITY]
        )
        assertEquals(
            SaleError.OUT_OF_RANGE,
            SaleValidator.validate(
                input(purity = GoldPurity.CUSTOM, customPurity = "120")
            ).errors[SaleField.PURITY]
        )
    }

    @Test
    fun `a future sale date is rejected`() {
        assertEquals(
            SaleError.IN_FUTURE,
            SaleValidator.validate(input(date = 1_001, today = 1_000)).errors[SaleField.DATE]
        )
    }

    @Test
    fun `long notes are rejected`() {
        val result = SaleValidator.validate(input(notes = "a".repeat(501)))

        assertFalse(result.isValid)
        assertEquals(SaleError.TOO_LONG, result.errors[SaleField.NOTES])
    }
}
