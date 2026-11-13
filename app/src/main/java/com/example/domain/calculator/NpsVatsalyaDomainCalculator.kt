package com.example.domain.calculator

import com.example.model.YearlyGrowthPoint
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.roundToInt

/**
 * Contribution frequency for NPS Vatsalya.
 */
enum class VatsalyaContributionFrequency {
    MONTHLY,
    ANNUAL
}

/**
 * Inputs for NPS Vatsalya calculation.
 */
data class NpsVatsalyaInputs(
    val childAge: Int, // 0 to 17
    val initialDeposit: Double, // Min ₹250 under 2025 Guidelines
    val regularContribution: Double, // Min ₹250/yr under 2025 Guidelines
    val frequency: VatsalyaContributionFrequency = VatsalyaContributionFrequency.MONTHLY,
    val expectedReturnPercent: Double = 10.0, // Assumed annual return rate (illustrative, non-guaranteed)
    val isStepUpEnabled: Boolean = false,
    val annualStepUpPercent: Double = 5.0, // Optional annual increment in contribution
    val currentRulesVersion: String = "PFRDA-VATSALYA-GUIDELINES-2025"
)

/**
 * Scenario projections for Conservative, Moderate, and Optimistic cases.
 * Note: Rates (8%, 10%, 12%) are illustrative benchmarks and do not represent official PFRDA forecasts.
 */
data class VatsalyaScenario(
    val title: String,
    val returnRatePercent: Double,
    val totalInvested: Double,
    val totalCorpusAt18: Double,
    val estimatedReturns: Double,
    val description: String
)

/**
 * Regulatory options and breakdown at age 18 and up to age 21 under PFRDA NPS Vatsalya Guidelines 2025.
 */
data class VatsalyaAge18TransitionInfo(
    val targetAge: Int = 18,
    val yearsToMaturity: Int,
    val allowsFullLumpSum: Boolean, // If corpus < ₹8 Lakh (strictly below ₹8 lakh), 100% lump sum exit permitted
    val mandatoryAnnuityPercent: Double, // At least 20% annuity if corpus >= ₹8 Lakh (0% if < ₹8 Lakh)
    val maxLumpSumPercent: Double, // Up to 80% lump sum if corpus >= ₹8 Lakh (100% if < ₹8 Lakh)
    val estimatedLumpSumAmount: Double,
    val estimatedAnnuityCorpus: Double,
    val continuationNotice: String,
    val exitOptionNotice: String,
    val age21DefaultNotice: String,
    val partialWithdrawalRule: String
)

/**
 * Complete calculation result for NPS Vatsalya.
 */
data class NpsVatsalyaResult(
    val childAge: Int,
    val yearsTo18: Int,
    val totalInvested: Double,
    val totalCorpusAt18: Double,
    val totalGains: Double,
    val assumedReturnPercent: Double,
    val finalAnnualContribution: Double,
    val yearlyGrowthSchedule: List<YearlyGrowthPoint>,
    val conservativeScenario: VatsalyaScenario,
    val moderateScenario: VatsalyaScenario,
    val optimisticScenario: VatsalyaScenario,
    val transitionInfo: VatsalyaAge18TransitionInfo,
    val rulesVersion: String = "PFRDA-VATSALYA-GUIDELINES-2025",
    val statutorySourceDate: String = "PFRDA Guidelines 2025 (Effective 23 February 2026)"
)

/**
 * Mathematical and regulatory domain calculator for NPS Vatsalya scheme.
 * Fully aligned with PFRDA NPS Vatsalya Scheme Guidelines 2025, effective 23 February 2026.
 */
object NpsVatsalyaDomainCalculator {

    // 1. Minimum contribution: ₹250 initial contribution, ₹10 minimum for subsequent contributions, and ₹250 in each financial year
    const val MIN_INITIAL_DEPOSIT = 250.0
    const val MIN_SUBSEQUENT_CONTRIBUTION = 10.0
    const val MIN_ANNUAL_CONTRIBUTION = 250.0

    // 3. Exit at age 18 threshold: Below ₹8 Lakh -> 100% lump sum; ₹8 Lakh or above -> up to 80% lump sum & at least 20% annuity
    const val PFRDA_EXIT_THRESHOLD_LUMPSUM_8L = 800000.0

