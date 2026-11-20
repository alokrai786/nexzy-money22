package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.model.CalculatorType
import com.example.model.FinancialDashboardState
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.NexzyMoneyTheme
import com.example.utils.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-xxhdpi")
class HomeScreenRedesignUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `collapsible search expands on icon tap, filters calculators, shows empty state, and collapses cleanly`() {
        var openedCalculator: CalculatorType? = null

        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = ThemeMode.LIGHT) {
                HomeScreen(
                    dashboardState = FinancialDashboardState(),
                    onDashboardStateChange = {},
                    onOpenCalculator = { openedCalculator = it },
                    onViewAllCalculators = {},
                    onOpenGuides = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Collapsed by default: compact search button visible, full-width search bar absent
        composeTestRule.onNodeWithTag("home_search_icon_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_search_bar").assertDoesNotExist()

        // Tap search icon -> expands into full-width bar + popular calculators list
        composeTestRule.onNodeWithTag("home_search_icon_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_search_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_search_popular_section").assertIsDisplayed()

        // Type non-matching query -> shows empty state with EMI/SIP/tax hint
        composeTestRule.onNodeWithTag("home_search_bar").performTextInput("zzzz_not_a_calc")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_search_empty_state").assertIsDisplayed()
        composeTestRule.onNodeWithText("No calculator found").assertIsDisplayed()

        // Clear query and search for SIP
        composeTestRule.onNodeWithTag("home_search_clear_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_search_bar").performTextInput("SIP")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_search_result_${CalculatorType.SIP.id}").assertIsDisplayed()

        // Tap close arrow -> collapses search back to compact header
        composeTestRule.onNodeWithTag("home_search_close_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_search_bar").assertDoesNotExist()
        composeTestRule.onNodeWithTag("home_search_icon_button").assertIsDisplayed()

        // Re-open search and tap outside scrim -> collapses search
        composeTestRule.onNodeWithTag("home_search_icon_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_search_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_search_outside_scrim").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_search_bar").assertDoesNotExist()

        // Re-open search, select SIP result -> opens calculator and collapses search
        composeTestRule.onNodeWithTag("home_search_icon_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_search_result_${CalculatorType.SIP.id}").performClick()
        composeTestRule.waitForIdle()

        assertEquals(CalculatorType.SIP, openedCalculator)
        composeTestRule.onNodeWithTag("home_search_bar").assertDoesNotExist()
    }

    @Test
    fun `quick access Explain Terms tile replaces Saved, displays NEW badge, and triggers navigation`() {
        var explainTermsOpened = false

        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = ThemeMode.DARK) {
                HomeScreen(
                    dashboardState = FinancialDashboardState(),
                    onDashboardStateChange = {},
                    onOpenCalculator = {},
                    onViewAllCalculators = {},
                    onOpenGuides = {},
                    onOpenLoanCardExplainer = { explainTermsOpened = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Favorites, Recent, Reminders preserved; Saved replaced by Explain Terms with NEW badge
        composeTestRule.onNodeWithTag("quick_access_favorites").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_access_recent").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_access_reminders").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_access_saved").assertDoesNotExist()

        composeTestRule.onNodeWithTag("quick_access_explain_terms").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_access_explain_terms_badge", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Explain Terms", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Loan & card", useUnmergedTree = true).assertIsDisplayed()

        // Tapping Explain Terms tile triggers navigation callback
        composeTestRule.onNodeWithTag("quick_access_explain_terms").performClick()
        composeTestRule.waitForIdle()

        assertTrue("Expected Explain Terms Quick Access tile to trigger navigation", explainTermsOpened)
    }
}
