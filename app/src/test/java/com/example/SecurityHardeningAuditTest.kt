package com.example

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.view.WindowManager
import androidx.test.core.app.ApplicationProvider
import com.example.security.CacheCleanupManager
import com.example.security.SecurePrefsProvider
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import androidx.work.Configuration
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SecurityHardeningAuditTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        val wmConfig = Configuration.Builder()
            .setExecutor(SynchronousExecutor())
            .build()
        WorkManagerTestInitHelper.initializeTestWorkManager(context, wmConfig)
        SecurePrefsProvider.resetCacheForTesting()
        CacheCleanupManager.purgeAllCachedReports(context)
    }

    @After
    fun tearDown() {
        SecurePrefsProvider.resetCacheForTesting()
        CacheCleanupManager.purgeAllCachedReports(context)
    }

    @Test
    fun `manifest enforces HTTPS-only network config, disabled backups, and non-exported FileProvider`() {
        val appInfo = context.packageManager.getApplicationInfo(
            context.packageName,
            PackageManager.GET_META_DATA
        )
        assertEquals(
            "android:allowBackup must remain false",
            0,
            appInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP
        )

        // Verify network_security_config.xml sets cleartextTrafficPermitted="false"
        val netParser = context.resources.getXml(R.xml.network_security_config)
        var foundBaseConfig = false
        var cleartextPermitted: String? = null
        var event = netParser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && netParser.name == "base-config") {
                foundBaseConfig = true
                cleartextPermitted = netParser.getAttributeValue(null, "cleartextTrafficPermitted")
            }
            event = netParser.next()
        }
        assertTrue("network_security_config.xml must declare <base-config>", foundBaseConfig)
        assertEquals("false", cleartextPermitted)

        // Verify file_paths.xml restricts FileProvider strictly to cache-path reports/ and share_cards/
        val pathsParser = context.resources.getXml(R.xml.file_paths)
        val pathTags = mutableListOf<Pair<String, String>>()
        var pEvent = pathsParser.eventType
        while (pEvent != XmlPullParser.END_DOCUMENT) {
            if (pEvent == XmlPullParser.START_TAG && pathsParser.name != "paths") {
                val tag = pathsParser.name
                val pathAttr = pathsParser.getAttributeValue(null, "path").orEmpty()
                pathTags.add(tag to pathAttr)
            }
            pEvent = pathsParser.next()
        }
        assertTrue(pathTags.isNotEmpty())
        assertTrue(
            "FileProvider paths must only expose cache-path entries",
            pathTags.all { (tag, _) -> tag == "cache-path" }
        )
        assertTrue(pathTags.any { (_, path) -> path == "reports/" })
        assertTrue(pathTags.any { (_, path) -> path == "share_cards/" })

        // Verify FileProvider component is non-exported and requires temporary URI grants
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PROVIDERS
        )
        val fileProvider = pkgInfo.providers?.firstOrNull {
            it.name == "androidx.core.content.FileProvider"
        }
        assertNotNull("FileProvider must be registered in manifest", fileProvider)
        assertFalse("FileProvider must have android:exported=false", fileProvider!!.exported)
        assertTrue("FileProvider must require grantUriPermissions=true", fileProvider.grantUriPermissions)
    }

    @Test
    fun `CacheCleanupManager purges expired PDFs and clears all report exports on demand`() {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val shareCardsDir = File(context.cacheDir, "share_cards").apply { mkdirs() }

        val now = 1_000_000_000L
        val oldPdf = File(reportsDir, "old_loan_report.pdf").apply {
            writeText("sensitive-pdf-old")
            setLastModified(now - 15 * 60_000L)
        }
        val freshPdf = File(reportsDir, "fresh_loan_report.pdf").apply {
            writeText("sensitive-pdf-fresh")
            setLastModified(now - 60_000L)
        }
        val oldCard = File(shareCardsDir, "old_card.png").apply {
            writeText("old-png")
            setLastModified(now - 20 * 60_000L)
        }
        val rootPdf = File(context.cacheDir, "stray_export.pdf").apply {
            writeText("stray-pdf")
            setLastModified(now - 30 * 60_000L)
        }
        val unrelatedCacheFile = File(context.cacheDir, "okhttp_unrelated.dat").apply {
            writeText("keep-me")
            setLastModified(now - 30 * 60_000L)
        }

        // Age-based purge (10-minute grace window on backgrounding) removes expired reports while keeping active share target
        val expiredDeleted = CacheCleanupManager.purgeReportsOlderThan(
            context = context,
            maxAgeMs = 10 * 60_000L,
            nowMs = now
        )
        assertEquals(3, expiredDeleted)
        assertFalse(oldPdf.exists())
        assertFalse(oldCard.exists())
        assertFalse(rootPdf.exists())
        assertTrue("Fresh PDF inside share grace window should survive background cleanup", freshPdf.exists())
        assertTrue("Non-report cache file should remain untouched", unrelatedCacheFile.exists())

        // Full purge on cold start or app exit immediately deletes remaining report files
        val allDeleted = CacheCleanupManager.purgeAllCachedReports(context)
        assertEquals(1, allDeleted)
        assertFalse(freshPdf.exists())
        assertTrue(unrelatedCacheFile.exists())
        unrelatedCacheFile.delete()
    }

    @Test
    fun `SecurePrefsProvider migrates and wipes legacy plaintext SharedPreferences`() {
        val legacyName = "nexzy_audit_legacy_test"
        val targetName = "nexzy_audit_target_test"

        val legacyPrefs = context.getSharedPreferences(legacyName, Context.MODE_PRIVATE)
        legacyPrefs.edit()
            .putString("backup_pin_hash", "salted_hash_value")
            .putBoolean("biometric_lock_enabled", true)
            .putInt("daily_tokens_used", 2)
            .putStringSet("favorite_calculator_ids", setOf("sip", "emi"))
            .commit()

        val targetEncrypted = context.getSharedPreferences(targetName, Context.MODE_PRIVATE)
        targetEncrypted.edit().clear().commit()

        SecurePrefsProvider.migrateLegacyPlaintextIfPresent(
            appContext = context,
            legacyPrefName = legacyName,
            targetEncrypted = targetEncrypted
        )

        assertEquals("salted_hash_value", targetEncrypted.getString("backup_pin_hash", null))
        assertTrue(targetEncrypted.getBoolean("biometric_lock_enabled", false))
        assertEquals(2, targetEncrypted.getInt("daily_tokens_used", -1))
        assertEquals(setOf("sip", "emi"), targetEncrypted.getStringSet("favorite_calculator_ids", emptySet()))

        // Legacy plaintext preference file must be completely emptied after migration
        assertTrue(legacyPrefs.all.isEmpty())
        assertEquals("nexzy_secure_nexzy_security_prefs", SecurePrefsProvider.encryptedPrefFileName("nexzy_security_prefs"))
        assertEquals("nexzy_secure_nexzy_security_prefs", SecurePrefsProvider.encryptedPrefFileName("nexzy_secure_nexzy_security_prefs"))
    }

    @Test
    fun `MainActivity sets FLAG_SECURE and purges orphaned cached PDFs during lifecycle`() {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(
                context,
                FirebaseOptions.Builder()
                    .setApplicationId("1:123456789012:android:testappid")
                    .setApiKey("test-robolectric-placeholder-key")
                    .setProjectId("test-robolectric-project")
                    .build()
            )
        }

        val orphanReport = File(File(context.cacheDir, "reports").apply { mkdirs() }, "orphan_tax_report.pdf").apply {
            writeText("orphan-pdf")
        }
        assertTrue(orphanReport.exists())

        val controller = Robolectric.buildActivity(MainActivity::class.java).create()
        val activity = controller.get()

        val hasFlagSecure = (activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0
        assertTrue("MainActivity window must enforce FLAG_SECURE against screenshots/recording", hasFlagSecure)
        assertFalse("MainActivity.onCreate must purge orphaned cached PDFs", orphanReport.exists())

        // Simulate report created during session, then activity finishing onDestroy()
        val sessionReport = File(File(context.cacheDir, "reports").apply { mkdirs() }, "session_report.pdf").apply {
            writeText("session-pdf")
        }
        assertTrue(sessionReport.exists())
        activity.finish()
        controller.destroy()
        assertFalse("MainActivity.onDestroy(isFinishing) must purge cached PDFs", sessionReport.exists())
    }
}
