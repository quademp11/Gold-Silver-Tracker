package com.quademp11.goldsilvertracker.data.repository

import com.quademp11.goldsilvertracker.data.local.MarketPriceDao
import com.quademp11.goldsilvertracker.data.local.MarketPriceSnapshotDao
import com.quademp11.goldsilvertracker.data.local.MarketPriceEntity
import com.quademp11.goldsilvertracker.data.local.toDomain
import com.quademp11.goldsilvertracker.data.local.toEntity
import com.quademp11.goldsilvertracker.data.local.toDomain
import com.quademp11.goldsilvertracker.data.model.Currency
import com.quademp11.goldsilvertracker.data.model.Market
import com.quademp11.goldsilvertracker.data.model.MetalPrice
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.domain.AlertMarket
import com.quademp11.goldsilvertracker.domain.PriceSnapshot
import com.quademp11.goldsilvertracker.data.remote.MarketPriceProviders
import com.quademp11.goldsilvertracker.data.remote.NetworkModule
import com.quademp11.goldsilvertracker.domain.ExchangeRateSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

class RoomMarketPriceRepository(
    private val marketPriceDao: MarketPriceDao,
    private val snapshotDao: MarketPriceSnapshotDao
) : MetalPriceRepository, ExchangeRateRepository {

    override suspend fun getCachedPrices(market: Market): List<MetalPrice> {
        return withContext(Dispatchers.IO) {
            marketPriceDao.getAllForMarket(market.name).map { it.toDomain() }
                .map { it.copy(isStale = true) }
        }
    }

    override suspend fun getPrices(market: Market): List<MetalPrice> {
        return withContext(Dispatchers.IO) {
            val marketKey = market.name
            val now = System.currentTimeMillis()
            try {
                val fetched = when (market) {
                    Market.PAKISTAN_LOCAL -> {
                        val resp = NetworkModule.sarafaApi.getRate()
                        MarketPriceProviders.parseSarafa(resp, now)
                    }
                    Market.INTERNATIONAL -> {
                        val resp = NetworkModule.goldPriceApi.getPrices(null)
                        listOfNotNull(
                            MarketPriceProviders.parseGoldPrice(resp, MetalType.GOLD, now),
                            MarketPriceProviders.parseGoldPrice(resp, MetalType.SILVER, now)
                        )
                    }
                }
                if (fetched.isNotEmpty()) {
                    fetched.forEach { price ->
                        marketPriceDao.insert(price.toEntity(marketKey, now))
                        snapshotDao.insert(
                            com.quademp11.goldsilvertracker.data.local.MarketPriceSnapshotEntity(
                                market = marketKey,
                                metal = price.metal.name,
                                pricePerGram = price.pricePerGram,
                                pricePerTola = price.pricePerTola,
                                currencyCode = price.currencyCode,
                                source = price.source,
                                recordedAtEpochMillis = now
                            )
                        )
                    }
                    fetched
                } else {
                    // fall back to cache
                    loadCached(marketKey)
                }
            } catch (e: Exception) {
                // network/parse error -> cached
                loadCached(marketKey)
            }
        }
    }

    private suspend fun loadCached(marketKey: String): List<MetalPrice> {
        val entities = marketPriceDao.getAllForMarket(marketKey)
        return entities.map { it.toDomain() }
            .map { it.copy(isStale = true) }
    }

    suspend fun getRecentSnapshots(market: Market, metal: MetalType): List<PriceSnapshot> {
        return withContext(Dispatchers.IO) {
            snapshotDao.getRecent(market.name, metal.name).map { e ->
                PriceSnapshot(
                    market = if (market == Market.PAKISTAN_LOCAL) AlertMarket.PAKISTAN else AlertMarket.INTERNATIONAL,
                    metal = metal,
                    pricePerUnit = e.pricePerGram ?: 0.0,
                    currency = Currency.valueOf(e.currencyCode ?: "PKR"),
                    source = e.source ?: "",
                    recordedAtMillis = e.recordedAtEpochMillis
                )
            }
        }
    }

    override suspend fun getLatest(): ExchangeRateSnapshot? {
        return withContext(Dispatchers.IO) {
            try {
                val resp = NetworkModule.exchangeRateApi.getLatest("USD")
                MarketPriceProviders.parseExchangeRate(resp)
            } catch (e: Exception) {
                null
            }
        }
    }
}