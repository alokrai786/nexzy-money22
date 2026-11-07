package com.example

import com.example.domain.calculator.FinanceEngine
import com.example.domain.calculator.UnifiedCompoundingEngine
import com.example.domain.calculator.UnifiedEmiEngine
import com.example.domain.calculator.UnifiedCapitalGainsEngine
import com.example.domain.calculator.GratuityDomainCalculator
import com.example.domain.calculator.GratuityInputs
import com.example.domain.calculator.CtcInHandDomainCalculator
import com.example.domain.calculator.CtcInHandInputs
import com.example.model.CalculatorType
import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal
import kotlin.math.abs

/**
 * Regression and Golden-value unit tests for the merged calculator suite in NexzyMoney.
 * Ensures all math, formulas, and legacy ID backward-compatibility mappings are strictly preserved.
 */
class MergedCalculatorsRegressionTest {

    // -------------------------------------------------------------
    // 1. SIP & COMPOUNDING CONSOLIDATION TESTS
    // -------------------------------------------------------------
    @Test
    fun testRegularSipGoldenValue() {
        // ₹10,000 / month, 12% p.a., 10 years
        // Start of month (Annuity Due): ₹23,23,390.79
        val startResult = UnifiedCompoundingEngine.calculateRegularSip(
            monthlyInvestment = 10000.0,
            annualReturnRate = 12.0,
            tenureYears = 10,
            isStartOfMonth = true
        )
        assertEquals(1200000.0, startResult.investedAmount, 0.01)
        assertEquals(2323390.79, startResult.totalValue, 0.05)

        // End of month (Ordinary Annuity): ₹23,00,386.89
        val endResult = UnifiedCompoundingEngine.calculateRegularSip(
            monthlyInvestment = 10000.0,
            annualReturnRate = 12.0,
            tenureYears = 10,
            isStartOfMonth = false
        )
        assertEquals(1200000.0, endResult.investedAmount, 0.01)
        assertEquals(2300386.89, endResult.totalValue, 0.05)
    }

    @Test
    fun testStepUpSipGoldenValue() {
        // ₹10,000 initial, +10% step-up / yr, 12% return, 10 years
        val startResult = UnifiedCompoundingEngine.calculateStepUpSip(
            initialMonthlyInvestment = 10000.0,
            annualStepUpPercent = 10.0,
            expectedReturnRate = 12.0,
            tenureYears = 10,
            isStartOfMonth = true
        )
        assertEquals(1912491.0, startResult.totalInvested, 10.0)
        assertEquals(3374326.26, startResult.maturityValue, 0.50)

        val endResult = UnifiedCompoundingEngine.calculateStepUpSip(
            initialMonthlyInvestment = 10000.0,
            annualStepUpPercent = 10.0,
            expectedReturnRate = 12.0,
            tenureYears = 10,
            isStartOfMonth = false
        )
        assertEquals(3340917.09, endResult.maturityValue, 0.50)
    }

    @Test
    fun testGoalSipGoldenValue() {
        // Target: ₹1 Crore in 15 years at 12%
        // Start of month (Annuity Due): ₹19,818.62/month
        val startGoal = UnifiedCompoundingEngine.calculateGoalSip(
            targetCorpus = 10000000.0,
            targetYears = 15,
            expectedReturnRate = 12.0,
            isStartOfMonth = true
        )
        assertEquals(19818.62, startGoal.requiredMonthlySip, 0.05)

        // End of month (Ordinary Annuity): ₹20,016.81/month
        val endGoal = UnifiedCompoundingEngine.calculateGoalSip(
            targetCorpus = 10000000.0,
            targetYears = 15,
            expectedReturnRate = 12.0,
            isStartOfMonth = false
        )
        assertEquals(20016.81, endGoal.requiredMonthlySip, 0.05)
    }

    @Test
    fun testDoublingTimeRule72() {
        // At 12% annual return, Rule of 72 gives 72 / 12 = 6.0 years
        val doubling = UnifiedCompoundingEngine.calculateDoublingTime(12.0)
        assertEquals(6.0, doubling.rule72Years, 0.01)
        assertTrue(doubling.exactDoublingYears in 5.9..6.2)
        assertEquals(9.5, doubling.rule114Years, 0.01)
    }

