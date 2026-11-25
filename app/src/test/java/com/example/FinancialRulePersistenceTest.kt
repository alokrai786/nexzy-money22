package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.FinancialRuleSeedData
import com.example.data.local.entity.FinancialRuleEntity
import com.example.data.repository.FinancialRuleRepository
import com.example.data.repository.SavedCalculationPlanRepository
import com.example.model.FireResult
import com.example.model.LoanSwitchResult
import kotlinx.coroutines.flow.first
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
class FinancialRulePersistenceTest {

    private lateinit var database: AppDatabase
    private lateinit var ruleRepository: FinancialRuleRepository
    private lateinit var planRepository: SavedCalculationPlanRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        ruleRepository = FinancialRuleRepository(database.financialRuleDao())
        planRepository = SavedCalculationPlanRepository(database.savedCalculationPlanDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `test initial seed data contains verified rules for tax, repo, ppf, and epfo`() = runBlocking {
        val seedRules = FinancialRuleSeedData.getInitialVerifiedRules()
        database.financialRuleDao().insertRules(seedRules)

        val activeRules = ruleRepository.allActiveRules.first()
        assertTrue("Active rules should not be empty", activeRules.isNotEmpty())

        val taxRule = ruleRepository.getActiveRule("TAX_INCOME_NEW_REGIME")
        assertNotNull("New regime tax rule should exist", taxRule)
        assertEquals("TAX_SLAB", taxRule?.category)
        assertEquals(2, taxRule?.version)
        assertEquals("ENACTED", taxRule?.verificationStatus)
        assertTrue(taxRule!!.contentPayload.contains("standardDeduction"))
        assertTrue(taxRule.contentPayload.contains("75000"))
        assertEquals("FY 2026-27", taxRule.financialYear)
        assertEquals("AY 2027-28", taxRule.assessmentYear)
        assertEquals("2026-04-01", taxRule.publishedDate)
        assertEquals(FinancialRuleSeedData.EPOCH_TAX_YEAR_2026_27_VERIFIED, taxRule.lastVerifiedEpochMs)

        val repoRule = ruleRepository.getActiveRule("INTEREST_RBI_POLICY_REPO")
        assertNotNull("RBI repo rule should exist", repoRule)
        assertEquals("INTEREST_RATE", repoRule?.category)
        assertTrue(repoRule!!.contentPayload.contains("6.5"))
        assertEquals(FinancialRuleSeedData.EPOCH_RBI_MPC_OCT_2024, repoRule.lastVerifiedEpochMs)

        val epfoRule = ruleRepository.getActiveRule("REGULATION_EPFO_RULES")
        assertNotNull("EPFO rule should exist", epfoRule)
        assertEquals("REGULATION", epfoRule?.category)
        assertTrue(epfoRule!!.contentPayload.contains("8.25"))
        assertEquals(FinancialRuleSeedData.EPOCH_EPFO_RATIFIED, epfoRule.lastVerifiedEpochMs)
    }

    @Test
    fun `test atomic update preserving history deactivates previous version and increments version`() = runBlocking {
        val initialRule = FinancialRuleEntity(
            id = "test_rule_v1",
            ruleKey = "TEST_PPF_RATE",
            category = "INTEREST_RATE",
            title = "PPF Interest Rate",
            version = 1,
            effectiveDate = "2024-04-01",
            sourceUrl = "https://dea.gov.in",
            sourceAuthority = "Department of Economic Affairs",
            contentPayload = "{\"ratePercent\": 7.1}",
            lastVerifiedEpochMs = 1727700000000L,
            publishedDate = "2024-03-31",
            isActive = true
        )
        database.financialRuleDao().insertRule(initialRule)

        // Verify version 1 is active
        val v1Active = ruleRepository.getActiveRule("TEST_PPF_RATE")
        assertNotNull(v1Active)
        assertEquals(1, v1Active?.version)
        assertTrue(v1Active!!.isActive)

        // Atomically update rule with new rate (v2)
        val updatedRule = initialRule.copy(
            id = "test_rule_v2",
            effectiveDate = "2025-01-01",
            contentPayload = "{\"ratePercent\": 7.2}",
            lastVerifiedEpochMs = 1735689600000L,
            changeNotes = "Q4 review slight increase"
        )
        ruleRepository.updateRulePreservingHistory(updatedRule)

        // Now active rule should be version 2
        val v2Active = ruleRepository.getActiveRule("TEST_PPF_RATE")
        assertNotNull(v2Active)
        assertEquals(2, v2Active?.version)
        assertTrue(v2Active!!.isActive)
        assertTrue(v2Active.contentPayload.contains("7.2"))
        assertEquals(1735689600000L, v2Active.lastVerifiedEpochMs)

        // History check: both v1 and v2 should exist in database!
        val history = ruleRepository.getRuleHistory("TEST_PPF_RATE").first()
        assertEquals("Both versions must be preserved in history", 2, history.size)

        val historicalV1 = ruleRepository.getHistoricalVersion("TEST_PPF_RATE", 1)
        assertNotNull("Historical v1 must be retrievable", historicalV1)
        assertFalse("Previous version must be marked inactive", historicalV1!!.isActive)
        assertEquals("{\"ratePercent\": 7.1}", historicalV1.contentPayload)

        val historicalV2 = ruleRepository.getHistoricalVersion("TEST_PPF_RATE", 2)
        assertNotNull(historicalV2)
        assertTrue("Latest version must be active", historicalV2!!.isActive)
    }

    @Test
    fun `test AI verification context generation dynamically formats active database records`() = runBlocking {
        database.financialRuleDao().insertRules(FinancialRuleSeedData.getInitialVerifiedRules())

        val contextStr = ruleRepository.buildAiVerificationContext()
        assertTrue(contextStr.contains("VERIFIED INDIAN FINANCIAL KNOWLEDGE BASE"))
        assertTrue(contextStr.contains("Income-tax Act, 2025 & Finance Act, 2026"))
        assertTrue(contextStr.contains("FY 2026-27"))
        assertTrue(contextStr.contains("AY 2027-28"))
        assertTrue(contextStr.contains("Reserve Bank of India Monetary Policy Committee"))
        assertTrue(contextStr.contains("MANDATORY CITATION RULES FOR AI ASSISTANT"))
    }

    @Test
    fun `test stale rules are not represented as current in AI context`() = runBlocking {
        val expiredRule = FinancialRuleEntity(
            id = "test_expired_rate",
            ruleKey = "TEST_EXPIRED_SMALL_SAVINGS",
            category = "INTEREST_RATE",
            title = "Expired Quarterly Small Savings Rate",
            version = 1,
            effectiveDate = "2023-01-01",
            effectiveUntil = "2023-03-31",
            sourceUrl = "https://dea.gov.in",
            sourceAuthority = "DEA Ministry of Finance",
            contentPayload = "{\"ratePercent\": 7.0}",
            lastVerifiedEpochMs = 1672531200000L,
            publishedDate = "2022-12-31",
            isStale = true,
            verificationStatus = "STALE",
            isActive = true
        )
        database.financialRuleDao().insertRule(expiredRule)

        val context = ruleRepository.buildAiVerificationContext()
        assertTrue("AI context must flag stale rules explicitly", context.contains("⚠️ [STALE / UNVERIFIED RECORD]"))
        assertTrue("AI context must disclose uncertainty for stale rule", context.contains("Do NOT state this as definitely current"))
    }

    @Test
    fun `test filtering rules by financial year for historical reproducibility`() = runBlocking {
        val ruleFy23 = FinancialRuleEntity(
            id = "rule_tax_fy23_24",
            ruleKey = "TAX_INCOME_NEW_REGIME",
            category = "TAX_SLAB",
            title = "Income Tax Slabs — New Tax Regime",
            version = 1,
            effectiveDate = "2023-04-01",
            effectiveUntil = "2024-03-31",
            financialYear = "FY 2023-24",
            assessmentYear = "AY 2024-25",
            sourceUrl = "https://incometaxindia.gov.in",
            sourceAuthority = "CBDT / Finance Act 2023",
            contentPayload = "{\"standardDeduction\": 50000}",
            lastVerifiedEpochMs = 1680307200000L,
            isActive = true
        )
        val ruleFy24 = FinancialRuleEntity(
            id = "rule_tax_fy24_25",
            ruleKey = "TAX_INCOME_NEW_REGIME_V2",
            category = "TAX_SLAB",
            title = "Income Tax Slabs — New Tax Regime",
            version = 2,
            effectiveDate = "2024-04-01",
            effectiveUntil = "2025-03-31",
            financialYear = "FY 2024-25",
            assessmentYear = "AY 2025-26",
            sourceUrl = "https://incometaxindia.gov.in",
            sourceAuthority = "CBDT / Finance Act 2024",
            contentPayload = "{\"standardDeduction\": 75000}",
            lastVerifiedEpochMs = 1729000000000L,
            isActive = true
        )
        database.financialRuleDao().insertRule(ruleFy23)
        database.financialRuleDao().insertRule(ruleFy24)

        val rules23 = ruleRepository.getRulesByFinancialYear("FY 2023-24")
        assertEquals(1, rules23.size)
        assertTrue(rules23[0].contentPayload.contains("50000"))

        val rules24 = ruleRepository.getRulesByFinancialYear("FY 2024-25")
        assertEquals(1, rules24.size)
        assertTrue(rules24[0].contentPayload.contains("75000"))
    }

    @Test
    fun `test saving and retrieving FIRE and Loan Switch calculation plans`() = runBlocking {
        // 1. Save FIRE Plan
        val mockFireResult = FireResult(
            annualExpenses = 600000.0,
            leanFireCorpus = 15000000.0,
            standardFireCorpus = 20000000.0,
            fatFireCorpus = 30000000.0,
            baristaFireCorpus = 10000000.0,
            currentNetWorth = 5000000.0,
            monthlySavings = 50000.0,
            projectedFireAge = 48,
            yearsToFire = 15.5,
            readinessPercent = 25,
            requiredMonthlySavings = 42000.0,
            safeWithdrawalRate = 3.5,
            monthlyIncomePostFire = 58333.0,
            isFireAchieved = false
        )
        planRepository.saveFirePlan(
            title = "My Early FIRE Scenario",
            currentAge = 32,
            targetFireAge = 48,
            monthlyExpense = 50000.0,
            currentNetWorth = 5000000.0,
            monthlySavings = 50000.0,
            safeWithdrawalRate = 3.5,
            fireResult = mockFireResult,
            userNotes = "Aggressive 70% equity allocation"
        )

        // 2. Save Loan Switch Plan
        val mockLoanSwitchResult = LoanSwitchResult(
            outstandingBalance = 4000000.0,
            remainingTenureMonths = 180,
            currentRatePercent = 9.25,
            newRatePercent = 8.50,
            currentMonthlyEmi = 41188.0,
            newMonthlyEmi = 39390.0,
            monthlyEmiSavings = 1798.0,
            currentTotalInterestRemaining = 3413840.0,
            newTotalInterestRemaining = 3090200.0,
            grossInterestSavings = 323640.0,
            processingFeeCost = 10000.0,
            otherSwitchingCharges = 2000.0,
            totalSwitchingCost = 12000.0,
            netLifetimeSavings = 311640.0,
            breakevenMonths = 7,
            isSwitchRecommended = true,
            recommendationSummary = "Recommended: Switching saves ₹3.12 Lakhs.",
            tenureMonthsSaved = 14
        )
        planRepository.saveLoanSwitchPlan(
            title = "Home Loan Switch SBI to HDFC",
            outstandingPrincipal = 4000000.0,
            remainingTenureMonths = 180,
            currentRatePercent = 9.25,
            newRatePercent = 8.50,
            switchResult = mockLoanSwitchResult,
            userNotes = "Breakeven in only 7 months"
        )

        // 3. Verify retrieval
        val allPlans = planRepository.allPlans.first()
        assertEquals(2, allPlans.size)

        val firePlans = planRepository.firePlans.first()
        assertEquals(1, firePlans.size)
        assertEquals("My Early FIRE Scenario", firePlans[0].title)
        assertEquals(20000000.0, firePlans[0].requiredCorpus)

        val loanPlans = planRepository.loanSwitchPlans.first()
        assertEquals(1, loanPlans.size)
        assertEquals("Home Loan Switch SBI to HDFC", loanPlans[0].title)
        assertEquals(311640.0, loanPlans[0].netLifetimeSavings)
    }
}
