package com.quademp11.goldsilvertracker.ui.dashboard

import com.quademp11.goldsilvertracker.data.model.Market
import com.quademp11.goldsilvertracker.data.model.MetalPrice
import com.quademp11.goldsilvertracker.data.model.MetalType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardUiStateTest {

    @Test
    fun `currency follows the selected market`() {
        assertEquals("PKR", DashboardUiState(market = Market.PAKISTAN_LOCAL).currencyCode)
        assertEquals("USD", DashboardUiState(market = Market.INTERNATIONAL).currencyCode)
    }

    @Test
    fun `portfolio has no summary until holdings exist`() {
        val state = DashboardUiState()

        assertEquals(null, state.portfolio.summary)
        assertFalse(state.portfolio.hasError)
    }

    @Test
    fun `rates start in loading state`() {
        val state = DashboardUiState()

        assertEquals(MetalQuoteUiState.Loading, state.gold)
        assertEquals(MetalQuoteUiState.Loading, state.silver)
    }

    @Test
    fun `rates status reflects loading loaded cached unavailable and error`() {
        assertEquals(RatesStatus.LOADING, DashboardUiState().ratesStatus)
        assertEquals(
            RatesStatus.UNAVAILABLE,
            DashboardUiState(
                gold = MetalQuoteUiState.Unavailable,
                silver = MetalQuoteUiState.Unavailable
            ).ratesStatus
        )
        assertEquals(
            RatesStatus.ERROR,
            DashboardUiState(
                gold = MetalQuoteUiState.Error,
                silver = MetalQuoteUiState.Error
            ).ratesStatus
        )
        val live = MetalPrice(metal = MetalType.GOLD, pricePerGram = 1.0, isStale = false)
        assertEquals(
            RatesStatus.LOADED,
            DashboardUiState(
                gold = MetalQuoteUiState.Available(live),
                silver = MetalQuoteUiState.Unavailable
            ).ratesStatus
        )
        val cached = live.copy(isStale = true)
        assertEquals(
            RatesStatus.CACHED,
            DashboardUiState(
                gold = MetalQuoteUiState.Available(cached),
                silver = MetalQuoteUiState.Unavailable
            ).ratesStatus
        )
    }

    @Test
    fun `offline status wins when the device has no connection`() {
        val state = DashboardUiState(
            isOffline = true,
            gold = MetalQuoteUiState.Unavailable,
            silver = MetalQuoteUiState.Unavailable
        )
        assertEquals(RatesStatus.OFFLINE, state.ratesStatus)
    }

    @Test
    fun `failed provider with no rates shows API error`() {
        val state = DashboardUiState(
            gold = MetalQuoteUiState.Unavailable,
            silver = MetalQuoteUiState.Unavailable,
            providers = listOf(
                com.quademp11.goldsilvertracker.data.repository.ProviderStatus(
                    name = "SarafaRate", success = false, message = "Request failed. Try again."
                )
            )
        )
        assertEquals(RatesStatus.ERROR, state.ratesStatus)
    }

    @Test
    fun `refreshing flag does not change the market`() {
        val state = DashboardUiState(market = Market.INTERNATIONAL, isRefreshing = true)

        assertEquals(Market.INTERNATIONAL, state.market)
        assertTrue(state.isRefreshing)
    }
}
