package com.example

import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.entity.HistoryEntryEntity
import com.example.data.local.entity.ReminderEntity
import com.example.data.local.entity.ReminderFrequency
import com.example.data.local.entity.ReminderStatus
import com.example.data.local.entity.ReminderType
import com.example.data.local.entity.SavingsGoalEntity
import com.example.domain.calculator.FinanceEngine
import com.example.model.CalculatorType
import com.example.security.AccountDeletionManager
import com.example.service.AiInferenceGateway
import com.example.service.GeminiChatService
import com.example.utils.AITokenManager
import com.example.utils.FavoritesManager
import com.example.utils.NexzyRemoteConfig
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.math.BigDecimal
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [24, 30, 34, 36])
class PlayStoreReadinessTest {

    @After
    fun tearDown() {
        GeminiChatService.resetGateway()
    }

    @Test
    fun `version metadata and app label match Play Store release target`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("NexzyMoney", context.getString(R.string.app_name))
        assertEquals(1, BuildConfig.VERSION_CODE)
        assertEquals("1.0.0", BuildConfig.VERSION_NAME)
    }

    @Test
    fun `manifest contains no exact alarm permissions`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val perms = pkgInfo.requestedPermissions?.toSet().orEmpty()
        assertFalse(perms.contains("android.permission.SCHEDULE_EXACT_ALARM"))
        assertFalse(perms.contains("android.permission.USE_EXACT_ALARM"))
        assertFalse(perms.contains("android.permission.READ_EXTERNAL_STORAGE"))
        assertFalse(perms.contains("android.permission.WRITE_EXTERNAL_STORAGE"))
    }

    @Test
    fun `calculators work completely offline without Firebase or Play Integrity`() {
        val sip = FinanceEngine.calculateSip(
            monthlyInvestment = 10_000.0,
            annualReturnRate = 12.0,
            tenureYears = 10
        )
        assertTrue(sip.totalValue > sip.investedAmount)

        val emi = FinanceEngine.calculateEmi(
            principal = 3_000_000.0,
            annualRatePercent = 8.5,
            tenureYears = 20
        )
        assertTrue(emi.monthlyEmi > 25_000.0)
        assertEquals(45, CalculatorType.enabledCalculators.size)
    }

    @Test
    fun `remote config JSON defaults parse cleanly without R8 reflection failures`() {
        val taxConfig = NexzyRemoteConfig.getTaxConfig("2026-27")
        assertEquals("2026-27", taxConfig.financialYear)
        assertEquals(0, BigDecimal("75000.00").compareTo(taxConfig.standardDeductionNewRegime))

        val gstSchedule = NexzyRemoteConfig.getGstRateSchedule()
        assertTrue(gstSchedule.isNotEmpty())
        assertTrue(gstSchedule.first().rates.size >= 4)
    }

    @Test
    fun `open source licenses JSON asset is valid and generated from release classpath`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val raw = context.assets.open("open_source_licenses.json").bufferedReader().use { it.readText() }
        val json = JSONObject(raw)
        val libs = json.optJSONArray("libraries")
        assertTrue("Expected generated libraries array", libs != null && libs.length() > 0)
        val fonts = json.optJSONArray("bundledFonts")
        assertTrue("Expected bundled fonts array", fonts != null && fonts.length() >= 2)
    }

    @Test
    fun `deleteAllLocalData wipes Room tables, SharedPreferences, and cached export files`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getInstance(context)

        db.historyDao().insertEntry(
            HistoryEntryEntity(
                id = UUID.randomUUID().toString(),
                calculatorId = "sip",
                mode = null,
                title = "Delete Test SIP",
                inputsJson = "{}",
                resultSummaryJson = "{}",
                createdAt = System.currentTimeMillis(),
                isFavorite = true,
                isSaved = true,
                shareCount = 0,
                rulesVersion = "TY2026-27",
                inputsHash = "test-hash"
            )
        )
        db.reminderDao().insert(
            ReminderEntity(
                id = UUID.randomUUID().toString(),
                type = ReminderType.EMI,
                title = "Delete Test EMI",
                amount = "15000.00",
                frequency = ReminderFrequency.MONTHLY,
                dueDay = 5,
                nextDueDate = System.currentTimeMillis() + 86_400_000L,
                leadDays = listOf(1),
                notifyTime = "09:00",
                status = ReminderStatus.PENDING,
                createdAt = System.currentTimeMillis()
            )
        )
        db.savingsGoalDao().insertGoal(
            SavingsGoalEntity(
                id = "delete-test-goal",
                name = "Delete Test Goal",
                category = "HOME",
                targetAmount = 500_000.0,
                currentSaved = 50_000.0,
                monthlySavingsRate = 10_000.0,
                targetDeadline = "Dec 2027"
            )
        )
        FavoritesManager.toggleFavorite(context, "sip")
        val favoritesPrefs = context.getSharedPreferences("nexzy_money_favorites_prefs", Context.MODE_PRIVATE)
        assertTrue(favoritesPrefs.contains("favorite_calculator_ids"))
        val tempPdf = File(context.cacheDir, "test_export_delete_check.pdf").apply { writeText("pdf") }
        val reportSubdirFile = File(File(context.cacheDir, "reports").apply { mkdirs() }, "report_check.pdf").apply {
            writeText("pdf")
        }
        val shareCardSubdirFile = File(File(context.cacheDir, "share_cards").apply { mkdirs() }, "card_check.png").apply {
            writeText("png")
        }

        val report = AccountDeletionManager.deleteAllLocalData(context)

        assertEquals(7, report.clearedRoomTables)
        assertTrue(report.clearedPreferencesCount >= 7)
        assertEquals(0, db.historyDao().getAllHistoryList().size)
        assertEquals(0, db.reminderDao().getAllReminders().size)
        assertEquals(0, db.savingsGoalDao().getGoalCount())
        assertFalse(tempPdf.exists())
        assertFalse(reportSubdirFile.exists())
        assertFalse(shareCardSubdirFile.exists())
        assertTrue(favoritesPrefs.all.isEmpty())
        assertFalse(favoritesPrefs.contains("favorite_calculator_ids"))
        assertEquals(
            setOf("sip", "income_tax", "hra", "home_loan_emi"),
            FavoritesManager.getFavorites(context)
        )
    }

    @Test
    fun `GeminiChatService enforces burst rate limit and educational disclaimer`() = runBlocking {
        GeminiChatService.resetGateway()
        var capturedInstruction = ""
        GeminiChatService.aiGateway = AiInferenceGateway { _, systemInstruction, _, _ ->
            capturedInstruction = systemInstruction
            "Educational response"
        }

        val first = GeminiChatService.sendMessage(
            history = emptyList(),
            userMessage = "Explain SIP compounding",
            nowEpochMs = 100_000L
        )
        assertTrue(first.isSuccess)
        assertTrue(capturedInstruction.contains("educational", ignoreCase = true))
        assertTrue(capturedInstruction.contains("NOT a SEBI-registered", ignoreCase = true))

        // Immediate follow-up within 3s cooldown must be rate limited
        val second = GeminiChatService.sendMessage(
            history = emptyList(),
            userMessage = "Another immediate question",
            nowEpochMs = 101_000L
        )
        assertTrue(second.isFailure)
        assertTrue(second.exceptionOrNull()?.message.orEmpty().contains("Rate limit", ignoreCase = true))

        // After cooldown elapses, request succeeds again
        val third = GeminiChatService.sendMessage(
            history = emptyList(),
            userMessage = "Question after cooldown",
            nowEpochMs = 104_000L
        )
        assertTrue(third.isSuccess)
    }

    @Test
    fun `AITokenManager enforces daily quota limit`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("nexzy_ai_token_prefs", Context.MODE_PRIVATE).edit().clear().commit()

        assertEquals(AITokenManager.DAILY_FREE_TOKENS, AITokenManager.getRemainingTokens(context))
        repeat(AITokenManager.DAILY_FREE_TOKENS) {
            assertTrue(AITokenManager.consumeToken(context))
        }
        assertEquals(0, AITokenManager.getRemainingTokens(context))
        assertFalse(AITokenManager.consumeToken(context))
    }
}
