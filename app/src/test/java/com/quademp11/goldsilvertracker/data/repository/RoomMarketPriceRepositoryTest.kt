package com.quademp11.goldsilvertracker.data.repository

import com.quademp11.goldsilvertracker.data.local.MarketPriceDao
import com.quademp11.goldsilvertracker.data.local.MarketPriceEntity
import com.quademp11.goldsilvertracker.data.local.MarketPriceSnapshotDao
import com.quademp11.goldsilvertracker.data.local.MarketPriceSnapshotEntity
import com.quademp11.goldsilvertracker.data.model.Market
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.data.remote.ExchangeRateResponse
import com.quademp11.goldsilvertracker.data.remote.GoldPriceResponse
import com.quademp11.goldsilvertracker.data.remote.GoldPriceSymbol
import com.quademp11.goldsilvertracker.data.remote.SarafaRateResponse
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException

class RoomMarketPriceRepositoryTest {

    private class FakePriceDao : MarketPriceDao {
        val rows = mutableListOf<MarketPriceEntity>()
        override suspend fun getLatest(market: String, metal: String): MarketPriceEntity? =
            rows.filter { it.market == market && it.metal == metal }
                .maxByOrNull { it.cachedAtEpochMillis }
        override suspend fun getAllForMarket(market: String): List<MarketPriceEntity> =
            rows.filter { it.market == market }.sortedByDescending { it.cachedAtEpochMillis }
        override fun observeForMarket(market: String): Flow<List<MarketPriceEntity>> =
            flowOf(rows.filter { it.market == market }.sortedByDescending { it.cachedAtEpochMillis })
        override suspend fun insert(entity: MarketPriceEntity): Long {
            rows.add(entity); return rows.size.toLong()
        }
        override suspend fun deleteFor(market: String, metal: String) {
            rows.removeAll { it.market == market && it.metal == metal }
        }
    }

    private class FakeSnapshotDao : MarketPriceSnapshotDao {
        val rows = mutableListOf<MarketPriceSnapshotEntity>()
        override suspend fun insert(entity: MarketPriceSnapshotEntity): Long {
            rows.add(entity); return rows.size.toLong()
        }
        override fun observe(market: String, metal: String): Flow<List<MarketPriceSnapshotEntity>> =
            flowOf(rows.filter { it.market == market && it.metal == metal })
        override suspend fun getRecent(market: String, metal: String): List<MarketPriceSnapshotEntity> =
            rows.filter { it.market == market && it.metal == metal }
        override suspend fun count(): Int = rows.size
    }

    @Test
    fun `successful API response is saved to Room`() = runTest {
        val priceDao = FakePriceDao()
        val snapshotDao = FakeSnapshotDao()
        val repo = RoomMarketPriceRepository(
            marketPriceDao = priceDao,
            snapshotDao = snapshotDao,
            fetchSarafa = { SarafaRateResponse(gold24Tola = 390236.0, silverTola = 4714.0) },
            fetchGoldPrice = { GoldPriceResponse(symbols = emptyList()) },
            fetchExchangeRate = { ExchangeRateResponse(result = "success", rates = mapOf("PKR" to 276.8)) }
        )

        val prices = repo.getPrices(Market.PAKISTAN_LOCAL)

        assertEquals(2, prices.size)
        assertEquals(2, priceDao.rows.size)
        assertEquals(2, snapshotDao.rows.size)
        assertTrue(priceDao.rows.all { it.market == "PAKISTAN_LOCAL" })
        assertEquals(MetalType.GOLD.name, priceDao.rows.first().metal)
    }

    @Test
    fun `failed API without cache throws error`() = runTest {
        val repo = RoomMarketPriceRepository(
            marketPriceDao = FakePriceDao(),
            snapshotDao = FakeSnapshotDao(),
            fetchSarafa = { throw IOException("network down") },
            fetchGoldPrice = { throw IOException("network down") },
            fetchExchangeRate = { throw IOException("network down") }
        )

        try {
            repo.getPrices(Market.PAKISTAN_LOCAL)
            fail("expected failure")
        } catch (e: IOException) {
            assertTrue(e.message!!.contains("No cached prices"))
        }
    }

    @Test
    fun `failed API returns cached stale prices`() = runTest {
        val dao = FakePriceDao()
        dao.rows.add(
            MarketPriceEntity(
                market = "PAKISTAN_LOCAL", metal = "GOLD", pricePerGram = 100.0,
                pricePerTola = 1166.0, dailyChangePercent = null, lastUpdatedEpochMillis = 1L,
                currencyCode = "PKR", source = "SarafaRate", isStale = false,
                delayedMinutes = null, cachedAtEpochMillis = 1L
            )
        )
        val repo = RoomMarketPriceRepository(
            marketPriceDao = dao,
            snapshotDao = FakeSnapshotDao(),
            fetchSarafa = { throw IOException("network down") },
            fetchGoldPrice = { throw IOException("network down") },
            fetchExchangeRate = { throw IOException("network down") }
        )

        val prices = repo.getPrices(Market.PAKISTAN_LOCAL)

        assertEquals(1, prices.size)
        assertTrue(prices.first().isStale)
    }

