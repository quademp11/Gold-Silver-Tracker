package com.quademp11.goldsilvertracker.ui.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import android.widget.Toast
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.quademp11.goldsilvertracker.R
import com.quademp11.goldsilvertracker.data.model.GoldPurity
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.data.model.Purchase
import com.quademp11.goldsilvertracker.data.model.Sale
import com.quademp11.goldsilvertracker.data.model.WeightUnit
import com.quademp11.goldsilvertracker.rememberAppContainer
import com.quademp11.goldsilvertracker.ui.components.AppCard
import com.quademp11.goldsilvertracker.ui.components.EmptyStateCard
import com.quademp11.goldsilvertracker.ui.components.ErrorState
import com.quademp11.goldsilvertracker.ui.components.LoadingState
import com.quademp11.goldsilvertracker.ui.components.SegmentedPills
import com.quademp11.goldsilvertracker.ui.format.DateUtils
import com.quademp11.goldsilvertracker.ui.format.PriceFormatter
import com.quademp11.goldsilvertracker.ui.theme.AppThemeColors
import com.quademp11.goldsilvertracker.ui.theme.TestTags

@Composable
fun TransactionsRoute(
    onAddPurchase: () -> Unit,
    onOpenPurchase: (Long) -> Unit,
    onEditPurchase: (Long) -> Unit,
    onAddSale: () -> Unit,
    onEditSale: (Long) -> Unit
) {
    val container = rememberAppContainer()
    val viewModel: TransactionsViewModel =
        viewModel(factory = TransactionsViewModel.factory(container))
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val deletedMessage = stringResource(id = R.string.purchase_deleted)

    LaunchedEffect(uiState.deleteSucceeded) {
        if (uiState.deleteSucceeded) {
            Toast.makeText(context, deletedMessage, Toast.LENGTH_SHORT).show()
            viewModel.onDeleteSuccessShown()
        }
    }

    TransactionsScreen(
        uiState = uiState,
        onTabChange = viewModel::onTabChange,
        onAddPurchase = onAddPurchase,
        onOpenPurchase = onOpenPurchase,
        onEditPurchase = onEditPurchase,
        onAddSale = onAddSale,
        onEditSale = onEditSale,
        onDeletePurchase = viewModel::onDeletePurchase,
        onDeleteSale = viewModel::onDeleteSale,
        onDeleteErrorShown = viewModel::onDeleteErrorShown,
        onDeleteBlockedShown = viewModel::onDeleteBlockedShown
    )
}

