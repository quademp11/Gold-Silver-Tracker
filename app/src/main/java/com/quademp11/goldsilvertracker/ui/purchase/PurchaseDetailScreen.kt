package com.quademp11.goldsilvertracker.ui.purchase

import android.widget.Toast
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.quademp11.goldsilvertracker.R
import com.quademp11.goldsilvertracker.data.model.GoldPurity
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.data.model.Purchase
import com.quademp11.goldsilvertracker.data.model.WeightUnit
import com.quademp11.goldsilvertracker.rememberAppContainer
import com.quademp11.goldsilvertracker.ui.components.AppCard
import com.quademp11.goldsilvertracker.ui.components.ErrorState
import com.quademp11.goldsilvertracker.ui.components.LoadingState
import com.quademp11.goldsilvertracker.ui.components.ValueRow
import com.quademp11.goldsilvertracker.ui.format.DateUtils
import com.quademp11.goldsilvertracker.ui.format.PriceFormatter
import com.quademp11.goldsilvertracker.ui.theme.TestTags

@Composable
fun PurchaseDetailRoute(
    purchaseId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onDeleted: () -> Unit
) {
    val container = rememberAppContainer()
    val viewModel: PurchaseDetailViewModel = viewModel(
        key = "purchase-detail-$purchaseId",
        factory = PurchaseDetailViewModel.factory(container, purchaseId)
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val deletedMessage = stringResource(id = R.string.purchase_deleted)

    LaunchedEffect(uiState.isDeleted) {
        if (uiState.isDeleted) {
            Toast.makeText(context, deletedMessage, Toast.LENGTH_SHORT).show()
            onDeleted()
        }
    }

    PurchaseDetailScreen(
        uiState = uiState,
        onBack = onBack,
        onEdit = { onEdit(purchaseId) },
        onDelete = viewModel::delete,
        onDeleteBlockedDismissed = viewModel::onDeleteBlockedDismissed,
        onDeleteFailedDismissed = viewModel::onDeleteFailedDismissed
    )
}

@Composable
fun PurchaseDetailScreen(
    uiState: PurchaseDetailUiState,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDeleteBlockedDismissed: () -> Unit = {},
    onDeleteFailedDismissed: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag(TestTags.SCREEN_PURCHASE_DETAIL)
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
                text = stringResource(id = R.string.purchase_detail_title),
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

            else -> uiState.purchase?.let { purchase ->
                Column(
                    modifier = Modifier
                        .widthIn(max = 880.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    PurchaseDetailHeader(purchase = purchase)
                    PurchaseDetailCard(purchase = purchase)

                    Button(
                        onClick = onEdit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(TestTags.ACTION_EDIT_PURCHASE)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(id = R.string.purchase_detail_edit))
                    }

                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        enabled = !uiState.isDeleting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(TestTags.ACTION_DELETE_PURCHASE)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(id = R.string.purchase_detail_delete),
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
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

    if (uiState.deleteFailed) {
        AlertDialog(
            onDismissRequest = onDeleteFailedDismissed,
            title = { Text(text = stringResource(id = R.string.purchase_delete_error)) },
            confirmButton = {
                TextButton(onClick = onDeleteFailedDismissed) {
                    Text(text = stringResource(id = R.string.action_got_it))
                }
            }
        )
    }
}

@Composable
private fun PurchaseDetailHeader(purchase: Purchase) {
    val isGold = purchase.metal == MetalType.GOLD
    val metalName = stringResource(
        id = if (isGold) R.string.metal_gold else R.string.metal_silver
    )

    AppCard {
        Text(
            text = metalName,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(id = R.string.purchase_detail_total_amount),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = PriceFormatter.formatAmount(purchase.totalCost, purchase.currency.code),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun PurchaseDetailCard(purchase: Purchase) {
    val metalName = stringResource(
        id = if (purchase.metal == MetalType.GOLD) R.string.metal_gold else R.string.metal_silver
    )
    val unitLabel = weightUnitLabel(purchase.unit)
    val rateUnitLabel = weightUnitLabel(purchase.rateUnit)

    AppCard {
        ValueRow(
            label = stringResource(id = R.string.purchase_metal),
            value = metalName
        )
        Spacer(modifier = Modifier.height(6.dp))
        ValueRow(
            label = stringResource(id = R.string.purchase_detail_quantity_unit),
            value = PriceFormatter.formatWeight(purchase.quantity, unitLabel)
        )
        if (purchase.metal == MetalType.GOLD) {
            Spacer(modifier = Modifier.height(6.dp))
            ValueRow(
                label = stringResource(id = R.string.purchase_purity),
                value = purityLabel(purchase.purity, purchase.customPurityPercent)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        ValueRow(
            label = stringResource(id = R.string.purchase_detail_rate),
            value = "${PriceFormatter.formatAmount(purchase.rate, purchase.currency.code)} / $rateUnitLabel"
        )
        Spacer(modifier = Modifier.height(6.dp))
        ValueRow(
            label = stringResource(id = R.string.purchase_currency),
            value = purchase.currency.code
        )
        Spacer(modifier = Modifier.height(6.dp))
        ValueRow(
            label = stringResource(id = R.string.purchase_date),
            value = DateUtils.formatDay(purchase.purchaseDateEpochDay)
        )
        Spacer(modifier = Modifier.height(6.dp))
        ValueRow(
            label = stringResource(id = R.string.purchase_fees),
            value = PriceFormatter.formatAmount(purchase.fees, purchase.currency.code)
        )
        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(12.dp))
        ValueRow(
            label = stringResource(id = R.string.purchase_detail_total_amount),
            value = PriceFormatter.formatAmount(purchase.totalCost, purchase.currency.code)
        )
        if (purchase.notes.isNotBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(id = R.string.purchase_notes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = purchase.notes,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun weightUnitLabel(unit: WeightUnit): String = when (unit) {
    WeightUnit.GRAM -> stringResource(id = R.string.unit_gram)
    WeightUnit.TOLA -> stringResource(id = R.string.unit_tola)
    WeightUnit.TROY_OUNCE -> stringResource(id = R.string.unit_troy_ounce)
}

@Composable
private fun purityLabel(purity: GoldPurity?, customPercent: Double?): String = when {
    purity == GoldPurity.CUSTOM && customPercent != null -> "${trimNumber(customPercent)}%"
    purity?.karat != null -> "${purity.karat}K"
    else -> stringResource(id = R.string.purity_custom)
}

private fun trimNumber(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
