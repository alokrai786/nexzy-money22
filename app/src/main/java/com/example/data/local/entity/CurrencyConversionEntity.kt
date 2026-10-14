package com.example.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room entity representing an offline-persisted currency conversion record.
 * Indexed on timestamp for high-performance chronological query retrieval and
 * currency pairs for quick lookup of frequently converted currencies.
 */
@Entity(
    tableName = "currency_conversions",
    indices = [
        Index(value = ["timestamp"], orders = [Index.Order.DESC]),
        Index(value = ["source_currency", "target_currency"]),
        Index(value = ["conversion_type"])
    ]
)
data class CurrencyConversionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    @ColumnInfo(name = "source_currency")
    val sourceCurrency: String, // e.g., "USD", "EUR", "INR"

    @ColumnInfo(name = "target_currency")
    val targetCurrency: String, // e.g., "INR", "AED", "THB"

    @ColumnInfo(name = "input_amount")
    val inputAmount: Double,

    @ColumnInfo(name = "converted_amount")
    val convertedAmount: Double,

    @ColumnInfo(name = "exchange_rate")
    val exchangeRate: Double,

    @ColumnInfo(name = "markup_fee_percent")
    val markupFeePercent: Double = 0.0,

    @ColumnInfo(name = "markup_fee_amount")
    val markupFeeAmount: Double = 0.0,

    @ColumnInfo(name = "conversion_type")
    val conversionType: String = "QUICK_FX", // "QUICK_FX", "TRIP_BUDGET", "GLOBAL_INVESTMENT", "CUSTOM_RATE"

    @ColumnInfo(name = "destination_tag")
    val destinationTag: String? = null, // e.g., "Dubai Vacation", "Thailand Trip"

    @ColumnInfo(name = "is_favorite")
    val isFavorite: Boolean = false,

    @ColumnInfo(name = "timestamp")
    val timestamp: Long = System.currentTimeMillis()
)
