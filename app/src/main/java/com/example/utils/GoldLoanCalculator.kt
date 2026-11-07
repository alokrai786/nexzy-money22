package com.example.utils

import com.example.model.GoldLoanCalculationInput
import com.example.model.GoldLoanCalculationResult
import com.example.model.GoldLoanRepaymentScheduleItem
import com.example.model.GoldLoanRepaymentType
import com.example.model.GoldPurity
import com.example.model.LenderScenarioComparison
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

object GoldLoanCalculator {

    /**
     * Regulatory ceiling on Loan-to-Value as mandated by the Reserve Bank of India (RBI).
     * RBI Master Direction caps gold loan LTV at 75% of collateral value for banks and NBFCs
     * (RBI/2013-14/435 DNBS.CC.PD.No.365/03.10.01/2013-14 and subsequent consolidated Master Directions).
     */
    const val RBI_MAX_LTV_PERCENT = 75.0

    /**
     * RBI Bullet Repayment Scheme statutory caps:
     * - Maximum tenure permitted is 12 months (RBI Circular DBOD.No.Dir.BC.97/13.03.00/2013-14).
     * - Maximum loan amount ceiling is ₹4.0 Lakhs (raised under RBI Circular DOR.CRE.REC.40/07.10.002/2023-24).
     */
    const val RBI_BULLET_MAX_TENURE_MONTHS = 12
    const val RBI_BULLET_MAX_LOAN_AMOUNT = 400000.0

