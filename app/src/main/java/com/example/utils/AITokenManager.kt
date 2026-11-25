package com.example.utils

import android.content.Context
import android.content.SharedPreferences
import com.example.security.SecurePrefsProvider
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Manages daily AI analysis tokens (Feature F).
 * - Grants 3 free AI analyses per user per day.
 * - Resets daily at midnight (00:00:00) in user's local timezone.
 * - Local calculations, charts, PDFs, and share cards never consume tokens.
 * - When 0 tokens remain, user can share on WhatsApp to unlock +3 bonus tokens (limited to once/day to prevent abuse).
 */
object AITokenManager {

    private const val PREFS_NAME = "nexzy_ai_token_prefs"
    private const val KEY_LAST_DATE = "last_token_date"
    private const val KEY_REMAINING_TOKENS = "remaining_tokens"
    private const val KEY_BONUS_UNLOCKED_DATE = "bonus_unlocked_date"

    const val DAILY_FREE_TOKENS = 3
    const val BONUS_SHARE_TOKENS = 3

    private fun getPrefs(context: Context): SharedPreferences {
        return SecurePrefsProvider.getSharedPreferences(context, PREFS_NAME)
    }

    private fun getTodayDateString(): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).apply {
            timeZone = TimeZone.getDefault()
        }
        return dateFormat.format(Date())
    }

    /**
     * Returns the current count of remaining AI tokens for today.
     * Automatically handles midnight day roll-over.
     */
    fun getRemainingTokens(context: Context): Int {
        val prefs = getPrefs(context)
        val today = getTodayDateString()
        val lastDate = prefs.getString(KEY_LAST_DATE, null)

        if (lastDate != today) {
            // New day detected: reset to daily free quota
            prefs.edit()
                .putString(KEY_LAST_DATE, today)
                .putInt(KEY_REMAINING_TOKENS, DAILY_FREE_TOKENS)
                .apply()
            return DAILY_FREE_TOKENS
        }

        return prefs.getInt(KEY_REMAINING_TOKENS, DAILY_FREE_TOKENS)
    }

    /**
     * Consumes 1 AI analysis token. Returns true if successfully consumed, false if quota exhausted.
     */
    fun consumeToken(context: Context): Boolean {
        val prefs = getPrefs(context)
        val remaining = getRemainingTokens(context)
        if (remaining <= 0) {
            return false
        }
        prefs.edit()
            .putInt(KEY_REMAINING_TOKENS, remaining - 1)
            .apply()
        return true
    }

    /**
     * Checks if the user is eligible to unlock bonus tokens via WhatsApp share today.
     */
    fun canUnlockBonusToday(context: Context): Boolean {
        val prefs = getPrefs(context)
        val today = getTodayDateString()
        val lastBonusDate = prefs.getString(KEY_BONUS_UNLOCKED_DATE, null)
        return lastBonusDate != today
    }

    /**
     * Unlocks +3 tokens when user initiates the WhatsApp share reward flow.
     * Guaranteed rate-limited to once per calendar day.
     */
    fun unlockShareBonus(context: Context): Boolean {
        val prefs = getPrefs(context)
        val today = getTodayDateString()
        val lastBonusDate = prefs.getString(KEY_BONUS_UNLOCKED_DATE, null)

        if (lastBonusDate == today) {
            return false // Already claimed bonus today
        }

        val currentRemaining = getRemainingTokens(context)
        prefs.edit()
            .putString(KEY_BONUS_UNLOCKED_DATE, today)
            .putInt(KEY_REMAINING_TOKENS, currentRemaining + BONUS_SHARE_TOKENS)
            .apply()
        return true
    }

    /**
     * Formatted user-facing display string for quota banner:
     * e.g., "2 of 3 AI analyses remaining today"
     */
    fun getQuotaStatusText(context: Context): String {
        val remaining = getRemainingTokens(context)
        val maxTokens = if (canUnlockBonusToday(context)) DAILY_FREE_TOKENS else DAILY_FREE_TOKENS + BONUS_SHARE_TOKENS
        return "$remaining of $maxTokens AI analyses remaining today"
    }
}
