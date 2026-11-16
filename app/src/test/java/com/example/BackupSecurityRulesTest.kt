package com.example

import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.xmlpull.v1.XmlPullParser

@RunWith(RobolectricTestRunner::class)
class BackupSecurityRulesTest {

    private data class ExclusionRule(
        val section: String,
        val domain: String,
        val path: String
    )

    private fun parseXmlExclusions(context: Context, xmlResId: Int): List<ExclusionRule> {
        val rules = mutableListOf<ExclusionRule>()
        val parser = context.resources.getXml(xmlResId)
        var currentSection = ""
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "full-backup-content", "cloud-backup", "device-transfer" -> {
                            currentSection = parser.name
                        }
                        "exclude" -> {
                            val domain = parser.getAttributeValue(null, "domain").orEmpty()
                            val path = parser.getAttributeValue(null, "path").orEmpty()
                            rules.add(ExclusionRule(currentSection, domain, path))
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == currentSection) {
                        currentSection = ""
                    }
                }
            }
            eventType = parser.next()
        }
        return rules
    }

    @Test
    fun testManifestDisablesAutoBackup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appInfo = context.applicationInfo
        assertEquals(
            "AndroidManifest must keep android:allowBackup=false",
            0,
            appInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP
        )
    }

    @Test
    fun testBackupRulesExcludeActualRoomDatabaseAndSidecars() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val actualDbName = AppDatabase.getInstance(context).openHelper.databaseName
        assertEquals("nexzymoney_offline.db", actualDbName)

        val expectedDbPaths = listOf(
            actualDbName,
            "$actualDbName-wal",
            "$actualDbName-shm",
            "$actualDbName-journal"
        )
        val expectedPrefPaths = listOf(
            "nexzy_security_prefs.xml",
            "nexzy_ai_token_prefs.xml",
            "nexzy_money_emi_reminders.xml",
            "nexzy_money_savings_goals.xml"
        )

        val legacyRules = parseXmlExclusions(context, R.xml.backup_rules)
            .filter { it.section == "full-backup-content" }
        expectedDbPaths.forEach { dbPath ->
            assertTrue(
                "backup_rules.xml must exclude database/$dbPath",
                legacyRules.any { it.domain == "database" && it.path == dbPath }
            )
        }
        expectedPrefPaths.forEach { prefPath ->
            assertTrue(
                "backup_rules.xml must exclude sharedpref/$prefPath",
                legacyRules.any { it.domain == "sharedpref" && it.path == prefPath }
            )
        }
        assertFalse(
            "backup_rules.xml must not retain stale nexzymoney_database.db entry",
            legacyRules.any { it.path == "nexzymoney_database.db" }
        )
    }

    @Test
    fun testDataExtractionRulesExcludeDatabaseAndPrefsInBothCloudAndDeviceTransfer() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val actualDbName = AppDatabase.getInstance(context).openHelper.databaseName!!

        val expectedDbPaths = listOf(
            actualDbName,
            "$actualDbName-wal",
            "$actualDbName-shm",
            "$actualDbName-journal"
        )
        val expectedPrefPaths = listOf(
            "nexzy_security_prefs.xml",
            "nexzy_ai_token_prefs.xml",
            "nexzy_money_emi_reminders.xml",
            "nexzy_money_savings_goals.xml"
        )

        val extractionRules = parseXmlExclusions(context, R.xml.data_extraction_rules)

        listOf("cloud-backup", "device-transfer").forEach { section ->
            val sectionRules = extractionRules.filter { it.section == section }
            expectedDbPaths.forEach { dbPath ->
                assertTrue(
                    "data_extraction_rules.xml <$section> must exclude database/$dbPath",
                    sectionRules.any { it.domain == "database" && it.path == dbPath }
                )
            }
            expectedPrefPaths.forEach { prefPath ->
                assertTrue(
                    "data_extraction_rules.xml <$section> must exclude sharedpref/$prefPath",
                    sectionRules.any { it.domain == "sharedpref" && it.path == prefPath }
                )
            }
            assertFalse(
                "data_extraction_rules.xml <$section> must not contain stale nexzymoney_database.db",
                sectionRules.any { it.path == "nexzymoney_database.db" }
            )
        }
    }
}
