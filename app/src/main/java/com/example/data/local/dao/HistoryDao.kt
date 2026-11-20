package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.HistoryEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: HistoryEntryEntity): Long

    @Update
    suspend fun updateEntry(entry: HistoryEntryEntity)

    @Query("SELECT * FROM history_entry ORDER BY createdAt DESC")
    fun getAllHistoryFlow(): Flow<List<HistoryEntryEntity>>

    @Query("SELECT * FROM history_entry ORDER BY createdAt DESC")
    suspend fun getAllHistoryList(): List<HistoryEntryEntity>

    @Query("SELECT * FROM history_entry WHERE calculatorId = :calculatorId ORDER BY createdAt DESC")
    fun getHistoryByCalculatorFlow(calculatorId: String): Flow<List<HistoryEntryEntity>>

    @Query("SELECT * FROM history_entry WHERE isFavorite = 1 OR isSaved = 1 ORDER BY createdAt DESC")
    fun getFavoritesAndSavedFlow(): Flow<List<HistoryEntryEntity>>

    @Query("SELECT * FROM history_entry WHERE id = :id")
    suspend fun getEntryById(id: String): HistoryEntryEntity?

    @Query("SELECT * FROM history_entry WHERE calculatorId = :calculatorId ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLatestEntryForCalculator(calculatorId: String): HistoryEntryEntity?

    @Query("SELECT * FROM history_entry WHERE inputsHash = :inputsHash ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLatestEntryByHash(inputsHash: String): HistoryEntryEntity?

    @Query("UPDATE history_entry SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun updateFavorite(id: String, isFavorite: Boolean)

    @Query("UPDATE history_entry SET isSaved = :isSaved WHERE id = :id")
    suspend fun updateSaved(id: String, isSaved: Boolean)

    @Query("UPDATE history_entry SET shareCount = shareCount + 1 WHERE id = :id")
    suspend fun incrementShareCount(id: String)

    @Query("DELETE FROM history_entry WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM history_entry")
    suspend fun clearAllHistory()

    @Query("SELECT COUNT(*) FROM history_entry")
    suspend fun getTotalCount(): Int

    /**
     * Auto-prunes older un-favorited and un-saved entries beyond [maxRetainCount] (default 200).
     * Any entry that has isFavorite = 1 or isSaved = 1 is NEVER pruned.
     */
    @Query("""
        DELETE FROM history_entry 
        WHERE isFavorite = 0 
          AND isSaved = 0 
          AND id NOT IN (
              SELECT id FROM history_entry 
              WHERE isFavorite = 0 AND isSaved = 0
              ORDER BY createdAt DESC 
              LIMIT :maxRetainCount
          )
    """)
    suspend fun pruneOldEntries(maxRetainCount: Int = 200): Int
}
