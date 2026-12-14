package com.quademp11.goldsilvertracker.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.quademp11.goldsilvertracker.R
import com.quademp11.goldsilvertracker.ui.components.PlaceholderScreen
import com.quademp11.goldsilvertracker.ui.dashboard.DashboardRoute
import com.quademp11.goldsilvertracker.ui.theme.TestTags

@Composable
fun AppNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = AppDestination.DASHBOARD.route,
        modifier = modifier
    ) {
        composable(AppDestination.DASHBOARD.route) {
            DashboardRoute()
        }
        composable(AppDestination.PORTFOLIO.route) {
            PlaceholderScreen(
                title = stringResource(id = R.string.portfolio_title),
                message = stringResource(id = R.string.portfolio_placeholder),
                icon = Icons.Outlined.AccountBalanceWallet,
                testTag = TestTags.SCREEN_PORTFOLIO,
                footnote = stringResource(id = R.string.phase_two_label)
            )
        }
        composable(AppDestination.TRANSACTIONS.route) {
            PlaceholderScreen(
                title = stringResource(id = R.string.transactions_title),
                message = stringResource(id = R.string.transactions_placeholder),
                icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                testTag = TestTags.SCREEN_TRANSACTIONS,
                footnote = stringResource(id = R.string.phase_two_label)
            )
        }
        composable(AppDestination.ALERTS.route) {
            PlaceholderScreen(
                title = stringResource(id = R.string.alerts_title),
                message = stringResource(id = R.string.alerts_placeholder),
                icon = Icons.Outlined.Notifications,
                testTag = TestTags.SCREEN_ALERTS,
                footnote = stringResource(id = R.string.phase_two_label)
            )
        }
        composable(AppDestination.SETTINGS.route) {
            PlaceholderScreen(
                title = stringResource(id = R.string.settings_title),
                message = stringResource(id = R.string.settings_placeholder),
                icon = Icons.Outlined.Settings,
                testTag = TestTags.SCREEN_SETTINGS,
                footnote = stringResource(id = R.string.phase_two_label)
            )
        }
    }
}
