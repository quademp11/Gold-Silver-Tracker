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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.quademp11.goldsilvertracker.ui.components.EmptyStateCard
import com.quademp11.goldsilvertracker.ui.components.ErrorState
import com.quademp11.goldsilvertracker.ui.components.LoadingState
import com.quademp11.goldsilvertracker.ui.format.DateUtils
import com.quademp11.goldsilvertracker.ui.format.PriceFormatter
import com.quademp11.goldsilvertracker.ui.theme.AppThemeColors
import com.quademp11.goldsilvertracker.ui.theme.TestTags

@Composable
fun TransactionsRoute(
    onAddPurchase: () -> Unit,
    onEditPurchase: (Long) -> Unit
) {
    val container = rememberAppContainer()
    val viewModel: TransactionsViewModel =
        viewModel(factory = TransactionsViewModel.factory(container))
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    TransactionsScreen(
        uiState = uiState,
        onAddPurchase = onAddPurchase,
        onEditPurchase = onEditPurchase,
        onDelete = viewModel::onDelete,
        onDeleteErrorShown = viewModel::onDeleteErrorShown
    )
}

@Composable
fun TransactionsScreen(
    uiState: TransactionsUiState,
    onAddPurchase: () -> Unit,
    onEditPurchase: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onDeleteErrorShown: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDelete by remember { mutableStateOf<Purchase?>(null) }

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
                    text = if (uiState.purchases.isEmpty()) {
                        stringResource(id = R.string.transactions_subtitle)
                    } else {
                        stringResource(id = R.string.holdings_count, uiState.purchases.size)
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

                uiState.purchases.isEmpty() -> Box(
                    modifier = Modifier.padding(horizontal = 18.dp)
                ) {
                    EmptyStateCard(
                        title = stringResource(id = R.string.transactions_empty_title),
                        message = stringResource(id = R.string.transactions_empty_body),
                        actionLabel = stringResource(id = R.string.transactions_empty_action),
                        onAction = onAddPurchase
                    )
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
                    items(items = uiState.purchases, key = { it.id }) { purchase ->
                        PurchaseRow(
                            purchase = purchase,
                            onClick = { onEditPurchase(purchase.id) },
                            onDelete = { pendingDelete = purchase }
                        )
                    }
                }
            }
        }

        if (!uiState.isLoading && !uiState.hasError) {
            FloatingActionButton(
                onClick = onAddPurchase,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp)
                    .testTag(TestTags.ACTION_ADD_PURCHASE),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(id = R.string.transactions_add)
                )
            }
        }
    }

    pendingDelete?.let { purchase ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(text = stringResource(id = R.string.transaction_delete_title)) },
            text = { Text(text = stringResource(id = R.string.transaction_delete_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(purchase.id)
                        pendingDelete = null
                    }
                ) {
                    Text(text = stringResource(id = R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            }
        )
    }

    if (uiState.deleteFailed) {
        AlertDialog(
            onDismissRequest = onDeleteErrorShown,
            title = { Text(text = stringResource(id = R.string.transactions_load_error)) },
            confirmButton = {
                TextButton(onClick = onDeleteErrorShown) {
                    Text(text = stringResource(id = R.string.action_retry))
                }
            }
        )
    }
}

@Composable
private fun PurchaseRow(
    purchase: Purchase,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = AppThemeColors
    val isGold = purchase.metal == MetalType.GOLD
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
                    text = purchaseSummaryLine(purchase),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = DateUtils.formatDay(purchase.purchaseDateEpochDay),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (purchase.notes.isNotBlank()) {
                    Text(
                        text = purchase.notes,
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
                    text = PriceFormatter.formatAmount(
                        value = purchase.totalCost,
                        currencyCode = purchase.currency.code
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = stringResource(id = R.string.transaction_delete),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun purchaseSummaryLine(purchase: Purchase): String {
    val unitLabel = when (purchase.unit) {
        WeightUnit.GRAM -> stringResource(id = R.string.unit_gram_short)
        WeightUnit.TOLA -> stringResource(id = R.string.unit_tola_short)
        WeightUnit.TROY_OUNCE -> stringResource(id = R.string.unit_troy_ounce_short)
    }
    val weight = PriceFormatter.formatWeight(purchase.quantity, unitLabel)
    val metalName = stringResource(
        id = if (purchase.metal == MetalType.GOLD) R.string.metal_gold else R.string.metal_silver
    )
    val purity = when {
        purchase.metal != MetalType.GOLD -> null
        purchase.purity == GoldPurity.CUSTOM ->
            purchase.customPurityPercent?.let { "${trimNumber(it)}%" }

        purchase.purity?.karat != null -> "${purchase.purity.karat}K"
        else -> null
    }
    return if (purity == null) "$weight $metalName" else "$weight $metalName \u00b7 $purity"
}

private fun trimNumber(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
