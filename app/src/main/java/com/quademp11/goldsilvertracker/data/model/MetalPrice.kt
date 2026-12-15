package com.quademp11.goldsilvertracker.data.model

/**
 * A price point for a metal. Every value is optional because no price source is
 * connected yet. A null value means "not available", never a made-up number.
 */
data class MetalPrice(
    val metal: MetalType,
    val pricePerGram: Double? = null,
    val pricePerTola: Double? = null,
    val dailyChangePercent: Double? = null,
    val lastUpdatedEpochMillis: Long? = null,
    val currencyCode: String? = null,
    val source: String? = null,
    val isStale: Boolean = false,
    val delayedMinutes: Int? = null
) {
    val hasRate: Boolean
        get() = pricePerGram != null || pricePerTola != null
}
