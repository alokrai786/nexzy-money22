package com.example

import com.example.domain.calculator.AgeBracket
import com.example.domain.calculator.EmploymentType
import com.example.domain.calculator.IncomeTaxEngine
import com.example.domain.calculator.IncomeTaxInput
import com.example.domain.calculator.ResidentialStatus
import com.example.domain.calculator.TaxRegimeChoice
import com.example.domain.calculator.TaxpayerCategory
import com.example.utils.NexzyRemoteConfig
import com.example.utils.TaxSlabConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/**
 * Comprehensive verification suite for FY 2026-27 (AY 2027-28) Income Tax Engine,
 * Remote Config schema validation & fallbacks, and deterministic Layer A tax-saving ideas.
 */
class IncomeTaxEngineTest {

    private fun bd(value: Long): BigDecimal = BigDecimal.valueOf(value).setScale(2)
    private fun assertBdEquals(expected: String, actual: BigDecimal?) {
        assertNotNull("Expected BigDecimal $expected but was null", actual)
        val exp = BigDecimal(expected)
        assertEquals("Expected $exp but was $actual", 0, exp.compareTo(actual!!))
    }

    @Test
    fun `zero income and all validation rejections behave deterministically`() {
        val zeroReport = IncomeTaxEngine.calculate(IncomeTaxInput())
        assertTrue(zeroReport.isValid)
        assertBdEquals("0.00", zeroReport.newRegime?.totalTaxPayable)
        assertBdEquals("0.00", zeroReport.oldRegime?.totalTaxPayable)

        val negativeSalary = IncomeTaxEngine.calculate(IncomeTaxInput(grossSalary = BigDecimal("-50000")))
        assertFalse(negativeSalary.isValid)
        assertTrue(negativeSalary.validationErrors.any { it.field == "grossSalary" })

        val hraExceedsSalary = IncomeTaxEngine.calculate(
            IncomeTaxInput(
                grossSalary = bd(500_000),
                hraExemption = bd(600_000)
            )
        )
        assertFalse(hraExceedsSalary.isValid)
        assertTrue(hraExceedsSalary.validationErrors.any { it.field == "hraExemption" })

        val basicExceedsSalary = IncomeTaxEngine.calculate(
            IncomeTaxInput(
                grossSalary = bd(800_000),
                basicPlusDaAnnual = bd(900_000)
            )
        )
        assertFalse(basicExceedsSalary.isValid)
        assertTrue(basicExceedsSalary.validationErrors.any { it.field == "basicPlusDaAnnual" })
    }

    @Test
    fun `FY 2026-27 New Regime 87A rebate gives zero tax up to 12_75L salary and applies marginal relief above 12L taxable`() {
        // Exact boundary: ₹12,75,000 gross salary - ₹75,000 std ded = ₹12,00,000 taxable -> 87A rebate ₹60,000 -> ₹0 tax
        val atThreshold = IncomeTaxEngine.calculate(IncomeTaxInput(grossSalary = bd(1_275_000)))
        assertTrue(atThreshold.isValid)
        assertBdEquals("1200000.00", atThreshold.newRegime?.normalTaxableIncome)
        assertBdEquals("60000.00", atThreshold.newRegime?.normalTaxBeforeRebate)
        assertBdEquals("60000.00", atThreshold.newRegime?.rebate87A)
        assertBdEquals("0.00", atThreshold.newRegime?.totalTaxPayable)

        // Marginal relief case: ₹12,85,000 gross -> ₹12,10,000 taxable
        // Normal slab tax = ₹60,000 + 15% of ₹10,000 = ₹61,500
        // Excess over ₹12L = ₹10,000 -> Marginal relief = ₹51,500 -> Tax before cess = ₹10,000 + 4% cess = ₹10,400
        val marginalCase = IncomeTaxEngine.calculate(IncomeTaxInput(grossSalary = bd(1_285_000)))
        assertTrue(marginalCase.isValid)
        assertBdEquals("61500.00", marginalCase.newRegime?.normalTaxBeforeRebate)
        assertBdEquals("51500.00", marginalCase.newRegime?.rebateMarginalRelief87A)
        assertBdEquals("10000.00", marginalCase.newRegime?.normalTaxAfterRebate)
        assertBdEquals("400.00", marginalCase.newRegime?.cessAmount)
        assertBdEquals("10400.00", marginalCase.newRegime?.totalTaxPayable)

        // Above break-even (₹13,50,000 gross -> ₹12,75,000 taxable): slab tax = ₹71,250 < excess ₹75,000 -> NO marginal relief
        val aboveBreakEven = IncomeTaxEngine.calculate(IncomeTaxInput(grossSalary = bd(1_350_000)))
        assertBdEquals("0.00", aboveBreakEven.newRegime?.rebateMarginalRelief87A)
        assertBdEquals("71250.00", aboveBreakEven.newRegime?.normalTaxAfterRebate)
        assertBdEquals("74100.00", aboveBreakEven.newRegime?.totalTaxPayable)
    }

