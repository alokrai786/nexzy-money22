package com.example

import android.content.Context
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.model.CalculatorType
import com.example.model.FinancialDashboardState
import com.example.model.ToolsGroupCategory
import com.example.security.FirebaseAppCheckManager
import com.example.ui.components.AppNavTab
import com.example.ui.components.TopNavBar
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.cardmatch.CardMatchScreen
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
@Config(sdk = [36], qualifiers = "w360dp-h800dp-xxhdpi")
class PostRestructuringQaVerificationTest {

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
    fun `calculator inventory counts, non-grid accessibility, and Tools category breakdown are exact`() {
        assertEquals(45, CalculatorType.entries.size)
        assertEquals(45, CalculatorType.enabledCalculators.size)
        assertEquals(32, CalculatorType.enabledGridCalculators.size)
        assertTrue(CalculatorType.INCOME_TAX.isReleaseEnabled)

        val grouped = CalculatorType.groupedForTools(includeDisabled = false)
            .associate { it.first to it.second }

        assertEquals(5, grouped.size)
        assertEquals(15, grouped[ToolsGroupCategory.INVEST_GROW]?.size)
        assertEquals(8, grouped[ToolsGroupCategory.LOANS_CREDIT]?.size)
        assertEquals(11, grouped[ToolsGroupCategory.SALARY_TAX]?.size)
        assertEquals(8, grouped[ToolsGroupCategory.RETIREMENT_PLANNING]?.size)
        assertEquals(3, grouped[ToolsGroupCategory.GOLD_OTHER]?.size)
        assertEquals(45, grouped.values.sumOf { it.size })

        // Verify all 13 enabled non-grid tools remain discoverable under Tools categories
        val nonGridEnabled = CalculatorType.enabledCalculators.filter { !it.isGridCalculator }
        assertEquals(13, nonGridEnabled.size)
        val flattened = grouped.values.flatten().toSet()
        nonGridEnabled.forEach { calc ->
            assertTrue("${calc.id} missing from Tools groups", flattened.contains(calc))
        }
    }

    @Test
    fun `repeated tab switching, Tools to SIP back navigation, and My Money back stack behave consistently`() {
        var backDispatcher: OnBackPressedDispatcher? = null

        composeTestRule.setContent {
            backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
            NexzyMoneyTheme(themeMode = ThemeMode.LIGHT) {
                NexzyMoneyApp(themeMode = ThemeMode.LIGHT)
            }
        }
        composeTestRule.waitForIdle()

        // 1. Repeated primary tab cycling
        repeat(2) {
            composeTestRule.onNodeWithTag("nav_item_tools").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("calculators_screen").assertIsDisplayed()

            composeTestRule.onNodeWithTag("nav_item_card_match").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("card_match_screen").assertIsDisplayed()

            composeTestRule.onNodeWithTag("nav_item_my_money").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("my_money_screen").assertIsDisplayed()

            composeTestRule.onNodeWithTag("nav_item_home").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("home_screen").assertIsDisplayed()
        }

        // 2. Tools -> SIP Calculator -> System Back should return to Tools (not Home)
        composeTestRule.onNodeWithTag("nav_item_tools").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calc_card_${CalculatorType.SIP.id}").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_item_tools").assertIsDisplayed()

