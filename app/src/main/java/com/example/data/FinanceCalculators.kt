package com.example.data

import com.example.model.*
import com.example.utils.CapitalGainsEngine
import com.example.utils.GstEngine
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * High-precision centralized mathematical calculation engine for NexzyMoney.
 * Encapsulates core financial formulas:
 * 1. Discrete & Continuous Compounding (SIP, Step-Up SIP, Lumpsum, Multi-frequency)
 * 2. Present Value Discounting & Inflation Adjustment (Fisher Real Returns)
 * 3. Reducing-Balance Loan EMI, Amortization, and Prepayment Tenure Reduction
 * 4. Systematic Withdrawal Plan (SWP) & Capital Depletion
 * 5. Rule of 72 / 114 / 144 doubling math & CAGR
 * 6. Target Goal Solvers (Binary Search Inversion)
 */
object FinanceCalculators {

    // -------------------------------------------------------------
    // DATA STRUCTURES
    // -------------------------------------------------------------

    data class CompoundingScheduleRow(
        val year: Int,
        val openingBalance: Double,
        val annualDeposit: Double,
        val interestEarned: Double,
        val closingBalance: Double,
        val totalInvestedToDate: Double
    )

    data class UnifiedCompoundingResult(
        val totalInvested: Double,
        val totalReturns: Double,
        val finalCorpus: Double,
        val schedule: List<CompoundingScheduleRow>
    )

    data class LoanEmiBreakdown(
        val monthlyEmi: Double,
        val totalPrincipal: Double,
        val totalInterest: Double,
        val totalRepayment: Double,
        val principalRatio: Float,
        val interestRatio: Float
    )

    data class AmortizationSchedulePoint(
        val month: Int,
        val openingPrincipal: Double,
        val emi: Double,
        val principalPaid: Double,
        val interestPaid: Double,
        val extraPrepayment: Double,
        val closingPrincipal: Double
    )

    data class LoanPrepaymentSavings(
        val originalEmi: Double,
        val originalTotalInterest: Double,
        val revisedTotalInterest: Double,
        val totalInterestSaved: Double,
        val originalMonths: Int,
        val revisedMonths: Int,
        val monthsSaved: Int,
        val yearsSaved: Double
    )

    data class SwpSummary(
        val initialCorpus: Double,
        val monthlyWithdrawal: Double,
        val totalWithdrawn: Double,
        val finalBalance: Double,
        val totalReturnsEarned: Double,
        val monthsSustained: Int,
        val targetMonths: Int,
        val isFullySustained: Boolean,
        val capitalErosionPercent: Double,
        val summaryNote: String
    )

    data class RuleMilestones(
        val doubleYears: Double,
        val tripleYears: Double,
        val quadrupleYears: Double
    )

    // -------------------------------------------------------------
    // 1. COMPOUNDING & FUTURE VALUE (FV) ENGINE
    // -------------------------------------------------------------

    /**
     * Pure function for Future Value (FV) with Compound Interest.
     * Accepts:
     * @param principal Initial principal investment amount (P)
     * @param rate Annual interest rate in percent (e.g., 12.0 for 12% p.a.)
     * @param time Investment duration in years (e.g., 5.0)
     * @param compoundingFrequency Frequency of compounding per year (default 12 for monthly, 4 for quarterly, 1 for annual)
     * Formula: FV = P * (1 + r/n)^(n*t)
     */
    fun calculateFutureValue(
        principal: Double,
        rate: Double,
        time: Double,
        compoundingFrequency: Int = 12
    ): Double {
        if (principal <= 0.0 || time <= 0.0) return max(0.0, principal)
        val n = max(1, compoundingFrequency)
        val ratePerPeriod = (rate / 100.0) / n.toDouble()
        val totalPeriods = time * n.toDouble()
        return principal * (1.0 + ratePerPeriod).pow(totalPeriods)
    }

    /**
     * Pure function for total Compound Interest earned over time.
     * @param principal Initial principal investment amount (P)
     * @param rate Annual interest rate in percent
     * @param time Investment duration in years
     * @param compoundingFrequency Compounding frequency per year (default 12)
     * Formula: CI = FV - Principal
     */
    fun calculateCompoundInterest(
        principal: Double,
        rate: Double,
        time: Double,
        compoundingFrequency: Int = 12
    ): Double {
        val fv = calculateFutureValue(principal, rate, time, compoundingFrequency)
        return max(0.0, fv - principal)
    }

