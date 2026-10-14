package com.example.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room entity tracking individual milestone savings deposits or additions to a goal.
 * Linked via Foreign Key with cascading delete when the parent goal is removed.
 */
@Entity(
    tableName = "goal_contributions",
    foreignKeys = [
        ForeignKey(
            entity = SavingsGoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goal_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["goal_id"]),
        Index(value = ["contributed_at_epoch_ms"], orders = [Index.Order.DESC])
    ]
)
data class GoalContributionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    @ColumnInfo(name = "goal_id")
    val goalId: String,

    @ColumnInfo(name = "amount")
    val amount: Double,

    @ColumnInfo(name = "note")
    val note: String? = null, // e.g., "Monthly SIP deposit", "Annual bonus contribution"

    @ColumnInfo(name = "contributed_at_epoch_ms")
    val contributedAtEpochMs: Long = System.currentTimeMillis()
)
