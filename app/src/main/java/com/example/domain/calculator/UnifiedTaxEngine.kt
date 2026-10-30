package com.example.domain.calculator

import com.example.model.HraResult
import com.example.model.SalaryHikeResult
import com.example.utils.NexzyRemoteConfig
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Unified Tax Engine: Consolidates:
 * 1. Income Tax computation (New vs Old regime, Section 87A rebate & Marginal Relief, 4% Cess)
 * 2. Section 10(13A) Rule 2A HRA Exemption
 * 3. Salary Hike & Appraisal In-Hand comparison
 */
object UnifiedTaxEngine {

    data class TaxBreakdown(
        val grossIncome: BigDecimal,
        val taxableIncome: BigDecimal,
        val totalDeductions: BigDecimal,
        val annualTax: BigDecimal,
        val monthlyTds: BigDecimal
    )

    fun computeTax(
        grossIncome: BigDecimal,
        isNewRegime: Boolean,
        standardDeduction: BigDecimal = if (isNewRegime) NexzyRemoteConfig.stdDeductionNewRegime else NexzyRemoteConfig.stdDeductionOldRegime,
        deductions80C: BigDecimal = BigDecimal.ZERO,
        deductions80D: BigDecimal = BigDecimal.ZERO,
        hraExemption: BigDecimal = BigDecimal.ZERO
    ): TaxBreakdown {
        val totalDeductions = if (isNewRegime) {
            standardDeduction
        } else {
            standardDeduction.add(deductions80C).add(deductions80D).add(hraExemption)
        }
        val taxableIncome = grossIncome.subtract(totalDeductions).max(BigDecimal.ZERO)
        val annualTax = CtcInHandDomainCalculator.computeTax(taxableIncome, isNewRegime)
        val monthlyTds = annualTax.divide(BigDecimal(12), 2, RoundingMode.HALF_UP)

        return TaxBreakdown(
            grossIncome = grossIncome,
            taxableIncome = taxableIncome,
            totalDeductions = totalDeductions,
            annualTax = annualTax,
            monthlyTds = monthlyTds
        )
    }

    fun calculateHra(
        basicSalary: Double,
        da: Double = 0.0,
        hraReceived: Double,
        rentPaid: Double,
        isMetroCity: Boolean
    ): HraResult {
        val basicAnnual = (basicSalary + da) * 12.0
        val actualHraAnnual = hraReceived * 12.0
        val rentPaidAnnual = rentPaid * 12.0

        val basic10Percent = basicAnnual * 0.10
        val rentOver10 = max(0.0, rentPaidAnnual - basic10Percent)
        val basicPercentage = if (isMetroCity) basicAnnual * 0.50 else basicAnnual * 0.40

        val exemptAnnual = min(actualHraAnnual, min(rentOver10, basicPercentage))
        val taxableHraAnnual = max(0.0, actualHraAnnual - exemptAnnual)

        val condition = when {
            exemptAnnual == actualHraAnnual -> "100% HRA is Exempt"
            exemptAnnual == rentOver10 -> "Exemption determined by Rent paid minus 10% Basic"
            else -> "Exemption capped at ${if (isMetroCity) "50%" else "40%"} of Basic salary"
        }

        return HraResult(
            actualHra = roundTo2(actualHraAnnual),
            exemptHra = roundTo2(exemptAnnual),
            taxableHra = roundTo2(taxableHraAnnual),
            approxTaxSaved = roundTo2(exemptAnnual * 0.312),
            calculationCondition = condition
        )
    }

    fun calculateSalaryHike(
        currentCtc: Double,
        hikePercent: Double,
        isNewRegime: Boolean = true
    ): SalaryHikeResult {
        val oldCtc = max(0.0, currentCtc)
        val hike = max(0.0, hikePercent)
        val revisedCtc = oldCtc * (1.0 + hike / 100.0)
        val annualHikeAmount = revisedCtc - oldCtc

        val oldInputs = CtcInHandInputs(
            annualCtc = BigDecimal.valueOf(oldCtc),
            isNewTaxRegime = isNewRegime
        )
        val newInputs = CtcInHandInputs(
            annualCtc = BigDecimal.valueOf(revisedCtc),
            isNewTaxRegime = isNewRegime
        )

        val oldRes = CtcInHandDomainCalculator.calculate(oldInputs)
        val newRes = CtcInHandDomainCalculator.calculate(newInputs)

        val oldMonthlyInHand = oldRes.monthlyInHand.toDouble()
        val newMonthlyInHand = newRes.monthlyInHand.toDouble()
        val inHandHikeAmount = newMonthlyInHand - oldMonthlyInHand

        return SalaryHikeResult(
            newCtc = roundTo2(revisedCtc),
            annualIncrement = roundTo2(annualHikeAmount),
            approxCurrentMonthlyInHand = roundTo2(oldMonthlyInHand),
            approxNewMonthlyInHand = roundTo2(newMonthlyInHand),
            monthlyIncrement = roundTo2(inHandHikeAmount)
        )
    }

    private fun roundTo2(value: Double): Double {
        return (value * 100.0).roundToInt() / 100.0
    }
}
