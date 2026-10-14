package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.CurrencyConversionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CurrencyConversionDao {

    @Query("SELECT * FROM currency_conversions ORDER BY timestamp DESC")
    fun getAllConversions(): Flow<List<CurrencyConversionEntity>>

    @Query("SELECT * FROM currency_conversions ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentConversions(limit: Int = 20): Flow<List<CurrencyConversionEntity>>

    @Query("SELECT * FROM currency_conversions WHERE source_currency = :source AND target_currency = :target ORDER BY timestamp DESC LIMIT :limit")
    fun getConversionsByPair(source: String, target: String, limit: Int = 10): Flow<List<CurrencyConversionEntity>>

    @Query("SELECT * FROM currency_conversions WHERE is_favorite = 1 ORDER BY timestamp DESC")
    fun getFavoriteConversions(): Flow<List<CurrencyConversionEntity>>

    @Query("SELECT * FROM currency_conversions WHERE conversion_type = :type ORDER BY timestamp DESC")
    fun getConversionsByType(type: String): Flow<List<CurrencyConversionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversion(conversion: CurrencyConversionEntity): Long

    @Update
    suspend fun updateConversion(conversion: CurrencyConversionEntity)

    @Query("UPDATE currency_conversions SET is_favorite = :isFavorite WHERE id = :id")
    suspend fun updateFavoriteStatus(id: Long, isFavorite: Boolean)

    @Query("DELETE FROM currency_conversions WHERE id = :id")
    suspend fun deleteConversionById(id: Long)

    @Query("DELETE FROM currency_conversions")
    suspend fun clearAllConversions()

    @Query("SELECT COUNT(*) FROM currency_conversions")
    suspend fun getCount(): Int

    // Housekeeping: Keep the most recent N records to prevent unbounded table growth
    @Query("DELETE FROM currency_conversions WHERE id NOT IN (SELECT id FROM currency_conversions ORDER BY timestamp DESC LIMIT :keepCount)")
    suspend fun pruneOldConversions(keepCount: Int = 100)
}
