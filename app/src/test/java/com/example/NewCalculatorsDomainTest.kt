package com.example

import com.example.domain.calculator.*
import com.example.utils.CurrencyFormatter
import com.example.utils.NexzyRemoteConfig
import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal

class NewCalculatorsDomainTest {

    // =========================================================================
    // 1. GRATUITY CALCULATOR TESTS (SECTION 4(2) LEGAL RULE VERIFICATION)
    // =========================================================================

    @Test
    fun `test gratuity legal rounding rule - more than 6 months vs exactly 6 months`() {
        val basic = BigDecimal("50000")

        // Case A: 9 years 7 months (more than 6 months -> rounds up to 10 years)
        val input7Months = GratuityInputs(
            monthlyBasicPlusDa = basic,
            completedYears = 9,
            additionalMonths = 7,
            additionalDays = 0,
            isCoveredUnderAct = true
        )
        val res7Months = GratuityDomainCalculator.calculate(input7Months)
        println("=== GRATUITY CASE A: 9 Years 7 Months ===")
        println("Inputs: Basic=₹$basic, Years=9, Months=7, Days=0, Covered=true")
        println("Outputs: Effective Years=${res7Months.roundedYearsOfService}, Gratuity=₹${res7Months.calculatedGratuity}, Tax-Free=₹${res7Months.taxExemptGratuity}, Taxable=₹${res7Months.taxableGratuity}")
        assertEquals(10, res7Months.roundedYearsOfService)
        assertEquals(BigDecimal("288461.54"), res7Months.calculatedGratuity)

        // Case B: 9 years 6 months 0 days (exactly 6 months -> does NOT round up -> 9 years)
        val input6Months = GratuityInputs(
            monthlyBasicPlusDa = basic,
            completedYears = 9,
            additionalMonths = 6,
            additionalDays = 0,
            isCoveredUnderAct = true
        )
        val res6Months = GratuityDomainCalculator.calculate(input6Months)
        println("=== GRATUITY CASE B: 9 Years 6 Months 0 Days ===")
        println("Inputs: Basic=₹$basic, Years=9, Months=6, Days=0, Covered=true")
        println("Outputs: Effective Years=${res6Months.roundedYearsOfService}, Gratuity=₹${res6Months.calculatedGratuity}, Tax-Free=₹${res6Months.taxExemptGratuity}, Taxable=₹${res6Months.taxableGratuity}")
        assertEquals(9, res6Months.roundedYearsOfService)
        assertEquals(BigDecimal("259615.38"), res6Months.calculatedGratuity) // 50,000 * 15 * 9 / 26

        // Case C: 9 years 6 months 1 day (strictly in excess of 6 months -> rounds up to 10 years)
        val input6Months1Day = GratuityInputs(
            monthlyBasicPlusDa = basic,
            completedYears = 9,
            additionalMonths = 6,
            additionalDays = 1,
            isCoveredUnderAct = true
        )
        val res6Months1Day = GratuityDomainCalculator.calculate(input6Months1Day)
        println("=== GRATUITY CASE C: 9 Years 6 Months 1 Day ===")
        println("Inputs: Basic=₹$basic, Years=9, Months=6, Days=1, Covered=true")
        println("Outputs: Effective Years=${res6Months1Day.roundedYearsOfService}, Gratuity=₹${res6Months1Day.calculatedGratuity}, Tax-Free=₹${res6Months1Day.taxExemptGratuity}, Taxable=₹${res6Months1Day.taxableGratuity}")
        assertEquals(10, res6Months1Day.roundedYearsOfService)
        assertEquals(BigDecimal("288461.54"), res6Months1Day.calculatedGratuity)

        // Case D: 9 years 5 months (less than 6 months -> does NOT round up -> 9 years)
        val input5Months = GratuityInputs(
            monthlyBasicPlusDa = basic,
            completedYears = 9,
            additionalMonths = 5,
            additionalDays = 0,
            isCoveredUnderAct = true
        )
        val res5Months = GratuityDomainCalculator.calculate(input5Months)
        println("=== GRATUITY CASE D: 9 Years 5 Months ===")
        println("Inputs: Basic=₹$basic, Years=9, Months=5, Days=0, Covered=true")
        println("Outputs: Effective Years=${res5Months.roundedYearsOfService}, Gratuity=₹${res5Months.calculatedGratuity}, Tax-Free=₹${res5Months.taxExemptGratuity}, Taxable=₹${res5Months.taxableGratuity}")
        assertEquals(9, res5Months.roundedYearsOfService)
        assertEquals(BigDecimal("259615.38"), res5Months.calculatedGratuity)
    }

