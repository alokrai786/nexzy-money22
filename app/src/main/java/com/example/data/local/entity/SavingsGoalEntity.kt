package com.example.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room entity for user financial savings goals (e.g., Home Down Payment, Vacation, Emergency Fund).
 * Contains indices on category, completion status, and timestamp for rapid offline sorting and filtering.
 */
@Entity(
    tableName = "savings_goals",
    indices = [
        Index(value = ["category"]),
        Index(value = ["is_completed"]),
        Index(value = ["created_at_epoch_ms"], orders = [Index.Order.DESC]),
        Index(value = ["last_updated_epoch_ms"], orders = [Index.Order.DESC])
    ]
)
data class SavingsGoalEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String, // String UUID or unique identifier

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "category")
    val category: String, // Matches GoalCategory enum name: "HOME", "TRAVEL", "EMERGENCY", "VEHICLE", "EDUCATION", "WEDDING", "CUSTOM"

    @ColumnInfo(name = "target_amount")
    val targetAmount: Double,

    @ColumnInfo(name = "current_saved")
    val currentSaved: Double,

    @ColumnInfo(name = "monthly_savings_rate")
    val monthlySavingsRate: Double,

    @ColumnInfo(name = "target_deadline")
    val targetDeadline: String? = null, // e.g., "Dec 2027"

    @ColumnInfo(name = "is_completed")
    val isCompleted: Boolean = false,

    @ColumnInfo(name = "is_pinned")
    val isPinned: Boolean = false,

    @ColumnInfo(name = "created_at_epoch_ms")
    val createdAtEpochMs: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "last_updated_epoch_ms")
    val lastUpdatedEpochMs: Long = System.currentTimeMillis()
)
