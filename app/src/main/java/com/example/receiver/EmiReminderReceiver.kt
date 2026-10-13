package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.utils.EmiReminderManager
import com.example.utils.EmiReminderNotificationHelper

class EmiReminderReceiver : BroadcastReceiver() {

    companion object {
        const val EXTRA_LOAN_ID = "extra_loan_id"
        const val EXTRA_LOAN_NAME = "extra_loan_name"
        const val EXTRA_AMOUNT_FORMATTED = "extra_amount_formatted"
        const val EXTRA_DUE_DAY = "extra_due_day"
        const val EXTRA_IS_AUTO_DEBIT = "extra_is_auto_debit"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val loanId = intent.getStringExtra(EXTRA_LOAN_ID) ?: return
        val loanName = intent.getStringExtra(EXTRA_LOAN_NAME) ?: "Loan EMI"
        val amountFormatted = intent.getStringExtra(EXTRA_AMOUNT_FORMATTED) ?: ""
        val dueDay = intent.getIntExtra(EXTRA_DUE_DAY, 5)
        val isAutoDebit = intent.getBooleanExtra(EXTRA_IS_AUTO_DEBIT, true)

        val modeNote = if (isAutoDebit) {
            "Auto-debit scheduled on ${dueDay}th. Keep sufficient balance to prevent ECS bounce penalties."
        } else {
            "Payment due on ${dueDay}th. Complete your payment to maintain a stellar CIBIL score."
        }

        val notificationId = loanId.hashCode()

        EmiReminderNotificationHelper.showEmiNotification(
            context = context,
            notificationId = notificationId,
            title = "💳 EMI Payment Reminder: $loanName ($amountFormatted)",
            body = "$amountFormatted due on ${dueDay}th. $modeNote",
            subText = "Upcoming EMI Due"
        )

        // Reschedule for next month
        val reminder = EmiReminderManager.getReminderById(context, loanId)
        if (reminder != null && reminder.isNotificationEnabled) {
            EmiReminderNotificationHelper.scheduleReminderAlarm(context, reminder)
        }
    }
}
