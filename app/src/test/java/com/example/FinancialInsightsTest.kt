package com.example

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.TrendingUp
import com.example.model.CalculatorType
import com.example.ui.components.FinancialInsightItem
import org.junit.Assert.*
import org.junit.Test

class FinancialInsightsTest {

    @Test
    fun testFinancialInsightsCompletenessAndValidity() {
        val testInsights = listOf(
            FinancialInsightItem(
                id = "step_up_sip",
                title = "The 10% Annual Step-Up Advantage",
                category = "Investing & SIP",
                readTime = "3 min guide",
                snippet = "Instead of maintaining a static monthly SIP, boosting your contribution by just 10% annually aligns with yearly appraisals and can nearly double your 15-year wealth accumulation at 12% returns.",
                metricHighlight = "+80% Final Wealth",
                metricSubtext = "vs static SIP over 15 yrs",
                relatedGuideId = "step_up_sip",
                relatedGuideTitle = "Why Step-Up SIP Outperforms Normal SIP",
                relatedCalculator = CalculatorType.SIP,
                icon = androidx.compose.material.icons.Icons.Default.TrendingUp,
                accentColor = com.example.ui.theme.EmeraldPrimary,
                keyActionTip = "Action Tip: Automate an annual 10% top-up mandate during your April appraisal cycle."
            ),
            FinancialInsightItem(
                id = "prepayment_math",
                title = "Home Loan: The 1 Extra EMI Rule",
                category = "Debt Acceleration",
                readTime = "4 min guide",
                snippet = "Paying just one additional EMI each year directly knocks principal down before compounding strikes. On a 20-year home loan, this single trick shaves off 5 to 7 years of debt and saves lakhs in cumulative interest.",
                metricHighlight = "Save 5–7 Years",
                metricSubtext = "Cut 30%+ total interest paid",
                relatedGuideId = "prepayment_math",
                relatedGuideTitle = "Home Loan Prepayment: The 1 Extra EMI Trick",
                relatedCalculator = CalculatorType.LOAN_PREPAYMENT,
                icon = androidx.compose.material.icons.Icons.Default.Home,
                accentColor = com.example.ui.theme.CyanAccent,
                keyActionTip = "Action Tip: Allocate your annual Diwali/performance bonus towards principal reduction with 0% penalty."
            ),
            FinancialInsightItem(
                id = "tax_regimes",
                title = "Budget 2024–25 New Regime Sweet Spot",
                category = "Tax Optimization",
                readTime = "4 min guide",
                snippet = "With the increased ₹75,000 standard deduction and Section 87A rebate, annual income up to ₹7.75 Lakh is 100% tax-free under the New Tax Regime. Unless eligible deductions exceed ₹3.75 Lakhs, New Regime wins.",
                metricHighlight = "₹0 Tax ≤ ₹7.75L",
                metricSubtext = "Flat New Regime exemption",
                relatedGuideId = "tax_regimes",
                relatedGuideTitle = "Budget 2024: New vs Old Tax Regime Guide",
                relatedCalculator = CalculatorType.INCOME_TAX,
                icon = androidx.compose.material.icons.Icons.Default.ReceiptLong,
                accentColor = com.example.ui.theme.AmberAccent,
                keyActionTip = "Action Tip: Compare both regimes in the Income Tax calculator before submitting employer declarations."
            ),
            FinancialInsightItem(
                id = "swp_cashflow",
                title = "SWP: Inflation-Beating Retirement Income",
                category = "Retirement & SWP",
                readTime = "3 min guide",
                snippet = "Rather than locking your entire nest egg into fixed deposits that suffer purchasing-power loss, a Systematic Withdrawal Plan allows your corpus to compound in mutual funds while funding regular monthly cash flows.",
                metricHighlight = "Zero Erosion",
                metricSubtext = "When withdrawal rate < returns",
                relatedGuideId = "emergency_fortress",
                relatedGuideTitle = "Building a 6-Month Emergency Fortress & SWP",
                relatedCalculator = CalculatorType.SWP,
                icon = androidx.compose.material.icons.Icons.Default.Savings,
                accentColor = com.example.ui.theme.LimeAccent,
                keyActionTip = "Action Tip: Limit annual SWP withdrawals to 6–8% in a balanced portfolio to safeguard capital indefinitely."
            )
        )

        // Verify count
        assertEquals("Should have exactly 4 actionable insights", 4, testInsights.size)

        // Verify all IDs and categories are non-blank
        testInsights.forEach { item ->
            assertTrue(item.id.isNotBlank())
            assertTrue(item.title.isNotBlank())
            assertTrue(item.category.isNotBlank())
            assertTrue(item.snippet.length > 30)
            assertTrue(item.metricHighlight.isNotBlank())
            assertTrue(item.keyActionTip.startsWith("Action Tip:"))
            assertNotNull(item.relatedCalculator)
            assertTrue(CalculatorType.entries.contains(item.relatedCalculator))
        }

        // Verify unique IDs
        val uniqueIds = testInsights.map { it.id }.toSet()
        assertEquals(4, uniqueIds.size)
    }
}
