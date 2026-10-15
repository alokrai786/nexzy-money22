package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.CachedExchangeRateDao
import com.example.data.local.dao.CurrencyConversionDao
import com.example.data.local.dao.GoalContributionDao
import com.example.data.local.dao.SavedCalculationPlanDao
import com.example.data.local.dao.SavingsGoalDao
import com.example.data.local.entity.CachedExchangeRateEntity
import com.example.data.local.entity.CurrencyConversionEntity
import com.example.data.local.entity.GoalContributionEntity
import com.example.data.local.entity.SavedCalculationPlanEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.model.GlobalCurrency
import com.example.model.GoalCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * NexzyMoney Core Room Database for offline-first financial calculations,
 * currency conversion logging, user savings goal tracking, and saved calculation plans.
 */
@Database(
    entities = [
        CurrencyConversionEntity::class,
        SavingsGoalEntity::class,
        GoalContributionEntity::class,
        CachedExchangeRateEntity::class,
        SavedCalculationPlanEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun currencyConversionDao(): CurrencyConversionDao
    abstract fun savingsGoalDao(): SavingsGoalDao
    abstract fun goalContributionDao(): GoalContributionDao
    abstract fun cachedExchangeRateDao(): CachedExchangeRateDao
    abstract fun savedCalculationPlanDao(): SavedCalculationPlanDao

    companion object {
        private const val DATABASE_NAME = "nexzymoney_offline.db"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                )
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
                // Seed initial exchange rates and default starter goals asynchronously
                INSTANCE?.let { database ->
                    CoroutineScope(Dispatchers.IO).launch {
                        seedDefaultExchangeRates(database.cachedExchangeRateDao())
                        seedDefaultGoals(database.savingsGoalDao())
                    }
                }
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
