package com.example

import com.example.data.FinanceCalculators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FinanceCalculatorsTest {

    @Test
    fun testLumpSumCompounding() {
        // ₹1,00,000 at 12% for 5 years compounded monthly
        val fv = FinanceCalculators.calculateLumpSumFutureValue(
            principal = 100_000.0,
            annualRatePercent = 12.0,
            tenureYears = 5,
            compoundingFrequencyPerYear = 12
        )
        // (1 + 0.01)^60 * 100,000 ≈ 181,669.67
        assertEquals(181_669.67, fv, 50.0)
    }

    @Test
    fun testSipCompoundingAndStepUp() {
        // ₹10,000/mo flat SIP at 12% for 10 years
        val flatSip = FinanceCalculators.calculateSipFutureValue(
            monthlyDeposit = 10_000.0,
            annualRatePercent = 12.0,
            tenureYears = 10
        )
        assertEquals(1_200_000.0, flatSip.totalInvested, 1.0)
        assertTrue(flatSip.finalCorpus > 2_300_000.0)
        assertTrue(flatSip.totalReturns > 1_100_000.0)
        assertEquals(10, flatSip.schedule.size)

        // 10% annual step-up should yield significantly higher corpus
        val stepUpSip = FinanceCalculators.calculateStepUpSip(
            initialMonthly = 10_000.0,
            annualStepUpPercent = 10.0,
            annualRatePercent = 12.0,
            tenureYears = 10
        )
        assertTrue(stepUpSip.totalInvested > flatSip.totalInvested)
        assertTrue(stepUpSip.finalCorpus > flatSip.finalCorpus)
    }

    @Test
    fun testPresentValueAndInflation() {
        // ₹1,00,000 in 10 years discounted at 7%
        val pv = FinanceCalculators.calculatePresentValue(
            futureValue = 100_000.0,
            discountRatePercentAnnual = 7.0,
            tenureYears = 10.0
        )
        assertTrue(pv < 51_000.0 && pv > 50_000.0)

        // Fisher real rate: 12% nominal return with 6% inflation
        val realRate = FinanceCalculators.calculateRealRateOfReturn(12.0, 6.0)
        // (1.12 / 1.06) - 1 ≈ 5.66%
        assertEquals(5.66, realRate, 0.05)
    }

    @Test
    fun testReducingLoanEmiAndPrepayment() {
        // ₹50,00,000 Home loan at 8.5% for 20 years (240 months)
        val emi = FinanceCalculators.calculateReducingEmi(5_000_000.0, 8.5, 240)
        assertTrue(emi > 43_300.0 && emi < 43_450.0)

        val summary = FinanceCalculators.calculateLoanSummary(5_000_000.0, 8.5, 240)
        assertEquals(5_000_000.0, summary.totalPrincipal, 1.0)
        assertTrue(summary.totalInterest > 5_000_000.0)

        // Extra ₹5,000/mo prepayment saves lakhs in interest and reduces tenure
        val prepaySavings = FinanceCalculators.calculatePrepaymentSavings(
            principal = 5_000_000.0,
            annualInterestRatePercent = 8.5,
            tenureMonths = 240,
            extraMonthlyPrepayment = 5_000.0
        )
        assertTrue(prepaySavings.totalInterestSaved > 800_000.0)
        assertTrue(prepaySavings.monthsSaved > 30)
    }

    @Test
    fun testSwpSimulation() {
        // ₹1 Crore corpus, ₹60,000/mo withdrawal (7.2% annual withdrawal rate) at 9% return for 20 years
        val swp = FinanceCalculators.calculateSwp(
            initialCorpus = 10_000_000.0,
            monthlyWithdrawal = 60_000.0,
            annualReturnRatePercent = 9.0,
            tenureYears = 20
        )
        assertTrue(swp.isFullySustained)
        assertTrue(swp.finalBalance > 5_000_000.0)
        assertEquals(240, swp.monthsSustained)
    }

    @Test
    fun testRuleOf72AndCagr() {
        val rules = FinanceCalculators.calculateRuleMilestones(12.0)
        assertEquals(6.0, rules.doubleYears, 0.1)
        assertEquals(9.5, rules.tripleYears, 0.1)
        assertEquals(12.0, rules.quadrupleYears, 0.1)

        // 100 to 200 in 6 years CAGR
        val cagr = FinanceCalculators.calculateCagr(100.0, 200.0, 6.0)
        assertTrue(cagr > 12.0 && cagr < 12.5)
    }

    @Test
    fun testGoalSolverBinarySearch() {
        // Solve required monthly SIP to achieve ₹1 Crore in 15 years at 12%
        val requiredMonthly = FinanceCalculators.solveMonthlySavingsForTarget(
            targetCorpus = 10_000_000.0,
            annualRatePercent = 12.0,
            tenureYears = 15
        )
        // Simulation verification
        val sim = FinanceCalculators.calculateSipFutureValue(requiredMonthly, 12.0, 15)
        assertTrue(kotlin.math.abs(sim.finalCorpus - 10_000_000.0) < 50_000.0)
    }

    @Test
    fun testGratuityCalculation() {
        // ₹1,00,000 monthly basic, 10 years tenure
        val gratuity = FinanceCalculators.calculateGratuity(100_000.0, 10)
        // (15 * 100,000 * 10) / 26 ≈ 576,923.07
        assertEquals(576_923.07, gratuity, 1.0)
    }

    @Test
    fun testFireEngineCalculations() {
        // Age 30, Target 45, Monthly Expense 60k, Networth 15L, Monthly SIP 40k
        val fire = FinanceCalculators.calculateFireEngine(
            currentAge = 30,
            targetFireAge = 45,
            monthlyExpense = 60_000.0,
            currentInvestedCorpus = 1_500_000.0,
            monthlySavings = 40_000.0,
            safeWithdrawalRatePercent = 3.5,
            inflationRatePercent = 6.0,
            preRetirementReturnPercent = 12.0
        )

        // Annual expense = 7,20,000. Standard FIRE multiplier at 3.5% SWR = ~28.57x
        assertTrue(fire.standardFireCorpus > 20_000_000.0)
        assertEquals(fire.standardFireCorpus * 0.75, fire.leanFireCorpus, 10.0)
        assertEquals(fire.standardFireCorpus * 1.40, fire.fatFireCorpus, 10.0)
        assertEquals(fire.standardFireCorpus * 0.50, fire.baristaFireCorpus, 10.0)
        assertTrue(fire.projectedFireAge in 31..65)
        assertTrue(fire.readinessPercent in 0..100)
    }

    @Test
    fun testLoanSwitchOptimization() {
        // Outstanding 50 Lakhs, 180 months (15 yrs), 9.25% to 8.40%
        val switchRes = FinanceCalculators.calculateLoanSwitch(
            outstandingPrincipal = 5_000_000.0,
            remainingTenureMonths = 180,
            currentRatePercent = 9.25,
            newRatePercent = 8.40,
            processingFeePercent = 0.5,
            legalAndStampCharges = 5000.0,
            foreclosureFeePercent = 0.0,
            includeGstOnProcessingFee = true
        )

        assertTrue(switchRes.currentMonthlyEmi > switchRes.newMonthlyEmi)
        assertTrue(switchRes.monthlyEmiSavings > 2500.0)
        assertTrue(switchRes.netLifetimeSavings > 300_000.0)
        assertTrue(switchRes.breakevenMonths in 1..24)
        assertTrue(switchRes.isSwitchRecommended)
        assertTrue(switchRes.tenureMonthsSaved > 0)
    }

    @Test
    fun testPureCalculatorsWithPrincipalRateTime() {
        // 1. Compound Interest / Future Value (FV)
        // ₹1,00,000 at 12% for 5 years compounded monthly
        val fv = FinanceCalculators.calculateFutureValue(principal = 100_000.0, rate = 12.0, time = 5.0, compoundingFrequency = 12)
        assertEquals(181_669.67, fv, 50.0)

        val ci = FinanceCalculators.calculateCompoundInterest(principal = 100_000.0, rate = 12.0, time = 5.0, compoundingFrequency = 12)
        assertEquals(fv - 100_000.0, ci, 0.01)

        // 2. Present Value (PV)
        // ₹1,00,000 in 10 years at 7% discount
        val pv = FinanceCalculators.calculatePv(principal = 100_000.0, rate = 7.0, time = 10.0)
        assertTrue(pv > 50_000.0 && pv < 51_000.0)

        // 3. EMI & Amortization
        // ₹50,00,000 at 8.5% for 20 years
        val emi = FinanceCalculators.calculateEmi(principal = 5_000_000.0, rate = 8.5, time = 20.0)
        assertTrue(emi > 43_300.0 && emi < 43_450.0)

        val schedule = FinanceCalculators.calculateAmortizationSchedule(principal = 5_000_000.0, rate = 8.5, time = 20.0)
        assertEquals(240, schedule.size)
        assertEquals(1, schedule.first().month)
        assertTrue(schedule.last().closingPrincipal <= 0.01)
    }
}
