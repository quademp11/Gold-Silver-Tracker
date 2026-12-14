package com.quademp11.goldsilvertracker.ui.navigation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.quademp11.goldsilvertracker.AppRoot
import com.quademp11.goldsilvertracker.ui.theme.GoldSilverTrackerTheme
import com.quademp11.goldsilvertracker.ui.theme.TestTags
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppNavigationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun setApp() {
        composeRule.setContent {
            GoldSilverTrackerTheme {
                AppRoot()
            }
        }
    }

    @Test
    fun bottomBarShowsAllFiveSections() {
        setApp()

        composeRule.onNodeWithTag(TestTags.NAV_BAR).assertIsDisplayed()
        composeRule.onNodeWithText("Dashboard").assertExists()
        composeRule.onNodeWithText("Portfolio").assertExists()
        composeRule.onNodeWithText("Transactions").assertExists()
        composeRule.onNodeWithText("Alerts").assertExists()
        composeRule.onNodeWithText("Settings").assertExists()
    }

    @Test
    fun tappingPortfolioOpensThePortfolioScreen() {
        setApp()

        composeRule.onNodeWithText("Portfolio").performClick()

        composeRule.onNodeWithTag(TestTags.SCREEN_PORTFOLIO).assertIsDisplayed()
    }

    @Test
    fun tappingDashboardReturnsToTheDashboard() {
        setApp()

        composeRule.onNodeWithText("Settings").performClick()
        composeRule.onNodeWithTag(TestTags.SCREEN_SETTINGS).assertIsDisplayed()

        composeRule.onNodeWithText("Dashboard").performClick()

        composeRule.onNodeWithTag(TestTags.DASHBOARD_SCREEN).assertIsDisplayed()
    }
}
