package com.example.domain.calculator

import com.example.utils.NexzyRemoteConfig
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.ln
import kotlin.math.pow

// ============================================================================
// 1. LUMPSUM CALCULATOR DOMAIN
// ============================================================================

data class LumpsumInputs(
    val investmentAmount: BigDecimal,
    val expectedReturnRatePercent: BigDecimal,
    val tenureYears: Int,
    val isInflationAdjusted: Boolean = false,
    val inflationRatePercent: BigDecimal = BigDecimal("6.0"),
    val isLtcgTaxEstimateEnabled: Boolean = false,
    val ltcgRatePercent: BigDecimal = NexzyRemoteConfig.ltcgEquityRate,
    val ltcgExemptionLimit: BigDecimal = NexzyRemoteConfig.ltcgExemptionLimit,
    val cessRatePercent: BigDecimal = NexzyRemoteConfig.cessRate
)

data class LumpsumYearlyPoint(
    val year: Int,
    val investedAmount: BigDecimal,
    val futureValue: BigDecimal,
    val wealthGained: BigDecimal
)

data class LumpsumResult(
    val investedAmount: BigDecimal,
    val totalGains: BigDecimal,
    val finalMaturityValue: BigDecimal,
    val realInflationAdjustedValue: BigDecimal,
    val estimatedLtcgTax: BigDecimal,
    val postTaxValue: BigDecimal,
    val yearlyBreakdown: List<LumpsumYearlyPoint>
)

object LumpsumDomainCalculator {
    fun calculate(inputs: LumpsumInputs): LumpsumResult {
        val p = inputs.investmentAmount.setScale(2, RoundingMode.HALF_UP)
        val r = inputs.expectedReturnRatePercent
        val t = inputs.tenureYears

        if (t <= 0 || p <= BigDecimal.ZERO) {
            return LumpsumResult(
                investedAmount = p,
                totalGains = BigDecimal.ZERO,
                finalMaturityValue = p,
                realInflationAdjustedValue = p,
                estimatedLtcgTax = BigDecimal.ZERO,
                postTaxValue = p,
                yearlyBreakdown = emptyList()
            )
        }

        // FV = P * (1 + r/100)^t
        val rateFraction = r.divide(BigDecimal(100), 12, RoundingMode.HALF_UP)
        val growthBase = BigDecimal.ONE.add(rateFraction)

        // Calculate compound factor using BigDecimal precision
        var compoundFactor = BigDecimal.ONE
        val yearlyList = mutableListOf<LumpsumYearlyPoint>()

        for (yr in 1..t) {
            compoundFactor = compoundFactor.multiply(growthBase).setScale(12, RoundingMode.HALF_UP)
            val yrFv = p.multiply(compoundFactor).setScale(2, RoundingMode.HALF_UP)
            val yrGains = yrFv.subtract(p).max(BigDecimal.ZERO)
            yearlyList.add(
                LumpsumYearlyPoint(
                    year = yr,
                    investedAmount = p,
                    futureValue = yrFv,
                    wealthGained = yrGains
                )
            )
        }

        val finalFv = p.multiply(compoundFactor).setScale(2, RoundingMode.HALF_UP)
        val totalGains = finalFv.subtract(p).max(BigDecimal.ZERO)

        // Inflation adjustment: Real FV = FV / (1 + inf/100)^t
        val realValue = if (inputs.isInflationAdjusted && inputs.inflationRatePercent > BigDecimal.ZERO) {
            val infFraction = inputs.inflationRatePercent.divide(BigDecimal(100), 12, RoundingMode.HALF_UP)
            val infBase = BigDecimal.ONE.add(infFraction)
            var infFactor = BigDecimal.ONE
            for (i in 1..t) {
                infFactor = infFactor.multiply(infBase).setScale(12, RoundingMode.HALF_UP)
            }
            finalFv.divide(infFactor, 2, RoundingMode.HALF_UP)
        } else {
            finalFv
        }

        // Equity LTCG tax estimate: 12.5% on gains exceeding ₹1.25 Lakh + 4% cess
        val ltcgTax = if (inputs.isLtcgTaxEstimateEnabled) {
            val taxableGains = totalGains.subtract(inputs.ltcgExemptionLimit).max(BigDecimal.ZERO)
            val baseTax = taxableGains.multiply(inputs.ltcgRatePercent).divide(BigDecimal(100), 10, RoundingMode.HALF_UP)
            val cess = baseTax.multiply(inputs.cessRatePercent).divide(BigDecimal(100), 10, RoundingMode.HALF_UP)
            baseTax.add(cess).setScale(2, RoundingMode.HALF_UP)
        } else {
            BigDecimal.ZERO
        }

        val postTax = finalFv.subtract(ltcgTax).setScale(2, RoundingMode.HALF_UP)

        return LumpsumResult(
            investedAmount = p,
            totalGains = totalGains,
            finalMaturityValue = finalFv,
            realInflationAdjustedValue = realValue,
            estimatedLtcgTax = ltcgTax,
            postTaxValue = postTax,
            yearlyBreakdown = yearlyList
        )
    }
}

