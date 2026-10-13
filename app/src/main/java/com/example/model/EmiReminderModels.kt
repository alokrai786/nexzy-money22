package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

enum class EmiLoanCategory(
    val title: String,
    val shortName: String,
    val icon: ImageVector,
    val primaryColor: Color,
    val defaultTenureMonths: Int
) {
    HOME(
        title = "Home Loan",
        shortName = "Home",
        icon = Icons.Default.Home,
        primaryColor = Color(0xFF38BDF8), // Cyan / Sky
        defaultTenureMonths = 240
    ),
    CAR(
        title = "Car / Auto Loan",
        shortName = "Car",
        icon = Icons.Default.DirectionsCar,
        primaryColor = Color(0xFF34D399), // Emerald
        defaultTenureMonths = 60
    ),
    PERSONAL(
        title = "Personal Loan",
        shortName = "Personal",
        icon = Icons.Default.AccountBalanceWallet,
        primaryColor = Color(0xFFFBBF24), // Amber
        defaultTenureMonths = 36
    ),
    EDUCATION(
        title = "Education Loan",
        shortName = "Education",
        icon = Icons.Default.School,
        primaryColor = Color(0xFFA78BFA), // Violet
        defaultTenureMonths = 84
    ),
    TWO_WHEELER(
        title = "Two Wheeler Loan",
        shortName = "Bike",
        icon = Icons.Default.TwoWheeler,
        primaryColor = Color(0xFFFB923C), // Orange
        defaultTenureMonths = 36
    ),
    CREDIT_CARD(
        title = "Credit Card / BNPL EMI",
        shortName = "Card EMI",
        icon = Icons.Default.CreditCard,
        primaryColor = Color(0xFFF43F5E), // Rose
        defaultTenureMonths = 12
    ),
    CONSUMER_DURABLE(
        title = "Gadget / Appliance EMI",
        shortName = "Gadget",
        icon = Icons.Default.Devices,
        primaryColor = Color(0xFF2DD4BF), // Teal
        defaultTenureMonths = 12
    ),
    BUSINESS(
        title = "Business Loan",
        shortName = "Business",
        icon = Icons.Default.Storefront,
        primaryColor = Color(0xFF818CF8), // Indigo
        defaultTenureMonths = 48
    )
}

enum class EmiPaymentStatus(
    val label: String,
    val color: Color
) {
    PAID("Paid", Color(0xFF10B981)),
    DUE_TODAY("Due Today", Color(0xFFEF4444)),
    DUE_TOMORROW("Due Tomorrow", Color(0xFFF59E0B)),
    UPCOMING("Upcoming", Color(0xFF3B82F6)),
    OVERDUE("Action Required", Color(0xFFDC2626))
}

data class EmiReminderItem(
    val id: String,
    val loanName: String,
    val lenderBank: String,
    val monthlyEmi: Double,
    val dueDayOfMonth: Int, // 1..31
    val category: EmiLoanCategory,
    val totalTenureMonths: Int = 60,
    val paidTenureMonths: Int = 12,
    val isAutoDebit: Boolean = true, // NACH / ECS
    val reminderAdvanceDays: Int = 2, // e.g., 2 days before
    val reminderTimeHour: Int = 9,
    val reminderTimeMinute: Int = 0,
    val isNotificationEnabled: Boolean = true,
    val lastPaidMonthKey: String? = null, // "YYYY-MM"
    val accountNumberLast4: String = "",
    val notes: String = ""
) {
    fun formatEmi(): String {
        val format = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
        format.maximumFractionDigits = 0
        return format.format(monthlyEmi)
    }

    fun isPaidForMonth(year: Int, month1Indexed: Int): Boolean {
        val key = String.format(Locale.US, "%04d-%02d", year, month1Indexed)
        return lastPaidMonthKey == key
    }

    fun isPaidForCurrentMonth(): Boolean {
        val now = Calendar.getInstance()
        val year = now.get(Calendar.YEAR)
        val month = now.get(Calendar.MONTH) + 1
        return isPaidForMonth(year, month)
    }

    fun getDaysUntilDue(): Int {
        val today = Calendar.getInstance()
        val currentDay = today.get(Calendar.DAY_OF_MONTH)
        val daysInCurrentMonth = today.getActualMaximum(Calendar.DAY_OF_MONTH)
        val adjustedDueDay = dueDayOfMonth.coerceAtMost(daysInCurrentMonth)

        return if (currentDay <= adjustedDueDay) {
            adjustedDueDay - currentDay
        } else {
            // Next month's due date
            val daysRemainingThisMonth = daysInCurrentMonth - currentDay
            daysRemainingThisMonth + dueDayOfMonth
        }
    }

    fun getPaymentStatus(): EmiPaymentStatus {
        if (isPaidForCurrentMonth()) return EmiPaymentStatus.PAID
        val today = Calendar.getInstance()
        val currentDay = today.get(Calendar.DAY_OF_MONTH)
        val daysInCurrentMonth = today.getActualMaximum(Calendar.DAY_OF_MONTH)
        val adjustedDueDay = dueDayOfMonth.coerceAtMost(daysInCurrentMonth)

        return when {
            currentDay == adjustedDueDay -> EmiPaymentStatus.DUE_TODAY
            currentDay + 1 == adjustedDueDay -> EmiPaymentStatus.DUE_TOMORROW
            currentDay > adjustedDueDay -> EmiPaymentStatus.OVERDUE
            else -> EmiPaymentStatus.UPCOMING
        }
    }

    fun getRemainingEmis(): Int {
        return (totalTenureMonths - paidTenureMonths).coerceAtLeast(0)
    }

    fun getRemainingAmount(): Double {
        return getRemainingEmis() * monthlyEmi
    }

    fun getAdvanceNoticeLabel(): String {
        return when (reminderAdvanceDays) {
            0 -> "On Due Date"
            1 -> "1 day before"
            2 -> "2 days before"
            3 -> "3 days before"
            5 -> "5 days before"
            else -> "$reminderAdvanceDays days before"
        }
    }
}
