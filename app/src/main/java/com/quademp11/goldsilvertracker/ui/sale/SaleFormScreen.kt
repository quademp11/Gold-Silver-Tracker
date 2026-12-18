package com.quademp11.goldsilvertracker.ui.sale

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import android.widget.Toast
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.quademp11.goldsilvertracker.R
import com.quademp11.goldsilvertracker.data.model.Currency
import com.quademp11.goldsilvertracker.data.model.GoldPurity
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.data.model.Sale
import com.quademp11.goldsilvertracker.data.model.WeightUnit
import com.quademp11.goldsilvertracker.domain.SaleError
import com.quademp11.goldsilvertracker.domain.SaleField
import com.quademp11.goldsilvertracker.rememberAppContainer
import com.quademp11.goldsilvertracker.ui.components.AppTextField
import com.quademp11.goldsilvertracker.ui.components.ChoiceChipsRow
import com.quademp11.goldsilvertracker.ui.components.DropdownField
import com.quademp11.goldsilvertracker.ui.components.ErrorState
import com.quademp11.goldsilvertracker.ui.components.FormSection
import com.quademp11.goldsilvertracker.ui.components.InfoHint
import com.quademp11.goldsilvertracker.ui.components.LoadingState
import com.quademp11.goldsilvertracker.ui.components.SegmentedPills
import com.quademp11.goldsilvertracker.ui.components.ValueRow
import com.quademp11.goldsilvertracker.ui.format.DateUtils
import com.quademp11.goldsilvertracker.ui.format.PriceFormatter
import com.quademp11.goldsilvertracker.ui.theme.TestTags

@Composable
fun SaleFormRoute(
    saleId: Long,
    onDone: () -> Unit
) {
    val container = rememberAppContainer()
    val viewModel: SaleFormViewModel = viewModel(
        key = "sale-form-$saleId",
        factory = SaleFormViewModel.factory(container, saleId)
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val savedMessage = stringResource(id = R.string.sale_saved)

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            Toast.makeText(context, savedMessage, Toast.LENGTH_SHORT).show()
            onDone()
        }
    }

    SaleFormScreen(
        uiState = uiState,
        onBack = onDone,
        onFieldChange = viewModel::onFieldChange,
        onMetalChange = viewModel::onMetalChange,
        onUnitChange = viewModel::onUnitChange,
        onPurityChange = viewModel::onPurityChange,
        onRateUnitChange = viewModel::onRateUnitChange,
        onCurrencyChange = viewModel::onCurrencyChange,
        onDateChange = viewModel::onDateChange,
        onSave = viewModel::save,
        onDelete = viewModel::delete
    )
}

