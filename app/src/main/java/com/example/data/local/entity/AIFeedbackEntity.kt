package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * Room entity for locally storing optional Like/Dislike feedback on AI-generated financial analyses.
 * Preserves user privacy: stores zero credentials, accounts, or PII.
 */
@Entity(
    tableName = "ai_feedback",
    indices = [
        Index(value = ["aiResponseId"], unique = false),
        Index(value = ["timestamp"])
    ]
)
data class AIFeedbackEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val aiResponseId: String,
    val rating: String, // "LIKE" or "DISLIKE"
    val selectedReasons: String, // JSON array string or comma-separated reasons
    val comment: String? = null,
    val responseCategory: String = "GENERAL_FINANCE",
    val languageOrVoiceMode: String = "TEXT",
    val appVersion: String = "1.0",
    val timestamp: Long = System.currentTimeMillis(),
    val pseudonymousUserId: String? = null,
    val isSynced: Boolean = false
)
