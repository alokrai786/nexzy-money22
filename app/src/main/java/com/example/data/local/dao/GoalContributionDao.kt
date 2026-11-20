package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.GoalContributionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GoalContributionDao {

    @Query("SELECT * FROM goal_contributions WHERE goal_id = :goalId ORDER BY contributed_at_epoch_ms DESC")
    fun getContributionsForGoal(goalId: String): Flow<List<GoalContributionEntity>>

    @Query("SELECT * FROM goal_contributions ORDER BY contributed_at_epoch_ms DESC LIMIT :limit")
    fun getRecentContributions(limit: Int = 30): Flow<List<GoalContributionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContribution(contribution: GoalContributionEntity): Long

    @Query("DELETE FROM goal_contributions WHERE id = :id")
    suspend fun deleteContributionById(id: Long)

    @Query("DELETE FROM goal_contributions WHERE goal_id = :goalId")
    suspend fun deleteContributionsForGoal(goalId: String)

    @Query("SELECT SUM(amount) FROM goal_contributions WHERE goal_id = :goalId")
    suspend fun getTotalContributedForGoal(goalId: String): Double?

    @Query("DELETE FROM goal_contributions")
    suspend fun clearAllContributions()
}