// ============================================================================
// 2. CTC TO IN-HAND SALARY DOMAIN
// ============================================================================

enum class ProfessionalTaxState(val displayName: String) {
    MAHARASHTRA("Maharashtra (₹200/mo, Feb ₹300)"),
    KARNATAKA("Karnataka (₹200/mo)"),
    WEST_BENGAL("West Bengal (₹200/mo)"),
    TELANGANA("Telangana / AP (₹200/mo)"),
    GUJARAT("Gujarat (₹200/mo)"),
    TAMIL_NADU("Tamil Nadu (₹2,500/yr)"),
    NONE_OTHER("Other / Exempt (₹0)");

    val annualTax: BigDecimal
        get() = when (this) {
            MAHARASHTRA -> NexzyRemoteConfig.getProfessionalTaxAnnual("MAHARASHTRA")
            KARNATAKA -> NexzyRemoteConfig.getProfessionalTaxAnnual("KARNATAKA")
            WEST_BENGAL -> NexzyRemoteConfig.getProfessionalTaxAnnual("WEST_BENGAL")
            TELANGANA -> NexzyRemoteConfig.getProfessionalTaxAnnual("TELANGANA")
            GUJARAT -> NexzyRemoteConfig.getProfessionalTaxAnnual("GUJARAT")
            TAMIL_NADU -> NexzyRemoteConfig.getProfessionalTaxAnnual("TAMIL_NADU")
            NONE_OTHER -> BigDecimal.ZERO
        }
}

data class CtcInHandInputs(
    val annualCtc: BigDecimal,
    val basicSalaryPercent: BigDecimal = BigDecimal("40.0"),
    val variablePayPercent: BigDecimal = BigDecimal("10.0"),
    val isEmployerPfEnabled: Boolean = true,
    val isPfWageCeilingEnabled: Boolean = false, // If true, PF capped at ₹15,000 wage ceiling
    val isGratuityEnabled: Boolean = true,
    val isNewTaxRegime: Boolean = true,
    val professionalTaxState: ProfessionalTaxState = ProfessionalTaxState.MAHARASHTRA,
    val monthlyRentPaid: BigDecimal = BigDecimal.ZERO,
    val isMetroCity: Boolean = false,
    val deduction80C: BigDecimal = BigDecimal.ZERO,
    val deduction80D: BigDecimal = BigDecimal.ZERO
)

data class CtcInHandResult(
    val annualCtc: BigDecimal,
    val monthlyInHand: BigDecimal,
    val annualInHand: BigDecimal,
    val grossMonthlySalary: BigDecimal,
    val monthlyEmployeePf: BigDecimal,
    val monthlyEmployerPf: BigDecimal,
    val monthlyGratuity: BigDecimal,
    val monthlyProfessionalTax: BigDecimal,
    val monthlyTds: BigDecimal,
    val annualTds: BigDecimal,
    val annualVariablePay: BigDecimal,
    val taxableIncome: BigDecimal,
    val hraExemption: BigDecimal,
    val totalDeductions: BigDecimal
)

