package com.example.utils

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.*
import com.example.data.local.entity.ReminderEntity
import com.example.receiver.ReminderAlarmReceiver
import com.example.worker.ReminderDailyWorker
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

/**
 * Orchestrates WorkManager primary daily scheduling and inexact AlarmManager supplement.
 *
 * Strict Compliance:
 * - Does NOT use USE_EXACT_ALARM or SCHEDULE_EXACT_ALARM.
 * - Inexact alarms use setAndAllowWhileIdle as a supplemental wakeup.
 */
object ReminderScheduler {

    /**
     * Enqueues the primary daily WorkManager task, targeting approximately 09:00 AM IST daily.
     */
    fun scheduleDailyWorker(context: Context) {
        val now = LocalDateTime.now(ReminderDateCalculator.ZONE_IST)
        var targetTime = now.with(LocalTime.of(9, 0))
        if (now.isAfter(targetTime)) {
            targetTime = targetTime.plusDays(1)
        }
        val initialDelayMinutes = Duration.between(now, targetTime).toMinutes().coerceAtLeast(0)

        val constraints = Constraints.Builder()
            .setRequiresBatteryNotLow(false)
            .build()

        val dailyWorkRequest = PeriodicWorkRequestBuilder<ReminderDailyWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMinutes, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            ReminderDailyWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            dailyWorkRequest
        )
    }

    /**
     * Schedules a supplemental inexact alarm for an individual reminder's target notify time.
     * Uses inexact AlarmManager API without requiring exact alarm permissions.
     */
    fun scheduleInexactAlarm(context: Context, reminder: ReminderEntity) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            putExtra(ReminderAlarmReceiver.EXTRA_REMINDER_ID, reminder.id)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminder.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerAtMillis = if (
            reminder.status == com.example.data.local.entity.ReminderStatus.SNOOZED &&
            reminder.snoozedUntilDate != null
        ) {
            reminder.snoozedUntilDate
        } else {
            reminder.nextDueDate
        }

        // Only schedule if in the future
        if (triggerAtMillis > System.currentTimeMillis()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                // Inexact alarm that allows device wakeup during Doze
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        }
    }

    /**
     * Cancels the supplemental inexact alarm for a reminder.
     */
    fun cancelInexactAlarm(context: Context, reminderId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminderId.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }
}
