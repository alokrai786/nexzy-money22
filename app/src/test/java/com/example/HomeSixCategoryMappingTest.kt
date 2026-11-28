package com.example

import com.example.model.CalculatorType
import com.example.model.ExploreCategory
import com.example.ui.components.AppNavTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-JVM verification of Prompt 8D's 6-category taxonomy across all 45 calculators
 * and approved navigation tab titles.
 */
class HomeSixCategoryMappingTest {

    @Test
    fun `six approved categories appear in exact order with exact 45 calculator counts`() {
        val grouped = CalculatorType.groupedForSixCategories(includeDisabled = false)
        assertEquals(6, grouped.size)

        val expectedOrder = listOf(
            ExploreCategory.GENZ_FINANCE to "GenZ Finance",
            ExploreCategory.LOANS_EMI to "Loans & EMI",
            ExploreCategory.SIP_MUTUAL_FUNDS to "SIP & Mutual Funds",
            ExploreCategory.TAX_SALARY to "Tax & Salary",
            ExploreCategory.RETIREMENT_INSURANCE to "Retirement & Insurance",
            ExploreCategory.BUSINESS_GST to "Business & GST"
        )
        assertEquals(
            expectedOrder.map { it.first to it.second },
            grouped.map { it.first to it.first.title }
        )

        val expectedCounts = mapOf(
            ExploreCategory.GENZ_FINANCE to 8,
            ExploreCategory.LOANS_EMI to 8,
            ExploreCategory.SIP_MUTUAL_FUNDS to 10,
            ExploreCategory.TAX_SALARY to 9,
            ExploreCategory.RETIREMENT_INSURANCE to 7,
            ExploreCategory.BUSINESS_GST to 3
        )
        grouped.forEach { (category, calculators) ->
            assertEquals(
                "Count mismatch for ${category.title}",
                expectedCounts[category],
                calculators.size
            )
        }
        assertEquals(45, grouped.sumOf { it.second.size })
    }

    @Test
    fun `every category contains the exact Prompt 8C and 8D calculators with zero duplicates or 50_30_20`() {
        assertEquals(45, CalculatorType.entries.size)
        assertEquals(45, CalculatorType.enabledCalculators.size)
        assertEquals(32, CalculatorType.enabledGridCalculators.size)
        assertEquals(13, CalculatorType.enabledCalculators.count { !it.isGridCalculator })

        // Confirm no 50/30/20 calculator was invented
        assertFalse(
            CalculatorType.entries.any {
                it.id.contains("50_30_20", ignoreCase = true) ||
                    it.title.contains("50/30/20", ignoreCase = true)
            }
        )

        assertEquals(
            listOf(
                CalculatorType.ONE_CRORE_GOAL,
                CalculatorType.CROREPATI_SIP,
                CalculatorType.SAVINGS_GOAL_TRACKER,
                CalculatorType.HEALTH_SCORE,
                CalculatorType.RULE_OF_72_114,
                CalculatorType.CURRENCY_CONVERTER,
                CalculatorType.RENT_VS_BUY,
                CalculatorType.SAVED_PLANS
            ),
            CalculatorType.orderedForExploreCategory(ExploreCategory.GENZ_FINANCE)
        )
        assertEquals(ExploreCategory.GENZ_FINANCE, CalculatorType.ONE_CRORE_GOAL.exploreCategory)
        assertEquals("one_crore", CalculatorType.ONE_CRORE_GOAL.id)

        assertEquals(
            listOf(
                CalculatorType.HOME_LOAN_EMI,
                CalculatorType.PERSONAL_LOAN,
                CalculatorType.CAR_LOAN,
                CalculatorType.LOAN_PREPAYMENT,
                CalculatorType.LOAN_SWITCH,
                CalculatorType.DEBT_AVALANCHE_SNOWBALL,
                CalculatorType.GOLD_LOAN,
                CalculatorType.EMI_REMINDER
            ),
            CalculatorType.orderedForExploreCategory(ExploreCategory.LOANS_EMI)
        )

        assertEquals(
            listOf(
                CalculatorType.SIP,
                CalculatorType.STEP_UP_SIP,
                CalculatorType.SWP,
                CalculatorType.LUMPSUM,
                CalculatorType.CAGR,
                CalculatorType.FD,
                CalculatorType.RD,
                CalculatorType.STOCK_AVERAGE,
                CalculatorType.STOCK_PROFIT_LOSS,
                CalculatorType.DIVIDEND_INCOME
            ),
            CalculatorType.orderedForExploreCategory(ExploreCategory.SIP_MUTUAL_FUNDS)
        )

        assertEquals(
            listOf(
                CalculatorType.INCOME_TAX,
                CalculatorType.HRA,
                CalculatorType.CAPITAL_GAINS,
                CalculatorType.CRYPTO_TAX,
                CalculatorType.CTC_INHAND,
                CalculatorType.SALARY_HIKE,
                CalculatorType.JOB_OFFER_COMPARE,
                CalculatorType.GRATUITY,
                CalculatorType.BONUS
            ),
            CalculatorType.orderedForExploreCategory(ExploreCategory.TAX_SALARY)
        )

        assertEquals(
            listOf(
                CalculatorType.RETIREMENT,
                CalculatorType.FIRE_ENGINE,
                CalculatorType.NPS,
                CalculatorType.NPS_VATSALYA,
                CalculatorType.EPF,
                CalculatorType.PPF,
                CalculatorType.SSY
            ),
            CalculatorType.orderedForExploreCategory(ExploreCategory.RETIREMENT_INSURANCE)
        )

        assertEquals(
            listOf(
                CalculatorType.GST,
                CalculatorType.GOLD_JEWELLERY,
                CalculatorType.STOCK_BROKERAGE
            ),
            CalculatorType.orderedForExploreCategory(ExploreCategory.BUSINESS_GST)
        )

        val flattened = CalculatorType.groupedForSixCategories(includeDisabled = true).flatMap { it.second }
        assertEquals(45, flattened.size)
        assertEquals(CalculatorType.entries.toSet(), flattened.toSet())
        CalculatorType.entries.forEach { calc ->
            assertTrue(
                "${calc.name} exploreCategory mismatch",
                CalculatorType.orderedForExploreCategory(calc.exploreCategory, includeDisabled = true).contains(calc)
            )
        }
    }

    @Test
    fun `navigation tab labels match Prompt 8D bottom bar requirements`() {
        assertEquals("Home", AppNavTab.HOME.title)
        assertEquals("Calculators", AppNavTab.CALCULATORS.title)
        assertEquals("Card Compare", AppNavTab.CARD_MATCH.title)
        assertEquals("Loan Explainer", AppNavTab.LOAN_CARD_EXPLAINER.title)
    }
}
