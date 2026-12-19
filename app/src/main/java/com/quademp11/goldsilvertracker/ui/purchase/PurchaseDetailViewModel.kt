package com.quademp11.goldsilvertracker.ui.purchase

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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PurchaseDetailUiState(
    val isLoading: Boolean = true,
    val notFound: Boolean = false,
    val purchase: Purchase? = null,
    val deleteBlocked: Boolean = false,
    val isDeleting: Boolean = false,
    val deleteFailed: Boolean = false,
    val isDeleted: Boolean = false
)

class PurchaseDetailViewModel(
    private val purchaseRepository: PurchaseRepository,
    private val saleRepository: SaleRepository,
    private val purchaseId: Long
) : ViewModel() {

    private var purchases: List<Purchase> = emptyList()
    private var sales: List<Sale> = emptyList()

    private val _uiState = MutableStateFlow(PurchaseDetailUiState())
    val uiState: StateFlow<PurchaseDetailUiState> = _uiState.asStateFlow()

    init {
        observePurchase()
        observeSales()
    }

    private fun observePurchase() {
        viewModelScope.launch {
            purchaseRepository.observePurchases().collect { list ->
                purchases = list
                if (_uiState.value.isDeleted) return@collect
                val purchase = list.firstOrNull { it.id == purchaseId }
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        notFound = purchase == null,
                        purchase = purchase
                    )
                }
            }
        }
    }

    private fun observeSales() {
        viewModelScope.launch {
            saleRepository.observeSales().collect { list ->
                sales = list
            }
        }
    }

    fun delete() {
        val purchase = _uiState.value.purchase ?: return
        val check = PurchaseSafety.checkDelete(purchase, purchases, sales)
        if (!check.isSafe) {
            _uiState.update { it.copy(deleteBlocked = true) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isDeleting = true, deleteFailed = false) }
            runCatching { purchaseRepository.delete(purchase.id) }
                .onSuccess {
                    _uiState.update { it.copy(isDeleting = false, isDeleted = true) }
                }
                .onFailure {
                    _uiState.update { it.copy(isDeleting = false, deleteFailed = true) }
                }
        }
    }

    fun onDeleteBlockedDismissed() {
        _uiState.update { it.copy(deleteBlocked = false) }
    }

    fun onDeleteFailedDismissed() {
        _uiState.update { it.copy(deleteFailed = false) }
    }

    companion object {
        fun factory(container: AppContainer, purchaseId: Long): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    PurchaseDetailViewModel(
                        purchaseRepository = container.purchaseRepository,
                        saleRepository = container.saleRepository,
                        purchaseId = purchaseId
                    )
                }
            }
    }
}