    @Test
    fun `test gratuity not covered under act - 15 by 30 days`() {
        val inputs = GratuityInputs(
            monthlyBasicPlusDa = BigDecimal("50000"),
            completedYears = 10,
            additionalMonths = 8,
            isCoveredUnderAct = false // Not covered: only completed years count, 30 days
        )
        val result = GratuityDomainCalculator.calculate(inputs)
        assertEquals(10, result.roundedYearsOfService)
        assertEquals(BigDecimal("250000.00"), result.calculatedGratuity)
    }

    @Test
    fun `test gratuity ceiling of 20 Lakhs tax exemption`() {
        val inputs = GratuityInputs(
            monthlyBasicPlusDa = BigDecimal("500000"),
            completedYears = 10,
            additionalMonths = 0,
            isCoveredUnderAct = true
        )
        val result = GratuityDomainCalculator.calculate(inputs)
        // 500,000 * 15 * 10 / 26 = 28,84,615.38
        assertEquals(BigDecimal("2884615.38"), result.calculatedGratuity)
        assertEquals(BigDecimal("2000000.00"), result.taxExemptGratuity)
        assertEquals(BigDecimal("884615.38"), result.taxableGratuity)
    }

    // =========================================================================
    // 2. SSY CALCULATOR TESTS (YEARLY BALANCE TABLE & EXACT ASSERTIONS)
    // =========================================================================

    @Test
    fun `test ssy exact golden test - 150000 yearly deposit at 8 point 2 percent`() {
        val inputs = SsyInputs(
            girlCurrentAge = 0,
            yearlyDeposit = BigDecimal("150000"),
            startYear = 2024,
            interestRatePercent = BigDecimal("8.2")
        )

        val result = SsyDomainCalculator.calculate(inputs)

        println("=== SSY 21-YEAR BALANCE PROGRESSION (₹1,50,000/yr @ 8.2%) ===")
        println("PolicyYr | CalYear | Age | Opening (₹)   | Deposit (₹) | Interest (₹) | Closing (₹)")
        println("---------+---------+-----+---------------+-------------+--------------+--------------")
        for (row in result.yearlySchedule) {
            System.out.printf(
                "%8d | %7d | %3d | %13s | %11s | %12s | %13s%n",
                row.policyYear,
                row.calendarYear,
                row.girlAge,
                row.openingBalance.toPlainString(),
                row.depositMade.toPlainString(),
                row.interestEarned.toPlainString(),
                row.closingBalance.toPlainString()
            )
        }

        // Exact Golden Assertions
        assertEquals(21, result.yearlySchedule.size)
        assertEquals(BigDecimal("2250000.00"), result.totalDeposited)
        assertEquals(BigDecimal("4932119.22"), result.totalInterestEarned)
        assertEquals(BigDecimal("7182119.22"), result.maturityAmount)
        assertEquals(2045, result.maturityYear)

        // Year 15 closing balance
        assertEquals(BigDecimal("4475989.35"), result.yearlySchedule[14].closingBalance)
        // Year 16 opening & zero deposit
        assertEquals(BigDecimal("4475989.35"), result.yearlySchedule[15].openingBalance)
        assertEquals(BigDecimal("0.00"), result.yearlySchedule[15].depositMade)
        // Year 21 exact closing
        assertEquals(BigDecimal("7182119.22"), result.yearlySchedule[20].closingBalance)
    }

