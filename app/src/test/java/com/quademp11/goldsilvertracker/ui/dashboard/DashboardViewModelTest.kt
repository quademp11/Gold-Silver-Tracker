package com.quademp11.goldsilvertracker.ui.dashboard

import com.quademp11.goldsilvertracker.data.model.Market
import com.quademp11.goldsilvertracker.data.model.MetalPrice
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.data.repository.MetalPriceRepository
import com.quademp11.goldsilvertracker.data.repository.NoHoldingsPortfolioRepository
import com.quademp11.goldsilvertracker.data.repository.NoPriceSourceRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `rates are unavailable when no price source is connected`() = runTest(dispatcher) {
        val viewModel = DashboardViewModel()

        advanceUntilIdle()

        assertEquals(MetalQuoteUiState.Unavailable, viewModel.uiState.value.gold)
        assertEquals(MetalQuoteUiState.Unavailable, viewModel.uiState.value.silver)
        assertFalse(viewModel.uiState.value.isRefreshing)
    }

    @Test
    fun `market change updates the state and reloads rates`() = runTest(dispatcher) {
        val viewModel = DashboardViewModel()
        advanceUntilIdle()

        viewModel.onMarketSelected(Market.INTERNATIONAL)
        advanceUntilIdle()

        assertEquals(Market.INTERNATIONAL, viewModel.uiState.value.market)
        assertEquals("USD", viewModel.uiState.value.currencyCode)
        assertEquals(MetalQuoteUiState.Unavailable, viewModel.uiState.value.gold)
    }

    @Test
    fun `rates show the price when the repository returns a real value`() = runTest(dispatcher) {
        val price = MetalPrice(
            metal = MetalType.GOLD,
            pricePerGram = 24500.0,
            pricePerTola = 285762.0,
            dailyChangePercent = 0.8,
            lastUpdatedEpochMillis = 1_700_000_000_000,
            currencyCode = "PKR"
        )
        val viewModel = DashboardViewModel(
            priceRepository = object : MetalPriceRepository {
                override suspend fun getPrices(market: Market) = listOf(price)
                override suspend fun getCachedPrices(market: Market): List<MetalPrice> = emptyList()
            },
            portfolioRepository = NoHoldingsPortfolioRepository()
        )

        advanceUntilIdle()

        val gold = viewModel.uiState.value.gold
        assertEquals(MetalQuoteUiState.Available(price), gold)
        assertEquals(MetalQuoteUiState.Unavailable, viewModel.uiState.value.silver)
    }

    @Test
    fun `manual refresh calls refreshAll and updates rates`() = runTest(dispatcher) {
        var refreshAllCalls = 0
        val price = MetalPrice(
            metal = MetalType.GOLD,
            pricePerGram = 24500.0,
            pricePerTola = 285762.0,
            lastUpdatedEpochMillis = 1_700_000_000_000,
            currencyCode = "PKR"
        )
        val viewModel = DashboardViewModel(
            priceRepository = object : MetalPriceRepository {
                override suspend fun getPrices(market: Market): List<MetalPrice> = listOf(price)
                override suspend fun getCachedPrices(market: Market): List<MetalPrice> = emptyList()
                override suspend fun refreshAll(market: Market): List<MetalPrice> {
                    refreshAllCalls++
                    return listOf(price)
                }
            },
            portfolioRepository = NoHoldingsPortfolioRepository()
        )
        advanceUntilIdle()

        viewModel.onRefresh()
        advanceUntilIdle()

        assertEquals(2, refreshAllCalls)
        assertEquals(MetalQuoteUiState.Available(price), viewModel.uiState.value.gold)
        assertFalse(viewModel.uiState.value.isRefreshing)
    }

    @Test
    fun `a repository failure becomes the error state`() = runTest(dispatcher) {
        val viewModel = DashboardViewModel(
            priceRepository = object : MetalPriceRepository {
                override suspend fun getPrices(market: Market): List<MetalPrice> =
                    throw IllegalStateException("no network")
                override suspend fun getCachedPrices(market: Market): List<MetalPrice> = emptyList()
            }
        )

        advanceUntilIdle()

        assertEquals(MetalQuoteUiState.Error, viewModel.uiState.value.gold)
        assertEquals(MetalQuoteUiState.Error, viewModel.uiState.value.silver)
    }
}
