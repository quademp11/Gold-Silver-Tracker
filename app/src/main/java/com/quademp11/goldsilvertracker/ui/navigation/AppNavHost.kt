package com.quademp11.goldsilvertracker.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.NavHostController
import com.quademp11.goldsilvertracker.R
import com.quademp11.goldsilvertracker.ui.components.PlaceholderScreen
import com.quademp11.goldsilvertracker.ui.dashboard.DashboardRoute
import com.quademp11.goldsilvertracker.ui.portfolio.PortfolioRoute
import com.quademp11.goldsilvertracker.ui.purchase.PurchaseFormRoute
import com.quademp11.goldsilvertracker.ui.sale.SaleFormRoute
import com.quademp11.goldsilvertracker.ui.theme.TestTags
import com.quademp11.goldsilvertracker.ui.transactions.TransactionsRoute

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
            PortfolioRoute(
                onAddPurchase = { navController.navigate(AppRoutes.PURCHASE_NEW) }
            )
        }
        composable(AppDestination.TRANSACTIONS.route) {
            TransactionsRoute(
                onAddPurchase = { navController.navigate(AppRoutes.PURCHASE_NEW) },
                onEditPurchase = { id -> navController.navigate(AppRoutes.purchase(id)) },
                onAddSale = { navController.navigate(AppRoutes.SALE_NEW) },
                onEditSale = { id -> navController.navigate(AppRoutes.sale(id)) }
            )
        }
        composable(AppRoutes.PURCHASE_NEW) {
            PurchaseFormRoute(
                purchaseId = 0L,
                onDone = { navController.popBackStack() }
            )
        }
        composable(
            route = AppRoutes.PURCHASE_PATTERN,
            arguments = listOf(
                navArgument(AppRoutes.PURCHASE_ID_ARG) { type = NavType.LongType }
            )
        ) { entry ->
            PurchaseFormRoute(
                purchaseId = entry.arguments?.getLong(AppRoutes.PURCHASE_ID_ARG) ?: 0L,
                onDone = { navController.popBackStack() }
            )
        }
        composable(AppRoutes.SALE_NEW) {
            SaleFormRoute(
                saleId = 0L,
                onDone = { navController.popBackStack() }
            )
        }
        composable(
            route = AppRoutes.SALE_PATTERN,
            arguments = listOf(
                navArgument(AppRoutes.SALE_ID_ARG) { type = NavType.LongType }
            )
        ) { entry ->
            SaleFormRoute(
                saleId = entry.arguments?.getLong(AppRoutes.SALE_ID_ARG) ?: 0L,
                onDone = { navController.popBackStack() }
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
