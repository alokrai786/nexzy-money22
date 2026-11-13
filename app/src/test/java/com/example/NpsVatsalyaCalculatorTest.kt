package com.example

import com.example.domain.calculator.NpsVatsalyaDomainCalculator
import com.example.domain.calculator.NpsVatsalyaInputs
import com.example.domain.calculator.VatsalyaContributionFrequency
import org.junit.Assert.*
import org.junit.Test

/**
 * Unit and mathematical validation tests for the NPS Vatsalya Calculator:
 * Fully aligned with PFRDA NPS Vatsalya Scheme Guidelines 2025, effective 23 February 2026.
 *
 * Covers:
 * 1. Reference-value tests (annual vs monthly contributions).
 * 2. Boundary tests (Age 0 to 17, and zero return rate handling without division by zero).
 * 3. Step-up contribution mathematical validation.
 * 4. Scenario comparisons (Conservative 8%, Moderate 10%, Optimistic 12%).
 * 5. Minimum contribution limits: ₹250 initial deposit and ₹250/FY.
 * 6. Regulatory boundary tests around ₹8 Lakh threshold:
 *    - Immediately below ₹8 Lakh (e.g. ₹7,99,999) -> 100% full lump-sum permitted.
 *    - Exactly ₹8 Lakh (₹8,00,000) -> up to 80% lump sum & at least 20% annuity.
 *    - Above ₹8 Lakh (e.g. ₹8,00,001 or ₹10 Lakh) -> up to 80% lump sum & at least 20% annuity.
 * 7. Verification of Partial Withdrawal rules (up to 25% of own contributions, excluding returns; max 2 before 18 + 2 between 18-21).
 * 8. Verification of Age 18-21 continuation and Age 21 default shift under Multiple Schemes Framework.
 */
class NpsVatsalyaCalculatorTest {

    @Test
    fun test1_MinimumContributionLimit250Rupees() {
        // PFRDA Guidelines 2025: Minimum contribution is ₹250 initial and ₹250 per financial year
        assertEquals(250.0, NpsVatsalyaDomainCalculator.MIN_INITIAL_DEPOSIT, 0.001)
        assertEquals(250.0, NpsVatsalyaDomainCalculator.MIN_ANNUAL_CONTRIBUTION, 0.001)

        val inputs = NpsVatsalyaInputs(
            childAge = 17, // 1 year
            initialDeposit = 250.0,
            regularContribution = 250.0,
            frequency = VatsalyaContributionFrequency.ANNUAL,
            expectedReturnPercent = 0.0,
            isStepUpEnabled = false
        )
        val result = NpsVatsalyaDomainCalculator.calculate(inputs)
        assertEquals(500.0, result.totalInvested, 0.01)
        assertEquals(500.0, result.totalCorpusAt18, 0.01)
        assertEquals(0.0, result.totalGains, 0.01)
    }

    @Test
    fun test2_AnnualContributionZeroReturn_DivisionByZeroSafeguard() {
        // Zero return test: total corpus must exactly equal total invested
        val inputs = NpsVatsalyaInputs(
            childAge = 3,
            initialDeposit = 10000.0,
            regularContribution = 12000.0,
            frequency = VatsalyaContributionFrequency.ANNUAL,
            expectedReturnPercent = 0.0,
            isStepUpEnabled = false
        )
        val result = NpsVatsalyaDomainCalculator.calculate(inputs)

        assertEquals(15, result.yearsTo18)
        // 10,000 initial + 15 * 12,000 = 10,000 + 180,000 = 190,000
        assertEquals(190000.0, result.totalInvested, 0.01)
        assertEquals(190000.0, result.totalCorpusAt18, 0.01)
        assertEquals(0.0, result.totalGains, 0.01)
        assertEquals(16, result.yearlyGrowthSchedule.size) // Year 0 to 15
    }

