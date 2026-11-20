package com.example.security

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.AppCheckProviderFactory
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

internal enum class AppCheckProviderMode {
    DEBUG,
    PLAY_INTEGRITY,
    RECAPTCHA_FALLBACK,
    NONE
}

/**
 * Centralized manager for initializing and maintaining Firebase App Check attestation.
 *
 * Enforces Google Play Integrity provider for release/production builds to secure backend
 * access, verify device and APK signature integrity, and prevent unauthorized client traffic.
 *
 * Debug builds delegate to the debug source-set [AppCheckProviderInstaller], keeping the
 * `firebase-appcheck-debug` dependency completely excluded from release builds.
 */
object FirebaseAppCheckManager {
    private const val TAG = "FirebaseAppCheck"
    private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

    /**
     * Configures Firebase App Check. Must be invoked in [com.example.MainActivity.onCreate]
     * before rendering Compose UI or making any Firebase backend calls.
     */
    fun configureAppCheck(context: Context, intent: Intent?) {
        configureAppCheckInternal(
            context = context,
            intent = intent,
            isDebugBuild = BuildConfig.DEBUG
        )
    }

    internal fun configureAppCheckInternal(
        context: Context,
        intent: Intent?,
        isDebugBuild: Boolean,
        installFactory: (FirebaseAppCheck, AppCheckProviderFactory) -> Unit = { appCheck, factory ->
            appCheck.installAppCheckProviderFactory(factory)
        }
    ): AppCheckProviderMode {
        return try {
            // 1. Ensure core FirebaseApp is initialized
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }

            val appCheck = FirebaseAppCheck.getInstance()
            val mode = if (isDebugBuild) {
                // 2. Debug Variant: Handled exclusively by debug source set
                AppCheckProviderInstaller.installDebugProvider(
                    context = context,
                    intent = intent,
                    appCheck = appCheck,
                    installFactory = installFactory
                )
            } else {
                // 3. Production Variant: Install Play Integrity provider (with optional reCAPTCHA fallback)
                installReleaseProvider(
                    context = context,
                    appCheck = appCheck,
                    installFactory = installFactory
                )
            }

            // Enable automatic token rotation before expiry
            appCheck.setTokenAutoRefreshEnabled(true)
            mode
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize Firebase App Check", e)
            AppCheckProviderMode.NONE
        }
    }

    internal fun installReleaseProvider(
        context: Context,
        appCheck: FirebaseAppCheck,
        installFactory: (FirebaseAppCheck, AppCheckProviderFactory) -> Unit = { instance, factory ->
            instance.installAppCheckProviderFactory(factory)
        }
    ): AppCheckProviderMode {
        return try {
            installFactory(appCheck, PlayIntegrityAppCheckProviderFactory.getInstance())
            Log.i(TAG, "Successfully installed PlayIntegrityAppCheckProviderFactory for production build.")
            AppCheckProviderMode.PLAY_INTEGRITY
        } catch (playIntegrityEx: Exception) {
            Log.w(TAG, "Play Integrity provider initialization note: ${playIntegrityEx.message}")
            val resId = context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
            if (resId != 0) {
                val siteKey = context.getString(resId)
                if (siteKey.isNotBlank()) {
                    installFactory(appCheck, RecaptchaAppCheckProviderFactory.getInstance(siteKey))
                    Log.i(TAG, "Installed RecaptchaAppCheckProviderFactory as fallback.")
                    return AppCheckProviderMode.RECAPTCHA_FALLBACK
                }
            }
            AppCheckProviderMode.NONE
        }
    }
}
