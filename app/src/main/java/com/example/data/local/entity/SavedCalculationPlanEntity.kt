package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * Room database entity storing user-saved financial calculation scenarios
 * from the FIRE Number Engine and Loan Switcher for offline comparison.
 */
@Entity(tableName = "saved_calculation_plans")
data class SavedCalculationPlanEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val planType: String, // "FIRE_ENGINE" or "LOAN_SWITCH"
    val title: String,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val userNotes: String? = null,

    // --- FIRE Engine Fields ---
    val currentAge: Int? = null,
    val targetFireAge: Int? = null,
    val monthlyExpense: Double? = null,
    val currentNetWorth: Double? = null,
    val monthlySavings: Double? = null,
    val safeWithdrawalRate: Double? = null,
    val requiredCorpus: Double? = null,
    val leanFireCorpus: Double? = null,
    val fatFireCorpus: Double? = null,
    val baristaFireCorpus: Double? = null,
    val readinessPercent: Int? = null,
    val requiredMonthlySavings: Double? = null,
    val isFireAchieved: Boolean? = null,
    val projectedFireAge: Int? = null,
    val yearsToFire: Double? = null,

    // --- Loan Switcher Fields ---
    val outstandingPrincipal: Double? = null,
    val remainingTenureMonths: Int? = null,
    val currentRatePercent: Double? = null,
    val newRatePercent: Double? = null,
    val currentMonthlyEmi: Double? = null,
    val newMonthlyEmi: Double? = null,
    val monthlyEmiSavings: Double? = null,
    val grossInterestSavings: Double? = null,
    val totalSwitchingCost: Double? = null,
    val netLifetimeSavings: Double? = null,
    val breakevenMonths: Int? = null,
    val isSwitchRecommended: Boolean? = null,
    val recommendationSummary: String? = null,
    val alternativeTenureMonths: Int? = null,
    val tenureMonthsSaved: Int? = null,

    // Serialized payload for complete scenario inspection
    val rawResultJson: String? = null
)
