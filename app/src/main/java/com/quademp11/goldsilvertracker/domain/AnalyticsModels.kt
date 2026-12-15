package com.quademp11.goldsilvertracker.domain

import com.quademp11.goldsilvertracker.data.model.Currency
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.data.model.Purchase
import com.quademp11.goldsilvertracker.data.model.Sale

data class MetalAnalytics(
    val metal: MetalType,
    val currency: Currency,
    val totalPurchasedGrams: Double = 0.0,
    val totalSoldGrams: Double = 0.0,
    val remainingGrams: Double = 0.0,
    val averagePurchaseCost: Double? = null,
    val currentMarketValue: Double? = null,
    val realizedProfitLoss: Double = 0.0,
    val unrealizedProfitLoss: Double? = null,
    val returnPercent: Double? = null
)

data class PurityBreakdown(
    val purity: String,
    val grams: Double
)

data class MonthlyBucket(
    val yearMonth: String,
    val purchaseTotal: Double,
    val saleTotal: Double,
    val transactionCount: Int
)

data class PerformancePoint(
    val epochDay: Long,
    val invested: Double,
    val value: Double,
    val profitLoss: Double
)

enum class TimeRange { WEEK, MONTH, THREE_MONTHS, SIX_MONTHS, YEAR, ALL }