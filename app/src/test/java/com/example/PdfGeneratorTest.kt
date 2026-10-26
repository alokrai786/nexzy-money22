package com.example

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.ui.components.ResultBreakdownItem
import com.example.ui.components.ResultMetricChip
import com.example.ui.components.StandardResultData
import com.example.utils.PdfGenerator
import com.example.utils.PdfReportData
import com.example.utils.PdfReportItem
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PdfGeneratorTest {

    @Test
    fun `test PdfGenerator generates valid non-empty PDF from StandardResultData`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val calculatorData = StandardResultData(
            calculatorTitle = "Retirement Planning Engine",
            category = "Investing & Wealth",
            primaryResultLabel = "Projected Retirement Corpus",
            primaryResultValue = "₹4.85 Crore",
            primaryResultSubValue = "Achieved at Age 58",
            breakdownItems = listOf(
                ResultBreakdownItem("Total Projected Investment", "₹1.20 Crore", Color(0xFF10B981)),
                ResultBreakdownItem("Compound Growth Accrued", "₹3.65 Crore", Color(0xFFA3E635), isPrimaryHighlight = true)
            ),
            metricChips = listOf(
                ResultMetricChip("Monthly Contribution", "₹35,000 /mo"),
                ResultMetricChip("Inflation Rate", "6.0% p.a.")
            ),
            goalStatement = "Achieve full financial independence by 2038",
            planSummaryText = "Systematic Step-Up equity allocation with annual index rebalancing",
            additionalNotes = listOf(
                "Assumes 12.5% equity CAGR over 20-year horizon.",
                "Tax efficiency modeled as per LTCG Section 112A."
            ),
            progressionHeaders = listOf("Year", "Invested (₹)", "Interest (₹)", "Ending Corpus (₹)"),
            progressionRows = listOf(
                listOf("Year 1", "₹4,20,000", "₹52,500", "₹4,72,500"),
                listOf("Year 5", "₹21,00,000", "₹6,80,000", "₹27,80,000"),
                listOf("Year 10", "₹42,00,000", "₹32,50,000", "₹74,50,000")
            )
        )

        val result = PdfGenerator.generatePdf(
            context = context,
            data = calculatorData,
            userEmail = "investor@example.com",
            userMobile = "+91 98765 43210"
        )

        assertTrue("generatePdf with StandardResultData must succeed", result.isSuccess)
        val file: File? = result.getOrNull()
        assertNotNull("Generated PDF file should not be null", file)
        assertTrue("PDF file must exist on disk", file!!.exists())
        assertTrue("PDF file must have content (> 1KB)", file.length() > 1024)
        assertTrue("Filename should contain calculator title", file.name.contains("Retirement_Planning_Engine"))
    }

    @Test
    fun `test PdfGenerator mapCalculatorDataToReport maps fields faithfully`() {
        val calculatorData = StandardResultData(
            calculatorTitle = "FIRE Calculator",
            category = "Investing & Wealth",
            primaryResultLabel = "FIRE Number",
            primaryResultValue = "₹3.50 Crore",
            breakdownItems = listOf(
                ResultBreakdownItem("Lean FIRE", "₹2.20 Crore", Color.Cyan),
                ResultBreakdownItem("Fat FIRE", "₹5.00 Crore", Color.Magenta)
            ),
            metricChips = listOf(
                ResultMetricChip("Safe Withdrawal Rate", "4.0%")
            ),
            goalStatement = "Reach FIRE by age 42",
            planSummaryText = "Accumulate 25x annual expenses",
            additionalNotes = listOf("Rule of 25 multiplier applied")
        )

        val reportData = PdfGenerator.mapCalculatorDataToReport(
            data = calculatorData,
            userEmail = "fire@test.com",
            userMobile = "9999999999"
        )

        assertEquals("FIRE Calculator", reportData.calculatorTitle)
        assertEquals("Investing & Wealth", reportData.category)
        assertEquals("fire@test.com", reportData.userEmail)
        assertEquals("9999999999", reportData.userMobile)
        assertTrue(reportData.summaryMetrics.any { it.label == "FIRE Number" && it.value == "₹3.50 Crore" })
        assertTrue(reportData.summaryMetrics.any { it.label == "Lean FIRE" && it.value == "₹2.20 Crore" })
        assertTrue(reportData.summaryMetrics.any { it.label == "Safe Withdrawal Rate" && it.value == "4.0%" })
        assertTrue(reportData.additionalNotes.any { it.contains("Reach FIRE by age 42") })
    }

    @Test
    fun `test PdfGenerator generates valid PDF from direct PdfReportData`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val reportData = PdfReportData(
            calculatorTitle = "Home Loan EMI Simulator",
            category = "Loans & Taxes",
            userEmail = "borrower@example.com",
            userMobile = "8888888888",
            summaryMetrics = listOf(
                PdfReportItem("Monthly EMI", "₹42,500", isHighlight = true),
                PdfReportItem("Principal Amount", "₹50,00,000"),
                PdfReportItem("Total Interest Payable", "₹32,45,000")
            ),
            additionalNotes = listOf("Calculated at 8.5% p.a. for 20 years tenure."),
            tableHeaders = listOf("Year", "Principal", "Interest", "Balance"),
            tableRows = listOf(
                listOf("Year 1", "₹1,20,000", "₹4,20,000", "₹48,80,000"),
                listOf("Year 2", "₹1,32,000", "₹4,08,000", "₹47,48,000")
            )
        )

        val result = PdfGenerator.generatePdf(context, reportData)
        assertTrue(result.isSuccess)
        val file = result.getOrNull()
        assertNotNull(file)
        assertTrue(file!!.exists())
        assertTrue(file.length() > 1024)
    }
}
