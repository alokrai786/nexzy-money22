package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.AIFeedbackEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AIFeedbackDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeedback(feedback: AIFeedbackEntity)

    @Update
    suspend fun updateFeedback(feedback: AIFeedbackEntity)

    @Query("SELECT * FROM ai_feedback WHERE aiResponseId = :aiResponseId LIMIT 1")
    suspend fun getFeedbackForResponse(aiResponseId: String): AIFeedbackEntity?

    @Query("SELECT * FROM ai_feedback ORDER BY timestamp DESC")
    fun getAllFeedbackFlow(): Flow<List<AIFeedbackEntity>>

    @Query("SELECT * FROM ai_feedback ORDER BY timestamp DESC")
    suspend fun getAllFeedbackSync(): List<AIFeedbackEntity>

    @Query("SELECT COUNT(*) FROM ai_feedback WHERE rating = 'LIKE'")
    suspend fun getLikeCount(): Int

    @Query("SELECT COUNT(*) FROM ai_feedback WHERE rating = 'DISLIKE'")
    suspend fun getDislikeCount(): Int

    @Query("SELECT * FROM ai_feedback WHERE isSynced = 0 ORDER BY timestamp ASC")
    suspend fun getUnsyncedFeedback(): List<AIFeedbackEntity>

    @Query("UPDATE ai_feedback SET isSynced = 1 WHERE id IN (:ids)")
    suspend fun markAsSynced(ids: List<String>)

    @Query("DELETE FROM ai_feedback WHERE id = :id")
    suspend fun deleteFeedbackById(id: String)

    @Query("DELETE FROM ai_feedback")
    suspend fun clearAllFeedback()
}