    // -------------------------------------------------------------
    // 2. LOAN EMI & PREPAYMENT CONSOLIDATION TESTS
    // -------------------------------------------------------------
    @Test
    fun testEmiCalculationGoldenValue() {
        // ₹10,00,000 at 10% for 5 years (60 months)
        val emiResult = UnifiedEmiEngine.calculateEmi(
            principal = 1000000.0,
            annualRatePercent = 10.0,
            tenureYears = 5
        )
        // Standard reducing balance formula: ~₹21,247/month
        assertTrue("EMI should be ~21,247, was: ${emiResult.monthlyEmi}", emiResult.monthlyEmi in 21200.0..21300.0)
    }

    @Test
    fun testPrepaymentSavingsSimulation() {
        // Loan: ₹45,00,000 at 8.5% for 20 years (240 months) with ₹20,000 extra monthly prepayment
        val prepayResult45L = UnifiedEmiEngine.calculatePrepayment(
            principal = 4500000.0,
            annualRatePercent = 8.5,
            originalTenureMonths = 240,
            extraMonthlyPayment = 20000.0
        )
        // Original EMI: ₹39,052.05, Closure in 110 months (130 saved)
        // Total Original Interest: ₹48,72,492.00, Total Interest Saved: ₹28,79,881.56
        assertEquals(39052.05, prepayResult45L.originalEmi, 0.05)
        assertEquals(110, prepayResult45L.newTenureMonths)
        assertEquals(130, prepayResult45L.monthsSaved)
        assertEquals(4872490.92, prepayResult45L.originalTotalInterest, 0.05)
        assertEquals(2879881.56, prepayResult45L.totalInterestSaved, 1.0)
    }

    @Test
    fun testPrepaymentGoldenValueTenLakhLoan() {
        // Golden Test: ₹10,00,000 at 10% for 5 years (60 months) with ₹20,000 extra monthly prepayment
        val result = UnifiedEmiEngine.calculatePrepayment(
            principal = 1000000.0,
            annualRatePercent = 10.0,
            originalTenureMonths = 60,
            extraMonthlyPayment = 20000.0
        )
        // Exact calculated outcomes:
        // Original EMI: ₹21,247.04
        // Revised Tenure: 28 months, Months Saved: 32 months
        // Total Interest Saved: ₹1,53,061.51
        assertEquals(21247.04, result.originalEmi, 0.05)
        assertEquals(28, result.newTenureMonths)
        assertEquals(32, result.monthsSaved)
        assertEquals(153061.51, result.totalInterestSaved, 0.50)
    }

    @Test
    fun testHomeLoanTaxBenefits() {
        val taxBenefits = UnifiedEmiEngine.calculateHomeLoanTaxBenefits(
            firstYearInterest = 250000.0,
            firstYearPrincipal = 180000.0
        )
        // Sec 24(b) capped at ₹2,00,000, Sec 80C capped at ₹1,50,000
        assertEquals(200000.0, taxBenefits.section24InterestExemption, 0.01)
        assertEquals(150000.0, taxBenefits.section80cPrincipalExemption, 0.01)
    }

    // -------------------------------------------------------------
    // 3. BANK DEPOSITS (FD & RD) CONSOLIDATION TESTS
    // -------------------------------------------------------------
    @Test
    fun testFdQuarterlyCompoundingGolden() {
        // ₹1,00,000 at 7.25% for 3 years quarterly compounding
        val fdResult = UnifiedCompoundingEngine.calculateFd(
            principalAmount = 100000.0,
            annualRatePercent = 7.25,
            tenureYears = 3.0
        )
        val maturity = fdResult.maturityValue
        // Exact formula: 100000 * (1 + 7.25 / 400)^12 = ₹1,24,054.70 (approx ₹1,24,055)
        assertEquals(124054.70, maturity, 0.05)
        assertEquals(24054.70, fdResult.interestEarned, 0.05)
    }

