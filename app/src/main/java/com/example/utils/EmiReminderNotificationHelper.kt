package com.example.utils

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.EmiReminderItem
import com.example.receiver.EmiReminderReceiver
import java.util.Calendar

object EmiReminderNotificationHelper {
    const val CHANNEL_ID = "emi_payment_reminders_channel"
    const val CHANNEL_NAME = "EMI Payment Reminders"
    const val CHANNEL_DESC = "Notifications for upcoming loan EMIs and due date alerts"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = CHANNEL_DESC
                enableLights(true)
                lightColor = Color.GREEN
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 250, 150, 250)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun showEmiNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
        subText: String? = null
    ) {
        ensureChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("OPEN_CALCULATOR_ID", "emi_reminder")
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (subText != null) {
            builder.setSubText(subText)
        }

        try {
            val notificationManager = NotificationManagerCompat.from(context)
            notificationManager.notify(notificationId, builder.build())
        } catch (_: SecurityException) {
            // Handled gracefully if permission revoked
        }
    }

    fun triggerTestNotification(context: Context, loanName: String = "HDFC Home Loan", amountFormatted: String = "₹38,500") {
        showEmiNotification(
            context = context,
            notificationId = 9999,
            title = "🔔 EMI Payment Alert: $amountFormatted Due Soon",
            body = "Your $loanName EMI of $amountFormatted is scheduled. Please ensure sufficient balance in your bank account for auto-debit.",
            subText = "NexzyMoney EMI Alert"
        )
    }

    fun scheduleReminderAlarm(context: Context, item: EmiReminderItem) {
        if (!item.isNotificationEnabled) return

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val calendar = Calendar.getInstance()
        val currentDay = calendar.get(Calendar.DAY_OF_MONTH)
        val maxDays = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        val dueDay = item.dueDayOfMonth.coerceAtMost(maxDays)

        var triggerDay = dueDay - item.reminderAdvanceDays
        if (triggerDay < 1) {
            triggerDay = 1
        }

        calendar.set(Calendar.DAY_OF_MONTH, triggerDay)
        calendar.set(Calendar.HOUR_OF_DAY, item.reminderTimeHour)
        calendar.set(Calendar.MINUTE, item.reminderTimeMinute)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)

        // If time already passed this month, schedule for next month
        if (calendar.timeInMillis <= System.currentTimeMillis()) {
            calendar.add(Calendar.MONTH, 1)
            val newMaxDays = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
            val newDueDay = item.dueDayOfMonth.coerceAtMost(newMaxDays)
            var newTriggerDay = newDueDay - item.reminderAdvanceDays
            if (newTriggerDay < 1) newTriggerDay = 1
            calendar.set(Calendar.DAY_OF_MONTH, newTriggerDay)
        }

        val intent = Intent(context, EmiReminderReceiver::class.java).apply {
            putExtra(EmiReminderReceiver.EXTRA_LOAN_ID, item.id)
            putExtra(EmiReminderReceiver.EXTRA_LOAN_NAME, item.loanName)
            putExtra(EmiReminderReceiver.EXTRA_AMOUNT_FORMATTED, item.formatEmi())
            putExtra(EmiReminderReceiver.EXTRA_DUE_DAY, item.dueDayOfMonth)
            putExtra(EmiReminderReceiver.EXTRA_IS_AUTO_DEBIT, item.isAutoDebit)
        }

        val requestCode = item.id.hashCode()
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                pendingIntent
            )
        } catch (_: SecurityException) {
            // Handled gracefully on newer Android if exact alarm restricted
            alarmManager.set(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                pendingIntent
            )
        }
    }

    fun cancelReminderAlarm(context: Context, loanId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, EmiReminderReceiver::class.java)
        val requestCode = loanId.hashCode()
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }
}
