package com.quademp11.goldsilvertracker.data.repository

import com.quademp11.goldsilvertracker.data.model.MetalPrice

/**
 * Contract for a metal price source. A real implementation (local database or
 * network source) will be added later. No data is provided yet.
 */
interface MetalPriceRepository {
    suspend fun getPrices(): List<MetalPrice>
}
