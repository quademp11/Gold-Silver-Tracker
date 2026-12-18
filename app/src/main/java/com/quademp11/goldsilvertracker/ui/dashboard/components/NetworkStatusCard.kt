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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quademp11.goldsilvertracker.R
import com.quademp11.goldsilvertracker.ui.components.AppCard
import com.quademp11.goldsilvertracker.ui.dashboard.DashboardUiState
import com.quademp11.goldsilvertracker.ui.dashboard.RatesStatus
import com.quademp11.goldsilvertracker.ui.format.PriceFormatter
import com.quademp11.goldsilvertracker.ui.theme.AppThemeColors

/** Shows connection health, provider results and a clear refresh action. */
@Composable
fun NetworkStatusCard(
    uiState: DashboardUiState,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppThemeColors
    val statusText = stringResource(
        id = when (uiState.ratesStatus) {
            RatesStatus.LOADING -> R.string.rates_status_loading
            RatesStatus.LOADED -> R.string.rates_status_loaded
            RatesStatus.CACHED -> R.string.rates_status_cached
            RatesStatus.OFFLINE -> R.string.rates_status_offline
            RatesStatus.UNAVAILABLE -> R.string.rates_status_unavailable
            RatesStatus.ERROR -> R.string.rates_status_error
        }
    )
    val statusColor = when (uiState.ratesStatus) {
        RatesStatus.LOADED -> colors.positive
        RatesStatus.CACHED -> colors.gold
        RatesStatus.OFFLINE, RatesStatus.ERROR, RatesStatus.UNAVAILABLE -> colors.negative
        RatesStatus.LOADING -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val statusIcon = when (uiState.ratesStatus) {
        RatesStatus.LOADED -> Icons.Outlined.CheckCircle
        RatesStatus.OFFLINE -> Icons.Outlined.CloudOff
        RatesStatus.CACHED -> Icons.Outlined.CheckCircle
        else -> Icons.Outlined.ErrorOutline
    }

    AppCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(id = R.string.network_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = statusColor,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = if (uiState.isOffline) {
                stringResource(id = R.string.network_offline)
            } else {
                stringResource(id = R.string.network_online)
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (uiState.providers.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                uiState.providers.forEach { provider ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (provider.success) colors.positive else colors.negative
                                )
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = provider.name,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium
                            )
                            if (!provider.success && !provider.message.isNullOrBlank()) {
                                Text(
                                    text = provider.message,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = (if (provider.success) colors.positive else colors.negative)
                                .copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = stringResource(
                                    if (provider.success) R.string.provider_ok else R.string.provider_failed
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (provider.success) colors.positive else colors.negative,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = uiState.lastUpdatedMillis?.let {
                stringResource(
                    id = R.string.network_last_updated,
                    PriceFormatter.formatTimestamp(it) ?: ""
                )
            } ?: stringResource(id = R.string.network_never_updated),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = onRefresh,
            enabled = !uiState.isRefreshing,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        ) {
            if (uiState.isRefreshing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.size(8.dp))
            } else {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
            }
            Text(text = stringResource(id = R.string.action_refresh))
        }
    }
}
