package com.quademp11.goldsilvertracker.domain

import com.quademp11.goldsilvertracker.data.model.Currency
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.data.model.Purchase
import com.quademp11.goldsilvertracker.data.model.Sale

/**
 * A snapshot of an exchange rate used when converting between currencies.
 * Rates are never invented: a missing snapshot means the conversion is
 * unavailable.
 */
data class ExchangeRateSnapshot(
    val from: Currency,
    val to: Currency,
    val rate: Double,
    val snapshotEpochMillis: Long = 0L
)

/**
 * Financial totals for one metal in one currency.
 */
data class MetalFinancialSummary(
    val metal: MetalType,
    val currency: Currency,
    val totalPurchasedGrams: Double = 0.0,
    val totalSoldGrams: Double = 0.0,
    val remainingGrams: Double = 0.0,
    val totalInvestment: Double = 0.0,
    val remainingCostBasis: Double = 0.0,
    val weightedAveragePurchaseRate: Double? = null,
    val realizedProfitLoss: Double = 0.0,
    val realizedAvailable: Boolean = true,
    val unrealizedProfitLoss: Double? = null,
    val hasMarketRate: Boolean = false,
    val marketRatePerGram: Double? = null
)

/**
 * Portfolio-wide financial totals. PKR and USD are never added together:
 * per-currency maps keep them apart. A combined total is only provided when
 * a single currency is involved or valid exchange rates are supplied.
 */
data class PortfolioFinancialSummary(
    val metals: List<MetalFinancialSummary> = emptyList(),
    val realizedProfitLossByCurrency: Map<Currency, Double> = emptyMap(),
    val totalInvestmentByCurrency: Map<Currency, Double> = emptyMap(),
    val remainingCostBasisByCurrency: Map<Currency, Double> = emptyMap(),
    val combinedRealizedProfitLoss: Double? = null,
    val combinedRealizedAvailable: Boolean = false,
    val unrealizedProfitLossByCurrency: Map<Currency, Double> = emptyMap()
)

/**
 * Dedicated, testable financial calculation engine.
 *
 * All quantities use the existing gram-based system. Gold purity is matched
 * through [HoldingsCalculator.keyFor], so a purity adjustment is never applied
 * twice. Costs and proceeds stay separate per currency.
 */
object FinancialCalculator {

    private data class BucketKey(
        val metal: MetalType,
        val purityKey: HoldingKey,
        val currency: Currency
    )

    private sealed class Event {
        abstract val date: Long
        data class PurchaseEvent(val purchase: Purchase) : Event() {
            override val date: Long get() = purchase.purchaseDateEpochDay
        }
        data class SaleEvent(val sale: Sale) : Event() {
            override val date: Long get() = sale.saleDateEpochDay
        }
    }

    private data class BucketResult(
        val metal: MetalType,
        val currency: Currency,
        val totalPurchasedGrams: Double,
        val totalSoldGrams: Double,
        val remainingGrams: Double,
        val totalInvestment: Double,
        val remainingCostBasis: Double,
        val realized: Double,
        val realizedAvailable: Boolean
    )

