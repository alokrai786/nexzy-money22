package com.example

import android.content.Context
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.local.AppDatabase
import com.example.data.local.entity.HistoryEntryEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

/**
 * Real Room MigrationTestHelper test validating AppDatabase MIGRATION_6_7 against exported
 * schema JSONs (6.json -> 7.json), plus verification of String UUID IDs, isSaved, rulesVersion,
 * inputsHash, and non-pruning of saved/favorite entries.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomHistoryMigrationTest {

    private val testDbName = "migration_test_v6_v7.db"

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java
    )

    @Test
    fun testMigrationFromV6ToV7WithPlansAndReminders() {
        // 1. Create authentic v6 database from exported 6.json via MigrationTestHelper
        helper.createDatabase(testDbName, 6).apply {
            // Insert sample legacy saved plans into v6
            execSQL(
                """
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
                """.trimIndent()
            )
            execSQL(
                """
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
                """.trimIndent()
            )
            execSQL(
                """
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
                """.trimIndent()
            )

            // Insert sample reminders into v6 (including linkedHistoryId matching saved plan IDs)
            execSQL(
                """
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
                """.trimIndent()
            )
            execSQL(
                """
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
                """.trimIndent()
            )

            close()
        }

        // 2. Run MIGRATION_6_7 and validate resulting v7 schema strictly against exported 7.json
        val v7Db = helper.runMigrationsAndValidate(
            testDbName,
            7,
            true,
            AppDatabase.MIGRATION_6_7
        )

        // 3. Verify legacy saved_calculation_plans table remains intact
        v7Db.query("SELECT COUNT(*) FROM saved_calculation_plans").use { cursor ->
            cursor.moveToFirst()
            assertEquals(3, cursor.getInt(0))
        }

        // 4. Verify reminders table is completely preserved with intact linkedHistoryId values
        v7Db.query("SELECT id, type, title, amount, linkedHistoryId FROM reminders ORDER BY id ASC").use { cursor ->
            assertEquals(2, cursor.count)
            cursor.moveToNext()
            assertEquals("rem_001", cursor.getString(0))
            assertEquals("EMI", cursor.getString(1))
            assertEquals("HDFC Home Loan EMI", cursor.getString(2))
            assertEquals("45000.00", cursor.getString(3))
            assertEquals("plan_prepay_02", cursor.getString(4))

            cursor.moveToNext()
            assertEquals("rem_002", cursor.getString(0))
            assertEquals("SIP", cursor.getString(1))
            assertEquals("Nifty 50 Index Fund", cursor.getString(2))
            assertEquals("15000.00", cursor.getString(3))
            assertEquals("plan_crore_01", cursor.getString(4))
        }

        // 5. Verify all 3 saved plans migrated into history_entry with String IDs, isSaved=1, rulesVersion, inputsHash
        v7Db.query("SELECT COUNT(*) FROM history_entry").use { cursor ->
            cursor.moveToFirst()
            assertEquals(3, cursor.getInt(0))
        }

        v7Db.query("SELECT * FROM history_entry WHERE id = 'plan_crore_01'").use { row ->
            assertTrue(row.moveToFirst())
            assertEquals("sip", row.getString(row.getColumnIndexOrThrow("calculatorId")))
            assertEquals("GOAL", row.getString(row.getColumnIndexOrThrow("mode")))
            assertEquals("Target ₹10 Crore Milestone", row.getString(row.getColumnIndexOrThrow("title")))
            assertEquals(1, row.getInt(row.getColumnIndexOrThrow("isSaved")))
            assertEquals(0, row.getInt(row.getColumnIndexOrThrow("isFavorite")))
            assertEquals("TY2026-27", row.getString(row.getColumnIndexOrThrow("rulesVersion")))
            assertEquals("", row.getString(row.getColumnIndexOrThrow("inputsHash")))

            val inputsStr = row.getString(row.getColumnIndexOrThrow("inputsJson"))
            val resultStr = row.getString(row.getColumnIndexOrThrow("resultSummaryJson"))
            val inputsJson = org.json.JSONObject(inputsStr)
            assertEquals(25000.0, inputsJson.getDouble("monthlySavings"), 0.01)
            assertEquals(100000000.0, inputsJson.getDouble("requiredCorpus"), 0.01)
            assertFalse("inputsJson must not duplicate rawResultJson", inputsStr == resultStr)
            assertFalse("inputsJson must not pull returnRate from rawResultJson", inputsJson.has("returnRate"))
            assertTrue(resultStr.contains("\"returnRate\":14.0"))
        }

        v7Db.query("SELECT * FROM history_entry WHERE id = 'plan_prepay_02'").use { row ->
            assertTrue(row.moveToFirst())
            assertEquals("home_loan_emi", row.getString(row.getColumnIndexOrThrow("calculatorId")))
            assertEquals("PREPAY", row.getString(row.getColumnIndexOrThrow("mode")))
            assertEquals(1, row.getInt(row.getColumnIndexOrThrow("isSaved")))

            val inputsStr = row.getString(row.getColumnIndexOrThrow("inputsJson"))
            val resultStr = row.getString(row.getColumnIndexOrThrow("resultSummaryJson"))
            val inputsJson = org.json.JSONObject(inputsStr)
            assertEquals(4500000.0, inputsJson.getDouble("outstandingPrincipal"), 0.01)
            assertFalse(inputsStr == resultStr)
            assertTrue(resultStr.contains("\"originalTenureMonths\":240"))
        }

        v7Db.query("SELECT * FROM history_entry WHERE id = 'plan_fire_03'").use { row ->
            assertTrue(row.moveToFirst())
            assertEquals("retirement", row.getString(row.getColumnIndexOrThrow("calculatorId")))
            assertEquals("FIRE", row.getString(row.getColumnIndexOrThrow("mode")))
            assertEquals(1, row.getInt(row.getColumnIndexOrThrow("isSaved")))

            val inputsStr = row.getString(row.getColumnIndexOrThrow("inputsJson"))
            val resultStr = row.getString(row.getColumnIndexOrThrow("resultSummaryJson"))
            val inputsJson = org.json.JSONObject(inputsStr)
            assertEquals(28, inputsJson.getInt("currentAge"))
            assertEquals(45, inputsJson.getInt("targetFireAge"))
            assertFalse(inputsStr == resultStr)
            assertFalse("inputsJson must not pull monthlyExpense from rawResultJson when column is null", inputsJson.has("monthlyExpense"))
        }

        v7Db.close()
    }

    @Test
    fun testHistoryUuidPruneNeverDeletesSavedOrFavoriteEntries() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.historyDao()

            // Insert oldest saved entry & oldest favorite entry (using String UUIDs)
            val savedEntry = HistoryEntryEntity(
                calculatorId = "sip",
                title = "Old Saved Plan",
                inputsJson = "{\"monthly\":10000}",
                resultSummaryJson = "{\"corpus\":5000000}",
                createdAt = 1000L,
                isFavorite = false,
                isSaved = true,
                rulesVersion = "TY2026-27",
                inputsHash = "hash_saved"
            )
            val favEntry = HistoryEntryEntity(
                calculatorId = "home_loan_emi",
                title = "Old Favorite EMI",
                inputsJson = "{\"principal\":5000000}",
                resultSummaryJson = "{\"emi\":43000}",
                createdAt = 2000L,
                isFavorite = true,
                isSaved = false,
                rulesVersion = "TY2026-27",
                inputsHash = "hash_fav"
            )

            // Validate generated IDs are valid String UUIDs
            assertNotNull(UUID.fromString(savedEntry.id))
            assertNotNull(UUID.fromString(favEntry.id))

            dao.insertEntry(savedEntry)
            dao.insertEntry(favEntry)

            // Insert 8 newer unpinned history entries
            val unpinnedIds = (1..8).map { idx ->
                val entry = HistoryEntryEntity(
                    calculatorId = "fd",
                    title = "Unpinned Run #$idx",
                    inputsJson = "{\"idx\":$idx}",
                    resultSummaryJson = "{\"ok\":true}",
                    createdAt = 10_000L + idx * 1000L,
                    isFavorite = false,
                    isSaved = false,
                    rulesVersion = "TY2026-27",
                    inputsHash = "hash_unpinned_$idx"
                )
                dao.insertEntry(entry)
                entry.id
            }

            // Prune retaining only 3 unpinned entries
            val deletedCount = dao.pruneOldEntries(maxRetainCount = 3)
            assertEquals(5, deletedCount)

            val remaining = dao.getAllHistoryList()
            val remainingIds = remaining.map { it.id }.toSet()

            // Both saved and favorite entries MUST survive pruning even though they are oldest
            assertTrue("Saved entry must never be pruned", savedEntry.id in remainingIds)
            assertTrue("Favorite entry must never be pruned", favEntry.id in remainingIds)

            // Latest 3 unpinned entries survive; oldest 5 unpinned entries are pruned
            assertEquals(5, remaining.size) // 2 pinned + 3 newest unpinned
            assertFalse(unpinnedIds[0] in remainingIds)
            assertFalse(unpinnedIds[4] in remainingIds)
            assertTrue(unpinnedIds[5] in remainingIds)
            assertTrue(unpinnedIds[7] in remainingIds)
        } finally {
            db.close()
        }
    }
}