    /**
     * Future Value of a Lumpsum Deposit.
     * FV = PV * (1 + r/m)^(m * t)
     */
    fun calculateLumpSumFutureValue(
        principal: Double,
        annualRatePercent: Double,
        tenureYears: Int,
        compoundingFrequencyPerYear: Int = 12 // 1: Annual, 4: Quarterly (FD), 12: Monthly
    ): Double {
        if (principal <= 0.0 || tenureYears <= 0) return max(0.0, principal)
        val ratePerPeriod = (annualRatePercent / 100.0) / compoundingFrequencyPerYear.toDouble()
        val totalPeriods = tenureYears * compoundingFrequencyPerYear
        return principal * (1.0 + ratePerPeriod).pow(totalPeriods.toDouble())
    }

    /**
     * Future Value of a Standard Flat SIP (Ordinary Annuity compounded monthly).
     * FV = P * [((1 + i)^n - 1) / i] * (1 + i)
     */
    fun calculateSipFutureValue(
        monthlyDeposit: Double,
        annualRatePercent: Double,
        tenureYears: Int
    ): UnifiedCompoundingResult {
        return calculateStepUpSip(
            initialMonthly = monthlyDeposit,
            annualStepUpPercent = 0.0,
            annualStepUpFixed = 0.0,
            annualRatePercent = annualRatePercent,
            tenureYears = tenureYears
        )
    }

    /**
     * Universal Step-Up Compounding Engine.
     * Solves Flat SIP, Step-Up SIP (percentage or fixed increment), and yearly growth curves.
     */
    fun calculateStepUpSip(
        initialMonthly: Double,
        annualStepUpPercent: Double = 0.0,
        annualStepUpFixed: Double = 0.0,
        annualRatePercent: Double,
        tenureYears: Int
    ): UnifiedCompoundingResult {
        if (tenureYears <= 0) {
            return UnifiedCompoundingResult(0.0, 0.0, 0.0, emptyList())
        }

        val monthlyRate = (annualRatePercent / 100.0) / 12.0
        val schedule = mutableListOf<CompoundingScheduleRow>()

        var runningBalance = 0.0
        var totalInvested = 0.0
        var currentMonthly = initialMonthly

        for (year in 1..tenureYears) {
            val yearOpening = runningBalance
            var annualInvestedThisYear = 0.0

            for (month in 1..12) {
                if (currentMonthly > 0.0) {
                    runningBalance += currentMonthly
                    annualInvestedThisYear += currentMonthly
                }
                runningBalance *= (1.0 + monthlyRate)
            }

            totalInvested += annualInvestedThisYear
            val interestEarnedThisYear = max(0.0, runningBalance - yearOpening - annualInvestedThisYear)

            schedule.add(
                CompoundingScheduleRow(
                    year = year,
                    openingBalance = yearOpening,
                    annualDeposit = annualInvestedThisYear,
                    interestEarned = interestEarnedThisYear,
                    closingBalance = runningBalance,
                    totalInvestedToDate = totalInvested
                )
            )

            // Step up monthly deposit at completed year end
            if (annualStepUpPercent > 0.0) {
                currentMonthly *= (1.0 + annualStepUpPercent / 100.0)
            }
            if (annualStepUpFixed > 0.0) {
                currentMonthly += annualStepUpFixed
            }
        }

        val totalReturns = max(0.0, runningBalance - totalInvested)
        return UnifiedCompoundingResult(
            totalInvested = totalInvested,
            totalReturns = totalReturns,
            finalCorpus = runningBalance,
            schedule = schedule
        )
    }

    // -------------------------------------------------------------
    // 2. PRESENT VALUE (PV) & INFLATION DISCOUNTING ENGINE
    // -------------------------------------------------------------

    /**
     * Pure function for Present Value (PV) discounting with canonical (principal, rate, time) parameters.
     * @param principal Future sum or cash flow to be discounted back to present value (FV / P)
     * @param rate Annual discount or inflation rate in percent (e.g. 7.0 for 7% p.a.)
     * @param time Discounting horizon in years (e.g. 10.0)
     * Formula: PV = principal / (1 + rate/100)^time
     */
    fun calculatePv(
        principal: Double,
        rate: Double,
        time: Double
    ): Double {
        if (principal <= 0.0 || time <= 0.0) return principal
        val r = rate / 100.0
        return principal / (1.0 + r).pow(time)
    }