    /**
     * Calculates the full financial summary for the given purchases and sales.
     */
    fun calculate(
        purchases: List<Purchase>,
        sales: List<Sale>,
        marketRates: Map<Currency, Map<MetalType, Double?>> = emptyMap(),
        exchangeRates: List<ExchangeRateSnapshot> = emptyList()
    ): PortfolioFinancialSummary {
        // Collect distinct buckets from both purchases and sales.
        val bucketKeys = linkedSetOf<BucketKey>()
        purchases.forEach { p ->
            bucketKeys.add(BucketKey(p.metal, HoldingsCalculator.keyFor(p), p.currency))
        }
        sales.forEach { s ->
            bucketKeys.add(BucketKey(s.metal, HoldingsCalculator.keyFor(s), s.currency))
        }

        val bucketResults = mutableListOf<BucketResult>()

        for (key in bucketKeys) {
            val bucketPurchases = purchases.filter {
                it.metal == key.metal &&
                    HoldingsCalculator.keyFor(it) == key.purityKey &&
                    it.currency == key.currency
            }
            val bucketSales = sales.filter {
                it.metal == key.metal &&
                    HoldingsCalculator.keyFor(it) == key.purityKey &&
                    it.currency == key.currency
            }

            val hasCostBasis = bucketPurchases.isNotEmpty()
            val result = computeBucket(bucketPurchases, bucketSales, hasCostBasis)
            bucketResults.add(
                BucketResult(
                    metal = key.metal,
                    currency = key.currency,
                    totalPurchasedGrams = result.totalPurchasedGrams,
                    totalSoldGrams = result.totalSoldGrams,
                    remainingGrams = result.remainingGrams,
                    totalInvestment = result.totalInvestment,
                    remainingCostBasis = result.remainingCostBasis,
                    realized = result.realized,
                    realizedAvailable = if (bucketSales.isEmpty()) true else hasCostBasis
                )
            )
        }

        // Aggregate per metal + currency.
        val metalCurrencyAgg = linkedMapOf<Pair<MetalType, Currency>, MutableList<BucketResult>>()
        bucketResults.forEach { br ->
            metalCurrencyAgg.getOrPut(br.metal to br.currency) { mutableListOf() }.add(br)
        }

        val metalSummaries = mutableListOf<MetalFinancialSummary>()
        val realizedByCurrency = mutableMapOf<Currency, Double>()
        val investmentByCurrency = mutableMapOf<Currency, Double>()
        val costBasisByCurrency = mutableMapOf<Currency, Double>()
        val unrealizedByCurrency = mutableMapOf<Currency, Double>()

        for ((mc, buckets) in metalCurrencyAgg) {
            val (metal, currency) = mc
            val totalPurchased = buckets.sumOf { it.totalPurchasedGrams }
            val totalSold = buckets.sumOf { it.totalSoldGrams }
            val remaining = buckets.sumOf { it.remainingGrams }.coerceAtLeast(0.0)
            val investment = buckets.sumOf { it.totalInvestment }
            val costBasis = buckets.sumOf { it.remainingCostBasis }.coerceAtLeast(0.0)
            val realized = buckets.sumOf { it.realized }
            val realizedAvailable = buckets.all { it.realizedAvailable }
            val wac = if (totalPurchased > 0.0) investment / totalPurchased else null

            // Market rate lookup with optional currency conversion.
            val priceCurrency = marketRates.keys.firstOrNull { it == currency }
                ?: marketRates.keys.firstOrNull()
            val rawPrice = marketRates[currency]?.get(metal)
                ?: (if (priceCurrency != null && priceCurrency != currency) {
                    val p = marketRates[priceCurrency]?.get(metal)
                    if (p != null) {
                        val rate = findRate(exchangeRates, priceCurrency, currency)
                        if (rate != null) p * rate else null
                    } else null
                } else null)
            // Only use rawPrice if its source currency matches or conversion succeeded.
            val priceInCurrency = if (marketRates.containsKey(currency)) {
                marketRates[currency]?.get(metal)
            } else {
                val pc = marketRates.keys.firstOrNull()
                if (pc != null && pc != currency) {
                    val p = marketRates[pc]?.get(metal)
                    val r = findRate(exchangeRates, pc, currency)
                    if (p != null && r != null) p * r else null
                } else null
            }
            val hasMarketRate = priceInCurrency != null
            val unrealized = if (hasMarketRate) remaining * priceInCurrency!! - costBasis else null

            val summary = MetalFinancialSummary(
                metal = metal,
                currency = currency,
                totalPurchasedGrams = totalPurchased,
                totalSoldGrams = totalSold,
                remainingGrams = remaining,
                totalInvestment = investment,
                remainingCostBasis = costBasis,
                weightedAveragePurchaseRate = wac,
                realizedProfitLoss = realized,
                realizedAvailable = realizedAvailable,
                unrealizedProfitLoss = unrealized,
                hasMarketRate = hasMarketRate,
                marketRatePerGram = priceInCurrency
            )
            metalSummaries.add(summary)

            // Aggregate by currency across metals.
            realizedByCurrency[currency] = (realizedByCurrency[currency] ?: 0.0) + realized
            investmentByCurrency[currency] = (investmentByCurrency[currency] ?: 0.0) + investment
            costBasisByCurrency[currency] = (costBasisByCurrency[currency] ?: 0.0) + costBasis
            if (unrealized != null) {
                unrealizedByCurrency[currency] = (unrealizedByCurrency[currency] ?: 0.0) + unrealized
            }
        }

        // Combined realized P/L.
        val currencies = realizedByCurrency.keys.toList()
        val combined: Double?
        val combinedAvailable: Boolean
        if (currencies.isEmpty()) {
            combined = 0.0
            combinedAvailable = true
        } else if (currencies.size == 1) {
            combined = realizedByCurrency.values.first()
            combinedAvailable = realizedByCurrency.isNotEmpty() && realizedByCurrency.values.all { true }
        } else {
            // Try to convert all to the first currency.
            val base = currencies.first()
            var total = realizedByCurrency[base] ?: 0.0
            var ok = true
            for (c in currencies.drop(1)) {
                val r = findRate(exchangeRates, c, base)
                if (r == null) { ok = false; break }
                total += (realizedByCurrency[c] ?: 0.0) * r
            }
            if (ok) {
                combined = total
                combinedAvailable = true
            } else {
                combined = null
                combinedAvailable = false
            }
        }
        // realizedAvailable for combined: all groups available.
        val allAvailable = bucketResults.all { it.realizedAvailable }
        val finalCombinedAvailable = if (currencies.isEmpty()) true else allAvailable && combinedAvailable

        return PortfolioFinancialSummary(
            metals = metalSummaries,
            realizedProfitLossByCurrency = realizedByCurrency,
            totalInvestmentByCurrency = investmentByCurrency,
            remainingCostBasisByCurrency = costBasisByCurrency,
            combinedRealizedProfitLoss = if (finalCombinedAvailable) combined else null,
            combinedRealizedAvailable = finalCombinedAvailable,
            unrealizedProfitLossByCurrency = unrealizedByCurrency
        )
    }

