package com.quademp11.goldsilvertracker.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "market_prices",
    indices = [Index("market"), Index("metal")]
)
data class MarketPriceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val market: String,
    val metal: String,
    val pricePerGram: Double?,
    val pricePerTola: Double?,
    val dailyChangePercent: Double?,
    val lastUpdatedEpochMillis: Long?,
    val currencyCode: String?,
    val source: String?,
    val isStale: Boolean,
    val delayedMinutes: Int?,
    val cachedAtEpochMillis: Long
)

@Entity(
    tableName = "market_price_snapshots",
    indices = [Index("market"), Index("metal"), Index("recordedAtEpochMillis")]
)
data class MarketPriceSnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val market: String,
    val metal: String,
    val pricePerGram: Double?,
    val pricePerTola: Double?,
    val currencyCode: String?,
    val source: String?,
    val recordedAtEpochMillis: Long
)

fun MarketPriceEntity.toDomain(): com.quademp11.goldsilvertracker.data.model.MetalPrice =
    com.quademp11.goldsilvertracker.data.model.MetalPrice(
        metal = com.quademp11.goldsilvertracker.data.model.MetalType.valueOf(metal),
        pricePerGram = pricePerGram,
        pricePerTola = pricePerTola,
        dailyChangePercent = dailyChangePercent,
        lastUpdatedEpochMillis = lastUpdatedEpochMillis,
        currencyCode = currencyCode,
        source = source,
        isStale = isStale,
        delayedMinutes = delayedMinutes
    )

fun com.quademp11.goldsilvertracker.data.model.MetalPrice.toEntity(market: String, cachedAt: Long): MarketPriceEntity =
    MarketPriceEntity(
        market = market,
        metal = metal.name,
        pricePerGram = pricePerGram,
        pricePerTola = pricePerTola,
        dailyChangePercent = dailyChangePercent,
        lastUpdatedEpochMillis = lastUpdatedEpochMillis,
        currencyCode = currencyCode,
        source = source,
        isStale = isStale,
        delayedMinutes = delayedMinutes,
        cachedAtEpochMillis = cachedAt
    )