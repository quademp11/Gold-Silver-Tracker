package com.quademp11.goldsilvertracker.ui.purchase

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.quademp11.goldsilvertracker.AppContainer
import com.quademp11.goldsilvertracker.data.model.Currency
import com.quademp11.goldsilvertracker.data.model.GoldPurity
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.data.model.Purchase
import com.quademp11.goldsilvertracker.data.model.Sale
import com.quademp11.goldsilvertracker.data.model.WeightUnit
import com.quademp11.goldsilvertracker.data.repository.PurchaseRepository
import com.quademp11.goldsilvertracker.data.repository.SaleRepository
import com.quademp11.goldsilvertracker.domain.PurchaseError
import com.quademp11.goldsilvertracker.domain.PurchaseField
import com.quademp11.goldsilvertracker.domain.PurchaseFormInput
import com.quademp11.goldsilvertracker.domain.PurchaseSafety
import com.quademp11.goldsilvertracker.domain.PurchaseValidator
import com.quademp11.goldsilvertracker.ui.format.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PurchaseFormField { QUANTITY, CUSTOM_PURITY, RATE, FEES, NOTES }

data class PurchaseFormUiState(
    val isEditMode: Boolean = false,
    val isLoading: Boolean = false,
    val notFound: Boolean = false,
    val metal: MetalType = MetalType.GOLD,
    val quantity: String = "",
    val unit: WeightUnit = WeightUnit.GRAM,
    val purity: GoldPurity = GoldPurity.K24,
    val customPurity: String = "",
    val rate: String = "",
    val rateUnit: WeightUnit = WeightUnit.GRAM,
    val currency: Currency = Currency.PKR,
    val purchaseDateEpochDay: Long = 0L,
    val fees: String = "",
    val notes: String = "",
    val errors: Map<PurchaseField, PurchaseError> = emptyMap(),
    val draft: Purchase? = null,
    val isSaving: Boolean = false,
    val saveError: Boolean = false,
    val saveBlocked: Boolean = false,
    val deleteBlocked: Boolean = false,
    val isSaved: Boolean = false,
    val isDeleted: Boolean = false
)

