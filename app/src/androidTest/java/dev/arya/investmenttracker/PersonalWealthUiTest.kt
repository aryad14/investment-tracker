package dev.arya.investmenttracker

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PersonalWealthUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun onboardingToDemoDashboardAndFiveTabNavigationWorks() {
        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithText("Explore with Demo Portfolio (Sample)").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText("Dashboard").fetchSemanticsNodes().isNotEmpty()
        }

        if (composeRule.onAllNodesWithText("Explore with Demo Portfolio (Sample)").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("Explore with Demo Portfolio (Sample)").performClick()
        }

        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithText("Current Portfolio Value").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Current Portfolio Value").assertIsDisplayed()

        // Portfolio tab
        composeRule.onNodeWithText("Portfolio").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Portfolios").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Portfolios").assertIsDisplayed()

        // Daily P&L tab + scroll to Daily Statistics
        composeRule.onNodeWithText("Daily P&L").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Record").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodes(hasScrollAction()).onFirst()
            .performScrollToNode(hasText("Daily Statistics"))
        composeRule.onNodeWithText("Daily Statistics").assertIsDisplayed()

        // Insights tab + scroll to Period Comparisons
        composeRule.onNodeWithText("Insights").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Absolute Return").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodes(hasScrollAction()).onFirst()
            .performScrollToNode(hasText("Period Comparisons"))
        composeRule.onNodeWithText("Period Comparisons").assertIsDisplayed()

        // Settings tab
        composeRule.onNodeWithText("Settings").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Appearance").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Appearance").assertIsDisplayed()
    }
}
