package com.quademp11.goldsilvertracker.domain

import com.quademp11.goldsilvertracker.data.model.Currency
import com.quademp11.goldsilvertracker.data.model.GoldPurity
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.data.model.Purchase
import com.quademp11.goldsilvertracker.data.model.WeightUnit

enum class PurchaseField { QUANTITY, PURITY, RATE, FEES, DATE, NOTES }

enum class PurchaseError {
    REQUIRED,
    NOT_A_NUMBER,
    MUST_BE_POSITIVE,
    MUST_BE_ZERO_OR_MORE,
    OUT_OF_RANGE,
    IN_FUTURE,
    TOO_LONG
}

data class PurchaseFormInput(
    val metal: MetalType,
    val quantityText: String,
    val unit: WeightUnit,
    val purity: GoldPurity,
    val customPurityText: String,
    val rateText: String,
    val rateUnit: WeightUnit,
    val currency: Currency,
    val purchaseDateEpochDay: Long,
    val todayEpochDay: Long,
    val feesText: String,
    val notes: String
)

data class PurchaseValidation(
    val errors: Map<PurchaseField, PurchaseError> = emptyMap(),
    val purchase: Purchase? = null
) {
    val isValid: Boolean get() = errors.isEmpty() && purchase != null
}

/** Checks the purchase form and builds a saved record when every field is valid. */
object PurchaseValidator {

    const val MAX_NOTES_LENGTH = 500

    fun validate(input: PurchaseFormInput): PurchaseValidation {
        val errors = mutableMapOf<PurchaseField, PurchaseError>()

        val quantity = input.quantityText.trim().toDoubleOrNull()
        when {
            input.quantityText.isBlank() -> errors[PurchaseField.QUANTITY] = PurchaseError.REQUIRED
            quantity == null || !quantity.isFinite() ->
                errors[PurchaseField.QUANTITY] = PurchaseError.NOT_A_NUMBER

            quantity <= 0.0 -> errors[PurchaseField.QUANTITY] = PurchaseError.MUST_BE_POSITIVE
        }

        val rate = input.rateText.trim().toDoubleOrNull()
        when {
            input.rateText.isBlank() -> errors[PurchaseField.RATE] = PurchaseError.REQUIRED
            rate == null || !rate.isFinite() -> errors[PurchaseField.RATE] = PurchaseError.NOT_A_NUMBER
            rate <= 0.0 -> errors[PurchaseField.RATE] = PurchaseError.MUST_BE_POSITIVE
        }

        val fees = if (input.feesText.isBlank()) 0.0 else input.feesText.trim().toDoubleOrNull()
        when {
            fees == null || !fees.isFinite() -> errors[PurchaseField.FEES] = PurchaseError.NOT_A_NUMBER
            fees < 0.0 -> errors[PurchaseField.FEES] = PurchaseError.MUST_BE_ZERO_OR_MORE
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
                    errors[PurchaseField.PURITY] = PurchaseError.REQUIRED

                customPurity == null || !customPurity.isFinite() ->
                    errors[PurchaseField.PURITY] = PurchaseError.NOT_A_NUMBER

                customPurity <= 0.0 || customPurity > 100.0 ->
                    errors[PurchaseField.PURITY] = PurchaseError.OUT_OF_RANGE
            }
        }

        if (input.purchaseDateEpochDay > input.todayEpochDay) {
            errors[PurchaseField.DATE] = PurchaseError.IN_FUTURE
        }

        if (input.notes.length > MAX_NOTES_LENGTH) {
            errors[PurchaseField.NOTES] = PurchaseError.TOO_LONG
        }

        if (errors.isNotEmpty() || quantity == null || rate == null || fees == null) {
            return PurchaseValidation(errors = errors)
        }

        val purityFactor = if (isGold) input.purity.purityFactor(customPurity) else 1.0
        val quantityGrams = UnitConverter.toGrams(quantity, input.unit)
        val cost = (quantityGrams / input.rateUnit.gramsPerUnit) * rate + fees

        val purchase = Purchase(
            metal = input.metal,
            quantity = quantity,
            unit = input.unit,
            quantityGrams = quantityGrams,
            purity = if (isGold) input.purity else null,
            customPurityPercent = if (isGold && input.purity == GoldPurity.CUSTOM) customPurity else null,
            purityFactor = purityFactor,
            fineGrams = quantityGrams * purityFactor,
            rate = rate,
            rateUnit = input.rateUnit,
            currency = input.currency,
            totalCost = cost,
            purchaseDateEpochDay = input.purchaseDateEpochDay,
            fees = fees,
            notes = input.notes.trim()
        )

        return PurchaseValidation(purchase = purchase)
    }
}