@Composable
fun SaleFormScreen(
    uiState: SaleFormUiState,
    onBack: () -> Unit,
    onFieldChange: (SaleFormField, String) -> Unit,
    onMetalChange: (MetalType) -> Unit,
    onUnitChange: (WeightUnit) -> Unit,
    onPurityChange: (GoldPurity) -> Unit,
    onRateUnitChange: (WeightUnit) -> Unit,
    onCurrencyChange: (Currency) -> Unit,
    onDateChange: (Long) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDatePicker by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag(TestTags.SCREEN_SALE_FORM)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(id = R.string.action_back)
                )
            }
            Text(
                text = stringResource(
                    id = if (uiState.isEditMode) {
                        R.string.sale_edit_title
                    } else {
                        R.string.sale_add_title
                    }
                ),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        when {
            uiState.isLoading -> LoadingState(text = stringResource(id = R.string.sale_loading))

            uiState.notFound -> ErrorState(
                text = stringResource(id = R.string.sale_not_found),
                retryLabel = stringResource(id = R.string.action_back),
                onRetry = onBack
            )

            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                FormSection(title = stringResource(id = R.string.purchase_metal)) {
                    SegmentedPills(
                        options = listOf(MetalType.GOLD, MetalType.SILVER),
                        selected = uiState.metal,
                        optionLabel = {
                            if (it == MetalType.GOLD) {
                                stringResource(id = R.string.metal_gold)
                            } else {
                                stringResource(id = R.string.metal_silver)
                            }
                        },
                        onSelect = onMetalChange
                    )
                }

                FormSection(
                    title = stringResource(id = R.string.sale_quantity),
                    trailing = { InfoHint(message = stringResource(id = R.string.info_quantity)) }
                ) {
                    AppTextField(
                        value = uiState.quantity,
                        onValueChange = { onFieldChange(SaleFormField.QUANTITY, it) },
                        label = stringResource(id = R.string.sale_quantity),
                        errorText = fieldError(uiState, SaleField.QUANTITY),
                        supportingText = stringResource(
                            id = R.string.sale_available,
                            PriceFormatter.formatGrams(uiState.availableGrams, 3)
                        ),
                        modifier = Modifier.testTag(TestTags.FIELD_SALE_QUANTITY)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    DropdownField(
                        label = stringResource(id = R.string.purchase_unit),
                        selected = uiState.unit,
                        options = WeightUnit.entries,
                        optionLabel = { weightUnitLabel(it) },
                        onSelected = onUnitChange
                    )
                }

                if (uiState.metal == MetalType.GOLD) {
                    FormSection(
                        title = stringResource(id = R.string.purchase_purity),
                        trailing = { InfoHint(message = stringResource(id = R.string.info_purity)) }
                    ) {
                        ChoiceChipsRow(
                            options = GoldPurity.entries,
                            selected = uiState.purity,
                            optionLabel = { purityLabel(it) },
                            onSelect = onPurityChange
                        )
                        if (uiState.purity == GoldPurity.CUSTOM) {
                            Spacer(modifier = Modifier.height(12.dp))
                            AppTextField(
                                value = uiState.customPurity,
                                onValueChange = {
                                    onFieldChange(SaleFormField.CUSTOM_PURITY, it)
                                },
                                label = stringResource(id = R.string.purchase_custom_purity),
                                errorText = fieldError(uiState, SaleField.PURITY)
                            )
                        }
                    }
                }

                FormSection(
                    title = stringResource(id = R.string.sale_rate),
                    trailing = { InfoHint(message = stringResource(id = R.string.info_sale_rate)) }
                ) {
                    AppTextField(
                        value = uiState.rate,
                        onValueChange = { onFieldChange(SaleFormField.RATE, it) },
                        label = stringResource(id = R.string.sale_rate),
                        errorText = fieldError(uiState, SaleField.RATE),
                        supportingText = stringResource(id = R.string.info_sale_rate),
                        modifier = Modifier.testTag(TestTags.FIELD_SALE_RATE)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    DropdownField(
                        label = stringResource(id = R.string.purchase_rate_unit),
                        selected = uiState.rateUnit,
                        options = WeightUnit.entries,
                        optionLabel = { weightUnitLabel(it) },
                        onSelected = onRateUnitChange
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(id = R.string.purchase_currency),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    SegmentedPills(
                        options = Currency.entries,
                        selected = uiState.currency,
                        optionLabel = { it.code },
                        onSelect = onCurrencyChange
                    )
                }

                FormSection(title = stringResource(id = R.string.sale_date)) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = DateUtils.formatDay(uiState.saleDateEpochDay),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                    uiState.errors[SaleField.DATE]?.let {
                        Text(
                            text = errorMessage(it),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }

                FormSection(title = stringResource(id = R.string.sale_fees)) {
                    AppTextField(
                        value = uiState.fees,
                        onValueChange = { onFieldChange(SaleFormField.FEES, it) },
                        label = stringResource(id = R.string.sale_fees),
                        errorText = fieldError(uiState, SaleField.FEES),
                        supportingText = stringResource(id = R.string.sale_fees_note)
                    )
                }

                FormSection(title = stringResource(id = R.string.sale_notes)) {
                    AppTextField(
                        value = uiState.notes,
                        onValueChange = { onFieldChange(SaleFormField.NOTES, it) },
                        label = stringResource(id = R.string.sale_notes),
                        errorText = fieldError(uiState, SaleField.NOTES),
                        keyboardType = KeyboardType.Text,
                        singleLine = false,
                        minLines = 3
                    )
                }

                uiState.draft?.let { draft ->
                    SalePreview(sale = draft)
                }

                if (uiState.saveError) {
                    Text(
                        text = stringResource(id = R.string.sale_save_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Button(
                    onClick = onSave,
                    enabled = !uiState.isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(TestTags.ACTION_SAVE_SALE)
                ) {
                    if (uiState.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text(text = stringResource(id = R.string.action_save_sale))
                    }
                }

                if (uiState.isEditMode) {
                    TextButton(
                        onClick = onDelete,
                        enabled = !uiState.isSaving,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(id = R.string.action_delete),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showDatePicker) {
        SaleDatePicker(
            initialEpochDay = uiState.saleDateEpochDay,
            onDismiss = { showDatePicker = false },
            onDateSelected = {
                onDateChange(it)
                showDatePicker = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SaleDatePicker(
    initialEpochDay: Long,
    onDismiss: () -> Unit,
    onDateSelected: (Long) -> Unit
) {
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = DateUtils.toUtcMillis(initialEpochDay)
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    datePickerState.selectedDateMillis?.let {
                        onDateSelected(DateUtils.toEpochDay(it))
                    } ?: onDismiss()
                }
            ) {
                Text(text = stringResource(id = R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.action_cancel))
            }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}

@Composable
private fun SalePreview(sale: Sale) {
    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(id = R.string.sale_net_proceeds),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = PriceFormatter.formatAmount(
                value = sale.netAmount,
                currencyCode = sale.currency.code
            ),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))
        ValueRow(
            label = stringResource(id = R.string.sale_gross_amount),
            value = PriceFormatter.formatAmount(sale.grossAmount, sale.currency.code)
        )
        Spacer(modifier = Modifier.height(4.dp))
        ValueRow(
            label = stringResource(id = R.string.purchase_quantity),
            value = PriceFormatter.formatGrams(sale.quantityGrams, 3)
        )
    }
}

@Composable
private fun weightUnitLabel(unit: WeightUnit): String = when (unit) {
    WeightUnit.GRAM -> stringResource(id = R.string.unit_gram)
    WeightUnit.TOLA -> stringResource(id = R.string.unit_tola)
    WeightUnit.TROY_OUNCE -> stringResource(id = R.string.unit_troy_ounce)
}

@Composable
private fun purityLabel(purity: GoldPurity): String =
    purity.karat?.let { "${it}K" } ?: stringResource(id = R.string.purity_custom)

@Composable
private fun fieldError(state: SaleFormUiState, field: SaleField): String? {
    val error = state.errors[field] ?: return null
    return errorMessage(error)
}

@Composable
private fun errorMessage(error: SaleError): String = when (error) {
    SaleError.REQUIRED -> stringResource(id = R.string.form_error_required)
    SaleError.NOT_A_NUMBER -> stringResource(id = R.string.form_error_number)
    SaleError.MUST_BE_POSITIVE -> stringResource(id = R.string.form_error_positive)
    SaleError.MUST_BE_ZERO_OR_MORE -> stringResource(id = R.string.form_error_negative)
    SaleError.OUT_OF_RANGE -> stringResource(id = R.string.form_error_purity)
    SaleError.IN_FUTURE -> stringResource(id = R.string.form_error_future_date)
    SaleError.TOO_LONG -> stringResource(id = R.string.form_error_notes)
    SaleError.EXCEEDS_HOLDINGS -> stringResource(id = R.string.form_error_holdings)
    SaleError.FEES_TOO_HIGH -> stringResource(id = R.string.form_error_fees_high)
}
