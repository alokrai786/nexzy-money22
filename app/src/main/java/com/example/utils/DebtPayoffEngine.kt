package com.example.utils

import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Represents a single debt obligation.
 */
data class DebtItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val balance: Double,
    val interestRate: Double, // Annual percentage (e.g. 14.5 for 14.5%)
    val minimumPayment: Double
) {
    init {
        require(balance >= 0) { "Debt balance cannot be negative" }
        require(interestRate >= 0) { "Interest rate cannot be negative" }
        require(minimumPayment >= 0) { "Minimum payment cannot be negative" }
    }

    val monthlyInterestRate: Double
        get() = (interestRate / 100.0) / 12.0

    val monthlyInterestAmount: Double
        get() = balance * monthlyInterestRate
}

enum class DebtRepaymentStrategy(val title: String, val shortDesc: String, val iconLabel: String) {
    AVALANCHE(
        title = "Debt Avalanche",
        shortDesc = "Target highest interest rate first • Minimizes total interest paid mathematically",
        iconLabel = "🏔️"
    ),
    SNOWBALL(
        title = "Debt Snowball",
        shortDesc = "Target smallest balance first • Delivers quick psychological wins & momentum",
        iconLabel = "⛄"
    )
}

data class DebtPayoffMilestone(
    val debtId: String,
    val debtName: String,
    val payoffMonth: Int,
    val initialBalance: Double,
    val interestRate: Double,
    val interestPaidOnDebt: Double
)

data class MonthlyDebtSnapshot(
    val month: Int,
    val totalRemainingBalance: Double,
    val totalInterestPaidMonth: Double,
    val totalPrincipalPaidMonth: Double,
    val activeDebtsRemaining: Int
)

data class DebtStrategySimulationResult(
    val strategy: DebtRepaymentStrategy,
    val totalMonths: Int,
    val totalInterestPaid: Double,
    val totalAmountPaid: Double,
    val originalTotalDebt: Double,
    val milestones: List<DebtPayoffMilestone>,
    val monthlySchedule: List<MonthlyDebtSnapshot>,
    val isFeasible: Boolean,
    val warningMessage: String? = null
) {
    val totalYears: Double
        get() = totalMonths / 12.0
}

data class DebtComparisonResult(
    val initialTotalDebt: Double,
    val totalMinimumMonthly: Double,
    val extraMonthlyPayment: Double,
    val totalMonthlyBudget: Double,
    val avalanche: DebtStrategySimulationResult,
    val snowball: DebtStrategySimulationResult,
    val interestSavingsWithAvalanche: Double,
    val monthsDifference: Int,
    val firstSnowballWinMonth: Int?,
    val firstAvalancheWinMonth: Int?,
    val recommendationSummary: String
)

/**
 * Deterministic calculation engine for Debt Avalanche vs Debt Snowball repayment strategies.
 */
object DebtPayoffEngine {

    /**
     * Default realistic Indian credit debts sample for instant onboarding.
     */
    fun getDefaultDebts(): List<DebtItem> {
        return listOf(
            DebtItem(
                id = "credit_card_1",
                name = "Credit Card (HDFC/ICICI)",
                balance = 85000.0,
                interestRate = 42.0, // Standard 3.5% monthly = 42% p.a.
                minimumPayment = 4500.0
            ),
            DebtItem(
                id = "personal_loan_1",
                name = "Personal Loan",
                balance = 250000.0,
                interestRate = 14.5,
                minimumPayment = 7200.0
            ),
            DebtItem(
                id = "car_loan_1",
                name = "Auto / Car Loan",
                balance = 420000.0,
                interestRate = 9.2,
                minimumPayment = 9800.0
            ),
            DebtItem(
                id = "education_loan_1",
                name = "Education Loan (Sec 80E)",
                balance = 180000.0,
                interestRate = 8.5,
                minimumPayment = 3500.0
            )
        )
    }

