package com.example.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import org.json.JSONObject
import com.example.data.local.dao.AIFeedbackDao
import com.example.data.local.dao.CachedExchangeRateDao
import com.example.data.local.dao.CurrencyConversionDao
import com.example.data.local.dao.FinancialRuleDao
import com.example.data.local.dao.GoalContributionDao
import com.example.data.local.dao.SavedCalculationPlanDao
import com.example.data.local.dao.SavingsGoalDao
import com.example.data.local.entity.AIFeedbackEntity
import com.example.data.local.entity.CachedExchangeRateEntity
import com.example.data.local.entity.CurrencyConversionEntity
import com.example.data.local.entity.FinancialRuleEntity
import com.example.data.local.entity.GoalContributionEntity
import com.example.data.local.entity.SavedCalculationPlanEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.model.GlobalCurrency
import com.example.model.GoalCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

import androidx.room.migration.Migration

import androidx.room.TypeConverters
import com.example.data.local.converters.ReminderConverters
import com.example.data.local.dao.ReminderDao
import com.example.data.local.entity.ReminderEntity

/**
 * NexzyMoney Core Room Database for offline-first financial calculations,
 * currency conversion logging, user savings goal tracking, saved calculation plans,
 * versioned financial rules, local AI quality feedback, and unified due date reminders.
 */
