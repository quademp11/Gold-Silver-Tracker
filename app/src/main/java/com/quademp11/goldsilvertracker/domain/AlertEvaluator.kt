package com.quademp11.goldsilvertracker.domain

import com.quademp11.goldsilvertracker.data.model.Currency
import com.quademp11.goldsilvertracker.data.model.MetalType

data class PriceSnapshot(
    val market: AlertMarket,
    val metal: MetalType,
    val pricePerUnit: Double,
    val currency: Currency,
    val source: String,
    val recordedAtMillis: Long
)

object AlertEvaluator {

    fun targetTriggered(rule: AlertRule, currentPrice: Double): Boolean {
        val target = rule.targetPrice ?: return false
        return when (rule.type) {
            AlertType.TARGET_ABOVE -> currentPrice >= target
            AlertType.TARGET_BELOW -> currentPrice <= target
            else -> false
        }
    }

    /**
     * Returns the percentage change if a surge/crash threshold is met using
     * snapshots within the configured window, otherwise null.
     */
    fun surgePercent(
        snapshots: List<PriceSnapshot>,
        rule: AlertRule,
        nowMillis: Long
    ): Double? {
        if (rule.type != AlertType.SURGE && rule.type != AlertType.CRASH) return null
        val threshold = rule.percentThreshold ?: return null
        val window = (rule.windowMinutes ?: 0) * 60_000L
        if (window <= 0L) return null
        val matching = snapshots.filter {
            it.market == rule.market && it.metal == rule.metal &&
                it.currency == rule.currency && it.source.isNotBlank()
        }.sortedBy { it.recordedAtMillis }
        if (matching.size < 2) return null
        val latest = matching.last()
        if (nowMillis - latest.recordedAtMillis > window) return null
        // previous within window
        val previous = matching.dropLast(1).lastOrNull { snap ->
            latest.recordedAtMillis - snap.recordedAtMillis in 1..window
        } ?: return null
        if (previous.pricePerUnit <= 0.0) return null
        val change = ((latest.pricePerUnit - previous.pricePerUnit) / previous.pricePerUnit) * 100.0
        val meets = if (rule.type == AlertType.SURGE) change >= threshold else change <= -threshold
        return if (meets) change else null
    }

    fun portfolioTriggered(rule: AlertRule, plAmount: Double?, plPercent: Double?): Boolean {
        return when (rule.type) {
            AlertType.PORTFOLIO_PL_AMOUNT -> {
                val t = rule.targetPrice ?: return false
                plAmount != null && plAmount >= t
            }
            AlertType.PORTFOLIO_PL_PERCENT -> {
                val t = rule.percentThreshold ?: return false
                plPercent != null && plPercent >= t
            }
            else -> false
        }
    }

    fun inCooldown(lastTriggeredMillis: Long?, cooldownMinutes: Int, nowMillis: Long): Boolean {
        val last = lastTriggeredMillis ?: return false
        return nowMillis - last < cooldownMinutes * 60_000L
    }
}