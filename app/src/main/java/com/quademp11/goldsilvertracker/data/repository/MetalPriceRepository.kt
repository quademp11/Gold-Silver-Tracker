package com.quademp11.goldsilvertracker.data.repository

import com.quademp11.goldsilvertracker.data.model.Market
import com.quademp11.goldsilvertracker.data.model.MetalPrice

/** Contract for a metal price source. */
interface MetalPriceRepository {
    suspend fun getPrices(market: Market): List<MetalPrice>
    suspend fun getCachedPrices(market: Market): List<MetalPrice>

    /** Refreshes every provider and returns the selected market. */
    suspend fun refreshAll(market: Market): List<MetalPrice> = getPrices(market)
}
