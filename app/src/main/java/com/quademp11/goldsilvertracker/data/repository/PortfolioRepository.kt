package com.quademp11.goldsilvertracker.data.repository

import com.quademp11.goldsilvertracker.data.model.PortfolioSummary

/**
 * Contract for portfolio totals. Returns null when the user has no holdings.
 */
interface PortfolioRepository {
    suspend fun getSummary(): PortfolioSummary?
}