    @Test
    fun `FY 2026-27 New Regime top slab above 24L calculates accurately`() {
        // Gross Salary ₹30,75,000 -> Taxable ₹30,00,000
        // 0-4L: 0, 4-8L: 20k, 8-12L: 40k, 12-16L: 60k, 16-20L: 80k, 20-24L: 100k, 24-30L (6L@30%): 180k
        // Total slab tax = ₹4,80,000 + 4% cess (₹19,200) = ₹4,99,200
        val report = IncomeTaxEngine.calculate(IncomeTaxInput(grossSalary = bd(3_075_000)))
        assertBdEquals("3000000.00", report.newRegime?.normalTaxableIncome)
        assertBdEquals("480000.00", report.newRegime?.normalTaxBeforeRebate)
        assertBdEquals("19200.00", report.newRegime?.cessAmount)
        assertBdEquals("499200.00", report.newRegime?.totalTaxPayable)
    }

    @Test
    fun `NRI and HUF do not get Section 87A rebate and Self-Employed gets no standard deduction`() {
        // NRI Salaried ₹12,75,000 -> ₹12L taxable -> NO 87A -> ₹60,000 + 4% cess = ₹62,400
        val nriReport = IncomeTaxEngine.calculate(
            IncomeTaxInput(
                residentialStatus = ResidentialStatus.NRI,
                grossSalary = bd(1_275_000)
            )
        )
        assertBdEquals("0.00", nriReport.newRegime?.rebate87A)
        assertBdEquals("62400.00", nriReport.newRegime?.totalTaxPayable)

        // HUF Resident ₹12,00,000 other income -> NO std ded, NO 87A -> ₹62,400
        val hufReport = IncomeTaxEngine.calculate(
            IncomeTaxInput(
                taxpayerCategory = TaxpayerCategory.HUF,
                otherIncome = bd(1_200_000)
            )
        )
        assertBdEquals("0.00", hufReport.newRegime?.standardDeductionApplied)
        assertBdEquals("0.00", hufReport.newRegime?.rebate87A)
        assertBdEquals("62400.00", hufReport.newRegime?.totalTaxPayable)

        // Self-Employed Resident Individual with ₹12,75,000 business income -> ₹0 std ded -> taxable ₹12,75,000 -> no 87A MR
        val selfEmpReport = IncomeTaxEngine.calculate(
            IncomeTaxInput(
                employmentType = EmploymentType.SELF_EMPLOYED,
                otherIncome = bd(1_275_000)
            )
        )
        assertBdEquals("0.00", selfEmpReport.newRegime?.standardDeductionApplied)
        assertBdEquals("74100.00", selfEmpReport.newRegime?.totalTaxPayable)
    }

