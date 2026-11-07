package com.example.utils

import com.example.data.local.entity.ReminderEntity
import com.example.data.local.entity.ReminderFrequency
import com.example.data.local.entity.ReminderStatus
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Statutory and Calendar Date Math Engine for Indian Financial Due Dates.
 *
 * Guarantees:
 * 1. Month-end clamping: A payment set for day 31 automatically triggers on:
 *    - Day 30 in 30-day months (April, June, September, November)
 *    - Day 29 in February of leap years (e.g., 2024, 2028)
 *    - Day 28 in February of non-leap years (e.g., 2025, 2026, 2027)
 * 2. Strict Indian Standard Time (IST, Asia/Kolkata, UTC+05:30) timezone enforcement.
 * 3. Exact lead days computation (default: 3 days, 1 day, and 0 days / day of payment).
 * 4. Frequency advancement for MONTHLY (+1 month), QUARTERLY (+3 months), and YEARLY (+1 year).
 */
object ReminderDateCalculator {

    val ZONE_IST: ZoneId = ZoneId.of("Asia/Kolkata")

    /**
     * Converts an epoch millisecond timestamp to an IST LocalDate.
     */
    fun toLocalDateIst(epochMs: Long): LocalDate {
        return Instant.ofEpochMilli(epochMs).atZone(ZONE_IST).toLocalDate()
    }

    /**
     * Converts an IST LocalDate and optional time string ("HH:mm") to epoch milliseconds.
     */
    fun toEpochMillisIst(date: LocalDate, timeString: String = "09:00"): Long {
        val time = parseTime(timeString)
        return date.atTime(time).atZone(ZONE_IST).toInstant().toEpochMilli()
    }

    /**
     * Parses "HH:mm" safely, defaulting to 09:00 AM.
     */
    fun parseTime(timeString: String): LocalTime {
        return try {
            val parts = timeString.split(":")
            if (parts.size >= 2) {
                val hour = parts[0].trim().toInt().coerceIn(0, 23)
                val minute = parts[1].trim().toInt().coerceIn(0, 59)
                LocalTime.of(hour, minute)
            } else {
                LocalTime.of(9, 0)
            }
        } catch (e: Exception) {
            LocalTime.of(9, 0)
        }
    }

    /**
     * Calculates the effective day of the month given a preferred due day (1..31).
     * Clamps to the actual length of the specified month.
     */
    fun getEffectiveDayForMonth(year: Int, month: Int, preferredDueDay: Int): Int {
        val lengthOfMonth = YearMonth.of(year, month).lengthOfMonth()
        return preferredDueDay.coerceIn(1, lengthOfMonth)
    }

    /**
     * Checks if a given year is a leap year.
     */
    fun isLeapYear(year: Int): Boolean {
        return YearMonth.of(year, 2).lengthOfMonth() == 29
    }

    /**
     * Computes the initial next due date for a new reminder.
     * If the day has already passed in the current month, shifts to the next cycle.
     */
    fun calculateInitialDueDate(
        dueDay: Int,
        frequency: ReminderFrequency,
        notifyTime: String = "09:00",
        referenceDate: LocalDate = LocalDate.now(ZONE_IST)
    ): Long {
        val effectiveDayCurrentMonth = getEffectiveDayForMonth(referenceDate.year, referenceDate.monthValue, dueDay)
        val candidateDateCurrentMonth = LocalDate.of(referenceDate.year, referenceDate.monthValue, effectiveDayCurrentMonth)

        val targetDate = if (candidateDateCurrentMonth.isBefore(referenceDate)) {
            // Already past in this month, advance to next cycle
            when (frequency) {
                ReminderFrequency.ONCE -> candidateDateCurrentMonth // Keep past date as recorded
                ReminderFrequency.MONTHLY -> getNextMonthlyDueDate(referenceDate, dueDay)
                ReminderFrequency.QUARTERLY -> getNextQuarterlyDueDate(referenceDate, dueDay)
                ReminderFrequency.YEARLY -> getNextYearlyDueDate(referenceDate, dueDay)
            }
        } else {
            candidateDateCurrentMonth
        }

        return toEpochMillisIst(targetDate, notifyTime)
    }

    /**
     * Computes the next monthly due date, correctly clamping month-end (31st -> 30th/28th/29th).
     */
    fun getNextMonthlyDueDate(fromDate: LocalDate, preferredDueDay: Int): LocalDate {
        val nextMonth = fromDate.plusMonths(1)
        val effectiveDay = getEffectiveDayForMonth(nextMonth.year, nextMonth.monthValue, preferredDueDay)
        return LocalDate.of(nextMonth.year, nextMonth.monthValue, effectiveDay)
    }