    @Test
    fun test3_MonthlyContributionZeroReturn_DivisionByZeroSafeguard() {
        val inputs = NpsVatsalyaInputs(
            childAge = 8,
            initialDeposit = 5000.0,
            regularContribution = 1000.0, // ₹1,000/month = ₹12,000/yr
            frequency = VatsalyaContributionFrequency.MONTHLY,
            expectedReturnPercent = 0.0,
            isStepUpEnabled = false
        )
        val result = NpsVatsalyaDomainCalculator.calculate(inputs)

        assertEquals(10, result.yearsTo18)
        // 5,000 + 10 * 12,000 = 125,000
        assertEquals(125000.0, result.totalInvested, 0.01)
        assertEquals(125000.0, result.totalCorpusAt18, 0.01)
        assertEquals(0.0, result.totalGains, 0.01)
    }

    @Test
    fun test4_AnnualContributionCompoundingReferenceValue() {
        // Initial 10,000, 10,000 annual deposit, 10% return over 1 year (Age 17 to 18)
        val inputs = NpsVatsalyaInputs(
            childAge = 17,
            initialDeposit = 10000.0,
            regularContribution = 10000.0,
            frequency = VatsalyaContributionFrequency.ANNUAL,
            expectedReturnPercent = 10.0,
            isStepUpEnabled = false
        )
        val result = NpsVatsalyaDomainCalculator.calculate(inputs)

        assertEquals(1, result.yearsTo18)
        assertEquals(20000.0, result.totalInvested, 0.01)
        // Year 1: (10,000 + 10,000) * 1.10 = 22,000.0
        assertEquals(22000.0, result.totalCorpusAt18, 0.01)
        assertEquals(2000.0, result.totalGains, 0.01)
    }

    @Test
    fun test5_StepUpContributionMathematicalVerification() {
        // Child age 15 (3 years to 18), Initial 0, Annual 10,000 with 10% step-up, 0% return
        val inputs = NpsVatsalyaInputs(
            childAge = 15,
            initialDeposit = 0.0,
            regularContribution = 10000.0,
            frequency = VatsalyaContributionFrequency.ANNUAL,
            expectedReturnPercent = 0.0,
            isStepUpEnabled = true,
            annualStepUpPercent = 10.0
        )
        val result = NpsVatsalyaDomainCalculator.calculate(inputs)

        assertEquals(3, result.yearsTo18)
        // Year 1: 10,000
        // Year 2: 10,000 * 1.10 = 11,000
        // Year 3: 11,000 * 1.10 = 12,100
        // Total invested = 10,000 + 11,000 + 12,100 = 33,100.0
        assertEquals(33100.0, result.totalInvested, 0.01)
        assertEquals(33100.0, result.totalCorpusAt18, 0.01)
        assertEquals(12100.0, result.finalAnnualContribution, 0.01)
    }

    @Test
    fun test6_ScenarioComparisonOrdering() {
        // Conservative (8%) < Moderate (10%) < Optimistic (12%)
        val inputs = NpsVatsalyaInputs(
            childAge = 5,
            initialDeposit = 10000.0,
            regularContribution = 2000.0,
            frequency = VatsalyaContributionFrequency.MONTHLY,
            expectedReturnPercent = 10.0,
            isStepUpEnabled = true,
            annualStepUpPercent = 5.0
        )
        val result = NpsVatsalyaDomainCalculator.calculate(inputs)

        assertTrue(result.conservativeScenario.totalCorpusAt18 < result.moderateScenario.totalCorpusAt18)
        assertTrue(result.moderateScenario.totalCorpusAt18 < result.optimisticScenario.totalCorpusAt18)
        assertEquals(result.totalInvested, result.conservativeScenario.totalInvested, 0.01)
        assertEquals(result.totalInvested, result.moderateScenario.totalInvested, 0.01)
        assertEquals(result.totalInvested, result.optimisticScenario.totalInvested, 0.01)
    }

    @Test
    fun test7_BoundaryAge0_MaxHorizon() {
        // Newborn child (Age 0 -> 18 full years)
        val inputs = NpsVatsalyaInputs(
            childAge = 0,
            initialDeposit = 1000.0,
            regularContribution = 1000.0,
            frequency = VatsalyaContributionFrequency.ANNUAL,
            expectedReturnPercent = 10.0
        )
        val result = NpsVatsalyaDomainCalculator.calculate(inputs)

        assertEquals(18, result.yearsTo18)
        assertEquals(19, result.yearlyGrowthSchedule.size) // Year 0 to 18
        assertEquals(19000.0, result.totalInvested, 0.01)
        assertTrue(result.totalCorpusAt18 > result.totalInvested)
    }