    /**
     * Present Value of a Future Lump Sum.
     * PV = FV / (1 + r)^t
     */
    fun calculatePresentValue(
        futureValue: Double,
        discountRatePercentAnnual: Double,
        tenureYears: Double
    ): Double {
        return calculatePv(principal = futureValue, rate = discountRatePercentAnnual, time = tenureYears)
    }

    /**
     * Purchasing power discounting (Inflation adjusted value).
     * RealValue = Amount / (1 + inflation)^years
     */
    fun calculateInflationAdjustedValue(
        futureAmount: Double,
        inflationRatePercent: Double,
        yearsInFuture: Double
    ): Double {
        return calculatePresentValue(futureAmount, inflationRatePercent, yearsInFuture)
    }

    /**
     * Inflation-projected Future Cost.
     * FutureCost = CurrentCost * (1 + inflation)^years
     */
    fun calculateFutureCost(
        currentCost: Double,
        inflationRatePercent: Double,
        yearsInFuture: Double
    ): Double {
        if (currentCost <= 0.0 || yearsInFuture <= 0.0) return currentCost
        val inf = inflationRatePercent / 100.0
        return currentCost * (1.0 + inf).pow(yearsInFuture)
    }

    /**
     * Fisher's Equation for Real Rate of Return.
     * r_real = ((1 + r_nominal) / (1 + inflation)) - 1
     */
    fun calculateRealRateOfReturn(
        nominalReturnRatePercent: Double,
        inflationRatePercent: Double
    ): Double {
        val r = nominalReturnRatePercent / 100.0
        val i = inflationRatePercent / 100.0
        val realRate = ((1.0 + r) / (1.0 + i)) - 1.0
        return realRate * 100.0
    }

    // -------------------------------------------------------------
    // 3. LOAN EMI & REDUCING BALANCE AMORTIZATION ENGINE
    // -------------------------------------------------------------

    /**
     * Pure function for Loan EMI calculation.
     * Accepts:
     * @param principal Total loan principal borrowed
     * @param rate Annual interest rate in percent (e.g., 8.5 for 8.5% p.a.)
     * @param time Loan tenure in years (e.g., 20.0 for 20 years)
     * Formula: EMI = [P * r * (1 + r)^n] / [(1 + r)^n - 1]
     */
    fun calculateEmi(
        principal: Double,
        rate: Double,
        time: Double
    ): Double {
        val tenureMonths = (time * 12.0).roundToInt().coerceAtLeast(1)
        return calculateReducingEmi(principal, rate, tenureMonths)
    }

    /**
     * Pure function for generating an amortization schedule.
     * Accepts:
     * @param principal Total loan principal borrowed
     * @param rate Annual interest rate in percent
     * @param time Loan duration in years
     */
    fun calculateAmortizationSchedule(
        principal: Double,
        rate: Double,
        time: Double
    ): List<AmortizationSchedulePoint> {
        val tenureMonths = (time * 12.0).roundToInt().coerceAtLeast(1)
        return generateAmortizationSchedule(principal, rate, tenureMonths)
    }

    /**
     * Standard Reducing-Balance Monthly Equated Installment (EMI).
     * EMI = [P * r * (1 + r)^n] / [(1 + r)^n - 1]
     */
    fun calculateReducingEmi(
        principal: Double,
        annualInterestRatePercent: Double,
        tenureMonths: Int
    ): Double {
        if (principal <= 0.0 || tenureMonths <= 0) return 0.0
        val monthlyRate = (annualInterestRatePercent / 100.0) / 12.0
        if (monthlyRate <= 0.0) return principal / tenureMonths.toDouble()

        val factor = (1.0 + monthlyRate).pow(tenureMonths.toDouble())
        return (principal * monthlyRate * factor) / (factor - 1.0)
    }

    /**
     * Comprehensive Loan Summary with Principal vs Interest split.
     */
    fun calculateLoanSummary(
        principal: Double,
        annualInterestRatePercent: Double,
        tenureMonths: Int
    ): LoanEmiBreakdown {
        val emi = calculateReducingEmi(principal, annualInterestRatePercent, tenureMonths)
        val totalPayment = emi * tenureMonths.toDouble()
        val totalInterest = max(0.0, totalPayment - principal)

        val principalRatio = if (totalPayment > 0.0) (principal / totalPayment).toFloat() else 0.5f
        val interestRatio = if (totalPayment > 0.0) (totalInterest / totalPayment).toFloat() else 0.5f

        return LoanEmiBreakdown(
            monthlyEmi = emi,
            totalPrincipal = principal,
            totalInterest = totalInterest,
            totalRepayment = totalPayment,
            principalRatio = principalRatio,
            interestRatio = interestRatio
        )
    }

