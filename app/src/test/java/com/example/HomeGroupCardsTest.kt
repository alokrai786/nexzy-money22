package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import com.example.model.CalculatorType
import com.example.model.FinancialDashboardState
import com.example.model.HomeCalculatorCategory
import com.example.ui.components.GroupCard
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
class HomeGroupCardsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `every calculator belongs to exactly one HomeCalculatorCategory and has shortName up to 14 chars`() {
        val allRegistered = CalculatorType.entries
        val groupedAll = CalculatorType.groupedForHome(includeDisabled = true)

        // Categories must be sorted strictly by sortOrder and never include empty buckets
        val sortOrders = groupedAll.map { it.first.sortOrder }
        assertEquals(sortOrders.sorted(), sortOrders)
        assertTrue(groupedAll.all { it.second.isNotEmpty() })

        // Flatten grouped entries: every calculator must appear exactly once
        val flattened = groupedAll.flatMap { it.second }
        assertEquals("Every calculator must belong to exactly one category", allRegistered.size, flattened.size)
        assertEquals("No duplicate calculators across categories", allRegistered.toSet(), flattened.toSet())

        // Every calculator must have a non-blank shortName <= 14 characters
        allRegistered.forEach { calc ->
            assertTrue("${calc.name} shortName must not be blank", calc.shortName.isNotBlank())
            assertTrue(
                "${calc.name} shortName '${calc.shortName}' exceeds 14 chars (${calc.shortName.length})",
                calc.shortName.length <= 14
            )
        }

        // Enabled registry grouping matches enabledCalculators count exactly
        val groupedEnabled = CalculatorType.groupedForHome(includeDisabled = false)
        assertEquals(
            CalculatorType.enabledCalculators.size,
            groupedEnabled.sumOf { it.second.size }
        )
    }

    @Test
    fun `home screen renders Featured Tools plus all registry category tiles when expanded and supports long-press favorite`() {
        var openedTermsExplainer = false
        val openedCalculators = mutableListOf<CalculatorType>()
        val toggledFavorites = mutableListOf<String>()

        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = ThemeMode.LIGHT) {
                HomeScreen(
                    dashboardState = FinancialDashboardState(),
                    onDashboardStateChange = {},
                    onOpenCalculator = { openedCalculators.add(it) },
                    onViewAllCalculators = {},
                    onOpenGuides = {},
                    favoriteIds = setOf(CalculatorType.SIP.id),
                    onToggleFavorite = { toggledFavorites.add(it) },
                    onOpenLoanCardExplainer = { openedTermsExplainer = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        // 1. Featured Tools group card with all 3 tiles and NEW badge
        composeTestRule.onNodeWithTag("home_group_card_featured_tools").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_featured_tile_explain_terms").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_featured_tile_explain_terms_badge", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_featured_tile_fire_engine").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_featured_tile_debt_snowball").assertIsDisplayed()

        // Tapping each Featured Tools tile invokes the existing route callback
        composeTestRule.onNodeWithTag("home_featured_tile_explain_terms").performClick()
        composeTestRule.onNodeWithTag("home_featured_tile_fire_engine").performClick()
        composeTestRule.onNodeWithTag("home_featured_tile_debt_snowball").performClick()
        composeTestRule.waitForIdle()

        assertTrue(openedTermsExplainer)
        assertEquals(
            listOf(CalculatorType.FIRE_ENGINE, CalculatorType.DEBT_AVALANCHE_SNOWBALL),
            openedCalculators
        )

        // 2. Verify every non-empty category group renders and expanding reveals all registry tiles
        val enabledGroups = CalculatorType.groupedForHome(includeDisabled = false)
        var verifiedRegistryTileCount = 0

        enabledGroups.forEach { (category, calculators) ->
            val cardTag = "home_group_card_${category.name}"
            composeTestRule.onNodeWithTag("home_main_lazy_column")
                .performScrollToNode(hasTestTag(cardTag))
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag(cardTag).assertIsDisplayed()

            // Categories with > 8 items initially collapse and expand in place via View all (N)
            if (calculators.size > 8) {
                val expandTag = "home_group_expand_${category.name}"
                composeTestRule.onNodeWithTag(expandTag).assertIsDisplayed()
                composeTestRule.onNodeWithTag(expandTag).performClick()
                composeTestRule.waitForIdle()
            }

            calculators.forEach { calc ->
                val tileTag = "home_grid_tile_${calc.id}"
                composeTestRule.onNodeWithTag(tileTag).assertExists()
                verifiedRegistryTileCount++
            }
        }

        // Rendered registry tiles equal enabled registry count (plus the 3 Featured Tools tiles above)
        assertEquals(CalculatorType.enabledCalculators.size, verifiedRegistryTileCount)
        assertEquals(CalculatorType.enabledCalculators.size + 3, verifiedRegistryTileCount + 3)

        // 3. Long-press on a calculator tile toggles pin-to-Favorites
        composeTestRule.onNodeWithTag("home_main_lazy_column")
            .performScrollToNode(hasTestTag("home_group_card_${HomeCalculatorCategory.LOANS_EMI.name}"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_grid_tile_${CalculatorType.HOME_LOAN_EMI.id}")
            .performTouchInput { longClick() }
        composeTestRule.waitForIdle()

        assertTrue(
            "Expected long-press to trigger pin-to-Favorites",
            toggledFavorites.contains(CalculatorType.HOME_LOAN_EMI.id)
        )
    }

    @Test
    fun `GroupCard renders first 8 calculators in 4-column grid and expands on View all click`() {
        val sampleList = CalculatorType.groupedForHome(includeDisabled = false)
            .first { it.second.size > 8 }
            .second
        var clickedCalc: CalculatorType? = null

        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = ThemeMode.LIGHT) {
                GroupCard(
                    title = "Sample Category",
                    subtitle = "Sample subtitle",
                    calculators = sampleList,
                    cardTestTag = "test_group_card",
                    expandTestTag = "test_group_expand",
                    onCalculatorClick = { clickedCalc = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Sample Category").assertIsDisplayed()
        composeTestRule.onNodeWithText("Sample subtitle").assertIsDisplayed()
        composeTestRule.onNodeWithText("View all (${sampleList.size})").assertIsDisplayed()

        // First 8 rendered, 9th collapsed until expanded
        composeTestRule.onNodeWithTag("home_grid_tile_${sampleList[7].id}").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_grid_tile_${sampleList[8].id}").assertDoesNotExist()

        // Tap View all -> expands smoothly to show remaining items
        composeTestRule.onNodeWithTag("test_group_expand").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Show less").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_grid_tile_${sampleList[8].id}").assertIsDisplayed()

        composeTestRule.onNodeWithTag("home_grid_tile_${sampleList[8].id}").performClick()
        assertEquals(sampleList[8], clickedCalc)
    }
}