class PurchaseFormViewModel(
    private val purchaseRepository: PurchaseRepository,
    private val saleRepository: SaleRepository,
    private val purchaseId: Long
) : ViewModel() {

    private val today = DateUtils.todayEpochDay()
    private var existingCreatedAt: Long? = null
    private var purchases: List<Purchase> = emptyList()
    private var sales: List<Sale> = emptyList()

    private val _uiState = MutableStateFlow(
        PurchaseFormUiState(
            isEditMode = purchaseId > 0,
            isLoading = purchaseId > 0,
            purchaseDateEpochDay = today
        )
    )
    val uiState: StateFlow<PurchaseFormUiState> = _uiState.asStateFlow()

    init {
        observeHoldings()
        if (purchaseId > 0) {
            loadPurchase()
        }
    }

    private fun observeHoldings() {
        viewModelScope.launch {
            purchaseRepository.observePurchases().collect { list ->
                purchases = list
            }
        }
        viewModelScope.launch {
            saleRepository.observeSales().collect { list ->
                sales = list
            }
        }
    }

    private fun loadPurchase() {
        viewModelScope.launch {
            val purchase = runCatching { purchaseRepository.getPurchase(purchaseId) }.getOrNull()
            _uiState.update { state ->
                if (purchase == null) {
                    state.copy(isLoading = false, notFound = true)
                } else {
                    existingCreatedAt = purchase.createdAt
                    state.copy(
                        isLoading = false,
                        metal = purchase.metal,
                        quantity = formatInput(purchase.quantity),
                        unit = purchase.unit,
                        purity = purchase.purity ?: GoldPurity.K24,
                        customPurity = purchase.customPurityPercent?.let(::formatInput) ?: "",
                        rate = formatInput(purchase.rate),
                        rateUnit = purchase.rateUnit,
                        currency = purchase.currency,
                        purchaseDateEpochDay = purchase.purchaseDateEpochDay,
                        fees = if (purchase.fees > 0.0) formatInput(purchase.fees) else "",
                        notes = purchase.notes
                    )
                }
            }
            refreshPreview()
        }
    }

    fun onMetalChange(metal: MetalType) = updateState { it.copy(metal = metal) }
    fun onUnitChange(unit: WeightUnit) = updateState { it.copy(unit = unit) }
    fun onPurityChange(purity: GoldPurity) = updateState { it.copy(purity = purity) }
    fun onRateUnitChange(rateUnit: WeightUnit) = updateState { it.copy(rateUnit = rateUnit) }
    fun onCurrencyChange(currency: Currency) = updateState { it.copy(currency = currency) }
    fun onDateChange(epochDay: Long) = updateState { it.copy(purchaseDateEpochDay = epochDay) }

    fun onFieldChange(field: PurchaseFormField, value: String) {
        updateState {
            when (field) {
                PurchaseFormField.QUANTITY -> it.copy(quantity = value)
                PurchaseFormField.CUSTOM_PURITY -> it.copy(customPurity = value)
                PurchaseFormField.RATE -> it.copy(rate = value)
                PurchaseFormField.FEES -> it.copy(fees = value)
                PurchaseFormField.NOTES -> it.copy(notes = value)
            }
        }
    }

    fun save() {
        val state = _uiState.value
        val validation = PurchaseValidator.validate(state.toInput(today))
        if (!validation.isValid) {
            _uiState.update {
                it.copy(errors = validation.errors, draft = validation.purchase)
            }
            return
        }

        val purchase = validation.purchase!!.copy(
            id = purchaseId,
            createdAt = existingCreatedAt ?: System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )

        if (purchaseId > 0) {
            val check = PurchaseSafety.checkUpdate(purchase, purchases, sales)
            if (!check.isSafe) {
                _uiState.update { it.copy(saveBlocked = true, draft = purchase) }
                return
            }
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSaving = true,
                    saveError = false,
                    saveBlocked = false,
                    errors = emptyMap(),
                    draft = purchase
                )
            }
            runCatching {
                if (purchaseId > 0) {
                    purchaseRepository.update(purchase)
                } else {
                    purchaseRepository.add(purchase)
                }
            }.onSuccess {
                _uiState.update { it.copy(isSaving = false, isSaved = true) }
            }.onFailure {
                _uiState.update { it.copy(isSaving = false, saveError = true) }
            }
        }
    }

    fun delete() {
        if (purchaseId <= 0) return
        val existing = purchases.firstOrNull { it.id == purchaseId }
        if (existing != null) {
            val check = PurchaseSafety.checkDelete(existing, purchases, sales)
            if (!check.isSafe) {
                _uiState.update { it.copy(deleteBlocked = true) }
                return
            }
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, saveError = false, deleteBlocked = false) }
            runCatching { purchaseRepository.delete(purchaseId) }
                .onSuccess { _uiState.update { it.copy(isSaving = false, isDeleted = true) } }
                .onFailure { _uiState.update { it.copy(isSaving = false, saveError = true) } }
        }
    }

    fun onSaveBlockedDismissed() {
        _uiState.update { it.copy(saveBlocked = false) }
    }

    fun onDeleteBlockedDismissed() {
        _uiState.update { it.copy(deleteBlocked = false) }
    }

    private fun updateState(transform: (PurchaseFormUiState) -> PurchaseFormUiState) {
        _uiState.update { state ->
            transform(state).copy(saveBlocked = false)
        }
        refreshPreview()
    }

    private fun refreshPreview() {
        val state = _uiState.value
        val preview = PurchaseValidator.validate(state.toInput(today)).purchase
        _uiState.update { it.copy(draft = preview) }
    }

    companion object {
        fun factory(container: AppContainer, purchaseId: Long): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    PurchaseFormViewModel(
                        purchaseRepository = container.purchaseRepository,
                        saleRepository = container.saleRepository,
                        purchaseId = purchaseId
                    )
                }
            }
    }
}

private fun PurchaseFormUiState.toInput(today: Long) = PurchaseFormInput(
    metal = metal,
    quantityText = quantity,
    unit = unit,
    purity = purity,
    customPurityText = customPurity,
    rateText = rate,
    rateUnit = rateUnit,
    currency = currency,
    purchaseDateEpochDay = purchaseDateEpochDay,
    todayEpochDay = today,
    feesText = fees,
    notes = notes
)

private fun formatInput(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
