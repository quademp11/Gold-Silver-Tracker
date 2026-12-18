package com.quademp11.goldsilvertracker.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.quademp11.goldsilvertracker.AppContainer
import com.quademp11.goldsilvertracker.data.model.Market
import com.quademp11.goldsilvertracker.data.model.MetalPrice
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.data.repository.MarketRefreshReport
import com.quademp11.goldsilvertracker.data.repository.MetalPriceRepository
import com.quademp11.goldsilvertracker.data.repository.NoHoldingsPortfolioRepository
import com.quademp11.goldsilvertracker.data.repository.NoPriceSourceRepository
import com.quademp11.goldsilvertracker.data.repository.PortfolioRepository
import com.quademp11.goldsilvertracker.domain.PortfolioFinancialSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Holds the dashboard state from saved holdings and market providers. */
class DashboardViewModel(
    private val priceRepository: MetalPriceRepository = NoPriceSourceRepository(),
    private val portfolioRepository: PortfolioRepository = NoHoldingsPortfolioRepository()
) : ViewModel() {

    private val _financialSummary = MutableStateFlow<PortfolioFinancialSummary?>(null)
    val financialSummary: StateFlow<PortfolioFinancialSummary?> = _financialSummary.asStateFlow()

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        observePortfolio()
        refresh()
    }

    fun onMarketSelected(market: Market) {
        if (market == _uiState.value.market) return
        _uiState.update {
            it.copy(
                market = market,
                gold = MetalQuoteUiState.Loading,
                silver = MetalQuoteUiState.Loading
            )
        }
        loadRates(refreshAllProviders = false)
    }

    fun onRefresh() {
        refresh()
    }

    fun onRetry() {
        _uiState.update {
            it.copy(gold = MetalQuoteUiState.Loading, silver = MetalQuoteUiState.Loading)
        }
        loadRates(refreshAllProviders = true)
    }

    private fun refresh() {
        _uiState.update {
            it.copy(
                isRefreshing = true,
                gold = MetalQuoteUiState.Loading,
                silver = MetalQuoteUiState.Loading
            )
        }
        loadRates(refreshAllProviders = true)
    }

    private fun observePortfolio() {
        viewModelScope.launch {
            portfolioRepository.observeSummary()
                .catch {
                    _uiState.update { state ->
                        state.copy(
                            portfolio = state.portfolio.copy(
                                isLoading = false,
                                hasError = true
                            )
                        )
                    }
                }
                .collect { summary ->
                    _uiState.update { state ->
                        state.copy(
                            portfolio = state.portfolio.copy(
                                isLoading = false,
                                summary = summary,
                                hasError = false
                            )
                        )
                    }
                }
        }
        viewModelScope.launch {
            portfolioRepository.observeFinancialSummary()
                .catch { }
                .collect { fs ->
                    _financialSummary.value = fs
                    _uiState.update { state ->
                        state.copy(
                            portfolio = state.portfolio.copy(financialSummary = fs)
                        )
                    }
                }
        }
    }

    private fun loadRates(refreshAllProviders: Boolean = false) {
        val market = _uiState.value.market
        viewModelScope.launch {
            val result = runCatching {
                if (refreshAllProviders) {
                    priceRepository.refreshMarket(market)
                } else {
                    MarketRefreshReport(
                        prices = priceRepository.getPrices(market),
                        lastUpdatedMillis = null
                    )
                }
            }
            _uiState.update { state ->
                if (state.market != market) return@update state
                if (result.isFailure) {
                    state.copy(
                        isRefreshing = false,
                        gold = MetalQuoteUiState.Error,
                        silver = MetalQuoteUiState.Error
                    )
                } else {
                    val report = result.getOrThrow()
                    val prices = report.prices
                    state.copy(
                        isRefreshing = false,
                        gold = prices.quoteFor(MetalType.GOLD),
                        silver = prices.quoteFor(MetalType.SILVER),
                        isOffline = report.isOffline,
                        providers = if (report.providers.isNotEmpty()) {
                            report.providers
                        } else {
                            state.providers
                        },
                        lastUpdatedMillis = report.lastUpdatedMillis
                            ?: state.lastUpdatedMillis
                    )
                }
            }
        }
    }

    private fun List<MetalPrice>?.quoteFor(metal: MetalType): MetalQuoteUiState {
        val price = this?.firstOrNull { it.metal == metal }
            ?: return MetalQuoteUiState.Unavailable
        return if (price.hasRate) {
            MetalQuoteUiState.Available(price)
        } else {
            MetalQuoteUiState.Unavailable
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                DashboardViewModel(
                    priceRepository = container.marketPriceRepository,
                    portfolioRepository = container.portfolioRepository
                )
            }
        }
    }
}
