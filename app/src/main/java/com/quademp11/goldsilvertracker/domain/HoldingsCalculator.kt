package com.quademp11.goldsilvertracker.domain

import com.quademp11.goldsilvertracker.data.model.GoldPurity
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.data.model.Purchase
import com.quademp11.goldsilvertracker.data.model.Sale

/**
 * Matches sales against purchases. A holding is matched by metal and, for gold,
 * by purity. Grams are the common unit, so every comparison is in grams.
 */
data class HoldingKey(
    val metal: MetalType,
    val purity: GoldPurity? = null,
    val customPurityPercent: Double? = null
)

object HoldingsCalculator {

    /** Tolerance for floating point gram comparisons. */
    const val EPSILON = 1e-6

    fun keyFor(
        metal: MetalType,
        purity: GoldPurity?,
        customPurityPercent: Double?
    ): HoldingKey {
        if (metal != MetalType.GOLD) return HoldingKey(metal)
        val custom = if (purity == GoldPurity.CUSTOM) {
            customPurityPercent?.let { UnitConverter.round(it, 4) }
        } else {
            null
        }
        return HoldingKey(metal, purity, custom)
    }

    fun keyFor(purchase: Purchase): HoldingKey =
        keyFor(purchase.metal, purchase.purity, purchase.customPurityPercent)

    fun keyFor(sale: Sale): HoldingKey =
        keyFor(sale.metal, sale.purity, sale.customPurityPercent)

    /**
     * Grams still held for one matching bucket. A sale that is being edited is
     * left out, so a user can keep its own quantity.
     */
    fun remainingGrams(
        purchases: List<Purchase>,
        sales: List<Sale>,
        key: HoldingKey,
        excludingSaleId: Long = 0L
    ): Double {
        val bought = purchases
            .filter { keyFor(it) == key }
            .sumOf { it.quantityGrams }
        val sold = sales
            .filter { sale ->
                (excludingSaleId <= 0L || sale.id != excludingSaleId) && keyFor(sale) == key
            }
            .sumOf { it.quantityGrams }
        return (bought - sold).coerceAtLeast(0.0)
    }

    fun remainingGramsFor(
        purchases: List<Purchase>,
        sales: List<Sale>,
        metal: MetalType,
        purity: GoldPurity?,
        customPurityPercent: Double?,
        excludingSaleId: Long = 0L
    ): Double = remainingGrams(
        purchases = purchases,
        sales = sales,
        key = keyFor(metal, purity, customPurityPercent),
        excludingSaleId = excludingSaleId
    )

    fun isWithinHoldings(quantityGrams: Double, availableGrams: Double): Boolean =
        quantityGrams <= availableGrams + EPSILON
}
