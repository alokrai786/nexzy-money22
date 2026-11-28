package com.example

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performScrollToNode
import com.example.model.CalculatorType
import com.example.model.ExploreCategory
import com.example.ui.components.CalculatorsFaqSection
import com.example.ui.screens.CalculatorsScreen
import com.example.ui.theme.NexzyMoneyTheme
import com.example.utils.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CalculatorsFaqUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun faqSectionRendersAndExpandsTaxFaqAndLaunchesCalculator() {
        var openedCalculator: CalculatorType? = null

        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = ThemeMode.LIGHT) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    CalculatorsFaqSection(
                        onOpenCalculator = { openedCalculator = it }
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("calculators_faq_section").assertIsDisplayed()
        composeTestRule.onNodeWithText("Frequently Asked Questions").assertIsDisplayed()
        composeTestRule.onNodeWithTag("faq_answer_faq_sip_one_crore").assertIsDisplayed()
        composeTestRule.onNodeWithTag("faq_answer_faq_tax_regime_fy26_27").assertDoesNotExist()

        composeTestRule.onNodeWithTag("faq_item_faq_tax_regime_fy26_27")
            .performScrollTo()
            .performClick()

        composeTestRule.onNodeWithTag("faq_answer_faq_tax_regime_fy26_27")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("faq_open_calculator_faq_tax_regime_fy26_27")
            .performScrollTo()
            .performClick()

        assertEquals(CalculatorType.INCOME_TAX, openedCalculator)
    }

    @Test
    fun faqSectionSupportsExpandAllCollapseAllAndCategoryFilterToggleInDarkMode() {
        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = ThemeMode.DARK) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    CalculatorsFaqSection(
                        onOpenCalculator = {},
                        activeCategory = ExploreCategory.LOANS_EMI
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("faq_item_faq_loan_tenure_vs_emi").assertIsDisplayed()
        composeTestRule.onNodeWithTag("faq_item_faq_tax_regime_fy26_27").assertDoesNotExist()

        composeTestRule.onNodeWithTag("faq_expand_all_button").performClick()
        composeTestRule.onNodeWithTag("faq_answer_faq_loan_tenure_vs_emi").assertIsDisplayed()

        composeTestRule.onNodeWithTag("faq_expand_all_button").performClick()
        composeTestRule.onNodeWithTag("faq_answer_faq_loan_tenure_vs_emi").assertDoesNotExist()

        composeTestRule.onNodeWithTag("faq_filter_toggle_all").performClick()
        composeTestRule.onNodeWithTag("faq_item_faq_tax_regime_fy26_27")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun calculatorsScreenIncludesFaqSectionAndNavigatesToCalculator() {
        var selectedCalculator: CalculatorType? = null

        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = ThemeMode.LIGHT) {
                CalculatorsScreen(
                    onSelectCalculator = { selectedCalculator = it },
                    initialSixCategory = ExploreCategory.BUSINESS_GST
                )
            }
        }

        composeTestRule.onNodeWithTag("calculators_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("calculators_lazy_column")
            .performScrollToKey("calculators_faq_section")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calculators_faq_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("calculators_lazy_column")
            .performScrollToNode(hasTestTag("faq_item_faq_gst_inclusive_exclusive"))
        composeTestRule.onNodeWithTag("faq_item_faq_gst_inclusive_exclusive")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("faq_answer_faq_gst_inclusive_exclusive")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("faq_open_calculator_faq_gst_inclusive_exclusive")
            .performScrollTo()
            .performClick()

        assertEquals(CalculatorType.GST, selectedCalculator)
    }
}
