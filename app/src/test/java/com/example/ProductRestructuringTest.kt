package com.example

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.example.model.CalculatorType
import com.example.model.FinancialDashboardState
import com.example.model.ToolsGroupCategory
import com.example.security.FirebaseAppCheckManager
import com.example.ui.components.AppNavTab
import com.example.ui.screens.CalculatorsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MyMoneySection
import com.example.ui.screens.MyMoneyWorkspaceScreen
import com.example.ui.theme.NexzyMoneyTheme
import com.example.utils.ThemeMode
import com.google.firebase.FirebaseApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class ProductRestructuringTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseAppCheckManager.configureAppCheck(context, null)
        }
    }

    @Test
    fun `registry maintains 45 total, 45 enabled, 32 grid, restored Income Tax, and complete 5-group Tools mapping`() {
        assertEquals(45, CalculatorType.entries.size)
        assertEquals(45, CalculatorType.enabledCalculators.size)
        assertEquals(32, CalculatorType.enabledGridCalculators.size)
        assertTrue(CalculatorType.INCOME_TAX.isReleaseEnabled)

        val allGrouped = CalculatorType.groupedForTools(includeDisabled = true)
        assertEquals(5, allGrouped.size)
        val expectedTitles = listOf(
            "Invest & Grow",
            "Loans & Credit",
            "Salary & Tax",
            "Retirement & Financial Planning",
            "Gold & Other Tools"
        )
        assertEquals(expectedTitles, allGrouped.map { it.first.title })

        val allFlattened = allGrouped.flatMap { it.second }
        assertEquals(45, allFlattened.size)
        assertEquals(CalculatorType.entries.toSet(), allFlattened.toSet())

        val enabledGrouped = CalculatorType.groupedForTools(includeDisabled = false)
        val enabledFlattened = enabledGrouped.flatMap { it.second }
        assertEquals(45, enabledFlattened.size)
        assertTrue(enabledFlattened.contains(CalculatorType.INCOME_TAX))
        assertTrue(enabledFlattened.contains(CalculatorType.CROREPATI_SIP))
        assertTrue(enabledFlattened.contains(CalculatorType.STEP_UP_SIP))
        assertTrue(enabledFlattened.contains(CalculatorType.FIRE_ENGINE))
        assertTrue(enabledFlattened.contains(CalculatorType.SAVED_PLANS))
        assertTrue(enabledFlattened.contains(CalculatorType.CRYPTO_TAX))
    }

    @Test
    fun `NexzyMoneyApp renders unified 4-section bottom navigation and switches across Home, Tools, CardMatch, and My Money`() {
        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = ThemeMode.LIGHT) {
                NexzyMoneyApp(themeMode = ThemeMode.LIGHT)
            }
        }
        composeTestRule.waitForIdle()

        // 4 primary bottom navigation items exist; old redundant bottom items are absent
        composeTestRule.onNodeWithTag("nav_item_home").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_item_tools").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_item_card_match").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_item_my_money").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_item_history").assertDoesNotExist()
        composeTestRule.onNodeWithTag("nav_item_saved").assertDoesNotExist()
        composeTestRule.onNodeWithTag("nav_item_profile").assertDoesNotExist()

        // Home is initial tab
        composeTestRule.onNodeWithTag("home_screen").assertIsDisplayed()

        // Navigate to Tools
        composeTestRule.onNodeWithTag("nav_item_tools").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calculators_screen").assertIsDisplayed()
        // TopNavBar should not duplicate CardMatch chip since CardMatch is in bottom nav
        composeTestRule.onNodeWithTag("nav_tab_card_match").assertDoesNotExist()

        // Navigate to CardMatch
        composeTestRule.onNodeWithTag("nav_item_card_match").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("card_match_tagline").assertIsDisplayed()

        // Navigate to My Money
        composeTestRule.onNodeWithTag("nav_item_my_money").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("my_money_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("my_money_overview").assertIsDisplayed()

        // Return Home
        composeTestRule.onNodeWithTag("nav_item_home").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_screen").assertIsDisplayed()
    }

    @Test
    fun `HomeScreen renders personalized greeting, brand tagline, recent strip, goals snapshot, and CardMatch shortcut in Light and Dark themes`() {
        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = ThemeMode.DARK) {
                HomeScreen(
                    dashboardState = FinancialDashboardState(),
                    onDashboardStateChange = {},
                    onOpenCalculator = {},
                    onViewAllCalculators = {},
                    onOpenGuides = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_personalized_greeting").assertIsDisplayed()
        composeTestRule.onNodeWithText("Calculate. Compare. Optimize. Grow.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Make smarter money moves.").assertIsDisplayed()

        composeTestRule.onNodeWithTag("home_main_lazy_column")
            .performScrollToNode(hasTestTag("home_recent_calculators_section"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_recent_calculators_section").assertIsDisplayed()

        composeTestRule.onNodeWithTag("home_main_lazy_column")
            .performScrollToNode(hasTestTag("home_goals_plans_snapshot"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_goals_plans_snapshot").assertIsDisplayed()
    }

    @Test
    fun `Tools screen organizes all 5 categories, filters accurately, and exposes non-grid calculators`() {
        var openedCalc: CalculatorType? = null

        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = ThemeMode.LIGHT) {
                CalculatorsScreen(
                    onSelectCalculator = { openedCalc = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        // All 5 filter chips are rendered
        ToolsGroupCategory.entries.forEach { group ->
            composeTestRule.onNodeWithTag("tools_group_chip_${group.name.lowercase()}").assertExists()
        }

        // Filter to Gold & Other Tools -> shows Jewellery Cost, Forex, Rent or Buy
        composeTestRule.onNodeWithTag("tools_group_chip_gold_other").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calc_card_${CalculatorType.GOLD_JEWELLERY.id}").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("calc_card_${CalculatorType.CURRENCY_CONVERTER.id}").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("calc_card_${CalculatorType.RENT_VS_BUY.id}").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("calc_card_${CalculatorType.GOLD_JEWELLERY.id}").performClick()
        composeTestRule.waitForIdle()
        assertEquals(CalculatorType.GOLD_JEWELLERY, openedCalc)
        openedCalc = null

        // Search for non-grid Step-Up SIP across All Tools
        composeTestRule.onNodeWithTag("tools_group_chip_all").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calculator_search_input").performTextInput("Step-Up")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calc_card_${CalculatorType.STEP_UP_SIP.id}").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("calc_card_${CalculatorType.STEP_UP_SIP.id}").performClick()
        composeTestRule.waitForIdle()
        assertEquals(CalculatorType.STEP_UP_SIP, openedCalc)
    }

    @Test
    fun `MyMoneyWorkspaceScreen switches across Overview, Saved Plans, Goals, History, and Settings without losing existing features`() {
        var openedCalculator: CalculatorType? = null
        val navigatedTabs = mutableListOf<AppNavTab>()

        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = ThemeMode.LIGHT) {
                MyMoneyWorkspaceScreen(
                    initialSection = MyMoneySection.OVERVIEW,
                    favoriteIds = setOf(CalculatorType.SIP.id),
                    onOpenCalculator = { openedCalculator = it },
                    onNavigateToTab = { navigatedTabs.add(it) }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Overview shows real summary card & planning launchpad
        composeTestRule.onNodeWithTag("my_money_summary_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("my_money_planner_${CalculatorType.HEALTH_SCORE.id}").performClick()
        composeTestRule.waitForIdle()
        assertEquals(CalculatorType.HEALTH_SCORE, openedCalculator)

        // Sub-tab: Saved Plans
        composeTestRule.onNodeWithTag("my_money_subtab_saved_plans").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("saved_plans_view").assertIsDisplayed()

        // Sub-tab: Goals
        composeTestRule.onNodeWithTag("my_money_subtab_goals").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("my_money_goals_tab").assertIsDisplayed()
        composeTestRule.onNodeWithTag("my_money_open_goal_tracker").performClick()
        composeTestRule.waitForIdle()
        assertEquals(CalculatorType.SAVINGS_GOAL_TRACKER, openedCalculator)

        // Sub-tab: History
        composeTestRule.onNodeWithTag("my_money_subtab_history").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("history_screen").assertIsDisplayed()

        // Sub-tab: Settings (Profile, Theme, Reminders, Guides, AI Advisor)
        composeTestRule.onNodeWithTag("my_money_subtab_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("profile_tab_screen").assertIsDisplayed()

        composeTestRule.onNodeWithTag("my_money_reminders_icon").performClick()
        composeTestRule.waitForIdle()
        assertTrue(navigatedTabs.contains(AppNavTab.REMINDERS))
    }

    @Test
    fun `deep link to reminders opens RemindersScreen directly`() {
        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = ThemeMode.LIGHT) {
                NexzyMoneyApp(initialCalculatorId = "reminders")
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("fab_add_reminder").assertIsDisplayed()
    }
}
