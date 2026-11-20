package com.example

import android.app.AlarmManager
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import com.example.data.local.AppDatabase
import com.example.data.local.entity.ReminderEntity
import com.example.data.local.entity.ReminderFrequency
import com.example.data.local.entity.ReminderStatus
import com.example.data.local.entity.ReminderType
import com.example.data.repository.CurrencyConversionRepository
import com.example.data.repository.ReminderRepository
import com.example.model.CalculatorType
import com.example.model.GlobalCurrency
import com.example.model.GoalCategory
import com.example.model.SavingsGoal
import com.example.security.FirebaseAppCheckManager
import com.example.ui.screens.ProfileTabScreen
import com.example.ui.screens.sanitizeCurrencyDecimalInput
import com.example.ui.theme.NexzyMoneyTheme
import com.example.utils.ReminderDateCalculator
import com.example.utils.ReminderScheduler
import com.example.utils.SavingsGoalManager
import com.example.utils.ThemeMode
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CoreFeaturesVerificationRegressionTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        context.getSharedPreferences("nexzy_money_savings_goals", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseAppCheckManager.configureAppCheck(context, null)
        }
    }

    @Test
    fun `deleting all savings goals persists empty list instead of resurrecting defaults`() {
        val initial = SavingsGoalManager.getGoals(context)
        assertEquals(3, initial.size)

        for (goal in initial) {
            SavingsGoalManager.deleteGoal(context, goal.id)
        }

        val reloaded = SavingsGoalManager.getGoals(context)
        assertTrue("Deleting all goals must stay empty across reload", reloaded.isEmpty())
    }

    @Test
    fun `savings goal zero target is never completed and addMoneyToGoal rejects non-positive amounts`() {
        val zeroTargetGoal = SavingsGoal(
            id = "zero_target",
            name = "Invalid Target",
            category = GoalCategory.CUSTOM,
            targetAmount = 0.0,
            currentSaved = 0.0,
            monthlySavingsRate = 1000.0
        )
        assertFalse(zeroTargetGoal.isCompleted)
        assertEquals(0f, zeroTargetGoal.progressRatio, 0.0001f)

        val validGoal = SavingsGoal(
            id = "goal_valid_add",
            name = "Emergency Reserve",
            category = GoalCategory.EMERGENCY,
            targetAmount = 100_000.0,
            currentSaved = 20_000.0,
            monthlySavingsRate = 10_000.0
        )
        SavingsGoalManager.upsertGoal(context, validGoal)

        val afterNegative = SavingsGoalManager.addMoneyToGoal(context, validGoal.id, -5_000.0)
        assertEquals(20_000.0, afterNegative.first { it.id == validGoal.id }.currentSaved, 0.01)

        val afterZero = SavingsGoalManager.addMoneyToGoal(context, validGoal.id, 0.0)
        assertEquals(20_000.0, afterZero.first { it.id == validGoal.id }.currentSaved, 0.01)

        val afterValid = SavingsGoalManager.addMoneyToGoal(context, validGoal.id, 30_000.0)
        val updated = afterValid.first { it.id == validGoal.id }
        assertEquals(50_000.0, updated.currentSaved, 0.01)
        assertEquals(0.5f, updated.progressRatio, 0.001f)
        assertEquals(50, updated.progressPercent)
        assertFalse(updated.isCompleted)
    }

    @Test
    fun `currency decimal input sanitizer allows at most one decimal point`() {
        assertEquals("12.34", sanitizeCurrencyDecimalInput("12.3.4"))
        assertEquals("1000.50", sanitizeCurrencyDecimalInput("$1,000.50abc"))
        assertEquals(".5", sanitizeCurrencyDecimalInput("..5.."))
        assertEquals("", sanitizeCurrencyDecimalInput("abc---"))
    }

    @Test
    fun `currency labels accurately describe indicative offline rates without false live claims`() {
        val subForex = context.getString(R.string.sub_forex)
        assertFalse("sub_forex must not claim live rates", subForex.contains("live", ignoreCase = true))
        assertFalse(
            "CURRENCY_CONVERTER shortDesc must not claim live rates",
            CalculatorType.CURRENCY_CONVERTER.shortDesc.contains("live", ignoreCase = true)
        )
    }

    @Test
    fun `currency conversion repository persists custom exchange rates and resets to default`() = runBlocking {
        val db = AppDatabase.getInstance(context)
        val repo = CurrencyConversionRepository(db.currencyConversionDao(), db.cachedExchangeRateDao())

        repo.saveCustomExchangeRate(GlobalCurrency.USD.code, 89.75)
        val customRate = repo.getOfflineExchangeRate(GlobalCurrency.USD.code)
        assertNotNull(customRate)
        assertEquals(89.75, customRate!!, 0.001)

        val allAfterCustom = repo.allCachedRates.first()
        val usdRow = allAfterCustom.firstOrNull { it.currencyCode == GlobalCurrency.USD.code }
        assertNotNull(usdRow)
        assertTrue(usdRow!!.isCustomRate)
        assertEquals(89.75, usdRow.inrRate, 0.001)

        repo.resetExchangeRateToDefault(GlobalCurrency.USD)
        val allAfterReset = repo.allCachedRates.first()
        val resetRow = allAfterReset.firstOrNull { it.currencyCode == GlobalCurrency.USD.code }
        assertNotNull(resetRow)
        assertFalse(resetRow!!.isCustomRate)
        assertEquals(GlobalCurrency.USD.defaultInrRate, resetRow.inrRate, 0.001)

        val loggedId = repo.logConversion(
            sourceCurrency = "USD",
            targetCurrency = "INR",
            inputAmount = 100.0,
            convertedAmount = 8720.0,
            exchangeRate = 87.20
        )
        assertTrue(loggedId > 0)
        val history = repo.recentConversions.first()
        assertTrue(history.any { it.id == loggedId && it.convertedAmount == 8720.0 })
        repo.deleteConversion(loggedId)
    }

    @Test
    fun `reminder repository CRUD and snoozed alarm scheduling use snoozedUntilDate`() = runBlocking {
        val db = AppDatabase.getInstance(context)
        db.reminderDao().deleteAll()
        val repo = ReminderRepository(context)

        val today = LocalDate.now(ReminderDateCalculator.ZONE_IST)
        val pastDueEpoch = ReminderDateCalculator.toEpochMillisIst(today.minusDays(1), "09:00")
        val reminder = ReminderEntity(
            id = "rem_snooze_regression",
            type = ReminderType.EMI,
            title = "HDFC Home Loan",
            amount = "35000",
            frequency = ReminderFrequency.MONTHLY,
            dueDay = today.dayOfMonth,
            nextDueDate = pastDueEpoch,
            status = ReminderStatus.PENDING
        )

        repo.saveReminder(reminder)
        assertEquals("HDFC Home Loan", repo.getReminderById(reminder.id)?.title)

        // Snooze by 1 day -> alarm must schedule at future snoozedUntilDate, not past nextDueDate
        repo.snoozeReminder(reminder.id, days = 1)
        val snoozed = repo.getReminderById(reminder.id)
        assertNotNull(snoozed)
        assertEquals(ReminderStatus.SNOOZED, snoozed!!.status)
        assertNotNull(snoozed.snoozedUntilDate)

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarmManager = shadowOf(alarmManager)
        val scheduled = shadowAlarmManager.scheduledAlarms
        assertTrue(
            "Snoozed reminder must schedule a future alarm at snoozedUntilDate",
            scheduled.any { it.triggerAtTime == snoozed.snoozedUntilDate }
        )

        // Mark paid advances recurring monthly reminder back to PENDING in the next cycle
        repo.markAsPaid(reminder.id)
        val afterPaid = repo.getReminderById(reminder.id)
        assertNotNull(afterPaid)
        assertEquals(ReminderStatus.PENDING, afterPaid!!.status)
        assertTrue(afterPaid.nextDueDate > pastDueEpoch)

        // Delete removes reminder
        repo.deleteReminder(reminder.id)
        assertNull(repo.getReminderById(reminder.id))
    }

    @Test
    fun `profile tab renders privacy policy row and opens privacy disclosure dialog`() {
        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = ThemeMode.LIGHT) {
                ProfileTabScreen(
                    themeMode = ThemeMode.LIGHT,
                    onSelectThemeMode = {},
                    onOpenCloudAccount = {},
                    onOpenSecuritySettings = {},
                    onNavigateToTab = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("profile_tab_screen")
            .performScrollToNode(hasTestTag("profile_privacy_policy_row"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("profile_privacy_policy_row")
            .assertIsDisplayed()
            .performClick()

        composeTestRule.onNodeWithText("Open Full Policy").assertIsDisplayed()
    }
}
