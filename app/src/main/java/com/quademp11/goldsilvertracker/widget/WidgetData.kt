package com.quademp11.goldsilvertracker.widget

import android.content.Context
import com.quademp11.goldsilvertracker.AppContainer
import com.quademp11.goldsilvertracker.data.model.Market
import com.quademp11.goldsilvertracker.data.model.MetalType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

data class WidgetData(
    val goldPkr: String,
    val silverPkr: String,
    val goldUsd: String,
    val silverUsd: String,
    val portfolioValue: String,
    val unrealizedPl: String,
    val lastUpdated: String,
    val stale: Boolean
)

object WidgetDataProvider {
    fun load(context: Context): WidgetData {
        val container = (context.applicationContext as com.quademp11.goldsilvertracker.GoldSilverApplication).container
        val pakistan = runBlocking { container.marketPriceRepository.getCachedPrices(Market.PAKISTAN_LOCAL) }
        val intl = runBlocking { container.marketPriceRepository.getCachedPrices(Market.INTERNATIONAL) }
        val summary = runBlocking { container.portfolioRepository.observeSummary().first() }
        val fs = runBlocking { container.portfolioRepository.observeFinancialSummary().first() }
        val portfolioValue = summary?.costByCurrency?.entries?.joinToString(" ") { "${it.key} ${"%.0f".format(it.value)}" }
        val unrealizedPl = fs?.unrealizedProfitLossByCurrency?.entries?.joinToString(" ") { "${it.key} ${"%.2f".format(it.value)}" }
        return WidgetDataFactory.build(pakistan, intl, portfolioValue, unrealizedPl)
    }
}