    @Test
    fun `Old Regime Senior, Super Senior, 80TTA, 80TTB, and high deduction crossover work accurately`() {
        // Resident Senior (60-79): ₹3L basic exemption in Old Regime + 80TTB ₹50k
        // Salary ₹6,00,000 + Savings/FD Interest ₹40,000
        // Old: Std ₹50k + 80TTB ₹40k = ₹90k -> taxable ₹5,50,000
        // Old Senior Slabs on ₹5.5L: 0-3L=0, 3-5L=10,000, 5-5.5L=10,000 -> ₹20,000 + 4% = ₹20,800
        val seniorReport = IncomeTaxEngine.calculate(
            IncomeTaxInput(
                ageBracket = AgeBracket.SENIOR_60_TO_79,
                grossSalary = bd(600_000),
                savingsOrDepositInterest = bd(40_000)
            )
        )
        assertBdEquals("40000.00", seniorReport.oldRegime?.deduction80TTAorTTBApplied)
        assertBdEquals("550000.00", seniorReport.oldRegime?.normalTaxableIncome)
        assertBdEquals("20800.00", seniorReport.oldRegime?.totalTaxPayable)
        // New Regime is ₹0 under 87A -> New Regime wins
        assertEquals(TaxRegimeChoice.NEW, seniorReport.recommendedRegime)

        // Super Senior (80+): ₹5L nil slab -> ₹5,00,000 taxable in Old = ₹0 even without 87A
        val superSeniorReport = IncomeTaxEngine.calculate(
            IncomeTaxInput(
                ageBracket = AgeBracket.SUPER_SENIOR_80_PLUS,
                employmentType = EmploymentType.SELF_EMPLOYED,
                otherIncome = bd(500_000)
            )
        )
        assertBdEquals("0.00", superSeniorReport.oldRegime?.totalTaxPayable)

        // High-deduction Salaried Individual where Old Regime beats New Regime
        // Gross Salary ₹22,00,000, HRA ₹4,00,000, 80C ₹1,50,000, 80D Self ₹25,000 + Parents Senior ₹50,000, 80CCD(1B) ₹50,000, 24(b) ₹2,00,000
        val oldWinsReport = IncomeTaxEngine.calculate(
            IncomeTaxInput(
                grossSalary = bd(2_200_000),
                hraExemption = bd(400_000),
                deduction80C = bd(150_000),
                deduction80DSelf = bd(25_000),
                deduction80DParents = bd(50_000),
                areParentsSenior = true,
                deduction80CCD1B = bd(50_000),
                selfOccupiedHomeLoanInterest24b = bd(200_000)
            )
        )
        // Old Deductions: 50k std + 4L HRA + 1.5L 80C + 75k 80D + 50k 1B + 2L 24b = 9.25L -> Taxable = 12.75L
        assertBdEquals("1275000.00", oldWinsReport.oldRegime?.normalTaxableIncome)
        assertEquals(TaxRegimeChoice.OLD, oldWinsReport.recommendedRegime)
        assertTrue(oldWinsReport.taxSavedByRecommended > BigDecimal.ZERO)
        assertTrue(oldWinsReport.breakEvenAnalysis?.isOldAlreadyOptimalOrEqual == true)
    }

    @Test
    fun `House Property loss rules differ correctly between New and Old regimes`() {
        val hpReport = IncomeTaxEngine.calculate(
            IncomeTaxInput(
                grossSalary = bd(1_800_000),
                selfOccupiedHomeLoanInterest24b = bd(200_000),
                netLetOutHousePropertyIncome = BigDecimal("-100000")
            )
        )
        // New Regime: 0 loss allowed, entire 1L carried forward; taxable = 18L - 75k = 17,25,000
        assertBdEquals("0.00", hpReport.newRegime?.housePropertyNetAdjustment)
        assertBdEquals("100000.00", hpReport.newRegime?.housePropertyLossCarriedForward)
        assertBdEquals("1725000.00", hpReport.newRegime?.normalTaxableIncome)

        // Old Regime: combined HP loss = 3L -> capped at 2L set-off, 1L carried forward; taxable = 18L - 50k - 2L = 15,50,000
        assertBdEquals("-200000.00", hpReport.oldRegime?.housePropertyNetAdjustment)
        assertBdEquals("100000.00", hpReport.oldRegime?.housePropertyLossCarriedForward)
        assertBdEquals("1550000.00", hpReport.oldRegime?.normalTaxableIncome)
    }

    @Test
    fun `Equity STCG 111A and LTCG 112A never get 87A rebate and Resident BEL shift works while NRI does not`() {
        // Resident Salary ₹8,00,000 (normal taxable ₹7,25,000 -> ₹0 under 87A) + Equity STCG ₹2,00,000 + Equity LTCG ₹2,25,000
        // LTCG exemption ₹1.25L -> ₹1,00,000 taxable @ 12.5% = ₹12,500; STCG ₹2,00,000 @ 20% = ₹40,000
        // Special CG tax = ₹52,500 (no 87A allowed) + 4% cess = ₹54,600
        val cgNoRebate = IncomeTaxEngine.calculate(
            IncomeTaxInput(
                grossSalary = bd(800_000),
                equityStcg = bd(200_000),
                equityLtcg = bd(225_000)
            )
        )
        assertBdEquals("0.00", cgNoRebate.newRegime?.normalTaxAfterRebate)
        assertBdEquals("40000.00", cgNoRebate.newRegime?.equityStcgTax)
        assertBdEquals("12500.00", cgNoRebate.newRegime?.equityLtcgTax)
        assertBdEquals("54600.00", cgNoRebate.newRegime?.totalTaxPayable)

        // Resident with ₹2L normal income and ₹3L STCG under New Regime (BEL = ₹4L) -> ₹2L BEL shifts -> ₹1L taxable STCG -> ₹20,800
        val residentBelShift = IncomeTaxEngine.calculate(
            IncomeTaxInput(
                employmentType = EmploymentType.SELF_EMPLOYED,
                otherIncome = bd(200_000),
                equityStcg = bd(300_000)
            )
        )
        assertBdEquals("200000.00", residentBelShift.newRegime?.basicExemptionShiftedToCg)
        assertBdEquals("20800.00", residentBelShift.newRegime?.totalTaxPayable)

        // Same income for NRI -> NO BEL shift -> full ₹3L STCG @ 20% = ₹60,000 + 4% = ₹62,400
        val nriNoBelShift = IncomeTaxEngine.calculate(
            IncomeTaxInput(
                residentialStatus = ResidentialStatus.NRI,
                employmentType = EmploymentType.SELF_EMPLOYED,
                otherIncome = bd(200_000),
                equityStcg = bd(300_000)
            )
        )
        assertBdEquals("0.00", nriNoBelShift.newRegime?.basicExemptionShiftedToCg)
        assertBdEquals("62400.00", nriNoBelShift.newRegime?.totalTaxPayable)
    }

