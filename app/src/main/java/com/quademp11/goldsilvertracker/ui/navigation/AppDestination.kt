package com.quademp11.goldsilvertracker.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.quademp11.goldsilvertracker.R

/** Top level sections of the app. */
enum class AppDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector
) {
    DASHBOARD("dashboard", R.string.nav_dashboard, Icons.Outlined.Dashboard),
    PORTFOLIO("portfolio", R.string.nav_portfolio, Icons.Outlined.AccountBalanceWallet),
    TRANSACTIONS("transactions", R.string.nav_transactions, Icons.AutoMirrored.Outlined.ReceiptLong),
    ANALYTICS("analytics", R.string.nav_analytics, Icons.Outlined.BarChart),
    ALERTS("alerts", R.string.nav_alerts, Icons.Outlined.Notifications),
    SETTINGS("settings", R.string.nav_settings, Icons.Outlined.Settings)
}
