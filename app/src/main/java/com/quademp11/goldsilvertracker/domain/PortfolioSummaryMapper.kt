package com.quademp11.goldsilvertracker.domain

import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.data.model.PortfolioSummary
import com.quademp11.goldsilvertracker.data.model.Purchase
import com.quademp11.goldsilvertracker.data.model.Sale

/**
 * Adds up saved purchases and subtracts sales from the matching metal and
 * purity bucket. The grams in the summary are the remaining weight. Costs stay
 * separate per currency so PKR and USD are never added together. No profit or
 * loss is computed here.
 */
fun List<Purchase>.toPortfolioSummary(sales: List<Sale> = emptyList()): PortfolioSummary {
    val buckets = LinkedHashMap<HoldingKey, BucketTotals>()
    val costs = mutableMapOf<String, Double>()

    forEach { purchase ->
        val key = HoldingsCalculator.keyFor(purchase)
        val bucket = buckets.getOrPut(key) { BucketTotals() }
        bucket.purchasedGrams += purchase.quantityGrams
        bucket.purchasedFineGrams += purchase.fineGrams
        costs[purchase.currency.code] = (costs[purchase.currency.code] ?: 0.0) + purchase.totalCost
    }

    var soldGoldGrams = 0.0
    var soldSilverGrams = 0.0

    sales.forEach { sale ->
        val key = HoldingsCalculator.keyFor(sale)
        buckets[key]?.let { bucket ->
            bucket.soldGrams += sale.quantityGrams
            bucket.soldFineGrams += sale.fineGrams
        }
        when (sale.metal) {
            MetalType.GOLD -> soldGoldGrams += sale.quantityGrams
            MetalType.SILVER -> soldSilverGrams += sale.quantityGrams
        }
    }

    var goldGrams = 0.0
    var goldFineGrams = 0.0
    var silverGrams = 0.0
    var silverFineGrams = 0.0

    buckets.forEach { (key, bucket) ->
        val remainingGrams = (bucket.purchasedGrams - bucket.soldGrams).coerceAtLeast(0.0)
        val remainingFineGrams =
            (bucket.purchasedFineGrams - bucket.soldFineGrams).coerceAtLeast(0.0)
        when (key.metal) {
            MetalType.GOLD -> {
                goldGrams += remainingGrams
                goldFineGrams += remainingFineGrams
            }

            MetalType.SILVER -> {
                silverGrams += remainingGrams
                silverFineGrams += remainingFineGrams
            }
        }
    }

    return PortfolioSummary(
        goldGrams = goldGrams,
        goldFineGrams = goldFineGrams,
        silverGrams = silverGrams,
        silverFineGrams = silverFineGrams,
        purchaseCount = size,
        costByCurrency = costs,
        goldSoldGrams = soldGoldGrams,
        silverSoldGrams = soldSilverGrams,
        saleCount = sales.size
    )
}

private class BucketTotals(
    var purchasedGrams: Double = 0.0,
    var purchasedFineGrams: Double = 0.0,
    var soldGrams: Double = 0.0,
    var soldFineGrams: Double = 0.0
)
