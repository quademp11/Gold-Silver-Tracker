package com.quademp11.goldsilvertracker.ui.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.quademp11.goldsilvertracker.AppContainer
import com.quademp11.goldsilvertracker.data.model.Purchase
import com.quademp11.goldsilvertracker.data.model.Sale
import com.quademp11.goldsilvertracker.data.repository.PurchaseRepository
import com.quademp11.goldsilvertracker.data.repository.SaleRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Which history the Transactions screen shows. */
enum class TransactionsTab { PURCHASES, SALES }

data class TransactionsUiState(
    val isLoading: Boolean = true,
    val tab: TransactionsTab = TransactionsTab.PURCHASES,
    val purchases: List<Purchase> = emptyList(),
    val sales: List<Sale> = emptyList(),
    val hasError: Boolean = false,
    val deleteFailed: Boolean = false
)

/** Keeps purchase history and sale history apart. */
class TransactionsViewModel(
    private val purchaseRepository: PurchaseRepository,
    private val saleRepository: SaleRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TransactionsUiState())
    val uiState: StateFlow<TransactionsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                purchaseRepository.observePurchases(),
                saleRepository.observeSales()
            ) { purchases, sales -> purchases to sales }
                .catch {
                    _uiState.update { state ->
                        state.copy(isLoading = false, hasError = true)
                    }
                }
                .collect { (purchases, sales) ->
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            purchases = purchases,
                            sales = sales,
                            hasError = false
                        )
                    }
                }
        }
    }

    fun onTabChange(tab: TransactionsTab) {
        _uiState.update { it.copy(tab = tab) }
    }

    fun onDeletePurchase(purchaseId: Long) {
        viewModelScope.launch {
            runCatching { purchaseRepository.delete(purchaseId) }
                .onFailure {
                    _uiState.update { state -> state.copy(deleteFailed = true) }
                }
        }
    }

    fun onDeleteSale(saleId: Long) {
        viewModelScope.launch {
            runCatching { saleRepository.delete(saleId) }
                .onFailure {
                    _uiState.update { state -> state.copy(deleteFailed = true) }
                }
        }
    }

    fun onDeleteErrorShown() {
        _uiState.update { it.copy(deleteFailed = false) }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                TransactionsViewModel(
                    purchaseRepository = container.purchaseRepository,
                    saleRepository = container.saleRepository
                )
            }
        }
    }
}
