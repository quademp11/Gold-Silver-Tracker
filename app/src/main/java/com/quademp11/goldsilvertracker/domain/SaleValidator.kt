package com.quademp11.goldsilvertracker.domain

import com.quademp11.goldsilvertracker.data.model.Currency
import com.quademp11.goldsilvertracker.data.model.GoldPurity
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.data.model.Sale
import com.quademp11.goldsilvertracker.data.model.WeightUnit

enum class SaleField { QUANTITY, PURITY, RATE, FEES, DATE, NOTES }

enum class SaleError {
    REQUIRED,
    NOT_A_NUMBER,
    MUST_BE_POSITIVE,
    MUST_BE_ZERO_OR_MORE,
    OUT_OF_RANGE,
    IN_FUTURE,
    TOO_LONG,
    EXCEEDS_HOLDINGS,
    FEES_TOO_HIGH
}

data class SaleFormInput(
    val metal: MetalType,
    val quantityText: String,
    val unit: WeightUnit,
    val purity: GoldPurity,
    val customPurityText: String,
    val rateText: String,
    val rateUnit: WeightUnit,
    val currency: Currency,
    val saleDateEpochDay: Long,
    val todayEpochDay: Long,
    val feesText: String,
    val notes: String,
    val availableGrams: Double
)

data class SaleValidation(
    val errors: Map<SaleField, SaleError> = emptyMap(),
    val sale: Sale? = null
) {
    val isValid: Boolean get() = errors.isEmpty() && sale != null
}

/**
 * Checks the sale form and builds a saved record. A sale can never be more than
 * the grams still held for the same metal and purity.
 */
object SaleValidator {

    const val MAX_NOTES_LENGTH = 500

    fun validate(input: SaleFormInput): SaleValidation {
        val errors = mutableMapOf<SaleField, SaleError>()

        val quantity = input.quantityText.trim().toDoubleOrNull()
        when {
            input.quantityText.isBlank() -> errors[SaleField.QUANTITY] = SaleError.REQUIRED
            quantity == null || !quantity.isFinite() ->
                errors[SaleField.QUANTITY] = SaleError.NOT_A_NUMBER

            quantity <= 0.0 -> errors[SaleField.QUANTITY] = SaleError.MUST_BE_POSITIVE
        }

        val rate = input.rateText.trim().toDoubleOrNull()
        when {
            input.rateText.isBlank() -> errors[SaleField.RATE] = SaleError.REQUIRED
            rate == null || !rate.isFinite() -> errors[SaleField.RATE] = SaleError.NOT_A_NUMBER
            rate <= 0.0 -> errors[SaleField.RATE] = SaleError.MUST_BE_POSITIVE
        }

        val fees = if (input.feesText.isBlank()) 0.0 else input.feesText.trim().toDoubleOrNull()
        when {
            fees == null || !fees.isFinite() -> errors[SaleField.FEES] = SaleError.NOT_A_NUMBER
            fees < 0.0 -> errors[SaleField.FEES] = SaleError.MUST_BE_ZERO_OR_MORE
        }

        val isGold = input.metal == MetalType.GOLD
        val customPurity = if (input.customPurityText.isBlank()) {
            null
        } else {
            input.customPurityText.trim().toDoubleOrNull()
        }
        if (isGold && input.purity == GoldPurity.CUSTOM) {
            when {
                input.customPurityText.isBlank() ->
                    errors[SaleField.PURITY] = SaleError.REQUIRED

                customPurity == null || !customPurity.isFinite() ->
                    errors[SaleField.PURITY] = SaleError.NOT_A_NUMBER

                customPurity <= 0.0 || customPurity > 100.0 ->
                    errors[SaleField.PURITY] = SaleError.OUT_OF_RANGE
            }
        }

        val quantityGrams = if (quantity != null && quantity.isFinite() && quantity > 0.0) {
            UnitConverter.toGrams(quantity, input.unit)
        } else {
            null
        }

        if (quantityGrams != null &&
            !HoldingsCalculator.isWithinHoldings(quantityGrams, input.availableGrams)
        ) {
            errors[SaleField.QUANTITY] = SaleError.EXCEEDS_HOLDINGS
        }

        val grossAmount = if (quantityGrams != null && rate != null && rate.isFinite() && rate > 0.0) {
            (quantityGrams / input.rateUnit.gramsPerUnit) * rate
        } else {
            null
        }

        if (fees != null && grossAmount != null &&
            fees > grossAmount + HoldingsCalculator.EPSILON &&
            errors[SaleField.FEES] == null
        ) {
            errors[SaleField.FEES] = SaleError.FEES_TOO_HIGH
        }

        if (input.saleDateEpochDay > input.todayEpochDay) {
            errors[SaleField.DATE] = SaleError.IN_FUTURE
        }

        if (input.notes.length > MAX_NOTES_LENGTH) {
            errors[SaleField.NOTES] = SaleError.TOO_LONG
        }

        if (errors.isNotEmpty() || quantity == null || rate == null || fees == null ||
            quantityGrams == null || grossAmount == null
        ) {
            return SaleValidation(errors = errors)
        }

        val purityFactor = if (isGold) input.purity.purityFactor(customPurity) else 1.0

        val sale = Sale(
            metal = input.metal,
            quantity = quantity,
            unit = input.unit,
            quantityGrams = quantityGrams,
            purity = if (isGold) input.purity else null,
            customPurityPercent = if (isGold && input.purity == GoldPurity.CUSTOM) {
                customPurity
            } else {
                null
            },
            purityFactor = purityFactor,
            fineGrams = quantityGrams * purityFactor,
            rate = rate,
            rateUnit = input.rateUnit,
            currency = input.currency,
            grossAmount = grossAmount,
            fees = fees,
            netAmount = grossAmount - fees,
            saleDateEpochDay = input.saleDateEpochDay,
            notes = input.notes.trim()
        )

        return SaleValidation(sale = sale)
    }
}