object CtcInHandDomainCalculator {
    fun calculate(inputs: CtcInHandInputs): CtcInHandResult {
        val ctc = inputs.annualCtc.setScale(2, RoundingMode.HALF_UP)
        if (ctc <= BigDecimal.ZERO) {
            return CtcInHandResult(
                annualCtc = BigDecimal.ZERO,
                monthlyInHand = BigDecimal.ZERO,
                annualInHand = BigDecimal.ZERO,
                grossMonthlySalary = BigDecimal.ZERO,
                monthlyEmployeePf = BigDecimal.ZERO,
                monthlyEmployerPf = BigDecimal.ZERO,
                monthlyGratuity = BigDecimal.ZERO,
                monthlyProfessionalTax = BigDecimal.ZERO,
                monthlyTds = BigDecimal.ZERO,
                annualTds = BigDecimal.ZERO,
                annualVariablePay = BigDecimal.ZERO,
                taxableIncome = BigDecimal.ZERO,
                hraExemption = BigDecimal.ZERO,
                totalDeductions = BigDecimal.ZERO
            )
        }

        val basicAnnual = ctc.multiply(inputs.basicSalaryPercent).divide(BigDecimal(100), 2, RoundingMode.HALF_UP)
        val basicMonthly = basicAnnual.divide(BigDecimal(12), 2, RoundingMode.HALF_UP)
        val variableAnnual = ctc.multiply(inputs.variablePayPercent).divide(BigDecimal(100), 2, RoundingMode.HALF_UP)

        // PF Calculation (12% of basic; if wage ceiling enabled, capped at ₹15,000/mo basic -> ₹1,800/mo)
        val pfWageCeiling = NexzyRemoteConfig.pfWageCeiling
        val pfBasicMonthly = if (inputs.isPfWageCeilingEnabled) {
            basicMonthly.min(pfWageCeiling)
        } else {
            basicMonthly
        }

        val pfRate = NexzyRemoteConfig.pfContributionPercent.divide(BigDecimal(100), 4, RoundingMode.HALF_UP)
        val employeePfMonthly = pfBasicMonthly.multiply(pfRate).setScale(2, RoundingMode.HALF_UP)
        val employerPfMonthly = if (inputs.isEmployerPfEnabled) {
            pfBasicMonthly.multiply(pfRate).setScale(2, RoundingMode.HALF_UP)
        } else BigDecimal.ZERO

        val employerPfAnnual = employerPfMonthly.multiply(BigDecimal(12))

        // Gratuity Component (4.81% of basic as part of CTC)
        val gratuityRate = NexzyRemoteConfig.gratuityFactorPercent.divide(BigDecimal(100), 6, RoundingMode.HALF_UP)
        val gratuityAnnual = if (inputs.isGratuityEnabled) {
            basicAnnual.multiply(gratuityRate).setScale(2, RoundingMode.HALF_UP)
        } else BigDecimal.ZERO
        val gratuityMonthly = gratuityAnnual.divide(BigDecimal(12), 2, RoundingMode.HALF_UP)

        // Gross salary excludes employer PF, gratuity, and variable bonus
        val grossAnnual = ctc.subtract(variableAnnual).subtract(employerPfAnnual).subtract(gratuityAnnual).max(BigDecimal.ZERO)
        val grossMonthly = grossAnnual.divide(BigDecimal(12), 2, RoundingMode.HALF_UP)

        // Professional Tax
        val ptAnnual = inputs.professionalTaxState.annualTax
        val ptMonthly = ptAnnual.divide(BigDecimal(12), 2, RoundingMode.HALF_UP)

        // HRA Exemption for Old Tax Regime: min(Actual HRA, Rent - 10% Basic, 50%/40% Basic)
        val annualRentPaid = inputs.monthlyRentPaid.multiply(BigDecimal(12))
        val actualHra = basicAnnual.multiply(if (inputs.isMetroCity) BigDecimal("0.50") else BigDecimal("0.40"))
        val rentMinusTenPercentBasic = annualRentPaid.subtract(basicAnnual.multiply(BigDecimal("0.10"))).max(BigDecimal.ZERO)
        val metroBasicCap = basicAnnual.multiply(if (inputs.isMetroCity) BigDecimal("0.50") else BigDecimal("0.40"))

        val hraExemption = if (!inputs.isNewTaxRegime && annualRentPaid > BigDecimal.ZERO) {
            actualHra.min(rentMinusTenPercentBasic).min(metroBasicCap).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
        } else BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)

        // Annual Income Tax calculation
        val stdDeduction = if (inputs.isNewTaxRegime) {
            NexzyRemoteConfig.stdDeductionNewRegime // ₹75,000
        } else {
            NexzyRemoteConfig.stdDeductionOldRegime // ₹50,000
        }

