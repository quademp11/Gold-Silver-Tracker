package com.quademp11.goldsilvertracker.domain

import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.data.model.PortfolioSummary
import com.quademp11.goldsilvertracker.data.model.Purchase

/**
 * Adds up saved purchases into portfolio totals. Costs stay separate per
 * currency so PKR and USD are never added together.
 */
fun List<Purchase>.toPortfolioSummary(): PortfolioSummary {
    var goldGrams = 0.0
    var goldFineGrams = 0.0
    var silverGrams = 0.0
    var silverFineGrams = 0.0
    val costs = mutableMapOf<String, Double>()

    forEach { purchase ->
        when (purchase.metal) {
            MetalType.GOLD -> {
                goldGrams += purchase.quantityGrams
                goldFineGrams += purchase.fineGrams
            }

            MetalType.SILVER -> {
                silverGrams += purchase.quantityGrams
                silverFineGrams += purchase.fineGrams
            }
        }
        costs[purchase.currency.code] = (costs[purchase.currency.code] ?: 0.0) + purchase.totalCost
    }

    return PortfolioSummary(
        goldGrams = goldGrams,
        goldFineGrams = goldFineGrams,
        silverGrams = silverGrams,
        silverFineGrams = silverFineGrams,
        purchaseCount = size,
        costByCurrency = costs
    )
}
