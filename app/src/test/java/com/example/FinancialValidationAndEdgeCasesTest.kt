package com.example

import com.example.model.*
import com.example.utils.CurrencyFormatter
import com.example.utils.FinancialCalculators
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

class FinancialValidationAndEdgeCasesTest {

    // =========================================================================
    // PHASE 4: INDEPENDENT MATHEMATICAL ORACLE VERIFICATION
    // =========================================================================

    @Test
    fun `Test 1 - SIP Independent Verification Beginning vs End of Month`() {
        // Inputs from Prompt: Monthly = ₹10,000, Return = 12%, Tenure = 10 years (120 months)
        val p = 10000.0
        val r = 12.0
        val years = 10
        val n = years * 12
        val i = (r / 100.0) / 12.0 // 0.01 per month

        // Independent oracle calculation:
        val expectedInvested = p * n // ₹12,00,000
        // Ordinary annuity (contributions at END of month):
        val ordinaryAnnuityMaturity = p * (((1.0 + i).pow(n.toDouble()) - 1.0) / i)
        // Annuity due (contributions at BEGINNING of month):
        val annuityDueMaturity = ordinaryAnnuityMaturity * (1.0 + i)

        val result = FinancialCalculators.calculateSip(p, r, years)

        // 1. Contributions verification
        assertEquals(expectedInvested, result.investedAmount, 0.001)
        assertEquals(1200000.0, result.investedAmount, 0.001)

        // 2. Timing convention documentation & assertion:
        // NexzyMoney implements the industry-standard Annuity Due convention (invested on SIP debit date)
        assertEquals(annuityDueMaturity, result.totalValue, 0.01)
        assertTrue(result.totalValue in 2323000.0..2324000.0) // ~₹23.23 Lakhs
        assertTrue(ordinaryAnnuityMaturity in 2300000.0..2301000.0) // End-of-month is ~₹23.00 Lakhs as noted in brief
        assertEquals(result.totalValue - result.investedAmount, result.estReturns, 0.01)
    }

    @Test
    fun `Test 2 - CAGR Independent Verification`() {
        // Prompt Inputs: Initial = ₹1,00,000, Final = ₹2,00,000, Duration = 5 years
        val initial = 100000.0
        val finalVal = 200000.0
        val duration = 5.0

        // Independent oracle formula: (Final / Initial)^(1 / duration) - 1
        val expectedCagr = ((finalVal / initial).pow(1.0 / duration) - 1.0) * 100.0 // 14.8698...%
        val expectedAbsReturn = ((finalVal - initial) / initial) * 100.0 // 100.0%

        val result = FinancialCalculators.calculateCagr(initial, finalVal, duration)

        assertEquals(expectedAbsReturn, result.absoluteReturnPercent, 0.001)
        assertEquals(expectedCagr, result.cagrPercent, 0.001)
        assertEquals(14.87, result.cagrPercent, 0.01)
        assertEquals(2.0, result.wealthMultiplier, 0.001)
    }

    @Test
    fun `Test 3 - Rule of 72, 114, 144 Independent Verification`() {
        // Prompt Input: 8% annual return
        val returnRate = 8.0
        val result = FinancialCalculators.calculateRule72(returnRate)

        // 72 / 8 = 9.0 years to double
        assertEquals(9.0, result.yearsToDouble, 0.001)
        // 114 / 8 = 14.25 years to triple
        assertEquals(14.25, result.yearsToTriple, 0.001)
        // 144 / 8 = 18.0 years to quadruple
        assertEquals(18.0, result.yearsToQuadruple, 0.001)
    }

