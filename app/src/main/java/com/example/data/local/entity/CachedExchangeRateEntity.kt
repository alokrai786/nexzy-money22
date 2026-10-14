package com.example.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity caching offline exchange rates against INR for major world currencies.
 */
@Entity(tableName = "cached_exchange_rates")
data class CachedExchangeRateEntity(
    @PrimaryKey
    @ColumnInfo(name = "currency_code")
    val currencyCode: String, // e.g., "USD", "EUR", "AED"

    @ColumnInfo(name = "currency_name")
    val currencyName: String,

    @ColumnInfo(name = "symbol")
    val symbol: String,

    @ColumnInfo(name = "flag_emoji")
    val flagEmoji: String,

    @ColumnInfo(name = "inr_rate")
    val inrRate: Double,

    @ColumnInfo(name = "is_custom_rate")
    val isCustomRate: Boolean = false,

    @ColumnInfo(name = "typical_daily_spend")
    val typicalDailySpend: Double = 0.0,

    @ColumnInfo(name = "last_updated_epoch_ms")
    val lastUpdatedEpochMs: Long = System.currentTimeMillis()
)
