package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * Room database entity storing calculation history and user-saved plans.
 * Replaces and subsumes legacy saved calculation scenarios with consolidated
 * calculator IDs, full search capabilities, favoriting, and sharing counts.
 * Uses a String UUID id so reminders.linkedHistoryId (TEXT) matches directly.
 */
@Entity(
    tableName = "history_entry",
    indices = [
        Index(value = ["calculatorId"]),
        Index(value = ["createdAt"]),
        Index(value = ["isFavorite"]),
        Index(value = ["isSaved"]),
        Index(value = ["inputsHash"])
    ]
)
data class HistoryEntryEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val calculatorId: String,
    val mode: String? = null,
    val title: String,
    val inputsJson: String,
    val resultSummaryJson: String,
    val createdAt: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false,
    val isSaved: Boolean = false,
    val shareCount: Int = 0,
    val rulesVersion: String = "TY2026-27",
    val inputsHash: String = ""
)