    @Test
    fun test8_ExitThreshold_ImmediatelyBelow8Lakhs_Allows100PercentLumpSum() {
        // Boundary case 1: Corpus strictly below ₹8 Lakh (e.g. ₹7,99,999)
        // With 0% return, 7,99,999 total invested yields 7,99,999 corpus
        val inputs = NpsVatsalyaInputs(
            childAge = 17, // 1 year
            initialDeposit = 799999.0,
            regularContribution = 0.0,
            frequency = VatsalyaContributionFrequency.ANNUAL,
            expectedReturnPercent = 0.0
        )
        val result = NpsVatsalyaDomainCalculator.calculate(inputs)

        assertEquals(799999.0, result.totalCorpusAt18, 0.01)
        assertTrue(result.totalCorpusAt18 < NpsVatsalyaDomainCalculator.PFRDA_EXIT_THRESHOLD_LUMPSUM_8L)
        assertTrue(result.transitionInfo.allowsFullLumpSum)
        assertEquals(100.0, result.transitionInfo.maxLumpSumPercent, 0.01)
        assertEquals(0.0, result.transitionInfo.mandatoryAnnuityPercent, 0.01)
        assertEquals(799999.0, result.transitionInfo.estimatedLumpSumAmount, 0.01)
        assertEquals(0.0, result.transitionInfo.estimatedAnnuityCorpus, 0.01)
    }

    @Test
    fun test9_ExitThreshold_Exactly8Lakhs_RequiresAtLeast20PercentAnnuity() {
        // Boundary case 2: Corpus exactly ₹8 Lakh (₹8,00,000)
        // Under 2025 guidelines: ₹8 Lakh or above -> up to 80% lump sum and at least 20% annuity
        val inputs = NpsVatsalyaInputs(
            childAge = 17,
            initialDeposit = 800000.0,
            regularContribution = 0.0,
            frequency = VatsalyaContributionFrequency.ANNUAL,
            expectedReturnPercent = 0.0
        )
        val result = NpsVatsalyaDomainCalculator.calculate(inputs)

        assertEquals(800000.0, result.totalCorpusAt18, 0.01)
        assertFalse(result.transitionInfo.allowsFullLumpSum)
        assertEquals(80.0, result.transitionInfo.maxLumpSumPercent, 0.01)
        assertEquals(20.0, result.transitionInfo.mandatoryAnnuityPercent, 0.01)
        assertEquals(640000.0, result.transitionInfo.estimatedLumpSumAmount, 0.01) // 80% of 8L
        assertEquals(160000.0, result.transitionInfo.estimatedAnnuityCorpus, 0.01) // 20% of 8L
    }

    @Test
    fun test10_ExitThreshold_Above8Lakhs_RequiresAtLeast20PercentAnnuity() {
        // Boundary case 3: Corpus above ₹8 Lakh (e.g. ₹10 Lakh)
        val inputs = NpsVatsalyaInputs(
            childAge = 17,
            initialDeposit = 1000000.0,
            regularContribution = 0.0,
            frequency = VatsalyaContributionFrequency.ANNUAL,
            expectedReturnPercent = 0.0
        )
        val result = NpsVatsalyaDomainCalculator.calculate(inputs)

        assertEquals(1000000.0, result.totalCorpusAt18, 0.01)
        assertFalse(result.transitionInfo.allowsFullLumpSum)
        assertEquals(80.0, result.transitionInfo.maxLumpSumPercent, 0.01)
        assertEquals(20.0, result.transitionInfo.mandatoryAnnuityPercent, 0.01)
        assertEquals(800000.0, result.transitionInfo.estimatedLumpSumAmount, 0.01) // 80% of 10L
        assertEquals(200000.0, result.transitionInfo.estimatedAnnuityCorpus, 0.01) // 20% of 10L
    }