    /**
     * Calculates gold loan eligibility, maximum permissible borrowing under RBI regulations,
     * monthly EMI / interest installments, total borrowing cost, and repayment amortization schedule.
     */
    fun calculateGoldLoan(input: GoldLoanCalculationInput): GoldLoanCalculationResult {
        val grossWeight = max(0.0, input.grossWeightGrams)
        val stoneDeduction = max(0.0, min(input.stoneDeductionGrams, grossWeight))
        val netGoldWeight = max(0.0, grossWeight - stoneDeduction)

        // Effective rate per gram based on selected purity against 24K benchmark
        val purityMultiplier = when (input.purity) {
            GoldPurity.K24 -> 1.0
            GoldPurity.K22 -> 22.0 / 24.0
            GoldPurity.K18 -> 18.0 / 24.0
            GoldPurity.K14 -> 14.0 / 24.0
        }
        val effectiveRatePerGram = max(0.0, input.referenceGoldRatePerGram) * purityMultiplier
        val collateralValuation = netGoldWeight * effectiveRatePerGram

        // Enforce RBI regulatory maximum LTV cap (75%)
        val requestedLtv = max(0.0, input.ltvPercent)
        val isRbiCompliant = requestedLtv <= RBI_MAX_LTV_PERCENT
        val effectiveLtv = min(requestedLtv, RBI_MAX_LTV_PERCENT)

        val maxEligibleLoanAmount = collateralValuation * (effectiveLtv / 100.0)
        val desiredLoan = max(0.0, input.desiredLoanAmount)
        val approvedLoanAmount = if (desiredLoan > 0) min(maxEligibleLoanAmount, desiredLoan) else maxEligibleLoanAmount

        val tenure = max(1, input.tenureMonths)
        val annualRate = max(0.0, input.annualInterestRatePercent)
        val monthlyRate = (annualRate / 100.0) / 12.0

        var monthlyInstallmentOrInterest = 0.0
        var totalInterestPayable = 0.0
        var totalRepaymentAmount = 0.0
        val schedule = mutableListOf<GoldLoanRepaymentScheduleItem>()

        val isBulletScheme = input.repaymentType == GoldLoanRepaymentType.BULLET_REPAYMENT
        val isBulletTenureCompliant = !isBulletScheme || tenure <= RBI_BULLET_MAX_TENURE_MONTHS
        val isBulletAmountCompliant = !isBulletScheme || approvedLoanAmount <= RBI_BULLET_MAX_LOAN_AMOUNT
        val isRbiBulletCompliant = isBulletTenureCompliant && isBulletAmountCompliant
        val bulletNote = when {
            !isBulletScheme -> null
            !isBulletTenureCompliant && !isBulletAmountCompliant ->
                "RBI Directive: Bullet Repayment capped at 12M tenure and ₹4 Lakhs ceiling (RBI/2023-24/66)."
            !isBulletTenureCompliant ->
                "RBI Directive: Bullet Repayment scheme capped at maximum 12 months tenure."
            !isBulletAmountCompliant ->
                "RBI Directive: Bullet Repayment scheme capped at maximum loan of ₹4,00,000."
            else -> null
        }

        when (input.repaymentType) {
            GoldLoanRepaymentType.REGULAR_EMI -> {
                if (approvedLoanAmount > 0) {
                    if (monthlyRate > 0) {
                        val factor = (1.0 + monthlyRate).pow(tenure.toDouble())
                        monthlyInstallmentOrInterest = approvedLoanAmount * (monthlyRate * factor) / (factor - 1.0)
                        totalRepaymentAmount = monthlyInstallmentOrInterest * tenure
                        totalInterestPayable = totalRepaymentAmount - approvedLoanAmount

                        var balance = approvedLoanAmount
                        for (month in 1..tenure) {
                            val interestForMonth = balance * monthlyRate
                            val principalForMonth = monthlyInstallmentOrInterest - interestForMonth
                            balance = max(0.0, balance - principalForMonth)
                            schedule.add(
                                GoldLoanRepaymentScheduleItem(
                                    month = month,
                                    principalPaid = principalForMonth,
                                    interestPaid = interestForMonth,
                                    totalMonthlyPayment = monthlyInstallmentOrInterest,
                                    remainingBalance = balance
                                )
                            )
                        }
                    } else {
                        monthlyInstallmentOrInterest = approvedLoanAmount / tenure.toDouble()
                        totalRepaymentAmount = approvedLoanAmount
                        totalInterestPayable = 0.0
                    }
                }
            }

            GoldLoanRepaymentType.BULLET_REPAYMENT -> {
                // RBI allows bullet repayment for tenures up to 12 months and loans up to ₹4 Lakhs
                if (approvedLoanAmount > 0) {
                    // Simple interest computation for bullet schemes as per RBI guidelines
                    totalInterestPayable = approvedLoanAmount * (annualRate / 100.0) * (tenure / 12.0)
                    totalRepaymentAmount = approvedLoanAmount + totalInterestPayable
                    monthlyInstallmentOrInterest = 0.0 // Lump-sum at maturity

                    for (month in 1..tenure) {
                        val isFinalMonth = month == tenure
                        schedule.add(
                            GoldLoanRepaymentScheduleItem(
                                month = month,
                                principalPaid = if (isFinalMonth) approvedLoanAmount else 0.0,
                                interestPaid = if (isFinalMonth) totalInterestPayable else 0.0,
                                totalMonthlyPayment = if (isFinalMonth) totalRepaymentAmount else 0.0,
                                remainingBalance = if (isFinalMonth) 0.0 else approvedLoanAmount
                            )
                        )
                    }
                }
            }

            GoldLoanRepaymentType.MONTHLY_INTEREST_ONLY -> {
                if (approvedLoanAmount > 0) {
                    val monthlyInterest = approvedLoanAmount * monthlyRate
                    monthlyInstallmentOrInterest = monthlyInterest
                    totalInterestPayable = monthlyInterest * tenure
                    totalRepaymentAmount = approvedLoanAmount + totalInterestPayable

                    for (month in 1..tenure) {
                        val isFinalMonth = month == tenure
                        schedule.add(
                            GoldLoanRepaymentScheduleItem(
                                month = month,
                                principalPaid = if (isFinalMonth) approvedLoanAmount else 0.0,
                                interestPaid = monthlyInterest,
                                totalMonthlyPayment = if (isFinalMonth) approvedLoanAmount + monthlyInterest else monthlyInterest,
                                remainingBalance = if (isFinalMonth) 0.0 else approvedLoanAmount
                            )
                        )
                    }
                }
            }
        }

        val processingFeeBd = java.math.BigDecimal.valueOf(approvedLoanAmount)
            .multiply(java.math.BigDecimal.valueOf(max(0.0, input.processingFeePercent)))
            .divide(java.math.BigDecimal(100), 2, java.math.RoundingMode.HALF_UP)

        val gstResult = com.example.domain.calculator.FinanceEngine.calculateGst(
            amount = processingFeeBd,
            ratePercent = NexzyRemoteConfig.gstRateServices,
            isGstInclusive = false
        )
        val processingFee = processingFeeBd.toDouble()
        val processingFeeGst = gstResult.totalGstAmountBd.toDouble()
        val totalBorrowingCost = java.math.BigDecimal.valueOf(totalInterestPayable)
            .add(processingFeeBd)
            .add(gstResult.totalGstAmountBd)
            .setScale(2, java.math.RoundingMode.HALF_UP)
            .toDouble()
        val collateralSafetyMargin = max(0.0, collateralValuation - approvedLoanAmount)
        val effectiveLtvAchieved = if (collateralValuation > 0) (approvedLoanAmount / collateralValuation) * 100.0 else 0.0

        return GoldLoanCalculationResult(
            grossGoldWeightGrams = grossWeight,
            netGoldWeightGrams = netGoldWeight,
            collateralValuation = collateralValuation,
            maxEligibleLoanAmount = maxEligibleLoanAmount,
            approvedLoanAmount = approvedLoanAmount,
            monthlyInstallmentOrInterest = monthlyInstallmentOrInterest,
            totalInterestPayable = totalInterestPayable,
            totalRepaymentAmount = totalRepaymentAmount,
            processingFeeAmount = processingFee,
            processingFeeGstAmount = processingFeeGst,
            totalBorrowingCost = totalBorrowingCost,
            collateralSafetyMargin = collateralSafetyMargin,
            effectiveLtvPercent = effectiveLtvAchieved,
            isRbiLtvCompliant = isRbiCompliant,
            isRbiBulletCompliant = isRbiBulletCompliant,
            bulletComplianceNote = bulletNote,
            repaymentSchedule = schedule
        )
    }

    /**
     * Compares two gold loan lender offerings (e.g., PSU Bank at 9.25% vs NBFC at 11.5%).
     */
    fun compareLenderScenarios(
        lenderAName: String,
        inputA: GoldLoanCalculationInput,
        lenderBName: String,
        inputB: GoldLoanCalculationInput
    ): LenderScenarioComparison {
        val resultA = calculateGoldLoan(inputA)
        val resultB = calculateGoldLoan(inputB)

        val diffCost = abs(resultA.totalBorrowingCost - resultB.totalBorrowingCost)
        val recommended = when {
            resultA.totalBorrowingCost < resultB.totalBorrowingCost -> lenderAName
            resultB.totalBorrowingCost < resultA.totalBorrowingCost -> lenderBName
            else -> "Both Competitive"
        }

        return LenderScenarioComparison(
            lenderAName = lenderAName,
            lenderBName = lenderBName,
            lenderAEmi = resultA.monthlyInstallmentOrInterest,
            lenderBEmi = resultB.monthlyInstallmentOrInterest,
            lenderATotalCost = resultA.totalBorrowingCost,
            lenderBTotalCost = resultB.totalBorrowingCost,
            netDifference = diffCost,
            recommendedLender = recommended
        )
    }
}