    /**
     * Simulates debt payoff under the specified strategy.
     */
    fun simulate(
        debts: List<DebtItem>,
        extraMonthlyPayment: Double,
        strategy: DebtRepaymentStrategy,
        maxMonths: Int = 360 // 30 years ceiling to prevent infinite loops
    ): DebtStrategySimulationResult {
        val validDebts = debts.filter { it.balance > 0 }
        val originalTotalDebt = validDebts.sumOf { it.balance }

        if (validDebts.isEmpty()) {
            return DebtStrategySimulationResult(
                strategy = strategy,
                totalMonths = 0,
                totalInterestPaid = 0.0,
                totalAmountPaid = 0.0,
                originalTotalDebt = 0.0,
                milestones = emptyList(),
                monthlySchedule = emptyList(),
                isFeasible = true
            )
        }

        // Deep copy working state for each debt
        class WorkingDebt(
            val id: String,
            val name: String,
            var currentBalance: Double,
            val initialBalance: Double,
            val interestRate: Double,
            val minimumPayment: Double,
            var totalInterestPaid: Double = 0.0,
            var payoffMonth: Int? = null
        )

        val workingDebts = validDebts.map {
            WorkingDebt(
                id = it.id,
                name = it.name,
                currentBalance = it.balance,
                initialBalance = it.balance,
                interestRate = it.interestRate,
                minimumPayment = it.minimumPayment
            )
        }.toMutableList()

        val initialTotalMinimum = workingDebts.sumOf { it.minimumPayment }
        val totalMonthlyBudget = initialTotalMinimum + max(0.0, extraMonthlyPayment)

        val milestones = mutableListOf<DebtPayoffMilestone>()
        val monthlySchedule = mutableListOf<MonthlyDebtSnapshot>()

        var totalInterestPaidAll = 0.0
        var month = 0

        // Check feasibility: if initial interest exceeds total budget, debts will never be paid
        val initialMonthlyInterest = workingDebts.sumOf { it.currentBalance * ((it.interestRate / 100.0) / 12.0) }
        if (totalMonthlyBudget <= initialMonthlyInterest) {
            return DebtStrategySimulationResult(
                strategy = strategy,
                totalMonths = maxMonths,
                totalInterestPaid = initialMonthlyInterest * maxMonths,
                totalAmountPaid = totalMonthlyBudget * maxMonths,
                originalTotalDebt = originalTotalDebt,
                milestones = emptyList(),
                monthlySchedule = emptyList(),
                isFeasible = false,
                warningMessage = "Total monthly payment (₹${totalMonthlyBudget.roundToInt()}) is lower than monthly interest accrued (₹${initialMonthlyInterest.roundToInt()}). Increase monthly allocation to avoid debt spiral."
            )
        }

        while (workingDebts.any { it.currentBalance > 0.01 } && month < maxMonths) {
            month++
            var interestThisMonth = 0.0
            var principalThisMonth = 0.0

            // 1. Accrue monthly interest on active debts
            for (debt in workingDebts) {
                if (debt.currentBalance > 0.01) {
                    val mRate = (debt.interestRate / 100.0) / 12.0
                    val interest = debt.currentBalance * mRate
                    debt.currentBalance += interest
                    debt.totalInterestPaid += interest
                    interestThisMonth += interest
                    totalInterestPaidAll += interest
                }
            }

            var availableBudget = totalMonthlyBudget

            // 2. Pay minimum payments on all active debts
            for (debt in workingDebts) {
                if (debt.currentBalance > 0.01) {
                    val payment = min(debt.currentBalance, debt.minimumPayment)
                    val paid = min(payment, availableBudget)
                    debt.currentBalance -= paid
                    principalThisMonth += paid
                    availableBudget -= paid

                    if (debt.currentBalance <= 0.01 && debt.payoffMonth == null) {
                        debt.currentBalance = 0.0
                        debt.payoffMonth = month
                        milestones.add(
                            DebtPayoffMilestone(
                                debtId = debt.id,
                                debtName = debt.name,
                                payoffMonth = month,
                                initialBalance = debt.initialBalance,
                                interestRate = debt.interestRate,
                                interestPaidOnDebt = debt.totalInterestPaid
                            )
                        )
                    }
                }
            }

            // 3. Allocate remaining budget to the priority debt according to strategy
            while (availableBudget > 0.01 && workingDebts.any { it.currentBalance > 0.01 }) {
                val targetDebt = when (strategy) {
                    DebtRepaymentStrategy.AVALANCHE -> {
                        // Highest interest rate first, then lowest balance
                        workingDebts.filter { it.currentBalance > 0.01 }
                            .maxWithOrNull(compareBy({ it.interestRate }, { -it.currentBalance }))
                    }
                    DebtRepaymentStrategy.SNOWBALL -> {
                        // Smallest balance first, then highest interest rate
                        workingDebts.filter { it.currentBalance > 0.01 }
                            .minWithOrNull(compareBy({ it.currentBalance }, { -it.interestRate }))
                    }
                } ?: break

                val extraPayment = min(targetDebt.currentBalance, availableBudget)
                targetDebt.currentBalance -= extraPayment
                principalThisMonth += extraPayment
                availableBudget -= extraPayment

                if (targetDebt.currentBalance <= 0.01 && targetDebt.payoffMonth == null) {
                    targetDebt.currentBalance = 0.0
                    targetDebt.payoffMonth = month
                    milestones.add(
                        DebtPayoffMilestone(
                            debtId = targetDebt.id,
                            debtName = targetDebt.name,
                            payoffMonth = month,
                            initialBalance = targetDebt.initialBalance,
                            interestRate = targetDebt.interestRate,
                            interestPaidOnDebt = targetDebt.totalInterestPaid
                        )
                    )
                }
            }

            val remainingTotal = workingDebts.sumOf { it.currentBalance }
            val activeCount = workingDebts.count { it.currentBalance > 0.01 }

            monthlySchedule.add(
                MonthlyDebtSnapshot(
                    month = month,
                    totalRemainingBalance = remainingTotal,
                    totalInterestPaidMonth = interestThisMonth,
                    totalPrincipalPaidMonth = principalThisMonth,
                    activeDebtsRemaining = activeCount
                )
            )
        }

        val allCleared = workingDebts.all { it.currentBalance <= 0.01 }

        return DebtStrategySimulationResult(
            strategy = strategy,
            totalMonths = month,
            totalInterestPaid = totalInterestPaidAll,
            totalAmountPaid = originalTotalDebt + totalInterestPaidAll,
            originalTotalDebt = originalTotalDebt,
            milestones = milestones,
            monthlySchedule = monthlySchedule,
            isFeasible = allCleared,
            warningMessage = if (!allCleared) "Debts could not be fully eliminated within $maxMonths months. Consider refinancing or allocating more monthly funds." else null
        )
    }