    @Test
    fun test11_RegulatoryMetadataAndNoticesVerification() {
        val inputs = NpsVatsalyaInputs(childAge = 5, initialDeposit = 1000.0, regularContribution = 1000.0)
        val result = NpsVatsalyaDomainCalculator.calculate(inputs)

        // Verify rulesVersion and statutorySourceDate
        assertEquals("PFRDA-VATSALYA-GUIDELINES-2025", result.rulesVersion)
        assertTrue(result.statutorySourceDate.contains("Effective 23 February 2026"))

        // Verify Age 18 and continuation to 21 notices
        assertTrue(result.transitionInfo.continuationNotice.contains("fresh KYC and nominee details", ignoreCase = true))
        assertTrue(result.transitionInfo.continuationNotice.contains("continue in NPS Vatsalya up to age 21", ignoreCase = true))
        assertTrue(result.transitionInfo.continuationNotice.contains("shift their entire corpus to the NPS All Citizen Model", ignoreCase = true))

        // Verify Age 21 Multiple Schemes Framework default notice
        assertTrue(result.transitionInfo.age21DefaultNotice.contains("Multiple Schemes Framework"))
        assertTrue(result.transitionInfo.age21DefaultNotice.contains("automatic shift to a higher-equity scheme"))

        // Verify Partial Withdrawal rule: 25% of own contributions, max 2 before 18 + 2 between 18-21
        assertTrue(result.transitionInfo.partialWithdrawalRule.contains("25% of the subscriber's own contributions"))
        assertTrue(result.transitionInfo.partialWithdrawalRule.contains("excluding returns"))
        assertTrue(result.transitionInfo.partialWithdrawalRule.contains("maximum of 2 withdrawals are permitted before age 18"))
        assertTrue(result.transitionInfo.partialWithdrawalRule.contains("2 additional withdrawals are permitted between ages 18 and 21"))
        assertTrue(result.transitionInfo.partialWithdrawalRule.contains("disability exceeding 75%"))
    }

    @Test
    fun test12_SubsequentContributionMinimum10RupeesAndMonthlyUnder250() {
        // PFRDA Guidelines 2025: Subsequent contribution minimum is ₹10
        assertEquals(10.0, NpsVatsalyaDomainCalculator.MIN_SUBSEQUENT_CONTRIBUTION, 0.001)

        // Monthly contribution below ₹250 (e.g. ₹25/month = ₹300/year >= ₹250 FY minimum)
        val inputsMonthlyUnder250 = NpsVatsalyaInputs(
            childAge = 17, // 1 year
            initialDeposit = 250.0,
            regularContribution = 25.0, // ₹25/month (< ₹250, but >= ₹10, and 25 * 12 = ₹300 >= ₹250/FY)
            frequency = VatsalyaContributionFrequency.MONTHLY,
            expectedReturnPercent = 0.0,
            isStepUpEnabled = false
        )
        val result = NpsVatsalyaDomainCalculator.calculate(inputsMonthlyUnder250)

        assertEquals(1, result.yearsTo18)
        // Initial ₹250 + 12 * ₹25 = ₹250 + ₹300 = ₹550
        assertEquals(550.0, result.totalInvested, 0.01)
        assertEquals(550.0, result.totalCorpusAt18, 0.01)
        assertEquals(0.0, result.totalGains, 0.01)
    }

    @Test
    fun test13_SubsequentContribution10RupeesCalculatesAccurately() {
        // ₹10 subsequent monthly contribution = ₹120/year
        val inputs = NpsVatsalyaInputs(
            childAge = 16, // 2 years
            initialDeposit = 250.0,
            regularContribution = 10.0, // ₹10/month
            frequency = VatsalyaContributionFrequency.MONTHLY,
            expectedReturnPercent = 0.0,
            isStepUpEnabled = false
        )
        val result = NpsVatsalyaDomainCalculator.calculate(inputs)

        assertEquals(2, result.yearsTo18)
        // Initial ₹250 + 2 years * (12 * ₹10) = 250 + 240 = ₹490
        assertEquals(490.0, result.totalInvested, 0.01)
        assertEquals(490.0, result.totalCorpusAt18, 0.01)
    }

