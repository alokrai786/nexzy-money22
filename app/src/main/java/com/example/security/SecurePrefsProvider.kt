@file:Suppress("DEPRECATION")

package com.example.security

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.security.KeyStore
import java.util.concurrent.ConcurrentHashMap

/**
 * Central Android Keystore-backed [EncryptedSharedPreferences] provider for NexzyMoney.
 *
 * Security guarantees:
 * - Uses [MasterKey] (AES256-GCM) hardware-backed Keystore master key on Android devices (API 24+).
 * - Encrypts both keys (AES256-SIV) and values (AES256-GCM) in isolated `"nexzy_secure_<name>"` files.
 * - Automatically performs one-time migration from any legacy unencrypted SharedPreferences file
 *   and immediately wipes & deletes the legacy plaintext file from disk.
 * - Never downgrades to plaintext SharedPreferences on real Android devices; if encrypted keyset
 *   metadata is corrupted after an OS backup restore, resets encrypted storage safely.
 */
object SecurePrefsProvider {
    private const val TAG = "SecurePrefsProvider"
    const val SECURE_PREFIX = "nexzy_secure_"

    private val cachedPrefs = ConcurrentHashMap<String, SharedPreferences>()

    internal var robolectricFallbackDetector: () -> Boolean = {
        Build.FINGERPRINT.equals("robolectric", ignoreCase = true) && !hasAndroidKeyStore()
    }

    private fun hasAndroidKeyStore(): Boolean {
        return try {
            KeyStore.getInstance("AndroidKeyStore")
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun encryptedPrefFileName(legacyPrefName: String): String {
        return if (legacyPrefName.startsWith(SECURE_PREFIX)) legacyPrefName else "$SECURE_PREFIX$legacyPrefName"
    }

    fun getSharedPreferences(context: Context, prefName: String): SharedPreferences {
        val appContext = context.applicationContext
        if (robolectricFallbackDetector()) {
            return appContext.getSharedPreferences(prefName, Context.MODE_PRIVATE)
        }

        val secureName = encryptedPrefFileName(prefName)
        return cachedPrefs.getOrPut(secureName) {
            val encrypted = createEncryptedPrefsWithRecovery(appContext, secureName)
            migrateLegacyPlaintextIfPresent(appContext, legacyPrefName = prefName, targetEncrypted = encrypted)
            encrypted
        }
    }

    internal fun createEncryptedPrefsWithRecovery(
        appContext: Context,
        securePrefName: String
    ): SharedPreferences {
        return try {
            createEncryptedPrefs(appContext, securePrefName)
        } catch (e: Exception) {
            // Do NOT fall back to unencrypted prefs on Android devices; reset corrupted keyset/prefs and recreate.
            runCatching { Log.w(TAG, "Resetting corrupted encrypted preferences for $securePrefName: ${e.javaClass.simpleName}") }
            runCatching { appContext.deleteSharedPreferences(securePrefName) }
            createEncryptedPrefs(appContext, securePrefName)
        }
    }

    private fun createEncryptedPrefs(appContext: Context, securePrefName: String): SharedPreferences {
        val masterKey = MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        return EncryptedSharedPreferences.create(
            appContext,
            securePrefName,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    internal fun migrateLegacyPlaintextIfPresent(
        appContext: Context,
        legacyPrefName: String,
        targetEncrypted: SharedPreferences
    ) {
        if (legacyPrefName.startsWith(SECURE_PREFIX)) return
        val legacyPrefs = appContext.getSharedPreferences(legacyPrefName, Context.MODE_PRIVATE)
        val legacyEntries = legacyPrefs.all
        if (legacyEntries.isEmpty()) {
            runCatching { appContext.deleteSharedPreferences(legacyPrefName) }
            return
        }

        val editor = targetEncrypted.edit()
        var wroteAny = false
        for ((key, value) in legacyEntries) {
            if (targetEncrypted.contains(key)) continue
            when (value) {
                is String -> {
                    editor.putString(key, value)
                    wroteAny = true
                }
                is Boolean -> {
                    editor.putBoolean(key, value)
                    wroteAny = true
                }
                is Int -> {
                    editor.putInt(key, value)
                    wroteAny = true
                }
                is Long -> {
                    editor.putLong(key, value)
                    wroteAny = true
                }
                is Float -> {
                    editor.putFloat(key, value)
                    wroteAny = true
                }
                is Set<*> -> {
                    val stringSet = value.filterIsInstance<String>().toSet()
                    editor.putStringSet(key, stringSet)
                    wroteAny = true
                }
            }
        }
        if (wroteAny) {
            editor.commit()
        }

        // Wipe and delete unencrypted legacy file immediately after migration
        legacyPrefs.edit().clear().commit()
        runCatching { appContext.deleteSharedPreferences(legacyPrefName) }
    }

    fun clearPreferences(context: Context, prefName: String) {
        val appContext = context.applicationContext
        val secureName = encryptedPrefFileName(prefName)
        cachedPrefs.remove(secureName)
        runCatching {
            if (!robolectricFallbackDetector()) {
                getSharedPreferences(appContext, prefName).edit().clear().commit()
                appContext.deleteSharedPreferences(secureName)
            }
        }
        runCatching {
            appContext.getSharedPreferences(prefName, Context.MODE_PRIVATE).edit().clear().commit()
            appContext.deleteSharedPreferences(prefName)
        }
    }

    internal fun resetCacheForTesting() {
        cachedPrefs.clear()
    }
}
