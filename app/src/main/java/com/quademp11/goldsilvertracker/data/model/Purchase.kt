package com.quademp11.goldsilvertracker.data.model

/**
 * A saved purchase record. Quantities are stored both as entered and in grams.
 * [totalCost] is the cost the user paid, including fees. Market value is never
 * stored because no price source is connected.
 */
data class Purchase(
    val id: Long = 0,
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
    val totalCost: Double,
    val purchaseDateEpochDay: Long,
    val fees: Double = 0.0,
    val notes: String = "",
    val createdAt: Long = 0,
    val updatedAt: Long = 0
)
