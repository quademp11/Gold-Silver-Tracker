package com.quademp11.goldsilvertracker.data.repository

import com.quademp11.goldsilvertracker.domain.ExchangeRateSnapshot

interface ExchangeRateRepository {
    suspend fun getLatest(): ExchangeRateSnapshot?
}