    /**
     * Full Month-by-Month Amortization Schedule with Prepayment support.
     */
    fun generateAmortizationSchedule(
        principal: Double,
        annualInterestRatePercent: Double,
        tenureMonths: Int,
        extraMonthlyPrepayment: Double = 0.0,
        lumpSumPrepayments: Map<Int, Double> = emptyMap()
    ): List<AmortizationSchedulePoint> {
        val baseEmi = calculateReducingEmi(principal, annualInterestRatePercent, tenureMonths)
        val monthlyRate = (annualInterestRatePercent / 100.0) / 12.0
        val schedule = mutableListOf<AmortizationSchedulePoint>()

        var balance = principal
        var month = 0

        while (balance > 0.01 && month < tenureMonths * 2) {
            month++
            val opening = balance
            val interestForMonth = balance * monthlyRate
            var scheduledPrincipal = baseEmi - interestForMonth

            if (balance + interestForMonth < baseEmi) {
                scheduledPrincipal = balance
            }

            val lumpSum = lumpSumPrepayments[month] ?: 0.0
            val extraPrincipal = min(extraMonthlyPrepayment + lumpSum, max(0.0, balance - scheduledPrincipal))
            val totalPrincipal = scheduledPrincipal + extraPrincipal
            val closing = max(0.0, balance - totalPrincipal)

            schedule.add(
                AmortizationSchedulePoint(
                    month = month,
                    openingPrincipal = opening,
                    emi = scheduledPrincipal + interestForMonth,
                    principalPaid = totalPrincipal,
                    interestPaid = interestForMonth,
                    extraPrepayment = extraPrincipal,
                    closingPrincipal = closing
                )
            )

            balance = closing
            if (balance <= 0.01) break
        }

        return schedule
    }

    /**
     * Calculates tenure and interest savings achieved through early prepayments.
     */
    fun calculatePrepaymentSavings(
        principal: Double,
        annualInterestRatePercent: Double,
        tenureMonths: Int,
        extraMonthlyPrepayment: Double = 0.0,
        oneTimeLumpSum: Double = 0.0,
        lumpSumMonth: Int = 1
    ): LoanPrepaymentSavings {
        val baseline = calculateLoanSummary(principal, annualInterestRatePercent, tenureMonths)
        val lumpSums = if (oneTimeLumpSum > 0.0) mapOf(lumpSumMonth to oneTimeLumpSum) else emptyMap()

        val schedule = generateAmortizationSchedule(
            principal = principal,
            annualInterestRatePercent = annualInterestRatePercent,
            tenureMonths = tenureMonths,
            extraMonthlyPrepayment = extraMonthlyPrepayment,
            lumpSumPrepayments = lumpSums
        )

        val revisedTotalInterest = schedule.sumOf { it.interestPaid }
        val revisedMonths = schedule.size
        val interestSaved = max(0.0, baseline.totalInterest - revisedTotalInterest)
        val monthsSaved = max(0, tenureMonths - revisedMonths)

        return LoanPrepaymentSavings(
            originalEmi = baseline.monthlyEmi,
            originalTotalInterest = baseline.totalInterest,
            revisedTotalInterest = revisedTotalInterest,
            totalInterestSaved = interestSaved,
            originalMonths = tenureMonths,
            revisedMonths = revisedMonths,
            monthsSaved = monthsSaved,
            yearsSaved = monthsSaved / 12.0
        )
    }

    // -------------------------------------------------------------
    // 4. SYSTEMATIC WITHDRAWAL PLAN (SWP) ENGINE
    // -------------------------------------------------------------

