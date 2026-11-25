package com.example.utils

import android.content.Context
import android.content.SharedPreferences
import com.example.security.SecurePrefsProvider
import com.example.model.EmiLoanCategory
import com.example.model.EmiPaymentStatus
import com.example.model.EmiReminderItem
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale

object EmiReminderManager {
    private const val PREFS_NAME = "nexzy_money_emi_reminders"
    private const val KEY_REMINDERS_JSON = "saved_emi_reminders_json"

    private val DEFAULT_REMINDERS = listOf(
        EmiReminderItem(
            id = "emi_hdfc_home_loan",
            loanName = "HDFC Green Home Loan",
            lenderBank = "HDFC Bank",
            monthlyEmi = 38500.0,
            dueDayOfMonth = 5,
            category = EmiLoanCategory.HOME,
            totalTenureMonths = 240,
            paidTenureMonths = 36,
            isAutoDebit = true,
            reminderAdvanceDays = 2,
            reminderTimeHour = 9,
            reminderTimeMinute = 0,
            isNotificationEnabled = true,
            lastPaidMonthKey = null,
            accountNumberLast4 = "8821",
            notes = "Auto-debited from Salary Account (HDFC)"
        ),
        EmiReminderItem(
            id = "emi_sbi_car_loan",
            loanName = "SBI EV Car Loan (Nexon EV)",
            lenderBank = "State Bank of India",
            monthlyEmi = 16800.0,
            dueDayOfMonth = 10,
            category = EmiLoanCategory.CAR,
            totalTenureMonths = 60,
            paidTenureMonths = 18,
            isAutoDebit = true,
            reminderAdvanceDays = 2,
            reminderTimeHour = 10,
            reminderTimeMinute = 0,
            isNotificationEnabled = true,
            lastPaidMonthKey = null,
            accountNumberLast4 = "4102",
            notes = "NACH e-mandate registered"
        ),
        EmiReminderItem(
            id = "emi_gadget_macbook",
            loanName = "Apple MacBook M3 No-Cost EMI",
            lenderBank = "ICICI Card / PineLabs",
            monthlyEmi = 7490.0,
            dueDayOfMonth = 18,
            category = EmiLoanCategory.CONSUMER_DURABLE,
            totalTenureMonths = 12,
            paidTenureMonths = 6,
            isAutoDebit = false,
            reminderAdvanceDays = 3,
            reminderTimeHour = 11,
            reminderTimeMinute = 0,
            isNotificationEnabled = true,
            lastPaidMonthKey = null,
            accountNumberLast4 = "6230",
            notes = "Pay manually before due date to avoid interest"
        )
    )

    private fun getPrefs(context: Context): SharedPreferences {
        return SecurePrefsProvider.getSharedPreferences(context, PREFS_NAME)
    }