        val deductions80C = if (!inputs.isNewTaxRegime) {
            inputs.deduction80C.min(BigDecimal("150000"))
        } else BigDecimal.ZERO

        val deductions80D = if (!inputs.isNewTaxRegime) {
            inputs.deduction80D.min(BigDecimal("50000"))
        } else BigDecimal.ZERO

        val totalDeductions = if (inputs.isNewTaxRegime) {
            stdDeduction
        } else {
            stdDeduction.add(deductions80C).add(deductions80D).add(hraExemption)
        }

        val taxableIncome = grossAnnual.subtract(totalDeductions).max(BigDecimal.ZERO)
        val annualTax = computeTax(taxableIncome, inputs.isNewTaxRegime)
        val monthlyTds = annualTax.divide(BigDecimal(12), 2, RoundingMode.HALF_UP)

        // In-Hand Monthly = Gross Monthly - Employee PF - Professional Tax - Monthly TDS
        val monthlyInHand = grossMonthly
            .subtract(employeePfMonthly)
            .subtract(ptMonthly)
            .subtract(monthlyTds)
            .max(BigDecimal.ZERO)

        val annualInHand = monthlyInHand.multiply(BigDecimal(12))

        return CtcInHandResult(
            annualCtc = ctc,
            monthlyInHand = monthlyInHand,
            annualInHand = annualInHand,
            grossMonthlySalary = grossMonthly,
            monthlyEmployeePf = employeePfMonthly,
            monthlyEmployerPf = employerPfMonthly,
            monthlyGratuity = gratuityMonthly,
            monthlyProfessionalTax = ptMonthly,
            monthlyTds = monthlyTds,
            annualTds = annualTax,
            annualVariablePay = variableAnnual,
            taxableIncome = taxableIncome,
            hraExemption = hraExemption,
            totalDeductions = totalDeductions
        )
    }

    /**
     * Computes annual tax according to statutory tax slabs, Section 87A rebate,
     * and statutory Marginal Relief for incomes marginally above rebate thresholds.
     */
    fun computeTax(taxable: BigDecimal, isNewRegime: Boolean): BigDecimal {
        if (taxable <= BigDecimal.ZERO) return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        val cessRate = NexzyRemoteConfig.cessRate.divide(BigDecimal(100), 4, RoundingMode.HALF_UP)
        val cessFactor = BigDecimal.ONE.add(cessRate)

        return if (isNewRegime) {
            val rebateLimit = NexzyRemoteConfig.newRegimeRebateLimit87A // ₹12,00,000

            // If taxable income <= ₹12,00,000, 100% Section 87A rebate applies -> ₹0 tax
            if (taxable <= rebateLimit) return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)

            // Slabs under New Tax Regime (Budget 2025):
            // 0 - 4L: 0%
            // 4L - 8L: 5% (max ₹20,000)
            // 8L - 12L: 10% (max ₹40,000)
            // 12L - 16L: 15% (max ₹60,000)
            // 16L - 20L: 20% (max ₹80,000)
            // 20L - 24L: 25% (max ₹1,00,000)
            // > 24L: 30%
            var slabTax = BigDecimal.ZERO

            if (taxable > BigDecimal("400000")) {
                val s1 = taxable.min(BigDecimal("800000")).subtract(BigDecimal("400000"))
                slabTax = slabTax.add(s1.multiply(BigDecimal("0.05")))
            }
            if (taxable > BigDecimal("800000")) {
                val s2 = taxable.min(BigDecimal("1200000")).subtract(BigDecimal("800000"))
                slabTax = slabTax.add(s2.multiply(BigDecimal("0.10")))
            }
            if (taxable > BigDecimal("1200000")) {
                val s3 = taxable.min(BigDecimal("1600000")).subtract(BigDecimal("1200000"))
                slabTax = slabTax.add(s3.multiply(BigDecimal("0.15")))
            }
            if (taxable > BigDecimal("1600000")) {
                val s4 = taxable.min(BigDecimal("2000000")).subtract(BigDecimal("1600000"))
                slabTax = slabTax.add(s4.multiply(BigDecimal("0.20")))
            }
            if (taxable > BigDecimal("2000000")) {
                val s5 = taxable.min(BigDecimal("2400000")).subtract(BigDecimal("2000000"))
                slabTax = slabTax.add(s5.multiply(BigDecimal("0.25")))
            }
            if (taxable > BigDecimal("2400000")) {
                val s6 = taxable.subtract(BigDecimal("2400000"))
                slabTax = slabTax.add(s6.multiply(BigDecimal("0.30")))
            }

            // Statutory Marginal Relief under Section 87A:
            // For taxable income in excess of ₹12,00,000, tax before cess cannot exceed
            // the excess income earned above ₹12,00,000 (i.e. Tax <= Income - 12L).
            val excessIncomeOverRebate = taxable.subtract(rebateLimit).max(BigDecimal.ZERO)
            val taxBeforeCess = slabTax.min(excessIncomeOverRebate)

            taxBeforeCess.multiply(cessFactor).setScale(2, RoundingMode.HALF_UP)
        } else {
            val rebateLimit = NexzyRemoteConfig.oldRegimeRebateLimit87A // ₹5,00,000

            // Old Regime Slabs:
            // 0 - 2.5L: Nil
            // 2.5L - 5L: 5% (max ₹12,500)
            // 5L - 10L: 20% (max ₹1,00,000)
            // > 10L: 30%
            if (taxable <= rebateLimit) return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)

            var slabTax = BigDecimal.ZERO
            if (taxable > BigDecimal("250000")) {
                val s1 = taxable.min(BigDecimal("500000")).subtract(BigDecimal("250000"))
                slabTax = slabTax.add(s1.multiply(BigDecimal("0.05")))
            }
            if (taxable > BigDecimal("500000")) {
                val s2 = taxable.min(BigDecimal("1000000")).subtract(BigDecimal("500000"))
                slabTax = slabTax.add(s2.multiply(BigDecimal("0.20")))
            }
            if (taxable > BigDecimal("1000000")) {
                val s3 = taxable.subtract(BigDecimal("1000000"))
                slabTax = slabTax.add(s3.multiply(BigDecimal("0.30")))
            }

            // Marginal relief for income just above 5L
            val excessIncome = taxable.subtract(rebateLimit).max(BigDecimal.ZERO)
            val taxBeforeCess = slabTax.min(excessIncome)

            taxBeforeCess.multiply(cessFactor).setScale(2, RoundingMode.HALF_UP)
        }
    }
}