    /**
     * Computes the next quarterly due date (plus 3 months).
     */
    fun getNextQuarterlyDueDate(fromDate: LocalDate, preferredDueDay: Int): LocalDate {
        val nextQuarter = fromDate.plusMonths(3)
        val effectiveDay = getEffectiveDayForMonth(nextQuarter.year, nextQuarter.monthValue, preferredDueDay)
        return LocalDate.of(nextQuarter.year, nextQuarter.monthValue, effectiveDay)
    }

    /**
     * Computes the next yearly due date (plus 1 year).
     * Correctly handles Feb 29 in leap years advancing to Feb 28 in non-leap years.
     */
    fun getNextYearlyDueDate(fromDate: LocalDate, preferredDueDay: Int): LocalDate {
        val nextYear = fromDate.plusYears(1)
        val effectiveDay = getEffectiveDayForMonth(nextYear.year, nextYear.monthValue, preferredDueDay)
        return LocalDate.of(nextYear.year, nextYear.monthValue, effectiveDay)
    }

    /**
     * Advances a reminder's due date when marked as PAID.
     *
     * Returns a Pair of (newStatus, newNextDueDateEpochMs).
     * For ONCE frequency, marks as PAID and preserves date.
     * For recurring, calculates the next cycle, resets status to PENDING.
     */
    fun advanceDueDateOnPayment(
        reminder: ReminderEntity,
        paymentDate: LocalDate = LocalDate.now(ZONE_IST)
    ): Pair<ReminderStatus, Long> {
        val currentDue = toLocalDateIst(reminder.nextDueDate)
        val baseDate = if (paymentDate.isAfter(currentDue)) paymentDate else currentDue
        val preferredDay = reminder.dueDay ?: currentDue.dayOfMonth

        return when (reminder.frequency) {
            ReminderFrequency.ONCE -> {
                Pair(ReminderStatus.PAID, reminder.nextDueDate)
            }
            ReminderFrequency.MONTHLY -> {
                val nextDate = getNextMonthlyDueDate(baseDate, preferredDay)
                Pair(ReminderStatus.PENDING, toEpochMillisIst(nextDate, reminder.notifyTime))
            }
            ReminderFrequency.QUARTERLY -> {
                val nextDate = getNextQuarterlyDueDate(baseDate, preferredDay)
                Pair(ReminderStatus.PENDING, toEpochMillisIst(nextDate, reminder.notifyTime))
            }
            ReminderFrequency.YEARLY -> {
                val nextDate = getNextYearlyDueDate(baseDate, preferredDay)
                Pair(ReminderStatus.PENDING, toEpochMillisIst(nextDate, reminder.notifyTime))
            }
        }
    }

    /**
     * Calculates the new snoozed timestamp (advances by specified days, default 1 day).
     */
    fun calculateSnoozeDate(
        daysToSnooze: Long = 1,
        referenceDate: LocalDate = LocalDate.now(ZONE_IST),
        notifyTime: String = "09:00"
    ): Long {
        val snoozedDate = referenceDate.plusDays(daysToSnooze)
        return toEpochMillisIst(snoozedDate, notifyTime)
    }

    /**
     * Determines if a reminder is due to be alerted today based on its lead days.
     *
     * Lead days are relative days before due date (e.g. [3, 1, 0]).
     * 0 means due today. Negative means overdue.
     */
    fun evaluateLeadDaysAlert(
        reminder: ReminderEntity,
        today: LocalDate = LocalDate.now(ZONE_IST)
    ): LeadDaysAlertResult {
        if (reminder.status == ReminderStatus.PAID || reminder.status == ReminderStatus.DISMISSED) {
            return LeadDaysAlertResult(shouldAlert = false, daysUntilDue = 0, isOverdue = false, isDueToday = false)
        }

        // Check if snoozed until a future date
        if (reminder.status == ReminderStatus.SNOOZED && reminder.snoozedUntilDate != null) {
            val snoozeDate = toLocalDateIst(reminder.snoozedUntilDate)
            if (snoozeDate.isAfter(today)) {
                return LeadDaysAlertResult(shouldAlert = false, daysUntilDue = ChronoUnit.DAYS.between(today, snoozeDate).toInt(), isOverdue = false, isDueToday = false)
            }
        }

        val dueDate = toLocalDateIst(reminder.nextDueDate)
        val daysUntilDue = ChronoUnit.DAYS.between(today, dueDate).toInt()

        val isOverdue = daysUntilDue < 0
        val isDueToday = daysUntilDue == 0
        val matchesLeadDay = reminder.leadDays.contains(daysUntilDue)

        val shouldAlert = isOverdue || isDueToday || matchesLeadDay

        return LeadDaysAlertResult(
            shouldAlert = shouldAlert,
            daysUntilDue = daysUntilDue,
            isOverdue = isOverdue,
            isDueToday = isDueToday
        )
    }

    data class LeadDaysAlertResult(
        val shouldAlert: Boolean,
        val daysUntilDue: Int,
        val isOverdue: Boolean,
        val isDueToday: Boolean
    )
}
