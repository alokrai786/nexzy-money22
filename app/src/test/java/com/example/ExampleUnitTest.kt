package com.example

import com.example.utils.FinancialCalculators
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun testSipCalculation() {
        val result = FinancialCalculators.calculateSip(
            monthlyInvestment = 10000.0,
            annualReturnRate = 12.0,
            tenureYears = 10
        )
        // 10k/month for 10 years = 12,00,000 invested
        assertEquals(1200000.0, result.investedAmount, 0.01)
        // Total value around 23.23 Lakhs
        assertTrue(result.totalValue > 2300000.0)
        assertTrue(result.estReturns > 1100000.0)
    }

    @Test
    fun testRule72() {
        val result = FinancialCalculators.calculateRule72(returnRate = 12.0)
        // 72 / 12 = 6 years to double
        assertEquals(6.0, result.yearsToDouble, 0.01)
        // 114 / 12 = 9.5 years to triple
        assertEquals(9.5, result.yearsToTriple, 0.01)
    }

    @Test
    fun testCagrCalculation() {
        // Initial 1 Lakh, Final 2 Lakh in 3 years
        val result = FinancialCalculators.calculateCagr(
            initialAmount = 100000.0,
            finalAmount = 200000.0,
            tenureYears = 3.0
        )
        // CAGR approx 25.99%
        assertTrue(result.cagrPercent in 25.9..26.1)
        assertEquals(100.0, result.absoluteReturnPercent, 0.01)
    }

    @Test
    fun testCryptoTax() {
        // Profit 1 Lakh -> 30% tax = 30k
        val result = FinancialCalculators.calculateCryptoTax(
            buyCost = 100000.0,
            sellValue = 200000.0
        )
        assertEquals(100000.0, result.profit, 0.01)
        assertEquals(30000.0, result.flatTax30, 0.01)
        assertEquals(31200.0, result.totalTaxPayable, 0.01) // with 4% cess
    }

    @Test
    fun testSipGrowthSchedule() {
        val schedule = FinancialCalculators.generateSipGrowthSchedule(
            monthlyInvestment = 10000.0,
            annualReturnRate = 12.0,
            tenureYears = 10
        )
        assertEquals(10, schedule.size)
        assertEquals(1, schedule.first().year)
        assertEquals(10, schedule.last().year)
        assertEquals("Yr 10", schedule.last().yearLabel)
        assertEquals(1200000.0, schedule.last().investedAmount, 0.01)
        assertTrue(schedule.last().totalValue > schedule.last().investedAmount)
    }

    @Test
    fun testLoanAmortizationSchedule() {
        val schedule = FinancialCalculators.generateAmortizationSchedule(
            principal = 1000000.0,
            annualRate = 10.0,
            tenureYears = 5
        )
        assertEquals(5, schedule.size)
        // First year principal paid should be less than remaining balance
        assertTrue(schedule.first().principalPaidYear > 0.0)
        // By year 5, remaining balance should be paid off (0)
        assertEquals(0.0, schedule.last().remainingBalance, 0.01)
        // Total principal paid so far should equal initial principal (10 Lakhs)
        assertEquals(1000000.0, schedule.last().totalPrincipalPaidSoFar, 1.0)
    }
}