    /**
     * Validates whether a contribution strategy satisfies PFRDA minimums:
     * - Minimum ₹10 per individual subsequent contribution.
     * - Minimum ₹250 total regular contribution in each financial year.
     *
     * Note on First FY: Under PFRDA rules, the initial contribution (min ₹250) satisfies
     * opening requirements. In a continuing multi-year projection, regular contributions
     * in each subsequent FY must also accumulate to at least ₹250/FY.
     */
    fun validateContribution(
        contribution: Double,
        frequency: VatsalyaContributionFrequency
    ): String? {
        if (contribution < MIN_SUBSEQUENT_CONTRIBUTION) {
            return "Minimum subsequent contribution is ₹${MIN_SUBSEQUENT_CONTRIBUTION.toInt()}"
        }
        val annualTotal = if (frequency == VatsalyaContributionFrequency.MONTHLY) {
            contribution * 12.0
        } else {
            contribution
        }
        if (annualTotal < MIN_ANNUAL_CONTRIBUTION) {
            return "Annual contribution (₹${annualTotal.toInt()}) must meet the ₹${MIN_ANNUAL_CONTRIBUTION.toInt()}/FY statutory minimum"
        }
        return null
    }

    /**
     * Calculates the NPS Vatsalya projections up to age 18.
     * Cash Flow Convention:
     * - Initial deposit is invested at t=0.
     * - Regular contributions (monthly or annual) compound over the remaining years until child turns 18.
     * - Zero return rate is handled safely without division by zero.
     */
    fun calculate(inputs: NpsVatsalyaInputs): NpsVatsalyaResult {
        val safeAge = inputs.childAge.coerceIn(0, 17)
        val yearsTo18 = 18 - safeAge

        val r = inputs.expectedReturnPercent.coerceAtLeast(0.0)
        val initialP = inputs.initialDeposit.coerceAtLeast(0.0)

        // Calculate schedule and total for the user's selected return rate
        val (totalInvested, corpusAt18, schedule, finalAnnualContrib) = simulateGrowth(
            initialDeposit = initialP,
            regularContribution = inputs.regularContribution.coerceAtLeast(0.0),
            frequency = inputs.frequency,
            annualReturnPercent = r,
            isStepUp = inputs.isStepUpEnabled,
            stepUpPercent = inputs.annualStepUpPercent.coerceAtLeast(0.0),
            years = yearsTo18,
            startAge = safeAge
        )

        val totalGains = (corpusAt18 - totalInvested).coerceAtLeast(0.0)

        // Scenario 1: Conservative (Illustrative 8.0% p.a. asset allocation benchmark)
        val (_, consCorpus, _, _) = simulateGrowth(
            initialDeposit = initialP,
            regularContribution = inputs.regularContribution.coerceAtLeast(0.0),
            frequency = inputs.frequency,
            annualReturnPercent = 8.0,
            isStepUp = inputs.isStepUpEnabled,
            stepUpPercent = inputs.annualStepUpPercent.coerceAtLeast(0.0),
            years = yearsTo18,
            startAge = safeAge
        )
        val consScenario = VatsalyaScenario(
            title = "Conservative (8%)",
            returnRatePercent = 8.0,
            totalInvested = totalInvested,
            totalCorpusAt18 = consCorpus,
            estimatedReturns = (consCorpus - totalInvested).coerceAtLeast(0.0),
            description = "Illustrative non-guaranteed benchmark weighted towards Government Securities and Corporate Debt."
        )

        // Scenario 2: Moderate (Illustrative 10.0% p.a. balanced asset allocation benchmark)
        val (_, modCorpus, _, _) = simulateGrowth(
            initialDeposit = initialP,
            regularContribution = inputs.regularContribution.coerceAtLeast(0.0),
            frequency = inputs.frequency,
            annualReturnPercent = 10.0,
            isStepUp = inputs.isStepUpEnabled,
            stepUpPercent = inputs.annualStepUpPercent.coerceAtLeast(0.0),
            years = yearsTo18,
            startAge = safeAge
        )
        val modScenario = VatsalyaScenario(
            title = "Moderate (10%)",
            returnRatePercent = 10.0,
            totalInvested = totalInvested,
            totalCorpusAt18 = modCorpus,
            estimatedReturns = (modCorpus - totalInvested).coerceAtLeast(0.0),
            description = "Illustrative non-guaranteed benchmark with balanced equity and debt lifecycle allocation."
        )

        // Scenario 3: Optimistic (Illustrative 12.0% p.a. equity-oriented benchmark)
        val (_, optCorpus, _, _) = simulateGrowth(
            initialDeposit = initialP,
            regularContribution = inputs.regularContribution.coerceAtLeast(0.0),
            frequency = inputs.frequency,
            annualReturnPercent = 12.0,
            isStepUp = inputs.isStepUpEnabled,
            stepUpPercent = inputs.annualStepUpPercent.coerceAtLeast(0.0),
            years = yearsTo18,
            startAge = safeAge
        )
        val optScenario = VatsalyaScenario(
            title = "Optimistic (12%)",
            returnRatePercent = 12.0,
            totalInvested = totalInvested,
            totalCorpusAt18 = optCorpus,
            estimatedReturns = (optCorpus - totalInvested).coerceAtLeast(0.0),
            description = "Illustrative non-guaranteed benchmark under higher equity allocation (up to statutory 75% Active Choice ceiling)."
        )

        // Regulatory Exit at Age 18 (PFRDA Guidelines 2025):
        // - Corpus below ₹8 Lakh (< ₹8,00,000): full 100% lump-sum withdrawal permitted.
        // - Corpus ₹8 Lakh or above (>= ₹8,00,000): up to 80% lump sum and at least 20% annuity.
        val allowsFullLumpSum = corpusAt18 < PFRDA_EXIT_THRESHOLD_LUMPSUM_8L
        val mandatoryAnnuityPct = if (allowsFullLumpSum) 0.0 else 20.0
        val maxLumpSumPct = if (allowsFullLumpSum) 100.0 else 80.0
        val lumpSumAmount = if (allowsFullLumpSum) corpusAt18 else corpusAt18 * 0.80
        val annuityAmount = if (allowsFullLumpSum) 0.0 else corpusAt18 * 0.20

        val transitionInfo = VatsalyaAge18TransitionInfo(
            targetAge = 18,
            yearsToMaturity = yearsTo18,
            allowsFullLumpSum = allowsFullLumpSum,
            mandatoryAnnuityPercent = mandatoryAnnuityPct,
            maxLumpSumPercent = maxLumpSumPct,
            estimatedLumpSumAmount = roundToTwoDecimals(lumpSumAmount),
            estimatedAnnuityCorpus = roundToTwoDecimals(annuityAmount),
            continuationNotice = "Upon turning 18, fresh KYC and nominee details are required. The subscriber is NOT automatically converted at 18; rather, they may elect to continue in NPS Vatsalya up to age 21, shift their entire corpus to the NPS All Citizen Model (or another applicable model), or exit.",
            exitOptionNotice = if (allowsFullLumpSum) {
                "Because projected corpus (${roundToTwoDecimals(corpusAt18)}) is below ₹8.00 Lakh, full 100% lump-sum withdrawal is permitted upon exit at age 18."
            } else {
                "Because projected corpus (${roundToTwoDecimals(corpusAt18)}) is ₹8.00 Lakh or above, the subscriber may withdraw up to 80% as a lump sum, while at least 20% must be utilized to purchase a pension annuity."
            },
            age21DefaultNotice = "Under the Multiple Schemes Framework, if no continuation, shift, or exit option is actively exercised by age 21, the account will be subject to an applicable automatic shift to a higher-equity scheme designed for young adults.",
            partialWithdrawalRule = "Partial withdrawals are permitted up to 25% of the subscriber's own contributions (excluding returns/gains) after a minimum 3-year lock-in period. A maximum of 2 withdrawals are permitted before age 18, and 2 additional withdrawals are permitted between ages 18 and 21, strictly for PFRDA-specified purposes (e.g., higher education, specified critical illnesses, or disability exceeding 75%)."
        )

        return NpsVatsalyaResult(
            childAge = safeAge,
            yearsTo18 = yearsTo18,
            totalInvested = totalInvested,
            totalCorpusAt18 = corpusAt18,
            totalGains = totalGains,
            assumedReturnPercent = r,
            finalAnnualContribution = finalAnnualContrib,
            yearlyGrowthSchedule = schedule,
            conservativeScenario = consScenario,
            moderateScenario = modScenario,
            optimisticScenario = optScenario,
            transitionInfo = transitionInfo,
            rulesVersion = inputs.currentRulesVersion,
            statutorySourceDate = "PFRDA Guidelines 2025 (Effective 23 February 2026)"
        )
    }