    @Test
    fun testRdIndianBankFormulaGolden() {
        // Golden test: ₹1,000/month, 6% annual, 12 months = ₹12,395.23 to the exact paisa
        val rdResult = FinanceEngine.calculateRd(
            monthlyDeposit = BigDecimal("1000"),
            annualRatePercent = BigDecimal("6.0"),
            tenureMonths = 12
        )
        println("RD maturity value used in assertion: ₹${rdResult.maturityValue}")
        assertEquals(BigDecimal("12000.00"), rdResult.totalDeposited)
        assertEquals(BigDecimal("12395.23"), rdResult.maturityValue)
        assertEquals(BigDecimal("395.23"), rdResult.interestEarned)
    }

    // -------------------------------------------------------------
    // 4. CAPITAL GAINS & CRYPTO TAX CONSOLIDATION TESTS
    // -------------------------------------------------------------
    @Test
    fun testEquityLtcgBudget2024() {
        // ₹5,00,000 buy, ₹8,50,000 sell = ₹3,50,000 gain
        // ₹1.25L exemption under Sec 112A -> Taxable ₹2,25,000 @ 12.5% + 4% cess
        val result = UnifiedCapitalGainsEngine.calculateEquityLtcg(
            buyPrice = BigDecimal("500000"),
            sellPrice = BigDecimal("850000"),
            isGrandfathered = false,
            fmv2018 = null
        )
        assertEquals(BigDecimal("350000.00"), result.grossGain)
        assertEquals(BigDecimal("125000.00"), result.exemptionUsed)
        assertEquals(BigDecimal("225000.00"), result.taxableGain)
        // 2,25,000 * 12.5% = 28,125 + 4% cess = 29,250
        assertEquals(BigDecimal("29250.00"), result.totalTaxPayable)
    }

    @Test
    fun testCryptoTaxSection115BBH() {
        // Buy: ₹1,00,000, Sell: ₹2,50,000 = Profit: ₹1,50,000
        // Flat 30% tax + 4% cess = 31.2% -> 1,50,000 * 0.312 = ₹46,800
        // 1% TDS on sale consideration: 1% of 2,50,000 = ₹2,500
        val cryptoResult = UnifiedCapitalGainsEngine.calculateCryptoTax(
            buyCost = BigDecimal("100000"),
            sellConsideration = BigDecimal("250000")
        )
        assertEquals(BigDecimal("150000.00"), cryptoResult.profit)
        assertEquals(BigDecimal("45000.00"), cryptoResult.flat30PercentTax)
        assertEquals(BigDecimal("1800.00"), cryptoResult.cess4Percent)
        assertEquals(BigDecimal("46800.00"), cryptoResult.totalTaxPayable)
        assertEquals(BigDecimal("2500.00"), cryptoResult.tds1Percent)
        assertEquals(BigDecimal("203200.00"), cryptoResult.netInHand)
    }

