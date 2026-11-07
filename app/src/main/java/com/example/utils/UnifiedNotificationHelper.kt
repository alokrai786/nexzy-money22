package com.example.utils

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.entity.ReminderEntity
import com.example.data.local.entity.ReminderType
import com.example.receiver.ReminderActionReceiver

/**
 * Unified Notification Helper managing separate notification channels,
 * strict lock-screen privacy masking, and interactive actions ("Mark Paid", "Snooze 1 Day").
 */
object UnifiedNotificationHelper {

    const val CHANNEL_EMI_ID = "channel_reminders_emi"
    const val CHANNEL_INVESTMENTS_ID = "channel_reminders_investments"
    const val CHANNEL_GENERAL_ID = "channel_reminders_general"

    private const val CHANNEL_EMI_NAME = "EMI Payment Reminders"
    private const val CHANNEL_INVESTMENTS_NAME = "Investment & SIP Due Dates"
    private const val CHANNEL_GENERAL_NAME = "General Financial Reminders"

    /**
     * Initializes all notification channels with appropriate sound and importance levels.
     */
    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            // EMI Channel: High Importance, Sound, Vibration
            val emiChannel = NotificationChannel(
                CHANNEL_EMI_ID,
                CHANNEL_EMI_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Critical payment alerts for loan EMIs and credit repayments."
                enableLights(true)
                lightColor = Color.GREEN
                enableVibration(true)
                lockscreenVisibility = Notification.VISIBILITY_PRIVATE
            }

            // Investments Channel: Default Importance
            val investmentChannel = NotificationChannel(
                CHANNEL_INVESTMENTS_ID,
                CHANNEL_INVESTMENTS_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Scheduled alerts for SIP mandates, PPF deposits, and FD maturities."
                enableLights(true)
                lightColor = Color.CYAN
                lockscreenVisibility = Notification.VISIBILITY_PRIVATE
            }

            // General Channel: Default Importance
            val generalChannel = NotificationChannel(
                CHANNEL_GENERAL_ID,
                CHANNEL_GENERAL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Insurance premiums, tax filing, and custom financial alerts."
                lockscreenVisibility = Notification.VISIBILITY_PRIVATE
            }

            manager.createNotificationChannels(listOf(emiChannel, investmentChannel, generalChannel))
        }
    }

    /**
     * Determines the channel ID based on the reminder type.
     */
    fun getChannelIdForType(type: ReminderType): String {
        return when (type) {
            ReminderType.EMI -> CHANNEL_EMI_ID
            ReminderType.SIP, ReminderType.FD_MATURITY, ReminderType.PPF -> CHANNEL_INVESTMENTS_ID
            ReminderType.INSURANCE, ReminderType.TAX, ReminderType.CUSTOM -> CHANNEL_GENERAL_ID
        }
    }

    /**
     * Shows a reminder notification with lockscreen privacy and actionable buttons.
     */
    fun showReminderNotification(
        context: Context,
        reminder: ReminderEntity,
        alertResult: ReminderDateCalculator.LeadDaysAlertResult
    ) {
        createNotificationChannels(context)

        val channelId = getChannelIdForType(reminder.type)
        val notificationId = reminder.id.hashCode()

        // 1. Content Intent: Opens NexzyMoney to Reminders tab
        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("OPEN_CALCULATOR_ID", "reminders")
            putExtra("REMINDER_ID", reminder.id)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // 2. Action: "Mark Paid"
        val markPaidIntent = Intent(context, ReminderActionReceiver::class.java).apply {
            action = ReminderActionReceiver.ACTION_MARK_PAID
            putExtra(ReminderActionReceiver.EXTRA_REMINDER_ID, reminder.id)
            putExtra(ReminderActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
        }
        val markPaidPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId * 31 + 1,
            markPaidIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // 3. Action: "Snooze 1 Day"
        val snoozeIntent = Intent(context, ReminderActionReceiver::class.java).apply {
            action = ReminderActionReceiver.ACTION_SNOOZE
            putExtra(ReminderActionReceiver.EXTRA_REMINDER_ID, reminder.id)
            putExtra(ReminderActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId * 31 + 2,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Text formatting
        val formattedAmount = CurrencyFormatter.formatInr(reminder.amount.toDoubleOrNull() ?: 0.0)
        val timingText = when {
            alertResult.isDueToday -> "Due TODAY"
            alertResult.isOverdue -> "OVERDUE by ${-alertResult.daysUntilDue} day(s)"
            alertResult.daysUntilDue == 1 -> "Due TOMORROW"
            else -> "Due in ${alertResult.daysUntilDue} days"
        }

        val fullTitle = "${reminder.title} ($timingText)"
        val fullContent = "Amount: $formattedAmount | Maintain sufficient balance for auto-debit."

        // 4. Lock-Screen Privacy: Public Version masks amounts
        val publicNotification = NotificationCompat.Builder(context, channelId)
            .setContentTitle("NexzyMoney Due Date")
            .setContentText("A payment is due. Unlock to view details.")
            .setSmallIcon(R.drawable.nexzy_logo)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        // 5. Full Notification (Shown when device is unlocked)
        val notificationBuilder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.nexzy_logo)
            .setContentTitle(fullTitle)
            .setContentText(fullContent)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$fullContent\nFrequency: ${reminder.frequency.displayName}"))
            .setPriority(
                if (reminder.type == ReminderType.EMI) NotificationCompat.PRIORITY_HIGH
                else NotificationCompat.PRIORITY_DEFAULT
            )
            .setContentIntent(contentPendingIntent)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicNotification)
            .addAction(R.drawable.ic_launcher_foreground, "Mark Paid", markPaidPendingIntent)
            .addAction(R.drawable.ic_launcher_foreground, "Snooze 1 Day", snoozePendingIntent)

        val manager = NotificationManagerCompat.from(context)
        try {
            manager.notify(notificationId, notificationBuilder.build())
        } catch (e: SecurityException) {
            // Handled when notification permission is revoked
        }
    }

    /**
     * Cancels an active reminder notification.
     */
    fun cancelNotification(context: Context, notificationId: Int) {
        val manager = NotificationManagerCompat.from(context)
        manager.cancel(notificationId)
    }
}