    @Test
    fun `offline refresh uses cached rates and reports offline`() = runTest {
        val dao = FakePriceDao()
        dao.rows.add(
            MarketPriceEntity(
                market = "PAKISTAN_LOCAL", metal = "GOLD", pricePerGram = 100.0,
                pricePerTola = 1166.0, dailyChangePercent = null, lastUpdatedEpochMillis = 1L,
                currencyCode = "PKR", source = "SarafaRate", isStale = false,
                delayedMinutes = null, cachedAtEpochMillis = 1L
            )
        )
        var calls = 0
        val repo = RoomMarketPriceRepository(
            marketPriceDao = dao,
            snapshotDao = FakeSnapshotDao(),
            isOnline = { false },
            fetchSarafa = { calls++; throw IOException("must not run") },
            fetchGoldPrice = { calls++; throw IOException("must not run") },
            fetchExchangeRate = { calls++; throw IOException("must not run") }
        )

        val report = repo.refreshMarket(Market.PAKISTAN_LOCAL)

        assertEquals(0, calls)
        assertTrue(report.isOffline)
        assertEquals(1, report.prices.size)
        assertTrue(report.prices.first().isStale)
        assertTrue(report.providers.all { !it.success })
    }

    @Test
    fun `one failed provider does not block other providers`() = runTest {
        val repo = RoomMarketPriceRepository(
            marketPriceDao = FakePriceDao(),
            snapshotDao = FakeSnapshotDao(),
            fetchSarafa = { throw IOException("sarafa down") },
            fetchGoldPrice = {
                GoldPriceResponse(
                    symbols = listOf(
                        GoldPriceSymbol(symbol = "XAU", quoteCurrency = "USD", price = "3657.70"),
                        GoldPriceSymbol(symbol = "XAG", quoteCurrency = "USD", price = "42.478")
                    )
                )
            },
            fetchExchangeRate = {
                ExchangeRateResponse(result = "success", rates = mapOf("PKR" to 276.8))
            }
        )

        val report = repo.refreshMarket(Market.INTERNATIONAL)

        assertEquals(2, report.prices.size)
        assertEquals(false, report.providers.first { it.name == "SarafaRate" }.success)
        assertEquals(true, report.providers.first { it.name == "GoldPrice.dev" }.success)
        assertEquals(true, report.providers.first { it.name == "ExchangeRate-API" }.success)
    }

    @Test
    fun `online provider failure with no cache reports API error`() = runTest {
        val repo = RoomMarketPriceRepository(
            marketPriceDao = FakePriceDao(),
            snapshotDao = FakeSnapshotDao(),
            fetchSarafa = { throw IOException("sarafa down") },
            fetchGoldPrice = { throw IOException("gold down") },
            fetchExchangeRate = { throw IOException("fx down") }
        )

        val report = repo.refreshMarket(Market.PAKISTAN_LOCAL)

        assertTrue(report.prices.isEmpty())
        assertEquals(false, report.isOffline)
        assertTrue(report.providers.all { !it.success })
    }

    @Test
    fun `manual refresh calls all three providers`() = runTest {
        var sarafaCalls = 0
        var goldCalls = 0
        var fxCalls = 0
        val repo = RoomMarketPriceRepository(
            marketPriceDao = FakePriceDao(),
            snapshotDao = FakeSnapshotDao(),
            fetchSarafa = {
                sarafaCalls++
                SarafaRateResponse(gold24Tola = 390236.0, silverTola = 4714.0)
            },
            fetchGoldPrice = {
                goldCalls++
                GoldPriceResponse(
                    symbols = listOf(
                        GoldPriceSymbol(symbol = "XAU", quoteCurrency = "USD", price = "3657.70"),
                        GoldPriceSymbol(symbol = "XAG", quoteCurrency = "USD", price = "42.478")
                    )
                )
            },
            fetchExchangeRate = {
                fxCalls++
                ExchangeRateResponse(result = "success", rates = mapOf("PKR" to 276.8))
            }
        )

        repo.refreshAll(Market.PAKISTAN_LOCAL)

        assertEquals(1, sarafaCalls)
        assertEquals(1, goldCalls)
        assertEquals(1, fxCalls)
    }
}
