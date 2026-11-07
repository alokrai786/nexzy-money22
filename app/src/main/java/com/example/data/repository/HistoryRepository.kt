package com.example.data.repository

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.local.dao.HistoryDao
import com.example.data.local.entity.HistoryEntryEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.security.MessageDigest
import java.util.UUID

/**
 * Repository orchestrating calculation history logging, SHA-256 de-duplication, auto-pruning,
 * search/filter, and sharing operations.
 */
class HistoryRepository(private val historyDao: HistoryDao) {

    val allHistory: Flow<List<HistoryEntryEntity>> = historyDao.getAllHistoryFlow()
    val favoritesAndSaved: Flow<List<HistoryEntryEntity>> = historyDao.getFavoritesAndSavedFlow()

    fun getHistoryByCalculator(calculatorId: String): Flow<List<HistoryEntryEntity>> {
        return historyDao.getHistoryByCalculatorFlow(calculatorId)
    }

    suspend fun getEntryById(id: String): HistoryEntryEntity? = withContext(Dispatchers.IO) {
        historyDao.getEntryById(id)
    }

    /**
     * Computes the SHA-256 hash of calculatorId + mode + canonical inputsJson (keys sorted).
     */
    fun computeInputsHash(calculatorId: String, mode: String?, inputsJson: String): String {
        val canonicalInputs = canonicalizeJson(inputsJson)
        val payload = "$calculatorId|${mode ?: ""}|$canonicalInputs"
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(payload.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun canonicalizeJson(jsonStr: String): String {
        return try {
            val json = JSONObject(jsonStr)
            val sortedKeys = json.keys().asSequence().toList().sorted()
            val sortedPairs = sortedKeys.map { key ->
                "\"$key\":${json.get(key)}"
            }
            "{${sortedPairs.joinToString(",")}}"
        } catch (e: Exception) {
            jsonStr.trim()
        }
    }

    /**
     * Records an explicit calculation, save, or export action.
     * Enforces:
     * 1. 60-second de-duplication window using SHA-256 hash of calculatorId + mode + canonical inputs.
     * 2. Auto-prunes entries exceeding [MAX_ENTRIES] (200), strictly preserving all favorites and saved entries.
     *
     * @return inserted entry id, or existing entry id if de-duplicated
     */
    suspend fun recordCalculation(
        calculatorId: String,
        mode: String? = null,
        title: String,
        inputsJson: String,
        resultSummaryJson: String,
        isSaved: Boolean = false,
        isFavorite: Boolean = false,
        rulesVersion: String = CURRENT_RULES_VERSION
    ): String = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val hash = computeInputsHash(calculatorId, mode, inputsJson)

        // Check if an entry with identical hash was recorded within 60 seconds
        val existingByHash = historyDao.getLatestEntryByHash(hash)
        if (existingByHash != null && (now - existingByHash.createdAt < DEDUPLICATION_WINDOW_MS)) {
            // Update flags if saved or favorited
            if (isSaved && !existingByHash.isSaved) {
                historyDao.updateSaved(existingByHash.id, true)
            }
            if (isFavorite && !existingByHash.isFavorite) {
                historyDao.updateFavorite(existingByHash.id, true)
            }
            return@withContext existingByHash.id
        }

        val newId = UUID.randomUUID().toString()
        val newEntry = HistoryEntryEntity(
            id = newId,
            calculatorId = calculatorId,
            mode = mode,
            title = title,
            inputsJson = inputsJson,
            resultSummaryJson = resultSummaryJson,
            createdAt = now,
            isFavorite = isFavorite,
            isSaved = isSaved,
            shareCount = 0,
            rulesVersion = rulesVersion,
            inputsHash = hash
        )

        historyDao.insertEntry(newEntry)

        // Automatically prune older un-favorited and un-saved records beyond MAX_ENTRIES
        historyDao.pruneOldEntries(MAX_ENTRIES)

        newId
    }

    suspend fun toggleFavorite(id: String, currentFavorite: Boolean) = withContext(Dispatchers.IO) {
        historyDao.updateFavorite(id, !currentFavorite)
    }

    suspend fun toggleSaved(id: String, currentSaved: Boolean) = withContext(Dispatchers.IO) {
        historyDao.updateSaved(id, !currentSaved)
    }

    suspend fun incrementShareCount(id: String) = withContext(Dispatchers.IO) {
        historyDao.incrementShareCount(id)
    }

    suspend fun deleteEntry(id: String) = withContext(Dispatchers.IO) {
        historyDao.deleteById(id)
    }

    suspend fun clearAllHistory() = withContext(Dispatchers.IO) {
        historyDao.clearAllHistory()
    }

    suspend fun prune(maxCount: Int = MAX_ENTRIES): Int = withContext(Dispatchers.IO) {
        historyDao.pruneOldEntries(maxCount)
    }

    companion object {
        const val DEDUPLICATION_WINDOW_MS = 60_000L // 60 seconds
        const val MAX_ENTRIES = 200
        const val CURRENT_RULES_VERSION = "TY2026-27"

        @Volatile
        private var INSTANCE: HistoryRepository? = null

        fun getInstance(context: Context): HistoryRepository {
            return INSTANCE ?: synchronized(this) {
                val db = AppDatabase.getInstance(context.applicationContext)
                val instance = HistoryRepository(db.historyDao())
                INSTANCE = instance
                instance
            }
        }
    }
}
