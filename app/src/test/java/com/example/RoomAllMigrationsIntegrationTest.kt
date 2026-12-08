package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.local.AppDatabase
import com.example.data.local.entity.AIFeedbackEntity
import com.example.data.local.entity.ReminderEntity
import com.example.data.local.entity.ReminderFrequency
import com.example.data.local.entity.ReminderStatus
import com.example.data.local.entity.ReminderType
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * End-to-end integration test executing ALL AppDatabase migrations sequentially:
 * - v3 -> v4 -> v5 -> v6 -> v7 (MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
 * - Schema-verified v6 -> v7 via MigrationTestHelper against exported schema JSONs
 * Verifies strict Room v7 schema validation, data preservation, and MIGRATION_6_7 structured
 * inputsJson mapping (using actual input columns rather than copying rawResultJson).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomAllMigrationsIntegrationTest {

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java
    )

    @Test
    fun testAllMigrationsSequentialV3ToV7PreservesDataAndValidatesSchema() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "all_migrations_v3_to_v7.db"
        context.deleteDatabase(dbName)

        // 1. Create authentic v3 SQLite database matching pre-MIGRATION_3_4 schema
        val v3Helper = object : SQLiteOpenHelper(context, dbName, null, 3) {
            override fun onCreate(db: SQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `currency_conversions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `source_currency` TEXT NOT NULL,
                        `target_currency` TEXT NOT NULL,
                        `input_amount` REAL NOT NULL,
                        `converted_amount` REAL NOT NULL,
                        `exchange_rate` REAL NOT NULL,
                        `markup_fee_percent` REAL NOT NULL,
                        `markup_fee_amount` REAL NOT NULL,
                        `conversion_type` TEXT NOT NULL,
                        `destination_tag` TEXT,
                        `is_favorite` INTEGER NOT NULL,
                        `timestamp` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_currency_conversions_timestamp` ON `currency_conversions` (`timestamp` DESC)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_currency_conversions_source_currency_target_currency` ON `currency_conversions` (`source_currency`, `target_currency`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_currency_conversions_conversion_type` ON `currency_conversions` (`conversion_type`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `savings_goals` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `target_amount` REAL NOT NULL,
                        `current_saved` REAL NOT NULL,
                        `monthly_savings_rate` REAL NOT NULL,
                        `target_deadline` TEXT,
                        `is_completed` INTEGER NOT NULL,
                        `is_pinned` INTEGER NOT NULL,
                        `created_at_epoch_ms` INTEGER NOT NULL,
                        `last_updated_epoch_ms` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_savings_goals_category` ON `savings_goals` (`category`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_savings_goals_is_completed` ON `savings_goals` (`is_completed`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_savings_goals_created_at_epoch_ms` ON `savings_goals` (`created_at_epoch_ms` DESC)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_savings_goals_last_updated_epoch_ms` ON `savings_goals` (`last_updated_epoch_ms` DESC)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `goal_contributions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `goal_id` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `note` TEXT,
                        `contributed_at_epoch_ms` INTEGER NOT NULL,
                        FOREIGN KEY(`goal_id`) REFERENCES `savings_goals`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_goal_contributions_goal_id` ON `goal_contributions` (`goal_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_goal_contributions_contributed_at_epoch_ms` ON `goal_contributions` (`contributed_at_epoch_ms` DESC)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cached_exchange_rates` (
                        `currency_code` TEXT NOT NULL,
                        `currency_name` TEXT NOT NULL,
                        `symbol` TEXT NOT NULL,
                        `flag_emoji` TEXT NOT NULL,
                        `inr_rate` REAL NOT NULL,
                        `is_custom_rate` INTEGER NOT NULL,
                        `typical_daily_spend` REAL NOT NULL,
                        `last_updated_epoch_ms` INTEGER NOT NULL,
                        PRIMARY KEY(`currency_code`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `saved_calculation_plans` (
                        `id` TEXT NOT NULL,
                        `planType` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        `userNotes` TEXT,
                        `currentAge` INTEGER,
                        `targetFireAge` INTEGER,
                        `monthlyExpense` REAL,
                        `currentNetWorth` REAL,
                        `monthlySavings` REAL,
                        `safeWithdrawalRate` REAL,
                        `requiredCorpus` REAL,
                        `leanFireCorpus` REAL,
                        `fatFireCorpus` REAL,
                        `baristaFireCorpus` REAL,
                        `readinessPercent` INTEGER,
                        `requiredMonthlySavings` REAL,
                        `isFireAchieved` INTEGER,
                        `projectedFireAge` INTEGER,
                        `yearsToFire` REAL,
                        `outstandingPrincipal` REAL,
                        `remainingTenureMonths` INTEGER,
                        `currentRatePercent` REAL,
                        `newRatePercent` REAL,
                        `currentMonthlyEmi` REAL,
                        `newMonthlyEmi` REAL,
                        `monthlyEmiSavings` REAL,
                        `grossInterestSavings` REAL,
                        `totalSwitchingCost` REAL,
                        `netLifetimeSavings` REAL,
                        `breakevenMonths` INTEGER,
                        `isSwitchRecommended` INTEGER,
                        `recommendationSummary` TEXT,
                        `alternativeTenureMonths` INTEGER,
                        `tenureMonthsSaved` INTEGER,
                        `rawResultJson` TEXT,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )

                // v3 financial_rules table BEFORE MIGRATION_3_4 adds lastSourceVerificationEpochMs & isStale
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `financial_rules` (
                        `id` TEXT NOT NULL,
                        `ruleKey` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `version` INTEGER NOT NULL,
                        `effectiveDate` TEXT NOT NULL,
                        `effectiveUntil` TEXT,
                        `financialYear` TEXT,
                        `assessmentYear` TEXT,
                        `sourceUrl` TEXT NOT NULL,
                        `sourceAuthority` TEXT NOT NULL,
                        `contentPayload` TEXT NOT NULL,
                        `verificationStatus` TEXT NOT NULL,
                        `lastVerifiedEpochMs` INTEGER NOT NULL,
                        `publishedDate` TEXT,
                        `isActive` INTEGER NOT NULL,
                        `changeNotes` TEXT,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_financial_rules_ruleKey_isActive` ON `financial_rules` (`ruleKey`, `isActive`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_financial_rules_category_isActive` ON `financial_rules` (`category`, `isActive`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_financial_rules_ruleKey_version` ON `financial_rules` (`ruleKey`, `version`)")
            }

            override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }

        v3Helper.writableDatabase.use { db ->
            db.execSQL(
                """
                INSERT INTO financial_rules (
                    id, ruleKey, category, title, version, effectiveDate, sourceUrl,
                    sourceAuthority, contentPayload, verificationStatus, lastVerifiedEpochMs, isActive
                ) VALUES (
                    'rule_v3_001',
                    'TAX_NEW_REGIME_TEST',
                    'TAX_SLAB',
                    'New Regime Slabs FY 2025-26',
                    1,
                    '2025-04-01',
                    'https://incometaxindia.gov.in',
                    'CBDT',
                    '{"rebateLimit":1200000}',
                    'ENACTED',
                    1740000000000,
                    1
                )
                """.trimIndent()
            )

            db.execSQL(
                """
                INSERT INTO saved_calculation_plans (
                    id, planType, title, createdAtEpochMs,
                    currentAge, targetFireAge, monthlyExpense, currentNetWorth, monthlySavings, safeWithdrawalRate,
                    requiredCorpus, projectedFireAge, yearsToFire, rawResultJson
                ) VALUES (
                    'v3_fire_01',
                    'FIRE_ENGINE',
                    'Retire at 45 Plan',
                    1700000000000,
                    30, 45, 75000.0, 2000000.0, 60000.0, 4.0,
                    22500000.0, 44, 14.0,
                    '{"Target Corpus":"₹22500000","Projected Age":"44 yrs"}'
                )
                """.trimIndent()
            )

            db.execSQL(
                """
                INSERT INTO saved_calculation_plans (
                    id, planType, title, createdAtEpochMs,
                    outstandingPrincipal, remainingTenureMonths, currentRatePercent, newRatePercent,
                    monthlyEmiSavings, netLifetimeSavings, breakevenMonths
                ) VALUES (
                    'v3_loan_01',
                    'LOAN_SWITCH',
                    'HDFC to SBI Balance Transfer',
                    1700000050000,
                    5000000.0, 180, 9.25, 8.35,
                    2800.0, 420000.0, 6
                )
                """.trimIndent()
            )
        }
        v3Helper.close()

        // 2. Open via Room with ALL migrations registered; Room executes 3->4->5->6->7 and validates v7 schema
        val v7Db = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(
                AppDatabase.MIGRATION_3_4,
                AppDatabase.MIGRATION_4_5,
                AppDatabase.MIGRATION_5_6,
                AppDatabase.MIGRATION_6_7
            )
            .allowMainThreadQueries()
            .build()

        try {
            // Verify Room schema version & DAO queries across every migrated table
            assertEquals(7, v7Db.openHelper.writableDatabase.version)

            val migratedRule = v7Db.financialRuleDao().getActiveRuleSync("TAX_NEW_REGIME_TEST")
            assertNotNull(migratedRule)
            assertEquals(0L, migratedRule!!.lastSourceVerificationEpochMs)
            assertFalse(migratedRule.isStale)

            // Verify v5 ai_feedback table & indices work via DAO
            val feedbackDao = v7Db.aiFeedbackDao()
            feedbackDao.insertFeedback(
                AIFeedbackEntity(
                    id = "fb_all_mig_1",
                    aiResponseId = "resp_1",
                    rating = "HELPFUL",
                    selectedReasons = "Accurate",
                    timestamp = 1740000000000L
                )
            )
            assertNotNull(feedbackDao.getFeedbackForResponse("resp_1"))

            // Verify v6 reminders table & indices work via DAO
            val reminderDao = v7Db.reminderDao()
            reminderDao.insert(
                ReminderEntity(
                    id = "rem_all_mig_1",
                    type = ReminderType.EMI,
                    title = "Home Loan EMI",
                    amount = "38500",
                    frequency = ReminderFrequency.MONTHLY,
                    dueDay = 5,
                    nextDueDate = 1741000000000L,
                    leadDays = listOf(3, 1, 0),
                    notifyTime = "09:00",
                    status = ReminderStatus.PENDING,
                    createdAt = 1740000000000L
                )
            )
            assertNotNull(reminderDao.getReminderById("rem_all_mig_1"))

            // Verify v7 history_entry populated from v3 saved_calculation_plans with structured inputsJson
            val historyEntries = v7Db.historyDao().getAllHistoryList()
            assertEquals(2, historyEntries.size)

            val fireEntry = historyEntries.first { it.id == "v3_fire_01" }
            assertEquals("retirement", fireEntry.calculatorId)
            assertEquals("FIRE", fireEntry.mode)
            assertTrue(fireEntry.isSaved)
            val fireInputs = JSONObject(fireEntry.inputsJson)
            assertEquals(30, fireInputs.getInt("currentAge"))
            assertEquals(45, fireInputs.getInt("targetFireAge"))
            assertEquals(75000.0, fireInputs.getDouble("monthlyExpense"), 0.01)
            assertEquals(2000000.0, fireInputs.getDouble("currentNetWorth"), 0.01)
            assertEquals(60000.0, fireInputs.getDouble("monthlySavings"), 0.01)
            assertEquals(4.0, fireInputs.getDouble("safeWithdrawalRate"), 0.01)
            assertFalse(fireInputs.has("Target Corpus"))
            assertFalse(fireEntry.inputsJson == fireEntry.resultSummaryJson)

            val loanEntry = historyEntries.first { it.id == "v3_loan_01" }
            assertEquals("home_loan_emi", loanEntry.calculatorId)
            assertEquals("SWITCH", loanEntry.mode)
            val loanInputs = JSONObject(loanEntry.inputsJson)
            assertEquals(5000000.0, loanInputs.getDouble("outstandingPrincipal"), 0.01)
            assertEquals(180, loanInputs.getInt("remainingTenureMonths"))
            assertEquals(9.25, loanInputs.getDouble("currentRatePercent"), 0.01)
            assertEquals(8.35, loanInputs.getDouble("newRatePercent"), 0.01)
            assertFalse(loanInputs.has("EMI Savings"))
            val loanSummary = JSONObject(loanEntry.resultSummaryJson)
            assertTrue(loanSummary.has("EMI Savings"))
            assertTrue(loanSummary.has("Net Savings"))
            assertTrue(loanSummary.has("Breakeven"))
        } finally {
            v7Db.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun testAllDefinedMigrationsViaMigrationTestHelperV6ToV7() {
        val schemaDbName = "migration_helper_all_migrations.db"
        helper.createDatabase(schemaDbName, 6).apply {
            execSQL(
                """
                INSERT INTO saved_calculation_plans (
                    id, planType, title, createdAtEpochMs,
                    outstandingPrincipal, remainingTenureMonths, currentRatePercent, newRatePercent,
                    rawResultJson
                ) VALUES (
                    'loan_schema_01',
                    'LOAN_SWITCH',
                    'Switch Rate 9% to 8.2%',
                    1710000000000,
                    3200000.0, 120, 9.0, 8.2,
                    '{"monthlySavings":1450,"netLifetimeSavings":174000}'
                )
                """.trimIndent()
            )
            close()
        }

        val migrated = helper.runMigrationsAndValidate(
            schemaDbName,
            7,
            true,
            AppDatabase.MIGRATION_3_4,
            AppDatabase.MIGRATION_4_5,
            AppDatabase.MIGRATION_5_6,
            AppDatabase.MIGRATION_6_7
        )

        migrated.query("SELECT inputsJson, resultSummaryJson FROM history_entry WHERE id = 'loan_schema_01'").use { c ->
            assertTrue(c.moveToFirst())
            val inputsJson = JSONObject(c.getString(0))
            val resultJson = JSONObject(c.getString(1))
            assertEquals(3200000.0, inputsJson.getDouble("outstandingPrincipal"), 0.01)
            assertEquals(120, inputsJson.getInt("remainingTenureMonths"))
            assertEquals(9.0, inputsJson.getDouble("currentRatePercent"), 0.01)
            assertEquals(8.2, inputsJson.getDouble("newRatePercent"), 0.01)
            assertFalse(inputsJson.has("netLifetimeSavings"))
            assertTrue(resultJson.has("netLifetimeSavings"))
        }
        migrated.close()
    }
}