    /**
     * Simulates Systematic Withdrawal Plan (SWP) cashflow over time.
     */
    fun calculateSwp(
        initialCorpus: Double,
        monthlyWithdrawal: Double,
        annualReturnRatePercent: Double,
        tenureYears: Int
    ): SwpSummary {
        val targetMonths = tenureYears * 12
        val monthlyRate = (annualReturnRatePercent / 100.0) / 12.0

        var balance = initialCorpus
        var totalWithdrawn = 0.0
        var totalReturnsEarned = 0.0
        var monthsSustained = 0

        for (m in 1..targetMonths) {
            if (balance <= 0.0) break

            val interestEarned = balance * monthlyRate
            totalReturnsEarned += interestEarned

            val actualWithdrawal = min(balance + interestEarned, monthlyWithdrawal)
            balance = max(0.0, (balance + interestEarned) - actualWithdrawal)
            totalWithdrawn += actualWithdrawal
            monthsSustained = m
        }

        val isFullySustained = monthsSustained >= targetMonths && balance > 0.0
        val erosionPercent = if (initialCorpus > 0.0) {
            max(0.0, (initialCorpus - balance) / initialCorpus) * 100.0
        } else 100.0

        val note = when {
            balance >= initialCorpus -> "Zero Capital Erosion • Corpus grew despite regular monthly withdrawals!"
            isFullySustained -> "Sustainable cashflow • Corpus lasted full $tenureYears years with residual balance."
            else -> "Corpus depleted early in year ${(monthsSustained / 12.0).roundToInt()}. Consider adjusting monthly withdrawal rate."
        }

        return SwpSummary(
            initialCorpus = initialCorpus,
            monthlyWithdrawal = monthlyWithdrawal,
            totalWithdrawn = totalWithdrawn,
            finalBalance = balance,
            totalReturnsEarned = totalReturnsEarned,
            monthsSustained = monthsSustained,
            targetMonths = targetMonths,
            isFullySustained = isFullySustained,
            capitalErosionPercent = erosionPercent,
            summaryNote = note
        )
    }

    // -------------------------------------------------------------
    // 5. RULE OF 72 / 114 / 144 & CAGR
    // -------------------------------------------------------------

    /**
     * Rule of 72 (Double), Rule of 114 (Triple), Rule of 144 (Quadruple).
     */
    fun calculateRuleMilestones(annualRatePercent: Double): RuleMilestones {
        if (annualRatePercent <= 0.0) {
            return RuleMilestones(0.0, 0.0, 0.0)
        }
        val doubleYears = 72.0 / annualRatePercent
        val tripleYears = 114.0 / annualRatePercent
        val quadYears = 144.0 / annualRatePercent
        return RuleMilestones(
            doubleYears = (doubleYears * 10.0).roundToInt() / 10.0,
            tripleYears = (tripleYears * 10.0).roundToInt() / 10.0,
            quadrupleYears = (quadYears * 10.0).roundToInt() / 10.0
        )
    }

    /**
     * Compound Annual Growth Rate (CAGR).
     * CAGR = (EndingValue / BeginningValue)^(1 / t) - 1
     */
    fun calculateCagr(
        initialValue: Double,
        finalValue: Double,
        tenureYears: Double
    ): Double {
        if (initialValue <= 0.0 || finalValue <= 0.0 || tenureYears <= 0.0) return 0.0
        return ((finalValue / initialValue).pow(1.0 / tenureYears) - 1.0) * 100.0
    }

    // -------------------------------------------------------------
    // 6. GOAL INVERSION SOLVER (BINARY SEARCH)
    // -------------------------------------------------------------

    /**
     * Binary search solver to find the exact monthly investment required
     * to reach a milestone target (e.g., ₹1 Crore, ₹5 Crore, Retirement Corpus).
     */
    fun solveMonthlySavingsForTarget(
        targetCorpus: Double,
        annualRatePercent: Double,
        tenureYears: Int,
        annualStepUpPercent: Double = 0.0
    ): Double {
        if (targetCorpus <= 0.0 || tenureYears <= 0) return 0.0

        var low = 100.0
        var high = targetCorpus
        var optimalMonthly = low

        for (iter in 0 until 45) {
            val mid = (low + high) / 2.0
            val simulation = calculateStepUpSip(
                initialMonthly = mid,
                annualStepUpPercent = annualStepUpPercent,
                annualRatePercent = annualRatePercent,
                tenureYears = tenureYears
            )

            if (abs(simulation.finalCorpus - targetCorpus) < 10.0) {
                optimalMonthly = mid
                break
            }

            if (simulation.finalCorpus < targetCorpus) {
                low = mid
            } else {
                high = mid
            }
            optimalMonthly = mid
        }

        return (optimalMonthly.roundToInt()).toDouble()
    }