    @Test
    fun `Test 4 - Loan EMI and Amortization Independent Verification`() {
        // Prompt Inputs: Principal = ₹10,00,000, Rate = 12% p.a., Tenure = 60 months (5 years)
        val principal = 1000000.0
        val annualRate = 12.0
        val tenureYears = 5
        val n = tenureYears * 12 // 60
        val r = (annualRate / 100.0) / 12.0 // 0.01

        // Independent oracle formula: P * r * (1+r)^n / ((1+r)^n - 1)
        val factor = (1.0 + r).pow(n.toDouble())
        val expectedEmi = principal * r * factor / (factor - 1.0) // 22244.4476...

        val result = FinancialCalculators.calculateHomeLoanEmi(principal, annualRate, tenureYears)

        assertEquals(expectedEmi, result.monthlyEmi, 0.01)
        assertEquals(22244.0, result.monthlyEmi, 1.0) // Matches ~₹22,244 requirement

        val expectedTotalPayment = expectedEmi * n
        assertEquals(expectedTotalPayment, result.totalPayment, 0.01)
        val expectedTotalInterest = expectedTotalPayment - principal
        assertEquals(expectedTotalInterest, result.totalInterest, 0.01)

        // Verify full Amortization Schedule
        val schedule = FinancialCalculators.generateAmortizationSchedule(principal, annualRate, tenureYears)
        assertEquals(5, schedule.size)
        // Outstanding balance reaches 0 at end of loan term
        assertEquals(0.0, schedule.last().remainingBalance, 0.01)
        // Total principal paid across schedule reconciles to initial principal
        assertEquals(principal, schedule.last().totalPrincipalPaidSoFar, 1.0)
    }

    @Test
    fun `Test 6 - Currency Conversion and Trip Budget Verification`() {
        // Prompt Scenario: 1 USD = ₹83, USD 100 = ₹8,300 before fees
        val exchangeRate = 83.0
        val usdAmount = 100.0
        val baseInr = usdAmount * exchangeRate
        assertEquals(8300.0, baseInr, 0.001)

        // Trip budget engine with standard bank markup (3.5% + 18% GST on markup)
        val tripResult = FinancialCalculators.calculateTripBudget(
            destinationName = "USA",
            currency = GlobalCurrency.USD,
            exchangeRate = 83.0,
            tripDays = 1,
            numberOfTravelers = 1,
            flightCostInrPerPerson = 0.0,
            stayDailyForeign = 100.0, // 100 USD total spend
            foodDailyForeignPerPerson = 0.0,
            activitiesDailyForeignPerPerson = 0.0,
            transportDailyForeign = 0.0,
            shoppingForeignTotal = 0.0,
            bankForexMarkupPercent = 3.5
        )

        assertEquals(100.0, tripResult.totalForeignSpend, 0.01)
        assertEquals(8300.0, tripResult.baseSpendInr, 0.01)
        // 3.5% markup on ₹8,300 = ₹290.50
        assertEquals(290.50, tripResult.standardBankForexMarkupInr, 0.01)
        // 18% GST on ₹290.50 markup = ₹52.29
        assertEquals(52.29, tripResult.gstOnMarkupInr, 0.01)
        // Total bank charges = ₹342.79
        val expectedCharges = 290.50 + 52.29
        assertEquals(expectedCharges, tripResult.totalBankChargesInr, 0.01)
        assertEquals(expectedCharges, tripResult.zeroForexCardSavingsInr, 0.01)
        assertEquals(8300.0 + expectedCharges, tripResult.grandTotalTripCostInr, 0.01)
    }

    @Test
    fun `Test 7 - Savings Goal Tracker Independent Verification`() {
        // Prompt Inputs: Goal = ₹1,00,000, Current savings = ₹25,000, Monthly savings = ₹5,000
        val goal = SavingsGoal(
            id = "test_goal",
            name = "Test Vehicle Goal",
            category = GoalCategory.VEHICLE,
            targetAmount = 100000.0,
            currentSaved = 25000.0,
            monthlySavingsRate = 5000.0
        )

        // Expected: Progress 25%, Remaining 75,000, Timeline without interest 15 months
        assertEquals(0.25f, goal.progressRatio, 0.001f)
        assertEquals(25, goal.progressPercent)
        assertEquals(75000.0, goal.remainingAmount, 0.001)
        assertEquals(15, goal.monthsToReachGoal)
        assertEquals("1 yr 3 mos left", goal.timeEstimateLabel)
        assertFalse(goal.isCompleted)

        // Test extra boost of ₹2,500/mo (Total ₹7,500/mo) => ceil(75,000 / 7,500) = 10 months
        assertEquals(10, goal.calculateMonthsWithBoost(2500.0))
    }

