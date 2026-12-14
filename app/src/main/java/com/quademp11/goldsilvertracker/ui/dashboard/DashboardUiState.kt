package com.quademp11.goldsilvertracker.ui.dashboard

import com.quademp11.goldsilvertracker.data.model.Market
import com.quademp11.goldsilvertracker.data.model.MetalPrice
import com.quademp11.goldsilvertracker.data.model.PortfolioSummary

/** State of a single metal rate on the dashboard. */
sealed interface MetalQuoteUiState {
    data object Loading : MetalQuoteUiState
    data object Unavailable : MetalQuoteUiState
    data object Error : MetalQuoteUiState
    data class Available(val price: MetalPrice) : MetalQuoteUiState
}

data class PortfolioUiState(
    val isLoading: Boolean = false,
    val summary: PortfolioSummary? = null,
    val hasError: Boolean = false
)

data class DashboardUiState(
    val market: Market = Market.PAKISTAN_LOCAL,
    val isRefreshing: Boolean = false,
    val gold: MetalQuoteUiState = MetalQuoteUiState.Loading,
    val silver: MetalQuoteUiState = MetalQuoteUiState.Loading,
    val portfolio: PortfolioUiState = PortfolioUiState()
) {
    val currencyCode: String get() = market.currencyCode
}
