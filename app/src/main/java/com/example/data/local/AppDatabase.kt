package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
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
    exportSchema = false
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
                            rulesVersion TEXT NOT NULL DEFAULT 'TY2026-27',
                            inputsHash TEXT NOT NULL DEFAULT ''
                        )
                    """.trimIndent())
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_history_entry_calculatorId ON history_entry (calculatorId)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_history_entry_createdAt ON history_entry (createdAt)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_history_entry_isFavorite ON history_entry (isFavorite)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_history_entry_isSaved ON history_entry (isSaved)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_history_entry_inputsHash ON history_entry (inputsHash)")

                    // In a single atomic transaction, copy saved_plans into history_entry
                    // Mapping legacy IDs to consolidated IDs and modes, keeping saved_calculation_plans intact
                    db.execSQL("""
                        INSERT INTO history_entry (
                            id, calculatorId, mode, title, inputsJson, resultSummaryJson, createdAt, isFavorite, isSaved, shareCount, rulesVersion, inputsHash
                        )
                        SELECT 
                            id,
                            CASE 
                                WHEN planType = 'crorepati_sip' THEN 'sip'
                                WHEN planType = 'one_crore' THEN 'sip'
                                WHEN planType = 'loan_prepayment' THEN 'home_loan_emi'
                                WHEN planType = 'fire_engine' THEN 'retirement'
                                WHEN planType = 'salary_hike' THEN 'ctc_inhand'
                                WHEN planType = 'crypto_tax' THEN 'capital_gains'
                                WHEN planType = 'rule_72_114' THEN 'lumpsum'
                                WHEN planType = 'LOAN_SWITCH' THEN 'home_loan_emi'
                                WHEN planType = 'FIRE_ENGINE' THEN 'retirement'
                                ELSE planType
                            END AS calculatorId,
                            CASE 
                                WHEN planType = 'crorepati_sip' THEN 'GOAL'
                                WHEN planType = 'one_crore' THEN 'GOAL'
                                WHEN planType = 'loan_prepayment' THEN 'PREPAY'
                                WHEN planType = 'fire_engine' THEN 'FIRE'
                                WHEN planType = 'salary_hike' THEN 'HIKE'
                                WHEN planType = 'crypto_tax' THEN 'CRYPTO'
                                WHEN planType = 'rule_72_114' THEN 'DOUBLE_MONEY'
                                WHEN planType = 'LOAN_SWITCH' THEN 'SWITCH'
                                WHEN planType = 'FIRE_ENGINE' THEN 'FIRE'
                                ELSE NULL
                            END AS mode,
                            title,
                            COALESCE(rawResultJson, '{}') AS inputsJson,
                            COALESCE(rawResultJson, '{}') AS resultSummaryJson,
                            createdAtEpochMs AS createdAt,
                            0 AS isFavorite,
                            1 AS isSaved,
                            0 AS shareCount,
                            'TY2026-27' AS rulesVersion,
                            '' AS inputsHash
                        FROM saved_calculation_plans
                    """.trimIndent())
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
