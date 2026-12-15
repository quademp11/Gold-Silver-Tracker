package com.quademp11.goldsilvertracker.ui.dashboard.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quademp11.goldsilvertracker.R
import com.quademp11.goldsilvertracker.ui.components.ChangeBadge
import com.quademp11.goldsilvertracker.ui.components.SkeletonBlock
import com.quademp11.goldsilvertracker.ui.dashboard.PortfolioUiState
import com.quademp11.goldsilvertracker.ui.format.PriceFormatter
import com.quademp11.goldsilvertracker.ui.theme.AppThemeColors
import com.quademp11.goldsilvertracker.ui.theme.TestTags

/**
 * Hero card with portfolio totals. Total invested is a real sum of saved
 * purchases. Current value and profit/loss stay as dashes because no price
 * source is connected.
 */
@Composable
fun PortfolioOverviewCard(
    portfolio: PortfolioUiState,
    currencyCode: String,
    modifier: Modifier = Modifier
) {
    val colors = AppThemeColors
    val summary = portfolio.summary
    val noteRes = when {
        portfolio.hasError -> R.string.portfolio_error
        summary == null || !summary.hasHoldings -> R.string.portfolio_empty_note
        else -> R.string.portfolio_market_value_note
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag(TestTags.PORTFOLIO_CARD)
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(colors.heroGradient))
    ) {
        Column(modifier = Modifier.padding(22.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(id = R.string.portfolio_overview).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 1.4.sp,
                    color = colors.onHeroMuted
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.07f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
                ) {
                    Text(
                        text = currencyCode,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onHero,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = stringResource(id = R.string.portfolio_current_value),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onHeroMuted
            )
            Spacer(modifier = Modifier.height(6.dp))

            if (portfolio.isLoading) {
                SkeletonBlock(modifier = Modifier.fillMaxWidth(0.55f), height = 34)
            } else {
                Text(
                    text = PriceFormatter.PLACEHOLDER,
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.onHero
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ChangeBadge(percent = null, onHero = true)
                Text(
                    text = stringResource(id = R.string.portfolio_profit_loss_percent),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onHeroMuted
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
            Spacer(modifier = Modifier.height(16.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                HeroMetric(
                    label = stringResource(id = R.string.portfolio_total_investment),
                    value = PriceFormatter.formatCostByCurrency(
                        summary?.costByCurrency ?: emptyMap()
                    ),
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(36.dp)
                        .background(Color.White.copy(alpha = 0.10f))
                )
                HeroMetric(
                    label = stringResource(id = R.string.portfolio_profit_loss),
                    value = PriceFormatter.formatCostByCurrency(
                        portfolio.financialSummary?.realizedProfitLossByCurrency
                            ?.mapKeys { it.key.code } ?: emptyMap()
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 18.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(id = noteRes),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onHeroMuted
            )
        }
    }
}

@Composable
private fun HeroMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = AppThemeColors.onHeroMuted
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = AppThemeColors.onHero,
            maxLines = 2
        )
    }
}
