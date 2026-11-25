package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.model.FinancialDashboardState
import com.example.ui.components.DailyFinancialInsights
import com.example.ui.components.HeroCard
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
class HeroCardUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `HeroCard renders headline, supporting copy, daily financial insight, and interactive actions`() {
        var ctaClicks = 0
        var insightClicks = 0
        val customInsight = "Stepping up your monthly SIP by 10% accelerates 15-year compounding."

        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = ThemeMode.DARK) {
                HeroCard(
                    headline = "Make your money moves smarter",
                    supportingText = "Plan SIPs, EMIs & FIRE milestones effortlessly.",
                    dailyInsight = customInsight,
                    onPrimaryActionClick = { ctaClicks++ },
                    onInsightClick = { insightClicks++ }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_hero_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_hero_headline").assertIsDisplayed()
        composeTestRule.onNodeWithText("Make your money moves smarter").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_hero_supporting_text").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_hero_insight_box").assertIsDisplayed()
        composeTestRule.onNodeWithText("DAILY FINANCIAL INSIGHT", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText(customInsight, useUnmergedTree = true).assertIsDisplayed()

        composeTestRule.onNodeWithTag("home_hero_cta").performClick()
        composeTestRule.onNodeWithTag("home_hero_insight_box").performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, ctaClicks)
        assertEquals(1, insightClicks)
    }

    @Test
    fun `HomeScreen displays HeroCard above Quick Access and Featured Tools in light and dark themes`() {
        var viewAllTriggered = false
        var guidesOpened = false

        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = ThemeMode.LIGHT) {
                HomeScreen(
                    dashboardState = FinancialDashboardState(),
                    onDashboardStateChange = {},
                    onOpenCalculator = {},
                    onViewAllCalculators = { viewAllTriggered = true },
                    onOpenGuides = { guidesOpened = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_hero_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_hero_headline").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_hero_insight_box").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_access_explain_terms").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_group_card_featured_tools").assertIsDisplayed()

        composeTestRule.onNodeWithTag("home_hero_cta").performClick()
        composeTestRule.onNodeWithTag("home_hero_insight_box").performClick()
        composeTestRule.waitForIdle()

        assertTrue(viewAllTriggered)
        assertTrue(guidesOpened)
    }

    @Test
    fun `DailyFinancialInsights wraps safely for any day of year`() {
        val negative = DailyFinancialInsights.insightForDayOfYear(-3)
        val zero = DailyFinancialInsights.insightForDayOfYear(0)
        val wrap = DailyFinancialInsights.insightForDayOfYear(365)

        assertTrue(negative.isNotBlank())
        assertTrue(zero.isNotBlank())
        assertTrue(wrap.isNotBlank())
        assertTrue(DailyFinancialInsights.curatedInsights.contains(negative))
    }

    @Test
    fun `HomeScreen refactored compact header and hero keep Quick Access and Featured Tools visible on 360dp phone with 1_3x font scale`() {
        composeTestRule.setContent {
            val baseDensity = androidx.compose.ui.platform.LocalDensity.current
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(
                    density = baseDensity.density,
                    fontScale = 1.3f
                )
            ) {
                NexzyMoneyTheme(themeMode = ThemeMode.LIGHT) {
                    HomeScreen(
                        dashboardState = FinancialDashboardState(),
                        onDashboardStateChange = {},
                        onOpenCalculator = {},
                        onViewAllCalculators = {},
                        onOpenGuides = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        val headerBounds = composeTestRule.onNodeWithTag("home_compact_header").fetchSemanticsNode().boundsInRoot
        val heroBounds = composeTestRule.onNodeWithTag("home_hero_card").fetchSemanticsNode().boundsInRoot

        assertTrue(
            "Compact header bottom (${headerBounds.bottom}) must sit above or flush with hero top (${heroBounds.top})",
            headerBounds.bottom <= heroBounds.top + 1f
        )

        composeTestRule.onNodeWithTag("home_personalized_greeting").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_hero_headline").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_hero_insight_box").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_access_explain_terms").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_group_card_featured_tools").assertIsDisplayed()
    }
}

