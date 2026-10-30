package com.example.data.repository

import com.example.data.local.dao.SavedCalculationPlanDao
import com.example.data.local.entity.SavedCalculationPlanEntity
import com.example.model.FireResult
import com.example.model.LoanSwitchResult
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class SavedCalculationPlanRepository(
    private val dao: SavedCalculationPlanDao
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
        val entity = SavedCalculationPlanEntity(
            id = UUID.randomUUID().toString(),
            planType = "FIRE_ENGINE",
            title = title.ifBlank { "FIRE Plan (Target Age $targetFireAge)" },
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
        val entity = SavedCalculationPlanEntity(
            id = UUID.randomUUID().toString(),
            planType = "LOAN_SWITCH",
            title = title.ifBlank { "Loan Switch Plan (${currentRatePercent}% -> ${newRatePercent}%)" },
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
    }

    suspend fun deletePlan(id: String) {
        dao.deletePlanById(id)
    }

    suspend fun deleteAllPlans() {
        dao.deleteAllPlans()
    }
}
