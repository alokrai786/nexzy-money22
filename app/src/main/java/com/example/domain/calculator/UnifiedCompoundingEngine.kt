package com.example.domain.calculator

import com.example.model.CrorepatiResult
import com.example.model.SipResult
import com.example.model.StepUpSipResult
import com.example.model.YearlyGrowthPoint
import com.example.utils.NexzyRemoteConfig
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Unified Compounding Engine: Consolidates mathematical models for:
 * 1. Regular SIP
 * 2. Step-Up SIP
 * 3. Goal SIP (solves required SIP for any target, including ₹1 Crore / ₹10 Crore)
 * 4. Doubling Time (Rule of 72, 114, 144 + exact logarithmic doubling)
 * 5. Fixed Deposit (Quarterly compounding)
 * 6. Recurring Deposit (Quarterly compounding via Indian bank formula)
 * 7. PPF (7.1% tax-free annual compounding)
 */
object UnifiedCompoundingEngine {

    // ------------------------------------------------------------------------
    // 1. Regular SIP
    // ------------------------------------------------------------------------
    // ------------------------------------------------------------------------
    // 1. Regular SIP
    // ------------------------------------------------------------------------
    fun calculateRegularSip(
        monthlyInvestment: Double,
        annualReturnRate: Double,
        tenureYears: Int,
        isStartOfMonth: Boolean = true
    ): SipResult {
        val p = max(0.0, monthlyInvestment)
        val r = max(0.0, annualReturnRate)
        val t = max(0, tenureYears)

        if (p <= 0.0 || t <= 0) {
            return SipResult(0.0, 0.0, 0.0)
        }

        val i = (r / 100.0) / 12.0
        val n = t * 12

        val ordinaryFv = if (i > 0.0) {
            p * ((1.0 + i).pow(n.toDouble()) - 1.0) / i
        } else {
            p * n
        }

        val totalValue = if (isStartOfMonth && i > 0.0) {
            ordinaryFv * (1.0 + i)
        } else {
            ordinaryFv
        }

        val totalInvested = p * n
        val estReturns = max(0.0, totalValue - totalInvested)

        return SipResult(
            investedAmount = roundTo2(totalInvested),
            estReturns = roundTo2(estReturns),
            totalValue = roundTo2(totalValue)
        )
    }

    // ------------------------------------------------------------------------
    // 2. Step-Up SIP
    // ------------------------------------------------------------------------
    fun calculateStepUpSip(
        initialMonthlyInvestment: Double,
        annualStepUpPercent: Double,
        expectedReturnRate: Double,
        tenureYears: Int,
        isStartOfMonth: Boolean = true
    ): StepUpSipResult {
        val p0 = max(0.0, initialMonthlyInvestment)
        val stepUp = max(0.0, annualStepUpPercent)
        val r = max(0.0, expectedReturnRate)
        val years = max(0, tenureYears)

        if (p0 <= 0.0 || years <= 0) {
            return StepUpSipResult(0.0, 0.0, 0.0, 0.0)
        }

        val monthlyRate = (r / 100.0) / 12.0
        var totalInvested = 0.0
        var accumulatedCorpus = 0.0
        var currentMonthlySip = p0
        var finalSip = p0

        for (year in 1..years) {
            finalSip = currentMonthlySip
            for (month in 1..12) {
                totalInvested += currentMonthlySip
                accumulatedCorpus = if (isStartOfMonth) {
                    (accumulatedCorpus + currentMonthlySip) * (1.0 + monthlyRate)
                } else {
                    accumulatedCorpus * (1.0 + monthlyRate) + currentMonthlySip
                }
            }
            currentMonthlySip *= (1.0 + stepUp / 100.0)
        }

        val estReturns = max(0.0, accumulatedCorpus - totalInvested)

        return StepUpSipResult(
            totalInvested = roundTo2(totalInvested),
            estReturns = roundTo2(estReturns),
            maturityValue = roundTo2(accumulatedCorpus),
            finalMonthlySip = roundTo2(finalSip)
        )
    }

    // ------------------------------------------------------------------------
    // 3. Goal SIP (Solves initial monthly investment needed for target corpus)
    // ------------------------------------------------------------------------
    data class GoalSipResult(
        val targetCorpus: Double,
        val targetYears: Int,
        val requiredMonthlySip: Double,
        val totalInvested: Double,
        val wealthGained: Double,
        val multiplier: Double,
        val annualStepUpPercent: Double,
        val isStartOfMonth: Boolean = true
    )

