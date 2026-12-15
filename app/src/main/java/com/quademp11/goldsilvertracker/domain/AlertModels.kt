package com.quademp11.goldsilvertracker.domain

import com.quademp11.goldsilvertracker.data.model.Currency
import com.quademp11.goldsilvertracker.data.model.MetalType

enum class AlertType {
    TARGET_ABOVE,
    TARGET_BELOW,
    SURGE,
    CRASH,
    PORTFOLIO_PL_AMOUNT,
    PORTFOLIO_PL_PERCENT
}

enum class AlertMarket { PAKISTAN, INTERNATIONAL }

data class AlertRule(
    val id: Long = 0,
    val type: AlertType,
    val metal: MetalType? = null,
    val market: AlertMarket? = null,
    val currency: Currency = Currency.PKR,
    val unit: String = "TOLA",
    val targetPrice: Double? = null,
    val percentThreshold: Double? = null,
    val windowMinutes: Int? = null,
    val cooldownMinutes: Int = 60,
    val enabled: Boolean = true
)

data class AlertTrigger(
    val ruleId: Long,
    val triggeredAt: Long,
    val metal: MetalType? = null,
    val market: AlertMarket? = null,
    val price: Double? = null,
    val changePercent: Double? = null,
    val message: String = ""
)