package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.local.entity.ReminderEntity
import com.example.data.local.entity.ReminderStatus
import com.example.data.local.entity.ReminderType
import com.example.utils.ReminderDateCalculator
import com.example.utils.ReminderScheduler
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * Repository abstracting Reminder persistence, Room reactive flows,
 * local alarm scheduling, and optional Firestore cloud mirroring for signed-in users.
 */
class ReminderRepository(private val context: Context) {

    private val db = AppDatabase.getInstance(context)
    private val reminderDao = db.reminderDao()

    val allRemindersFlow: Flow<List<ReminderEntity>> = reminderDao.getAllRemindersFlow()
    val activeRemindersFlow: Flow<List<ReminderEntity>> = reminderDao.getActiveRemindersFlow()

    fun getRemindersForMonth(startOfMonthEpoch: Long, endOfMonthEpoch: Long): Flow<List<ReminderEntity>> {
        return reminderDao.getRemindersForMonth(startOfMonthEpoch, endOfMonthEpoch)
    }

    suspend fun getReminderById(id: String): ReminderEntity? = withContext(Dispatchers.IO) {
        reminderDao.getReminderById(id)
    }

    suspend fun saveReminder(reminder: ReminderEntity) = withContext(Dispatchers.IO) {
        reminderDao.insert(reminder)
        ReminderScheduler.scheduleInexactAlarm(context, reminder)
        // Ensure background daily worker is enqueued
        ReminderScheduler.scheduleDailyWorker(context)
        // Optionally mirror to Firestore for server-side push backup
        mirrorToFirestore(reminder)
    }

    suspend fun deleteReminder(reminderId: String) = withContext(Dispatchers.IO) {
        ReminderScheduler.cancelInexactAlarm(context, reminderId)
        reminderDao.deleteById(reminderId)
        deleteFromFirestore(reminderId)
    }

    suspend fun markAsPaid(reminderId: String) = withContext(Dispatchers.IO) {
        val reminder = reminderDao.getReminderById(reminderId) ?: return@withContext
        val (newStatus, nextDueDate) = ReminderDateCalculator.advanceDueDateOnPayment(reminder)
        reminderDao.updateStatusAndDueDate(
            id = reminderId,
            status = newStatus,
            lastPaidDate = System.currentTimeMillis(),
            nextDueDate = nextDueDate
        )
        if (newStatus == ReminderStatus.PENDING) {
            val updated = reminder.copy(status = newStatus, nextDueDate = nextDueDate)
            ReminderScheduler.scheduleInexactAlarm(context, updated)
            mirrorToFirestore(updated)
        } else {
            ReminderScheduler.cancelInexactAlarm(context, reminderId)
        }
    }

    suspend fun snoozeReminder(reminderId: String, days: Long = 1) = withContext(Dispatchers.IO) {
        val reminder = reminderDao.getReminderById(reminderId) ?: return@withContext
        val snoozedDate = ReminderDateCalculator.calculateSnoozeDate(
            daysToSnooze = days,
            notifyTime = reminder.notifyTime
        )
        reminderDao.updateSnooze(
            id = reminderId,
            status = ReminderStatus.SNOOZED,
            snoozedUntilDate = snoozedDate
        )
        val snoozed = reminder.copy(status = ReminderStatus.SNOOZED, snoozedUntilDate = snoozedDate)
        ReminderScheduler.scheduleInexactAlarm(context, snoozed)
        mirrorToFirestore(snoozed)
    }

    private fun getNamedFirestore(): FirebaseFirestore {
        val databaseId = context.applicationContext.getString(R.string.firestore_database_id)
        return FirebaseFirestore.getInstance(databaseId)
    }

    /**
     * Architectural Design for Server-side FCM Push Backup:
     * When a user is signed in with Firebase, reminders are mirrored to:
     * /users/{userId}/reminders/{reminderId}
     *
     * A backend Cloud Function / Cloud Run service can scan this collection
     * and trigger high-priority FCM backup notifications if device wakeups fail.
     */
    private fun mirrorToFirestore(reminder: ReminderEntity) {
        val user = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull() ?: return
        try {
            val firestore = getNamedFirestore()
            val payload = hashMapOf(
                "id" to reminder.id,
                "type" to reminder.type.name,
                "title" to reminder.title,
                "amount" to reminder.amount,
                "frequency" to reminder.frequency.name,
                "dueDay" to reminder.dueDay,
                "nextDueDate" to reminder.nextDueDate,
                "leadDays" to reminder.leadDays,
                "notifyTime" to reminder.notifyTime,
                "status" to reminder.status.name,
                "lastPaidDate" to reminder.lastPaidDate,
                "snoozedUntilDate" to reminder.snoozedUntilDate,
                "updatedAt" to System.currentTimeMillis()
            )

            firestore.collection("users")
                .document(user.uid)
                .collection("reminders")
                .document(reminder.id)
                .set(payload, SetOptions.merge())
        } catch (e: Exception) {
            // Offline or unprovisioned, safe to ignore locally
        }
    }

    private fun deleteFromFirestore(reminderId: String) {
        val user = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull() ?: return
        try {
            getNamedFirestore()
                .collection("users")
                .document(user.uid)
                .collection("reminders")
                .document(reminderId)
                .delete()
        } catch (e: Exception) {
            // Ignored
        }
    }
}
