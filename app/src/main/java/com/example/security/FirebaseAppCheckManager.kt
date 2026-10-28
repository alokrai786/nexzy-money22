package com.example.security

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

/**
 * Centralized manager for initializing and maintaining Firebase App Check attestation.
 *
 * Enforces Google Play Integrity provider for release/production builds to secure backend
 * access, verify device and APK signature integrity, and prevent unauthorized client traffic.
 *
 * For debug/testing builds, utilizes [DebugAppCheckProviderFactory] with synchronously
 * stored debug secrets passed via launch Intent extras.
 */
object FirebaseAppCheckManager {
    private const val TAG = "FirebaseAppCheck"

    private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
    private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
    private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
    private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

    /**
     * Configures Firebase App Check. Must be invoked in [com.example.MainActivity.onCreate]
     * before rendering Compose UI or making any Firebase backend calls.
     */
    fun configureAppCheck(context: Context, intent: Intent?) {
        try {
            // 1. Ensure core FirebaseApp is initialized
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }

            val appCheck = FirebaseAppCheck.getInstance()

            if (BuildConfig.DEBUG) {
                // 2. Debug Variant: Retrieve and store debug token synchronously
                val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
                if (!debugToken.isNullOrEmpty()) {
                    val persistenceKey = FirebaseApp.getInstance().persistenceKey
                    val prefs = context.getSharedPreferences(
                        "$DEBUG_STORE_PREFIX$persistenceKey",
                        Context.MODE_PRIVATE
                    )
                    // CRITICAL: Synchronous commit() prevents race condition with provider reading
                    prefs.edit()
                        .putString(DEBUG_SECRET_KEY, debugToken)
                        .commit()
                    Log.d(TAG, "App Check debug token saved synchronously.")
                } else {
                    Log.d(TAG, "No FIREBASE_APPCHECK_DEBUG_TOKEN extra in launch intent.")
                }

                appCheck.installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                Log.d(TAG, "Installed DebugAppCheckProviderFactory for debug build.")
            } else {
                // 3. Production Variant: Install Play Integrity provider
                try {
                    appCheck.installAppCheckProviderFactory(
                        PlayIntegrityAppCheckProviderFactory.getInstance()
                    )
                    Log.i(TAG, "Successfully installed PlayIntegrityAppCheckProviderFactory for production build.")
                } catch (playIntegrityEx: Exception) {
                    Log.w(TAG, "Play Integrity provider initialization note: ${playIntegrityEx.message}")
                    // Optional fallback: reCAPTCHA Enterprise if configured
                    val resId = context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
                    if (resId != 0) {
                        val siteKey = context.getString(resId)
                        if (siteKey.isNotBlank()) {
                            appCheck.installAppCheckProviderFactory(
                                RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                            )
                            Log.i(TAG, "Installed RecaptchaAppCheckProviderFactory as fallback.")
                        }
                    }
                }
            }

            // Enable automatic token rotation before expiry
            appCheck.setTokenAutoRefreshEnabled(true)

        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize Firebase App Check", e)
        }
    }
}