    /**
     * Gratuity Formula under the Payment of Gratuity Act, 1972.
     * Gratuity = (15 * Last Drawn Monthly Basic * Tenure Years) / 26
     */
    fun calculateGratuity(lastDrawnMonthlyBasic: Double, completedTenureYears: Int): Double {
        if (lastDrawnMonthlyBasic <= 0.0 || completedTenureYears < 5) return 0.0
        val raw = (15.0 * lastDrawnMonthlyBasic * completedTenureYears.toDouble()) / 26.0
        // Statutory tax-exempt ceiling under Section 10(10) is ₹20 Lakhs
        return min(raw, 2_000_000.0)
    }

    // -------------------------------------------------------------
    // 7. FIRE (FINANCIAL INDEPENDENCE, RETIRE EARLY) ENGINE
    // -------------------------------------------------------------

    /**
     * Calculates comprehensive FIRE metrics:
     * - Lean FIRE (Survival expenses, 75%)
     * - Standard FIRE (100% of current lifestyle)
     * - Fat FIRE (140% luxury lifestyle & travel buffer)
     * - Barista FIRE (50% passive, 50% active/part-time)
     * - Projected FIRE age, timeline, and required monthly savings
     */
    fun calculateFireEngine(
        currentAge: Int,
        targetFireAge: Int,
        monthlyExpense: Double,
        currentInvestedCorpus: Double,
        monthlySavings: Double,
        safeWithdrawalRatePercent: Double = 3.5,
        inflationRatePercent: Double = 6.0,
        preRetirementReturnPercent: Double = 12.0
    ): FireResult {
        val safeAge = max(18, currentAge)
        val safeTargetAge = max(safeAge + 1, targetFireAge)
        val yearsToTarget = safeTargetAge - safeAge

        val annualExpensesToday = monthlyExpense * 12.0
        val multiplier = if (safeWithdrawalRatePercent > 0.0) 100.0 / safeWithdrawalRatePercent else 28.57

        // Core FIRE numbers (Today's value)
        val standardFireToday = annualExpensesToday * multiplier
        val leanFireToday = standardFireToday * 0.75
        val fatFireToday = standardFireToday * 1.40
        val baristaFireToday = standardFireToday * 0.50

        // Inflation adjustment at target early retirement age
        val inflationFactor = (1.0 + inflationRatePercent / 100.0).pow(yearsToTarget.toDouble())
        val futureStandardFire = standardFireToday * inflationFactor

        // Simulate yearly growth & identify actual FIRE achievement year
        val monthlyRate = (preRetirementReturnPercent / 100.0) / 12.0
        var runningCorpus = currentInvestedCorpus
        var totalInvested = currentInvestedCorpus
        val schedule = mutableListOf<YearlyGrowthPoint>()

        var actualYearsToFire = -1.0
        val maxSimYears = 50

        for (yr in 1..maxSimYears) {
            val yrInflationFactor = (1.0 + inflationRatePercent / 100.0).pow(yr.toDouble())
            val targetFireThatYear = standardFireToday * yrInflationFactor

            for (m in 1..12) {
                runningCorpus = (runningCorpus + monthlySavings) * (1.0 + monthlyRate)
                totalInvested += monthlySavings
            }

            if (actualYearsToFire < 0 && runningCorpus >= targetFireThatYear) {
                actualYearsToFire = yr.toDouble()
            }

            if (yr <= max(yearsToTarget + 5, 10)) {
                schedule.add(
                    YearlyGrowthPoint(
                        year = yr,
                        yearLabel = "Age ${safeAge + yr}",
                        investedAmount = totalInvested,
                        totalValue = runningCorpus,
                        returnsEarned = max(0.0, runningCorpus - totalInvested)
                    )
                )
            }
        }

        val yearsToFireFinal = if (actualYearsToFire > 0) actualYearsToFire else {
            max(yearsToTarget.toDouble(), 30.0)
        }
        val projectedFireAge = safeAge + yearsToFireFinal.toInt()

        // Required monthly savings to hit target early retirement age
        val requiredMonthly = solveMonthlySavingsForTarget(
            targetCorpus = futureStandardFire,
            annualRatePercent = preRetirementReturnPercent,
            tenureYears = yearsToTarget
        )

        val readinessPercent = if (standardFireToday > 0) {
            ((currentInvestedCorpus / standardFireToday) * 100.0).roundToInt().coerceIn(0, 100)
        } else 0

        val monthlyPostFireIncome = (standardFireToday * (safeWithdrawalRatePercent / 100.0)) / 12.0

        return FireResult(
            annualExpenses = annualExpensesToday,
            leanFireCorpus = leanFireToday,
            standardFireCorpus = standardFireToday,
            fatFireCorpus = fatFireToday,
            baristaFireCorpus = baristaFireToday,
            currentNetWorth = currentInvestedCorpus,
            monthlySavings = monthlySavings,
            projectedFireAge = projectedFireAge,
            yearsToFire = yearsToFireFinal,
            readinessPercent = readinessPercent,
            requiredMonthlySavings = requiredMonthly,
            safeWithdrawalRate = safeWithdrawalRatePercent,
            monthlyIncomePostFire = monthlyPostFireIncome,
            isFireAchieved = currentInvestedCorpus >= standardFireToday,
            yearlyGrowthSchedule = schedule
        )
    }

