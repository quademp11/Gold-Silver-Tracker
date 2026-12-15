package com.quademp11.goldsilvertracker.ui.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.quademp11.goldsilvertracker.AppContainer
import com.quademp11.goldsilvertracker.data.model.Currency
import com.quademp11.goldsilvertracker.data.model.Market
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.data.model.Purchase
import com.quademp11.goldsilvertracker.data.model.Sale
import com.quademp11.goldsilvertracker.domain.AnalyticsCalculator
import com.quademp11.goldsilvertracker.domain.MetalAnalytics
import com.quademp11.goldsilvertracker.domain.MonthlyBucket
import com.quademp11.goldsilvertracker.domain.PerformancePoint
import com.quademp11.goldsilvertracker.domain.PurityBreakdown
import com.quademp11.goldsilvertracker.domain.TimeRange
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AnalyticsUiState(
    val isLoading: Boolean = true,
    val purchases: List<Purchase> = emptyList(),
    val sales: List<Sale> = emptyList(),
    val goldPkr: MetalAnalytics? = null,
    val silverPkr: MetalAnalytics? = null,
    val monthly: List<MonthlyBucket> = emptyList(),
    val purity: List<PurityBreakdown> = emptyList(),
    val allocationGold: Double = 0.0,
    val allocationSilver: Double = 0.0,
    val timeRange: TimeRange = TimeRange.ALL,
    val performance: List<PerformancePoint> = emptyList(),
    val hasError: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class AnalyticsViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val _timeRange = MutableStateFlow(TimeRange.ALL)
    private val _state = MutableStateFlow(AnalyticsUiState())
    val uiState: StateFlow<AnalyticsUiState> = _state

    init {
        viewModelScope.launch {
            combine(
                container.purchaseRepository.observePurchases(),
                container.saleRepository.observeSales()
            ) { p, s -> p to s }.collect { (purchases, sales) ->
                recompute(purchases, sales, _timeRange.value)
            }
        }
        viewModelScope.launch {
            _timeRange.collect { range ->
                val s = _state.value
                recompute(s.purchases, s.sales, range)
            }
        }
    }

    private fun recompute(purchases: List<Purchase>, sales: List<Sale>, range: TimeRange) {
        viewModelScope.launch {
            val pakistan = container.marketPriceRepository.getCachedPrices(Market.PAKISTAN_LOCAL)
            val goldRate = pakistan.firstOrNull { it.metal == MetalType.GOLD }?.pricePerGram
            val silverRate = pakistan.firstOrNull { it.metal == MetalType.SILVER }?.pricePerGram
            val goldPkr = AnalyticsCalculator.metalAnalytics(purchases, sales, MetalType.GOLD, Currency.PKR, goldRate)
            val silverPkr = AnalyticsCalculator.metalAnalytics(purchases, sales, MetalType.SILVER, Currency.PKR, silverRate)
            val monthly = AnalyticsCalculator.monthlyBuckets(purchases, sales)
            val purity = AnalyticsCalculator.purityBreakdown(purchases, MetalType.GOLD)
            val (g, s) = AnalyticsCalculator.allocationGrams(purchases, sales)
            _state.value = AnalyticsUiState(
                isLoading = false,
                purchases = purchases,
                sales = sales,
                goldPkr = goldPkr,
                silverPkr = silverPkr,
                monthly = monthly,
                purity = purity,
                allocationGold = g,
                allocationSilver = s,
                timeRange = range,
                performance = emptyList()
            )
        }
    }

    fun setTimeRange(range: TimeRange) { _timeRange.value = range }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { AnalyticsViewModel(container) }
        }
    }
}