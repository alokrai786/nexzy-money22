package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.AppDatabase
import com.example.utils.ReminderDateCalculator
import com.example.utils.UnifiedNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Handles supplemental inexact alarm triggers to verify and show notifications.
 */
class ReminderAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val reminderId = intent?.getStringExtra(EXTRA_REMINDER_ID) ?: return
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(context)
                val reminder = db.reminderDao().getReminderById(reminderId)
                if (reminder != null) {
                    val alertResult = ReminderDateCalculator.evaluateLeadDaysAlert(
                        reminder,
                        LocalDate.now(ReminderDateCalculator.ZONE_IST)
                    )
                    if (alertResult.shouldAlert) {
                        UnifiedNotificationHelper.showReminderNotification(context, reminder, alertResult)
                    }
                }
            } catch (e: Exception) {
                // Non-fatal
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_REMINDER_ID = "extra_reminder_alarm_id"
    }
}
