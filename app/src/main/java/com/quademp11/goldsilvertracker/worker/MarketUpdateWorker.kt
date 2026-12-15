package com.quademp11.goldsilvertracker.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.quademp11.goldsilvertracker.data.local.AlertRuleEntity
import com.quademp11.goldsilvertracker.data.model.Market
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.domain.AlertEvaluator
import com.quademp11.goldsilvertracker.domain.AlertMarket
import com.quademp11.goldsilvertracker.domain.AlertRule
import com.quademp11.goldsilvertracker.domain.AlertTrigger
import com.quademp11.goldsilvertracker.domain.AlertType
import com.quademp11.goldsilvertracker.notifications.AlertNotifier
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.firstOrNull

class MarketUpdateWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as com.quademp11.goldsilvertracker.GoldSilverApplication).container
        return try {
            val repo = container.marketPriceRepository
            val pakistanPrices = repo.getPrices(Market.PAKISTAN_LOCAL)
            val intlPrices = repo.getPrices(Market.INTERNATIONAL)
            container.exchangeRateRepository.getLatest()

            evaluateAlerts(container, pakistanPrices, intlPrices)
            com.quademp11.goldsilvertracker.widget.GoldSilverWidgetProvider.updateAll(applicationContext)

            applicationContext
                .getSharedPreferences("market_update_prefs", Context.MODE_PRIVATE)
                .edit()
                .putLong("last_refresh_millis", System.currentTimeMillis())
                .apply()
            Result.success()
        } catch (e: Exception) {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    private suspend fun evaluateAlerts(
        container: com.quademp11.goldsilvertracker.AppContainer,
        pakistan: List<com.quademp11.goldsilvertracker.data.model.MetalPrice>,
        intl: List<com.quademp11.goldsilvertracker.data.model.MetalPrice>
    ) {
        val alertRepo = container.alertRepository
        val rules = alertRepo.getEnabledRules()
        val now = System.currentTimeMillis()
        for (ruleEntity in rules) {
            val rule = toDomain(ruleEntity) ?: continue
            if (AlertEvaluator.inCooldown(alertRepo.lastTriggeredAt(ruleEntity.id), rule.cooldownMinutes, now)) continue

            var triggered = false
            var change: Double? = null
            var message = ""
            var currentPrice: Double? = null

            when (rule.type) {
                AlertType.TARGET_ABOVE, AlertType.TARGET_BELOW -> {
                    val market = rule.market ?: continue
                    val prices = if (market == AlertMarket.PAKISTAN) pakistan else intl
                    val price = prices.firstOrNull { it.metal == rule.metal } ?: continue
                    val current = price.pricePerTola ?: price.pricePerGram ?: continue
                    currentPrice = current
                    if (AlertEvaluator.targetTriggered(rule, current)) {
                        triggered = true
                        message = "${rule.metal} ${rule.market} ${rule.type}: $current"
                    }
                }
                AlertType.SURGE, AlertType.CRASH -> {
                    val metal = rule.metal ?: continue
                    val market = rule.market ?: continue
                    val mkt = if (market == AlertMarket.PAKISTAN) Market.PAKISTAN_LOCAL else Market.INTERNATIONAL
                    val snaps = (container.marketPriceRepository as com.quademp11.goldsilvertracker.data.repository.RoomMarketPriceRepository)
                        .getRecentSnapshots(mkt, metal)
                    val pct = AlertEvaluator.surgePercent(snaps, rule, now)
                    if (pct != null) {
                        triggered = true
                        change = pct
                        message = "${metal} ${market} ${rule.type}: ${"%.2f".format(pct)}%"
                    }
                }
                AlertType.PORTFOLIO_PL_AMOUNT, AlertType.PORTFOLIO_PL_PERCENT -> {
                    val purchases = container.purchaseRepository.observePurchases().firstOrNull() ?: emptyList()
                    val sales = container.saleRepository.observeSales().firstOrNull() ?: emptyList()
                    val fx = container.exchangeRateRepository.getLatest()
                    val fxList = if (fx != null) listOf(fx) else emptyList()
                    val marketRates = mutableMapOf<com.quademp11.goldsilvertracker.data.model.Currency, MutableMap<com.quademp11.goldsilvertracker.data.model.MetalType, Double?>>()
                    (pakistan + intl).forEach { p ->
                        val code = p.currencyCode ?: return@forEach
                        val cur = try { com.quademp11.goldsilvertracker.data.model.Currency.valueOf(code) } catch (e: Exception) { return@forEach }
                        val m = marketRates.getOrPut(cur) { mutableMapOf() }
                        val price = p.pricePerGram
                        m[p.metal] = price
                    }
                    val summary = com.quademp11.goldsilvertracker.domain.FinancialCalculator.calculate(
                        purchases, sales,
                        marketRates.mapValues { it.value.toMap() },
                        fxList
                    )
                    val plAmount = summary.unrealizedProfitLossByCurrency[rule.currency]
                        ?: summary.realizedProfitLossByCurrency[rule.currency]
                    val investment = summary.totalInvestmentByCurrency[rule.currency] ?: 0.0
                    val plPercent = if (investment > 0.0 && plAmount != null) plAmount / investment * 100.0 else null
                    if (com.quademp11.goldsilvertracker.domain.AlertEvaluator.portfolioTriggered(rule, plAmount, plPercent)) {
                        triggered = true
                        message = "Portfolio ${rule.currency}: ${plAmount}"
                    }
                }
                else -> {}
            }

            if (triggered) {
                alertRepo.recordHistory(
                    com.quademp11.goldsilvertracker.data.local.AlertHistoryEntity(
                        ruleId = ruleEntity.id,
                        triggeredAt = now,
                        metal = rule.metal?.name,
                        market = rule.market?.name,
                        price = currentPrice,
                        changePercent = change,
                        message = message
                    )
                )
                AlertNotifier.ensureChannel(applicationContext)
                AlertNotifier.show(applicationContext, "Price alert", message)
            }
        }
    }

    private fun toDomain(e: AlertRuleEntity): AlertRule? {
        val type = try { AlertType.valueOf(e.type) } catch (ex: Exception) { return null }
        val metal = e.metal?.let { try { MetalType.valueOf(it) } catch (ex: Exception) { null } }
        val market = e.market?.let { try { AlertMarket.valueOf(it) } catch (ex: Exception) { null } }
        return AlertRule(
            id = e.id,
            type = type,
            metal = metal,
            market = market,
            currency = try { com.quademp11.goldsilvertracker.data.model.Currency.valueOf(e.currency) } catch (ex: Exception) { com.quademp11.goldsilvertracker.data.model.Currency.PKR },
            unit = e.unit,
            targetPrice = e.targetPrice,
            percentThreshold = e.percentThreshold,
            windowMinutes = e.windowMinutes,
            cooldownMinutes = e.cooldownMinutes,
            enabled = e.enabled
        )
    }
}