    // -------------------------------------------------------------
    // 5. SAFETY & REGRESSION: LEGACY REGISTRY ID BACKWARD COMPATIBILITY
    // -------------------------------------------------------------
    @Test
    fun testLegacyIdMappingIntegrity() {
        // Verify that old IDs route cleanly to new consolidated screens and sub-modes
        assertEquals(CalculatorType.SIP, CalculatorType.mapToConsolidated(CalculatorType.CROREPATI_SIP).first)
        assertEquals("GOAL", CalculatorType.mapToConsolidated(CalculatorType.CROREPATI_SIP).second)
        assertEquals(CalculatorType.SIP, CalculatorType.mapToConsolidated(CalculatorType.STEP_UP_SIP).first)
        assertEquals("STEP_UP", CalculatorType.mapToConsolidated(CalculatorType.STEP_UP_SIP).second)
        assertEquals(CalculatorType.SIP, CalculatorType.mapToConsolidated(CalculatorType.ONE_CRORE_GOAL).first)
        assertEquals(CalculatorType.HOME_LOAN_EMI, CalculatorType.mapToConsolidated(CalculatorType.PERSONAL_LOAN).first)
        assertEquals(CalculatorType.HOME_LOAN_EMI, CalculatorType.mapToConsolidated(CalculatorType.CAR_LOAN).first)
        assertEquals(CalculatorType.HOME_LOAN_EMI, CalculatorType.mapToConsolidated(CalculatorType.LOAN_PREPAYMENT).first)
        assertEquals("PREPAY", CalculatorType.mapToConsolidated(CalculatorType.LOAN_PREPAYMENT).second)
        assertEquals(CalculatorType.RETIREMENT, CalculatorType.mapToConsolidated(CalculatorType.FIRE_ENGINE).first)
        assertEquals(CalculatorType.CTC_INHAND, CalculatorType.mapToConsolidated(CalculatorType.SALARY_HIKE).first)
        assertEquals(CalculatorType.FD, CalculatorType.mapToConsolidated(CalculatorType.RD).first)
        assertEquals("RD", CalculatorType.mapToConsolidated(CalculatorType.RD).second)
        assertEquals(CalculatorType.CAPITAL_GAINS, CalculatorType.mapToConsolidated(CalculatorType.CRYPTO_TAX).first)
        assertEquals("CRYPTO", CalculatorType.mapToConsolidated(CalculatorType.CRYPTO_TAX).second)
        assertEquals(CalculatorType.LUMPSUM, CalculatorType.mapToConsolidated(CalculatorType.RULE_OF_72_114).first)

        // Verify legacy ID resolution and mapping for deep links & saved plans
        val legacyCrorepati = CalculatorType.fromLegacyId("crorepati_sip")
        assertEquals(CalculatorType.SIP, CalculatorType.mapToConsolidated(legacyCrorepati).first)

        val legacyPersonal = CalculatorType.fromLegacyId("personal_loan")
        assertEquals(CalculatorType.HOME_LOAN_EMI, CalculatorType.mapToConsolidated(legacyPersonal).first)

        val legacyPrepayment = CalculatorType.fromLegacyId("loan_prepayment")
        assertEquals(CalculatorType.HOME_LOAN_EMI, CalculatorType.mapToConsolidated(legacyPrepayment).first)

        val legacySalaryHike = CalculatorType.fromLegacyId("salary_hike")
        assertEquals(CalculatorType.CTC_INHAND, CalculatorType.mapToConsolidated(legacySalaryHike).first)

        val legacyCrypto = CalculatorType.fromLegacyId("crypto_tax")
        assertEquals(CalculatorType.CAPITAL_GAINS, CalculatorType.mapToConsolidated(legacyCrypto).first)

        val legacyRd = CalculatorType.fromLegacyId("rd")
        assertEquals(CalculatorType.FD, CalculatorType.mapToConsolidated(legacyRd).first)
    }

    // -------------------------------------------------------------
    // 6. GRATUITY ROUNDING (SECTION 4(2) PAYMENT OF GRATUITY ACT)
    // -------------------------------------------------------------
    @Test
    fun testGratuityRoundingSection4_2() {
        val basic = BigDecimal("50000.00")

        // Case 1: 5 years, 6 months, 0 days -> rounds to 5 years
        val case1 = GratuityDomainCalculator.calculate(
            GratuityInputs(
                monthlyBasicPlusDa = basic,
                completedYears = 5,
                additionalMonths = 6,
                additionalDays = 0,
                isCoveredUnderAct = true
            )
        )
        assertEquals(5, case1.roundedYearsOfService)
        assertEquals(BigDecimal("144230.77"), case1.calculatedGratuity)
        assertEquals(BigDecimal("144230.77"), case1.taxExemptGratuity)
        assertTrue(case1.isEligible)

        // Case 2: 5 years, 6 months, 1 day -> strictly in excess of 6 months -> rounds to 6 years
        val case2 = GratuityDomainCalculator.calculate(
            GratuityInputs(
                monthlyBasicPlusDa = basic,
                completedYears = 5,
                additionalMonths = 6,
                additionalDays = 1,
                isCoveredUnderAct = true
            )
        )
        assertEquals(6, case2.roundedYearsOfService)
        assertEquals(BigDecimal("173076.92"), case2.calculatedGratuity)
        assertEquals(BigDecimal("173076.92"), case2.taxExemptGratuity)
        assertTrue(case2.isEligible)

        // Case 3: 9 years, 7 months, 0 days -> rounds to 10 years
        val case3 = GratuityDomainCalculator.calculate(
            GratuityInputs(
                monthlyBasicPlusDa = basic,
                completedYears = 9,
                additionalMonths = 7,
                additionalDays = 0,
                isCoveredUnderAct = true
            )
        )
        assertEquals(10, case3.roundedYearsOfService)
        assertEquals(BigDecimal("288461.54"), case3.calculatedGratuity)
        assertEquals(BigDecimal("288461.54"), case3.taxExemptGratuity)
        assertTrue(case3.isEligible)
    }

