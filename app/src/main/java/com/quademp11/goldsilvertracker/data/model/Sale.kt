package com.quademp11.goldsilvertracker.data.model

/**
 * A saved sale record. Quantities are stored both as entered and in grams.
 * [grossAmount] is quantity times rate. [netAmount] is the gross amount minus
 * fees. No profit or loss is stored: that needs a price source and the phase 3
 * scope keeps it out.
 */
data class Sale(
    val id: Long = 0,
    val transactionId: String = "",
    val metal: MetalType,
    val quantity: Double,
    val unit: WeightUnit,
    val quantityGrams: Double,
    val purity: GoldPurity?,
    val customPurityPercent: Double?,
    val purityFactor: Double,
    val fineGrams: Double,
    val rate: Double,
    val rateUnit: WeightUnit,
    val currency: Currency,
    val grossAmount: Double,
    val fees: Double = 0.0,
    val netAmount: Double,
    val saleDateEpochDay: Long,
    val notes: String = "",
    val createdAt: Long = 0,
    val updatedAt: Long = 0
)
