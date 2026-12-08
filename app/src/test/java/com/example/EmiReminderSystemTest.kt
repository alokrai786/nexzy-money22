package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.model.EmiLoanCategory
import com.example.model.EmiPaymentStatus
import com.example.model.EmiReminderItem
import com.example.utils.EmiReminderManager
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
class EmiReminderSystemTest {

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        // Reset shared preferences before each test
        context.getSharedPreferences("nexzy_money_emi_reminders", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun testDefaultRemindersLoaded() {
        val reminders = EmiReminderManager.getAllReminders(context)
        assertNotNull(reminders)
        assertTrue(reminders.isNotEmpty())
        assertEquals(3, reminders.size)
        assertTrue(reminders.all { it.accountNumberLast4 == "XXXX" })
    }

    @Test
    fun testSaveAndRetrieveNewLoanReminder() {
        val newLoan = EmiReminderItem(
            id = "test_loan_123",
            loanName = "Axis Bank Car Loan",
            lenderBank = "Axis Bank",
            monthlyEmi = 18500.0,
            dueDayOfMonth = 15,
            category = EmiLoanCategory.CAR,
            totalTenureMonths = 60,
            paidTenureMonths = 10,
            isAutoDebit = true,
            reminderAdvanceDays = 3,
            accountNumberLast4 = "9988",
            notes = "Test notes"
        )

        EmiReminderManager.saveReminder(context, newLoan)

        val retrieved = EmiReminderManager.getReminderById(context, "test_loan_123")
        assertNotNull(retrieved)
        assertEquals("Axis Bank Car Loan", retrieved?.loanName)
        assertEquals(18500.0, retrieved?.monthlyEmi ?: 0.0, 0.01)
        assertEquals(15, retrieved?.dueDayOfMonth)
        assertEquals("9988", retrieved?.accountNumberLast4)
        assertTrue(retrieved?.isAutoDebit == true)
    }

    @Test
    fun testDeleteLoanReminder() {
        val loan = EmiReminderItem(
            id = "loan_to_delete",
            loanName = "Temporary BNPL Loan",
            lenderBank = "Simpl",
            monthlyEmi = 2500.0,
            dueDayOfMonth = 20,
            category = EmiLoanCategory.CREDIT_CARD
        )
        EmiReminderManager.saveReminder(context, loan)
        assertNotNull(EmiReminderManager.getReminderById(context, "loan_to_delete"))

        EmiReminderManager.deleteReminder(context, "loan_to_delete")
        assertNull(EmiReminderManager.getReminderById(context, "loan_to_delete"))
    }

    @Test
    fun testTogglePaidStatus() {
        val reminders = EmiReminderManager.getAllReminders(context)
        val first = reminders.first()

        val calendar = Calendar.getInstance()
        val year = calendar.get(Calendar.YEAR)
        val month1Indexed = calendar.get(Calendar.MONTH) + 1

        assertFalse(first.isPaidForMonth(year, month1Indexed))

        EmiReminderManager.togglePaidStatus(context, first.id, year, month1Indexed)
        val updated = EmiReminderManager.getReminderById(context, first.id)
        assertNotNull(updated)
        assertTrue(updated!!.isPaidForMonth(year, month1Indexed))
        assertTrue(updated.isPaidForCurrentMonth())

        // Toggle again to unmark
        EmiReminderManager.togglePaidStatus(context, first.id, year, month1Indexed)
        val unmarked = EmiReminderManager.getReminderById(context, first.id)
        assertFalse(unmarked!!.isPaidForMonth(year, month1Indexed))
    }

    @Test
    fun testApproachingRemindersLogic() {
        val calendar = Calendar.getInstance()
        val today = calendar.get(Calendar.DAY_OF_MONTH)

        // Create a loan due today
        val loanDueToday = EmiReminderItem(
            id = "due_today_loan",
            loanName = "Due Today Loan",
            lenderBank = "HDFC",
            monthlyEmi = 12000.0,
            dueDayOfMonth = today,
            category = EmiLoanCategory.PERSONAL
        )
        EmiReminderManager.saveReminder(context, loanDueToday)

        val approaching = EmiReminderManager.getApproachingReminders(context, withinDays = 5)
        assertTrue(approaching.any { it.id == "due_today_loan" })

        val dueItem = approaching.first { it.id == "due_today_loan" }
        assertEquals(EmiPaymentStatus.DUE_TODAY, dueItem.getPaymentStatus())
        assertEquals(0, dueItem.getDaysUntilDue())

        // When marked as paid, it should no longer be in approaching list
        EmiReminderManager.markAsPaidCurrentMonth(context, "due_today_loan")
        val approachingAfterPaid = EmiReminderManager.getApproachingReminders(context, withinDays = 5)
        assertFalse(approachingAfterPaid.any { it.id == "due_today_loan" })
    }

    @Test
    fun testTotalMonthlyOutflow() {
        val total = EmiReminderManager.getTotalMonthlyOutflow(context)
        // 38500 + 16800 + 7490 = 62790
        assertEquals(62790.0, total, 0.01)
    }

    @Test
    fun testLoanEmiCalculationAndAmortization() {
        // ₹45 Lakhs at 8.5% p.a. for 20 years
        val emiResult = com.example.utils.FinancialCalculators.calculateHomeLoanEmi(
            principal = 4_500_000.0,
            annualRate = 8.5,
            tenureYears = 20
        )

        // Expected monthly reducing balance EMI is ~₹39,052.05
        assertEquals(39052.05, emiResult.monthlyEmi, 0.5)
        assertTrue(emiResult.totalPayment > 4_500_000.0)
        assertTrue(emiResult.totalInterest > 0)
        assertEquals(emiResult.totalPayment, 4_500_000.0 + emiResult.totalInterest, 1.0)

        // Verify amortization schedule
        val schedule = com.example.utils.FinancialCalculators.generateAmortizationSchedule(
            principal = 4_500_000.0,
            annualRate = 8.5,
            tenureYears = 20
        )
        assertEquals(20, schedule.size)
        // Final year balance should be near 0
        assertEquals(0.0, schedule.last().remainingBalance, 1.0)
    }

    @Test
    fun testSaveEmiFromCalculatorAsRecurringReminder() {
        // Calculate loan EMI
        val principal = 1_200_000.0
        val rate = 9.15
        val tenureYears = 5
        val emiResult = com.example.utils.FinancialCalculators.calculateHomeLoanEmi(principal, rate, tenureYears)

        val reminderId = "loan_emi_calc_test_car"
        val reminder = EmiReminderItem(
            id = reminderId,
            loanName = "SBI Car Loan EMI",
            lenderBank = "State Bank of India",
            monthlyEmi = emiResult.monthlyEmi,
            dueDayOfMonth = 10,
            category = EmiLoanCategory.CAR,
            totalTenureMonths = tenureYears * 12,
            paidTenureMonths = 0,
            isAutoDebit = true,
            reminderAdvanceDays = 2,
            isNotificationEnabled = true,
            notes = "Scheduled from Loan EMI Calculator"
        )

        EmiReminderManager.saveReminder(context, reminder)

        val retrieved = EmiReminderManager.getReminderById(context, reminderId)
        assertNotNull(retrieved)
        assertEquals("SBI Car Loan EMI", retrieved?.loanName)
        assertEquals(emiResult.monthlyEmi, retrieved?.monthlyEmi ?: 0.0, 0.01)
        assertEquals(10, retrieved?.dueDayOfMonth)
        assertTrue(retrieved?.isAutoDebit == true)
    }
}
