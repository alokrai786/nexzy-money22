package com.example.data.repository

import com.example.data.local.dao.GoalContributionDao
import com.example.data.local.dao.SavingsGoalDao
import com.example.data.local.entity.GoalContributionEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.model.GoalCategory
import com.example.model.SavingsGoal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Repository abstracting offline-persisted savings goals and milestone deposits.
 */
class SavingsGoalRepository(
    private val goalDao: SavingsGoalDao,
    private val contributionDao: GoalContributionDao
) {

    val allGoals: Flow<List<SavingsGoal>> = goalDao.getAllGoals().map { entities ->
        entities.map { it.toDomainModel() }
    }

    val activeGoals: Flow<List<SavingsGoal>> = goalDao.getActiveGoals().map { entities ->
        entities.map { it.toDomainModel() }
    }

    val completedGoals: Flow<List<SavingsGoal>> = goalDao.getCompletedGoals().map { entities ->
        entities.map { it.toDomainModel() }
    }

    val totalSavedAmount: Flow<Double> = goalDao.getTotalSavedAmount().map { it ?: 0.0 }
    val totalTargetAmount: Flow<Double> = goalDao.getTotalTargetAmount().map { it ?: 0.0 }

    suspend fun getGoalById(id: String): SavingsGoal? {
        return goalDao.getGoalById(id)?.toDomainModel()
    }

    fun observeGoalById(id: String): Flow<SavingsGoal?> {
        return goalDao.observeGoalById(id).map { it?.toDomainModel() }
    }

    fun getContributionsForGoal(goalId: String): Flow<List<GoalContributionEntity>> {
        return contributionDao.getContributionsForGoal(goalId)
    }

    suspend fun upsertGoal(goal: SavingsGoal) {
        val entity = goal.toEntity()
        goalDao.insertGoal(entity)
    }

    suspend fun addMoneyToGoal(goalId: String, amount: Double, note: String? = null) {
        val existing = goalDao.getGoalById(goalId) ?: return
        val newSaved = existing.currentSaved + amount
        val isCompleted = newSaved >= existing.targetAmount
        goalDao.updateGoalSavings(
            id = goalId,
            newSavedAmount = newSaved,
            isCompleted = isCompleted,
            timestamp = System.currentTimeMillis()
        )
        // Record contribution entry
        contributionDao.insertContribution(
            GoalContributionEntity(
                goalId = goalId,
                amount = amount,
                note = note ?: "Savings addition",
                contributedAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun togglePinGoal(goalId: String, isPinned: Boolean) {
        goalDao.updatePinnedStatus(goalId, isPinned)
    }

    suspend fun deleteGoal(goalId: String) {
        goalDao.deleteGoalById(goalId)
    }

    suspend fun clearAll() {
        goalDao.clearAllGoals()
    }

    private fun SavingsGoalEntity.toDomainModel(): SavingsGoal {
        val categoryEnum = try {
            GoalCategory.valueOf(category)
        } catch (e: Exception) {
            GoalCategory.CUSTOM
        }
        return SavingsGoal(
            id = id,
            name = name,
            category = categoryEnum,
            targetAmount = targetAmount,
            currentSaved = currentSaved,
            monthlySavingsRate = monthlySavingsRate,
            targetDeadline = targetDeadline,
            createdAtEpochMs = createdAtEpochMs
        )
    }

    private fun SavingsGoal.toEntity(): SavingsGoalEntity {
        return SavingsGoalEntity(
            id = id,
            name = name,
            category = category.name,
            targetAmount = targetAmount,
            currentSaved = currentSaved,
            monthlySavingsRate = monthlySavingsRate,
            targetDeadline = targetDeadline,
            isCompleted = currentSaved >= targetAmount,
            createdAtEpochMs = createdAtEpochMs,
            lastUpdatedEpochMs = System.currentTimeMillis()
        )
    }
}