    @Test
    fun `Surcharge tiers, marginal relief, New 25pct cap vs Old 37pct, and 15pct Equity CG surcharge cap`() {
        // 1. Surcharge Marginal Relief right above ₹50L threshold
        val at50L = IncomeTaxEngine.calculate(
            IncomeTaxInput(
                employmentType = EmploymentType.SELF_EMPLOYED,
                otherIncome = bd(5_000_000)
            )
        )
        val at50LPlus10k = IncomeTaxEngine.calculate(
            IncomeTaxInput(
                employmentType = EmploymentType.SELF_EMPLOYED,
                otherIncome = bd(5_010_000)
            )
        )
        // Marginal relief must activate and ensure pre-cess increase <= ₹10,000!
        assertTrue(at50LPlus10k.newRegime!!.surchargeMarginalRelief > BigDecimal.ZERO)
        val preCess50L = at50L.newRegime!!.totalBasicTaxBeforeSurcharge + at50L.newRegime!!.surchargeAfterRelief
        val preCess50L10k = at50LPlus10k.newRegime!!.totalBasicTaxBeforeSurcharge + at50LPlus10k.newRegime!!.surchargeAfterRelief
        assertTrue((preCess50L10k - preCess50L) <= bd(10_000))

        // 2. Super-rich ₹6 Crore income: New Regime capped at 25% surcharge vs Old Regime 37% surcharge
        val superRich = IncomeTaxEngine.calculate(
            IncomeTaxInput(
                employmentType = EmploymentType.SELF_EMPLOYED,
                otherIncome = bd(60_000_000),
                equityStcg = bd(5_000_000) // Also verify 15% CG surcharge cap!
            )
        )
        assertTrue(superRich.isValid)
        assertBdEquals("25.0", superRich.newRegime?.surchargeRateNormalPercent)
        assertBdEquals("15.0", superRich.newRegime?.surchargeRateSpecialCgPercent)
        assertBdEquals("37.0", superRich.oldRegime?.surchargeRateNormalPercent)
        assertBdEquals("15.0", superRich.oldRegime?.surchargeRateSpecialCgPercent)
        assertEquals(TaxRegimeChoice.NEW, superRich.recommendedRegime)
    }

    @Test
    fun `Break-even deduction solver accurately identifies required Old Regime deductions`() {
        // Gross Salary ₹16,00,000, zero Old deductions initially -> New Regime wins
        val report = IncomeTaxEngine.calculate(IncomeTaxInput(grossSalary = bd(1_600_000)))
        val breakEven = report.breakEvenAnalysis
        assertNotNull(breakEven)
        assertFalse(breakEven!!.isOldAlreadyOptimalOrEqual)
        assertTrue(breakEven.isBreakEvenAchievable)
        val needed = breakEven.additionalOldDeductionsNeeded!!
        assertTrue("Expected positive break-even deduction", needed > BigDecimal.ZERO)

        // Feeding `needed` back into Old Regime 80C/Other check (via 24b + 80C + HRA) makes Old <= New
        val verifyCheck = IncomeTaxEngine.calculate(
            IncomeTaxInput(
                grossSalary = bd(1_600_000),
                hraExemption = needed
            )
        )
        assertTrue(verifyCheck.oldRegime!!.totalTaxPayable <= verifyCheck.newRegime!!.totalTaxPayable)
    }

