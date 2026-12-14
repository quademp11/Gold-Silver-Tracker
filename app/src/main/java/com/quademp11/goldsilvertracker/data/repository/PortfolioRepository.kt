package com.quademp11.goldsilvertracker.data.repository

import com.quademp11.goldsilvertracker.data.model.PortfolioSummary
import com.quademp11.goldsilvertracker.domain.toPortfolioSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Portfolio totals built from saved purchases. Returns null when no purchase
 * exists yet.
 */
interface PortfolioRepository {
    fun observeSummary(): Flow<PortfolioSummary?>
}

class RoomPortfolioRepository(
    private val purchaseRepository: PurchaseRepository
) : PortfolioRepository {

    override fun observeSummary(): Flow<PortfolioSummary?> =
        purchaseRepository.observePurchases().map { purchases ->
            if (purchases.isEmpty()) null else purchases.toPortfolioSummary()
        }
}