    /**
     * Simulates year-by-year compounding with step-up.
     * Cash-flow convention:
     * - Monthly: 12 monthly installments made at the start of each month (Annuity Due).
     * - Annual: 1 annual investment made at the beginning of each year.
     * - Step-up: Contribution amount increases each year by stepUpPercent.
     * - Zero return rate handled safely without division by zero.
     */
    private fun simulateGrowth(
        initialDeposit: Double,
        regularContribution: Double,
        frequency: VatsalyaContributionFrequency,
        annualReturnPercent: Double,
        isStepUp: Boolean,
        stepUpPercent: Double,
        years: Int,
        startAge: Int
    ): SimulationData {
        if (years <= 0) {
            val schedule = listOf(
                YearlyGrowthPoint(
                    year = 0,
                    yearLabel = "Age $startAge",
                    investedAmount = initialDeposit,
                    totalValue = initialDeposit,
                    returnsEarned = 0.0
                )
            )
            return SimulationData(initialDeposit, initialDeposit, schedule, regularContribution)
        }

        val rate = annualReturnPercent / 100.0
        var currentBalance = initialDeposit
        var cumulativeInvested = initialDeposit

        val schedule = mutableListOf<YearlyGrowthPoint>()
        schedule.add(
            YearlyGrowthPoint(
                year = 0,
                yearLabel = "Age $startAge (Start)",
                investedAmount = cumulativeInvested,
                totalValue = currentBalance,
                returnsEarned = 0.0
            )
        )

        var annualBaseContrib = if (frequency == VatsalyaContributionFrequency.MONTHLY) {
            regularContribution * 12.0
        } else {
            regularContribution
        }

        var currentAnnualContrib = annualBaseContrib

        for (yr in 1..years) {
            val childAgeInYear = startAge + yr

            if (annualReturnPercent == 0.0) {
                // Zero-return edge case: No division by zero, exact summation
                currentBalance += currentAnnualContrib
                cumulativeInvested += currentAnnualContrib
            } else {
                if (frequency == VatsalyaContributionFrequency.ANNUAL) {
                    // Annual contribution made at beginning of year:
                    // (Balance + Contrib) * (1 + rate)
                    currentBalance = (currentBalance + currentAnnualContrib) * (1.0 + rate)
                    cumulativeInvested += currentAnnualContrib
                } else {
                    // Monthly contribution: 12 installments of (currentAnnualContrib / 12)
                    val monthlyContrib = currentAnnualContrib / 12.0
                    val monthlyRate = rate / 12.0

                    // Compound initial balance over the full 12 months
                    currentBalance *= (1.0 + rate)

                    // Future value of 12 monthly contributions made at start of each month (Annuity Due)
                    // FV = P * (( (1 + i)^12 - 1 ) / i) * (1 + i)
                    val monthlyFv = monthlyContrib * (((Math.pow(1.0 + monthlyRate, 12.0) - 1.0) / monthlyRate) * (1.0 + monthlyRate))
                    currentBalance += monthlyFv
                    cumulativeInvested += currentAnnualContrib
                }
            }

            val returnsSoFar = (currentBalance - cumulativeInvested).coerceAtLeast(0.0)
            schedule.add(
                YearlyGrowthPoint(
                    year = yr,
                    yearLabel = "Age $childAgeInYear",
                    investedAmount = roundToTwoDecimals(cumulativeInvested),
                    totalValue = roundToTwoDecimals(currentBalance),
                    returnsEarned = roundToTwoDecimals(returnsSoFar)
                )
            )

            // Step up contribution for subsequent years if enabled
            if (isStepUp && yr < years && stepUpPercent > 0.0) {
                currentAnnualContrib *= (1.0 + stepUpPercent / 100.0)
            }
        }

        return SimulationData(
            totalInvested = roundToTwoDecimals(cumulativeInvested),
            corpusAt18 = roundToTwoDecimals(currentBalance),
            schedule = schedule,
            finalAnnualContribution = roundToTwoDecimals(currentAnnualContrib)
        )
    }