    // =========================================================================
    // 3. CTC TO IN-HAND CALCULATOR & MARGINAL RELIEF TESTS
    // =========================================================================

    @Test
    fun `test ctc to in-hand full breakdown printouts for 12L 18L 30L New and 18L Old`() {
        // Case 1: ₹12L CTC New Regime
        val ctc12LNew = CtcInHandInputs(
            annualCtc = BigDecimal("1200000"),
            basicSalaryPercent = BigDecimal("40.0"),
            variablePayPercent = BigDecimal("10.0"),
            isEmployerPfEnabled = true,
            isPfWageCeilingEnabled = false,
            isGratuityEnabled = true,
            isNewTaxRegime = true,
            professionalTaxState = ProfessionalTaxState.MAHARASHTRA
        )
        val res12L = CtcInHandDomainCalculator.calculate(ctc12LNew)
        printBreakdown("CASE 1: ₹12L CTC (New Regime)", res12L)
        assertEquals(BigDecimal("1200000.00"), res12L.annualCtc)
        assertEquals(BigDecimal("0.00"), res12L.annualTds) // Rebated under 87A
        assertEquals(BigDecimal("0.00"), res12L.monthlyTds)
        assertEquals(BigDecimal("78267.67"), res12L.monthlyInHand)

        // Case 2: ₹18L CTC New Regime
        val ctc18LNew = CtcInHandInputs(
            annualCtc = BigDecimal("1800000"),
            basicSalaryPercent = BigDecimal("40.0"),
            variablePayPercent = BigDecimal("10.0"),
            isEmployerPfEnabled = true,
            isPfWageCeilingEnabled = false,
            isGratuityEnabled = true,
            isNewTaxRegime = true,
            professionalTaxState = ProfessionalTaxState.MAHARASHTRA
        )
        val res18L = CtcInHandDomainCalculator.calculate(ctc18LNew)
        printBreakdown("CASE 2: ₹18L CTC (New Regime)", res18L)
        assertEquals(BigDecimal("1800000.00"), res18L.annualCtc)
        assertEquals(BigDecimal("125625.34"), res18L.annualTds)
        assertEquals(BigDecimal("10468.78"), res18L.monthlyTds)
        assertEquals(BigDecimal("107036.89"), res18L.monthlyInHand)

        // Case 3: ₹30L CTC New Regime
        val ctc30LNew = CtcInHandInputs(
            annualCtc = BigDecimal("3000000"),
            basicSalaryPercent = BigDecimal("40.0"),
            variablePayPercent = BigDecimal("10.0"),
            isEmployerPfEnabled = true,
            isPfWageCeilingEnabled = false,
            isGratuityEnabled = true,
            isNewTaxRegime = true,
            professionalTaxState = ProfessionalTaxState.MAHARASHTRA
        )
        val res30L = CtcInHandDomainCalculator.calculate(ctc30LNew)
        printBreakdown("CASE 3: ₹30L CTC (New Regime)", res30L)
        assertEquals(BigDecimal("3000000.00"), res30L.annualCtc)
        assertEquals(BigDecimal("412863.36"), res30L.annualTds)
        assertEquals(BigDecimal("34405.28"), res30L.monthlyTds)
        assertEquals(BigDecimal("161576.39"), res30L.monthlyInHand)

        // Case 4: ₹18L CTC Old Regime with ₹3L rent in a metro and ₹1.5L 80C
        val ctc18LOld = CtcInHandInputs(
            annualCtc = BigDecimal("1800000"),
            basicSalaryPercent = BigDecimal("40.0"),
            variablePayPercent = BigDecimal("10.0"),
            isEmployerPfEnabled = true,
            isPfWageCeilingEnabled = false,
            isGratuityEnabled = true,
            isNewTaxRegime = false,
            professionalTaxState = ProfessionalTaxState.MAHARASHTRA,
            monthlyRentPaid = BigDecimal("25000"), // ₹3L annual rent
            isMetroCity = true,
            deduction80C = BigDecimal("150000")
        )
        val res18LOld = CtcInHandDomainCalculator.calculate(ctc18LOld)
        printBreakdown("CASE 4: ₹18L CTC (Old Regime, Metro Rent ₹3L, 80C ₹1.5L)", res18LOld)
        assertEquals(BigDecimal("228000.00"), res18LOld.hraExemption)
        assertEquals(BigDecimal("195302.02"), res18LOld.annualTds)
        assertEquals(BigDecimal("16275.17"), res18LOld.monthlyTds)
        assertEquals(BigDecimal("101230.50"), res18LOld.monthlyInHand)
    }

