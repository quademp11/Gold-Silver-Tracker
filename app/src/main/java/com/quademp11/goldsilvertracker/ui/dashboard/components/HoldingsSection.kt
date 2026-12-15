package com.quademp11.goldsilvertracker.ui.dashboard.components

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quademp11.goldsilvertracker.R
import com.quademp11.goldsilvertracker.data.model.PortfolioSummary
import com.quademp11.goldsilvertracker.domain.UnitConverter
import com.quademp11.goldsilvertracker.ui.components.AppCard
import com.quademp11.goldsilvertracker.ui.components.SkeletonBlock
import com.quademp11.goldsilvertracker.ui.format.PriceFormatter
import com.quademp11.goldsilvertracker.ui.theme.AppThemeColors
import com.quademp11.goldsilvertracker.ui.theme.TestTags

/** Shows gold and silver holdings read from the saved purchases. */
@Composable
fun HoldingsSection(
    summary: PortfolioSummary?,
    isLoading: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = AppThemeColors
    AppCard(modifier = modifier.testTag(TestTags.HOLDINGS_CARD)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(id = R.string.holdings_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (summary == null || summary.purchaseCount == 0) {
                    stringResource(id = R.string.holdings_none)
                } else {
                    stringResource(id = R.string.holdings_count, summary.purchaseCount)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        if (isLoading) {
            SkeletonBlock(modifier = Modifier.fillMaxWidth(0.7f), height = 20)
            Spacer(modifier = Modifier.height(8.dp))
            SkeletonBlock(modifier = Modifier.fillMaxWidth(0.5f), height = 20)
        } else {
            Row(modifier = Modifier.fillMaxWidth()) {
                HoldingMetric(
                    label = stringResource(id = R.string.metal_gold),
                    grams = summary?.goldGrams,
                    accent = colors.gold,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(44.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
                HoldingMetric(
                    label = stringResource(id = R.string.metal_silver),
                    grams = summary?.silverGrams,
                    accent = colors.silver,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = when {
                summary == null || summary.purchaseCount == 0 ->
                    stringResource(id = R.string.holdings_empty_note)

                summary.saleCount > 0 -> stringResource(id = R.string.holdings_note_sales)
                else -> stringResource(id = R.string.holdings_note)
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun HoldingMetric(
    label: String,
    grams: Double?,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = accent,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = PriceFormatter.formatGrams(grams, 3),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = PriceFormatter.formatWeight(
                value = grams?.let { UnitConverter.tolaFromGrams(it) },
                unitLabel = stringResource(id = R.string.holdings_in_tola),
                decimals = 3
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
