package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.example.data.local.converters.ReminderConverters
import java.util.UUID

enum class ReminderType(val displayName: String, val category: String) {
    EMI("Loan EMI", "LOANS"),
    SIP("SIP Investment", "INVESTMENTS"),
    FD_MATURITY("FD Maturity", "INVESTMENTS"),
    PPF("PPF Deposit", "INVESTMENTS"),
    INSURANCE("Insurance Premium", "GENERAL"),
    TAX("Tax Advance / Filing", "TAX"),
    CUSTOM("Custom Payment", "GENERAL")
}

enum class ReminderFrequency(val displayName: String) {
    ONCE("One Time"),
    MONTHLY("Monthly"),
    QUARTERLY("Quarterly"),
    YEARLY("Yearly")
}

enum class ReminderStatus {
    PENDING,
    PAID,
    SNOOZED,
    DISMISSED
}

/**
 * Unified Room Entity for EMI and Investment Due Date Reminders.
 *
 * Handles statutory Indian financial due dates:
 * - Month-end adjustments (day 31 in 30-day months or February)
 * - Leap year leap day adjustments
 * - Indian Standard Time (IST, UTC+05:30)
 * - Lead days alerts (default 3, 1, 0 days before due date)
 */
@Entity(
    tableName = "reminders",
    indices = [
        Index(value = ["nextDueDate"]),
        Index(value = ["type"]),
        Index(value = ["status"])
    ]
)
@TypeConverters(ReminderConverters::class)
data class ReminderEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val type: ReminderType,
    val title: String,
    val amount: String, // String representation of BigDecimal for precision
    val frequency: ReminderFrequency = ReminderFrequency.MONTHLY,
    val dueDay: Int? = null, // Preferred day of month (1..31) for recurring
    val nextDueDate: Long, // Epoch ms at start of day in Asia/Kolkata
    val leadDays: List<Int> = listOf(3, 1, 0), // Days prior to due date to notify
    val notifyTime: String = "09:00", // HH:mm in IST
    val status: ReminderStatus = ReminderStatus.PENDING,
    val lastPaidDate: Long? = null,
    val linkedHistoryId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val notes: String? = null,
    val snoozedUntilDate: Long? = null
)
