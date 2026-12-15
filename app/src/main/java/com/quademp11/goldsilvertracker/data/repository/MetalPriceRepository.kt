package com.quademp11.goldsilvertracker.data.repository

import com.quademp11.goldsilvertracker.data.model.Market
import com.quademp11.goldsilvertracker.data.model.MetalPrice

/**
 * Contract for a metal price source. A real implementation (network or local
 * database) will be added later. No live data is provided yet.
 */
interface MetalPriceRepository {
    suspend fun getPrices(market: Market): List<MetalPrice>
    suspend fun getCachedPrices(market: Market): List<MetalPrice>
}
