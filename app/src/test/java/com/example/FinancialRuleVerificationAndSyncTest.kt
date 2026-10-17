package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.FinancialRuleSeedData
import com.example.data.local.entity.FinancialRuleEntity
import com.example.worker.*
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FinancialRuleVerificationAndSyncTest {

    private lateinit var context: Context
    private lateinit var database: AppDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `test manifest checksum failure rejects manifest and throws exception`() {
        val rules = FinancialRuleSeedData.getInitialVerifiedRules()
        val badChecksum = "invalid_hash_000000000000000000000000000000000000000000000000000000"

        val corruptedManifest = FinancialUpdateManifest(
            schemaVersion = FinancialDataSyncWorker.SUPPORTED_SCHEMA_VERSION,
            manifestVersion = "2024.10.15",
            minSupportedAppVersion = 1,
            publishedAtEpochMs = 1729000000000L,
            checksumSha256 = badChecksum,
            rulesCount = rules.size,
            rules = rules
        )

        try {
            FinancialDataSyncWorker.validateManifest(corruptedManifest)
            fail("Expected ManifestValidationException due to checksum mismatch")
        } catch (e: ManifestValidationException) {
            assertTrue(e.message!!.contains("checksum mismatch", ignoreCase = true))
        }
    }

    @Test
    fun `test malformed manifest with unsupported schema version is rejected`() {
        val rules = FinancialRuleSeedData.getInitialVerifiedRules()
        val unsupportedManifest = FinancialUpdateManifest(
            schemaVersion = 999, // Incompatible future schema
            manifestVersion = "2099.01.01",
            minSupportedAppVersion = 1,
            publishedAtEpochMs = 1729000000000L,
            checksumSha256 = FinancialDataSyncWorker.calculateManifestChecksum(rules),
            rulesCount = rules.size,
            rules = rules
        )

        try {
            FinancialDataSyncWorker.validateManifest(unsupportedManifest)
            fail("Expected ManifestValidationException due to unsupported schema")
        } catch (e: ManifestValidationException) {
            assertTrue(e.message!!.contains("Unsupported manifest schema version", ignoreCase = true))
        }
    }

    @Test
    fun `test malformed manifest with rule count mismatch is rejected`() {
        val rules = FinancialRuleSeedData.getInitialVerifiedRules()
        val mismatchManifest = FinancialUpdateManifest(
            schemaVersion = FinancialDataSyncWorker.SUPPORTED_SCHEMA_VERSION,
            manifestVersion = "2024.10.15",
            minSupportedAppVersion = 1,
            publishedAtEpochMs = 1729000000000L,
            checksumSha256 = FinancialDataSyncWorker.calculateManifestChecksum(rules),
            rulesCount = rules.size + 5, // Header claims 5 more rules than payload contains
            rules = rules
        )

        try {
            FinancialDataSyncWorker.validateManifest(mismatchManifest)
            fail("Expected ManifestValidationException due to rule count mismatch")
        } catch (e: ManifestValidationException) {
            assertTrue(e.message!!.contains("rule count mismatch", ignoreCase = true))
        }
    }

    @Test
    fun `test partial update failure triggers safe rollback preserving previous valid dataset`() = runBlocking {
        val ruleDao = database.financialRuleDao()

        // 1. Initial valid rule seeded
        val initialRule = FinancialRuleEntity(
            id = "initial_valid_rule",
            ruleKey = "TAX_INCOME_NEW_REGIME",
            category = "TAX_SLAB",
            title = "Initial Valid Rule",
            version = 1,
            effectiveDate = "2024-04-01",
            sourceUrl = "https://incometaxindia.gov.in",
            sourceAuthority = "CBDT",
            contentPayload = "{\"standardDeduction\": 75000}",
            lastVerifiedEpochMs = 1729000000000L,
            isActive = true
        )
        ruleDao.insertRule(initialRule)

        val activeBefore = ruleDao.getActiveRuleSync("TAX_INCOME_NEW_REGIME")
        assertEquals(1, activeBefore?.version)
        assertEquals("Initial Valid Rule", activeBefore?.title)

        // 2. Attempt a batch update where one rule fails a database constraint or contains corrupted state
        val goodUpdate = initialRule.copy(
            id = "good_update_rule",
            title = "Updated Good Rule",
            version = 2
        )
        // Simulate a failure: batch update that fails midway in transaction
        try {
            database.runInTransaction {
                runBlocking {
                    ruleDao.updateRulePreservingHistory(goodUpdate)
                    // Deliberately throw an exception inside the transaction
                    throw IllegalStateException("Network or disk corruption during batch ingest")
                }
            }
        } catch (e: IllegalStateException) {
            // Expected
        }

        // 3. Verify rollback: initial valid rule is still intact and active!
        val activeAfter = ruleDao.getActiveRuleSync("TAX_INCOME_NEW_REGIME")
        assertEquals("Previous valid dataset must be preserved on rollback", 1, activeAfter?.version)
        assertEquals("Initial Valid Rule", activeAfter?.title)
    }

    @Test
    fun `test duplicate rule updates do not duplicate active rows`() = runBlocking {
        val ruleDao = database.financialRuleDao()
        val rule = FinancialRuleEntity(
            id = "rule_dup_test_1",
            ruleKey = "TEST_DUPLICATE_KEY",
            category = "INTEREST_RATE",
            title = "Duplicate Test",
            version = 1,
            effectiveDate = "2024-04-01",
            sourceUrl = "https://rbi.org.in",
            sourceAuthority = "RBI",
            contentPayload = "{\"rate\": 6.5}",
            lastVerifiedEpochMs = 1729000000000L,
            isActive = true
        )

        // Apply update once
        ruleDao.updateRulePreservingHistory(rule)
        val firstActive = ruleDao.getActiveRuleSync("TEST_DUPLICATE_KEY")
        assertNotNull(firstActive)

        // Apply update again with same key
        val update2 = rule.copy(
            id = "rule_dup_test_2",
            contentPayload = "{\"rate\": 6.55}"
        )
        ruleDao.updateRulePreservingHistory(update2)

        // Active rules for this key must only have 1 active row (version 2)
        val active = ruleDao.getActiveRuleSync("TEST_DUPLICATE_KEY")
        assertEquals(2, active?.version)

        val allVersions = ruleDao.getAllVersionsForRuleSync("TEST_DUPLICATE_KEY")
        assertEquals(2, allVersions.size)
        val activeCount = allVersions.count { it.isActive }
        assertEquals("Only one version can be active at a time", 1, activeCount)
    }

    @Test
    fun `test unverified proposals are not activated as current rules`() = runBlocking {
        val ruleDao = database.financialRuleDao()

        val proposalRule = FinancialRuleEntity(
            id = "proposal_tax_change",
            ruleKey = "PROPOSAL_UNVERIFIED_SLAB",
            category = "TAX_SLAB",
            title = "Proposed Tax Slab Rumor",
            version = 1,
            effectiveDate = "2025-04-01",
            sourceUrl = "https://news.example.com/speculation",
            sourceAuthority = "News Speculation",
            contentPayload = "{\"standardDeduction\": 100000}",
            verificationStatus = "PROPOSAL", // NOT ENACTED or VERIFIED
            lastVerifiedEpochMs = 1729000000000L,
            isStale = false,
            isActive = true
        )

        val manifest = FinancialUpdateManifest(
            schemaVersion = FinancialDataSyncWorker.SUPPORTED_SCHEMA_VERSION,
            manifestVersion = "2024.10.15",
            minSupportedAppVersion = 1,
            publishedAtEpochMs = 1729000000000L,
            checksumSha256 = FinancialDataSyncWorker.calculateManifestChecksum(listOf(proposalRule)),
            rulesCount = 1,
            rules = listOf(proposalRule)
        )

        val result = FinancialDataSyncWorker.executeSync(context, manifest)
        assertTrue(result is SyncResult.Success)

        // The proposal must NOT be active in the database!
        val activeProposal = ruleDao.getActiveRuleSync("PROPOSAL_UNVERIFIED_SLAB")
        assertNull("Unverified proposal must never be active for calculations", activeProposal)
    }

    @Test
    fun `test unchanged manifest skips full payload download and reports accurate bytes`() = runBlocking {
        // Run 1: initial sync
        val manifest = FinancialUpdateManifest(
            schemaVersion = FinancialDataSyncWorker.SUPPORTED_SCHEMA_VERSION,
            manifestVersion = "2024.10.15",
            minSupportedAppVersion = 1,
            publishedAtEpochMs = 1729000000000L,
            checksumSha256 = FinancialDataSyncWorker.calculateManifestChecksum(FinancialRuleSeedData.getInitialVerifiedRules()),
            rulesCount = FinancialRuleSeedData.getInitialVerifiedRules().size,
            rules = FinancialRuleSeedData.getInitialVerifiedRules()
        )

        val result1 = FinancialDataSyncWorker.executeSync(context, manifest)
        assertTrue(result1 is SyncResult.Success)

        // Run 2: same manifest; should detect identical hash
        val result2 = FinancialDataSyncWorker.executeSync(context, manifest)
        assertTrue("Second run with identical manifest must be AlreadyUpToDate", result2 is SyncResult.AlreadyUpToDate)

        val upToDate = result2 as SyncResult.AlreadyUpToDate
        assertEquals(FinancialDataSyncWorker.MANIFEST_CHECK_ESTIMATED_BYTES, upToDate.bytesDownloaded)
    }
}
