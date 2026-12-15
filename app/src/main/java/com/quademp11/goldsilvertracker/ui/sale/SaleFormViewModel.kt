package com.quademp11.goldsilvertracker.ui.sale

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
import com.quademp11.goldsilvertracker.domain.HoldingsCalculator
import com.quademp11.goldsilvertracker.domain.SaleError
import com.quademp11.goldsilvertracker.domain.SaleField
import com.quademp11.goldsilvertracker.domain.SaleFormInput
import com.quademp11.goldsilvertracker.domain.SaleValidator
import com.quademp11.goldsilvertracker.ui.format.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class SaleFormField { QUANTITY, CUSTOM_PURITY, RATE, FEES, NOTES }

data class SaleFormUiState(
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
    val saleDateEpochDay: Long = 0L,
    val fees: String = "",
    val notes: String = "",
    val availableGrams: Double = 0.0,
    val errors: Map<SaleField, SaleError> = emptyMap(),
    val draft: Sale? = null,
    val isSaving: Boolean = false,
    val saveError: Boolean = false,
    val isSaved: Boolean = false
)

/**
 * Holds the sale form. The available grams come from the saved purchases minus
 * the saved sales for the same metal and purity. The sale being edited is not
 * counted against itself.
 */
class SaleFormViewModel(
    private val purchaseRepository: PurchaseRepository,
    private val saleRepository: SaleRepository,
    private val saleId: Long
) : ViewModel() {

    private val today = DateUtils.todayEpochDay()
    private var purchases: List<Purchase> = emptyList()
    private var sales: List<Sale> = emptyList()
    private var existingCreatedAt: Long? = null
    private var existingTransactionId: String? = null

    private val _uiState = MutableStateFlow(
        SaleFormUiState(
            isEditMode = saleId > 0,
            isLoading = saleId > 0,
            saleDateEpochDay = today
        )
    )
    val uiState: StateFlow<SaleFormUiState> = _uiState.asStateFlow()

    init {
        observeHoldings()
        if (saleId > 0) {
            loadSale()
        }
    }

    private fun observeHoldings() {
        viewModelScope.launch {
            purchaseRepository.observePurchases().collect { list ->
                purchases = list
                refresh()
            }
        }
        viewModelScope.launch {
            saleRepository.observeSales().collect { list ->
                sales = list
                refresh()
            }
        }
    }

    private fun loadSale() {
        viewModelScope.launch {
            val sale = runCatching { saleRepository.getSale(saleId) }.getOrNull()
            _uiState.update { state ->
                if (sale == null) {
                    state.copy(isLoading = false, notFound = true)
                } else {
                    existingCreatedAt = sale.createdAt
                    existingTransactionId = sale.transactionId
                    state.copy(
                        isLoading = false,
                        metal = sale.metal,
                        quantity = formatInput(sale.quantity),
                        unit = sale.unit,
                        purity = sale.purity ?: GoldPurity.K24,
                        customPurity = sale.customPurityPercent?.let(::formatInput) ?: "",
                        rate = formatInput(sale.rate),
                        rateUnit = sale.rateUnit,
                        currency = sale.currency,
                        saleDateEpochDay = sale.saleDateEpochDay,
                        fees = if (sale.fees > 0.0) formatInput(sale.fees) else "",
                        notes = sale.notes
                    )
                }
            }
            refresh()
        }
    }

    fun onMetalChange(metal: MetalType) = updateState { it.copy(metal = metal) }
    fun onUnitChange(unit: WeightUnit) = updateState { it.copy(unit = unit) }
    fun onPurityChange(purity: GoldPurity) = updateState { it.copy(purity = purity) }
    fun onRateUnitChange(rateUnit: WeightUnit) = updateState { it.copy(rateUnit = rateUnit) }
    fun onCurrencyChange(currency: Currency) = updateState { it.copy(currency = currency) }
    fun onDateChange(epochDay: Long) = updateState { it.copy(saleDateEpochDay = epochDay) }

    fun onFieldChange(field: SaleFormField, value: String) {
        updateState {
            when (field) {
                SaleFormField.QUANTITY -> it.copy(quantity = value)
                SaleFormField.CUSTOM_PURITY -> it.copy(customPurity = value)
                SaleFormField.RATE -> it.copy(rate = value)
                SaleFormField.FEES -> it.copy(fees = value)
                SaleFormField.NOTES -> it.copy(notes = value)
            }
        }
    }

    fun save() {
        val state = _uiState.value
        val validation = SaleValidator.validate(state.toInput(today))
        if (!validation.isValid) {
            _uiState.update {
                it.copy(errors = validation.errors, draft = validation.sale)
            }
            return
        }

        val sale = validation.sale!!.copy(
            id = saleId,
            transactionId = existingTransactionId ?: UUID.randomUUID().toString(),
            createdAt = existingCreatedAt ?: System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSaving = true,
                    saveError = false,
                    errors = emptyMap(),
                    draft = sale
                )
            }
            runCatching {
                if (saleId > 0) {
                    saleRepository.update(sale)
                } else {
                    saleRepository.add(sale)
                }
            }.onSuccess {
                _uiState.update { it.copy(isSaving = false, isSaved = true) }
            }.onFailure {
                _uiState.update { it.copy(isSaving = false, saveError = true) }
            }
        }
    }

    fun delete() {
        if (saleId <= 0) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, saveError = false) }
            runCatching { saleRepository.delete(saleId) }
                .onSuccess { _uiState.update { it.copy(isSaving = false, isSaved = true) } }
                .onFailure { _uiState.update { it.copy(isSaving = false, saveError = true) } }
        }
    }

    private fun updateState(transform: (SaleFormUiState) -> SaleFormUiState) {
        _uiState.update(transform)
        refresh()
    }

    /** Recomputes the available grams and the live preview. */
    private fun refresh() {
        _uiState.update { state ->
            val available = availableGrams(state)
            val input = state.copy(availableGrams = available).toInput(today)
            state.copy(
                availableGrams = available,
                draft = SaleValidator.validate(input).sale
            )
        }
    }

    private fun availableGrams(state: SaleFormUiState): Double {
        val customPurity = state.customPurity.trim().toDoubleOrNull()
        return HoldingsCalculator.remainingGramsFor(
            purchases = purchases,
            sales = sales,
            metal = state.metal,
            purity = if (state.metal == MetalType.GOLD) state.purity else null,
            customPurityPercent = customPurity,
            excludingSaleId = saleId
        )
    }

    companion object {
        fun factory(container: AppContainer, saleId: Long): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    SaleFormViewModel(
                        purchaseRepository = container.purchaseRepository,
                        saleRepository = container.saleRepository,
                        saleId = saleId
                    )
                }
            }
    }
}

private fun SaleFormUiState.toInput(today: Long) = SaleFormInput(
    metal = metal,
    quantityText = quantity,
    unit = unit,
    purity = purity,
    customPurityText = customPurity,
    rateText = rate,
    rateUnit = rateUnit,
    currency = currency,
    saleDateEpochDay = saleDateEpochDay,
    todayEpochDay = today,
    feesText = fees,
    notes = notes,
    availableGrams = availableGrams
)

private fun formatInput(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
