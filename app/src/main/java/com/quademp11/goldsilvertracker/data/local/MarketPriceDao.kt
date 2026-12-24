package com.quademp11.goldsilvertracker.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MarketPriceDao {

    @Query("SELECT * FROM market_prices WHERE market = :market AND metal = :metal ORDER BY cachedAtEpochMillis DESC LIMIT 1")
    suspend fun getLatest(market: String, metal: String): MarketPriceEntity?

    @Query("SELECT * FROM market_prices WHERE market = :market ORDER BY cachedAtEpochMillis DESC")
    suspend fun getAllForMarket(market: String): List<MarketPriceEntity>

    @Query("SELECT * FROM market_prices WHERE market = :market ORDER BY cachedAtEpochMillis DESC")
    fun observeForMarket(market: String): Flow<List<MarketPriceEntity>>

    @Insert
    suspend fun insert(entity: MarketPriceEntity): Long

    @Query("DELETE FROM market_prices WHERE market = :market AND metal = :metal")
    suspend fun deleteFor(market: String, metal: String)
}

@Dao
interface MarketPriceSnapshotDao {

    @Insert
    suspend fun insert(entity: MarketPriceSnapshotEntity): Long

    @Query("SELECT * FROM market_price_snapshots WHERE market = :market AND metal = :metal ORDER BY recordedAtEpochMillis DESC")
    fun observe(market: String, metal: String): Flow<List<MarketPriceSnapshotEntity>>

    @Query("SELECT * FROM market_price_snapshots WHERE market = :market AND metal = :metal ORDER BY recordedAtEpochMillis DESC LIMIT 50")
    suspend fun getRecent(market: String, metal: String): List<MarketPriceSnapshotEntity>

    @Query("SELECT COUNT(*) FROM market_price_snapshots")
    suspend fun count(): Int
}