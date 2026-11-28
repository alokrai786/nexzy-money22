package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.model.CalculatorType
import com.example.model.ExploreCategory
import com.example.model.FinancialDashboardState
import com.example.security.FirebaseAppCheckManager
import com.example.ui.screens.CalculatorsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.NexzyMoneyTheme
import com.example.utils.ThemeMode
import com.google.firebase.FirebaseApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w393dp-h851dp-xxhdpi")
class HomeRedesignNavigationUiTest {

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
    fun `home screen renders Explore Calculators 2x3 six-category grid between Daily Financial Insight and Saved Goals and Plans`() {
        val clickedCategories = mutableListOf<ExploreCategory>()

        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = ThemeMode.LIGHT) {
                HomeScreen(
                    dashboardState = FinancialDashboardState(),
                    onDashboardStateChange = {},
                    onOpenCalculator = {},
                    onViewAllCalculators = {},
                    onOpenCategory = { clickedCategories.add(it) },
                    onOpenGuides = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Header, greeting, Daily Financial Insight banner
        composeTestRule.onNodeWithTag("home_compact_header").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_personalized_greeting").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_hero_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_hero_insight_box").assertIsDisplayed()

        // Explore Calculators heading & 6 category cards
        composeTestRule.onNodeWithTag("home_explore_calculators_heading").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_category_grid").assertIsDisplayed()

        ExploreCategory.entries.forEach { category ->
            composeTestRule.onNodeWithTag("home_main_lazy_column")
                .performScrollToNode(hasTestTag("home_category_card_${category.id}"))
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("home_category_card_${category.id}")
                .assertIsDisplayed()
                .assertHeightIsAtLeast(48.dp)
                .performClick()
        }
        composeTestRule.waitForIdle()
        assertEquals(ExploreCategory.entries, clickedCategories)

        // Verify Explore Calculators appears immediately below Daily Financial Insight banner
        composeTestRule.onNodeWithTag("home_main_lazy_column")
            .performScrollToNode(hasTestTag("home_hero_card"))
        composeTestRule.waitForIdle()
        val insightBounds = composeTestRule.onNodeWithTag("home_hero_insight_box").fetchSemanticsNode().boundsInRoot
        val exploreHeadingBounds = composeTestRule.onNodeWithTag("home_explore_calculators_heading").fetchSemanticsNode().boundsInRoot
        assertTrue(exploreHeadingBounds.top >= insightBounds.bottom)

        // Verify Saved Goals & Plans appears immediately below the 6 category cards
        composeTestRule.onNodeWithTag("home_main_lazy_column")
            .performScrollToNode(hasTestTag("home_goals_plans_snapshot"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_goals_plans_snapshot").assertIsDisplayed()

        val gridBounds = composeTestRule.onNodeWithTag("home_category_grid").fetchSemanticsNode().boundsInRoot
        val goalsBounds = composeTestRule.onNodeWithTag("home_goals_plans_snapshot").fetchSemanticsNode().boundsInRoot
        assertTrue(goalsBounds.top >= gridBounds.bottom)

        // Verify 2-column x 3-row coordinates for the 6 cards
        val row1Left = composeTestRule.onNodeWithTag("home_category_card_genz_finance").fetchSemanticsNode().boundsInRoot
        val row1Right = composeTestRule.onNodeWithTag("home_category_card_loans_emi").fetchSemanticsNode().boundsInRoot
        val row2Left = composeTestRule.onNodeWithTag("home_category_card_sip_mutual_funds").fetchSemanticsNode().boundsInRoot
        val row2Right = composeTestRule.onNodeWithTag("home_category_card_tax_salary").fetchSemanticsNode().boundsInRoot
        val row3Left = composeTestRule.onNodeWithTag("home_category_card_retirement_insurance").fetchSemanticsNode().boundsInRoot
        val row3Right = composeTestRule.onNodeWithTag("home_category_card_business_gst").fetchSemanticsNode().boundsInRoot

        assertTrue(row1Right.left > row1Left.right)
        assertTrue(row2Right.left > row2Left.right)
        assertTrue(row3Right.left > row3Left.right)
        assertTrue(row2Left.top > row1Left.bottom)
        assertTrue(row3Left.top > row2Left.bottom)
    }

    @Test
    fun `bottom navigation switches across Home, Calculators, Card Compare, and Loan Explainer and category tap filters Calculators`() {
        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = ThemeMode.LIGHT) {
                NexzyMoneyApp(themeMode = ThemeMode.LIGHT)
            }
        }
        composeTestRule.waitForIdle()

        // 4 approved bottom nav tabs exist
        composeTestRule.onNodeWithTag("nav_item_home").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_item_calculators").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_item_card_compare").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_item_loan_explainer").assertIsDisplayed()

        // Tapping a category card on Home opens CalculatorsScreen filtered to that category
        composeTestRule.onNodeWithTag("home_main_lazy_column")
            .performScrollToNode(hasTestTag("home_category_card_genz_finance"))
        composeTestRule.onNodeWithTag("home_category_card_genz_finance").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("calculators_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("calculators_screen_title").assertIsDisplayed()
        composeTestRule.onNodeWithText("GenZ Finance").assertIsDisplayed()
        composeTestRule.onNodeWithTag("calc_card_${CalculatorType.ONE_CRORE_GOAL.id}").performScrollTo().assertIsDisplayed()

        // Switch across Card Compare and Loan Explainer tabs
        composeTestRule.onNodeWithTag("nav_item_card_compare").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("card_match_screen").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_item_loan_explainer").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_loan_card_terms_explainer").assertExists()

        // Back to Calculators (resets to all 6 categories)
        composeTestRule.onNodeWithTag("nav_item_calculators").performClick()
        composeTestRule.waitForIdle()
        ExploreCategory.entries.forEach { cat ->
            composeTestRule.onNodeWithTag("explore_category_chip_${cat.id}").assertExists()
        }

        // Return Home
        composeTestRule.onNodeWithTag("nav_item_home").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_screen").assertIsDisplayed()
    }

    @Test
    fun `responsive widths 360dp 393dp 412dp and 1_35x font scale in Dark mode render without clipping`() {
        var widthDp by mutableStateOf(360.dp)

        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = baseDensity.density, fontScale = 1.35f)
            ) {
                NexzyMoneyTheme(themeMode = ThemeMode.DARK) {
                    Box(modifier = Modifier.width(widthDp).fillMaxHeight()) {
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
        }
        composeTestRule.waitForIdle()

        listOf(360.dp, 393.dp, 412.dp).forEach { targetWidth ->
            composeTestRule.runOnUiThread { widthDp = targetWidth }
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("home_explore_calculators_heading").assertIsDisplayed()
            ExploreCategory.entries.forEach { category ->
                composeTestRule.onNodeWithTag("home_main_lazy_column")
                    .performScrollToNode(hasTestTag("home_category_card_${category.id}"))
                composeTestRule.onNodeWithTag("home_category_card_${category.id}").assertIsDisplayed()
            }
        }
    }

    @Test
    fun `CalculatorsScreen exposes all 6 categories and opens calculators properly`() {
        var selectedCalc: CalculatorType? = null
        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = ThemeMode.LIGHT) {
                CalculatorsScreen(
                    onSelectCalculator = { selectedCalc = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("explore_category_chip_business_gst").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calc_card_${CalculatorType.GST.id}").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(CalculatorType.GST, selectedCalc)
    }
}
