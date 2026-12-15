package com.quademp11.goldsilvertracker.ui.backup

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.quademp11.goldsilvertracker.rememberAppContainer
import java.io.OutputStreamWriter

@Composable
fun BackupRoute() {
    val container = rememberAppContainer()
    val viewModel: BackupViewModel = viewModel(factory = BackupViewModel.factory(container))
    val state by viewModel.state.collectAsStateWithLifecycle()
    BackupScreen(state = state, viewModel = viewModel)
}

@Composable
fun BackupScreen(
    state: BackupUiState,
    viewModel: BackupViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val json = viewModel.exportJson()
        context.contentResolver.openOutputStream(uri)?.use { os ->
            OutputStreamWriter(os).use { it.write(json) }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        context.contentResolver.openInputStream(uri)?.use { input ->
            val json = input.bufferedReader().readText()
            viewModel.onFileSelected(json)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(18.dp)
    ) {
        Text(text = "Backup & Restore", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(12.dp))
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
        Button(onClick = { exportLauncher.launch("gold_silver_backup_$today.json") }) {
            Text(text = "Export backup")
        }
        Spacer(modifier = Modifier.height(8.dp))
        Button(onClick = { importLauncher.launch(arrayOf("application/json")) }) {
            Text(text = "Import backup")
        }
        Spacer(modifier = Modifier.height(12.dp))
        state.lastBackup?.let { Text(text = "Last backup: $it") }
        if (state.status.isNotEmpty()) Text(text = state.status)
        state.preview?.let { p ->
            Text(text = "Preview: ${p.purchaseCount} purchases, ${p.saleCount} sales, ${p.alertCount} alerts")
            Button(onClick = { viewModel.restore(com.quademp11.goldsilvertracker.backup.RestoreMode.REPLACE) }) {
                Text(text = "Replace existing data")
            }
            Button(onClick = { viewModel.restore(com.quademp11.goldsilvertracker.backup.RestoreMode.MERGE) }) {
                Text(text = "Merge data")
            }
        }
    }
}