package com.quademp11.goldsilvertracker.domain

import com.quademp11.goldsilvertracker.data.model.Currency
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.data.model.Purchase
import com.quademp11.goldsilvertracker.data.model.Sale
import java.time.LocalDate
import java.time.ZoneOffset

object AnalyticsCalculator {

    fun metalAnalytics(
        purchases: List<Purchase>,
        sales: List<Sale>,
        metal: MetalType,
        currency: Currency,
        marketRatePerGram: Double? = null
    ): MetalAnalytics {
        val fp = purchases.filter { it.metal == metal && it.currency == currency }
        val fs = sales.filter { it.metal == metal && it.currency == currency }
        val totalPurchased = fp.sumOf { it.quantityGrams }
        val totalSold = fs.sumOf { it.quantityGrams }
        val remaining = (totalPurchased - totalSold).coerceAtLeast(0.0)
        val investment = fp.sumOf { it.totalCost }
        val avgCost = if (totalPurchased > 0.0) investment / totalPurchased else null
        val remainingCostBasis = FinancialCalculator.remainingCostBasis(fp, fs, currency)
        val realized = FinancialCalculator.realizedProfitLoss(fp, fs, currency) ?: 0.0
        val unrealized = FinancialCalculator.unrealizedProfitLoss(remaining, remainingCostBasis, marketRatePerGram)
        val marketValue = marketRatePerGram?.let { remaining * it }
        val returnPercent = if (investment > 0.0) {
            val total = realized + (unrealized ?: 0.0)
            (total / investment) * 100.0
        } else null
        return MetalAnalytics(
            metal = metal,
            currency = currency,
            totalPurchasedGrams = totalPurchased,
            totalSoldGrams = totalSold,
            remainingGrams = remaining,
            averagePurchaseCost = avgCost,
            currentMarketValue = marketValue,
            realizedProfitLoss = realized,
            unrealizedProfitLoss = unrealized,
            returnPercent = returnPercent
        )
    }

    fun purityBreakdown(purchases: List<Purchase>, metal: MetalType = MetalType.GOLD): List<PurityBreakdown> {
        return purchases.filter { it.metal == metal }
            .groupBy { it.purity?.name ?: "CUSTOM" }
            .map { (purity, list) -> PurityBreakdown(purity, list.sumOf { it.quantityGrams }) }
            .sortedByDescending { it.grams }
    }

    fun monthlyBuckets(purchases: List<Purchase>, sales: List<Sale>): List<MonthlyBucket> {
        val map = linkedMapOf<String, MonthlyBucket>()
        purchases.forEach { p ->
            val ym = epochDayToYearMonth(p.purchaseDateEpochDay)
            val cur = map.getOrPut(ym) { MonthlyBucket(ym, 0.0, 0.0, 0) }
            map[ym] = cur.copy(purchaseTotal = cur.purchaseTotal + p.totalCost, transactionCount = cur.transactionCount + 1)
        }
        sales.forEach { s ->
            val ym = epochDayToYearMonth(s.saleDateEpochDay)
            val cur = map.getOrPut(ym) { MonthlyBucket(ym, 0.0, 0.0, 0) }
            map[ym] = cur.copy(saleTotal = cur.saleTotal + s.netAmount, transactionCount = cur.transactionCount + 1)
        }
        return map.values.sortedBy { it.yearMonth }
    }

    fun allocationGrams(purchases: List<Purchase>, sales: List<Sale>): Pair<Double, Double> {
        fun remaining(metal: MetalType): Double {
            val p = purchases.filter { it.metal == metal }.sumOf { it.quantityGrams }
            val s = sales.filter { it.metal == metal }.sumOf { it.quantityGrams }
            return (p - s).coerceAtLeast(0.0)
        }
        return remaining(MetalType.GOLD) to remaining(MetalType.SILVER)
    }

    fun performanceSeries(
        purchases: List<Purchase>,
        sales: List<Sale>,
        pricePoints: List<Pair<Long, Double>>,
        metal: MetalType? = null
    ): List<PerformancePoint> {
        if (pricePoints.isEmpty()) return emptyList()
        val filteredPurchases = if (metal == null) purchases else purchases.filter { it.metal == metal }
        val filteredSales = if (metal == null) sales else sales.filter { it.metal == metal }
        return pricePoints.sortedBy { it.first }.map { (day, price) ->
            val holdings = holdingsAsOf(filteredPurchases, filteredSales, day)
            val invested = costBasisAsOf(filteredPurchases, filteredSales, day)
            val value = holdings * price
            PerformancePoint(day, invested, value, value - invested)
        }
    }

    private fun holdingsAsOf(purchases: List<Purchase>, sales: List<Sale>, day: Long): Double {
        val p = purchases.filter { it.purchaseDateEpochDay <= day }.sumOf { it.quantityGrams }
        val s = sales.filter { it.saleDateEpochDay <= day }.sumOf { it.quantityGrams }
        return (p - s).coerceAtLeast(0.0)
    }

    private fun costBasisAsOf(purchases: List<Purchase>, sales: List<Sale>, day: Long): Double {
        // approximate: total investment of purchases up to day minus cost of sales up to day
        val inv = purchases.filter { it.purchaseDateEpochDay <= day }.sumOf { it.totalCost }
        // subtract realized cost basis proportionally is complex; keep invested as cumulative investment
        return inv
    }

    private fun epochDayToYearMonth(epochDay: Long): String {
        val date = LocalDate.ofEpochDay(epochDay)
        return "%04d-%02d".format(date.year, date.monthValue)
    }
}
