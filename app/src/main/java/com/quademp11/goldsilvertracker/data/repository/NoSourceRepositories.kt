package com.quademp11.goldsilvertracker.data.repository

import com.quademp11.goldsilvertracker.data.model.Market
import com.quademp11.goldsilvertracker.data.model.MetalPrice
import com.quademp11.goldsilvertracker.data.model.PortfolioSummary
import com.quademp11.goldsilvertracker.domain.PortfolioFinancialSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * Placeholder repository used until a real price source exists. It returns no
 * data on purpose and never invents a price.
 */
class NoPriceSourceRepository : MetalPriceRepository {
    override suspend fun getPrices(market: Market): List<MetalPrice> = emptyList()
    override suspend fun getCachedPrices(market: Market): List<MetalPrice> = emptyList()
}

/** Empty portfolio used by previews and tests. */
class NoHoldingsPortfolioRepository : PortfolioRepository {
    override fun observeSummary(): Flow<PortfolioSummary?> = flowOf(null)
    override fun observeFinancialSummary(): Flow<PortfolioFinancialSummary?> = flowOf(null)
}
