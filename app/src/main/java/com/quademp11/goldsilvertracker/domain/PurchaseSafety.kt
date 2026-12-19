package com.quademp11.goldsilvertracker.domain

import com.quademp11.goldsilvertracker.data.model.Currency
import com.quademp11.goldsilvertracker.data.model.GoldPurity
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.data.model.Purchase
import com.quademp11.goldsilvertracker.data.model.Sale

enum class PurchaseSafetyIssue {
    DELETE_BLOCKED_BY_SALES,
    UPDATE_BLOCKED_BY_SALES
}

data class PurchaseSafetyCheck(
    val isSafe: Boolean,
    val issue: PurchaseSafetyIssue? = null,
    val relatedSaleCount: Int = 0,
    val soldGrams: Double = 0.0,
    val availableAfterGrams: Double = 0.0
)

/**
 * Protects historical sales when a purchase is edited or deleted.
 *
 * Sales are not linked to one purchase row. The existing accounting matches a
 * sale with purchases by metal and gold purity, and the financial engine also
 * keeps currencies apart. A change is unsafe when the purchases left in any
 * affected group are less than the grams already sold.
 */
object PurchaseSafety {

    private data class Scope(
        val metal: MetalType,
        val purityKey: HoldingKey,
        val currency: Currency? = null
    )

    fun checkDelete(
        purchase: Purchase,
        purchases: List<Purchase>,
        sales: List<Sale>
    ): PurchaseSafetyCheck {
        val remainingPurchases = purchases.filter { it.id != purchase.id }
        val scopes = scopesFor(purchase)
        return checkScopes(remainingPurchases, sales, scopes, PurchaseSafetyIssue.DELETE_BLOCKED_BY_SALES)
    }

    fun checkUpdate(
        updated: Purchase,
        purchases: List<Purchase>,
        sales: List<Sale>
    ): PurchaseSafetyCheck {
        val old = purchases.firstOrNull { it.id == updated.id }
        val candidate = if (old == null) {
            purchases + updated
        } else {
            purchases.map { if (it.id == updated.id) updated else it }
        }
        val scopes = LinkedHashSet<Scope>()
        old?.let { scopes.addAll(scopesFor(it)) }
        scopes.addAll(scopesFor(updated))
        return checkScopes(candidate, sales, scopes.toList(), PurchaseSafetyIssue.UPDATE_BLOCKED_BY_SALES)
    }

    private fun checkScopes(
        purchases: List<Purchase>,
        sales: List<Sale>,
        scopes: List<Scope>,
        issue: PurchaseSafetyIssue
    ): PurchaseSafetyCheck {
        var checkedScope: Scope? = null
        var checkedSold = 0.0
        var checkedAvailable = 0.0
        var checkedSaleCount = 0

        for (scope in scopes) {
            val matchingSales = sales.filter { matches(it.metal, HoldingsCalculator.keyFor(it), it.currency, scope) }
            if (matchingSales.isEmpty()) continue
            val sold = matchingSales.sumOf { it.quantityGrams }
            val bought = purchases
                .filter { matches(it.metal, HoldingsCalculator.keyFor(it), it.currency, scope) }
                .sumOf { it.quantityGrams }
            if (bought + HoldingsCalculator.EPSILON < sold) {
                if (checkedScope == null || sold - bought > checkedSold - checkedAvailable) {
                    checkedScope = scope
                    checkedSold = sold
                    checkedAvailable = bought
                    checkedSaleCount = matchingSales.size
                }
            }
        }

        val blocked = checkedScope != null
        return PurchaseSafetyCheck(
            isSafe = !blocked,
            issue = if (blocked) issue else null,
            relatedSaleCount = if (blocked) checkedSaleCount else 0,
            soldGrams = if (blocked) checkedSold else 0.0,
            availableAfterGrams = if (blocked) checkedAvailable else 0.0
        )
    }

    private fun scopesFor(purchase: Purchase): List<Scope> {
        val purityKey = HoldingsCalculator.keyFor(purchase)
        return listOf(
            Scope(purchase.metal, purityKey),
            Scope(purchase.metal, purityKey, purchase.currency)
        )
    }

    private fun matches(
        metal: MetalType,
        purityKey: HoldingKey,
        currency: Currency,
        scope: Scope
    ): Boolean =
        metal == scope.metal &&
            purityKey == scope.purityKey &&
            (scope.currency == null || currency == scope.currency)
}
