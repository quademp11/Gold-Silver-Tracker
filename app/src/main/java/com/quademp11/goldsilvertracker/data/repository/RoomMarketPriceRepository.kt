package com.quademp11.goldsilvertracker.data.repository

import com.quademp11.goldsilvertracker.data.local.MarketPriceDao
import com.quademp11.goldsilvertracker.data.local.MarketPriceSnapshotDao
import com.quademp11.goldsilvertracker.data.local.MarketPriceSnapshotEntity
import com.quademp11.goldsilvertracker.data.local.toDomain
import com.quademp11.goldsilvertracker.data.local.toEntity
import com.quademp11.goldsilvertracker.data.model.Currency
import com.quademp11.goldsilvertracker.data.model.Market
import com.quademp11.goldsilvertracker.data.model.MetalPrice
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.data.remote.ExchangeRateApi
import com.quademp11.goldsilvertracker.data.remote.ExchangeRateResponse
import com.quademp11.goldsilvertracker.data.remote.GoldPriceApi
import com.quademp11.goldsilvertracker.data.remote.GoldPriceResponse
import com.quademp11.goldsilvertracker.data.remote.MarketLog
import com.quademp11.goldsilvertracker.data.remote.MarketPriceProviders
import com.quademp11.goldsilvertracker.data.remote.NetworkModule
import com.quademp11.goldsilvertracker.data.remote.SarafaRateApi
import com.quademp11.goldsilvertracker.data.remote.SarafaRateResponse
import com.quademp11.goldsilvertracker.domain.AlertMarket
import com.quademp11.goldsilvertracker.domain.ExchangeRateSnapshot
import com.quademp11.goldsilvertracker.domain.PriceSnapshot
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class RoomMarketPriceRepository(
    private val marketPriceDao: MarketPriceDao,
    private val snapshotDao: MarketPriceSnapshotDao,
    private val fetchSarafa: suspend () -> SarafaRateResponse = { NetworkModule.sarafaApi.getRate() },
    private val fetchGoldPrice: suspend () -> GoldPriceResponse = { NetworkModule.goldPriceApi.getPrices(null) },
    private val fetchExchangeRate: suspend () -> ExchangeRateResponse = { NetworkModule.exchangeRateApi.getLatest("USD") }
) : MetalPriceRepository, ExchangeRateRepository {

    override suspend fun getCachedPrices(market: Market): List<MetalPrice> {
        return withContext(Dispatchers.IO) {
            val cached = marketPriceDao.getAllForMarket(market.name).map { it.toDomain() }
                .map { it.copy(isStale = true) }
                .distinctBy { it.metal }
            MarketLog.d("Cache read market=${market.name} count=${cached.size}")
            cached
        }
    }

    override suspend fun getPrices(market: Market): List<MetalPrice> {
        return withContext(Dispatchers.IO) {
            val marketKey = market.name
            val now = System.currentTimeMillis()
            try {
                MarketLog.d("API request start market=$marketKey")
                val fetched = when (market) {
                    Market.PAKISTAN_LOCAL -> {
                        val resp = fetchSarafa()
                        MarketLog.d("API request success provider=SarafaRate")
                        MarketPriceProviders.parseSarafa(resp, now).also {
                            MarketLog.d("Parsed SarafaRate prices=${it.size}")
                        }
                    }
                    Market.INTERNATIONAL -> {
                        val resp = fetchGoldPrice()
                        MarketLog.d("API request success provider=GoldPrice.dev")
                        listOfNotNull(
                            MarketPriceProviders.parseGoldPrice(resp, MetalType.GOLD, now),
                            MarketPriceProviders.parseGoldPrice(resp, MetalType.SILVER, now)
                        ).also {
                            MarketLog.d("Parsed GoldPrice.dev prices=${it.size}")
                        }
                    }
                }
                if (fetched.isNotEmpty()) {
                    fetched.forEach { price ->
                        marketPriceDao.insert(price.toEntity(marketKey, now))
                        snapshotDao.insert(
                            MarketPriceSnapshotEntity(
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
                    MarketLog.d("Room save market=$marketKey prices=${fetched.size}")
                    fetched
                } else {
                    MarketLog.w("Provider returned no valid prices market=$marketKey")
                    loadCachedOrThrow(
                        marketKey,
                        IOException("Provider returned no valid prices for $marketKey")
                    )
                }
            } catch (e: Exception) {
                MarketLog.e("API request failed market=$marketKey error=${e.message}", e)
                loadCachedOrThrow(marketKey, e)
            }
        }
    }

    override suspend fun refreshAll(market: Market): List<MetalPrice> {
        MarketLog.d("Manual refresh start")
        val pakistan = runCatching { getPrices(Market.PAKISTAN_LOCAL) }
        val international = runCatching { getPrices(Market.INTERNATIONAL) }
        val exchange = runCatching { getLatest() }
        MarketLog.d(
            "Manual refresh done pakistan=${pakistan.isSuccess} " +
                "international=${international.isSuccess} exchange=${exchange.isSuccess}"
        )
        val selected = if (market == Market.PAKISTAN_LOCAL) pakistan else international
        return selected.getOrElse { throw it }
    }

    private suspend fun loadCachedOrThrow(marketKey: String, cause: Throwable): List<MetalPrice> {
        val cached = marketPriceDao.getAllForMarket(marketKey).map { it.toDomain() }
            .map { it.copy(isStale = true) }
                .distinctBy { it.metal }
        if (cached.isNotEmpty()) {
            MarketLog.w("Using cached prices market=$marketKey count=${cached.size}")
            return cached
        }
        MarketLog.e("No cached prices market=$marketKey; reporting API failure")
        throw IOException("No cached prices for $marketKey", cause)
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
                MarketLog.d("API request start provider=ExchangeRate-API")
                val resp = fetchExchangeRate()
                val snapshot = MarketPriceProviders.parseExchangeRate(resp)
                MarketLog.d("API request success provider=ExchangeRate-API parsed=${snapshot != null}")
                snapshot
            } catch (e: Exception) {
                MarketLog.e("API request failed provider=ExchangeRate-API error=${e.message}", e)
                null
            }
        }
    }
}