    /**
     * Generates a CSV report containing the NPS Vatsalya summary metrics,
     * illustrative scenario projections, and year-by-year accumulation schedule.
     */
    fun buildSummaryCsv(
        inputs: NpsVatsalyaInputs,
        result: NpsVatsalyaResult,
        selectedScenarioLabel: String = "Assumed (${result.assumedReturnPercent.roundToInt()}%)",
        activeCorpus: Double = result.totalCorpusAt18,
        activeGains: Double = result.totalGains
    ): String {
        val allowsFullLumpSum = activeCorpus < PFRDA_EXIT_THRESHOLD_LUMPSUM_8L
        val maxLumpSum = if (allowsFullLumpSum) activeCorpus else roundToTwoDecimals(activeCorpus * 0.80)
        val minAnnuity = if (allowsFullLumpSum) 0.0 else roundToTwoDecimals(activeCorpus * 0.20)
        val exitRuleText = if (allowsFullLumpSum) {
            "100% Full Lump Sum Permitted (< 800000)"
        } else {
            "Up to 80% Lump Sum / At least 20% Annuity (>= 800000)"
        }

        val sb = StringBuilder()
        fun appendRow(vararg cols: String) {
            sb.append(cols.joinToString(",") { csvEscape(it) }).append('\n')
        }

        appendRow("NPS Vatsalya Summary Report", "")
        appendRow("Rules Version", result.rulesVersion)
        appendRow("Statutory Source", result.statutorySourceDate)
        appendRow("Child Current Age (Years)", result.childAge.toString())
        appendRow("Investment Horizon (Years to Age 18)", result.yearsTo18.toString())
        appendRow("Initial Opening Deposit (INR)", formatCsvAmount(inputs.initialDeposit))
        appendRow("Regular Contribution (INR)", formatCsvAmount(inputs.regularContribution))
        appendRow("Contribution Frequency", inputs.frequency.name)
        appendRow("Annual Step-Up Enabled", if (inputs.isStepUpEnabled) "Yes" else "No")
        appendRow("Annual Step-Up Rate (%)", if (inputs.isStepUpEnabled) formatCsvAmount(inputs.annualStepUpPercent) else "0.00")
        appendRow("Selected Scenario", selectedScenarioLabel)
        appendRow("Total Guardian Contribution (INR)", formatCsvAmount(result.totalInvested))
        appendRow("Estimated Wealth Gain (INR)", formatCsvAmount(activeGains))
        appendRow("Projected Corpus at Age 18 (INR)", formatCsvAmount(activeCorpus))
        appendRow("Final Annual Contribution (INR)", formatCsvAmount(result.finalAnnualContribution))
        appendRow("Exit Rule at Age 18", exitRuleText)
        appendRow("Estimated Max Lump Sum at Exit (INR)", formatCsvAmount(maxLumpSum))
        appendRow("Estimated Mandatory Annuity Corpus (INR)", formatCsvAmount(minAnnuity))

        sb.append('\n')
        appendRow("Illustrative Scenario Comparison", "Return (%)", "Total Invested (INR)", "Estimated Returns (INR)", "Corpus at Age 18 (INR)")
        listOf(result.conservativeScenario, result.moderateScenario, result.optimisticScenario).forEach { scenario ->
            appendRow(
                scenario.title,
                formatCsvAmount(scenario.returnRatePercent),
                formatCsvAmount(scenario.totalInvested),
                formatCsvAmount(scenario.estimatedReturns),
                formatCsvAmount(scenario.totalCorpusAt18)
            )
        }

        sb.append('\n')
        appendRow("Year", "Milestone", "Invested (INR)", "Corpus Value (INR)", "Returns Earned (INR)")
        result.yearlyGrowthSchedule.forEach { point ->
            appendRow(
                point.year.toString(),
                point.yearLabel,
                formatCsvAmount(point.investedAmount),
                formatCsvAmount(point.totalValue),
                formatCsvAmount(point.returnsEarned)
            )
        }

        return sb.toString()
    }

    private fun formatCsvAmount(value: Double): String {
        return BigDecimal(value).setScale(2, RoundingMode.HALF_UP).toPlainString()
    }

    private fun csvEscape(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuotes) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    private fun roundToTwoDecimals(value: Double): Double {
        return BigDecimal(value).setScale(2, RoundingMode.HALF_UP).toDouble()
    }

    private data class SimulationData(
        val totalInvested: Double,
        val corpusAt18: Double,
        val schedule: List<YearlyGrowthPoint>,
        val finalAnnualContribution: Double
    )
}
