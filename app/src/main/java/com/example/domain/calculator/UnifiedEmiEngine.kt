package com.example.domain.calculator

import com.example.model.EmiLoanCategory
import com.example.model.PrepaymentResult
import com.example.model.YearlyAmortizationPoint
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Unified EMI Engine: Consolidates mathematical models for:
 * 1. Standard EMI for Home, Personal, Car, Education loans
 * 2. Prepayment calculations (interest savings and tenure reduction)
 * 3. Home loan specific tax savings (Section 24(b) & Section 80C)
 * 4. Full amortization schedules
 */
object UnifiedEmiEngine {

    enum class LoanPreset(
        val category: EmiLoanCategory,
        val displayName: String,
        val defaultRate: Double,
        val defaultTenureYears: Int,
        val defaultPrincipal: Double
    ) {
        HOME(EmiLoanCategory.HOME, "Home", 8.50, 20, 50_00_000.0),
        PERSONAL(EmiLoanCategory.PERSONAL, "Personal", 12.00, 3, 5_00_000.0),
        CAR(EmiLoanCategory.CAR, "Car", 9.00, 5, 10_00_000.0),
        EDUCATION(EmiLoanCategory.EDUCATION, "Education", 10.50, 7, 15_00_000.0)
    }

    data class EmiResult(
        val monthlyEmi: Double,
        val totalPrincipal: Double,
        val totalInterest: Double,
        val totalPayment: Double,
        val interestToPrincipalRatioPercent: Double
    )

    data class HomeLoanTaxBenefits(
        val section24InterestExemption: Double, // Up to ₹2,00,000 / year
        val section80cPrincipalExemption: Double, // Up to ₹1,50,000 / year
        val totalEstimatedTaxSavedAt30Percent: Double
    )

    fun calculateEmi(
        principal: Double,
        annualRatePercent: Double,
        tenureYears: Int
    ): EmiResult {
        val p = max(0.0, principal)
        val r = max(0.0, annualRatePercent)
        val months = max(1, tenureYears * 12)

        if (p <= 0.0) {
            return EmiResult(0.0, 0.0, 0.0, 0.0, 0.0)
        }

        val monthlyRate = (r / 100.0) / 12.0
        val emi = if (monthlyRate > 0.0) {
            val factor = (1.0 + monthlyRate).pow(months.toDouble())
            p * monthlyRate * factor / (factor - 1.0)
        } else {
            p / months
        }

        val totalPayment = emi * months
        val totalInterest = max(0.0, totalPayment - p)
        val ratio = if (p > 0.0) (totalInterest / p) * 100.0 else 0.0

        return EmiResult(
            monthlyEmi = roundTo2(emi),
            totalPrincipal = roundTo2(p),
            totalInterest = roundTo2(totalInterest),
            totalPayment = roundTo2(totalPayment),
            interestToPrincipalRatioPercent = roundTo2(ratio)
        )
    }

    fun calculatePrepayment(
        principal: Double,
        annualRatePercent: Double,
        originalTenureMonths: Int,
        extraMonthlyPayment: Double = 0.0,
        lumpSumPrepayment: Double = 0.0,
        prepaymentMonth: Int = 12
    ): PrepaymentResult {
        val p = max(0.0, principal)
        val r = max(0.0, annualRatePercent)
        val n = max(1, originalTenureMonths)
        val monthlyRate = (r / 100.0) / 12.0

        val originalEmi = if (monthlyRate > 0.0) {
            val factor = (1.0 + monthlyRate).pow(n.toDouble())
            p * monthlyRate * factor / (factor - 1.0)
        } else p / n

        val originalTotalInterest = (originalEmi * n) - p

        // Simulation with prepayment
        var balance = p
        var newTotalInterest = 0.0
        var newMonthsCount = 0

        while (balance > 1.0 && newMonthsCount < n * 2) {
            newMonthsCount++
            val interestForMonth = balance * monthlyRate
            newTotalInterest += interestForMonth
            var principalForMonth = (originalEmi + extraMonthlyPayment) - interestForMonth

            if (newMonthsCount == prepaymentMonth && lumpSumPrepayment > 0.0) {
                balance -= lumpSumPrepayment
            }

            balance -= principalForMonth
            if (balance <= 0.0) break
        }

        val interestSaved = max(0.0, originalTotalInterest - newTotalInterest)
        val monthsSaved = max(0, n - newMonthsCount)

        return PrepaymentResult(
            originalEmi = roundTo2(originalEmi),
            originalTotalInterest = roundTo2(originalTotalInterest),
            newTotalInterest = roundTo2(newTotalInterest),
            totalInterestSaved = roundTo2(interestSaved),
            originalTenureMonths = n,
            newTenureMonths = newMonthsCount,
            monthsSaved = monthsSaved
        )
    }

    fun calculateHomeLoanTaxBenefits(
        firstYearInterest: Double,
        firstYearPrincipal: Double
    ): HomeLoanTaxBenefits {
        val sec24 = min(200_000.0, max(0.0, firstYearInterest))
        val sec80c = min(150_000.0, max(0.0, firstYearPrincipal))
        val taxSaved = (sec24 + sec80c) * 0.312 // Approx 30% slab + 4% cess

        return HomeLoanTaxBenefits(
            section24InterestExemption = roundTo2(sec24),
            section80cPrincipalExemption = roundTo2(sec80c),
            totalEstimatedTaxSavedAt30Percent = roundTo2(taxSaved)
        )
    }

    fun generateAmortizationSchedule(
        principal: Double,
        annualRatePercent: Double,
        tenureYears: Int
    ): List<YearlyAmortizationPoint> {
        val points = mutableListOf<YearlyAmortizationPoint>()
        val totalMonths = tenureYears * 12
        val monthlyRate = (annualRatePercent / 100.0) / 12.0
        val emi = if (monthlyRate > 0.0) {
            val factor = (1.0 + monthlyRate).pow(totalMonths.toDouble())
            principal * monthlyRate * factor / (factor - 1.0)
        } else principal / totalMonths

        var balance = principal
        var cumulativePrincipal = 0.0
        var cumulativeInterest = 0.0

        for (year in 1..tenureYears) {
            var principalThisYear = 0.0
            var interestThisYear = 0.0

            for (month in 1..12) {
                if (balance <= 0.0) break
                val interestMonth = balance * monthlyRate
                val principalMonth = min(balance, emi - interestMonth)
                interestThisYear += interestMonth
                principalThisYear += principalMonth
                balance = max(0.0, balance - principalMonth)
            }

            cumulativePrincipal += principalThisYear
            cumulativeInterest += interestThisYear

            points.add(
                YearlyAmortizationPoint(
                    year = year,
                    yearLabel = "Yr $year",
                    principalPaidYear = roundTo2(principalThisYear),
                    interestPaidYear = roundTo2(interestThisYear),
                    totalPrincipalPaidSoFar = roundTo2(cumulativePrincipal),
                    totalInterestPaidSoFar = roundTo2(cumulativeInterest),
                    remainingBalance = roundTo2(balance)
                )
            )
        }
        return points
    }

    private fun roundTo2(value: Double): Double {
        return (value * 100.0).roundToInt() / 100.0
    }
}
