package com.quademp11.goldsilvertracker.data.repository

import com.quademp11.goldsilvertracker.data.model.Market
import com.quademp11.goldsilvertracker.data.model.MetalPrice

/** Result of one external provider during a refresh. */
data class ProviderStatus(
    val name: String,
    val success: Boolean,
    val message: String? = null,
    val lastUpdatedMillis: Long? = null
)

/** Full refresh report shown on the dashboard. */
data class MarketRefreshReport(
    val prices: List<MetalPrice>,
    val providers: List<ProviderStatus> = emptyList(),
    val isOffline: Boolean = false,
    val lastUpdatedMillis: Long? = null
)

/** Contract for a metal price source. */
interface MetalPriceRepository {
    suspend fun getPrices(market: Market): List<MetalPrice>
    suspend fun getCachedPrices(market: Market): List<MetalPrice>

    /** Refreshes every provider and returns the selected market. */
    suspend fun refreshAll(market: Market): List<MetalPrice> = getPrices(market)

    /** Refreshes every provider and returns prices with per-provider details. */
    suspend fun refreshMarket(market: Market): MarketRefreshReport {
        val prices = refreshAll(market)
        return MarketRefreshReport(
            prices = prices,
            lastUpdatedMillis = prices.mapNotNull { it.lastUpdatedEpochMillis }.maxOrNull()
        )
    }
}
