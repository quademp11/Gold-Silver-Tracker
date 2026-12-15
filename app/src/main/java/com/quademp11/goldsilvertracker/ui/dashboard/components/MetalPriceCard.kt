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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quademp11.goldsilvertracker.R
import com.quademp11.goldsilvertracker.data.model.MetalType
import com.quademp11.goldsilvertracker.ui.components.AppCard
import com.quademp11.goldsilvertracker.ui.components.ChangeBadge
import com.quademp11.goldsilvertracker.ui.components.SkeletonBlock
import com.quademp11.goldsilvertracker.ui.components.ValueRow
import com.quademp11.goldsilvertracker.ui.dashboard.MetalQuoteUiState
import com.quademp11.goldsilvertracker.ui.format.PriceFormatter
import com.quademp11.goldsilvertracker.ui.theme.AppThemeColors
import com.quademp11.goldsilvertracker.ui.theme.TestTags

/**
 * Rate card for one metal. It supports loading, unavailable, error and live
 * data states. With no price source the card shows "Rate unavailable".
 */
@Composable
fun MetalPriceCard(
    metal: MetalType,
    state: MetalQuoteUiState,
    currencyCode: String,
    modifier: Modifier = Modifier,
    onRetry: () -> Unit = {}
) {
    val colors = AppThemeColors
    val accent = if (metal == MetalType.GOLD) colors.gold else colors.silver
    val soft = if (metal == MetalType.GOLD) colors.goldSoft else colors.silverSoft
    val quote = (state as? MetalQuoteUiState.Available)?.price
    val symbol = if (metal == MetalType.GOLD) "Au" else "Ag"
    val name = stringResource(
        id = if (metal == MetalType.GOLD) R.string.metal_gold else R.string.metal_silver
    )
    val updatedText = PriceFormatter.formatTimestamp(quote?.lastUpdatedEpochMillis)
        ?: stringResource(id = R.string.rate_not_updated)

    AppCard(
        modifier = modifier.testTag(
            if (metal == MetalType.GOLD) TestTags.GOLD_CARD else TestTags.SILVER_CARD
        )
    ) {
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
                    text = symbol,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = currencyCode,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            ChangeBadge(percent = quote?.dailyChangePercent)
        }

        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = stringResource(id = R.string.rate_per_gram),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))

        when (state) {
            MetalQuoteUiState.Loading -> {
                SkeletonBlock(modifier = Modifier.fillMaxWidth(0.6f), height = 30)
                Spacer(modifier = Modifier.height(4.dp))
                SkeletonBlock(modifier = Modifier.fillMaxWidth(0.35f), height = 12)
            }

            MetalQuoteUiState.Error -> {
                Text(
                    text = stringResource(id = R.string.rate_error),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.error
                )
                TextButton(
                    onClick = onRetry,
                    modifier = Modifier.padding(top = 2.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 0.dp,
                        vertical = 4.dp
                    )
                ) {
                    Text(text = stringResource(id = R.string.action_retry))
                }
            }

            MetalQuoteUiState.Unavailable -> {
                Text(
                    text = stringResource(id = R.string.rate_unavailable),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(id = R.string.rate_unavailable_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            is MetalQuoteUiState.Available -> {
                Text(
                    text = PriceFormatter.formatAmount(
                        value = quote?.pricePerGram,
                        currencyCode = quote?.currencyCode ?: currencyCode
                    ),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(12.dp))

        ValueRow(
            label = stringResource(id = R.string.rate_per_tola),
            value = PriceFormatter.formatAmount(
                value = quote?.pricePerTola,
                currencyCode = quote?.currencyCode ?: currencyCode
            )
        )
        Spacer(modifier = Modifier.height(6.dp))
        ValueRow(
            label = stringResource(id = R.string.rate_last_updated),
            value = updatedText,
            isPlaceholder = quote?.lastUpdatedEpochMillis == null
        )
        if (quote?.source != null) {
            Spacer(modifier = Modifier.height(6.dp))
            ValueRow(
                label = stringResource(id = R.string.rate_source, quote.source),
                value = if (quote.isStale) stringResource(id = R.string.rate_stale) else ""
            )
        }
        if (quote?.delayedMinutes != null && quote.delayedMinutes > 0) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(id = R.string.rate_delayed, quote.delayedMinutes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
