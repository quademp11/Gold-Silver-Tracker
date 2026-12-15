package com.quademp11.goldsilvertracker.data.model

import com.quademp11.goldsilvertracker.domain.ExchangeRateSnapshot

/** A saved exchange rate snapshot used for currency conversion. */
data class ExchangeRate(
    val from: Currency,
    val to: Currency,
    val rate: Double,
    val snapshotEpochMillis: Long = 0L
) {
    fun toSnapshot(): ExchangeRateSnapshot =
        ExchangeRateSnapshot(from = from, to = to, rate = rate, snapshotEpochMillis = snapshotEpochMillis)
}