    private data class BucketCalc(
        val totalPurchasedGrams: Double,
        val totalSoldGrams: Double,
        val remainingGrams: Double,
        val totalInvestment: Double,
        val remainingCostBasis: Double,
        val realized: Double
    )

    private fun computeBucket(
        purchases: List<Purchase>,
        sales: List<Sale>,
        hasCostBasis: Boolean
    ): BucketCalc {
        val totalPurchasedGrams = purchases.sumOf { it.quantityGrams }
        val totalSoldGrams = sales.sumOf { it.quantityGrams }
        val totalInvestment = purchases.sumOf { it.totalCost }

        // Moving average by date; purchases before sales on the same date.
        val events = mutableListOf<Event>()
        purchases.forEach { events.add(Event.PurchaseEvent(it)) }
        sales.forEach { events.add(Event.SaleEvent(it)) }
        events.sortWith(compareBy<Event> { it.date }.thenBy { if (it is Event.PurchaseEvent) 0 else 1 })

        var grams = 0.0
        var cost = 0.0
        var realized = 0.0

        for (e in events) {
            when (e) {
                is Event.PurchaseEvent -> {
                    grams += e.purchase.quantityGrams
                    cost += e.purchase.totalCost
                }
                is Event.SaleEvent -> {
                    val avg = if (grams > 0.0) cost / grams else 0.0
                    val cogs = e.sale.quantityGrams * avg
                    realized += e.sale.netAmount - cogs
                    grams -= e.sale.quantityGrams
                    cost -= e.sale.quantityGrams * avg
                }
            }
        }

        val remainingGrams = grams.coerceAtLeast(0.0)
        val remainingCostBasis = cost.coerceAtLeast(0.0)

        return BucketCalc(
            totalPurchasedGrams = totalPurchasedGrams,
            totalSoldGrams = totalSoldGrams,
            remainingGrams = remainingGrams,
            totalInvestment = totalInvestment,
            remainingCostBasis = if (hasCostBasis) remainingCostBasis else 0.0,
            realized = if (hasCostBasis) realized else 0.0
        )
    }