    @Test
    fun `Test 8 - SWP 3 Scenarios (Corpus grows, Corpus survives, Corpus exhausted)`() {
        // Scenario A: Corpus grows despite withdrawals
        // 1 Crore corpus, ₹40,000/mo withdrawal (₹4.8L/yr = 4.8%), earning 10% p.a.
        val growing = FinancialCalculators.calculateSwp(
            initialCorpus = 10000000.0,
            monthlyWithdrawal = 40000.0,
            annualReturnRate = 10.0,
            tenureYears = 10
        )
        assertFalse(growing.isDepleted)
        assertTrue(growing.finalRemainingCorpus > growing.initialCorpus)
        assertTrue(growing.statusSummary.contains("Zero Capital Erosion"))

        // Scenario B: Corpus declines but survives selected period
        // 50 Lakh corpus, ₹35,000/mo withdrawal, earning 6% p.a. over 15 years
        val surviving = FinancialCalculators.calculateSwp(
            initialCorpus = 5000000.0,
            monthlyWithdrawal = 35000.0,
            annualReturnRate = 6.0,
            tenureYears = 15
        )
        assertFalse(surviving.isDepleted)
        assertTrue(surviving.finalRemainingCorpus > 0.0)
        assertTrue(surviving.finalRemainingCorpus < surviving.initialCorpus)
        assertTrue(surviving.statusSummary.contains("Sustainable withdrawal"))

        // Scenario C: Corpus exhausted prematurely
        // 20 Lakh corpus, ₹80,000/mo withdrawal, earning 5% p.a. over 10 years
        val depleted = FinancialCalculators.calculateSwp(
            initialCorpus = 2000000.0,
            monthlyWithdrawal = 80000.0,
            annualReturnRate = 5.0,
            tenureYears = 10
        )
        assertTrue(depleted.isDepleted)
        assertEquals(0.0, depleted.finalRemainingCorpus, 0.01)
        assertNotNull(depleted.depletionYear)
        assertTrue(depleted.depletionYear!! < 10)
        assertTrue(depleted.statusSummary.contains("Capital exhausted"))
    }

    @Test
    fun `Test 9 - FD and PPF Compounding Verification`() {
        // FD: Quarterly compounding standard
        // ₹1,00,000, 7.5% annual rate, 5 years
        val fd = FinancialCalculators.calculateFd(100000.0, 7.5, 5)
        // Oracle: 100000 * (1 + 0.075/4)^(4*5) = 100000 * (1.01875)^20 = 144994.80
        val oracleFd = 100000.0 * (1.0 + 0.075 / 4.0).pow(20.0)
        assertEquals(oracleFd, fd.maturityAmount, 0.01)
        assertEquals(oracleFd - 100000.0, fd.interestEarned, 0.01)

        // PPF: Annual compounding at statutory 7.1%
        // ₹1,50,000/year for 15 years
        val ppf = FinancialCalculators.calculatePpf(150000.0, 15, 7.1)
        assertEquals(2250000.0, ppf.totalDeposited, 0.01)
        assertTrue(ppf.maturityAmount > 4000000.0) // ~₹40.68 Lakhs
        assertTrue(ppf.totalInterest > 1800000.0)
    }