    @Test
    fun testMarginalReliefJustOver12Lakhs() {
        // Taxable income just over ₹12 Lakhs rebate threshold: e.g. ₹12,10,000
        // Slab tax = 40,000 (up to 12L) + 15% of 10,000 = 61,500
        // Excess income over ₹12,00,000 = 10,000
        // Under Sec 87A Marginal Relief: Tax before cess = min(61,500, 10,000) = 10,000.00
        // Health & Education Cess (4%) = 400.00
        // Total Tax Payable = ₹10,400.00
        val tax = CtcInHandDomainCalculator.computeTax(BigDecimal("1210000"), isNewRegime = true)
        assertEquals(BigDecimal("10400.00"), tax)
    }

    // -------------------------------------------------------------
    // 7. CTC IN-HAND BREAKDOWNS (12L, 18L, 30L NEW REGIME)
    // -------------------------------------------------------------
    @Test
    fun testCtcBreakdownNewRegime() {
        // 12 Lakhs CTC (10% Variable = ₹1,20,000)
        val ctc12 = CtcInHandDomainCalculator.calculate(
            CtcInHandInputs(annualCtc = BigDecimal("1200000"), isNewTaxRegime = true)
        )
        assertEquals(BigDecimal("83276.00"), ctc12.grossMonthlySalary)
        assertEquals(BigDecimal("4800.00"), ctc12.monthlyEmployeePf)
        assertEquals(BigDecimal("4800.00"), ctc12.monthlyEmployerPf)
        assertEquals(BigDecimal("1924.00"), ctc12.monthlyGratuity)
        assertEquals(BigDecimal("208.33"), ctc12.monthlyProfessionalTax)
        assertEquals(BigDecimal("1044312.00"), ctc12.taxableIncome)
        assertEquals(BigDecimal("0.00"), ctc12.annualTds)
        assertEquals(BigDecimal("78267.67"), ctc12.monthlyInHand)
        assertEquals(BigDecimal("939212.04"), ctc12.annualInHand)
        assertEquals(BigDecimal("120000.00"), ctc12.annualVariablePay)
        assertEquals(BigDecimal("1059212.04"), ctc12.totalAnnualTakeHome)

        // 18 Lakhs CTC (10% Variable = ₹1,80,000)
        val ctc18 = CtcInHandDomainCalculator.calculate(
            CtcInHandInputs(annualCtc = BigDecimal("1800000"), isNewTaxRegime = true)
        )
        assertEquals(BigDecimal("124914.00"), ctc18.grossMonthlySalary)
        assertEquals(BigDecimal("7200.00"), ctc18.monthlyEmployeePf)
        assertEquals(BigDecimal("7200.00"), ctc18.monthlyEmployerPf)
        assertEquals(BigDecimal("2886.00"), ctc18.monthlyGratuity)
        assertEquals(BigDecimal("208.33"), ctc18.monthlyProfessionalTax)
        assertEquals(BigDecimal("1603968.00"), ctc18.taxableIncome)
        assertEquals(BigDecimal("125625.34"), ctc18.annualTds)
        assertEquals(BigDecimal("10468.78"), ctc18.monthlyTds)
        assertEquals(BigDecimal("107036.89"), ctc18.monthlyInHand)
        assertEquals(BigDecimal("1284442.68"), ctc18.annualInHand)
        assertEquals(BigDecimal("180000.00"), ctc18.annualVariablePay)
        assertEquals(BigDecimal("1464442.68"), ctc18.totalAnnualTakeHome)

        // 30 Lakhs CTC (10% Variable = ₹3,00,000)
        val ctc30 = CtcInHandDomainCalculator.calculate(
            CtcInHandInputs(annualCtc = BigDecimal("3000000"), isNewTaxRegime = true)
        )
        assertEquals(BigDecimal("208190.00"), ctc30.grossMonthlySalary)
        assertEquals(BigDecimal("12000.00"), ctc30.monthlyEmployeePf)
        assertEquals(BigDecimal("12000.00"), ctc30.monthlyEmployerPf)
        assertEquals(BigDecimal("4810.00"), ctc30.monthlyGratuity)
        assertEquals(BigDecimal("208.33"), ctc30.monthlyProfessionalTax)
        assertEquals(BigDecimal("2723280.00"), ctc30.taxableIncome)
        assertEquals(BigDecimal("412863.36"), ctc30.annualTds)
        assertEquals(BigDecimal("34405.28"), ctc30.monthlyTds)
        assertEquals(BigDecimal("161576.39"), ctc30.monthlyInHand)
        assertEquals(BigDecimal("1938916.68"), ctc30.annualInHand)
        assertEquals(BigDecimal("300000.00"), ctc30.annualVariablePay)
        assertEquals(BigDecimal("2238916.68"), ctc30.totalAnnualTakeHome)
    }

