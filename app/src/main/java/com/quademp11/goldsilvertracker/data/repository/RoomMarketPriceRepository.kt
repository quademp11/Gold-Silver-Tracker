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
import com.quademp11.goldsilvertracker.data.remote.ExchangeRateResponse
import com.quademp11.goldsilvertracker.data.remote.GoldPriceResponse
import com.quademp11.goldsilvertracker.data.remote.MarketLog
import com.quademp11.goldsilvertracker.data.remote.MarketPriceProviders
import com.quademp11.goldsilvertracker.data.remote.NetworkModule
import com.quademp11.goldsilvertracker.data.remote.SarafaRateResponse
import com.quademp11.goldsilvertracker.domain.AlertMarket
import com.quademp11.goldsilvertracker.domain.ExchangeRateSnapshot
import com.quademp11.goldsilvertracker.domain.PriceSnapshot
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class RoomMarketPriceRepository(
    private val marketPriceDao: MarketPriceDao,
    private val snapshotDao: MarketPriceSnapshotDao,
    private val isOnline: () -> Boolean = { true },
    private val fetchSarafa: suspend () -> SarafaRateResponse = { NetworkModule.sarafaApi.getRate() },
    private val fetchGoldPrice: suspend () -> GoldPriceResponse = { NetworkModule.goldPriceApi.getPrices(null) },
    private val fetchExchangeRate: suspend () -> ExchangeRateResponse = { NetworkModule.exchangeRateApi.getLatest("USD") }
) : MetalPriceRepository, ExchangeRateRepository {

    override suspend fun getCachedPrices(market: Market): List<MetalPrice> {
        return withContext(Dispatchers.IO) {
            readCache(market.name)
        }
    }

    override fun observeCachedPrices(market: Market): Flow<List<MetalPrice>> =
        marketPriceDao.observeForMarket(market.name).map { entities ->
            entities.map { it.toDomain() }.distinctBy { it.metal }
        }

    override suspend fun getPrices(market: Market): List<MetalPrice> {
        return withContext(Dispatchers.IO) {
            val marketKey = market.name
            val now = System.currentTimeMillis()
            try {
                when (market) {
                    Market.PAKISTAN_LOCAL -> fetchPakistanLive(now)
                    Market.INTERNATIONAL -> fetchInternationalLive(now)
                }
            } catch (e: Exception) {
                MarketLog.e("API request failed market=$marketKey error=${e.message}", e)
                loadCachedOrThrow(marketKey, e)
            }
        }
    }

    override suspend fun refreshMarket(market: Market): MarketRefreshReport {
        return withContext(Dispatchers.IO) {
            val marketKey = market.name
            val now = System.currentTimeMillis()
            MarketLog.d("Manual refresh start market=$marketKey")
            if (!isOnline()) {
                val cached = readCache(marketKey)
                val offlineProviders = listOf(
                    ProviderStatus(PROVIDER_SARAFA, false, "No internet connection"),
                    ProviderStatus(PROVIDER_GOLD_PRICE, false, "No internet connection"),
                    ProviderStatus(PROVIDER_EXCHANGE, false, "No internet connection")
                )
                MarketLog.w("Refresh skipped: device offline market=$marketKey cache=${cached.size}")
                return@withContext MarketRefreshReport(
                    prices = cached,
                    providers = offlineProviders,
                    isOffline = true,
                    lastUpdatedMillis = cached.mapNotNull { it.lastUpdatedEpochMillis }.maxOrNull()
                )
            }

            val pakistan = runCatching { fetchPakistanLive(now) }
            val international = runCatching { fetchInternationalLive(now) }
            val exchange = runCatching { getLatest() }

            pakistan.exceptionOrNull()?.let { MarketLog.e("SarafaRate failed", it) }
            international.exceptionOrNull()?.let { MarketLog.e("GoldPrice.dev failed", it) }
            exchange.exceptionOrNull()?.let { MarketLog.e("ExchangeRate-API failed", it) }

            val providers = listOf(
                providerStatus(PROVIDER_SARAFA, pakistan),
                providerStatus(PROVIDER_GOLD_PRICE, international),
                ProviderStatus(
                    name = PROVIDER_EXCHANGE,
                    success = exchange.getOrNull() != null,
                    message = if (exchange.getOrNull() != null) null else "Exchange rate unavailable",
                    lastUpdatedMillis = exchange.getOrNull()?.snapshotEpochMillis
                )
            )
            val selectedResult = if (market == Market.PAKISTAN_LOCAL) pakistan else international
            val livePrices = selectedResult.getOrNull()
            val prices = livePrices ?: readCache(marketKey)
            val lastUpdated = (livePrices ?: prices)
                .mapNotNull { it.lastUpdatedEpochMillis }
                .maxOrNull()
            MarketLog.d(
                "Manual refresh done market=$marketKey live=${livePrices != null} " +
                    "prices=${prices.size} providers=${providers.count { it.success }}/${providers.size}"
            )
            MarketRefreshReport(
                prices = prices,
                providers = providers,
                isOffline = false,
                lastUpdatedMillis = lastUpdated,
                exchangeRate = exchange.getOrNull()
            )
        }
    }

    override suspend fun refreshAll(market: Market): List<MetalPrice> = refreshMarket(market).prices

    private suspend fun fetchPakistanLive(now: Long): List<MetalPrice> {
        MarketLog.d("API request start provider=SarafaRate")
        val response = fetchSarafa()
        MarketLog.d("API request success provider=SarafaRate")
        val prices = MarketPriceProviders.parseSarafa(response, now)
        MarketLog.d("Parsed SarafaRate prices=${prices.size}")
        if (prices.isEmpty()) throw IOException("SarafaRate returned no valid prices")
        persist(Market.PAKISTAN_LOCAL.name, prices, now)
        return prices
    }

    private suspend fun fetchInternationalLive(now: Long): List<MetalPrice> {
        MarketLog.d("API request start provider=GoldPrice.dev")
        val response = fetchGoldPrice()
        MarketLog.d("API request success provider=GoldPrice.dev")
        val prices = listOfNotNull(
            MarketPriceProviders.parseGoldPrice(response, MetalType.GOLD, now),
            MarketPriceProviders.parseGoldPrice(response, MetalType.SILVER, now)
        )
        MarketLog.d("Parsed GoldPrice.dev prices=${prices.size}")
        if (prices.isEmpty()) throw IOException("GoldPrice.dev returned no valid prices")
        persist(Market.INTERNATIONAL.name, prices, now)
        return prices
    }

    private suspend fun persist(marketKey: String, prices: List<MetalPrice>, now: Long) {
        prices.forEach { price ->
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
        MarketLog.d("Room save market=$marketKey prices=${prices.size}")
    }

    private suspend fun readCache(marketKey: String): List<MetalPrice> {
        val cached = marketPriceDao.getAllForMarket(marketKey)
            .map { it.toDomain().copy(isStale = true) }
            .distinctBy { it.metal }
        MarketLog.d("Cache read market=$marketKey count=${cached.size}")
        return cached
    }

    private suspend fun loadCachedOrThrow(marketKey: String, cause: Throwable): List<MetalPrice> {
        val cached = readCache(marketKey)
        if (cached.isNotEmpty()) {
            MarketLog.w("Using cached prices market=$marketKey count=${cached.size}")
            return cached
        }
        MarketLog.e("No cached prices market=$marketKey; reporting API failure")
        throw IOException("No cached prices for $marketKey", cause)
    }

    private fun providerStatus(
        name: String,
        result: Result<List<MetalPrice>>
    ): ProviderStatus {
        val prices = result.getOrNull()
        return if (prices != null) {
            ProviderStatus(
                name = name,
                success = true,
                lastUpdatedMillis = prices.mapNotNull { it.lastUpdatedEpochMillis }.maxOrNull()
            )
        } else {
            ProviderStatus(
                name = name,
                success = false,
                message = friendlyError(result.exceptionOrNull())
            )
        }
    }

    private fun friendlyError(error: Throwable?): String = when (error) {
        is UnknownHostException -> "Could not find server. Check your connection."
        is SocketTimeoutException -> "Request timed out."
        is SSLException -> "Secure connection failed."
        else -> "Request failed. Try again."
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
                val response = fetchExchangeRate()
                val snapshot = MarketPriceProviders.parseExchangeRate(response)
                MarketLog.d("API request success provider=ExchangeRate-API parsed=${snapshot != null}")
                snapshot
            } catch (e: Exception) {
                MarketLog.e("API request failed provider=ExchangeRate-API error=${e.message}", e)
                null
            }
        }
    }

    companion object {
        const val PROVIDER_SARAFA = "SarafaRate"
        const val PROVIDER_GOLD_PRICE = "GoldPrice.dev"
        const val PROVIDER_EXCHANGE = "ExchangeRate-API"
    }
}
