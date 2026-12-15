package com.quademp11.goldsilvertracker.ui.analytics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.quademp11.goldsilvertracker.rememberAppContainer
import com.quademp11.goldsilvertracker.domain.TimeRange

@Composable
fun AnalyticsRoute() {
    val container = rememberAppContainer()
    val viewModel: AnalyticsViewModel = viewModel(factory = AnalyticsViewModel.factory(container))
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AnalyticsScreen(state = state, onRange = viewModel::setTimeRange)
}

@Composable
fun AnalyticsScreen(
    state: AnalyticsUiState,
    onRange: (TimeRange) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(text = "Analytics", style = MaterialTheme.typography.headlineMedium)
        if (state.isLoading) {
            Text(text = "Loading…")
            return
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TimeRange.values().forEach { r ->
                FilterChip(
                    selected = state.timeRange == r,
                    onClick = { onRange(r) },
                    label = { Text(r.name) }
                )
            }
        }
        state.goldPkr?.let { m ->
            Text(text = "Gold (${m.currency})", style = MaterialTheme.typography.titleMedium)
            Text(text = "Purchased: ${"%.2f".format(m.totalPurchasedGrams)} g")
            Text(text = "Sold: ${"%.2f".format(m.totalSoldGrams)} g")
            Text(text = "Remaining: ${"%.2f".format(m.remainingGrams)} g")
            Text(text = "Avg cost: ${m.averagePurchaseCost?.let { "%.2f".format(it) } ?: "—"}")
            Text(text = "Market value: ${m.currentMarketValue?.let { "%.2f".format(it) } ?: "—"}")
            Text(text = "Realized P/L: ${"%.2f".format(m.realizedProfitLoss)}")
            Text(text = "Unrealized P/L: ${m.unrealizedProfitLoss?.let { "%.2f".format(it) } ?: "—"}")
            Text(text = "Return: ${m.returnPercent?.let { "%.2f".format(it) + "%" } ?: "—"}")
        }
        state.silverPkr?.let { m ->
            Text(text = "Silver (${m.currency})", style = MaterialTheme.typography.titleMedium)
            Text(text = "Purchased: ${"%.2f".format(m.totalPurchasedGrams)} g")
            Text(text = "Sold: ${"%.2f".format(m.totalSoldGrams)} g")
            Text(text = "Remaining: ${"%.2f".format(m.remainingGrams)} g")
            Text(text = "Avg cost: ${m.averagePurchaseCost?.let { "%.2f".format(it) } ?: "—"}")
            Text(text = "Market value: ${m.currentMarketValue?.let { "%.2f".format(it) } ?: "—"}")
            Text(text = "Realized P/L: ${"%.2f".format(m.realizedProfitLoss)}")
            Text(text = "Unrealized P/L: ${m.unrealizedProfitLoss?.let { "%.2f".format(it) } ?: "—"}")
            Text(text = "Return: ${m.returnPercent?.let { "%.2f".format(it) + "%" } ?: "—"}")
        }
        Text(text = "Allocation", style = MaterialTheme.typography.titleMedium)
        Text(text = "Gold: ${"%.2f".format(state.allocationGold)} g  Silver: ${"%.2f".format(state.allocationSilver)} g")
        if (state.purity.isNotEmpty()) {
            Text(text = "Gold purity breakdown", style = MaterialTheme.typography.titleMedium)
            state.purity.forEach { p -> Text(text = "${p.purity}: ${"%.2f".format(p.grams)} g") }
        }
        if (state.monthly.isNotEmpty()) {
            Text(text = "Monthly totals", style = MaterialTheme.typography.titleMedium)
            state.monthly.forEach { b ->
                Text(text = "${b.yearMonth}: buy ${"%.0f".format(b.purchaseTotal)} sell ${"%.0f".format(b.saleTotal)} (${b.transactionCount})")
            }
            Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
                val max = state.monthly.maxOfOrNull { maxOf(it.purchaseTotal, it.saleTotal) } ?: 1.0
                val barWidth = size.width / (state.monthly.size * 2 + 1)
                state.monthly.forEachIndexed { i, b ->
                    val x = i * 2 * barWidth + barWidth
                    val buyH = (b.purchaseTotal / max * size.height).toFloat()
                    val sellH = (b.saleTotal / max * size.height).toFloat()
                    drawLine(Color(0xFF4CAF50), Offset(x, size.height), Offset(x, size.height - buyH), strokeWidth = barWidth)
                    drawLine(Color(0xFFF44336), Offset(x + barWidth, size.height), Offset(x + barWidth, size.height - sellH), strokeWidth = barWidth)
                }
            }
        } else {
            Text(text = "No transaction data yet.")
        }
    }
}