    // -------------------------------------------------------------
    // 8. COMPREHENSIVE TAX (SALARY + CAPITAL GAINS & SURCHARGE)
    // -------------------------------------------------------------
    @Test
    fun testComprehensiveTaxSalaryAndSpecialRateCapitalGains() {
        // Normal Salary: ₹8,00,000 (tax under slab = ₹20,000)
        // Equity LTCG exceeding ₹1.25L: ₹75,000 (@ 12.5% = ₹9,375)
        // Total Taxable Income = ₹8,75,000 (<= ₹12,00,000 threshold)
        // Section 87A rebate: 100% applies to salary tax (₹20,000 rebate -> ₹0 salary tax)
        // Section 87A rebate is strictly barred against Section 68 / 112A LTCG
        // LTCG tax = ₹9,375.00 + 4% cess (₹375.00) = ₹9,750.00
        val compResult = CtcInHandDomainCalculator.computeComprehensiveTax(
            normalTaxableIncome = BigDecimal("800000"),
            equityStcgGain = BigDecimal.ZERO,
            equityLtcgGainAbove125k = BigDecimal("75000"),
            isNewRegime = true
        )
        assertEquals(BigDecimal("875000.00"), compResult.totalTaxableIncome)
        assertEquals(BigDecimal("20000.00"), compResult.normalTaxBeforeRebate)
        assertEquals(BigDecimal("20000.00"), compResult.section87aRebate)
        assertEquals(BigDecimal("0.00"), compResult.normalTaxAfterRebate)
        assertEquals(BigDecimal("9375.00"), compResult.ltcgTax)
        assertEquals(BigDecimal("9375.00"), compResult.totalTaxBeforeSurcharge)
        assertEquals(BigDecimal("0.00"), compResult.surchargeAmount)
        assertEquals(BigDecimal("375.00"), compResult.cessAmount)
        assertEquals(BigDecimal("9750.00"), compResult.totalTaxPayable)
    }

    @Test
    fun testSurchargeOnHighIncomeAbove50L() {
        // Taxable income = ₹60,00,000 (exceeds ₹50L threshold for 10% surcharge)
        // Slab tax = 40,000 (up to 12L) + 60,000 (12-16L) + 80,000 (16-20L) + 1,00,000 (20-24L) + 30% of 36L (10,80,000) = ₹13,60,000
        // Wait, for 4L slabs:
        // 0-4L: 0
        // 4-8L (5% of 4L) = 20,000
        // 8-12L (10% of 4L) = 40,000
        // 12-16L (15% of 4L) = 60,000
        // 16-20L (20% of 4L) = 80,000
        // 20-24L (25% of 4L) = 1,00,000
        // >24L (30% of 36L) = 10,80,000
        // Total Base Slab Tax = 20k+40k+60k+80k+100k+1080k = 13,80,000.00
        // Surcharge @ 10% = 1,38,000.00
        // Tax before cess = 15,18,000.00
        // 4% Cess = 60,720.00
        // Total Tax Payable = ₹15,78,720.00
        val tax = CtcInHandDomainCalculator.computeTax(BigDecimal("6000000"), isNewRegime = true)
        assertEquals(BigDecimal("1578720.00"), tax)
    }

