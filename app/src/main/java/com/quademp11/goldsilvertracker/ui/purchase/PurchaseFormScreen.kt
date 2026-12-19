package com.quademp11.goldsilvertracker.ui.purchase

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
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
import com.quademp11.goldsilvertracker.data.model.Purchase
import com.quademp11.goldsilvertracker.data.model.WeightUnit
import com.quademp11.goldsilvertracker.domain.PurchaseError
import com.quademp11.goldsilvertracker.domain.PurchaseField
import com.quademp11.goldsilvertracker.rememberAppContainer
import com.quademp11.goldsilvertracker.ui.components.AppTextField
import com.quademp11.goldsilvertracker.ui.components.ChoiceChipsRow
import com.quademp11.goldsilvertracker.ui.components.DropdownField
import com.quademp11.goldsilvertracker.ui.components.ErrorState
import com.quademp11.goldsilvertracker.ui.components.FormSection
import com.quademp11.goldsilvertracker.ui.components.InfoHint
import com.quademp11.goldsilvertracker.ui.components.LoadingState
import com.quademp11.goldsilvertracker.ui.components.SegmentedPills
import com.quademp11.goldsilvertracker.ui.format.DateUtils
import com.quademp11.goldsilvertracker.ui.format.PriceFormatter
import com.quademp11.goldsilvertracker.ui.theme.TestTags

@Composable
fun PurchaseFormRoute(
    purchaseId: Long,
    onDone: () -> Unit
) {
    val container = rememberAppContainer()
    val viewModel: PurchaseFormViewModel = viewModel(
        key = "purchase-form-$purchaseId",
        factory = PurchaseFormViewModel.factory(container, purchaseId)
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val savedMessage = stringResource(
        id = if (uiState.isEditMode) R.string.purchase_updated else R.string.purchase_saved
    )
    val deletedMessage = stringResource(id = R.string.purchase_deleted)

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            Toast.makeText(context, savedMessage, Toast.LENGTH_SHORT).show()
            onDone()
        }
    }
    LaunchedEffect(uiState.isDeleted) {
        if (uiState.isDeleted) {
            Toast.makeText(context, deletedMessage, Toast.LENGTH_SHORT).show()
            onDone()
        }
    }

    PurchaseFormScreen(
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
        onDelete = viewModel::delete,
        onSaveBlockedDismissed = viewModel::onSaveBlockedDismissed,
        onDeleteBlockedDismissed = viewModel::onDeleteBlockedDismissed
    )
}

