package com.example

import com.example.utils.CurrencyFormatter
import com.example.utils.FinancialCalculators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FinancialCalculatorsTest {

    @Test
    fun testCurrencyFormatter() {
        val formattedLakh = CurrencyFormatter.formatInr(150000.0)
        assertEquals("₹1,50,000", formattedLakh)

        val formattedCrore = CurrencyFormatter.formatInr(12500000.0)
        assertEquals("₹1,25,00,000", formattedCrore)

        val compactCr = CurrencyFormatter.formatCompactInr(15000000.0)
        assertEquals("₹1.50 Cr", compactCr)
    }

    @Test
    fun testSipCalculation() {
        // ₹10,000/mo, 12% p.a., 10 years
        val result = FinancialCalculators.calculateSip(10000.0, 12.0, 10)
        assertEquals(1200000.0, result.investedAmount, 1.0)
        assertTrue(result.totalValue > 2300000.0)
        assertTrue(result.estReturns > 1100000.0)
    }

    @Test
    fun testHomeLoanEmi() {
        // ₹50 Lakh loan, 8.5%, 20 years
        val emiResult = FinancialCalculators.calculateHomeLoanEmi(5000000.0, 8.5, 20)
        assertTrue(emiResult.monthlyEmi > 43000.0 && emiResult.monthlyEmi < 44000.0)
        assertTrue(emiResult.totalInterest > 5000000.0)
    }

    @Test
    fun testIncomeTaxCalculation() {
        // Salary up to ₹12.75 Lakh has 0 tax under FY 2026-27 New Regime (₹75k std ded + ₹12L 87A rebate)
        val lowTax = FinancialCalculators.calculateIncomeTax(1_275_000.0)
        assertEquals(0.0, lowTax.newRegimeTax, 0.01)

        // ₹15 Lakh income -> taxable ₹14.25L -> ₹93,750 base + 4% cess = ₹97,500
        val midTax = FinancialCalculators.calculateIncomeTax(1_500_000.0)
        assertEquals(97_500.0, midTax.newRegimeTax, 0.01)
    }

    @Test
    fun testFinancialHealthScore() {
        val robust = FinancialCalculators.calculateFinancialHealthScore(
            monthlyIncome = 200000.0,
            monthlyExpenses = 60000.0,
            monthlyEmi = 20000.0,
            emergencyFund = 600000.0,
            monthlyInvestment = 80000.0,
            hasHealthInsurance = true,
            hasTermInsurance = true
        )
        assertTrue(robust.overallScore >= 80)
        assertEquals(4, robust.breakdowns.size)
    }

    @Test
    fun testHraCalculation() {
        val result = FinancialCalculators.calculateHra(
            basicSalaryAnnual = 600000.0,
            daAnnual = 0.0,
            hraReceivedAnnual = 240000.0,
            rentPaidAnnual = 300000.0,
            isMetro = true
        )
        // Rent (3L) - 10% of salary (60k) = 2.4L. Metro 50% = 3L. HRA received = 2.4L.
        assertEquals(240000.0, result.exemptHra, 0.01)
        assertEquals(0.0, result.taxableHra, 0.01)
    }

    @Test
    fun testCapitalGainsCalculation() {
        // Equity LTCG with 1.25L exemption (Budget 2024)
        val ltcg = FinancialCalculators.calculateCapitalGains(
            assetType = "Equity",
            buyPrice = 500000.0,
            sellPrice = 850000.0,
            holdingPeriodMonths = 18
        )
        assertEquals(350000.0, ltcg.totalGain, 0.01)
        assertEquals(125000.0, ltcg.exemptionUsed, 0.01)
        assertEquals(225000.0, ltcg.taxableGain, 0.01)
        assertTrue(ltcg.taxPayable > 28000.0) // 12.5% + 4% cess
    }

    @Test
    fun testCryptoTaxCalculation() {
        val crypto = FinancialCalculators.calculateCryptoTax(
            buyCost = 100000.0,
            sellValue = 250000.0
        )
        assertEquals(150000.0, crypto.profit, 0.01)
        assertEquals(45000.0, crypto.flatTax30, 0.01)
        assertEquals(1800.0, crypto.cess4, 0.01)
        assertEquals(46800.0, crypto.totalTaxPayable, 0.01)
        assertEquals(2500.0, crypto.tds1Percent, 0.01)
    }

    @Test
    fun testRule72Calculation() {
        val rule = FinancialCalculators.calculateRule72(12.0)
        assertEquals(6.0, rule.yearsToDouble, 0.01)
        assertEquals(9.5, rule.yearsToTriple, 0.01)
        assertEquals(12.0, rule.yearsToQuadruple, 0.01)
    }

    @Test
    fun testCagrCalculation() {
        // 1 Lakh becomes 2 Lakh in 6 years
        val cagr = FinancialCalculators.calculateCagr(100000.0, 200000.0, 6.0)
        assertEquals(100.0, cagr.absoluteReturnPercent, 0.01)
        assertTrue(cagr.cagrPercent > 12.0 && cagr.cagrPercent < 12.5)
    }

    @Test
    fun testNpsAndEpfCalculations() {
        val nps = FinancialCalculators.calculateNps(
            monthlyContribution = 10000.0,
            currentAge = 30,
            retirementAge = 60,
            expectedReturnRate = 10.0
        )
        assertTrue(nps.totalCorpusAt60 > 20000000.0)
        assertTrue(nps.expectedMonthlyPension > 40000.0)

        val epf = FinancialCalculators.calculateEpf(
            monthlyBasicAndDa = 50000.0,
            currentAge = 25,
            retirementAge = 58
        )
        assertTrue(epf.finalMaturityCorpus > 15000000.0)
    }
}