    fun calculateGoalSip(
        targetCorpus: Double,
        targetYears: Int,
        expectedReturnRate: Double,
        existingSavings: Double = 0.0,
        annualStepUpPercent: Double = 0.0,
        isStartOfMonth: Boolean = true
    ): GoalSipResult {
        val target = max(0.0, targetCorpus)
        val years = max(1, targetYears)
        val r = max(0.0, expectedReturnRate)
        val stepUp = max(0.0, annualStepUpPercent)
        val monthlyRate = (r / 100.0) / 12.0
        val nMonths = years * 12

        // Future value of existing savings
        val fvExisting = existingSavings * (1.0 + monthlyRate).pow(nMonths.toDouble())
        val remainingTarget = max(0.0, target - fvExisting)

        if (remainingTarget <= 0.0) {
            return GoalSipResult(
                targetCorpus = target,
                targetYears = years,
                requiredMonthlySip = 0.0,
                totalInvested = existingSavings,
                wealthGained = 0.0,
                multiplier = 1.0,
                annualStepUpPercent = stepUp,
                isStartOfMonth = isStartOfMonth
            )
        }

        val requiredSip: Double = if (stepUp <= 0.0) {
            if (monthlyRate > 0.0) {
                val baseFactor = ((1.0 + monthlyRate).pow(nMonths.toDouble()) - 1.0) / monthlyRate
                val factor = if (isStartOfMonth) baseFactor * (1.0 + monthlyRate) else baseFactor
                remainingTarget / factor
            } else {
                remainingTarget / nMonths
            }
        } else {
            // Solve numerically for initial SIP with annual step-up
            var low = 1.0
            var high = remainingTarget
            var solved = remainingTarget / nMonths
            for (iter in 1..50) {
                val mid = (low + high) / 2.0
                val testRes = calculateStepUpSip(mid, stepUp, r, years, isStartOfMonth)
                if (testRes.maturityValue >= remainingTarget) {
                    solved = mid
                    high = mid
                } else {
                    low = mid
                }
            }
            solved
        }

        val actualInvested = if (stepUp > 0.0) {
            calculateStepUpSip(requiredSip, stepUp, r, years, isStartOfMonth).totalInvested + existingSavings
        } else {
            (requiredSip * nMonths) + existingSavings
        }

        val wealthGained = max(0.0, target - actualInvested)
        val multiplier = if (actualInvested > 0.0) target / actualInvested else 1.0

        return GoalSipResult(
            targetCorpus = roundTo2(target),
            targetYears = years,
            requiredMonthlySip = roundTo2(requiredSip),
            totalInvested = roundTo2(actualInvested),
            wealthGained = roundTo2(wealthGained),
            multiplier = roundTo2(multiplier),
            annualStepUpPercent = stepUp,
            isStartOfMonth = isStartOfMonth
        )
    }

    // ------------------------------------------------------------------------
    // 4. Doubling Time (Rule 72, 114, 144 & Exact Math)
    // ------------------------------------------------------------------------
    data class DoublingTimeResult(
        val ratePercent: Double,
        val rule72Years: Double,     // Double (2x)
        val rule114Years: Double,    // Triple (3x)
        val rule144Years: Double,    // Quadruple (4x)
        val exactDoublingYears: Double
    )

    fun calculateDoublingTime(returnRatePercent: Double): DoublingTimeResult {
        val r = max(0.1, returnRatePercent)
        val rule72 = 72.0 / r
        val rule114 = 114.0 / r
        val rule144 = 144.0 / r
        val exact = ln(2.0) / ln(1.0 + (r / 100.0))

        return DoublingTimeResult(
            ratePercent = r,
            rule72Years = roundTo2(rule72),
            rule114Years = roundTo2(rule114),
            rule144Years = roundTo2(rule144),
            exactDoublingYears = roundTo2(exact)
        )
    }

    // ------------------------------------------------------------------------
    // 5. Fixed Deposit (Quarterly Compounding)
    // ------------------------------------------------------------------------
    data class FdResult(
        val principal: Double,
        val interestEarned: Double,
        val maturityValue: Double,
        val effectiveAnnualYield: Double
    )

    fun calculateFd(
        principalAmount: Double,
        annualRatePercent: Double,
        tenureYears: Double,
        isSeniorCitizen: Boolean = false
    ): FdResult {
        val p = max(0.0, principalAmount)
        val bonus = if (isSeniorCitizen) 0.50 else 0.0
        val r = max(0.0, annualRatePercent + bonus)
        val t = max(0.0, tenureYears)

        if (p <= 0.0 || t <= 0.0) {
            return FdResult(p, 0.0, p, 0.0)
        }

        // Quarterly compounding: A = P * (1 + r / 400)^(4 * t)
        val compoundFactor = (1.0 + (r / 400.0)).pow(4.0 * t)
        val maturity = p * compoundFactor
        val interest = max(0.0, maturity - p)
        val effectiveYield = if (t > 0.0) ((maturity / p).pow(1.0 / t) - 1.0) * 100.0 else 0.0

        return FdResult(
            principal = roundTo2(p),
            interestEarned = roundTo2(interest),
            maturityValue = roundTo2(maturity),
            effectiveAnnualYield = roundTo2(effectiveYield)
        )
    }

    // ------------------------------------------------------------------------
    // 6. Schedule Generators
    // ------------------------------------------------------------------------
    fun generateSipGrowthSchedule(
        monthlyInvestment: Double,
        annualReturnRate: Double,
        tenureYears: Int
    ): List<YearlyGrowthPoint> {
        val points = mutableListOf<YearlyGrowthPoint>()
        val monthlyRate = (annualReturnRate / 100.0) / 12.0
        var accumulatedValue = 0.0
        var totalInvested = 0.0

        for (year in 1..tenureYears) {
            for (month in 1..12) {
                totalInvested += monthlyInvestment
                accumulatedValue = (accumulatedValue + monthlyInvestment) * (1.0 + monthlyRate)
            }
            val returnsEarned = max(0.0, accumulatedValue - totalInvested)
            points.add(
                YearlyGrowthPoint(
                    year = year,
                    yearLabel = "Yr $year",
                    investedAmount = roundTo2(totalInvested),
                    totalValue = roundTo2(accumulatedValue),
                    returnsEarned = roundTo2(returnsEarned)
                )
            )
        }
        return points
    }

    private fun roundTo2(value: Double): Double {
        return (value * 100.0).roundToInt() / 100.0
    }
}
