package com.example

import com.example.data.local.entity.ReminderEntity
import com.example.data.local.entity.ReminderFrequency
import com.example.data.local.entity.ReminderStatus
import com.example.data.local.entity.ReminderType
import com.example.utils.ReminderDateCalculator
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class UnifiedReminderLogicTest {

    @Test
    fun testMonthEndClamping30DayMonths() {
        // Day 31 requested in April (which only has 30 days)
        val aprilDay = ReminderDateCalculator.getEffectiveDayForMonth(2026, 4, 31)
        assertEquals(30, aprilDay)

        // Day 31 requested in June, September, November (30-day months)
        assertEquals(30, ReminderDateCalculator.getEffectiveDayForMonth(2026, 6, 31))
        assertEquals(30, ReminderDateCalculator.getEffectiveDayForMonth(2026, 9, 31))
        assertEquals(30, ReminderDateCalculator.getEffectiveDayForMonth(2026, 11, 31))

        // Day 31 requested in January, March, May, July, August, October, December (31-day months)
        assertEquals(31, ReminderDateCalculator.getEffectiveDayForMonth(2026, 1, 31))
        assertEquals(31, ReminderDateCalculator.getEffectiveDayForMonth(2026, 3, 31))
        assertEquals(31, ReminderDateCalculator.getEffectiveDayForMonth(2026, 12, 31))
    }

    @Test
    fun testLeapYearFebruaryHandling() {
        // Year 2024 is a leap year (February has 29 days)
        assertTrue(ReminderDateCalculator.isLeapYear(2024))
        assertEquals(29, ReminderDateCalculator.getEffectiveDayForMonth(2024, 2, 31))
        assertEquals(29, ReminderDateCalculator.getEffectiveDayForMonth(2024, 2, 29))

        // Year 2025, 2026, 2027 are common years (February has 28 days)
        assertFalse(ReminderDateCalculator.isLeapYear(2025))
        assertFalse(ReminderDateCalculator.isLeapYear(2026))
        assertEquals(28, ReminderDateCalculator.getEffectiveDayForMonth(2025, 2, 31))
        assertEquals(28, ReminderDateCalculator.getEffectiveDayForMonth(2026, 2, 31))
        assertEquals(28, ReminderDateCalculator.getEffectiveDayForMonth(2026, 2, 29))

        // Year 2028 is the next leap year
        assertTrue(ReminderDateCalculator.isLeapYear(2028))
        assertEquals(29, ReminderDateCalculator.getEffectiveDayForMonth(2028, 2, 31))
    }

    @Test
    fun testMonthlyFrequencyAdvancementWithMonthEnd() {
        // Starting from Jan 31 in a non-leap year (2025)
        val jan31 = LocalDate.of(2025, 1, 31)
        val febDue = ReminderDateCalculator.getNextMonthlyDueDate(jan31, preferredDueDay = 31)
        assertEquals(LocalDate.of(2025, 2, 28), febDue)

        // Starting from Feb 28, advancing to March should restore the preferred 31st
        val marchDue = ReminderDateCalculator.getNextMonthlyDueDate(febDue, preferredDueDay = 31)
        assertEquals(LocalDate.of(2025, 3, 31), marchDue)

        // Starting from March 31, advancing to April clamps to 30
        val aprilDue = ReminderDateCalculator.getNextMonthlyDueDate(marchDue, preferredDueDay = 31)
        assertEquals(LocalDate.of(2025, 4, 30), aprilDue)
    }

    @Test
    fun testQuarterlyFrequencyAdvancement() {
        // Jan 15 -> April 15 (plus 3 months)
        val jan15 = LocalDate.of(2026, 1, 15)
        val q1Next = ReminderDateCalculator.getNextQuarterlyDueDate(jan15, preferredDueDay = 15)
        assertEquals(LocalDate.of(2026, 4, 15), q1Next)

        // Nov 30 -> Feb 28 (clamps to month-end of February in 2027)
        val nov30 = LocalDate.of(2026, 11, 30)
        val qNext = ReminderDateCalculator.getNextQuarterlyDueDate(nov30, preferredDueDay = 30)
        assertEquals(LocalDate.of(2027, 2, 28), qNext)
    }

    @Test
    fun testYearlyFrequencyAdvancementLeapYearEdgeCase() {
        // Feb 29, 2024 (leap year) -> advancing 1 year to non-leap year 2025
        val leapDay = LocalDate.of(2024, 2, 29)
        val nextYearDue = ReminderDateCalculator.getNextYearlyDueDate(leapDay, preferredDueDay = 29)
        assertEquals(LocalDate.of(2025, 2, 28), nextYearDue)

        // Advancing from 2025 by 1 year preserves day 29 in next leap year or clamps
        val normalDate = LocalDate.of(2026, 8, 10)
        val nextYearNormal = ReminderDateCalculator.getNextYearlyDueDate(normalDate, preferredDueDay = 10)
        assertEquals(LocalDate.of(2027, 8, 10), nextYearNormal)
    }

    @Test
    fun testAdvanceDueDateOnPaymentMonthlyVsOnce() {
        val today = LocalDate.of(2026, 5, 5)

        // Recurring Monthly Reminder
        val monthlyReminder = ReminderEntity(
            id = "rem_monthly_1",
            type = ReminderType.EMI,
            title = "Home Loan EMI",
            amount = "38500",
            frequency = ReminderFrequency.MONTHLY,
            dueDay = 10,
            nextDueDate = ReminderDateCalculator.toEpochMillisIst(LocalDate.of(2026, 5, 10)),
            status = ReminderStatus.PENDING
        )

        val (monthlyStatus, nextDueEpoch) = ReminderDateCalculator.advanceDueDateOnPayment(monthlyReminder, today)
        assertEquals(ReminderStatus.PENDING, monthlyStatus)
        val nextDueDate = ReminderDateCalculator.toLocalDateIst(nextDueEpoch)
        assertEquals(LocalDate.of(2026, 6, 10), nextDueDate)

        // One-time Reminder
        val onceReminder = ReminderEntity(
            id = "rem_once_1",
            type = ReminderType.TAX,
            title = "Advance Tax Q1",
            amount = "15000",
            frequency = ReminderFrequency.ONCE,
            dueDay = 15,
            nextDueDate = ReminderDateCalculator.toEpochMillisIst(LocalDate.of(2026, 6, 15)),
            status = ReminderStatus.PENDING
        )

        val (onceStatus, onceNextDueEpoch) = ReminderDateCalculator.advanceDueDateOnPayment(onceReminder, today)
        assertEquals(ReminderStatus.PAID, onceStatus)
        assertEquals(onceReminder.nextDueDate, onceNextDueEpoch)
    }

    @Test
    fun testSnoozeCalculationOneDay() {
        val reference = LocalDate.of(2026, 7, 20)
        val snoozedEpoch = ReminderDateCalculator.calculateSnoozeDate(
            daysToSnooze = 1,
            referenceDate = reference,
            notifyTime = "09:00"
        )
        val snoozedDate = ReminderDateCalculator.toLocalDateIst(snoozedEpoch)
        assertEquals(LocalDate.of(2026, 7, 21), snoozedDate)
    }

    @Test
    fun testLeadDaysAlertEvaluation() {
        val today = LocalDate.of(2026, 9, 10)

        // Reminder due on Sep 13 (3 days away) -> Matches default lead day 3
        val remDueIn3Days = ReminderEntity(
            id = "lead_3_test",
            type = ReminderType.SIP,
            title = "Nifty 50 Index SIP",
            amount = "10000",
            nextDueDate = ReminderDateCalculator.toEpochMillisIst(LocalDate.of(2026, 9, 13)),
            leadDays = listOf(3, 1, 0),
            status = ReminderStatus.PENDING
        )
        val res3 = ReminderDateCalculator.evaluateLeadDaysAlert(remDueIn3Days, today)
        assertTrue(res3.shouldAlert)
        assertEquals(3, res3.daysUntilDue)
        assertFalse(res3.isDueToday)
        assertFalse(res3.isOverdue)

        // Reminder due on Sep 11 (1 day away) -> Matches default lead day 1
        val remDueIn1Day = remDueIn3Days.copy(nextDueDate = ReminderDateCalculator.toEpochMillisIst(LocalDate.of(2026, 9, 11)))
        val res1 = ReminderDateCalculator.evaluateLeadDaysAlert(remDueIn1Day, today)
        assertTrue(res1.shouldAlert)
        assertEquals(1, res1.daysUntilDue)

        // Reminder due TODAY (Sep 10) -> Matches lead day 0
        val remDueToday = remDueIn3Days.copy(nextDueDate = ReminderDateCalculator.toEpochMillisIst(LocalDate.of(2026, 9, 10)))
        val resToday = ReminderDateCalculator.evaluateLeadDaysAlert(remDueToday, today)
        assertTrue(resToday.shouldAlert)
        assertTrue(resToday.isDueToday)
        assertEquals(0, resToday.daysUntilDue)

        // Reminder OVERDUE (Sep 8)
        val remOverdue = remDueIn3Days.copy(nextDueDate = ReminderDateCalculator.toEpochMillisIst(LocalDate.of(2026, 9, 8)))
        val resOverdue = ReminderDateCalculator.evaluateLeadDaysAlert(remOverdue, today)
        assertTrue(resOverdue.shouldAlert)
        assertTrue(resOverdue.isOverdue)

        // Reminder due in 5 days (not in lead days [3, 1, 0]) -> Should NOT alert
        val remDueIn5Days = remDueIn3Days.copy(nextDueDate = ReminderDateCalculator.toEpochMillisIst(LocalDate.of(2026, 9, 15)))
        val res5 = ReminderDateCalculator.evaluateLeadDaysAlert(remDueIn5Days, today)
        assertFalse(res5.shouldAlert)

        // Paid Reminder -> Should NOT alert
        val remPaid = remDueToday.copy(status = ReminderStatus.PAID)
        val resPaid = ReminderDateCalculator.evaluateLeadDaysAlert(remPaid, today)
        assertFalse(resPaid.shouldAlert)
    }
}
