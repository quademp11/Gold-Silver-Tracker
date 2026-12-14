package com.quademp11.goldsilvertracker.ui.dashboard

import com.quademp11.goldsilvertracker.data.model.Market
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
    fun `refreshing flag does not change the market`() {
        val state = DashboardUiState(market = Market.INTERNATIONAL, isRefreshing = true)

        assertEquals(Market.INTERNATIONAL, state.market)
        assertTrue(state.isRefreshing)
    }
}
