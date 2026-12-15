package com.quademp11.goldsilvertracker.data.model

/**
 * Totals built from saved purchases and sales. Grams are gross weights; fine
 * grams are purity adjusted. Gold and silver grams are what is left after every
 * sale. Costs are grouped by currency because PKR and USD cannot be added
 * together. Market value and profit/loss stay out of this model on purpose:
 * they need a price source.
 */
data class PortfolioSummary(
    val goldGrams: Double = 0.0,
    val goldFineGrams: Double = 0.0,
    val silverGrams: Double = 0.0,
    val silverFineGrams: Double = 0.0,
    val purchaseCount: Int = 0,
    val costByCurrency: Map<String, Double> = emptyMap(),
    val goldSoldGrams: Double = 0.0,
    val silverSoldGrams: Double = 0.0,
    val saleCount: Int = 0
) {
    val hasHoldings: Boolean get() = purchaseCount > 0

    fun costFor(currencyCode: String): Double = costByCurrency[currencyCode] ?: 0.0

    fun soldGramsFor(metal: MetalType): Double = when (metal) {
        MetalType.GOLD -> goldSoldGrams
        MetalType.SILVER -> silverSoldGrams
    }
}
