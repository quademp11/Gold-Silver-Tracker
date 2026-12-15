package com.quademp11.goldsilvertracker.ui.portfolio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.quademp11.goldsilvertracker.AppContainer
import com.quademp11.goldsilvertracker.data.model.PortfolioSummary
import com.quademp11.goldsilvertracker.data.repository.PortfolioRepository
import com.quademp11.goldsilvertracker.domain.PortfolioFinancialSummary
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PortfolioUiState(
    val isLoading: Boolean = true,
    val summary: PortfolioSummary? = null,
    val financialSummary: PortfolioFinancialSummary? = null,
    val hasError: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class PortfolioViewModel(
    private val portfolioRepository: PortfolioRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PortfolioUiState())
    val uiState: StateFlow<PortfolioUiState> = _uiState.asStateFlow()

    private val refreshTrigger = MutableStateFlow(0)

    init {
        viewModelScope.launch {
            refreshTrigger
                .flatMapLatest { portfolioRepository.observeSummary() }
                .catch {
                    _uiState.update { state ->
                        state.copy(isLoading = false, hasError = true)
                    }
                }
                .collect { summary ->
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            summary = summary,
                            hasError = false
                        )
                    }
                }
        }
        viewModelScope.launch {
            refreshTrigger
                .flatMapLatest { portfolioRepository.observeFinancialSummary() }
                .catch { }
                .collect { fs ->
                    _uiState.update { state ->
                        state.copy(financialSummary = fs)
                    }
                }
        }
    }

    fun onRetry() {
        _uiState.update { it.copy(isLoading = true, hasError = false) }
        refreshTrigger.value += 1
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { PortfolioViewModel(container.portfolioRepository) }
        }
    }
}
