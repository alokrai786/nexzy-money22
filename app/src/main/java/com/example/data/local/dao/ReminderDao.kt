package com.example.data.local.dao

import androidx.room.*
import com.example.data.local.entity.ReminderEntity
import com.example.data.local.entity.ReminderStatus
import com.example.data.local.entity.ReminderType
import kotlinx.coroutines.flow.Flow

/**
 * Room Data Access Object for Unified Reminders.
 * Provides reactive flows and direct queries for due dates, status updates, and custom filters.
 */
@Dao
interface ReminderDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(reminder: ReminderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(reminders: List<ReminderEntity>)

    @Update
    suspend fun update(reminder: ReminderEntity)

    @Delete
    suspend fun delete(reminder: ReminderEntity)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM reminders")
    suspend fun deleteAll()

    @Query("SELECT * FROM reminders ORDER BY nextDueDate ASC")
    fun getAllRemindersFlow(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders ORDER BY nextDueDate ASC")
    suspend fun getAllReminders(): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE id = :id LIMIT 1")
    suspend fun getReminderById(id: String): ReminderEntity?

    @Query("SELECT * FROM reminders WHERE id = :id LIMIT 1")
    fun getReminderByIdFlow(id: String): Flow<ReminderEntity?>

    @Query("SELECT * FROM reminders WHERE type = :type ORDER BY nextDueDate ASC")
    fun getRemindersByType(type: ReminderType): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE status = :status ORDER BY nextDueDate ASC")
    fun getRemindersByStatus(status: ReminderStatus): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE status != 'PAID' ORDER BY nextDueDate ASC")
    fun getActiveRemindersFlow(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE status != 'PAID' ORDER BY nextDueDate ASC")
    suspend fun getActiveReminders(): List<ReminderEntity>

    // --- Custom Filters for Due Dates ---

    /**
     * Finds reminders due within a specified date window [startDate, endDate].
     */
    @Query("""
        SELECT * FROM reminders 
        WHERE nextDueDate >= :startDate AND nextDueDate <= :endDate 
        ORDER BY nextDueDate ASC
    """)
    fun getRemindersDueBetween(startDate: Long, endDate: Long): Flow<List<ReminderEntity>>

    /**
     * Direct query for reminders due within a specified epoch window.
     */
    @Query("""
        SELECT * FROM reminders 
        WHERE nextDueDate >= :startDate AND nextDueDate <= :endDate 
        ORDER BY nextDueDate ASC
    """)
    suspend fun getRemindersDueBetweenList(startDate: Long, endDate: Long): List<ReminderEntity>

    /**
     * Finds all pending/snoozed reminders due on or before a target date.
     */
    @Query("""
        SELECT * FROM reminders 
        WHERE nextDueDate <= :targetDate AND status = :status 
        ORDER BY nextDueDate ASC
    """)
    fun getRemindersDueOnOrBefore(targetDate: Long, status: ReminderStatus = ReminderStatus.PENDING): Flow<List<ReminderEntity>>

    /**
     * Finds pending or snoozed reminders for a given calendar month window.
     */
    @Query("""
        SELECT * FROM reminders 
        WHERE nextDueDate >= :startOfMonth AND nextDueDate <= :endOfMonth 
        ORDER BY nextDueDate ASC
    """)
    fun getRemindersForMonth(startOfMonth: Long, endOfMonth: Long): Flow<List<ReminderEntity>>

    /**
     * Custom update for marking a payment complete and advancing next due date.
     */
    @Query("""
        UPDATE reminders 
        SET status = :status, lastPaidDate = :lastPaidDate, nextDueDate = :nextDueDate, snoozedUntilDate = NULL 
        WHERE id = :id
    """)
    suspend fun updateStatusAndDueDate(
        id: String,
        status: ReminderStatus,
        lastPaidDate: Long?,
        nextDueDate: Long
    )

    /**
     * Custom update for snoozing a reminder.
     */
    @Query("""
        UPDATE reminders 
        SET status = :status, snoozedUntilDate = :snoozedUntilDate 
        WHERE id = :id
    """)
    suspend fun updateSnooze(
        id: String,
        status: ReminderStatus,
        snoozedUntilDate: Long?
    )
}
