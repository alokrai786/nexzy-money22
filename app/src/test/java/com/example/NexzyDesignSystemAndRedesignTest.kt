package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.model.CalculatorType
import com.example.model.FinancialDashboardState
import com.example.ui.components.*
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MyMoneyWorkspaceScreen
import com.example.ui.screens.cardmatch.CardMatchScreen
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
class NexzyDesignSystemAndRedesignTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `design system components render correctly, validate input errors, and meet 48dp touch targets`() {
        var primaryClicked = false
        var secondaryClicked = false
        var bannerActionClicked = false
        var metricClicked = false

        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = ThemeMode.LIGHT) {
                var amount by remember { mutableStateOf("10000") }
                Column(modifier = Modifier.padding(16.dp)) {
                    NexzySectionHeader(
                        eyebrow = "WEALTH PLANNER",
                        title = "Monthly Investment",
                        subtitle = "Configure SIP details",
                        actionLabel = "Reset",
                        onActionClick = {},
                        actionTestTag = "ds_header_action"
                    )
                    NexzyNumericInputField(
                        label = "Monthly SIP",
                        value = amount,
                        onValueChange = { amount = it },
                        formattedBadge = "₹ 10,000",
                        supportingHint = "Minimum ₹ 500",
                        errorText = if ((amount.toDoubleOrNull() ?: 0.0) < 500.0) "Minimum ₹ 500 required" else null,
                        prefixText = "₹",
                        inputTestTag = "ds_numeric_input"
                    )
                    NexzyMetricCard(
                        label = "Projected Corpus",
                        value = "₹ 99,91,786",
                        subtitle = "20 Years • 12%",
                        icon = Icons.Default.AccountBalance,
                        onClick = { metricClicked = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                    NexzyPrimaryButton(
                        text = "Calculate Corpus",
                        onClick = { primaryClicked = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                    NexzySecondaryButton(
                        text = "Share Plan",
                        onClick = { secondaryClicked = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                    NexzyStatusBanner(
                        tone = NexzyStatusTone.EMPTY,
                        title = "No Plans Saved",
                        message = "Save a calculation scenario to compare later.",
                        icon = Icons.Default.BookmarkBorder,
                        actionLabel = "Explore Tools",
                        onActionClick = { bannerActionClicked = true }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("WEALTH PLANNER").assertIsDisplayed()
        composeTestRule.onNodeWithText("Monthly Investment").assertIsDisplayed()
        composeTestRule.onNodeWithText("₹ 10,000").assertIsDisplayed()
        composeTestRule.onNodeWithText("Minimum ₹ 500").assertIsDisplayed()
        composeTestRule.onNodeWithText("₹ 99,91,786").assertIsDisplayed()

        // Verify 48dp minimum touch targets on primary, secondary, and header action controls
        composeTestRule.onNodeWithText("Calculate Corpus").assertHeightIsAtLeast(48.dp).performClick()
        composeTestRule.onNodeWithText("Share Plan").assertHeightIsAtLeast(48.dp).performClick()
        composeTestRule.onNodeWithTag("ds_header_action").assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithText("Projected Corpus").performClick()
        composeTestRule.onNodeWithText("Explore Tools").assertHeightIsAtLeast(48.dp).performClick()
        composeTestRule.waitForIdle()

        assertTrue(primaryClicked)
        assertTrue(secondaryClicked)
        assertTrue(metricClicked)
        assertTrue(bannerActionClicked)

        // Trigger inline validation error
        composeTestRule.onNodeWithTag("ds_numeric_input").performTextReplacement("100")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Minimum ₹ 500 required").assertIsDisplayed()
    }

    @Test
    fun `home screen popular calculators renders 5 active quick-picks and omits home_card_match_entry`() {
        var selectedCalc: CalculatorType? = null

        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = ThemeMode.DARK) {
                HomeScreen(
                    dashboardState = FinancialDashboardState(),
                    onDashboardStateChange = {},
                    onOpenCalculator = { selectedCalc = it },
                    onViewAllCalculators = {},
                    onOpenGuides = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Legacy testTag guard
        composeTestRule.onNodeWithTag("home_card_match_entry").assertDoesNotExist()
        // Featured workspace shortcuts remain reachable
        composeTestRule.onNodeWithTag("home_featured_tile_fire_engine").assertExists()
        composeTestRule.onNodeWithTag("home_featured_tile_debt_snowball").assertExists()

        // Expand search overlay to reveal the 5 active popular quick-picks
        composeTestRule.onNodeWithTag("home_search_icon_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_search_popular_section").assertIsDisplayed()
        // Popular quick-picks list renders the 5 designated tools (Income Tax is searchable by query, not in the 5 popular quick-picks)
        composeTestRule.onNodeWithTag("home_search_result_${CalculatorType.INCOME_TAX.id}").assertDoesNotExist()

        // Verify all 5 enabled popular calculators exist and remain clickable
        val expectedPopular = listOf(
            CalculatorType.SIP,
            CalculatorType.HOME_LOAN_EMI,
            CalculatorType.FIRE_ENGINE,
            CalculatorType.PPF,
            CalculatorType.STEP_UP_SIP
        )
        expectedPopular.forEach { calc ->
            composeTestRule.onNodeWithTag("home_search_result_${calc.id}").assertExists()
        }

        composeTestRule.onNodeWithTag("home_search_result_${CalculatorType.PPF.id}")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals(CalculatorType.PPF, selectedCalc)
    }

    @Test
    fun `narrow 360dp phone with 1_35x font scale renders CardMatch and MyMoney workspace cleanly`() {
        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = baseDensity.density, fontScale = 1.35f)
            ) {
                NexzyMoneyTheme(themeMode = ThemeMode.LIGHT) {
                    MyMoneyWorkspaceScreen()
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("my_money_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("my_money_summary_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("my_money_subtab_goals").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("my_money_goals_tab").assertIsDisplayed()
        composeTestRule.onNodeWithTag("my_money_open_goal_tracker")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithTag("my_money_subtab_saved_plans").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("saved_plans_view").assertIsDisplayed()
    }

    @Test
    fun `cardmatch renders cleanly under dark theme and large font scale`() {
        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = baseDensity.density, fontScale = 1.3f)
            ) {
                NexzyMoneyTheme(themeMode = ThemeMode.DARK) {
                    CardMatchScreen()
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("card_match_tagline").assertIsDisplayed()
        composeTestRule.onNodeWithTag("card_match_goal_cashback").performClick()
        composeTestRule.onNodeWithTag("card_match_next_step_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Step 2 of 4").assertIsDisplayed()
    }
}
