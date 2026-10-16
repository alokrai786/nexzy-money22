package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.SavedCalculationPlanEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedCalculationPlanDao {

    @Query("SELECT * FROM saved_calculation_plans ORDER BY createdAtEpochMs DESC")
    fun getAllPlans(): Flow<List<SavedCalculationPlanEntity>>

    @Query("SELECT * FROM saved_calculation_plans WHERE planType = :type ORDER BY createdAtEpochMs DESC")
    fun getPlansByType(type: String): Flow<List<SavedCalculationPlanEntity>>

    @Query("SELECT * FROM saved_calculation_plans WHERE id = :id")
    fun getPlanById(id: String): Flow<SavedCalculationPlanEntity?>

    @Query("SELECT * FROM saved_calculation_plans WHERE id = :id")
    suspend fun getPlanByIdSync(id: String): SavedCalculationPlanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlan(plan: SavedCalculationPlanEntity)

    @Query("DELETE FROM saved_calculation_plans WHERE id = :id")
    suspend fun deletePlanById(id: String)

    @Query("DELETE FROM saved_calculation_plans")
    suspend fun deleteAllPlans()
}
