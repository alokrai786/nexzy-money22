package com.example.data.repository

import com.example.data.local.dao.SavedCalculationPlanDao
import com.example.data.local.entity.SavedCalculationPlanEntity
import com.example.model.FireResult
import com.example.model.LoanSwitchResult
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class SavedCalculationPlanRepository(
    private val dao: SavedCalculationPlanDao,
    private val historyDao: com.example.data.local.dao.HistoryDao? = null
) {
    val allPlans: Flow<List<SavedCalculationPlanEntity>> = dao.getAllPlans()
    val firePlans: Flow<List<SavedCalculationPlanEntity>> = dao.getPlansByType("FIRE_ENGINE")
    val loanSwitchPlans: Flow<List<SavedCalculationPlanEntity>> = dao.getPlansByType("LOAN_SWITCH")

    fun getPlanById(id: String): Flow<SavedCalculationPlanEntity?> = dao.getPlanById(id)

    suspend fun saveFirePlan(
        title: String,
        currentAge: Int,
        targetFireAge: Int,
        monthlyExpense: Double,
        currentNetWorth: Double,
        monthlySavings: Double,
        safeWithdrawalRate: Double,
        fireResult: FireResult,
        userNotes: String? = null
    ) {
        val planTitle = title.ifBlank { "FIRE Plan (Target Age $targetFireAge)" }
        val entity = SavedCalculationPlanEntity(
            id = UUID.randomUUID().toString(),
            planType = "FIRE_ENGINE",
            title = planTitle,
            userNotes = userNotes,
            currentAge = currentAge,
            targetFireAge = targetFireAge,
            monthlyExpense = monthlyExpense,
            currentNetWorth = currentNetWorth,
            monthlySavings = monthlySavings,
            safeWithdrawalRate = safeWithdrawalRate,
            requiredCorpus = fireResult.standardFireCorpus,
            leanFireCorpus = fireResult.leanFireCorpus,
            fatFireCorpus = fireResult.fatFireCorpus,
            baristaFireCorpus = fireResult.baristaFireCorpus,
            readinessPercent = fireResult.readinessPercent,
            requiredMonthlySavings = fireResult.requiredMonthlySavings,
            isFireAchieved = fireResult.isFireAchieved,
            projectedFireAge = fireResult.projectedFireAge,
            yearsToFire = fireResult.yearsToFire
        )
        dao.insertPlan(entity)

        historyDao?.let { hDao ->
            try {
                val inputs = org.json.JSONObject().apply {
                    put("currentAge", currentAge)
                    put("targetFireAge", targetFireAge)
                    put("monthlyExpense", monthlyExpense)
                    put("currentNetWorth", currentNetWorth)
                    put("monthlySavings", monthlySavings)
                    put("safeWithdrawalRate", safeWithdrawalRate)
                }.toString()
                val summary = org.json.JSONObject().apply {
                    put("Target Corpus", "₹${fireResult.standardFireCorpus.toLong()}")
                    put("Projected Age", "${fireResult.projectedFireAge} yrs")
                    put("Years to FIRE", "${fireResult.yearsToFire} yrs")
                }.toString()
                hDao.insertEntry(
                    com.example.data.local.entity.HistoryEntryEntity(
                        calculatorId = "retirement",
                        mode = "FIRE",
                        title = planTitle,
                        inputsJson = inputs,
                        resultSummaryJson = summary,
                        createdAt = System.currentTimeMillis(),
                        isFavorite = false,
                        isSaved = true
                    )
                )
                hDao.pruneOldEntries(200)
            } catch (e: Exception) {
                // Non-blocking
            }
        }
    }

    suspend fun saveLoanSwitchPlan(
        title: String,
        outstandingPrincipal: Double,
        remainingTenureMonths: Int,
        currentRatePercent: Double,
        newRatePercent: Double,
        switchResult: LoanSwitchResult,
        userNotes: String? = null
    ) {
        val planTitle = title.ifBlank { "Loan Switch Plan (${currentRatePercent}% -> ${newRatePercent}%)" }
        val entity = SavedCalculationPlanEntity(
            id = UUID.randomUUID().toString(),
            planType = "LOAN_SWITCH",
            title = planTitle,
            userNotes = userNotes,
            outstandingPrincipal = outstandingPrincipal,
            remainingTenureMonths = remainingTenureMonths,
            currentRatePercent = currentRatePercent,
            newRatePercent = newRatePercent,
            currentMonthlyEmi = switchResult.currentMonthlyEmi,
            newMonthlyEmi = switchResult.newMonthlyEmi,
            monthlyEmiSavings = switchResult.monthlyEmiSavings,
            grossInterestSavings = switchResult.grossInterestSavings,
            totalSwitchingCost = switchResult.totalSwitchingCost,
            netLifetimeSavings = switchResult.netLifetimeSavings,
            breakevenMonths = switchResult.breakevenMonths,
            isSwitchRecommended = switchResult.isSwitchRecommended,
            recommendationSummary = switchResult.recommendationSummary,
            alternativeTenureMonths = switchResult.alternativeTenureMonths,
            tenureMonthsSaved = switchResult.tenureMonthsSaved
        )
        dao.insertPlan(entity)

        historyDao?.let { hDao ->
            try {
                val inputs = org.json.JSONObject().apply {
                    put("outstandingPrincipal", outstandingPrincipal)
                    put("remainingTenureMonths", remainingTenureMonths)
                    put("currentRatePercent", currentRatePercent)
                    put("newRatePercent", newRatePercent)
                }.toString()
                val summary = org.json.JSONObject().apply {
                    put("EMI Savings", "₹${switchResult.monthlyEmiSavings.toLong()}/mo")
                    put("Net Savings", "₹${switchResult.netLifetimeSavings.toLong()}")
                    put("Breakeven", "${switchResult.breakevenMonths} mos")
                }.toString()
                hDao.insertEntry(
                    com.example.data.local.entity.HistoryEntryEntity(
                        calculatorId = "home_loan_emi",
                        mode = "SWITCH",
                        title = planTitle,
                        inputsJson = inputs,
                        resultSummaryJson = summary,
                        createdAt = System.currentTimeMillis(),
                        isFavorite = false,
                        isSaved = true
                    )
                )
                hDao.pruneOldEntries(200)
            } catch (e: Exception) {
                // Non-blocking
            }
        }
    }

    suspend fun saveGenericPlan(
        planType: String,
        title: String,
        userNotes: String? = null,
        rawResultJson: String? = null
    ) {
        val entity = SavedCalculationPlanEntity(
            id = UUID.randomUUID().toString(),
            planType = planType,
            title = title,
            userNotes = userNotes,
            rawResultJson = rawResultJson
        )
        dao.insertPlan(entity)

        historyDao?.let { hDao ->
            try {
                val calcId = when (planType.lowercase()) {
                    "lumpsum" -> "lumpsum"
                    "ctc_inhand", "salary_hike" -> "ctc_inhand"
                    "rd" -> "fd"
                    "ssy" -> "ssy"
                    "gratuity" -> "gratuity"
                    "bonus" -> "bonus"
                    "stock_profit_loss" -> "stock_profit_loss"
                    "stock_brokerage" -> "stock_brokerage"
                    "dividend_income" -> "dividend_income"
                    else -> planType.lowercase()
                }
                val payload = rawResultJson ?: "{}"
                hDao.insertEntry(
                    com.example.data.local.entity.HistoryEntryEntity(
                        calculatorId = calcId,
                        mode = planType,
                        title = title,
                        inputsJson = payload,
                        resultSummaryJson = payload,
                        createdAt = System.currentTimeMillis(),
                        isFavorite = false,
                        isSaved = true
                    )
                )
                hDao.pruneOldEntries(200)
            } catch (e: Exception) {
                // Non-blocking
            }
        }
    }

    suspend fun deletePlan(id: String) {
        dao.deletePlanById(id)
    }

    suspend fun deleteAllPlans() {
        dao.deleteAllPlans()
    }
}
