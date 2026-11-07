package com.example.domain.calculator

import com.example.model.*
import com.example.utils.CapitalGainsEngine
import com.example.utils.NexzyRemoteConfig
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Unified FinanceEngine: Single source of truth for:
 * 1. Compounding & Wealth Math (SIP, Step-Up SIP, Goal Solver, FD, RD, Rule of 72/114/144)
 * 2. Loan & EMI Math (Reducing balance EMI, Prepayment interest/tenure savings, Amortization schedules, Home loan tax deductions)
 * 3. Income Tax & Capital Gains Math (Budget 2025 slabs, Section 87A rebate & marginal relief, Section 10(13A) HRA, Section 115BBH Crypto, Section 112A/111A Capital Gains)
 * 4. Statutory Remote Config limits and slabs with resilient defaults
 */
object FinanceEngine {

    // ========================================================================
    // 1. COMPOUNDING & WEALTH MATH
    // ========================================================================

    fun calculateSip(
        monthlyInvestment: Double,
        annualReturnRate: Double,
        tenureYears: Int,
        isStartOfMonth: Boolean = true
    ): SipResult {
        return UnifiedCompoundingEngine.calculateRegularSip(
            monthlyInvestment = monthlyInvestment,
            annualReturnRate = annualReturnRate,
            tenureYears = tenureYears,
            isStartOfMonth = isStartOfMonth
        )
    }

    fun calculateStepUpSip(
        initialMonthlyInvestment: Double,
        annualStepUpPercent: Double,
        expectedReturnRate: Double,
        tenureYears: Int,
        isStartOfMonth: Boolean = true
    ): StepUpSipResult {
        return UnifiedCompoundingEngine.calculateStepUpSip(
            initialMonthlyInvestment = initialMonthlyInvestment,
            annualStepUpPercent = annualStepUpPercent,
            expectedReturnRate = expectedReturnRate,
            tenureYears = tenureYears,
            isStartOfMonth = isStartOfMonth
        )
    }

    fun calculateGoalSip(
        targetCorpus: Double,
        targetYears: Int,
        expectedReturnRate: Double,
        existingSavings: Double = 0.0,
        annualStepUpPercent: Double = 0.0,
        isStartOfMonth: Boolean = true
    ): UnifiedCompoundingEngine.GoalSipResult {
        return UnifiedCompoundingEngine.calculateGoalSip(
            targetCorpus = targetCorpus,
            targetYears = targetYears,
            expectedReturnRate = expectedReturnRate,
            existingSavings = existingSavings,
            annualStepUpPercent = annualStepUpPercent,
            isStartOfMonth = isStartOfMonth
        )
    }

    fun calculateFd(
        principalAmount: Double,
        annualRatePercent: Double,
        tenureYears: Double,
        isSeniorCitizen: Boolean = false
    ): UnifiedCompoundingEngine.FdResult {
        return UnifiedCompoundingEngine.calculateFd(
            principalAmount = principalAmount,
            annualRatePercent = annualRatePercent,
            tenureYears = tenureYears,
            isSeniorCitizen = isSeniorCitizen
        )
    }

    fun calculateRd(
        monthlyDeposit: BigDecimal,
        annualRatePercent: BigDecimal,
        tenureMonths: Int,
        isSeniorCitizen: Boolean = false
    ): RdResult {
        val bonus = if (isSeniorCitizen) BigDecimal("0.50") else BigDecimal.ZERO
        val effectiveRate = annualRatePercent.add(bonus)
        return RdDomainCalculator.calculate(
            RdInputs(
                monthlyDeposit = monthlyDeposit,
                annualRatePercent = effectiveRate,
                tenureMonths = tenureMonths,
                isSeniorCitizen = isSeniorCitizen
            )
        )
    }

    fun calculateDoublingTime(ratePercent: Double): UnifiedCompoundingEngine.DoublingTimeResult {
        return UnifiedCompoundingEngine.calculateDoublingTime(ratePercent)
    }

    fun generateSipGrowthSchedule(
        monthlyInvestment: Double,
        annualReturnRate: Double,
        tenureYears: Int
    ): List<YearlyGrowthPoint> {
        return UnifiedCompoundingEngine.generateSipGrowthSchedule(
            monthlyInvestment = monthlyInvestment,
            annualReturnRate = annualReturnRate,
            tenureYears = tenureYears
        )
    }

    // ========================================================================
    // 2. LOAN & EMI MATH
    // ========================================================================

    fun calculateEmi(
        principal: Double,
        annualRatePercent: Double,
        tenureYears: Int
    ): UnifiedEmiEngine.EmiResult {
        return UnifiedEmiEngine.calculateEmi(
            principal = principal,
            annualRatePercent = annualRatePercent,
            tenureYears = tenureYears
        )
    }

    fun calculateLoanPrepayment(
        principal: Double,
        annualRatePercent: Double,
        originalTenureMonths: Int,
        extraMonthlyPayment: Double = 0.0,
        lumpSumPrepayment: Double = 0.0,
        prepaymentMonth: Int = 12
    ): PrepaymentResult {
        return UnifiedEmiEngine.calculatePrepayment(
            principal = principal,
            annualRatePercent = annualRatePercent,
            originalTenureMonths = originalTenureMonths,
            extraMonthlyPayment = extraMonthlyPayment,
            lumpSumPrepayment = lumpSumPrepayment,
            prepaymentMonth = prepaymentMonth
        )
    }