    @Test
    fun `NexzyRemoteConfig rejects malformed, outdated FY, unsupported schema, and non-monotonic slabs cleanly`() {
        val fallback = TaxSlabConfig.CONFIG_2026_27

        val emptyRes = NexzyRemoteConfig.getValidatedCurrentTaxConfig("")
        assertTrue(emptyRes.isFallbackUsed)
        assertEquals(fallback.configVersion, emptyRes.config.configVersion)

        val brokenRes = NexzyRemoteConfig.getValidatedCurrentTaxConfig("{not_valid_json")
        assertTrue(brokenRes.isFallbackUsed)
        assertNotNull(brokenRes.validationNotice)

        val wrongFyJson = """{"schema_version":2,"financial_year":"2024-25","standard_deduction_new":"75000"}"""
        val wrongFyRes = NexzyRemoteConfig.getValidatedCurrentTaxConfig(wrongFyJson)
        assertTrue(wrongFyRes.isFallbackUsed)
        assertTrue(wrongFyRes.validationNotice!!.contains("2024-25"))

        val wrongSchemaJson = """{"schema_version":99,"financial_year":"2026-27"}"""
        val wrongSchemaRes = NexzyRemoteConfig.getValidatedCurrentTaxConfig(wrongSchemaJson)
        assertTrue(wrongSchemaRes.isFallbackUsed)
        assertTrue(wrongSchemaRes.validationNotice!!.contains("schema_version"))

        val nonMonotonicSlabJson = """{"schema_version":2,"financial_year":"2026-27","new_slabs":[{"cap":"800000","rate":"0"},{"cap":"400000","rate":"5"},{"cap":null,"rate":"30"}]}"""
        val nonMonoRes = NexzyRemoteConfig.getValidatedCurrentTaxConfig(nonMonotonicSlabJson)
        assertTrue(nonMonoRes.isFallbackUsed)
        assertTrue(nonMonoRes.validationNotice!!.contains("non-monotonic", ignoreCase = true))

        val validRemoteJson = """{"schema_version":2,"config_version":"2026.27.2","financial_year":"2026-27","standard_deduction_new":"80000.00","cess_rate":"4.0"}"""
        val validRes = NexzyRemoteConfig.getValidatedCurrentTaxConfig(validRemoteJson)
        assertFalse(validRes.isFallbackUsed)
        assertEquals("2026.27.2", validRes.config.configVersion)
        assertBdEquals("80000.00", validRes.config.standardDeductionNewRegime)
    }

    @Test
    fun `Layer A deterministic tax-saving ideas respect eligibility and never suggest ineligible claims`() {
        // Self-employed HUF must NEVER receive HRA or Employer NPS 80CCD(2) or Individual 80CCD(1B)
        val selfEmpReport = IncomeTaxEngine.calculate(
            IncomeTaxInput(
                taxpayerCategory = TaxpayerCategory.HUF,
                employmentType = EmploymentType.SELF_EMPLOYED,
                otherIncome = bd(2_000_000)
            )
        )
        val hufAdvisory = IncomeTaxEngine.generateDeterministicTaxSavingIdeas(selfEmpReport)
        assertTrue(hufAdvisory.isEligibleForIdeas)
        assertFalse(hufAdvisory.ideas.any { it.id.contains("hra") })
        assertFalse(hufAdvisory.ideas.any { it.id.contains("80ccd2") })
        assertFalse(hufAdvisory.ideas.any { it.id.contains("80ccd1b") })
        assertTrue(hufAdvisory.layerBStatusNotice.contains("disabled", ignoreCase = true))
        assertTrue(hufAdvisory.disclaimer.contains("Not formal Chartered Accountant", ignoreCase = true))

        // Salaried Individual with ₹18L salary gets 80CCD(2), 80C, 80D, 80CCD(1B), HRA
        val salariedReport = IncomeTaxEngine.calculate(
            IncomeTaxInput(
                grossSalary = bd(1_800_000)
            )
        )
        val salariedAdvisory = IncomeTaxEngine.generateDeterministicTaxSavingIdeas(salariedReport)
        assertTrue(salariedAdvisory.ideas.any { it.id == "80ccd2_employer_nps" })
        assertTrue(salariedAdvisory.ideas.any { it.id == "80c_investment_headroom" })
        assertTrue(salariedAdvisory.ideas.any { it.id == "10_13a_hra_rent" })

        // Zero-tax salary ₹10L should return zero-tax liquidity advice instead of bogus savings
        val zeroTaxReport = IncomeTaxEngine.calculate(IncomeTaxInput(grossSalary = bd(1_000_000)))
        val zeroAdvisory = IncomeTaxEngine.generateDeterministicTaxSavingIdeas(zeroTaxReport)
        assertTrue(zeroAdvisory.ideas.any { it.id == "zero_tax_wealth_focus" })
    }
}