    // -------------------------------------------------------------
    // 8. LOAN SWITCH & BALANCE TRANSFER OPTIMIZATION ENGINE
    // -------------------------------------------------------------

    /**
     * Evaluates whether switching a loan (Home, Personal, Car) to a lower rate bank
     * yields true net savings after processing fees, GST, and legal/MOD charges.
     */
    fun calculateLoanSwitch(
        outstandingPrincipal: Double,
        remainingTenureMonths: Int,
        currentRatePercent: Double,
        newRatePercent: Double,
        processingFeePercent: Double = 0.5,
        legalAndStampCharges: Double = 5000.0,
        foreclosureFeePercent: Double = 0.0,
        includeGstOnProcessingFee: Boolean = true
    ): LoanSwitchResult {
        val safeTenure = max(1, remainingTenureMonths)
        val curEmi = calculateReducingEmi(outstandingPrincipal, currentRatePercent, safeTenure)
        val curTotalPayment = curEmi * safeTenure
        val curTotalInterest = max(0.0, curTotalPayment - outstandingPrincipal)

        // Option A: Keep tenure same, lower monthly EMI
        val newEmi = calculateReducingEmi(outstandingPrincipal, newRatePercent, safeTenure)
        val newTotalPayment = newEmi * safeTenure
        val newTotalInterest = max(0.0, newTotalPayment - outstandingPrincipal)

        val monthlyEmiSavings = max(0.0, curEmi - newEmi)
        val grossInterestSavings = max(0.0, curTotalInterest - newTotalInterest)

        // Switching costs
        val rawProcessingFeeBd = java.math.BigDecimal.valueOf(outstandingPrincipal)
            .multiply(java.math.BigDecimal.valueOf(processingFeePercent))
            .divide(java.math.BigDecimal(100), 2, java.math.RoundingMode.HALF_UP)
        val processingFeeCost = if (includeGstOnProcessingFee) {
            val gstResult = com.example.domain.calculator.FinanceEngine.calculateGst(
                amount = rawProcessingFeeBd,
                ratePercent = com.example.utils.NexzyRemoteConfig.gstRateServices,
                isGstInclusive = false
            )
            gstResult.finalTotalAmountBd.toDouble()
        } else {
            rawProcessingFeeBd.toDouble()
        }
        val foreclosureCost = outstandingPrincipal * (foreclosureFeePercent / 100.0)
        val totalSwitchingCost = processingFeeCost + legalAndStampCharges + foreclosureCost

        val netLifetimeSavings = grossInterestSavings - totalSwitchingCost
        val breakevenMonths = if (monthlyEmiSavings > 0.0) {
            ceil(totalSwitchingCost / monthlyEmiSavings).toInt()
        } else {
            999
        }

        // Option B: Keep EMI same as curEmi, solve for reduced tenure
        val newMonthlyRate = (newRatePercent / 100.0) / 12.0
        val altTenureMonths = if (newMonthlyRate > 0.0 && curEmi > outstandingPrincipal * newMonthlyRate) {
            val num = -ln(1.0 - (outstandingPrincipal * newMonthlyRate) / curEmi)
            val den = ln(1.0 + newMonthlyRate)
            ceil(num / den).toInt().coerceAtLeast(1)
        } else {
            safeTenure
        }
        val tenureMonthsSaved = max(0, safeTenure - altTenureMonths)

        val isRecommended = netLifetimeSavings > 25000.0 && breakevenMonths <= min(36, safeTenure / 2)
        val summary = when {
            netLifetimeSavings > 100000.0 && breakevenMonths <= 12 ->
                "Highly Recommended Switch! Saves lakhs in interest with payback in under a year."
            isRecommended ->
                "Recommended Switch. Clear financial benefit after recovering upfront switching costs."
            netLifetimeSavings > 0.0 ->
                "Marginal Benefit. Switch is slightly positive but offers modest savings relative to paperwork."
            else ->
                "Not Recommended. Switching fees outweigh the interest rate reduction."
        }

        return LoanSwitchResult(
            outstandingBalance = outstandingPrincipal,
            remainingTenureMonths = safeTenure,
            currentRatePercent = currentRatePercent,
            newRatePercent = newRatePercent,
            currentMonthlyEmi = curEmi,
            newMonthlyEmi = newEmi,
            monthlyEmiSavings = monthlyEmiSavings,
            currentTotalInterestRemaining = curTotalInterest,
            newTotalInterestRemaining = newTotalInterest,
            grossInterestSavings = grossInterestSavings,
            processingFeeCost = processingFeeCost,
            otherSwitchingCharges = legalAndStampCharges + foreclosureCost,
            totalSwitchingCost = totalSwitchingCost,
            netLifetimeSavings = netLifetimeSavings,
            breakevenMonths = breakevenMonths,
            isSwitchRecommended = isRecommended,
            recommendationSummary = summary,
            alternativeTenureMonths = altTenureMonths,
            tenureMonthsSaved = tenureMonthsSaved
        )
    }

