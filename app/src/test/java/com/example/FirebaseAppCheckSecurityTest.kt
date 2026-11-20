package com.example

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.security.AppCheckProviderMode
import com.example.security.FirebaseAppCheckManager
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.AppCheckProviderFactory
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class FirebaseAppCheckSecurityTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        if (FirebaseApp.getApps(context).isNotEmpty()) {
            val persistenceKey = FirebaseApp.getInstance().persistenceKey
            context.getSharedPreferences(
                "com.google.firebase.appcheck.debug.store.$persistenceKey",
                Context.MODE_PRIVATE
            ).edit().clear().commit()
        }
    }

    @Test
    fun `test configureAppCheck handles null launch intent without crashing`() {
        // Must execute cleanly even if intent is null
        FirebaseAppCheckManager.configureAppCheck(context, null)
        assertFalse(FirebaseApp.getApps(context).isEmpty())
    }

    @Test
    fun `test configureAppCheck with debug token persists secret synchronously and selects debug provider`() {
        val testToken = "test-ci-debug-token-12345"
        val launchIntent = Intent().apply {
            putExtra("FIREBASE_APPCHECK_DEBUG_TOKEN", testToken)
        }
        val installedFactories = mutableListOf<AppCheckProviderFactory>()

        val mode = FirebaseAppCheckManager.configureAppCheckInternal(
            context = context,
            intent = launchIntent,
            isDebugBuild = true,
            installFactory = { _, factory -> installedFactories.add(factory) }
        )

        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        val prefs = context.getSharedPreferences(
            "com.google.firebase.appcheck.debug.store.$persistenceKey",
            Context.MODE_PRIVATE
        )
        val savedSecret = prefs.getString("com.google.firebase.appcheck.debug.DEBUG_SECRET", null)
        assertEquals(testToken, savedSecret)
        assertEquals(AppCheckProviderMode.DEBUG, mode)
        assertEquals(1, installedFactories.size)
        assertTrue(installedFactories.first() is DebugAppCheckProviderFactory)
    }

    @Test
    fun `test release App Check configuration selects Play Integrity and cannot select debug provider`() {
        val launchIntent = Intent().apply {
            putExtra("FIREBASE_APPCHECK_DEBUG_TOKEN", "injected-debug-token-should-be-ignored")
        }
        val installedFactories = mutableListOf<AppCheckProviderFactory>()

        val mode = FirebaseAppCheckManager.configureAppCheckInternal(
            context = context,
            intent = launchIntent,
            isDebugBuild = false,
            installFactory = { _, factory -> installedFactories.add(factory) }
        )

        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        val prefs = context.getSharedPreferences(
            "com.google.firebase.appcheck.debug.store.$persistenceKey",
            Context.MODE_PRIVATE
        )
        val savedSecret = prefs.getString("com.google.firebase.appcheck.debug.DEBUG_SECRET", null)

        assertNull("Release mode must never persist debug App Check tokens", savedSecret)
        assertEquals(AppCheckProviderMode.PLAY_INTEGRITY, mode)
        assertEquals(1, installedFactories.size)
        assertTrue(installedFactories.first() is PlayIntegrityAppCheckProviderFactory)
        assertFalse(installedFactories.any { it is DebugAppCheckProviderFactory })
    }

    @Test
    fun `test release App Check error path never falls back to debug provider`() {
        val launchIntent = Intent().apply {
            putExtra("FIREBASE_APPCHECK_DEBUG_TOKEN", "debug-token-ignored-on-error")
        }
        val installedFactories = mutableListOf<AppCheckProviderFactory>()

        val mode = FirebaseAppCheckManager.configureAppCheckInternal(
            context = context,
            intent = launchIntent,
            isDebugBuild = false,
            installFactory = { _, factory ->
                if (factory is PlayIntegrityAppCheckProviderFactory) {
                    throw IllegalStateException("Simulated Play Integrity unavailable")
                }
                installedFactories.add(factory)
            }
        )

        assertNotEquals(AppCheckProviderMode.DEBUG, mode)
        assertFalse(installedFactories.any { it is DebugAppCheckProviderFactory })
    }
}
