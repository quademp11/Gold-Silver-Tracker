package com.quademp11.goldsilvertracker.ui.dashboard

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.quademp11.goldsilvertracker.data.model.Market
import com.quademp11.goldsilvertracker.ui.theme.GoldSilverTrackerTheme
import com.quademp11.goldsilvertracker.ui.theme.TestTags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DashboardScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun unavailableState() = DashboardUiState(
        gold = MetalQuoteUiState.Unavailable,
        silver = MetalQuoteUiState.Unavailable
    )

    private fun setDashboard(
        state: DashboardUiState = unavailableState(),
        onMarketSelected: (Market) -> Unit = {},
        onRetry: () -> Unit = {}
    ) {
        composeRule.setContent {
            GoldSilverTrackerTheme {
                DashboardScreen(
                    uiState = state,
                    onMarketSelected = onMarketSelected,
                    onRefresh = {},
                    onRetry = onRetry
                )
            }
        }
    }

    @Test
    fun headerAndBrandAreVisible() {
        setDashboard()

        composeRule.onNodeWithTag(TestTags.DASHBOARD_SCREEN).assertIsDisplayed()
        composeRule.onNodeWithText("Gold & Silver Tracker").assertIsDisplayed()
        composeRule.onNodeWithText("Precious metals dashboard").assertIsDisplayed()
    }

    @Test
    fun portfolioCardShowsAllFiguresAsPlaceholders() {
        setDashboard()

        composeRule.onNodeWithTag(TestTags.PORTFOLIO_CARD).assertIsDisplayed()
        composeRule.onNodeWithText("Current portfolio value").assertIsDisplayed()
        composeRule.onNodeWithText("Total investment").assertIsDisplayed()
        composeRule.onNodeWithText("Profit / Loss").assertIsDisplayed()
        composeRule.onNodeWithText("Profit / Loss %").assertIsDisplayed()
    }

    @Test
    fun unavailableRatesShowPlaceholdersInsteadOfNumbers() {
        setDashboard()

        composeRule.onNodeWithTag(TestTags.GOLD_CARD).assertIsDisplayed()
        composeRule.onNodeWithTag(TestTags.SILVER_CARD).assertIsDisplayed()
        composeRule.onAllNodesWithText("Rate unavailable").assertCountEquals(2)
        composeRule.onNodeWithText("Price per gram").assertExists()
        composeRule.onNodeWithText("Price per tola").assertExists()
        composeRule.onAllNodesWithText("Not yet updated").assertCountEquals(2)
    }

    @Test
    fun marketSelectorReportsTheChosenMarket() {
        var selected: Market? = null
        setDashboard(onMarketSelected = { selected = it })

        composeRule.onNodeWithTag(TestTags.MARKET_INTERNATIONAL).performClick()

        assertEquals(Market.INTERNATIONAL, selected)
    }

    @Test
    fun errorStateShowsRetryAndCallsIt() {
        var retries = 0
        setDashboard(
            state = DashboardUiState(
                gold = MetalQuoteUiState.Error,
                silver = MetalQuoteUiState.Error
            ),
            onRetry = { retries++ }
        )

        composeRule.onAllNodesWithText("Could not load rate").assertCountEquals(2)
        composeRule.onAllNodesWithText("Retry").assertCountEquals(2)
        composeRule.onAllNodesWithText("Retry")[0].performClick()

        assertTrue(retries == 1)
    }

    @Test
    fun loadingStateHidesRateValues() {
        setDashboard(
            state = DashboardUiState(
                gold = MetalQuoteUiState.Loading,
                silver = MetalQuoteUiState.Loading
            )
        )

        composeRule.onAllNodesWithText("Rate unavailable").assertCountEquals(0)
    }
}