        composeTestRule.runOnUiThread { backDispatcher?.onBackPressed() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calculators_screen").assertIsDisplayed()

        // 3. Tools -> System Back returns to Home
        composeTestRule.runOnUiThread { backDispatcher?.onBackPressed() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_screen").assertIsDisplayed()

        // 4. My Money Overview -> Settings subtab -> System Back returns to Overview -> System Back returns to Home
        composeTestRule.onNodeWithTag("nav_item_my_money").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("my_money_subtab_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("profile_tab_screen").assertIsDisplayed()

        composeTestRule.runOnUiThread { backDispatcher?.onBackPressed() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("my_money_overview").assertIsDisplayed()

        composeTestRule.runOnUiThread { backDispatcher?.onBackPressed() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_screen").assertIsDisplayed()
    }

    @Test
    fun `deep links open Reminders, enabled Income Tax calculator, and safely ignore unknown IDs`() {
        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = ThemeMode.LIGHT) {
                NexzyMoneyApp(initialCalculatorId = "income_tax")
            }
        }
        composeTestRule.waitForIdle()
        // Enabled Income Tax opens cleanly via deep link
        composeTestRule.onNodeWithTag("calculator_detail_sheet_${CalculatorType.INCOME_TAX.id}").assertIsDisplayed()
        composeTestRule.onNodeWithTag("income_tax_calculator_view").assertExists()
    }

    @Test
    fun `unknown deep link id safely falls back to Home without crashing`() {
        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = ThemeMode.LIGHT) {
                NexzyMoneyApp(initialCalculatorId = "unknown_nonexistent_calc")
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_screen").assertIsDisplayed()
    }

    @Test
    fun `deep link to emi_reminder opens Reminders and EMI reminder sheet`() {
        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = ThemeMode.LIGHT) {
                NexzyMoneyApp(initialCalculatorId = "emi_reminder")
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_add_emi_reminder").assertExists()
    }

    @Test
    fun `Home screen eliminates duplicate stacked CardMatch banner while preserving Featured shortcut`() {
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

        composeTestRule.onNodeWithTag("home_featured_tile_card_match").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_card_match_entry").assertDoesNotExist()
    }

    @Test
    fun `TopNavBar fits cleanly at 360dp, 393dp, and 432dp widths without clipping action buttons`() {
        var widthDp by mutableStateOf(360.dp)

        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = ThemeMode.LIGHT) {
                Box(modifier = Modifier.width(widthDp).fillMaxHeight()) {
                    TopNavBar(
                        selectedTab = AppNavTab.CALCULATORS,
                        onTabSelected = {},
                        onExploreCalculatorsClick = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        listOf(360.dp, 393.dp, 432.dp).forEach { targetWidth ->
            composeTestRule.runOnUiThread { widthDp = targetWidth }
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("brand_logo_title").assertIsDisplayed()
            composeTestRule.onNodeWithTag("top_bar_theme_toggle_button").assertIsDisplayed()
            composeTestRule.onNodeWithTag("top_bar_security_button").assertIsDisplayed()
            composeTestRule.onNodeWithTag("top_bar_cloud_sync_button").assertIsDisplayed()
            composeTestRule.onNodeWithTag("explore_calculators_cta_top").assertIsDisplayed()
            composeTestRule.onNodeWithTag("top_bar_profile_button").assertIsDisplayed()
        }
    }

    @Test
    fun `CardMatch supports dark theme and back navigation to Home from Step 1`() {
        var returnedHome = false
        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = ThemeMode.DARK) {
                CardMatchScreen(onNavigateHome = { returnedHome = true })
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("card_match_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("card_match_tagline").assertIsDisplayed()
        composeTestRule.onNodeWithTag("card_match_back_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(returnedHome)
    }

    @Test
    fun `Tools Saved Scenarios sheet and My Money Settings & History preserve existing data and controls`() {
        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = ThemeMode.LIGHT) {
                NexzyMoneyApp(themeMode = ThemeMode.LIGHT)
            }
        }
        composeTestRule.waitForIdle()

        // 1. Verify SAVED_PLANS is searchable in Tools and opens inside CalculatorDetailSheet without nested-scroll crash
        composeTestRule.onNodeWithTag("nav_item_tools").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calculator_search_input").performTextInput("Saved Plans")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calc_card_${CalculatorType.SAVED_PLANS.id}")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calculator_detail_sheet_${CalculatorType.SAVED_PLANS.id}").assertIsDisplayed()
        composeTestRule.onNodeWithTag("saved_plans_view").assertExists()
        composeTestRule.onNodeWithTag("close_calculator_sheet").performClick()
        composeTestRule.waitForIdle()

        // 2. Verify My Money -> History preserves search & privacy controls
        composeTestRule.onNodeWithTag("nav_item_my_money").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("my_money_subtab_history").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("history_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("history_search_input").assertExists()

        // 3. Verify My Money -> Settings preserves Account/Guest mode, ThemeMode toggles, Biometric lock & Reminders
        composeTestRule.onNodeWithTag("my_money_subtab_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("profile_account_card").assertExists()
        composeTestRule.onNodeWithTag("profile_cloud_sync_button").assertExists()
        composeTestRule.onNodeWithTag("profile_theme_light").assertExists()
        composeTestRule.onNodeWithTag("profile_theme_dark").assertExists()
        composeTestRule.onNodeWithTag("profile_theme_system").assertExists()
        composeTestRule.onNodeWithTag("profile_tab_screen")
            .performScrollToNode(hasTestTag("profile_reminders_row"))
        composeTestRule.onNodeWithTag("profile_reminders_row").assertExists()
        composeTestRule.onNodeWithTag("profile_tab_screen")
            .performScrollToNode(hasTestTag("profile_security_row"))
        composeTestRule.onNodeWithTag("profile_security_row").assertExists()
    }
}