@Composable
fun PurchaseFormScreen(
    uiState: PurchaseFormUiState,
    onBack: () -> Unit,
    onFieldChange: (PurchaseFormField, String) -> Unit,
    onMetalChange: (MetalType) -> Unit,
    onUnitChange: (WeightUnit) -> Unit,
    onPurityChange: (GoldPurity) -> Unit,
    onRateUnitChange: (WeightUnit) -> Unit,
    onCurrencyChange: (Currency) -> Unit,
    onDateChange: (Long) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onSaveBlockedDismissed: () -> Unit = {},
    onDeleteBlockedDismissed: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag(TestTags.SCREEN_PURCHASE_FORM)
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
                        R.string.purchase_edit_title
                    } else {
                        R.string.purchase_add_title
                    }
                ),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        when {
            uiState.isLoading -> LoadingState(text = stringResource(id = R.string.purchase_loading))

            uiState.notFound -> ErrorState(
                text = stringResource(id = R.string.purchase_not_found),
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
                if (uiState.isEditMode) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(id = R.string.purchase_edit_banner),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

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
                    title = stringResource(id = R.string.purchase_quantity),
                    trailing = { InfoHint(message = stringResource(id = R.string.info_quantity)) }
                ) {
                    AppTextField(
                        value = uiState.quantity,
                        onValueChange = { onFieldChange(PurchaseFormField.QUANTITY, it) },
                        label = stringResource(id = R.string.purchase_quantity),
                        errorText = fieldError(uiState, PurchaseField.QUANTITY),
                        supportingText = stringResource(id = R.string.info_quantity),
                        modifier = Modifier.testTag(TestTags.FIELD_QUANTITY)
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
                                    onFieldChange(PurchaseFormField.CUSTOM_PURITY, it)
                                },
                                label = stringResource(id = R.string.purchase_custom_purity),
                                errorText = fieldError(uiState, PurchaseField.PURITY)
                            )
                        }
                    }
                }

                FormSection(
                    title = stringResource(id = R.string.purchase_rate),
                    trailing = { InfoHint(message = stringResource(id = R.string.info_purchase_rate)) }
                ) {
                    AppTextField(
                        value = uiState.rate,
                        onValueChange = { onFieldChange(PurchaseFormField.RATE, it) },
                        label = stringResource(id = R.string.purchase_rate),
                        errorText = fieldError(uiState, PurchaseField.RATE),
                        supportingText = stringResource(id = R.string.info_purchase_rate),
                        modifier = Modifier.testTag(TestTags.FIELD_RATE)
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

                FormSection(title = stringResource(id = R.string.purchase_date)) {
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
                                text = DateUtils.formatDay(uiState.purchaseDateEpochDay),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                    uiState.errors[PurchaseField.DATE]?.let {
                        Text(
                            text = errorMessage(it),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }

                FormSection(
                    title = stringResource(id = R.string.purchase_fees),
                    trailing = { InfoHint(message = stringResource(id = R.string.info_total_cost)) }
                ) {
                    AppTextField(
                        value = uiState.fees,
                        onValueChange = { onFieldChange(PurchaseFormField.FEES, it) },
                        label = stringResource(id = R.string.purchase_fees),
                        errorText = fieldError(uiState, PurchaseField.FEES),
                        supportingText = stringResource(id = R.string.info_total_cost)
                    )
                }

                FormSection(title = stringResource(id = R.string.purchase_notes)) {
                    AppTextField(
                        value = uiState.notes,
                        onValueChange = { onFieldChange(PurchaseFormField.NOTES, it) },
                        label = stringResource(id = R.string.purchase_notes),
                        errorText = fieldError(uiState, PurchaseField.NOTES),
                        keyboardType = KeyboardType.Text,
                        singleLine = false,
                        minLines = 3
                    )
                }

                uiState.draft?.let { draft ->
                    PurchasePreview(purchase = draft)
                }

                if (uiState.saveError) {
                    Text(
                        text = stringResource(id = R.string.purchase_save_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Button(
                    onClick = onSave,
                    enabled = !uiState.isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(TestTags.ACTION_SAVE_PURCHASE)
                ) {
                    if (uiState.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text(
                            text = stringResource(
                                id = if (uiState.isEditMode) {
                                    R.string.purchase_save_changes
                                } else {
                                    R.string.action_save
                                }
                            )
                        )
                    }
                }

                if (uiState.isEditMode) {
                    TextButton(
                        onClick = { showDeleteConfirm = true },
                        enabled = !uiState.isSaving,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(id = R.string.purchase_detail_delete),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showDatePicker) {
        PurchaseDatePicker(
            initialEpochDay = uiState.purchaseDateEpochDay,
            onDismiss = { showDatePicker = false },
            onDateSelected = {
                onDateChange(it)
                showDatePicker = false
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(text = stringResource(id = R.string.transaction_delete_title)) },
            text = { Text(text = stringResource(id = R.string.transaction_delete_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    }
                ) {
                    Text(text = stringResource(id = R.string.action_delete_purchase))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            }
        )
    }

    if (uiState.deleteBlocked) {
        AlertDialog(
            onDismissRequest = onDeleteBlockedDismissed,
            title = { Text(text = stringResource(id = R.string.purchase_delete_blocked_title)) },
            text = { Text(text = stringResource(id = R.string.purchase_delete_blocked_body)) },
            confirmButton = {
                TextButton(onClick = onDeleteBlockedDismissed) {
                    Text(text = stringResource(id = R.string.action_got_it))
                }
            }
        )
    }

    if (uiState.saveBlocked) {
        AlertDialog(
            onDismissRequest = onSaveBlockedDismissed,
            title = { Text(text = stringResource(id = R.string.purchase_edit_blocked_title)) },
            text = { Text(text = stringResource(id = R.string.purchase_edit_blocked_body)) },
            confirmButton = {
                TextButton(onClick = onSaveBlockedDismissed) {
                    Text(text = stringResource(id = R.string.action_got_it))
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PurchaseDatePicker(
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
private fun PurchasePreview(purchase: Purchase) {
    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(id = R.string.purchase_total_cost),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = PriceFormatter.formatAmount(
                value = purchase.totalCost,
                currencyCode = purchase.currency.code
            ),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = PriceFormatter.formatGrams(purchase.quantityGrams, 3),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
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
private fun fieldError(state: PurchaseFormUiState, field: PurchaseField): String? {
    val error = state.errors[field] ?: return null
    return errorMessage(error)
}

@Composable
private fun errorMessage(error: PurchaseError): String = when (error) {
    PurchaseError.REQUIRED -> stringResource(id = R.string.form_error_required)
    PurchaseError.NOT_A_NUMBER -> stringResource(id = R.string.form_error_number)
    PurchaseError.MUST_BE_POSITIVE -> stringResource(id = R.string.form_error_positive)
    PurchaseError.MUST_BE_ZERO_OR_MORE -> stringResource(id = R.string.form_error_negative)
    PurchaseError.OUT_OF_RANGE -> stringResource(id = R.string.form_error_purity)
    PurchaseError.IN_FUTURE -> stringResource(id = R.string.form_error_future_date)
    PurchaseError.TOO_LONG -> stringResource(id = R.string.form_error_notes)
}
