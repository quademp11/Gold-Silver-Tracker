package com.quademp11.goldsilvertracker.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.quademp11.goldsilvertracker.R
import com.quademp11.goldsilvertracker.rememberAppContainer
import com.quademp11.goldsilvertracker.data.model.Market
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.ui.components.InfoHint
import com.quademp11.goldsilvertracker.ui.components.MarketSelector
import com.quademp11.goldsilvertracker.ui.components.SectionHeader
import com.quademp11.goldsilvertracker.ui.dashboard.components.DashboardHeader
import com.quademp11.goldsilvertracker.ui.dashboard.components.HoldingsSection
import com.quademp11.goldsilvertracker.ui.dashboard.components.MetalPriceCard
import com.quademp11.goldsilvertracker.ui.dashboard.components.NetworkStatusCard
import com.quademp11.goldsilvertracker.ui.dashboard.components.PortfolioOverviewCard
import com.quademp11.goldsilvertracker.ui.theme.GoldSilverTrackerTheme
import com.quademp11.goldsilvertracker.ui.theme.TestTags

@Composable
fun DashboardRoute(
    onAddPurchase: () -> Unit = {},
    onAddSale: () -> Unit = {},
    viewModel: DashboardViewModel = viewModel(
        factory = DashboardViewModel.factory(rememberAppContainer())
    )
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    DashboardScreen(
        uiState = uiState,
        onMarketSelected = viewModel::onMarketSelected,
        onRefresh = viewModel::onRefresh,
        onRetry = viewModel::onRetry,
        onAddPurchase = onAddPurchase,
        onAddSale = onAddSale
    )
}

@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onMarketSelected: (Market) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onAddPurchase: () -> Unit = {},
    onAddSale: () -> Unit = {}
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag(TestTags.DASHBOARD_SCREEN)
    ) {
        val isWide = maxWidth >= 600.dp
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .widthIn(max = 880.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        horizontal = if (isWide) 32.dp else 18.dp,
                        vertical = 16.dp
                    )
            ) {
                DashboardHeader(
                    isRefreshing = uiState.isRefreshing,
                    onRefresh = onRefresh
                )

                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onAddPurchase,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(text = stringResource(id = R.string.quick_add_purchase))
                    }
                    OutlinedButton(
                        onClick = onAddSale,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Sell,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(text = stringResource(id = R.string.quick_add_sale))
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                PortfolioOverviewCard(
                    portfolio = uiState.portfolio,
                    currencyCode = uiState.currencyCode
                )

                Spacer(modifier = Modifier.height(14.dp))
                NetworkStatusCard(
                    uiState = uiState,
                    onRefresh = onRefresh
                )

                Spacer(modifier = Modifier.height(18.dp))
                HoldingsSection(
                    summary = uiState.portfolio.summary,
                    isLoading = uiState.portfolio.isLoading
                )

                Spacer(modifier = Modifier.height(24.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    Text(
                        text = stringResource(id = R.string.market_section_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    InfoHint(message = stringResource(id = R.string.info_market_value))
                }
                MarketSelector(
                    selected = uiState.market,
                    onMarketSelected = onMarketSelected
                )
                Text(
                    text = stringResource(
                        id = R.string.market_currency_note,
                        uiState.currencyCode
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp, start = 2.dp)
                )

                Spacer(modifier = Modifier.height(26.dp))
                SectionHeader(
                    title = stringResource(id = R.string.rates_title),
                    subtitle = stringResource(
                        id = when (uiState.ratesStatus) {
                            RatesStatus.LOADING -> R.string.rates_status_loading
                            RatesStatus.LOADED -> R.string.rates_status_loaded
                            RatesStatus.CACHED -> R.string.rates_status_cached
                            RatesStatus.OFFLINE -> R.string.rates_status_offline
                            RatesStatus.UNAVAILABLE -> R.string.rates_status_unavailable
                            RatesStatus.ERROR -> R.string.rates_status_error
                        }
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        MetalPriceCard(
                            metal = MetalType.GOLD,
                            state = uiState.gold,
                            currencyCode = uiState.currencyCode,
                            onRetry = onRetry,
                            modifier = Modifier.weight(1f)
                        )
                        MetalPriceCard(
                            metal = MetalType.SILVER,
                            state = uiState.silver,
                            currencyCode = uiState.currencyCode,
                            onRetry = onRetry,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        MetalPriceCard(
                            metal = MetalType.GOLD,
                            state = uiState.gold,
                            currencyCode = uiState.currencyCode,
                            onRetry = onRetry
                        )
                        MetalPriceCard(
                            metal = MetalType.SILVER,
                            state = uiState.silver,
                            currencyCode = uiState.currencyCode,
                            onRetry = onRetry
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun DashboardScreenPreview() {
    GoldSilverTrackerTheme {
        DashboardScreen(
            uiState = DashboardUiState(
                gold = MetalQuoteUiState.Unavailable,
                silver = MetalQuoteUiState.Unavailable
            ),
            onMarketSelected = {},
            onRefresh = {},
            onRetry = {}
        )
    }
}
