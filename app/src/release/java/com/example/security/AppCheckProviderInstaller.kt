package com.example.security

import android.content.Context
import android.content.Intent
import com.google.firebase.appcheck.AppCheckProviderFactory
import com.google.firebase.appcheck.FirebaseAppCheck

/**
 * Release-only Firebase App Check provider installer.
 * Contains zero references to `firebase-appcheck-debug` and always delegates to
 * the production Play Integrity / reCAPTCHA provider.
 */
internal object AppCheckProviderInstaller {
    fun installDebugProvider(
        context: Context,
        intent: Intent?,
        appCheck: FirebaseAppCheck,
        installFactory: (FirebaseAppCheck, AppCheckProviderFactory) -> Unit
    ): AppCheckProviderMode {
        return FirebaseAppCheckManager.installReleaseProvider(
            context = context,
            appCheck = appCheck,
            installFactory = installFactory
        )
    }
}
