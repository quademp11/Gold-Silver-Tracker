package com.quademp11.goldsilvertracker.data.repository

import com.quademp11.goldsilvertracker.data.model.Market
import com.quademp11.goldsilvertracker.data.model.MetalPrice
import com.quademp11.goldsilvertracker.data.model.PortfolioSummary

/**
 * Placeholder repositories used until real data sources exist. They return no
 * data on purpose. They never invent prices or portfolio values.
 */
class NoPriceSourceRepository : MetalPriceRepository {
    override suspend fun getPrices(market: Market): List<MetalPrice> = emptyList()
}

class NoHoldingsPortfolioRepository : PortfolioRepository {
    override suspend fun getSummary(): PortfolioSummary? = null
}
