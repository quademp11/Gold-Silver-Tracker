package com.quademp11.goldsilvertracker.ui.portfolio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.quademp11.goldsilvertracker.R
import com.quademp11.goldsilvertracker.data.model.Currency
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.data.model.PortfolioSummary
import com.quademp11.goldsilvertracker.domain.UnitConverter
import com.quademp11.goldsilvertracker.rememberAppContainer
import com.quademp11.goldsilvertracker.ui.components.AppCard
import com.quademp11.goldsilvertracker.ui.components.EmptyStateCard
import com.quademp11.goldsilvertracker.ui.components.ErrorState
import com.quademp11.goldsilvertracker.ui.components.LoadingState
import com.quademp11.goldsilvertracker.ui.components.ValueRow
import com.quademp11.goldsilvertracker.ui.format.PriceFormatter
import com.quademp11.goldsilvertracker.ui.theme.AppThemeColors
import com.quademp11.goldsilvertracker.ui.theme.TestTags

@Composable
fun PortfolioRoute(onAddPurchase: () -> Unit) {
    val container = rememberAppContainer()
    val viewModel: PortfolioViewModel = viewModel(factory = PortfolioViewModel.factory(container))
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    PortfolioScreen(
        uiState = uiState,
        onAddPurchase = onAddPurchase,
        onRetry = viewModel::onRetry
    )
}

@Composable
fun PortfolioScreen(
    uiState: PortfolioUiState,
    onAddPurchase: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag(TestTags.SCREEN_PORTFOLIO),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 880.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 20.dp)
        ) {
            Text(
                text = stringResource(id = R.string.portfolio_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(id = R.string.portfolio_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(20.dp))

            when {
                uiState.isLoading -> LoadingState(text = stringResource(id = R.string.portfolio_loading))

                uiState.hasError -> ErrorState(
                    text = stringResource(id = R.string.portfolio_load_error),
                    retryLabel = stringResource(id = R.string.action_retry),
                    onRetry = onRetry
                )

                uiState.summary == null || !uiState.summary.hasHoldings -> EmptyStateCard(
                    title = stringResource(id = R.string.portfolio_empty_title),
                    message = stringResource(id = R.string.portfolio_empty_body),
                    actionLabel = stringResource(id = R.string.portfolio_add_purchase),
                    onAction = onAddPurchase
                )

                else -> {
                    val summary = uiState.summary
                    TotalInvestedCard(
                        summary = summary,
                        financialSummary = uiState.financialSummary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    HoldingsCard(
                        metal = MetalType.GOLD,
                        grams = summary.goldGrams,
                        fineGrams = summary.goldFineGrams,
                        soldGrams = summary.goldSoldGrams,
                        costByCurrency = summary.costByCurrency
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    HoldingsCard(
                        metal = MetalType.SILVER,
                        grams = summary.silverGrams,
                        fineGrams = summary.silverFineGrams,
                        soldGrams = summary.silverSoldGrams,
                        costByCurrency = summary.costByCurrency
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = onAddPurchase,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(TestTags.ACTION_ADD_PURCHASE)
                    ) {
                        Text(text = stringResource(id = R.string.portfolio_add_purchase))
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun TotalInvestedCard(
    summary: PortfolioSummary,
    financialSummary: com.quademp11.goldsilvertracker.domain.PortfolioFinancialSummary?
) {
    AppCard {
        Text(
            text = stringResource(id = R.string.portfolio_total_invested),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = PriceFormatter.formatCostByCurrency(summary.costByCurrency),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(id = R.string.holdings_count, summary.purchaseCount),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(12.dp))
        ValueRow(
            label = stringResource(id = R.string.portfolio_profit_loss),
            value = PriceFormatter.formatCostByCurrency(
                financialSummary?.realizedProfitLossByCurrency?.mapKeys { it.key.code }
                    ?: emptyMap()
            )
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(id = R.string.portfolio_market_value_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun HoldingsCard(
    metal: MetalType,
    grams: Double,
    fineGrams: Double,
    soldGrams: Double,
    costByCurrency: Map<String, Double>
) {
    val colors = AppThemeColors
    val isGold = metal == MetalType.GOLD
    val accent = if (isGold) colors.gold else colors.silver
    val soft = if (isGold) colors.goldSoft else colors.silverSoft
    val title = stringResource(
        id = if (isGold) R.string.metal_gold else R.string.metal_silver
    )

    AppCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(soft),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isGold) "Au" else "Ag",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = PriceFormatter.formatGrams(grams, 3),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(12.dp))

        ValueRow(
            label = stringResource(id = R.string.portfolio_fine_weight),
            value = PriceFormatter.formatGrams(fineGrams, 3)
        )
        Spacer(modifier = Modifier.height(6.dp))
        ValueRow(
            label = stringResource(id = R.string.portfolio_tola_weight),
            value = PriceFormatter.formatWeight(
                value = UnitConverter.tolaFromGrams(grams),
                unitLabel = stringResource(id = R.string.unit_tola_short)
            )
        )
        Spacer(modifier = Modifier.height(6.dp))
        ValueRow(
            label = stringResource(id = R.string.portfolio_troy_weight),
            value = PriceFormatter.formatWeight(
                value = UnitConverter.troyOunceFromGrams(grams),
                unitLabel = stringResource(id = R.string.unit_troy_ounce_short)
            )
        )
        Spacer(modifier = Modifier.height(6.dp))
        if (soldGrams > 0.0) {
            Spacer(modifier = Modifier.height(6.dp))
            ValueRow(
                label = stringResource(id = R.string.holdings_sold_grams),
                value = PriceFormatter.formatGrams(soldGrams, 3)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        ValueRow(
            label = stringResource(id = R.string.portfolio_total_invested),
            value = PriceFormatter.formatCostByCurrency(costByCurrency)
        )
    }
}
