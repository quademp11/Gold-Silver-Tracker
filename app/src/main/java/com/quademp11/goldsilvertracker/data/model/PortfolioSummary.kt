package com.quademp11.goldsilvertracker.data.model

/**
 * Aggregated portfolio figures. All values are optional and stay null until the
 * user adds holdings in a later phase.
 */
data class PortfolioSummary(
    val totalInvestment: Double? = null,
    val currentValue: Double? = null,
    val profitLoss: Double? = null,
    val profitLossPercent: Double? = null,
    val currencyCode: String? = null
)
