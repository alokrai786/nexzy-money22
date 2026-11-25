package com.example.utils

import android.content.Context
import android.content.SharedPreferences
import com.example.security.SecurePrefsProvider

object FavoritesManager {
    private const val PREFS_NAME = "nexzy_money_favorites_prefs"
    private const val KEY_FAVORITES = "favorite_calculator_ids"

    private val DEFAULT_FAVORITES = setOf(
        "sip",
        "income_tax",
        "hra",
        "home_loan_emi"
    )

    private fun getPrefs(context: Context): SharedPreferences {
        return SecurePrefsProvider.getSharedPreferences(context, PREFS_NAME)
    }

    fun getFavorites(context: Context): Set<String> {
        val prefs = getPrefs(context)
        return prefs.getStringSet(KEY_FAVORITES, null) ?: DEFAULT_FAVORITES
    }

    fun toggleFavorite(context: Context, calculatorId: String): Set<String> {
        val current = getFavorites(context).toMutableSet()
        if (current.contains(calculatorId)) {
            current.remove(calculatorId)
        } else {
            current.add(calculatorId)
        }
        getPrefs(context).edit().putStringSet(KEY_FAVORITES, current).apply()
        return current
    }

    fun isFavorite(context: Context, calculatorId: String): Boolean {
        return getFavorites(context).contains(calculatorId)
    }
}
