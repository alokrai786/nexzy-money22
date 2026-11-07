package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.AppDatabase
import com.example.data.local.entity.ReminderStatus
import com.example.utils.ReminderDateCalculator
import com.example.utils.UnifiedNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Handles interactive actions from notification buttons:
 * - ACTION_MARK_PAID: Marks current cycle as paid and advances next due date
 * - ACTION_SNOOZE: Snoozes reminder alert for 1 day
 */
class ReminderActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null) return
        val reminderId = intent.getStringExtra(EXTRA_REMINDER_ID) ?: return
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, reminderId.hashCode())

        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(context)
                val reminderDao = db.reminderDao()
                val reminder = reminderDao.getReminderById(reminderId)

                if (reminder != null) {
                    when (intent.action) {
                        ACTION_MARK_PAID -> {
                            val (newStatus, nextDueDate) = ReminderDateCalculator.advanceDueDateOnPayment(reminder)
                            reminderDao.updateStatusAndDueDate(
                                id = reminder.id,
                                status = newStatus,
                                lastPaidDate = System.currentTimeMillis(),
                                nextDueDate = nextDueDate
                            )
                            UnifiedNotificationHelper.cancelNotification(context, notificationId)
                        }

                        ACTION_SNOOZE -> {
                            val snoozedDateEpoch = ReminderDateCalculator.calculateSnoozeDate(
                                daysToSnooze = 1,
                                notifyTime = reminder.notifyTime
                            )
                            reminderDao.updateSnooze(
                                id = reminder.id,
                                status = ReminderStatus.SNOOZED,
                                snoozedUntilDate = snoozedDateEpoch
                            )
                            UnifiedNotificationHelper.cancelNotification(context, notificationId)
                        }
                    }
                }
            } catch (e: Exception) {
                // Handled gracefully in background
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_MARK_PAID = "com.example.action.REMINDER_MARK_PAID"
        const val ACTION_SNOOZE = "com.example.action.REMINDER_SNOOZE"

        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}
