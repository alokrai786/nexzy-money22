package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.CachedExchangeRateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CachedExchangeRateDao {

    @Query("SELECT * FROM cached_exchange_rates ORDER BY currency_code ASC")
    fun getAllRates(): Flow<List<CachedExchangeRateEntity>>

    @Query("SELECT * FROM cached_exchange_rates WHERE currency_code = :code LIMIT 1")
    suspend fun getRateByCode(code: String): CachedExchangeRateEntity?

    @Query("SELECT inr_rate FROM cached_exchange_rates WHERE currency_code = :code LIMIT 1")
    suspend fun getInrRateByCode(code: String): Double?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateRate(rate: CachedExchangeRateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateRates(rates: List<CachedExchangeRateEntity>)

    @Query("UPDATE cached_exchange_rates SET inr_rate = :newRate, is_custom_rate = 1, last_updated_epoch_ms = :timestamp WHERE currency_code = :code")
    suspend fun updateCustomRate(code: String, newRate: Double, timestamp: Long = System.currentTimeMillis())

    @Query("SELECT COUNT(*) FROM cached_exchange_rates")
    suspend fun getRateCount(): Int
}