    @Synchronized
    fun getAllReminders(context: Context): List<EmiReminderItem> {
        val jsonStr = getPrefs(context).getString(KEY_REMINDERS_JSON, null)
        if (jsonStr.isNullOrBlank()) {
            saveAllReminders(context, DEFAULT_REMINDERS)
            // Schedule alarms for defaults
            DEFAULT_REMINDERS.forEach { EmiReminderNotificationHelper.scheduleReminderAlarm(context, it) }
            return DEFAULT_REMINDERS
        }

        return try {
            val array = JSONArray(jsonStr)
            val list = mutableListOf<EmiReminderItem>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val categoryName = obj.optString("category", EmiLoanCategory.PERSONAL.name)
                val category = try {
                    EmiLoanCategory.valueOf(categoryName)
                } catch (_: Exception) {
                    EmiLoanCategory.PERSONAL
                }

                list.add(
                    EmiReminderItem(
                        id = obj.getString("id"),
                        loanName = obj.getString("loanName"),
                        lenderBank = obj.optString("lenderBank", "Bank"),
                        monthlyEmi = obj.getDouble("monthlyEmi"),
                        dueDayOfMonth = obj.getInt("dueDayOfMonth"),
                        category = category,
                        totalTenureMonths = obj.optInt("totalTenureMonths", 60),
                        paidTenureMonths = obj.optInt("paidTenureMonths", 0),
                        isAutoDebit = obj.optBoolean("isAutoDebit", true),
                        reminderAdvanceDays = obj.optInt("reminderAdvanceDays", 2),
                        reminderTimeHour = obj.optInt("reminderTimeHour", 9),
                        reminderTimeMinute = obj.optInt("reminderTimeMinute", 0),
                        isNotificationEnabled = obj.optBoolean("isNotificationEnabled", true),
                        lastPaidMonthKey = if (obj.has("lastPaidMonthKey") && !obj.isNull("lastPaidMonthKey")) {
                            obj.getString("lastPaidMonthKey")
                        } else null,
                        accountNumberLast4 = obj.optString("accountNumberLast4", ""),
                        notes = obj.optString("notes", "")
                    )
                )
            }
            list
        } catch (_: Exception) {
            DEFAULT_REMINDERS
        }
    }

    @Synchronized
    fun getReminderById(context: Context, id: String): EmiReminderItem? {
        return getAllReminders(context).find { it.id == id }
    }

    @Synchronized
    fun saveAllReminders(context: Context, list: List<EmiReminderItem>) {
        val array = JSONArray()
        for (item in list) {
            val obj = JSONObject().apply {
                put("id", item.id)
                put("loanName", item.loanName)
                put("lenderBank", item.lenderBank)
                put("monthlyEmi", item.monthlyEmi)
                put("dueDayOfMonth", item.dueDayOfMonth)
                put("category", item.category.name)
                put("totalTenureMonths", item.totalTenureMonths)
                put("paidTenureMonths", item.paidTenureMonths)
                put("isAutoDebit", item.isAutoDebit)
                put("reminderAdvanceDays", item.reminderAdvanceDays)
                put("reminderTimeHour", item.reminderTimeHour)
                put("reminderTimeMinute", item.reminderTimeMinute)
                put("isNotificationEnabled", item.isNotificationEnabled)
                put("lastPaidMonthKey", item.lastPaidMonthKey)
                put("accountNumberLast4", item.accountNumberLast4)
                put("notes", item.notes)
            }
            array.put(obj)
        }
        getPrefs(context).edit().putString(KEY_REMINDERS_JSON, array.toString()).apply()
    }

    @Synchronized
    fun saveReminder(context: Context, item: EmiReminderItem) {
        val current = getAllReminders(context).toMutableList()
        val index = current.indexOfFirst { it.id == item.id }
        if (index >= 0) {
            current[index] = item
        } else {
            current.add(item)
        }
        saveAllReminders(context, current)
        EmiReminderNotificationHelper.scheduleReminderAlarm(context, item)
    }

    @Synchronized
    fun deleteReminder(context: Context, id: String) {
        EmiReminderNotificationHelper.cancelReminderAlarm(context, id)
        val current = getAllReminders(context).filter { it.id != id }
        saveAllReminders(context, current)
    }

    @Synchronized
    fun toggleNotification(context: Context, id: String, enabled: Boolean) {
        val current = getAllReminders(context).toMutableList()
        val index = current.indexOfFirst { it.id == id }
        if (index >= 0) {
            val updated = current[index].copy(isNotificationEnabled = enabled)
            current[index] = updated
            saveAllReminders(context, current)
            if (enabled) {
                EmiReminderNotificationHelper.scheduleReminderAlarm(context, updated)
            } else {
                EmiReminderNotificationHelper.cancelReminderAlarm(context, id)
            }
        }
    }

    @Synchronized
    fun togglePaidStatus(context: Context, id: String, year: Int, month1Indexed: Int) {
        val key = String.format(Locale.US, "%04d-%02d", year, month1Indexed)
        val current = getAllReminders(context).toMutableList()
        val index = current.indexOfFirst { it.id == id }
        if (index >= 0) {
            val item = current[index]
            val newKey = if (item.lastPaidMonthKey == key) null else key
            val newPaidTenure = if (newKey != null) {
                (item.paidTenureMonths + 1).coerceAtMost(item.totalTenureMonths)
            } else {
                (item.paidTenureMonths - 1).coerceAtLeast(0)
            }
            current[index] = item.copy(lastPaidMonthKey = newKey, paidTenureMonths = newPaidTenure)
            saveAllReminders(context, current)
        }
    }

    fun getTotalMonthlyOutflow(context: Context): Double {
        return getAllReminders(context).sumOf { it.monthlyEmi }
    }

    fun getUpcomingReminders(context: Context): List<EmiReminderItem> {
        val list = getAllReminders(context)
        return list.sortedBy { it.getDaysUntilDue() }
    }

    fun getNextDueReminder(context: Context): EmiReminderItem? {
        val upcoming = getUpcomingReminders(context)
        // Find unpaid first, or closest
        return upcoming.firstOrNull { !it.isPaidForCurrentMonth() } ?: upcoming.firstOrNull()
    }

    fun getRemindersForDay(context: Context, dayOfMonth: Int): List<EmiReminderItem> {
        return getAllReminders(context).filter { it.dueDayOfMonth == dayOfMonth }
    }

    /**
     * Retrieves loans that are approaching payment date:
     * - Unpaid for the current month
     * - Payment date is within [withinDays] (e.g. 5-7 days), or due today, tomorrow, or overdue
     */
    fun getApproachingReminders(context: Context, withinDays: Int = 7): List<EmiReminderItem> {
        val reminders = getAllReminders(context)
        return reminders.filter { item ->
            if (item.isPaidForCurrentMonth()) {
                false
            } else {
                val status = item.getPaymentStatus()
                val daysUntil = item.getDaysUntilDue()
                status == EmiPaymentStatus.DUE_TODAY ||
                status == EmiPaymentStatus.DUE_TOMORROW ||
                status == EmiPaymentStatus.OVERDUE ||
                daysUntil <= withinDays ||
                daysUntil <= item.reminderAdvanceDays
            }
        }.sortedBy { it.getDaysUntilDue() }
    }

    /**
     * Checks if any loan payment is currently approaching due date
     */
    fun hasApproachingReminders(context: Context, withinDays: Int = 7): Boolean {
        return getApproachingReminders(context, withinDays).isNotEmpty()
    }

    /**
     * Mark an item as paid for the current month
     */
    @Synchronized
    fun markAsPaidCurrentMonth(context: Context, id: String) {
        val now = Calendar.getInstance()
        val year = now.get(Calendar.YEAR)
        val month1Indexed = now.get(Calendar.MONTH) + 1
        togglePaidStatus(context, id, year, month1Indexed)
    }

    /**
     * Checks active reminders on app start or resume, triggering system notification
     * if an upcoming EMI is within the user's configured advance notice days.
     */
    fun checkAndTriggerApproachingNotifications(context: Context) {
        if (!EmiReminderNotificationHelper.hasNotificationPermission(context)) return
        val approaching = getApproachingReminders(context, withinDays = 3)
        for (item in approaching) {
            if (item.isNotificationEnabled && !item.isPaidForCurrentMonth()) {
                val daysUntil = item.getDaysUntilDue()
                if (daysUntil <= item.reminderAdvanceDays) {
                    val statusText = when (item.getPaymentStatus()) {
                        EmiPaymentStatus.DUE_TODAY -> "Payment is DUE TODAY!"
                        EmiPaymentStatus.DUE_TOMORROW -> "Payment is DUE TOMORROW!"
                        EmiPaymentStatus.OVERDUE -> "Action Required: Payment is OVERDUE!"
                        else -> "Payment due in $daysUntil day(s) (${item.dueDayOfMonth}th)"
                    }
                    val autoDebitNote = if (item.isAutoDebit) {
                        "Auto-debit scheduled for ${item.dueDayOfMonth}th. Keep sufficient balance to prevent ECS bounce."
                    } else {
                        "Make payment before due date to protect your credit score."
                    }
                    EmiReminderNotificationHelper.showEmiNotification(
                        context = context,
                        notificationId = item.id.hashCode(),
                        title = "💳 EMI Due: ${item.loanName} (${item.formatEmi()})",
                        body = "$statusText $autoDebitNote",
                        subText = "Upcoming EMI Due"
                    )
                }
            }
        }
    }
}