    // -------------------------------------------------------------
    // PHASE 2: GOODS & SERVICES TAX (GST) ENGINE
    // -------------------------------------------------------------
    fun calculateGst(
        amount: Double,
        ratePercent: Double,
        isGstInclusive: Boolean,
        isInterState: Boolean = false,
        reverseChargeApplicable: Boolean = false
    ): GstResult {
        return GstEngine.calculateGst(
            amount = amount,
            ratePercent = ratePercent,
            isGstInclusive = isGstInclusive,
            isInterState = isInterState,
            reverseChargeApplicable = reverseChargeApplicable
        )
    }

    // -------------------------------------------------------------
    // PHASE 3: FY 2025–26 CAPITAL GAINS ENGINE
    // -------------------------------------------------------------
    fun calculateCapitalGainsFY2025(
        assetClass: CapitalGainsAssetClass,
        buyPrice: Double,
        sellPrice: Double,
        holdingPeriodMonths: Int,
        transferDateBracket: TransferDateBracket = TransferDateBracket.ON_OR_AFTER_23_JULY_2024,
        fmvAsOn31Jan2018: Double? = null,
        propertyPurchaseYear: String? = null,
        propertySaleYear: String = "2024-25",
        isResidentIndividualOrHuf: Boolean = true,
        applicableSlabRatePercent: Double = 30.0
    ): CapitalGainsFY2025Result {
        return CapitalGainsEngine.calculateCapitalGains(
            assetClass = assetClass,
            buyPrice = buyPrice,
            sellPrice = sellPrice,
            holdingPeriodMonths = holdingPeriodMonths,
            transferDateBracket = transferDateBracket,
            fmvAsOn31Jan2018 = fmvAsOn31Jan2018,
            propertyPurchaseYear = propertyPurchaseYear,
            propertySaleYear = propertySaleYear,
            isResidentIndividualOrHuf = isResidentIndividualOrHuf,
            applicableSlabRatePercent = applicableSlabRatePercent
        )
    }

    fun compareRealEstateGrandfathering(
        buyPrice: Double,
        sellPrice: Double,
        purchaseYear: String = "2015-16",
        saleYear: String = "2024-25",
        isResidentIndividualOrHuf: Boolean = true
    ): RealEstateComparisonResult {
        return CapitalGainsEngine.compareRealEstateGrandfathering(
            buyPrice = buyPrice,
            sellPrice = sellPrice,
            purchaseYear = purchaseYear,
            saleYear = saleYear,
            isResidentIndividualOrHuf = isResidentIndividualOrHuf
        )
    }

    fun calculateLossSetOff(
        stcgGross: Double,
        ltcgGross: Double,
        stclAvailable: Double,
        ltclAvailable: Double
    ): CapitalGainsLossSetOffResult {
        return CapitalGainsEngine.calculateLossSetOff(
            stcgGross = stcgGross,
            ltcgGross = ltcgGross,
            stclAvailable = stclAvailable,
            ltclAvailable = ltclAvailable
        )
    }
}
