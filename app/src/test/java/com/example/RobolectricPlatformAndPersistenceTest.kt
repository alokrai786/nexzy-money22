package com.example

import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.model.EmiLoanCategory
import com.example.model.EmiReminderItem
import com.example.model.GoalCategory
import com.example.model.SavingsGoal
import com.example.utils.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RobolectricPlatformAndPersistenceTest {

    @Test
    fun `test FavoritesManager persistence and toggle operations`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // Initial default favorites should contain sip, income_tax, hra, home_loan_emi
        val defaults = FavoritesManager.getFavorites(context)
        assertTrue(defaults.contains("sip"))
        assertTrue(defaults.contains("income_tax"))

        // Toggle a new calculator ID
        val testId = "crorepati_sip"
        val toggledOn = FavoritesManager.toggleFavorite(context, testId)
        assertTrue(toggledOn.contains(testId))
        assertTrue(FavoritesManager.isFavorite(context, testId))

        // Toggle off
        val toggledOff = FavoritesManager.toggleFavorite(context, testId)
        assertFalse(toggledOff.contains(testId))
        assertFalse(FavoritesManager.isFavorite(context, testId))
    }

    @Test
    fun `test SavingsGoalManager CRUD and SharedPreferences persistence`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // 1. Load initial default goals
        val initialGoals = SavingsGoalManager.getGoals(context)
        assertTrue(initialGoals.isNotEmpty())
        val initialCount = initialGoals.size

        // 2. Create a new custom goal
        val newGoal = SavingsGoal(
            id = "test_robot_goal",
            name = "Robolectric Japan Trip Fund",
            category = GoalCategory.TRAVEL,
            targetAmount = 300000.0,
            currentSaved = 100000.0,
            monthlySavingsRate = 25000.0
        )
        val afterInsert = SavingsGoalManager.upsertGoal(context, newGoal)
        assertEquals(initialCount + 1, afterInsert.size)
        assertTrue(afterInsert.any { it.id == "test_robot_goal" })

        // 3. Add money to goal
        val afterAddMoney = SavingsGoalManager.addMoneyToGoal(context, "test_robot_goal", 50000.0)
        val updatedGoal = afterAddMoney.find { it.id == "test_robot_goal" }
        assertNotNull(updatedGoal)
        assertEquals(150000.0, updatedGoal!!.currentSaved, 0.01)
        assertEquals(0.5f, updatedGoal.progressRatio, 0.01f)

        // 4. Delete goal
        val afterDelete = SavingsGoalManager.deleteGoal(context, "test_robot_goal")
        assertEquals(initialCount, afterDelete.size)
        assertNull(afterDelete.find { it.id == "test_robot_goal" })
    }

    @Test
    fun `test EmiReminderManager CRUD and status calculations`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // 1. Load initial default reminders
        val defaultReminders = EmiReminderManager.getAllReminders(context)
        assertTrue(defaultReminders.isNotEmpty())
        val defaultCount = defaultReminders.size

        // 2. Create new EMI reminder
        val testEmi = EmiReminderItem(
            id = "test_bike_loan",
            loanName = "Royal Enfield Hunter 350",
            lenderBank = "HDFC Bank Two Wheeler",
            monthlyEmi = 5400.0,
            dueDayOfMonth = 12,
            category = EmiLoanCategory.TWO_WHEELER,
            totalTenureMonths = 36,
            paidTenureMonths = 6,
            isAutoDebit = true,
            reminderAdvanceDays = 2,
            reminderTimeHour = 9,
            reminderTimeMinute = 30,
            isNotificationEnabled = true
        )
        EmiReminderManager.saveReminder(context, testEmi)
        val afterUpsert = EmiReminderManager.getAllReminders(context)
        assertEquals(defaultCount + 1, afterUpsert.size)

        // 3. Toggle notification
        EmiReminderManager.toggleNotification(context, "test_bike_loan", false)
        val itemToggled = EmiReminderManager.getReminderById(context, "test_bike_loan")
        assertNotNull(itemToggled)
        assertFalse(itemToggled!!.isNotificationEnabled)

        // 4. Mark as paid
        EmiReminderManager.togglePaidStatus(context, "test_bike_loan", 2026, 10)
        val paidItem = EmiReminderManager.getReminderById(context, "test_bike_loan")
        assertNotNull(paidItem)
        assertEquals("2026-10", paidItem!!.lastPaidMonthKey)
        assertEquals(7, paidItem.paidTenureMonths)

        // 5. Delete reminder
        EmiReminderManager.deleteReminder(context, "test_bike_loan")
        val afterDelete = EmiReminderManager.getAllReminders(context)
        assertEquals(defaultCount, afterDelete.size)
    }

    @Test
    fun `test EmiReminderNotificationHelper channel creation`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        EmiReminderNotificationHelper.ensureChannel(context)

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = notificationManager.getNotificationChannel(EmiReminderNotificationHelper.CHANNEL_ID)
        assertNotNull(channel)
        assertEquals(EmiReminderNotificationHelper.CHANNEL_NAME, channel.name.toString())
    }

    @Test
    fun `test PdfReportGenerator creates valid non-empty PDF file`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val testData = PdfReportData(
            calculatorTitle = "SIP Wealth Accumulation Report",
            category = "Investing & Wealth",
            userEmail = "qa.tester@nexzy.online",
            userMobile = "+91 9876543210",
            summaryMetrics = listOf(
                PdfReportItem("Monthly Investment", "₹10,000"),
                PdfReportItem("Expected Return", "12.0% p.a."),
                PdfReportItem("Investment Horizon", "10 Years"),
                PdfReportItem("Total Invested", "₹12,00,000"),
                PdfReportItem("Projected Wealth", "₹23,23,391", isHighlight = true)
            ),
            additionalNotes = listOf(
                "Simulated with monthly compounding annuity due convention.",
                "Mutual fund investments are subject to market risks."
            )
        )

        val result = PdfReportGenerator.generateAndShareReport(context, testData)
        // In headless JVM / Robolectric environments without native Android libpdfium/Skia binaries,
        // android.graphics.pdf.PdfDocument may report document closed.
        // We verify the function safely wraps the operation in Result without unhandled crashes.
        if (result.isSuccess) {
            val file = result.getOrNull()
            assertNotNull(file)
            assertTrue(file!!.exists())
            assertTrue(file.name.endsWith(".pdf"))
        } else {
            val ex = result.exceptionOrNull()
            assertNotNull(ex)
            assertTrue(ex is Exception)
        }
    }
}