@Composable
fun TransactionsScreen(
    uiState: TransactionsUiState,
    onTabChange: (TransactionsTab) -> Unit,
    onAddPurchase: () -> Unit,
    onOpenPurchase: (Long) -> Unit,
    onEditPurchase: (Long) -> Unit,
    onAddSale: () -> Unit,
    onEditSale: (Long) -> Unit,
    onDeletePurchase: (Long) -> Unit,
    onDeleteSale: (Long) -> Unit,
    onDeleteErrorShown: () -> Unit,
    onDeleteBlockedShown: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var pendingPurchaseDelete by remember { mutableStateOf<Purchase?>(null) }
    var pendingSaleDelete by remember { mutableStateOf<Sale?>(null) }
    val showPurchases = uiState.tab == TransactionsTab.PURCHASES

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag(TestTags.SCREEN_TRANSACTIONS),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 880.dp)
                .fillMaxSize()
        ) {
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 20.dp)) {
                Text(
                    text = stringResource(id = R.string.transactions_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(id = R.string.transactions_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                SegmentedPills(
                    options = TransactionsTab.entries,
                    selected = uiState.tab,
                    optionLabel = {
                        stringResource(
                            id = if (it == TransactionsTab.PURCHASES) {
                                R.string.transactions_tab_purchases
                            } else {
                                R.string.transactions_tab_sales
                            }
                        )
                    },
                    onSelect = onTabChange,
                    modifier = Modifier.testTag(TestTags.TRANSACTION_TABS)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = if (showPurchases) {
                        stringResource(id = R.string.holdings_count, uiState.purchases.size)
                    } else {
                        stringResource(id = R.string.sales_count, uiState.sales.size)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            when {
                uiState.isLoading -> LoadingState(
                    text = stringResource(id = R.string.transactions_loading)
                )

                uiState.hasError -> ErrorState(
                    text = stringResource(id = R.string.transactions_load_error),
                    retryLabel = stringResource(id = R.string.action_retry),
                    onRetry = {}
                )

                showPurchases && uiState.purchases.isEmpty() -> Box(
                    modifier = Modifier.padding(horizontal = 18.dp)
                ) {
                    EmptyStateCard(
                        title = stringResource(id = R.string.transactions_empty_title),
                        message = stringResource(id = R.string.transactions_empty_body),
                        actionLabel = stringResource(id = R.string.transactions_empty_action),
                        onAction = onAddPurchase
                    )
                }

                !showPurchases && uiState.sales.isEmpty() -> Box(
                    modifier = Modifier.padding(horizontal = 18.dp)
                ) {
                    EmptyStateCard(
                        title = stringResource(id = R.string.sales_empty_title),
                        message = stringResource(id = R.string.sales_empty_body),
                        actionLabel = stringResource(id = R.string.sales_empty_action),
                        onAction = onAddSale
                    )
                }

                showPurchases -> LazyColumn(
                    contentPadding = PaddingValues(
                        start = 18.dp,
                        end = 18.dp,
                        top = 4.dp,
                        bottom = 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(items = uiState.purchases, key = { it.id }) { purchase ->
                        PurchaseRow(
                            purchase = purchase,
                            onClick = { onOpenPurchase(purchase.id) },
                            onEdit = { onEditPurchase(purchase.id) },
                            onDelete = { pendingPurchaseDelete = purchase }
                        )
                    }
                }

                else -> LazyColumn(
                    contentPadding = PaddingValues(
                        start = 18.dp,
                        end = 18.dp,
                        top = 4.dp,
                        bottom = 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(items = uiState.sales, key = { it.id }) { sale ->
                        SaleRow(
                            sale = sale,
                            onClick = { onEditSale(sale.id) },
                            onDelete = { pendingSaleDelete = sale }
                        )
                    }
                }
            }
        }

        if (!uiState.isLoading && !uiState.hasError) {
            FloatingActionButton(
                onClick = if (showPurchases) onAddPurchase else onAddSale,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp)
                    .testTag(TestTags.ACTION_ADD_TRANSACTION),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(
                        id = if (showPurchases) {
                            R.string.transactions_add
                        } else {
                            R.string.transactions_add_sale
                        }
                    )
                )
            }
        }
    }

    pendingPurchaseDelete?.let { purchase ->
        AlertDialog(
            onDismissRequest = { pendingPurchaseDelete = null },
            title = { Text(text = stringResource(id = R.string.transaction_delete_title)) },
            text = { Text(text = stringResource(id = R.string.transaction_delete_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeletePurchase(purchase.id)
                        pendingPurchaseDelete = null
                    }
                ) {
                    Text(text = stringResource(id = R.string.action_delete_purchase))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingPurchaseDelete = null }) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            }
        )
    }

    pendingSaleDelete?.let { sale ->
        AlertDialog(
            onDismissRequest = { pendingSaleDelete = null },
            title = { Text(text = stringResource(id = R.string.sale_delete_title)) },
            text = { Text(text = stringResource(id = R.string.sale_delete_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteSale(sale.id)
                        pendingSaleDelete = null
                    }
                ) {
                    Text(text = stringResource(id = R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingSaleDelete = null }) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            }
        )
    }

    if (uiState.deleteFailed) {
        AlertDialog(
            onDismissRequest = onDeleteErrorShown,
            title = { Text(text = stringResource(id = R.string.purchase_delete_error)) },
            confirmButton = {
                TextButton(onClick = onDeleteErrorShown) {
                    Text(text = stringResource(id = R.string.action_got_it))
                }
            }
        )
    }

    if (uiState.deleteBlocked) {
        AlertDialog(
            onDismissRequest = onDeleteBlockedShown,
            title = { Text(text = stringResource(id = R.string.purchase_delete_blocked_title)) },
            text = { Text(text = stringResource(id = R.string.purchase_delete_blocked_body)) },
            confirmButton = {
                TextButton(onClick = onDeleteBlockedShown) {
                    Text(text = stringResource(id = R.string.action_got_it))
                }
            }
        )
    }
}

@Composable
private fun PurchaseRow(
    purchase: Purchase,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isGold = purchase.metal == MetalType.GOLD
    val purity = purityLabel(purchase.metal, purchase.purity, purchase.customPurityPercent)
    val summary = weightSummary(purchase.quantity, purchase.unit, purchase.metal, purity)

    TransactionRow(
        isGold = isGold,
        summary = summary,
        dateEpochDay = purchase.purchaseDateEpochDay,
        notes = purchase.notes,
        amount = PriceFormatter.formatAmount(purchase.totalCost, purchase.currency.code),
        editLabel = stringResource(id = R.string.transaction_edit),
        deleteLabel = stringResource(id = R.string.transaction_delete),
        onClick = onClick,
        onEdit = onEdit,
        onDelete = onDelete
    )
}

@Composable
private fun SaleRow(
    sale: Sale,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val isGold = sale.metal == MetalType.GOLD
    val purity = purityLabel(sale.metal, sale.purity, sale.customPurityPercent)
    val summary = weightSummary(sale.quantity, sale.unit, sale.metal, purity)

    TransactionRow(
        isGold = isGold,
        summary = summary,
        dateEpochDay = sale.saleDateEpochDay,
        notes = sale.notes,
        amount = PriceFormatter.formatAmount(sale.netAmount, sale.currency.code),
        deleteLabel = stringResource(id = R.string.sale_delete),
        onClick = onClick,
        onDelete = onDelete
    )
}

@Composable
private fun TransactionRow(
    isGold: Boolean,
    summary: String,
    dateEpochDay: Long,
    notes: String,
    amount: String,
    deleteLabel: String,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    editLabel: String? = null,
    onEdit: (() -> Unit)? = null
) {
    val colors = AppThemeColors
    val accent = if (isGold) colors.gold else colors.silver
    val soft = if (isGold) colors.goldSoft else colors.silverSoft

    AppCard(
        modifier = Modifier.clickable(onClick = onClick),
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(soft),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isGold) "Au" else "Ag",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = summary,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = DateUtils.formatDay(dateEpochDay),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (notes.isNotBlank()) {
                    Text(
                        text = notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = amount,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row {
                    if (onEdit != null) {
                        IconButton(onClick = onEdit) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = editLabel,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = deleteLabel,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun weightSummary(
    quantity: Double,
    unit: WeightUnit,
    metal: MetalType,
    purity: String?
): String {
    val unitLabel = when (unit) {
        WeightUnit.GRAM -> stringResource(id = R.string.unit_gram_short)
        WeightUnit.TOLA -> stringResource(id = R.string.unit_tola_short)
        WeightUnit.TROY_OUNCE -> stringResource(id = R.string.unit_troy_ounce_short)
    }
    val weight = PriceFormatter.formatWeight(quantity, unitLabel)
    val metalName = stringResource(
        id = if (metal == MetalType.GOLD) R.string.metal_gold else R.string.metal_silver
    )
    return if (purity == null) "$weight $metalName" else "$weight $metalName \u00b7 $purity"
}

@Composable
private fun purityLabel(
    metal: MetalType,
    purity: GoldPurity?,
    customPercent: Double?
): String? = when {
    metal != MetalType.GOLD -> null
    purity == GoldPurity.CUSTOM -> customPercent?.let { "${trimNumber(it)}%" }
    purity?.karat != null -> "${purity.karat}K"
    else -> null
}

private fun trimNumber(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
