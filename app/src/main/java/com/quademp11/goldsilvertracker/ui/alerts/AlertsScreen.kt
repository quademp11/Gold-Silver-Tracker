package com.quademp11.goldsilvertracker.ui.alerts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.quademp11.goldsilvertracker.R
import com.quademp11.goldsilvertracker.rememberAppContainer
import com.quademp11.goldsilvertracker.ui.theme.TestTags

@Composable
fun AlertsRoute() {
    val container = rememberAppContainer()
    val viewModel: AlertsViewModel = viewModel(factory = AlertsViewModel.factory(container))
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    AlertsScreen(uiState = uiState, onToggle = viewModel::toggle, onDelete = viewModel::delete)
}

@Composable
fun AlertsScreen(
    uiState: AlertsUiState,
    onToggle: (com.quademp11.goldsilvertracker.data.local.AlertRuleEntity, Boolean) -> Unit,
    onDelete: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag(TestTags.SCREEN_ALERTS)
            .padding(18.dp)
    ) {
        Text(
            text = stringResource(id = R.string.alerts_title),
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(id = R.string.alerts_placeholder),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(text = "Active alerts", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(uiState.rules) { rule ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = rule.type, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "metal=${rule.metal ?: "-"} market=${rule.market ?: "-"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = rule.enabled, onCheckedChange = { onToggle(rule, it) })
                    Spacer(modifier = Modifier.widthIn(min = 8.dp))
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(text = "History", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(uiState.history) { h ->
                Text(
                    text = "${h.triggeredAt}: ${h.message}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}