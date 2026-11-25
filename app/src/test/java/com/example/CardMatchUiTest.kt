package com.example

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.model.FinancialDashboardState
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.cardmatch.CardMatchScreen
import com.example.ui.theme.NexzyMoneyTheme
import com.example.utils.ThemeMode
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-xxhdpi")
class CardMatchUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `home screen exposes CardMatch Featured tile and triggers navigation`() {
        var openedCardMatch = false

        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = ThemeMode.LIGHT) {
                HomeScreen(
                    dashboardState = FinancialDashboardState(),
                    onDashboardStateChange = {},
                    onOpenCalculator = {},
                    onViewAllCalculators = {},
                    onOpenGuides = {},
                    onOpenCardMatch = { openedCardMatch = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_featured_tile_card_match").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_featured_tile_card_match").performClick()
        composeTestRule.waitForIdle()

        assertTrue("Expected tapping CardMatch tile on Home to navigate", openedCardMatch)
    }

    @Test
    fun `guided 4 step questionnaire produces ranked results, filters categories, and compares up to 3 cards`() {
        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = ThemeMode.LIGHT) {
                CardMatchScreen()
            }
        }
        composeTestRule.waitForIdle()

        // Tagline visible
        composeTestRule.onNodeWithTag("card_match_tagline").assertIsDisplayed()
        composeTestRule.onNodeWithText("Find the right credit card for the way you spend.").assertIsDisplayed()

        // Step 1: Goals multi-select
        composeTestRule.onNodeWithText("Step 1 of 4").assertIsDisplayed()
        composeTestRule.onNodeWithTag("card_match_goal_cashback").performClick()
        composeTestRule.onNodeWithTag("card_match_goal_online_shopping").performClick()
        composeTestRule.onNodeWithTag("card_match_next_step_button").performClick()
        composeTestRule.waitForIdle()

        // Step 2: Monthly spending input (40K preset + manual input)
        composeTestRule.onNodeWithText("Step 2 of 4").assertIsDisplayed()
        composeTestRule.onNodeWithTag("card_match_spend_preset_40k").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("card_match_total_monthly_spend").assertTextContains("40,000", substring = true)
        composeTestRule.onNodeWithTag("card_match_next_step_button").performClick()
        composeTestRule.waitForIdle()

        // Step 3: Fee Preference
        composeTestRule.onNodeWithText("Step 3 of 4").assertIsDisplayed()
        composeTestRule.onNodeWithTag("card_match_fee_pref_low_annual_fee").performClick()
        composeTestRule.onNodeWithTag("card_match_next_step_button").performClick()
        composeTestRule.waitForIdle()

        // Step 4: Optional Profile with explicit privacy guarantee + Skip works
        composeTestRule.onNodeWithText("Step 4 of 4").assertIsDisplayed()
        composeTestRule.onNodeWithTag("card_match_optional_privacy_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("card_match_skip_profile_button").performClick()
        composeTestRule.waitForIdle()

        // Results view visible with profile-fit disclaimer
        composeTestRule.onNodeWithTag("card_match_results_disclaimer").assertIsDisplayed()
        composeTestRule.onNodeWithTag("card_match_category_tabs").assertIsDisplayed()

        // Switch category filter to Best Lifetime Free -> Amazon Pay ICICI visible
        composeTestRule.onNodeWithTag("card_match_cat_tab_best_lifetime_free").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("card_match_item_icici_amazon_pay").assertIsDisplayed()

        // Switch back to Best Match and test max-3 compare guard
        composeTestRule.onNodeWithTag("card_match_cat_tab_best_match").performClick()
        composeTestRule.waitForIdle()

        val cardsToToggle = listOf("sbi_cashback", "hdfc_millennia", "swiggy_hdfc", "icici_amazon_pay")
        cardsToToggle.forEach { cardId ->
            val tag = "card_match_compare_toggle_$cardId"
            composeTestRule.onNodeWithTag("card_match_results_list")
                .performScrollToNode(hasTestTag(tag))
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag(tag).performClick()
            composeTestRule.waitForIdle()
        }

        // 4th card triggers max 3 notice
        composeTestRule.onNodeWithTag("card_match_compare_limit_notice").assertIsDisplayed()

        // Open side-by-side comparison screen
        composeTestRule.onNodeWithTag("card_match_open_compare_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("card_match_compare_screen").assertIsDisplayed()
    }

    @Test
    fun `card detail screen renders verified dates, Not verified eligibility, and works in Dark Mode`() {
        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = ThemeMode.DARK) {
                CardMatchScreen()
            }
        }
        composeTestRule.waitForIdle()

        // Jump through 4 steps quickly
        repeat(3) {
            composeTestRule.onNodeWithTag("card_match_next_step_button").performClick()
            composeTestRule.waitForIdle()
        }
        composeTestRule.onNodeWithTag("card_match_submit_button").performClick()
        composeTestRule.waitForIdle()

        // Scroll to SBI Cashback card and open Details
        composeTestRule.onNodeWithTag("card_match_results_list")
            .performScrollToNode(hasTestTag("card_match_details_sbi_cashback"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("card_match_details_sbi_cashback").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("card_match_detail_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("card_match_detail_verified_date").assertTextContains("2026-11-21", substring = true)

        composeTestRule.onNodeWithTag("card_match_detail_screen")
            .performScrollToNode(hasTestTag("card_match_detail_income_eligibility"))
        composeTestRule.onNodeWithTag("card_match_detail_income_eligibility").assertTextContains("Not verified", substring = true)

        composeTestRule.onNodeWithTag("card_match_detail_screen")
            .performScrollToNode(hasTestTag("card_match_official_source_sbi_cashback"))
        composeTestRule.onNodeWithTag("card_match_official_source_sbi_cashback").assertIsDisplayed()
    }
}
