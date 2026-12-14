package com.quademp11.goldsilvertracker.data.model

/**
 * A price point for a metal. Values are not filled in yet because no price
 * source is connected. This model only defines the shape of the data.
 */
data class MetalPrice(
    val metal: MetalType,
    val pricePerGram: Double? = null,
    val currencyCode: String? = null
)
