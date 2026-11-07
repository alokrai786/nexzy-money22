package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.dao.HistoryDao
import com.example.data.local.entity.HistoryEntryEntity
import com.example.data.repository.HistoryRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Unit and integration tests for HistoryDao and HistoryRepository.
 * Validates:
 * 1. Basic CRUD and Flow operations with String UUID IDs.
 * 2. 60-second de-duplication window using SHA-256 preventing duplicate calculations.
 * 3. Permitting different calculations immediately.
 * 4. Auto-pruning to 200 entries while strictly preserving favorited and saved entries.
 * 5. Clear all history and per-entry delete operations.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HistoryDaoAndRepositoryTest {

    private lateinit var database: AppDatabase
    private lateinit var historyDao: HistoryDao
    private lateinit var historyRepository: HistoryRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        historyDao = database.historyDao()
        historyRepository = HistoryRepository(historyDao)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun testInsertAndRetrieveHistoryEntry() = runBlocking {
        val entry = HistoryEntryEntity(
            id = "test_hist_001",
            calculatorId = "sip",
            mode = "REGULAR",
            title = "SIP ₹10,000/mo at 12%",
            inputsJson = """{"monthlySip":10000,"rate":12.0,"years":10}""",
            resultSummaryJson = """{"Maturity":"₹23,23,391","Invested":"₹12,00,000"}""",
            isFavorite = false,
            isSaved = false,
            rulesVersion = "TY2026-27",
            inputsHash = "dummyhash123"
        )

        historyDao.insertEntry(entry)

        val retrieved = historyDao.getEntryById("test_hist_001")
        assertNotNull(retrieved)
        assertEquals("sip", retrieved!!.calculatorId)
        assertEquals("SIP ₹10,000/mo at 12%", retrieved.title)
        assertEquals(false, retrieved.isFavorite)
        assertEquals("TY2026-27", retrieved.rulesVersion)
    }

    @Test
    fun testDeduplicationWithin60SecondsPreventsDuplicate() = runBlocking {
        val inputs = """{"monthlySip":15000,"rate":14.0,"years":15}"""
        val summary = """{"Maturity":"₹92,84,000"}"""

        val id1 = historyRepository.recordCalculation(
            calculatorId = "sip",
            mode = "REGULAR",
            title = "SIP 15k @ 14%",
            inputsJson = inputs,
            resultSummaryJson = summary
        )

        // Repeat calculation immediately with identical inputs (even if json key order differs)
        val inputsReordered = """{"rate":14.0,"years":15,"monthlySip":15000}"""
        val id2 = historyRepository.recordCalculation(
            calculatorId = "sip",
            mode = "REGULAR",
            title = "SIP 15k @ 14%",
            inputsJson = inputsReordered,
            resultSummaryJson = summary
        )

        // De-duplication must return the existing entry id without inserting a duplicate row
        assertEquals(id1, id2)

        val all = historyRepository.allHistory.first()
        assertEquals(1, all.size)
    }

    @Test
    fun testDeduplicationAllowsDifferentInputsImmediately() = runBlocking {
        val id1 = historyRepository.recordCalculation(
            calculatorId = "sip",
            mode = "REGULAR",
            title = "SIP 10k @ 12%",
            inputsJson = """{"monthlySip":10000,"rate":12.0}""",
            resultSummaryJson = """{"Maturity":"₹23,23,391"}"""
        )

        val id2 = historyRepository.recordCalculation(
            calculatorId = "sip",
            mode = "REGULAR",
            title = "SIP 20k @ 12%",
            inputsJson = """{"monthlySip":20000,"rate":12.0}""",
            resultSummaryJson = """{"Maturity":"₹46,46,782"}"""
        )

        assertNotEquals(id1, id2)
        val all = historyRepository.allHistory.first()
        assertEquals(2, all.size)
    }

    @Test
    fun testPruningPreservesLatest200AndProtectsFavoritesAndSaved() = runBlocking {
        // Insert a favorite and a saved entry that are old
        val oldFav = HistoryEntryEntity(
            id = "fav_old_01",
            calculatorId = "fire_engine",
            title = "Favorite FIRE Target",
            inputsJson = """{"targetAge":40}""",
            resultSummaryJson = """{"Corpus":"₹5 Cr"}""",
            createdAt = 1000L,
            isFavorite = true,
            isSaved = false
        )
        historyDao.insertEntry(oldFav)

        val oldSaved = HistoryEntryEntity(
            id = "saved_old_02",
            calculatorId = "home_loan_emi",
            title = "Saved Home Loan Prepay Plan",
            inputsJson = """{"prepay":25000}""",
            resultSummaryJson = """{"InterestSaved":"₹18 Lakhs"}""",
            createdAt = 2000L,
            isFavorite = false,
            isSaved = true
        )
        historyDao.insertEntry(oldSaved)

        // Insert 210 un-favorited/un-saved entries with ascending timestamps
        for (i in 1..210) {
            historyDao.insertEntry(
                HistoryEntryEntity(
                    id = "entry_$i",
                    calculatorId = "sip",
                    title = "Test Run #$i",
                    inputsJson = """{"i":$i}""",
                    resultSummaryJson = """{"val":$i}""",
                    createdAt = 10000L + (i * 1000L),
                    isFavorite = false,
                    isSaved = false
                )
            )
        }

        // Run pruning with limit 200
        val prunedCount = historyRepository.prune(200)
        assertTrue(prunedCount >= 10)

        // Verify the old favorite and saved plans STILL EXIST
        assertNotNull(historyDao.getEntryById("fav_old_01"))
        assertNotNull(historyDao.getEntryById("saved_old_02"))

        // Total remaining count should be 200 unpinned items + 2 protected items = 202
        val totalCount = historyDao.getTotalCount()
        assertEquals(202, totalCount)
    }

    @Test
    fun testToggleFavoriteAndIncrementShareCount() = runBlocking {
        val id = historyRepository.recordCalculation(
            calculatorId = "lumpsum",
            title = "Lumpsum Double Money",
            inputsJson = """{"amount":500000}""",
            resultSummaryJson = """{"doublesIn":"6 years"}"""
        )

        historyRepository.toggleFavorite(id, currentFavorite = false)
        var item = historyRepository.getEntryById(id)
        assertTrue(item!!.isFavorite)

        historyRepository.incrementShareCount(id)
        historyRepository.incrementShareCount(id)
        item = historyRepository.getEntryById(id)
        assertEquals(2, item!!.shareCount)
    }

    @Test
    fun testClearAllHistory() = runBlocking {
        historyRepository.recordCalculation(
            calculatorId = "tax",
            title = "FY 24-25 Tax",
            inputsJson = """{"salary":1500000}""",
            resultSummaryJson = """{"tax":140000}"""
        )
        historyRepository.recordCalculation(
            calculatorId = "hra",
            title = "HRA Exemption",
            inputsJson = """{"rent":35000}""",
            resultSummaryJson = """{"exempt":250000}"""
        )

        assertEquals(2, historyDao.getTotalCount())
        historyRepository.clearAllHistory()
        assertEquals(0, historyDao.getTotalCount())
    }
}