    @Test
    fun testSurchargeMarginalReliefNear50Lakhs() {
        // Taxable income = ₹50,10,000 (Marginal relief check)
        // Base tax on ₹50,00,000 = ₹10,80,000.
        // Excess income above ₹50L = ₹10,000.
        // Under statutory marginal relief, tax before cess CANNOT exceed Tax(50L) + Excess Income = ₹10,80,000 + ₹10,000 = ₹10,90,000.
        // (Without marginal relief, it would have been ₹10,83,000 * 1.10 = ₹11,91,300).
        val (surcharge, taxBeforeCess) = CtcInHandDomainCalculator.computeTaxWithSurchargeMarginalRelief(
            taxable = BigDecimal("5010000.00"),
            baseTaxPayable = BigDecimal("1083000.00"),
            isNewRegime = true
        )
        assertEquals(BigDecimal("1090000.00"), taxBeforeCess)
        assertEquals(BigDecimal("7000.00"), surcharge)

        val totalTaxWithCess = CtcInHandDomainCalculator.computeTax(BigDecimal("5010000.00"), isNewRegime = true)
        // ₹10,90,000 * 1.04 = ₹11,33,600.00
        assertEquals(BigDecimal("1133600.00"), totalTaxWithCess)
    }

    @Test
    fun testSurchargeMarginalReliefNear1Crore() {
        // Taxable income = ₹1,00,10,000 (exceeds ₹1 Cr where surcharge jumps from 10% to 15%)
        // Base tax on ₹1,00,00,000 = ₹25,80,000. 10% Surcharge = ₹2,58,000. Tax+Surcharge at 1Cr = ₹28,38,000.
        // Excess income above 1 Cr = ₹10,000.
        // Capped Tax before cess = ₹28,38,000 + ₹10,000 = ₹28,48,000.
        val baseTax = CtcInHandDomainCalculator.computeBaseSlabTax(BigDecimal("10010000.00"), isNewRegime = true)
        val (surcharge, taxBeforeCess) = CtcInHandDomainCalculator.computeTaxWithSurchargeMarginalRelief(
            taxable = BigDecimal("10010000.00"),
            baseTaxPayable = baseTax,
            isNewRegime = true
        )
        assertEquals(BigDecimal("2848000.00"), taxBeforeCess)
        val totalTaxWithCess = CtcInHandDomainCalculator.computeTax(BigDecimal("10010000.00"), isNewRegime = true)
        assertEquals(BigDecimal("2961920.00"), totalTaxWithCess)
    }

    @Test
    fun testSurchargeMarginalReliefAbove2CroresAnd25PercentCap() {
        // Taxable income = ₹2,00,10,000 (exceeds ₹2 Cr where surcharge jumps to 25%, capped at 25% in new regime)
        // Base tax on ₹2,00,00,000 = ₹55,80,000. 15% Surcharge = ₹8,37,000. Total at 2Cr = ₹64,17,000.
        // Excess income above 2 Cr = ₹10,000.
        // Capped Tax before cess = ₹64,17,000 + ₹10,000 = ₹64,27,000.
        val baseTax = CtcInHandDomainCalculator.computeBaseSlabTax(BigDecimal("20010000.00"), isNewRegime = true)
        val (surcharge, taxBeforeCess) = CtcInHandDomainCalculator.computeTaxWithSurchargeMarginalRelief(
            taxable = BigDecimal("20010000.00"),
            baseTaxPayable = baseTax,
            isNewRegime = true
        )
        assertEquals(BigDecimal("6427000.00"), taxBeforeCess)
        val totalTaxWithCess = CtcInHandDomainCalculator.computeTax(BigDecimal("20010000.00"), isNewRegime = true)
        assertEquals(BigDecimal("6684080.00"), totalTaxWithCess)
    }
}