@Database(
    entities = [
        CurrencyConversionEntity::class,
        SavingsGoalEntity::class,
        GoalContributionEntity::class,
        CachedExchangeRateEntity::class,
        SavedCalculationPlanEntity::class,
        FinancialRuleEntity::class,
        AIFeedbackEntity::class,
        ReminderEntity::class,
        com.example.data.local.entity.HistoryEntryEntity::class
    ],
    version = 7,
    exportSchema = true
)
@TypeConverters(ReminderConverters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun currencyConversionDao(): CurrencyConversionDao
    abstract fun savingsGoalDao(): SavingsGoalDao
    abstract fun goalContributionDao(): GoalContributionDao
    abstract fun cachedExchangeRateDao(): CachedExchangeRateDao
    abstract fun savedCalculationPlanDao(): SavedCalculationPlanDao
    abstract fun financialRuleDao(): FinancialRuleDao
    abstract fun aiFeedbackDao(): AIFeedbackDao
    abstract fun reminderDao(): ReminderDao
    abstract fun historyDao(): com.example.data.local.dao.HistoryDao

    companion object {
        private const val DATABASE_NAME = "nexzymoney_offline.db"

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE financial_rules ADD COLUMN lastSourceVerificationEpochMs INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE financial_rules ADD COLUMN isStale INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS ai_feedback (
                        id TEXT NOT NULL PRIMARY KEY,
                        aiResponseId TEXT NOT NULL,
                        rating TEXT NOT NULL,
                        selectedReasons TEXT NOT NULL,
                        comment TEXT,
                        responseCategory TEXT NOT NULL DEFAULT 'GENERAL_FINANCE',
                        languageOrVoiceMode TEXT NOT NULL DEFAULT 'TEXT',
                        appVersion TEXT NOT NULL DEFAULT '1.0',
                        timestamp INTEGER NOT NULL,
                        pseudonymousUserId TEXT,
                        isSynced INTEGER NOT NULL DEFAULT 0
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_ai_feedback_aiResponseId ON ai_feedback (aiResponseId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_ai_feedback_timestamp ON ai_feedback (timestamp)")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS reminders (
                        id TEXT NOT NULL PRIMARY KEY,
                        type TEXT NOT NULL,
                        title TEXT NOT NULL,
                        amount TEXT NOT NULL,
                        frequency TEXT NOT NULL,
                        dueDay INTEGER,
                        nextDueDate INTEGER NOT NULL,
                        leadDays TEXT NOT NULL,
                        notifyTime TEXT NOT NULL,
                        status TEXT NOT NULL,
                        lastPaidDate INTEGER,
                        linkedHistoryId TEXT,
                        createdAt INTEGER NOT NULL,
                        notes TEXT,
                        snoozedUntilDate INTEGER
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_reminders_nextDueDate ON reminders (nextDueDate)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_reminders_type ON reminders (type)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_reminders_status ON reminders (status)")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.beginTransaction()
                try {
                    db.execSQL("""
                        CREATE TABLE IF NOT EXISTS history_entry (
                            id TEXT NOT NULL PRIMARY KEY,
                            calculatorId TEXT NOT NULL,
                            mode TEXT,
                            title TEXT NOT NULL,
                            inputsJson TEXT NOT NULL,
                            resultSummaryJson TEXT NOT NULL,
                            createdAt INTEGER NOT NULL,
                            isFavorite INTEGER NOT NULL,
                            isSaved INTEGER NOT NULL,
                            shareCount INTEGER NOT NULL,
                            rulesVersion TEXT NOT NULL,
                            inputsHash TEXT NOT NULL
                        )
                    """.trimIndent())
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_history_entry_calculatorId ON history_entry (calculatorId)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_history_entry_createdAt ON history_entry (createdAt)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_history_entry_isFavorite ON history_entry (isFavorite)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_history_entry_isSaved ON history_entry (isSaved)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_history_entry_inputsHash ON history_entry (inputsHash)")

                    // In a single atomic transaction, copy saved_calculation_plans into history_entry
                    // building inputsJson from actual structured input columns (never copying rawResultJson).
                    db.query(
                        """
                        SELECT
                            id, planType, title, createdAtEpochMs, userNotes,
                            currentAge, targetFireAge, monthlyExpense, currentNetWorth,
                            monthlySavings, safeWithdrawalRate, requiredCorpus,
                            outstandingPrincipal, remainingTenureMonths, currentRatePercent, newRatePercent,
                            currentMonthlyEmi, newMonthlyEmi, monthlyEmiSavings, netLifetimeSavings,
                            breakevenMonths, recommendationSummary, projectedFireAge, yearsToFire,
                            rawResultJson
                        FROM saved_calculation_plans
                        """.trimIndent()
                    ).use { cursor ->
                        while (cursor.moveToNext()) {
                            val id = cursor.getString(0)
                            val planType = cursor.getString(1)
                            val title = cursor.getString(2)
                            val createdAt = cursor.getLong(3)

                            val calculatorId = when (planType) {
                                "crorepati_sip", "one_crore" -> "sip"
                                "loan_prepayment", "LOAN_SWITCH" -> "home_loan_emi"
                                "fire_engine", "FIRE_ENGINE" -> "retirement"
                                "salary_hike" -> "ctc_inhand"
                                "crypto_tax" -> "capital_gains"
                                "rule_72_114" -> "lumpsum"
                                else -> planType
                            }
                            val mode = when (planType) {
                                "crorepati_sip", "one_crore" -> "GOAL"
                                "loan_prepayment" -> "PREPAY"
                                "fire_engine", "FIRE_ENGINE" -> "FIRE"
                                "salary_hike" -> "HIKE"
                                "crypto_tax" -> "CRYPTO"
                                "rule_72_114" -> "DOUBLE_MONEY"
                                "LOAN_SWITCH" -> "SWITCH"
                                else -> null
                            }

                            fun getIntOrNull(idx: Int): Int? = if (cursor.isNull(idx)) null else cursor.getInt(idx)
                            fun getDoubleOrNull(idx: Int): Double? = if (cursor.isNull(idx)) null else cursor.getDouble(idx)
                            fun getStringOrNull(idx: Int): String? = if (cursor.isNull(idx)) null else cursor.getString(idx)

                            val userNotes = getStringOrNull(4)
                            val currentAge = getIntOrNull(5)
                            val targetFireAge = getIntOrNull(6)
                            val monthlyExpense = getDoubleOrNull(7)
                            val currentNetWorth = getDoubleOrNull(8)
                            val monthlySavings = getDoubleOrNull(9)
                            val safeWithdrawalRate = getDoubleOrNull(10)
                            val requiredCorpus = getDoubleOrNull(11)
                            val outstandingPrincipal = getDoubleOrNull(12)
                            val remainingTenureMonths = getIntOrNull(13)
                            val currentRatePercent = getDoubleOrNull(14)
                            val newRatePercent = getDoubleOrNull(15)
                            val currentMonthlyEmi = getDoubleOrNull(16)
                            val newMonthlyEmi = getDoubleOrNull(17)
                            val monthlyEmiSavings = getDoubleOrNull(18)
                            val netLifetimeSavings = getDoubleOrNull(19)
                            val breakevenMonths = getIntOrNull(20)
                            val recommendationSummary = getStringOrNull(21)
                            val projectedFireAge = getIntOrNull(22)
                            val yearsToFire = getDoubleOrNull(23)
                            val rawResultJson = getStringOrNull(24)

                            val inputsObj = JSONObject()
                            when (planType) {
                                "fire_engine", "FIRE_ENGINE" -> {
                                    currentAge?.let { inputsObj.put("currentAge", it) }
                                    targetFireAge?.let { inputsObj.put("targetFireAge", it) }
                                    monthlyExpense?.let { inputsObj.put("monthlyExpense", it) }
                                    currentNetWorth?.let { inputsObj.put("currentNetWorth", it) }
                                    monthlySavings?.let { inputsObj.put("monthlySavings", it) }
                                    safeWithdrawalRate?.let { inputsObj.put("safeWithdrawalRate", it) }
                                }
                                "loan_prepayment", "LOAN_SWITCH" -> {
                                    outstandingPrincipal?.let { inputsObj.put("outstandingPrincipal", it) }
                                    remainingTenureMonths?.let { inputsObj.put("remainingTenureMonths", it) }
                                    currentRatePercent?.let { inputsObj.put("currentRatePercent", it) }
                                    newRatePercent?.let { inputsObj.put("newRatePercent", it) }
                                }
                                "crorepati_sip", "one_crore" -> {
                                    monthlySavings?.let { inputsObj.put("monthlySavings", it) }
                                    requiredCorpus?.let { inputsObj.put("requiredCorpus", it) }
                                    targetFireAge?.let { inputsObj.put("targetFireAge", it) }
                                }
                                else -> {
                                    currentAge?.let { inputsObj.put("currentAge", it) }
                                    targetFireAge?.let { inputsObj.put("targetFireAge", it) }
                                    monthlyExpense?.let { inputsObj.put("monthlyExpense", it) }
                                    currentNetWorth?.let { inputsObj.put("currentNetWorth", it) }
                                    monthlySavings?.let { inputsObj.put("monthlySavings", it) }
                                    safeWithdrawalRate?.let { inputsObj.put("safeWithdrawalRate", it) }
                                    requiredCorpus?.let { inputsObj.put("requiredCorpus", it) }
                                    outstandingPrincipal?.let { inputsObj.put("outstandingPrincipal", it) }
                                    remainingTenureMonths?.let { inputsObj.put("remainingTenureMonths", it) }
                                    currentRatePercent?.let { inputsObj.put("currentRatePercent", it) }
                                    newRatePercent?.let { inputsObj.put("newRatePercent", it) }
                                }
                            }
                            if (!userNotes.isNullOrBlank()) {
                                inputsObj.put("userNotes", userNotes)
                            }
                            val inputsJson = inputsObj.toString()

                            val resultSummaryJson = if (!rawResultJson.isNullOrBlank()) {
                                rawResultJson
                            } else {
                                val summaryObj = JSONObject()
                                when (planType) {
                                    "fire_engine", "FIRE_ENGINE" -> {
                                        requiredCorpus?.let { summaryObj.put("Target Corpus", "₹${it.toLong()}") }
                                        projectedFireAge?.let { summaryObj.put("Projected Age", "$it yrs") }
                                        yearsToFire?.let { summaryObj.put("Years to FIRE", "$it yrs") }
                                    }
                                    "loan_prepayment", "LOAN_SWITCH" -> {
                                        currentMonthlyEmi?.let { summaryObj.put("Current EMI", "₹${it.toLong()}/mo") }
                                        newMonthlyEmi?.let { summaryObj.put("New EMI", "₹${it.toLong()}/mo") }
                                        monthlyEmiSavings?.let { summaryObj.put("EMI Savings", "₹${it.toLong()}/mo") }
                                        netLifetimeSavings?.let { summaryObj.put("Net Savings", "₹${it.toLong()}") }
                                        breakevenMonths?.let { summaryObj.put("Breakeven", "$it mos") }
                                        if (!recommendationSummary.isNullOrBlank()) {
                                            summaryObj.put("Recommendation", recommendationSummary)
                                        }
                                    }
                                    else -> {
                                        requiredCorpus?.let { summaryObj.put("Target Corpus", "₹${it.toLong()}") }
                                    }
                                }
                                summaryObj.toString()
                            }

                            val values = ContentValues().apply {
                                put("id", id)
                                put("calculatorId", calculatorId)
                                if (mode != null) put("mode", mode) else putNull("mode")
                                put("title", title)
                                put("inputsJson", inputsJson)
                                put("resultSummaryJson", resultSummaryJson)
                                put("createdAt", createdAt)
                                put("isFavorite", 0)
                                put("isSaved", 1)
                                put("shareCount", 0)
                                put("rulesVersion", "TY2026-27")
                                put("inputsHash", "")
                            }
                            db.insert("history_entry", SQLiteDatabase.CONFLICT_REPLACE, values)
                        }
                    }
                    db.setTransactionSuccessful()
                } finally {
                    db.endTransaction()
                }
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .addCallback(DatabasePrepopulateCallback())
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabasePrepopulateCallback : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                // Seed initial exchange rates, default starter goals, and verified financial rules asynchronously
                INSTANCE?.let { database ->
                    CoroutineScope(Dispatchers.IO).launch {
                        seedDefaultExchangeRates(database.cachedExchangeRateDao())
                        seedDefaultGoals(database.savingsGoalDao())
                        seedDefaultRules(database.financialRuleDao())
                    }
                }
            }

            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                // Ensure verified rules are seeded if the table is empty
                INSTANCE?.let { database ->
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            if (database.financialRuleDao().getRuleCount() == 0) {
                                seedDefaultRules(database.financialRuleDao())
                            }
                        } catch (e: Exception) {
                            // Ignored during early migration
                        }
                    }
                }
            }

            private suspend fun seedDefaultRules(ruleDao: FinancialRuleDao) {
                ruleDao.insertRules(FinancialRuleSeedData.getInitialVerifiedRules())
            }

            private suspend fun seedDefaultExchangeRates(rateDao: CachedExchangeRateDao) {
                val seedRates = GlobalCurrency.entries.map { currency ->
                    CachedExchangeRateEntity(
                        currencyCode = currency.code,
                        currencyName = currency.currencyName,
                        symbol = currency.symbol,
                        flagEmoji = currency.flagEmoji,
                        inrRate = currency.defaultInrRate,
                        typicalDailySpend = currency.typicalDailySpend,
                        lastUpdatedEpochMs = System.currentTimeMillis()
                    )
                }
                rateDao.insertOrUpdateRates(seedRates)
            }

            private suspend fun seedDefaultGoals(goalDao: SavingsGoalDao) {
                val defaultGoals = listOf(
                    SavingsGoalEntity(
                        id = "goal_home_downpayment",
                        name = "Dream Home Down Payment",
                        category = GoalCategory.HOME.name,
                        targetAmount = 2_500_000.0,
                        currentSaved = 1_625_000.0,
                        monthlySavingsRate = 45_000.0,
                        targetDeadline = "Dec 2027",
                        isCompleted = false,
                        isPinned = true
                    ),
                    SavingsGoalEntity(
                        id = "goal_travel_vacation",
                        name = "Europe & Japan Holiday Fund",
                        category = GoalCategory.TRAVEL.name,
                        targetAmount = 400_000.0,
                        currentSaved = 260_000.0,
                        monthlySavingsRate = 20_000.0,
                        targetDeadline = "May 2027",
                        isCompleted = false,
                        isPinned = true
                    ),
                    SavingsGoalEntity(
                        id = "goal_emergency_fund",
                        name = "Emergency Buffer (6 Mos)",
                        category = GoalCategory.EMERGENCY.name,
                        targetAmount = 600_000.0,
                        currentSaved = 510_000.0,
                        monthlySavingsRate = 15_000.0,
                        targetDeadline = "Nov 2026",
                        isCompleted = false,
                        isPinned = false
                    )
                )
                goalDao.insertGoals(defaultGoals)
            }
        }
    }
}
