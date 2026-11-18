package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector
import kotlin.math.ceil
import kotlin.math.roundToInt

enum class GoalCategory(
    val title: String,
    val defaultTarget: Double,
    val defaultMonthly: Double
) {
    HOME("Dream Home Down Payment", 2_500_000.0, 45_000.0),
    TRAVEL("Travel & Vacation", 350_000.0, 20_000.0),
    EMERGENCY("Emergency Buffer (6 Mos)", 600_000.0, 15_000.0),
    VEHICLE("Car Upgrade / Purchase", 800_000.0, 25_000.0),
    EDUCATION("Higher Education / Upskilling", 500_000.0, 20_000.0),
    WEDDING("Wedding & Family Milestone", 1_200_000.0, 30_000.0),
    CUSTOM("Custom Target", 500_000.0, 15_000.0);

    val icon: ImageVector
        get() = when (this) {
            HOME -> Icons.Default.Home
            TRAVEL -> Icons.Default.Flight
            EMERGENCY -> Icons.Default.Shield
            VEHICLE -> Icons.Default.DirectionsCar
            EDUCATION -> Icons.Default.School
            WEDDING -> Icons.Default.Celebration
            CUSTOM -> Icons.Default.EmojiEvents
        }
}

data class SavingsGoal(
    val id: String,
    val name: String,
    val category: GoalCategory,
    val targetAmount: Double,
    val currentSaved: Double,
    val monthlySavingsRate: Double,
    val targetDeadline: String? = null,
    val createdAtEpochMs: Long = System.currentTimeMillis()
) {
    val progressRatio: Float
        get() = if (targetAmount > 0) (currentSaved / targetAmount).toFloat().coerceIn(0f, 1f) else 0f

    val progressPercent: Int
        get() = (progressRatio * 100).roundToInt()

    val remainingAmount: Double
        get() = (targetAmount - currentSaved).coerceAtLeast(0.0)

    val isCompleted: Boolean
        get() = targetAmount > 0.0 && currentSaved >= targetAmount

    val monthsToReachGoal: Int?
        get() = if (isCompleted) 0
        else if (monthlySavingsRate > 0) ceil(remainingAmount / monthlySavingsRate).toInt()
        else null

    val timeEstimateLabel: String
        get() {
            if (isCompleted) return "Goal Achieved! 🎉"
            val months = monthsToReachGoal ?: return "Set monthly rate"
            val years = months / 12
            val remMonths = months % 12
            val yrUnit = if (years == 1) "yr" else "yrs"
            val moUnit = if (remMonths == 1) "mo" else "mos"
            return when {
                years > 0 && remMonths > 0 -> "$years $yrUnit $remMonths $moUnit left"
                years > 0 -> "$years year${if (years > 1) "s" else ""} left"
                else -> "$months month${if (months > 1) "s" else ""} left"
            }
        }

    fun calculateMonthsWithBoost(extraMonthly: Double): Int? {
        val boostedRate = monthlySavingsRate + extraMonthly
        if (boostedRate <= 0) return null
        return ceil(remainingAmount / boostedRate).toInt()
    }
}