// ============================================================================
// 3. RECURRING DEPOSIT (RD) CALCULATOR DOMAIN
// ============================================================================

data class RdInputs(
    val monthlyDeposit: BigDecimal,
    val annualRatePercent: BigDecimal,
    val tenureMonths: Int,
    val isSeniorCitizen: Boolean = false,
    val seniorCitizenBonusPercent: BigDecimal = NexzyRemoteConfig.seniorCitizenRdBonus
)

data class RdResult(
    val totalDeposited: BigDecimal,
    val interestEarned: BigDecimal,
    val maturityValue: BigDecimal,
    val effectiveRatePercent: BigDecimal,
    val isTdsApplicable: Boolean,
    val tdsThreshold: BigDecimal,
    val estimatedTdsDeduction: BigDecimal
)

object RdDomainCalculator {
    /**
     * Standard Indian Bank quarterly compounding formula:
     * M = R * [ (1 + i)^n - 1 ] / [ 1 - (1 + i)^(-1/3) ]
     * where i = annualRate / 4 / 100, n = tenureMonths / 3
     */
    fun calculate(inputs: RdInputs): RdResult {
        val r = inputs.monthlyDeposit.setScale(2, RoundingMode.HALF_UP)
        val m = inputs.tenureMonths
        val effectiveRate = if (inputs.isSeniorCitizen) {
            inputs.annualRatePercent.add(inputs.seniorCitizenBonusPercent)
        } else {
            inputs.annualRatePercent
        }

        if (m <= 0 || r <= BigDecimal.ZERO) {
            return RdResult(
                totalDeposited = BigDecimal.ZERO,
                interestEarned = BigDecimal.ZERO,
                maturityValue = BigDecimal.ZERO,
                effectiveRatePercent = effectiveRate,
                isTdsApplicable = false,
                tdsThreshold = NexzyRemoteConfig.rdTdsThresholdGeneral,
                estimatedTdsDeduction = BigDecimal.ZERO
            )
        }

        val totalDeposited = r.multiply(BigDecimal(m)).setScale(2, RoundingMode.HALF_UP)

        // Handle 0% interest rate gracefully without division by zero
        if (effectiveRate <= BigDecimal.ZERO) {
            return RdResult(
                totalDeposited = totalDeposited,
                interestEarned = BigDecimal.ZERO,
                maturityValue = totalDeposited,
                effectiveRatePercent = BigDecimal.ZERO,
                isTdsApplicable = false,
                tdsThreshold = NexzyRemoteConfig.rdTdsThresholdGeneral,
                estimatedTdsDeduction = BigDecimal.ZERO
            )
        }

        val i = effectiveRate.toDouble() / 400.0
        val n = m.toDouble() / 3.0

        val numerator = (1.0 + i).pow(n) - 1.0
        val denominator = 1.0 - (1.0 + i).pow(-1.0 / 3.0)

        val maturityDouble = r.toDouble() * (numerator / denominator)
        val maturityValue = BigDecimal.valueOf(maturityDouble).setScale(2, RoundingMode.HALF_UP)
        val interestEarned = maturityValue.subtract(totalDeposited).max(BigDecimal.ZERO)

        // TDS Note under Section 194A (10% if interest exceeds ₹40k for regular, ₹50k for senior)
        val threshold = if (inputs.isSeniorCitizen) {
            NexzyRemoteConfig.rdTdsThresholdSenior
        } else {
            NexzyRemoteConfig.rdTdsThresholdGeneral
        }

        val isTdsApplicable = interestEarned > threshold
        val estimatedTds = if (isTdsApplicable) {
            interestEarned.multiply(BigDecimal("0.10")).setScale(2, RoundingMode.HALF_UP)
        } else BigDecimal.ZERO

        return RdResult(
            totalDeposited = totalDeposited,
            interestEarned = interestEarned,
            maturityValue = maturityValue,
            effectiveRatePercent = effectiveRate,
            isTdsApplicable = isTdsApplicable,
            tdsThreshold = threshold,
            estimatedTdsDeduction = estimatedTds
        )
    }
}

