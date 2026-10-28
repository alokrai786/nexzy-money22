package com.example

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.security.FirebaseAppCheckManager
import com.google.firebase.FirebaseApp
import org.junit.Assert.*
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
    }

    @Test
    fun `test configureAppCheck handles null launch intent without crashing`() {
        // Must execute cleanly even if intent is null
        FirebaseAppCheckManager.configureAppCheck(context, null)
        assertFalse(FirebaseApp.getApps(context).isEmpty())
    }

    @Test
    fun `test configureAppCheck with debug token persists secret synchronously`() {
        val testToken = "test-ci-debug-token-12345"
        val launchIntent = Intent().apply {
            putExtra("FIREBASE_APPCHECK_DEBUG_TOKEN", testToken)
        }

        FirebaseAppCheckManager.configureAppCheck(context, launchIntent)

        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        val prefs = context.getSharedPreferences(
            "com.google.firebase.appcheck.debug.store.$persistenceKey",
            Context.MODE_PRIVATE
        )
        val savedSecret = prefs.getString("com.google.firebase.appcheck.debug.DEBUG_SECRET", null)
        assertEquals(testToken, savedSecret)
    }
}
