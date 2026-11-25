package com.example.utils

import android.content.Context
import android.content.SharedPreferences
import com.example.security.SecurePrefsProvider
import com.example.data.local.AppDatabase
import com.example.data.repository.SavingsGoalRepository
import com.example.model.GoalCategory
import com.example.model.SavingsGoal
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

object SavingsGoalManager {
    private const val PREFS_NAME = "nexzy_money_savings_goals"
    private const val KEY_GOALS_JSON = "saved_goals_json"
    private const val KEY_INITIALIZED = "goals_initialized"

    @Volatile
    private var repositoryInstance: SavingsGoalRepository? = null

    fun getRepository(context: Context): SavingsGoalRepository {
        return repositoryInstance ?: synchronized(this) {
            val db = AppDatabase.getInstance(context)
            val repo = SavingsGoalRepository(db.savingsGoalDao(), db.goalContributionDao())
            repositoryInstance = repo
            repo
        }
    }

    private val DEFAULT_GOALS = listOf(
        SavingsGoal(
            id = "goal_home_downpayment",
            name = "Dream Home Down Payment",
            category = GoalCategory.HOME,
            targetAmount = 2_500_000.0,
            currentSaved = 1_625_000.0,
            monthlySavingsRate = 45_000.0,
            targetDeadline = "Dec 2027"
        ),
        SavingsGoal(
            id = "goal_travel_vacation",
            name = "Europe & Japan Holiday Fund",
            category = GoalCategory.TRAVEL,
            targetAmount = 400_000.0,
            currentSaved = 260_000.0,
            monthlySavingsRate = 20_000.0,
            targetDeadline = "May 2027"
        ),
        SavingsGoal(
            id = "goal_emergency_fund",
            name = "Emergency Buffer (6 Mos)",
            category = GoalCategory.EMERGENCY,
            targetAmount = 600_000.0,
            currentSaved = 510_000.0,
            monthlySavingsRate = 15_000.0,
            targetDeadline = "Nov 2026"
        )
    )

    private fun getPrefs(context: Context): SharedPreferences {
        return SecurePrefsProvider.getSharedPreferences(context, PREFS_NAME)
    }

    fun getGoals(context: Context): List<SavingsGoal> {
        val prefs = getPrefs(context)
        val jsonStr = prefs.getString(KEY_GOALS_JSON, null)
        val isInitialized = prefs.getBoolean(KEY_INITIALIZED, false)
        if (jsonStr == null && !isInitialized) {
            saveGoals(context, DEFAULT_GOALS)
            return DEFAULT_GOALS
        }
        if (jsonStr.isNullOrBlank()) {
            return emptyList()
        }
        return try {
            val jsonArray = JSONArray(jsonStr)
            val goals = mutableListOf<SavingsGoal>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val categoryStr = obj.optString("category", GoalCategory.CUSTOM.name)
                val category = try {
                    GoalCategory.valueOf(categoryStr)
                } catch (e: Exception) {
                    GoalCategory.CUSTOM
                }
                goals.add(
                    SavingsGoal(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        category = category,
                        targetAmount = obj.getDouble("targetAmount"),
                        currentSaved = obj.getDouble("currentSaved"),
                        monthlySavingsRate = obj.getDouble("monthlySavingsRate"),
                        targetDeadline = obj.optString("targetDeadline").takeIf { it.isNotBlank() },
                        createdAtEpochMs = obj.optLong("createdAtEpochMs", System.currentTimeMillis())
                    )
                )
            }
            goals
        } catch (e: Exception) {
            if (!isInitialized) DEFAULT_GOALS else emptyList()
        }
    }

    private fun persistGoalsToPrefs(context: Context, goals: List<SavingsGoal>) {
        val jsonArray = JSONArray()
        for (g in goals) {
            val obj = JSONObject().apply {
                put("id", g.id)
                put("name", g.name)
                put("category", g.category.name)
                put("targetAmount", g.targetAmount)
                put("currentSaved", g.currentSaved)
                put("monthlySavingsRate", g.monthlySavingsRate)
                put("targetDeadline", g.targetDeadline ?: "")
                put("createdAtEpochMs", g.createdAtEpochMs)
            }
            jsonArray.put(obj)
        }
        getPrefs(context).edit()
            .putString(KEY_GOALS_JSON, jsonArray.toString())
            .putBoolean(KEY_INITIALIZED, true)
            .apply()
    }

    fun saveGoals(context: Context, goals: List<SavingsGoal>) {
        persistGoalsToPrefs(context, goals)

        // Sync with Room DB asynchronously
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = getRepository(context)
                for (g in goals) {
                    repo.upsertGoal(g)
                }
            } catch (ignored: Exception) {
            }
        }
    }

    fun upsertGoal(context: Context, goal: SavingsGoal): List<SavingsGoal> {
        val goals = getGoals(context).toMutableList()
        val index = goals.indexOfFirst { it.id == goal.id }
        if (index >= 0) {
            goals[index] = goal
        } else {
            goals.add(0, goal)
        }
        persistGoalsToPrefs(context, goals)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                getRepository(context).upsertGoal(goal)
            } catch (ignored: Exception) {
            }
        }
        return goals
    }

    fun addMoneyToGoal(context: Context, goalId: String, amount: Double, note: String? = null): List<SavingsGoal> {
        if (amount <= 0.0) return getGoals(context)
        val goals = getGoals(context).toMutableList()
        val index = goals.indexOfFirst { it.id == goalId }
        if (index >= 0) {
            val current = goals[index]
            val updated = current.copy(currentSaved = current.currentSaved + amount)
            goals[index] = updated
            persistGoalsToPrefs(context, goals)

            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val repo = getRepository(context)
                    if (repo.getGoalById(goalId) == null) {
                        repo.upsertGoal(current)
                    }
                    repo.addMoneyToGoal(goalId, amount, note)
                } catch (ignored: Exception) {
                }
            }
        }
        return goals
    }

    fun deleteGoal(context: Context, goalId: String): List<SavingsGoal> {
        val goals = getGoals(context).toMutableList()
        goals.removeAll { it.id == goalId }
        persistGoalsToPrefs(context, goals)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                getRepository(context).deleteGoal(goalId)
            } catch (ignored: Exception) {
            }
        }
        return goals
    }
}