    @Test
    fun `Test 10 - Income Tax New vs Old Regime FY 2026-27 Verification`() {
        // 1. Salary <= ₹12.75 Lakh (with ₹75,000 standard deduction, taxable <= ₹12 Lakh)
        // Section 87A rebate makes normal tax zero under FY 2026-27 New Regime
        val lowTax = FinancialCalculators.calculateIncomeTax(1_275_000.0)
        assertEquals(0.0, lowTax.newRegimeTax, 0.01)

        // 2. Income = ₹15,00,000 under FY 2026-27 New Regime:
        // Taxable = 15L - 75k = 14,25,000
        // 0-4L: 0
        // 4L-8L (4L @ 5%): 20,000
        // 8L-12L (4L @ 10%): 40,000
        // 12L-14.25L (2.25L @ 15%): 33,750
        // Base tax = 20k + 40k + 33.75k = 93,750
        // 4% cess = 3,750 => Final tax = 97,500
        val midTax = FinancialCalculators.calculateIncomeTax(1_500_000.0)
        assertEquals(97_500.0, midTax.newRegimeTax, 0.01)
        assertEquals(1_425_000.0, midTax.taxableIncome, 0.01)

        // 3. Old Regime with high deductions (80C 1.5L + 80D 50k cap/25k below-60 self -> use 80D=25k or let 25k self apply)
        val deductionTax = FinancialCalculators.calculateIncomeTax(
            grossSalary = 1_500_000.0,
            deduction80C = 150_000.0,
            deduction80D = 25_000.0,
            hraExemption = 200_000.0,
            npsDeduction = 50_000.0
        )
        // Old deductions = 50k std + 1.5L 80C + 25k 80D + 2L HRA + 50k 80CCD1B = 4,75,000
        // Old taxable = 15,00,000 - 4,75,000 = 10,25,000
        // 0-2.5L: 0, 2.5-5L: 12,500, 5-10L: 1,00,000, 10-10.25L: 7,500 => 1,20,000 + 4% = 1,24,800
        assertEquals(124_800.0, deductionTax.oldRegimeTax, 0.01)
        // FY 2026-27 New Regime (₹97,500) still saves ₹27,300 over Old Regime here
        assertTrue(deductionTax.recommendation.contains("New Tax Regime"))
    }

    @Test
    fun `Test 11 - Capital Gains Section 111A and Section 112A Budget 2024 Verification`() {
        // Equity STCG (< 12 months) -> 20% tax rate under Budget 2024
        val stcg = FinancialCalculators.calculateCapitalGains(
            assetType = "Equity",
            buyPrice = 100000.0,
            sellPrice = 200000.0,
            holdingPeriodMonths = 6
        )
        assertEquals(100000.0, stcg.totalGain, 0.01)
        assertEquals(20.0, stcg.taxRatePercent, 0.01)
        assertEquals(0.0, stcg.exemptionUsed, 0.01)
        // 20% on 1,00,000 = 20,000 + 4% cess = 20,800
        assertEquals(20800.0, stcg.taxPayable, 0.01)

        // Equity LTCG (>= 12 months) -> 12.5% tax rate with ₹1,25,000 Section 112A annual exemption
        val ltcg = FinancialCalculators.calculateCapitalGains(
            assetType = "Equity",
            buyPrice = 500000.0,
            sellPrice = 850000.0,
            holdingPeriodMonths = 24
        )
        assertEquals(350000.0, ltcg.totalGain, 0.01)
        assertEquals(125000.0, ltcg.exemptionUsed, 0.01)
        assertEquals(225000.0, ltcg.taxableGain, 0.01)
        assertEquals(12.5, ltcg.taxRatePercent, 0.01)
        // 12.5% on 2,25,000 = 28,125 + 4% cess (1,125) = 29,250
        assertEquals(29250.0, ltcg.taxPayable, 0.01)

        // Real Estate LTCG (>= 24 months) -> 12.5% without indexation, zero Section 112A threshold
        val realEstateLtcg = FinancialCalculators.calculateCapitalGains(
            assetType = "Real Estate",
            buyPrice = 4000000.0,
            sellPrice = 6000000.0,
            holdingPeriodMonths = 36
        )
        assertEquals(2000000.0, realEstateLtcg.totalGain, 0.01)
        assertEquals(0.0, realEstateLtcg.exemptionUsed, 0.01)
        assertEquals(12.5, realEstateLtcg.taxRatePercent, 0.01)
        // 12.5% on 20,00,000 = 2,50,000 + 4% cess (10,000) = 2,60,000
        assertEquals(260000.0, realEstateLtcg.taxPayable, 0.01)
    }

    // =========================================================================
    // PHASE 5: EDGE CASES & NUMERICAL SAFETY
    // =========================================================================