    private fun printBreakdown(title: String, res: CtcInHandResult) {
        println("============================================================")
        println(title)
        println("============================================================")
        println("Annual CTC               : ₹${res.annualCtc}")
        println("Monthly Gross Salary     : ₹${res.grossMonthlySalary}")
        println("Monthly Employee PF (12%): ₹${res.monthlyEmployeePf}")
        println("Monthly Employer PF (12%): ₹${res.monthlyEmployerPf}")
        println("Monthly Gratuity (4.81%) : ₹${res.monthlyGratuity}")
        println("Monthly Professional Tax : ₹${res.monthlyProfessionalTax}")
        println("HRA Exemption (Annual)   : ₹${res.hraExemption}")
        println("Taxable Income (Annual)  : ₹${res.taxableIncome}")
        println("Annual Tax (Inc. Cess)   : ₹${res.annualTds}")
        println("Monthly TDS (Income Tax) : ₹${res.monthlyTds}")
        println("Monthly In-Hand Salary   : ₹${res.monthlyInHand}")
        println("Annual In-Hand Salary    : ₹${res.annualInHand}")
        println()
    }

    @Test
    fun `test new regime marginal relief for taxable income just above 12 lakh`() {
        // Budget 2025: Income up to ₹12 Lakh has ₹0 tax.
        // For income just above ₹12 Lakh, Section 87A Marginal Relief caps tax before cess
        // to the excess income earned above ₹12 Lakh.

        // Subcase 1: Exactly ₹12,00,000 -> Tax is ₹0
        val taxAt12L = CtcInHandDomainCalculator.computeTax(BigDecimal("1200000"), isNewRegime = true)
        assertEquals(BigDecimal("0.00"), taxAt12L)

        // Subcase 2: ₹12,10,000 (₹10,000 above ₹12 Lakh)
        // Slab tax without relief = 20,000 (4-8L) + 40,000 (8-12L) + 1,500 (10k @ 15%) = ₹61,500.
        // Excess over 12L = ₹10,000.
        // Marginal relief caps tax before cess to ₹10,000.
        // With 4% cess: 10,000 * 1.04 = ₹10,400.00!
        val taxableJustAbove = BigDecimal("1210000")
        val taxWithRelief = CtcInHandDomainCalculator.computeTax(taxableJustAbove, isNewRegime = true)
        println("=== MARGINAL RELIEF TEST (Taxable: ₹12,10,000) ===")
        println("Taxable Income       : ₹$taxableJustAbove")
        println("Tax with Relief (Cess): ₹$taxWithRelief")
        assertEquals(BigDecimal("10400.00"), taxWithRelief)

        // Subcase 3: ₹12,01,000 (₹1,000 above ₹12 Lakh)
        // Marginal relief caps tax before cess to ₹1,000.
        // With 4% cess: 1,000 * 1.04 = ₹1,040.00!
        val taxAt1201k = CtcInHandDomainCalculator.computeTax(BigDecimal("1201000"), isNewRegime = true)
        println("Taxable: ₹12,01,000 -> Tax with Relief: ₹$taxAt1201k")
        assertEquals(BigDecimal("1040.00"), taxAt1201k)
    }

