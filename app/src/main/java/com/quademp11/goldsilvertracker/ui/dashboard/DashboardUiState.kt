package com.quademp11.goldsilvertracker.ui.dashboard

import com.quademp11.goldsilvertracker.data.model.Market
import com.quademp11.goldsilvertracker.data.model.MetalPrice
import com.quademp11.goldsilvertracker.data.model.PortfolioSummary
import com.quademp11.goldsilvertracker.domain.PortfolioFinancialSummary

/** State of a single metal rate on the dashboard. */
sealed interface MetalQuoteUiState {
    data object Loading : MetalQuoteUiState
    data object Unavailable : MetalQuoteUiState
    data object Error : MetalQuoteUiState
    data class Available(val price: MetalPrice) : MetalQuoteUiState
}

enum class RatesStatus {
    LOADING,
    LOADED,
    CACHED,
    UNAVAILABLE,
    ERROR
}

data class PortfolioUiState(
    val isLoading: Boolean = true,
    val summary: PortfolioSummary? = null,
    val financialSummary: PortfolioFinancialSummary? = null,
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

    val ratesStatus: RatesStatus
        get() {
            if (isRefreshing) return RatesStatus.LOADING
            if (gold == MetalQuoteUiState.Error || silver == MetalQuoteUiState.Error) {
                return RatesStatus.ERROR
            }
            val quotes = listOfNotNull(
                (gold as? MetalQuoteUiState.Available)?.price,
                (silver as? MetalQuoteUiState.Available)?.price
            )
            if (quotes.any { it.isStale }) return RatesStatus.CACHED
            if (quotes.isNotEmpty()) return RatesStatus.LOADED
            if (gold == MetalQuoteUiState.Loading || silver == MetalQuoteUiState.Loading) {
                return RatesStatus.LOADING
            }
            return RatesStatus.UNAVAILABLE
        }
}