// ============================================================================
// 4. SUKANYA SAMRIDDHI YOJANA (SSY) DOMAIN
// ============================================================================

data class SsyInputs(
    val girlCurrentAge: Int, // 0..10
    val yearlyDeposit: BigDecimal,
    val startYear: Int,
    val interestRatePercent: BigDecimal = NexzyRemoteConfig.ssyInterestRate
)

data class SsyYearlyPoint(
    val policyYear: Int,
    val calendarYear: Int,
    val girlAge: Int,
    val openingBalance: BigDecimal,
    val depositMade: BigDecimal,
    val interestEarned: BigDecimal,
    val closingBalance: BigDecimal
)

data class SsyResult(
    val totalDeposited: BigDecimal,
    val totalInterestEarned: BigDecimal,
    val maturityAmount: BigDecimal,
    val maturityYear: Int,
    val maxPartialWithdrawalAt18: BigDecimal,
    val yearlySchedule: List<SsyYearlyPoint>
)

object SsyDomainCalculator {
    const val DEPOSIT_PERIOD_YEARS = 15
    const val TOTAL_MATURITY_YEARS = 21

    fun calculate(inputs: SsyInputs): SsyResult {
        val yearlyDeposit = inputs.yearlyDeposit.setScale(2, RoundingMode.HALF_UP)
        val ratePercent = inputs.interestRatePercent
        val rateFraction = ratePercent.divide(BigDecimal(100), 10, RoundingMode.HALF_UP)

        var currentBalance = BigDecimal.ZERO
        var totalDeposited = BigDecimal.ZERO
        val schedule = mutableListOf<SsyYearlyPoint>()
        var balanceAtAge18 = BigDecimal.ZERO

        for (yr in 1..TOTAL_MATURITY_YEARS) {
            val calYear = inputs.startYear + yr - 1
            val girlAge = inputs.girlCurrentAge + yr - 1
            val opening = currentBalance

            // Deposits happen only during the first 15 years
            val deposit = if (yr <= DEPOSIT_PERIOD_YEARS) yearlyDeposit else BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
            totalDeposited = totalDeposited.add(deposit)

            // Interest calculated on lowest balance between 5th & month-end, assuming start-of-year deposit
            val eligibleBalance = opening.add(deposit)
            val interest = eligibleBalance.multiply(rateFraction).setScale(2, RoundingMode.HALF_UP)
            val closing = eligibleBalance.add(interest).setScale(2, RoundingMode.HALF_UP)

            currentBalance = closing

            if (girlAge == 18) {
                balanceAtAge18 = closing
            }

            schedule.add(
                SsyYearlyPoint(
                    policyYear = yr,
                    calendarYear = calYear,
                    girlAge = girlAge,
                    openingBalance = opening,
                    depositMade = deposit,
                    interestEarned = interest,
                    closingBalance = closing
                )
            )
        }

        val totalInterest = currentBalance.subtract(totalDeposited).max(BigDecimal.ZERO)
        val maxPartialWithdrawal = balanceAtAge18.multiply(BigDecimal("0.50")).setScale(2, RoundingMode.HALF_UP)

        return SsyResult(
            totalDeposited = totalDeposited,
            totalInterestEarned = totalInterest,
            maturityAmount = currentBalance,
            maturityYear = inputs.startYear + TOTAL_MATURITY_YEARS,
            maxPartialWithdrawalAt18 = maxPartialWithdrawal,
            yearlySchedule = schedule
        )
    }
}