    // =========================================================================
    // 4. REMOTE CONFIG VALIDATION & STRING PARSING TESTS
    // =========================================================================

    @Test
    fun `test remote config string parsing and sanity bounds validation`() {
        // Normal valid in-range value
        val validRate = NexzyRemoteConfig.getSanitizedBigDecimal(
            "dummy_valid_key",
            defaultVal = BigDecimal("8.2"),
            min = BigDecimal("1.0"),
            max = BigDecimal("20.0")
        )
        assertEquals(BigDecimal("8.2"), validRate)

        // Verify direct accessors read correctly from safe defaults
        assertEquals(BigDecimal("8.2"), NexzyRemoteConfig.ssyInterestRate)
        assertEquals(BigDecimal("2000000.0"), NexzyRemoteConfig.gratuityTaxExemptCeiling)
        assertEquals(5, NexzyRemoteConfig.gratuityMinServiceYears)
        assertEquals(BigDecimal("12.5"), NexzyRemoteConfig.ltcgEquityRate)
        assertEquals(BigDecimal("125000.0"), NexzyRemoteConfig.ltcgExemptionLimit)
        assertEquals(BigDecimal("4.0"), NexzyRemoteConfig.cessRate)
        assertEquals(BigDecimal("1200000.0"), NexzyRemoteConfig.newRegimeRebateLimit87A)
        assertEquals(BigDecimal("500000.0"), NexzyRemoteConfig.oldRegimeRebateLimit87A)

        // Professional tax dynamic table check
        assertEquals(BigDecimal("2500.0"), NexzyRemoteConfig.getProfessionalTaxAnnual("MAHARASHTRA"))
        assertEquals(BigDecimal("2400.0"), NexzyRemoteConfig.getProfessionalTaxAnnual("KARNATAKA"))
    }

    // =========================================================================
    // 5. LUMPSUM & RD TESTS
    // =========================================================================

    @Test
    fun `test lumpsum golden test - 1 Lakh at 12 percent for 10 years`() {
        val inputs = LumpsumInputs(
            investmentAmount = BigDecimal("100000"),
            expectedReturnRatePercent = BigDecimal("12.0"),
            tenureYears = 10,
            isInflationAdjusted = false,
            isLtcgTaxEstimateEnabled = false
        )
        val result = LumpsumDomainCalculator.calculate(inputs)
        assertEquals(BigDecimal("100000.00"), result.investedAmount)
        assertEquals(310584, result.finalMaturityValue.toLong())
        assertEquals(210584, result.totalGains.toLong())
        assertEquals(10, result.yearlyBreakdown.size)
    }

    @Test
    fun `test rd golden test - 1000 per month at 6 percent for 12 months`() {
        val inputs = RdInputs(
            monthlyDeposit = BigDecimal("1000"),
            annualRatePercent = BigDecimal("6.0"),
            tenureMonths = 12,
            isSeniorCitizen = false
        )
        val result = RdDomainCalculator.calculate(inputs)
        assertEquals(BigDecimal("12000.00"), result.totalDeposited)
        assertEquals(12395, result.maturityValue.toLong())
        assertEquals(395, result.interestEarned.toLong())
        assertFalse(result.isTdsApplicable)
    }

    @Test
    fun `test currency formatter Indian numbering and words hint`() {
        assertEquals("₹12,34,567", CurrencyFormatter.formatInr(BigDecimal("1234567"), showDecimals = false))
        assertEquals("₹10.50", CurrencyFormatter.formatInr(BigDecimal("10.50"), showDecimals = true))
        assertEquals("12.5 Lakh", CurrencyFormatter.formatInWords(BigDecimal("1250000")))
        assertEquals("1.25 Crore", CurrencyFormatter.formatInWords(BigDecimal("12500000")))
        assertEquals("50 Thousand", CurrencyFormatter.formatInWords(BigDecimal("50000")))
    }
}
