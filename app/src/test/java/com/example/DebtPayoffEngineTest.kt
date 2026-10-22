package com.example

import com.example.utils.DebtItem
import com.example.utils.DebtPayoffEngine
import com.example.utils.DebtRepaymentStrategy
import org.junit.Assert.*
import org.junit.Test

/**
 * Deterministic unit tests for Debt Avalanche vs Snowball Repayment Engine.
 */
class DebtPayoffEngineTest {

    @Test
    fun testEmptyDebtsSimulation() {
        val result = DebtPayoffEngine.simulate(
            debts = emptyList(),
            extraMonthlyPayment = 5000.0,
            strategy = DebtRepaymentStrategy.AVALANCHE
        )
        assertEquals(0, result.totalMonths)
        assertEquals(0.0, result.totalInterestPaid, 0.001)
        assertTrue(result.isFeasible)
        assertTrue(result.milestones.isEmpty())
    }

    @Test
    fun testSingleDebtProducesIdenticalResults() {
        val singleDebt = listOf(
            DebtItem(
                name = "Car Loan",
                balance = 100000.0,
                interestRate = 10.0,
                minimumPayment = 3000.0
            )
        )

        val avalanche = DebtPayoffEngine.simulate(singleDebt, 2000.0, DebtRepaymentStrategy.AVALANCHE)
        val snowball = DebtPayoffEngine.simulate(singleDebt, 2000.0, DebtRepaymentStrategy.SNOWBALL)

        assertEquals(avalanche.totalMonths, snowball.totalMonths)
        assertEquals(avalanche.totalInterestPaid, snowball.totalInterestPaid, 1.0)
        assertEquals(avalanche.totalAmountPaid, snowball.totalAmountPaid, 1.0)
        assertTrue(avalanche.isFeasible)
        assertEquals(1, avalanche.milestones.size)
    }

    @Test
    fun testAvalancheMinimizesTotalInterestComparedToSnowball() {
        // Setup two debts:
        // Debt A: Small balance, low interest (₹30,000 @ 8% p.a., min ₹1,500)
        // Debt B: Larger balance, very high interest (₹100,000 @ 36% p.a., min ₹4,000)
        val debts = listOf(
            DebtItem(
                name = "Small Low Interest",
                balance = 30000.0,
                interestRate = 8.0,
                minimumPayment = 1500.0
            ),
            DebtItem(
                name = "Large High Interest Credit Card",
                balance = 100000.0,
                interestRate = 36.0,
                minimumPayment = 4000.0
            )
        )

        val extraBudget = 3000.0
        val comparison = DebtPayoffEngine.compareStrategies(debts, extraBudget)

        // Mathematical truth: Avalanche must result in less or equal total interest paid than Snowball
        assertTrue(
            "Avalanche interest (${comparison.avalanche.totalInterestPaid}) should be <= Snowball interest (${comparison.snowball.totalInterestPaid})",
            comparison.avalanche.totalInterestPaid <= comparison.snowball.totalInterestPaid
        )

        // Snowball must clear the small balance debt first
        val firstSnowballMilestone = comparison.snowball.milestones.first()
        assertEquals("Small Low Interest", firstSnowballMilestone.debtName)

        // Avalanche must clear the high interest credit card first
        val firstAvalancheMilestone = comparison.avalanche.milestones.first()
        assertEquals("Large High Interest Credit Card", firstAvalancheMilestone.debtName)

        assertTrue(comparison.interestSavingsWithAvalanche > 0.0)
    }

    @Test
    fun testDefaultDebtsAreFeasibleAndSimulateSuccessfully() {
        val defaultDebts = DebtPayoffEngine.getDefaultDebts()
        val comparison = DebtPayoffEngine.compareStrategies(defaultDebts, 5000.0)

        assertTrue(comparison.avalanche.isFeasible)
        assertTrue(comparison.snowball.isFeasible)
        assertTrue(comparison.avalanche.totalMonths > 0)
        assertTrue(comparison.snowball.totalMonths > 0)
        assertTrue(comparison.avalanche.totalInterestPaid > 0.0)
        assertTrue(comparison.snowball.totalInterestPaid > 0.0)

        // All 4 default debts should be cleared in milestones
        assertEquals(4, comparison.avalanche.milestones.size)
        assertEquals(4, comparison.snowball.milestones.size)

        // Avalanche saves interest
        assertTrue(comparison.avalanche.totalInterestPaid <= comparison.snowball.totalInterestPaid)
    }

    @Test
    fun testExtraPaymentAcceleratesTimeline() {
        val debts = listOf(
            DebtItem(name = "Personal Loan", balance = 200000.0, interestRate = 12.0, minimumPayment = 5000.0)
        )

        val slowResult = DebtPayoffEngine.simulate(debts, 0.0, DebtRepaymentStrategy.AVALANCHE)
        val fastResult = DebtPayoffEngine.simulate(debts, 10000.0, DebtRepaymentStrategy.AVALANCHE)

        assertTrue(fastResult.totalMonths < slowResult.totalMonths)
        assertTrue(fastResult.totalInterestPaid < slowResult.totalInterestPaid)
    }

    @Test
    fun testInfeasiblePaymentWarning() {
        // Debt with ₹1,000,000 at 24% annual interest = ₹20,000 monthly interest
        // Minimum payment of ₹5,000 + extra ₹2,000 = ₹7,000 total (less than ₹20,000 interest)
        val debts = listOf(
            DebtItem(name = "Huge Unpayable Debt", balance = 1000000.0, interestRate = 24.0, minimumPayment = 5000.0)
        )

        val result = DebtPayoffEngine.simulate(debts, 2000.0, DebtRepaymentStrategy.AVALANCHE)
        assertFalse(result.isFeasible)
        assertNotNull(result.warningMessage)
    }
}
