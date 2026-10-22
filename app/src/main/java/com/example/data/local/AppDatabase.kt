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

/**
 * NexzyMoney Core Room Database for offline-first financial calculations,
 * currency conversion logging, user savings goal tracking, saved calculation plans,
 * versioned financial rules, and local AI quality feedback.
 */
@Database(
    entities = [
        CurrencyConversionEntity::class,
        SavingsGoalEntity::class,
        GoalContributionEntity::class,
        CachedExchangeRateEntity::class,
        SavedCalculationPlanEntity::class,
        FinancialRuleEntity::class,
        AIFeedbackEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun currencyConversionDao(): CurrencyConversionDao
    abstract fun savingsGoalDao(): SavingsGoalDao
    abstract fun goalContributionDao(): GoalContributionDao
    abstract fun cachedExchangeRateDao(): CachedExchangeRateDao
    abstract fun savedCalculationPlanDao(): SavedCalculationPlanDao
    abstract fun financialRuleDao(): FinancialRuleDao
    abstract fun aiFeedbackDao(): AIFeedbackDao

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

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigration()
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
