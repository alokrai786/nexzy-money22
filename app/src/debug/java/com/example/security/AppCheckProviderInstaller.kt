package com.example.security

import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.AppCheckProviderFactory
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * Debug-only Firebase App Check provider installer.
 * Uses `debugImplementation(libs.firebase.appcheck.debug)` so debug provider classes
 * are excluded from release builds.
 */
internal object AppCheckProviderInstaller {
    private const val TAG = "FirebaseAppCheck"
    private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
    private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
    private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"

    fun installDebugProvider(
        context: Context,
        intent: Intent?,
        appCheck: FirebaseAppCheck,
        installFactory: (FirebaseAppCheck, AppCheckProviderFactory) -> Unit
    ): AppCheckProviderMode {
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

        installFactory(appCheck, DebugAppCheckProviderFactory.getInstance())
        Log.d(TAG, "Installed DebugAppCheckProviderFactory for debug build.")
        return AppCheckProviderMode.DEBUG
    }
}