// ============================================================================
// 5. GRATUITY CALCULATOR DOMAIN
// ============================================================================

data class GratuityInputs(
    val monthlyBasicPlusDa: BigDecimal,
    val completedYears: Int,
    val additionalMonths: Int = 0,
    val additionalDays: Int = 0,
    val isCoveredUnderAct: Boolean = true,
    val statutoryCeiling: BigDecimal = NexzyRemoteConfig.gratuityTaxExemptCeiling
)

data class GratuityResult(
    val calculatedGratuity: BigDecimal,
    val taxExemptGratuity: BigDecimal,
    val taxableGratuity: BigDecimal,
    val roundedYearsOfService: Int,
    val isEligible: Boolean,
    val eligibilityExplanation: String
)

object GratuityDomainCalculator {
    fun calculate(inputs: GratuityInputs): GratuityResult {
        val basic = inputs.monthlyBasicPlusDa.setScale(2, RoundingMode.HALF_UP)
        val yrs = inputs.completedYears
        val mos = inputs.additionalMonths.coerceIn(0, 11)
        val days = inputs.additionalDays.coerceIn(0, 31)

        // Statutory Rule: Section 4(2) of Payment of Gratuity Act 1972 specifies:
        // "for every completed year of service or part thereof in excess of six months"
        // A fraction of a year rounds up to 1 full year ONLY if it is strictly in excess of six months.
        // Exactly 6 months (6 months 0 days) does NOT round up.
        val hasExcessOfSixMonths = if (inputs.isCoveredUnderAct) {
            mos > 6 || (mos == 6 && days > 0)
        } else {
            false
        }

        val effectiveYears = if (hasExcessOfSixMonths) yrs + 1 else yrs

        if (basic <= BigDecimal.ZERO || effectiveYears <= 0) {
            return GratuityResult(
                calculatedGratuity = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                taxExemptGratuity = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                taxableGratuity = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                roundedYearsOfService = 0,
                isEligible = false,
                eligibilityExplanation = NexzyRemoteConfig.gratuityRuleExplanation
            )
        }

        val workingDays = if (inputs.isCoveredUnderAct) BigDecimal("26") else BigDecimal("30")

        // Formula: Basic * 15 / WorkingDays * Years
        val rawGratuity = basic
            .multiply(BigDecimal("15"))
            .multiply(BigDecimal(effectiveYears))
            .divide(workingDays, 2, RoundingMode.HALF_UP)

        // Tax exemption ceiling: ₹20 Lakhs under Section 10(10)
        val ceiling = inputs.statutoryCeiling.setScale(2, RoundingMode.HALF_UP)
        val taxExempt = rawGratuity.min(ceiling).setScale(2, RoundingMode.HALF_UP)
        val taxable = rawGratuity.subtract(ceiling).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)

        val isEligible = effectiveYears >= NexzyRemoteConfig.gratuityMinServiceYears

        return GratuityResult(
            calculatedGratuity = rawGratuity,
            taxExemptGratuity = taxExempt,
            taxableGratuity = taxable,
            roundedYearsOfService = effectiveYears,
            isEligible = isEligible,
            eligibilityExplanation = NexzyRemoteConfig.gratuityRuleExplanation
        )
    }
}
