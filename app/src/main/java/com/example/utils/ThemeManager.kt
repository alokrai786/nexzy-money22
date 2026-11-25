package com.example.utils

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import com.example.security.SecurePrefsProvider

/**
 * Global Theme Preference Manager for NexzyMoney.
 * Manages persisting and resolving user's chosen theme mode:
 * - SYSTEM: Matches device operating system night mode
 * - DARK: Fintech luxury dark mode
 * - LIGHT: Crisp executive financial light mode
 */
enum class ThemeMode(val title: String, val subtitle: String) {
    SYSTEM("System Default", "Follows device dark/light settings"),
    DARK("Dark Mode", "Sleek emerald luxury theme"),
    LIGHT("Light Mode", "Clean high-contrast executive theme");

    fun next(isCurrentlyDark: Boolean = true): ThemeMode = when (this) {
        DARK -> LIGHT
        LIGHT -> DARK
        SYSTEM -> if (isCurrentlyDark) LIGHT else DARK
    }
}

object ThemeManager {
    private const val PREFS_NAME = "nexzy_theme_preferences"
    private const val KEY_THEME_MODE = "user_theme_mode"

    private fun getPrefs(context: Context): SharedPreferences {
        return SecurePrefsProvider.getSharedPreferences(context, PREFS_NAME)
    }

    /**
     * Retrieves stored ThemeMode; defaults to LIGHT mode for fresh installations
     * while preserving any previously saved LIGHT, DARK, or SYSTEM preference.
     */
    fun getThemeMode(context: Context): ThemeMode {
        val savedName = getPrefs(context).getString(KEY_THEME_MODE, null)
        return try {
            if (savedName.isNullOrBlank()) {
                ThemeMode.LIGHT
            } else {
                ThemeMode.valueOf(savedName)
            }
        } catch (_: Exception) {
            ThemeMode.LIGHT
        }
    }

    /**
     * Persists new ThemeMode to SharedPreferences.
     */
    fun setThemeMode(context: Context, mode: ThemeMode) {
        getPrefs(context).edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    /**
     * Determines whether the app should render in dark mode based on ThemeMode and system configuration.
     */
    fun isDarkTheme(context: Context, mode: ThemeMode = getThemeMode(context)): Boolean {
        return when (mode) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.SYSTEM -> {
                val nightModeFlags = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                nightModeFlags == Configuration.UI_MODE_NIGHT_YES
            }
        }
    }
}
