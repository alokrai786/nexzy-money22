package com.example.data.repository

import com.example.data.local.dao.AIFeedbackDao
import com.example.data.local.entity.AIFeedbackEntity
import kotlinx.coroutines.flow.Flow

data class FeedbackAnalyticsSummary(
    val totalLikes: Int,
    val totalDislikes: Int,
    val totalFeedback: Int,
    val likeRatio: Float
)

class AIFeedbackRepository(private val dao: AIFeedbackDao) {

    val allFeedback: Flow<List<AIFeedbackEntity>> = dao.getAllFeedbackFlow()

    suspend fun submitFeedback(
        aiResponseId: String,
        rating: String,
        selectedReasons: List<String>,
        comment: String?,
        category: String = "GENERAL_FINANCE",
        voiceMode: String = "TEXT",
        pseudonymousId: String? = null
    ): AIFeedbackEntity {
        val existing = dao.getFeedbackForResponse(aiResponseId)
        val reasonsString = selectedReasons.joinToString(separator = " | ")
        val feedback = if (existing != null) {
            existing.copy(
                rating = rating,
                selectedReasons = reasonsString,
                comment = comment?.trim(),
                responseCategory = category,
                languageOrVoiceMode = voiceMode,
                timestamp = System.currentTimeMillis()
            )
        } else {
            AIFeedbackEntity(
                aiResponseId = aiResponseId,
                rating = rating,
                selectedReasons = reasonsString,
                comment = comment?.trim(),
                responseCategory = category,
                languageOrVoiceMode = voiceMode,
                pseudonymousUserId = pseudonymousId
            )
        }
        dao.insertFeedback(feedback)
        return feedback
    }

    suspend fun getFeedbackForResponse(aiResponseId: String): AIFeedbackEntity? {
        return dao.getFeedbackForResponse(aiResponseId)
    }

    suspend fun getAnalyticsSummary(): FeedbackAnalyticsSummary {
        val likes = dao.getLikeCount()
        val dislikes = dao.getDislikeCount()
        val total = likes + dislikes
        val ratio = if (total > 0) likes.toFloat() / total.toFloat() else 0f
        return FeedbackAnalyticsSummary(
            totalLikes = likes,
            totalDislikes = dislikes,
            totalFeedback = total,
            likeRatio = ratio
        )
    }
}