    /**
     * Compares both Avalanche and Snowball strategies side-by-side.
     */
    fun compareStrategies(
        debts: List<DebtItem>,
        extraMonthlyPayment: Double
    ): DebtComparisonResult {
        val validDebts = debts.filter { it.balance > 0 }
        val initialTotal = validDebts.sumOf { it.balance }
        val totalMin = validDebts.sumOf { it.minimumPayment }
        val totalBudget = totalMin + max(0.0, extraMonthlyPayment)

        val avalanche = simulate(validDebts, extraMonthlyPayment, DebtRepaymentStrategy.AVALANCHE)
        val snowball = simulate(validDebts, extraMonthlyPayment, DebtRepaymentStrategy.SNOWBALL)

        val interestDiff = max(0.0, snowball.totalInterestPaid - avalanche.totalInterestPaid)
        val monthsDiff = snowball.totalMonths - avalanche.totalMonths

        val firstSnowballWin = snowball.milestones.firstOrNull()?.payoffMonth
        val firstAvalancheWin = avalanche.milestones.firstOrNull()?.payoffMonth

        val recommendation = when {
            validDebts.isEmpty() -> "No active debts to analyze."
            interestDiff > 5000.0 && monthsDiff >= 0 -> {
                "Debt Avalanche is recommended: it saves ₹${interestDiff.roundToInt()} in total interest" +
                        if (monthsDiff > 0) " and frees you $monthsDiff months earlier!" else "!"
            }
            firstSnowballWin != null && firstAvalancheWin != null && firstSnowballWin < firstAvalancheWin -> {
                "Debt Snowball gives you your first paid-off victory in Month $firstSnowballWin (vs Month $firstAvalancheWin for Avalanche). " +
                        if (interestDiff < 3000.0) "The interest difference is only ₹${interestDiff.roundToInt()}, making Snowball a great psychological motivator."
                        else "Avalanche saves ₹${interestDiff.roundToInt()} more in interest if you prefer mathematical optimization."
            }
            else -> {
                "Both strategies deliver comparable timelines. Choose Avalanche to mathematically minimize interest paid."
            }
        }

        return DebtComparisonResult(
            initialTotalDebt = initialTotal,
            totalMinimumMonthly = totalMin,
            extraMonthlyPayment = extraMonthlyPayment,
            totalMonthlyBudget = totalBudget,
            avalanche = avalanche,
            snowball = snowball,
            interestSavingsWithAvalanche = interestDiff,
            monthsDifference = monthsDiff,
            firstSnowballWinMonth = firstSnowballWin,
            firstAvalancheWinMonth = firstAvalancheWin,
            recommendationSummary = recommendation
        )
    }
}