    @Test
    fun `Edge Cases - Zero Return and Zero Rate Stability`() {
        // Zero return SIP should return invested amount with zero returns
        val zeroSip = FinancialCalculators.calculateSip(5000.0, 0.0, 5)
        assertEquals(300000.0, zeroSip.investedAmount, 0.01)
        assertEquals(300000.0, zeroSip.totalValue, 0.01)
        assertEquals(0.0, zeroSip.estReturns, 0.01)

        // Zero rate EMI should divide principal equally across months
        val zeroEmi = FinancialCalculators.calculateHomeLoanEmi(120000.0, 0.0, 1)
        assertEquals(10000.0, zeroEmi.monthlyEmi, 0.01)
        assertEquals(0.0, zeroEmi.totalInterest, 0.01)
        assertEquals(120000.0, zeroEmi.totalPayment, 0.01)

        // Zero rate Rule of 72 should not divide by zero (safe rate enforced)
        val zeroRule = FinancialCalculators.calculateRule72(0.0)
        assertTrue(zeroRule.yearsToDouble > 0)
        assertFalse(zeroRule.yearsToDouble.isInfinite())
        assertFalse(zeroRule.yearsToDouble.isNaN())
    }

    @Test
    fun `Edge Cases - Division by Zero and Out-of-Bounds Protection`() {
        // CAGR with zero or identical values
        val zeroCagr = FinancialCalculators.calculateCagr(0.0, 0.0, 0.0)
        assertFalse(zeroCagr.cagrPercent.isNaN())
        assertFalse(zeroCagr.cagrPercent.isInfinite())

        // Massive numbers without overflow
        val hugeSip = FinancialCalculators.calculateSip(1000000.0, 15.0, 30)
        assertTrue(hugeSip.totalValue > 0.0)
        assertFalse(hugeSip.totalValue.isInfinite())
        assertFalse(hugeSip.totalValue.isNaN())
    }

    @Test
    fun `Edge Cases - Negative and Zero Capital Gains`() {
        // Sale price lower than buy price (Capital Loss)
        val loss = FinancialCalculators.calculateCapitalGains(
            assetType = "Equity",
            buyPrice = 500000.0,
            sellPrice = 300000.0,
            holdingPeriodMonths = 18
        )
        assertEquals(0.0, loss.totalGain, 0.01)
        assertEquals(0.0, loss.taxableGain, 0.01)
        assertEquals(0.0, loss.taxPayable, 0.01)
    }

    // =========================================================================
    // PHASE 9: EMI PAYMENT REMINDER LOGIC & CALENDAR CALCULATIONS
    // =========================================================================

    @Test
    fun `EMI Reminders - Due Day, Formatting and Summary Calculation`() {
        val item1 = EmiReminderItem(
            id = "test_emi_1",
            loanName = "Home Loan",
            lenderBank = "HDFC",
            monthlyEmi = 35000.0,
            dueDayOfMonth = 5,
            category = EmiLoanCategory.HOME,
            totalTenureMonths = 240,
            paidTenureMonths = 24,
            isAutoDebit = true,
            reminderAdvanceDays = 2,
            reminderTimeHour = 9,
            reminderTimeMinute = 0,
            isNotificationEnabled = true
        )

        assertEquals("₹35,000", item1.formatEmi())
        assertEquals(216, item1.getRemainingEmis())
        assertEquals("HDFC", item1.lenderBank)
        assertTrue(item1.isAutoDebit)

        val item2 = EmiReminderItem(
            id = "test_emi_2",
            loanName = "Personal Loan",
            lenderBank = "ICICI",
            monthlyEmi = 15000.0,
            dueDayOfMonth = 15,
            category = EmiLoanCategory.PERSONAL,
            totalTenureMonths = 36,
            paidTenureMonths = 12,
            isAutoDebit = false,
            reminderAdvanceDays = 3,
            reminderTimeHour = 10,
            reminderTimeMinute = 0,
            isNotificationEnabled = true
        )

        val totalMonthly = item1.monthlyEmi + item2.monthlyEmi
        assertEquals(50000.0, totalMonthly, 0.01)
    }
}
