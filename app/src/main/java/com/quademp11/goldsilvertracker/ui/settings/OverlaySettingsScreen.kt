package com.quademp11.goldsilvertracker.ui.settings

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.quademp11.goldsilvertracker.overlay.OverlayController
import com.quademp11.goldsilvertracker.overlay.OverlayMode
import com.quademp11.goldsilvertracker.overlay.OverlayPrefs

@Composable
fun OverlaySettingsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(OverlayPrefs.isEnabled(context)) }
    var mode by remember { mutableStateOf(OverlayPrefs.mode(context)) }
    var alpha by remember { mutableStateOf(OverlayPrefs.alpha(context)) }
    var size by remember { mutableStateOf(OverlayPrefs.size(context)) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(text = "Overlay settings", style = MaterialTheme.typography.headlineMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = "Enable overlay", modifier = Modifier.weight(1f))
            Switch(checked = enabled, onCheckedChange = {
                enabled = it
                OverlayPrefs.setEnabled(context, it)
                if (it) OverlayController.start(context) else OverlayController.stop(context)
            })
        }
        if (!OverlayController.hasPermission(context)) {
            Button(onClick = { OverlayController.requestPermission(context) }) {
                Text(text = "Grant overlay permission")
            }
        }
        Text(text = "Mode: ${mode.name}")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { mode = OverlayMode.BUBBLE; OverlayPrefs.setMode(context, mode); OverlayController.start(context) }) { Text("Bubble") }
            Button(onClick = { mode = OverlayMode.EXPANDED; OverlayPrefs.setMode(context, mode); OverlayController.start(context) }) { Text("Expanded") }
            Button(onClick = { mode = OverlayMode.OFF; OverlayPrefs.setMode(context, mode); OverlayController.stop(context) }) { Text("Off") }
        }
        Text(text = "Transparency")
        Slider(value = alpha, onValueChange = { alpha = it; OverlayPrefs.setAlpha(context, it) }, valueRange = 0.3f..1f)
        Text(text = "Size")
        Slider(value = size, onValueChange = { size = it; OverlayPrefs.setSize(context, it) }, valueRange = 0.8f..1.5f)
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = "Selected info", style = MaterialTheme.typography.titleMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Gold", modifier = Modifier.weight(1f))
            Switch(checked = OverlayPrefs.showGold(context), onCheckedChange = { OverlayPrefs.setShowGold(context, it) })
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Silver", modifier = Modifier.weight(1f))
            Switch(checked = OverlayPrefs.showSilver(context), onCheckedChange = { OverlayPrefs.setShowSilver(context, it) })
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Portfolio", modifier = Modifier.weight(1f))
            Switch(checked = OverlayPrefs.showPortfolio(context), onCheckedChange = { OverlayPrefs.setShowPortfolio(context, it) })
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("P/L", modifier = Modifier.weight(1f))
            Switch(checked = OverlayPrefs.showPl(context), onCheckedChange = { OverlayPrefs.setShowPl(context, it) })
        }
    }
}