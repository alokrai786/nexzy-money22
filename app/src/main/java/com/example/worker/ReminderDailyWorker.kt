package com.example.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.local.AppDatabase
import com.example.utils.ReminderDateCalculator
import com.example.utils.UnifiedNotificationHelper
import java.time.LocalDate

/**
 * Primary scheduling worker executing once daily to detect upcoming payments,
 * evaluate custom lead days (default: 3, 1, 0 days), and dispatch local notifications.
 */
class ReminderDailyWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val context = applicationContext
            val db = AppDatabase.getInstance(context)
            val reminders = db.reminderDao().getActiveReminders()
            val today = LocalDate.now(ReminderDateCalculator.ZONE_IST)

            for (reminder in reminders) {
                val alertResult = ReminderDateCalculator.evaluateLeadDaysAlert(reminder, today)
                if (alertResult.shouldAlert) {
                    UnifiedNotificationHelper.showReminderNotification(context, reminder, alertResult)
                }
            }

            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    companion object {
        const val WORK_NAME = "nexzymoney_daily_reminders_worker"
    }
}
