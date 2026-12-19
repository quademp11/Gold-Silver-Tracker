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
import com.quademp11.goldsilvertracker.domain.PurchaseSafety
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
    val deleteFailed: Boolean = false,
    val deleteBlocked: Boolean = false,
    val deleteSucceeded: Boolean = false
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
        val current = _uiState.value
        val purchase = current.purchases.firstOrNull { it.id == purchaseId } ?: return
        val check = PurchaseSafety.checkDelete(purchase, current.purchases, current.sales)
        if (!check.isSafe) {
            _uiState.update { it.copy(deleteBlocked = true) }
            return
        }
        viewModelScope.launch {
            runCatching { purchaseRepository.delete(purchaseId) }
                .onSuccess {
                    _uiState.update { state -> state.copy(deleteSucceeded = true) }
                }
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

    fun onDeleteBlockedShown() {
        _uiState.update { it.copy(deleteBlocked = false) }
    }

    fun onDeleteSuccessShown() {
        _uiState.update { it.copy(deleteSucceeded = false) }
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
