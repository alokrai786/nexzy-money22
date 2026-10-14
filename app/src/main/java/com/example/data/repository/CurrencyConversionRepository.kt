package com.example.data.repository

import com.example.data.local.dao.CachedExchangeRateDao
import com.example.data.local.dao.CurrencyConversionDao
import com.example.data.local.entity.CachedExchangeRateEntity
import com.example.data.local.entity.CurrencyConversionEntity
import kotlinx.coroutines.flow.Flow

/**
 * Repository abstracting offline-persisted currency conversion history and cached exchange rates.
 */
class CurrencyConversionRepository(
    private val conversionDao: CurrencyConversionDao,
    private val rateDao: CachedExchangeRateDao
) {
    val allConversions: Flow<List<CurrencyConversionEntity>> = conversionDao.getAllConversions()
    val recentConversions: Flow<List<CurrencyConversionEntity>> = conversionDao.getRecentConversions(20)
    val favoriteConversions: Flow<List<CurrencyConversionEntity>> = conversionDao.getFavoriteConversions()
    val allCachedRates: Flow<List<CachedExchangeRateEntity>> = rateDao.getAllRates()

    fun getConversionsForPair(source: String, target: String): Flow<List<CurrencyConversionEntity>> {
        return conversionDao.getConversionsByPair(source, target)
    }

    suspend fun logConversion(
        sourceCurrency: String,
        targetCurrency: String,
        inputAmount: Double,
        convertedAmount: Double,
        exchangeRate: Double,
        markupFeePercent: Double = 0.0,
        markupFeeAmount: Double = 0.0,
        conversionType: String = "QUICK_FX",
        destinationTag: String? = null
    ): Long {
        val entity = CurrencyConversionEntity(
            sourceCurrency = sourceCurrency,
            targetCurrency = targetCurrency,
            inputAmount = inputAmount,
            convertedAmount = convertedAmount,
            exchangeRate = exchangeRate,
            markupFeePercent = markupFeePercent,
            markupFeeAmount = markupFeeAmount,
            conversionType = conversionType,
            destinationTag = destinationTag,
            timestamp = System.currentTimeMillis()
        )
        val id = conversionDao.insertConversion(entity)
        // Keep max 100 historical conversions offline
        conversionDao.pruneOldConversions(100)
        return id
    }

    suspend fun toggleFavorite(id: Long, isFavorite: Boolean) {
        conversionDao.updateFavoriteStatus(id, isFavorite)
    }

    suspend fun deleteConversion(id: Long) {
        conversionDao.deleteConversionById(id)
    }

    suspend fun clearAllHistory() {
        conversionDao.clearAllConversions()
    }

    suspend fun getOfflineExchangeRate(currencyCode: String): Double? {
        return rateDao.getInrRateByCode(currencyCode)
    }

    suspend fun saveCustomExchangeRate(currencyCode: String, customRate: Double) {
        rateDao.updateCustomRate(currencyCode, customRate)
    }
}