    fun calculateHomeLoanTaxBenefits(
        firstYearInterest: Double,
        firstYearPrincipal: Double
    ): UnifiedEmiEngine.HomeLoanTaxBenefits {
        return UnifiedEmiEngine.calculateHomeLoanTaxBenefits(
            firstYearInterest = firstYearInterest,
            firstYearPrincipal = firstYearPrincipal
        )
    }

    fun generateAmortizationSchedule(
        principal: Double,
        annualRatePercent: Double,
        tenureYears: Int
    ): List<YearlyAmortizationPoint> {
        return UnifiedEmiEngine.generateAmortizationSchedule(
            principal = principal,
            annualRatePercent = annualRatePercent,
            tenureYears = tenureYears
        )
    }

    // ========================================================================
    // 3. TAX & CAPITAL GAINS MATH
    // ========================================================================

    fun computeTax(
        grossIncome: BigDecimal,
        isNewRegime: Boolean,
        standardDeduction: BigDecimal = if (isNewRegime) NexzyRemoteConfig.stdDeductionNewRegime else NexzyRemoteConfig.stdDeductionOldRegime,
        deductions80C: BigDecimal = BigDecimal.ZERO,
        deductions80D: BigDecimal = BigDecimal.ZERO,
        hraExemption: BigDecimal = BigDecimal.ZERO
    ): UnifiedTaxEngine.TaxBreakdown {
        return UnifiedTaxEngine.computeTax(
            grossIncome = grossIncome,
            isNewRegime = isNewRegime,
            standardDeduction = standardDeduction,
            deductions80C = deductions80C,
            deductions80D = deductions80D,
            hraExemption = hraExemption
        )
    }

    fun calculateHra(
        basicSalary: Double,
        da: Double = 0.0,
        hraReceived: Double,
        rentPaid: Double,
        isMetroCity: Boolean
    ): HraResult {
        return UnifiedTaxEngine.calculateHra(
            basicSalary = basicSalary,
            da = da,
            hraReceived = hraReceived,
            rentPaid = rentPaid,
            isMetroCity = isMetroCity
        )
    }

    fun calculateSalaryHike(
        currentCtc: Double,
        hikePercent: Double,
        isNewRegime: Boolean = true
    ): SalaryHikeResult {
        return UnifiedTaxEngine.calculateSalaryHike(
            currentCtc = currentCtc,
            hikePercent = hikePercent,
            isNewRegime = isNewRegime
        )
    }

    fun calculateCapitalGainsEquity(
        buyPrice: Double,
        sellPrice: Double,
        holdingPeriodMonths: Int,
        fmvAsOn31Jan2018: Double? = null
    ): CapitalGainsFY2025Result {
        return UnifiedCapitalGainsEngine.calculateEquity(
            buyPrice = buyPrice,
            sellPrice = sellPrice,
            holdingPeriodMonths = holdingPeriodMonths,
            fmvAsOn31Jan2018 = fmvAsOn31Jan2018
        )
    }

    fun calculateCapitalGainsProperty(
        buyPrice: Double,
        sellPrice: Double,
        holdingPeriodMonths: Int,
        purchaseYear: String? = "2015-16",
        saleYear: String = "2024-25"
    ): CapitalGainsFY2025Result {
        return UnifiedCapitalGainsEngine.calculateProperty(
            buyPrice = buyPrice,
            sellPrice = sellPrice,
            holdingPeriodMonths = holdingPeriodMonths,
            purchaseYear = purchaseYear,
            saleYear = saleYear
        )
    }

    fun calculateCryptoTax(
        buyCost: Double,
        sellValue: Double
    ): CryptoTaxResult {
        return UnifiedCapitalGainsEngine.calculateCrypto(
            buyCost = buyCost,
            sellValue = sellValue
        )
    }

    // ========================================================================
    // 5. GOODS & SERVICES TAX (GST) ENGINE
    // ========================================================================

    fun calculateGst(
        amount: BigDecimal,
        ratePercent: BigDecimal,
        isGstInclusive: Boolean,
        isInterState: Boolean = false,
        roundToNearestRupee: Boolean = false,
        reverseChargeApplicable: Boolean = false
    ): GstResult {
        return com.example.utils.GstEngine.calculateGst(
            amount = amount,
            ratePercent = ratePercent,
            isGstInclusive = isGstInclusive,
            isInterState = isInterState,
            roundToNearestRupee = roundToNearestRupee,
            reverseChargeApplicable = reverseChargeApplicable
        )
    }

    fun calculateGst(
        amount: Double,
        ratePercent: Double,
        isGstInclusive: Boolean,
        isInterState: Boolean = false,
        reverseChargeApplicable: Boolean = false
    ): GstResult {
        return com.example.utils.GstEngine.calculateGst(
            amount = amount,
            ratePercent = ratePercent,
            isGstInclusive = isGstInclusive,
            isInterState = isInterState,
            reverseChargeApplicable = reverseChargeApplicable
        )
    }
}