    @Test
    fun test14_Case1_Monthly25Yields300Annually_IsValid() {
        // Case 1: ₹25 monthly = ₹300 annually -> Valid
        val error = NpsVatsalyaDomainCalculator.validateContribution(
            contribution = 25.0,
            frequency = VatsalyaContributionFrequency.MONTHLY
        )
        assertNull("₹25/mo (= ₹300/FY) must be valid", error)
    }

    @Test
    fun test15_Case2_Monthly20Yields240Annually_FlagsShortfall() {
        // Case 2: ₹20 monthly = ₹240 annually -> Must flag shortfall (< ₹250/FY)
        val error = NpsVatsalyaDomainCalculator.validateContribution(
            contribution = 20.0,
            frequency = VatsalyaContributionFrequency.MONTHLY
        )
        assertNotNull("₹20/mo (= ₹240/FY) must flag the annual minimum shortfall", error)
        assertTrue(error!!.contains("₹250/FY statutory minimum"))
    }

    @Test
    fun test16_Case3_Monthly10Yields120Annually_FlagsShortfall() {
        // Case 3: ₹10 monthly = ₹120 annually -> Passes ₹10 individual minimum, flags ₹250/FY shortfall
        val error = NpsVatsalyaDomainCalculator.validateContribution(
            contribution = 10.0,
            frequency = VatsalyaContributionFrequency.MONTHLY
        )
        assertNotNull("₹10/mo (= ₹120/FY) must flag the annual minimum shortfall", error)
        assertFalse("₹10 individual contribution is valid and must not trigger the ₹10 floor error", error!!.contains("Minimum subsequent contribution"))
        assertTrue(error.contains("₹250/FY statutory minimum"))
    }

    @Test
    fun test17_Case4_IndividualSubsequentContributionBelow10_FlagsMinimum() {
        // Case 4: Individual contribution below ₹10 (e.g. ₹5) must be flagged
        val error = NpsVatsalyaDomainCalculator.validateContribution(
            contribution = 5.0,
            frequency = VatsalyaContributionFrequency.ANNUAL
        )
        assertNotNull("Contribution below ₹10 must flag subsequent contribution minimum", error)
        assertTrue(error!!.contains("Minimum subsequent contribution is ₹10"))
    }

    @Test
    fun test18_Case5_Annual250Contribution_IsValid() {
        // Case 5: ₹250 annual contribution -> Valid
        val error = NpsVatsalyaDomainCalculator.validateContribution(
            contribution = 250.0,
            frequency = VatsalyaContributionFrequency.ANNUAL
        )
        assertNull("₹250/annual must be valid", error)
    }

    @Test
    fun test19_ExportSummaryCsvContainsRequiredSummaryAndSchedule() {
        val inputs = NpsVatsalyaInputs(
            childAge = 16,
            initialDeposit = 1000.0,
            regularContribution = 1000.0,
            frequency = VatsalyaContributionFrequency.ANNUAL,
            expectedReturnPercent = 10.0,
            isStepUpEnabled = false
        )
        val result = NpsVatsalyaDomainCalculator.calculate(inputs)
        val csv = NpsVatsalyaDomainCalculator.buildSummaryCsv(inputs, result)

        assertTrue(csv.contains("NPS Vatsalya Summary Report"))
        assertTrue(csv.contains("Rules Version,PFRDA-VATSALYA-GUIDELINES-2025"))
        assertTrue(csv.contains("Child Current Age (Years),16"))
        assertTrue(csv.contains("Total Guardian Contribution (INR),3000.00"))
        assertTrue(csv.contains("Projected Corpus at Age 18 (INR),${String.format(java.util.Locale.US, "%.2f", result.totalCorpusAt18)}"))
        assertTrue(csv.contains("Illustrative Scenario Comparison,Return (%),Total Invested (INR),Estimated Returns (INR),Corpus at Age 18 (INR)"))
        assertTrue(csv.contains("Year,Milestone,Invested (INR),Corpus Value (INR),Returns Earned (INR)"))
        assertTrue(csv.contains("0,Age 16 (Start),1000.00,1000.00,0.00"))
        assertTrue(csv.contains("2,Age 18,"))
    }
}

