package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.AppDatabase
import com.example.utils.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Re-registers daily WorkManager scheduling and supplemental inexact alarms on:
 * - android.intent.action.BOOT_COMPLETED
 * - android.intent.action.TIME_SET
 * - android.intent.action.TIMEZONE_CHANGED
 */
class ReminderBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            val pendingResult = goAsync()

            // Re-schedule daily WorkManager
            ReminderScheduler.scheduleDailyWorker(context)

            // Re-schedule upcoming inexact alarms
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val db = AppDatabase.getInstance(context)
                    val activeReminders = db.reminderDao().getActiveReminders()
                    for (reminder in activeReminders) {
                        ReminderScheduler.scheduleInexactAlarm(context, reminder)
                    }
                } catch (e: Exception) {
                    // Ignored on early boot
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
