package com.quademp11.goldsilvertracker.ui.settings

import android.Manifest
import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.quademp11.goldsilvertracker.R
import com.quademp11.goldsilvertracker.data.model.Currency
import com.quademp11.goldsilvertracker.data.model.Market
import com.quademp11.goldsilvertracker.overlay.OverlayController
import com.quademp11.goldsilvertracker.overlay.OverlayMode
import com.quademp11.goldsilvertracker.overlay.OverlayPrefs
import com.quademp11.goldsilvertracker.overlay.OverlaySize
import com.quademp11.goldsilvertracker.ui.components.AppCard
import com.quademp11.goldsilvertracker.ui.components.MarketSelector
import com.quademp11.goldsilvertracker.ui.theme.AppThemeColors
import kotlin.math.roundToInt

@Composable
fun OverlaySettingsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var enabled by remember { mutableStateOf(OverlayPrefs.isEnabled(context)) }
    var hasOverlayPermission by remember { mutableStateOf(OverlayController.hasPermission(context)) }
    var notificationsAllowed by remember { mutableStateOf(OverlayController.areNotificationsEnabled(context)) }
    var alpha by remember { mutableStateOf(OverlayPrefs.alpha(context)) }
    var sizePreset by remember { mutableStateOf(OverlayPrefs.sizePreset(context)) }
    var defaultExpanded by remember { mutableStateOf(OverlayPrefs.defaultExpanded(context)) }
    var market by remember { mutableStateOf(OverlayPrefs.market(context)) }
    var displayCurrency by remember { mutableStateOf(OverlayPrefs.displayCurrency(context)) }
    var showGold by remember { mutableStateOf(OverlayPrefs.showGold(context)) }
    var showSilver by remember { mutableStateOf(OverlayPrefs.showSilver(context)) }
    var showPortfolio by remember { mutableStateOf(OverlayPrefs.showPortfolio(context)) }
    var showPl by remember { mutableStateOf(OverlayPrefs.showPl(context)) }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsAllowed = granted || OverlayController.areNotificationsEnabled(context)
    }

    fun setOverlayEnabled(checked: Boolean) {
        enabled = checked
        if (checked) {
            OverlayPrefs.setEnabled(context, true)
            if (OverlayPrefs.mode(context) == OverlayMode.OFF) {
                OverlayPrefs.setMode(
                    context,
                    if (defaultExpanded) OverlayMode.EXPANDED else OverlayMode.BUBBLE
                )
            }
            val permission = OverlayController.hasPermission(context)
            hasOverlayPermission = permission
            if (permission) OverlayController.start(context)
        } else {
            OverlayPrefs.setEnabled(context, false)
            OverlayPrefs.setMode(context, OverlayMode.OFF)
            OverlayController.stop(context)
        }
    }

    // Refresh permission state after returning from Android settings.
    DisposableEffect(lifecycleOwner, enabled) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val permission = OverlayController.hasPermission(context)
                hasOverlayPermission = permission
                notificationsAllowed = OverlayController.areNotificationsEnabled(context)
                if (enabled && permission) {
                    OverlayController.start(context)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Keep the screen in sync when the overlay is closed, moved or changed.
    DisposableEffect(context) {
        val prefs = context.getSharedPreferences(OverlayPrefs.PREFS_NAME, Context.MODE_PRIVATE)
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            when (key) {
                OverlayPrefs.KEY_ENABLED -> enabled = OverlayPrefs.isEnabled(context)
                OverlayPrefs.KEY_ALPHA -> alpha = OverlayPrefs.alpha(context)
                OverlayPrefs.KEY_SIZE -> sizePreset = OverlayPrefs.sizePreset(context)
                OverlayPrefs.KEY_DEFAULT_EXPANDED -> defaultExpanded = OverlayPrefs.defaultExpanded(context)
                OverlayPrefs.KEY_MARKET -> market = OverlayPrefs.market(context)
                OverlayPrefs.KEY_DISPLAY_CURRENCY -> displayCurrency = OverlayPrefs.displayCurrency(context)
                OverlayPrefs.KEY_SHOW_GOLD -> showGold = OverlayPrefs.showGold(context)
                OverlayPrefs.KEY_SHOW_SILVER -> showSilver = OverlayPrefs.showSilver(context)
                OverlayPrefs.KEY_SHOW_PORTFOLIO -> showPortfolio = OverlayPrefs.showPortfolio(context)
                OverlayPrefs.KEY_SHOW_PL -> showPl = OverlayPrefs.showPl(context)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Branded hero
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(AppThemeColors.heroGradient))
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, Color(0x66D5A936), RoundedCornerShape(15.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_brand_mark),
                            contentDescription = null,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Floating dashboard",
                            style = MaterialTheme.typography.titleLarge,
                            color = AppThemeColors.onHero
                        )
                        Text(
                            text = "Live portfolio above other apps.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AppThemeColors.onHeroMuted
                        )
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = { setOverlayEnabled(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF06291D),
                            checkedTrackColor = Color(0xFFF5C84C),
                            uncheckedThumbColor = Color(0xFFC8D0D5),
                            uncheckedTrackColor = Color.White.copy(alpha = 0.16f),
                            uncheckedBorderColor = Color.White.copy(alpha = 0.3f)
                        )
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    !enabled -> AppThemeColors.onHeroMuted
                                    hasOverlayPermission -> Color(0xFF20B875)
                                    else -> Color(0xFFF5C84C)
                                }
                            )
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = when {
                            !enabled -> "Overlay is off."
                            !hasOverlayPermission -> "Permission needed to show the overlay."
                            else -> "Overlay is on. It stays above WhatsApp, Chrome, YouTube and other apps."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = AppThemeColors.onHeroMuted
                    )
                }
            }
        }

        if (!hasOverlayPermission) {
            AppCard(contentPadding = PaddingValues(18.dp)) {
                Text(
                    text = "Allow display over other apps",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Android hides the bubble until you allow \"Display over other apps\". " +
                        "On the next screen, find Gold & Silver Tracker and turn on " +
                        "\"Display over other apps\". This lets the floating dashboard stay " +
                        "visible while you use other apps.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { OverlayController.requestPermission(context) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(text = "Open Android settings")
                }
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsAllowed) {
            AppCard(contentPadding = PaddingValues(18.dp)) {
                Text(
                    text = "Allow notifications",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Android shows a small ongoing notification while the floating " +
                        "dashboard runs. Allow notifications to see it and hide the overlay " +
                        "from the notification shade.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(text = "Allow notifications")
                }
            }
        }

        AppCard(contentPadding = PaddingValues(18.dp)) {
            Text(
                text = "Appearance",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Size",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            ChoiceRow(
                options = OverlaySize.entries.toList(),
                selected = sizePreset,
                label = { it.label },
                onSelect = { preset ->
                    sizePreset = preset
                    OverlayPrefs.setSizePreset(context, preset)
                }
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Transparency",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${(alpha * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Slider(
                value = alpha,
                onValueChange = { value ->
                    alpha = value
                    OverlayPrefs.setAlpha(context, value)
                },
                valueRange = 0.55f..1.0f
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Start overlay as",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            ChoiceRow(
                options = listOf(false, true),
                selected = defaultExpanded,
                label = { if (it) "Expanded card" else "Collapsed bubble" },
                onSelect = { expanded ->
                    defaultExpanded = expanded
                    OverlayPrefs.setDefaultExpanded(context, expanded)
                }
            )
        }

        AppCard(contentPadding = PaddingValues(18.dp)) {
            Text(
                text = "Market and currency",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Selected market",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            MarketSelector(
                selected = market,
                onMarketSelected = { selected ->
                    market = selected
                    OverlayPrefs.setMarket(context, selected)
                }
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Display currency",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            ChoiceRow(
                options = listOf(Currency.PKR, Currency.USD),
                selected = displayCurrency,
                label = { it.code },
                onSelect = { currency ->
                    displayCurrency = currency
                    OverlayPrefs.setDisplayCurrency(context, currency)
                }
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Portfolio values use this currency. USD and PKR convert only when an " +
                    "exchange rate is saved.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        AppCard(contentPadding = PaddingValues(18.dp)) {
            Text(
                text = "Show in the expanded card",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            SwitchRow(
                title = "Gold",
                subtitle = "Quantity, rate per tola, market value and profit or loss",
                checked = showGold,
                onCheckedChange = { checked ->
                    showGold = checked
                    OverlayPrefs.setShowGold(context, checked)
                }
            )
            SwitchRow(
                title = "Silver",
                subtitle = "Quantity, rate per tola, market value and profit or loss",
                checked = showSilver,
                onCheckedChange = { checked ->
                    showSilver = checked
                    OverlayPrefs.setShowSilver(context, checked)
                }
            )
            SwitchRow(
                title = "Portfolio",
                subtitle = "Total portfolio value and total investment",
                checked = showPortfolio,
                onCheckedChange = { checked ->
                    showPortfolio = checked
                    OverlayPrefs.setShowPortfolio(context, checked)
                }
            )
            SwitchRow(
                title = "Profit and loss",
                subtitle = "Overall and per-metal profit or loss",
                checked = showPl,
                onCheckedChange = { checked ->
                    showPl = checked
                    OverlayPrefs.setShowPl(context, checked)
                }
            )
        }

        AppCard(contentPadding = PaddingValues(18.dp)) {
            Text(
                text = "Using the overlay",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Tap the bubble to expand the dashboard. Drag it anywhere on the screen. " +
                    "Tap the title area to open the app. Press and hold the bubble to hide it. " +
                    "Turn the overlay back on here at any time.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun <T> ChoiceRow(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent
                        )
                        .selectable(
                            selected = isSelected,
                            role = Role.RadioButton,
                            onClick = { onSelect(option) }
                        )
                        .padding(horizontal = 6.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label(option),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
