package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.SavingsGoalEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SavingsGoalDao {

    @Query("SELECT * FROM savings_goals ORDER BY is_pinned DESC, last_updated_epoch_ms DESC")
    fun getAllGoals(): Flow<List<SavingsGoalEntity>>

    @Query("SELECT * FROM savings_goals WHERE is_completed = 0 ORDER BY is_pinned DESC, last_updated_epoch_ms DESC")
    fun getActiveGoals(): Flow<List<SavingsGoalEntity>>

    @Query("SELECT * FROM savings_goals WHERE is_completed = 1 ORDER BY last_updated_epoch_ms DESC")
    fun getCompletedGoals(): Flow<List<SavingsGoalEntity>>

    @Query("SELECT * FROM savings_goals WHERE category = :category ORDER BY last_updated_epoch_ms DESC")
    fun getGoalsByCategory(category: String): Flow<List<SavingsGoalEntity>>

    @Query("SELECT * FROM savings_goals WHERE id = :id LIMIT 1")
    suspend fun getGoalById(id: String): SavingsGoalEntity?

    @Query("SELECT * FROM savings_goals WHERE id = :id LIMIT 1")
    fun observeGoalById(id: String): Flow<SavingsGoalEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: SavingsGoalEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoals(goals: List<SavingsGoalEntity>)

    @Update
    suspend fun updateGoal(goal: SavingsGoalEntity)

    @Query("UPDATE savings_goals SET current_saved = :newSavedAmount, is_completed = :isCompleted, last_updated_epoch_ms = :timestamp WHERE id = :id")
    suspend fun updateGoalSavings(id: String, newSavedAmount: Double, isCompleted: Boolean, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE savings_goals SET is_pinned = :isPinned WHERE id = :id")
    suspend fun updatePinnedStatus(id: String, isPinned: Boolean)

    @Query("DELETE FROM savings_goals WHERE id = :id")
    suspend fun deleteGoalById(id: String)

    @Query("DELETE FROM savings_goals")
    suspend fun clearAllGoals()

    @Query("SELECT COUNT(*) FROM savings_goals")
    suspend fun getGoalCount(): Int

    @Query("SELECT SUM(current_saved) FROM savings_goals")
    fun getTotalSavedAmount(): Flow<Double?>

    @Query("SELECT SUM(target_amount) FROM savings_goals")
    fun getTotalTargetAmount(): Flow<Double?>
}