    private fun findRate(
        snapshots: List<ExchangeRateSnapshot>,
        from: Currency,
        to: Currency
    ): Double? {
        if (from == to) return 1.0
        return snapshots.firstOrNull { it.from == from && it.to == to }?.rate
    }

    // ---- Convenience helpers for tests and callers ----

    fun totalPurchasedGrams(
        purchases: List<Purchase>,
        metal: MetalType? = null,
        currency: Currency? = null
    ): Double = purchases
        .filter { metal == null || it.metal == metal }
        .filter { currency == null || it.currency == currency }
        .sumOf { it.quantityGrams }

    fun totalSoldGrams(
        sales: List<Sale>,
        metal: MetalType? = null,
        currency: Currency? = null
    ): Double = sales
        .filter { metal == null || it.metal == metal }
        .filter { currency == null || it.currency == currency }
        .sumOf { it.quantityGrams }

    fun totalInvestment(
        purchases: List<Purchase>,
        currency: Currency? = null
    ): Double = purchases
        .filter { currency == null || it.currency == currency }
        .sumOf { it.totalCost }

    fun weightedAveragePurchaseRate(purchases: List<Purchase>): Double? {
        if (purchases.isEmpty()) return null
        val currencies = purchases.map { it.currency }.distinct()
        if (currencies.size > 1) return null
        val totalGrams = purchases.sumOf { it.quantityGrams }
        if (totalGrams <= 0.0) return null
        return purchases.sumOf { it.totalCost } / totalGrams
    }

    fun weightedAveragePurchaseRate(purchases: List<Purchase>, currency: Currency): Double? =
        weightedAveragePurchaseRate(purchases.filter { it.currency == currency })

    fun remainingCostBasis(
        purchases: List<Purchase>,
        sales: List<Sale>,
        currency: Currency? = null
    ): Double {
        val filteredPurchases = if (currency == null) purchases else purchases.filter { it.currency == currency }
        val filteredSales = if (currency == null) sales else sales.filter { it.currency == currency }
        val result = calculate(filteredPurchases, filteredSales)
        return if (currency == null) {
            result.remainingCostBasisByCurrency.values.sum()
        } else {
            result.remainingCostBasisByCurrency[currency] ?: 0.0
        }
    }

    fun realizedProfitLoss(
        purchases: List<Purchase>,
        sales: List<Sale>,
        currency: Currency? = null
    ): Double? {
        val filteredPurchases = if (currency == null) purchases else purchases.filter { it.currency == currency }
        val filteredSales = if (currency == null) sales else sales.filter { it.currency == currency }
        val result = calculate(filteredPurchases, filteredSales)
        return if (currency == null) {
            val currencies = result.realizedProfitLossByCurrency.keys
            if (currencies.size > 1) null else result.realizedProfitLossByCurrency.values.firstOrNull() ?: 0.0
        } else {
            result.realizedProfitLossByCurrency[currency] ?: 0.0
        }
    }

    fun realizedProfitLossByCurrency(
        purchases: List<Purchase>,
        sales: List<Sale>
    ): Map<Currency, Double> = calculate(purchases, sales).realizedProfitLossByCurrency

    fun unrealizedProfitLoss(
        remainingGrams: Double,
        remainingCostBasis: Double,
        marketRatePerGram: Double?
    ): Double? {
        if (marketRatePerGram == null) return null
        return remainingGrams * marketRatePerGram - remainingCostBasis
    }
}
