package com.example

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import com.example.domain.calculator.IncomeTaxEngine
import com.example.domain.calculator.IncomeTaxInput
import com.example.model.CalculatorType
import com.example.ui.screens.CalculatorDetailSheet
import com.example.ui.screens.IncomeTaxCalculatorView
import com.example.ui.theme.NexzyMoneyTheme
import com.example.utils.ThemeMode
import com.example.utils.PdfGenerator
import com.example.utils.PdfReportData
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

/**
 * UI, accessibility, theme, validation, Tax-Saving Ideas, and PDF export tests
 * for the restored FY 2026-27 Income Tax Calculator.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], shadows = [com.example.shadows.ShadowPdfDocument::class])
class IncomeTaxUiAndPdfTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `CalculatorDetailSheet opens enabled INCOME_TAX in Light mode and displays FY 2026-27 results`() {
        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = ThemeMode.LIGHT) {
                CalculatorDetailSheet(
                    calculatorType = CalculatorType.INCOME_TAX,
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("calculator_unavailable_notice_${CalculatorType.INCOME_TAX.id}").assertDoesNotExist()
        composeTestRule.onNodeWithTag("income_tax_calculator_view").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tax_year_authority_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("standard_calculator_result_card").performScrollTo().assertIsDisplayed()
        // Ask AI must remain disabled on Income Tax until server-side credit gateway exists
        composeTestRule.onNodeWithTag("ask_gemini_analysis_btn").assertDoesNotExist()
    }

    @Test
    fun `Dark mode with 1_35x font scale shows Tax-Saving Ideas prompt and reveals Layer A ideas safely`() {
        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = baseDensity.density, fontScale = 1.35f)
            ) {
                NexzyMoneyTheme(themeMode = ThemeMode.DARK) {
                    CalculatorDetailSheet(
                        calculatorType = CalculatorType.INCOME_TAX,
                        onDismiss = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Want tax-saving ideas according to your income?", substring = true)
            .performScrollTo()
            .assertIsDisplayed()

        composeTestRule.onNodeWithTag("show_tax_saving_ideas_btn")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("tax_saving_ideas_headline").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("tax_saving_layer_b_notice").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("tax_educational_disclaimer").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `Validation error banner appears cleanly when HRA exceeds Gross Salary`() {
        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = ThemeMode.LIGHT) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    IncomeTaxCalculatorView()
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("tax_input_gross_salary").performScrollTo().performTextReplacement("400000")
        composeTestRule.onNodeWithTag("tax_input_hra").performScrollTo().performTextReplacement("500000")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("income_tax_validation_error").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `PDF report builds and exports cleanly to a real PDF file for FY 2026-27 Income Tax`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var capturedReport: PdfReportData? = null

        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = ThemeMode.LIGHT) {
                IncomeTaxCalculatorView(
                    onPdfReportDataReady = { capturedReport = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        assertNotNull("Expected IncomeTaxCalculatorView to emit PdfReportData", capturedReport)
        val result = PdfGenerator.generatePdf(context, capturedReport!!)
        assertTrue("PdfGenerator should succeed", result.isSuccess)
        val file = result.getOrNull()
        assertNotNull("PdfGenerator should return generated PDF file", file)
        assertTrue("Generated PDF file should exist and be non-empty", file!!.exists() && file.length() > 500L)
    }

    @Test
    fun `Engine report matches UI defaults of 15L salaried individual`() {
        val report = IncomeTaxEngine.calculate(
            IncomeTaxInput(
                grossSalary = BigDecimal("1500000"),
                hraExemption = BigDecimal("100000"),
                deduction80C = BigDecimal("150000"),
                deduction80DSelf = BigDecimal("25000")
            )
        )
        assertTrue(report.isValid)
        // New Regime: 15L - 75k = 14.25L -> ₹93,750 + 4% = ₹97,500
        assertEquals(0, BigDecimal("97500.00").compareTo(report.newRegime!!.totalTaxPayable))
    }

    private fun assertEquals(expected: Int, actual: Int) {
        org.junit.Assert.assertEquals(expected, actual)
    }
}
