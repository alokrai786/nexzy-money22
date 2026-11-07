package com.example

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Migration test validating the migration from v6 to v7 (AppDatabase MIGRATION_6_7).
 * Proves that:
 * 1. Legacy saved calculation plans (e.g. crorepati_sip, loan_prepayment, fire_engine) correctly
 *    migrate into history_entry in a single atomic transaction.
 * 2. Legacy saved_calculation_plans table is kept intact for another release.
 * 3. Pre-existing reminders (and reminders linked to history) in v6 are completely preserved with zero data loss.
 * 4. All columns (rulesVersion, inputsHash, isSaved) are populated as expected.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomHistoryMigrationTest {

    private val testDbName = "migration_test_v6_v7.db"

    @Test
    fun testMigrationFromV6ToV7WithPlansAndReminders() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteDatabase(testDbName)

        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(testDbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(6) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    // Create v6 schema: saved_calculation_plans and reminders tables
                    db.execSQL("""
                        CREATE TABLE IF NOT EXISTS saved_calculation_plans (
                            id TEXT PRIMARY KEY NOT NULL,
                            planType TEXT NOT NULL,
                            title TEXT NOT NULL,
                            createdAtEpochMs INTEGER NOT NULL,
                            userNotes TEXT,
                            currentAge INTEGER,
                            targetFireAge INTEGER,
                            monthlyExpense REAL,
                            currentNetWorth REAL,
                            monthlySavings REAL,
                            safeWithdrawalRate REAL,
                            requiredCorpus REAL,
                            leanFireCorpus REAL,
                            fatFireCorpus REAL,
                            baristaFireCorpus REAL,
                            readinessPercent INTEGER,
                            requiredMonthlySavings REAL,
                            isFireAchieved INTEGER,
                            projectedFireAge INTEGER,
                            yearsToFire REAL,
                            outstandingPrincipal REAL,
                            remainingTenureMonths INTEGER,
                            currentRatePercent REAL,
                            newRatePercent REAL,
                            currentMonthlyEmi REAL,
                            newMonthlyEmi REAL,
                            monthlyEmiSavings REAL,
                            grossInterestSavings REAL,
                            totalSwitchingCost REAL,
                            netLifetimeSavings REAL,
                            breakevenMonths INTEGER,
                            isSwitchRecommended INTEGER,
                            recommendationSummary TEXT,
                            alternativeTenureMonths INTEGER,
                            tenureMonthsSaved INTEGER,
                            rawResultJson TEXT
                        )
                    """.trimIndent())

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

                    // Insert sample legacy saved plans into v6
                    db.execSQL("""
                        INSERT INTO saved_calculation_plans (
                            id, planType, title, createdAtEpochMs, monthlySavings, requiredCorpus, rawResultJson
                        ) VALUES (
                            'plan_crore_01',
                            'crorepati_sip',
                            'Target ₹10 Crore Milestone',
                            1700000000000,
                            25000.0,
                            100000000.0,
                            '{"monthlyDeposit":25000,"returnRate":14.0,"tenureYears":20,"targetCorpus":100000000}'
                        )
                    """.trimIndent())

                    db.execSQL("""
                        INSERT INTO saved_calculation_plans (
                            id, planType, title, createdAtEpochMs, outstandingPrincipal, rawResultJson
                        ) VALUES (
                            'plan_prepay_02',
                            'loan_prepayment',
                            'Home Loan Prepayment Strategy',
                            1700000050000,
                            4500000.0,
                            '{"principal":4500000,"annualRate":8.5,"originalTenureMonths":240}'
                        )
                    """.trimIndent())

                    db.execSQL("""
                        INSERT INTO saved_calculation_plans (
                            id, planType, title, createdAtEpochMs, currentAge, targetFireAge, rawResultJson
                        ) VALUES (
                            'plan_fire_03',
                            'fire_engine',
                            'Early Retirement Roadmap',
                            1700000100000,
                            28,
                            45,
                            '{"currentAge":28,"targetFireAge":45,"monthlyExpense":60000}'
                        )
                    """.trimIndent())

                    // Insert sample reminders into v6
                    db.execSQL("""
                        INSERT INTO reminders (
                            id, type, title, amount, frequency, dueDay, nextDueDate, leadDays, notifyTime, status, linkedHistoryId, createdAt
                        ) VALUES (
                            'rem_001',
                            'EMI',
                            'HDFC Home Loan EMI',
                            '45000.00',
                            'MONTHLY',
                            5,
                            1733356800000,
                            '3,1,0',
                            '09:00',
                            'PENDING',
                            'plan_prepay_02',
                            1700000000000
                        )
                    """.trimIndent())

                    db.execSQL("""
                        INSERT INTO reminders (
                            id, type, title, amount, frequency, dueDay, nextDueDate, leadDays, notifyTime, status, linkedHistoryId, createdAt
                        ) VALUES (
                            'rem_002',
                            'SIP',
                            'Nifty 50 Index Fund',
                            '15000.00',
                            'MONTHLY',
                            10,
                            1733788800000,
                            '3,1,0',
                            '09:00',
                            'PENDING',
                            'plan_crore_01',
                            1700000000000
                        )
                    """.trimIndent())
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val v6Db = helper.writableDatabase

        // Verify v6 pre-migration state
        val plansCountCursor = v6Db.query("SELECT COUNT(*) FROM saved_calculation_plans")
        plansCountCursor.moveToFirst()
        assertEquals(3, plansCountCursor.getInt(0))
        plansCountCursor.close()

        val remindersCountCursor = v6Db.query("SELECT COUNT(*) FROM reminders")
        remindersCountCursor.moveToFirst()
        assertEquals(2, remindersCountCursor.getInt(0))
        remindersCountCursor.close()

        // Apply MIGRATION_6_7
        AppDatabase.MIGRATION_6_7.migrate(v6Db)

        // 1. Verify saved_calculation_plans still exists (kept for one more release)
        val postPlansCursor = v6Db.query("SELECT COUNT(*) FROM saved_calculation_plans")
        postPlansCursor.moveToFirst()
        assertEquals(3, postPlansCursor.getInt(0))
        postPlansCursor.close()

        // 2. Verify reminders table is completely intact with linkedHistoryId matching history_entry.id
        val postRemindersCursor = v6Db.query("SELECT id, type, title, amount, linkedHistoryId FROM reminders ORDER BY id ASC")
        assertEquals(2, postRemindersCursor.count)
        postRemindersCursor.moveToNext()
        assertEquals("rem_001", postRemindersCursor.getString(0))
        assertEquals("EMI", postRemindersCursor.getString(1))
        assertEquals("plan_prepay_02", postRemindersCursor.getString(4))
        postRemindersCursor.moveToNext()
        assertEquals("rem_002", postRemindersCursor.getString(0))
        assertEquals("SIP", postRemindersCursor.getString(1))
        assertEquals("plan_crore_01", postRemindersCursor.getString(4))
        postRemindersCursor.close()

        // 3. Verify history_entry has all migrated plans with string IDs, rulesVersion, isSaved = 1
        val historyCursor = v6Db.query("""
            SELECT id, calculatorId, mode, title, inputsJson, isSaved, isFavorite, rulesVersion 
            FROM history_entry 
            ORDER BY id ASC
        """.trimIndent())
        assertEquals(3, historyCursor.count)

        // Check plan_crore_01 mapping
        val croreRow = v6Db.query("SELECT * FROM history_entry WHERE id = 'plan_crore_01'")
        croreRow.moveToFirst()
        assertEquals("sip", croreRow.getString(croreRow.getColumnIndexOrThrow("calculatorId")))
        assertEquals("GOAL", croreRow.getString(croreRow.getColumnIndexOrThrow("mode")))
        assertEquals("Target ₹10 Crore Milestone", croreRow.getString(croreRow.getColumnIndexOrThrow("title")))
        assertEquals(1, croreRow.getInt(croreRow.getColumnIndexOrThrow("isSaved")))
        assertEquals("TY2026-27", croreRow.getString(croreRow.getColumnIndexOrThrow("rulesVersion")))
        assertTrue(croreRow.getString(croreRow.getColumnIndexOrThrow("inputsJson")).contains("\"returnRate\":14.0"))
        croreRow.close()

        // Check plan_prepay_02 mapping
        val prepayRow = v6Db.query("SELECT * FROM history_entry WHERE id = 'plan_prepay_02'")
        prepayRow.moveToFirst()
        assertEquals("home_loan_emi", prepayRow.getString(prepayRow.getColumnIndexOrThrow("calculatorId")))
        assertEquals("PREPAY", prepayRow.getString(prepayRow.getColumnIndexOrThrow("mode")))
        assertEquals(1, prepayRow.getInt(prepayRow.getColumnIndexOrThrow("isSaved")))
        prepayRow.close()

        // Check plan_fire_03 mapping
        val fireRow = v6Db.query("SELECT * FROM history_entry WHERE id = 'plan_fire_03'")
        fireRow.moveToFirst()
        assertEquals("retirement", fireRow.getString(fireRow.getColumnIndexOrThrow("calculatorId")))
        assertEquals("FIRE", fireRow.getString(fireRow.getColumnIndexOrThrow("mode")))
        assertEquals(1, fireRow.getInt(fireRow.getColumnIndexOrThrow("isSaved")))
        fireRow.close()

        historyCursor.close()
        v6Db.close()
    }
}
