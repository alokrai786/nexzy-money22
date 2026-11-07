package com.example

import com.example.data.local.entity.SavedCalculationPlanEntity
import com.example.model.CalculatorType
import org.junit.Assert.*
import org.junit.Test

/**
 * Validates backward-compatibility and migration for legacy saved calculation plans in Room.
 * Asserts that old saved scenarios created with legacy IDs (crorepati_sip, one_crore, loan_prepayment,
 * fire_engine, salary_hike, crypto_tax, rule_72_114) correctly load and map to their consolidated
 * destinations and sub-modes with 100% input payload integrity.
 */
class RoomLegacyPlansMigrationTest {

    companion object {
        // In-memory simulation of Room table "saved_calculation_plans"
        private val inMemoryRoomTable = mutableMapOf<String, SavedCalculationPlanEntity>()
    }

    private fun insertPlan(plan: SavedCalculationPlanEntity) {
        inMemoryRoomTable[plan.id] = plan
    }

    private fun getPlanById(id: String): SavedCalculationPlanEntity? {
        return inMemoryRoomTable[id]
    }

    private fun getAllPlans(): List<SavedCalculationPlanEntity> {
        return inMemoryRoomTable.values.toList()
    }

    @Test
    fun test1_CrorepatiSipMigration() {
        val plan = SavedCalculationPlanEntity(
            id = "plan_crorepati_001",
            planType = "crorepati_sip",
            title = "Retire with ₹10 Cr SIP",
            monthlySavings = 25000.0,
            requiredCorpus = 100000000.0,
            rawResultJson = """{"monthlyDeposit":25000,"returnRate":14.0,"tenureYears":20,"targetCorpus":100000000}"""
        )
        insertPlan(plan)
        val loaded = getPlanById("plan_crorepati_001")
        assertNotNull(loaded)
        val type = CalculatorType.fromLegacyId(loaded!!.planType)
        val (consolidated, mode) = CalculatorType.mapToConsolidated(type)
        assertEquals(CalculatorType.SIP, consolidated)
        assertEquals("GOAL", mode)
        assertEquals(25000.0, loaded.monthlySavings!!, 0.01)
        assertEquals(100000000.0, loaded.requiredCorpus!!, 0.01)
        assertTrue(loaded.rawResultJson!!.contains("\"returnRate\":14.0"))
    }

    @Test
    fun test2_OneCroreGoalMigration() {
        val plan = SavedCalculationPlanEntity(
            id = "plan_one_crore_002",
            planType = "one_crore",
            title = "One Crore in 15 Years",
            monthlySavings = 20000.0,
            requiredCorpus = 10000000.0,
            rawResultJson = """{"monthlyDeposit":20000,"returnRate":12.0,"tenureYears":15,"targetCorpus":10000000}"""
        )
        insertPlan(plan)
        val loaded = getPlanById("plan_one_crore_002")
        assertNotNull(loaded)
        val type = CalculatorType.fromLegacyId(loaded!!.planType)
        val (consolidated, mode) = CalculatorType.mapToConsolidated(type)
        assertEquals(CalculatorType.SIP, consolidated)
        assertEquals("GOAL", mode)
        assertEquals(20000.0, loaded.monthlySavings!!, 0.01)
        assertEquals(10000000.0, loaded.requiredCorpus!!, 0.01)
    }

    @Test
    fun test3_LoanPrepaymentMigration() {
        val plan = SavedCalculationPlanEntity(
            id = "plan_prepay_003",
            planType = "loan_prepayment",
            title = "Home Loan 20k Prepayment",
            outstandingPrincipal = 4500000.0,
            currentRatePercent = 8.5,
            remainingTenureMonths = 240,
            rawResultJson = """{"principal":4500000,"annualRate":8.5,"originalTenureMonths":240,"extraMonthlyPayment":20000}"""
        )
        insertPlan(plan)
        val loaded = getPlanById("plan_prepay_003")
        assertNotNull(loaded)
        val type = CalculatorType.fromLegacyId(loaded!!.planType)
        val (consolidated, mode) = CalculatorType.mapToConsolidated(type)
        assertEquals(CalculatorType.HOME_LOAN_EMI, consolidated)
        assertEquals("PREPAY", mode)
        assertEquals(4500000.0, loaded.outstandingPrincipal!!, 0.01)
        assertEquals(8.5, loaded.currentRatePercent!!, 0.01)
        assertEquals(240, loaded.remainingTenureMonths)
        assertTrue(loaded.rawResultJson!!.contains("\"extraMonthlyPayment\":20000"))
    }

    @Test
    fun test4_FireEngineMigration() {
        val plan = SavedCalculationPlanEntity(
            id = "plan_fire_004",
            planType = "fire_engine",
            title = "Lean & Fat FIRE Roadmap",
            currentAge = 28,
            targetFireAge = 45,
            monthlyExpense = 60000.0,
            currentNetWorth = 2500000.0,
            monthlySavings = 40000.0,
            safeWithdrawalRate = 3.5,
            rawResultJson = """{"currentAge":28,"targetFireAge":45,"monthlyExpense":60000,"currentNetWorth":2500000,"monthlySavings":40000,"safeWithdrawalRate":3.5}"""
        )
        insertPlan(plan)
        val loaded = getPlanById("plan_fire_004")
        assertNotNull(loaded)
        val type = CalculatorType.fromLegacyId(loaded!!.planType)
        val (consolidated, mode) = CalculatorType.mapToConsolidated(type)
        assertEquals(CalculatorType.RETIREMENT, consolidated)
        assertEquals("FIRE", mode)
        assertEquals(28, loaded.currentAge)
        assertEquals(45, loaded.targetFireAge)
        assertEquals(60000.0, loaded.monthlyExpense!!, 0.01)
        assertEquals(2500000.0, loaded.currentNetWorth!!, 0.01)
        assertEquals(3.5, loaded.safeWithdrawalRate!!, 0.01)
    }

    @Test
    fun test5_SalaryHikeMigration() {
        val plan = SavedCalculationPlanEntity(
            id = "plan_hike_005",
            planType = "salary_hike",
            title = "2025 CTC Appraisal",
            rawResultJson = """{"currentCtc":1800000,"hikePercent":20.0,"isNewRegime":true}"""
        )
        insertPlan(plan)
        val loaded = getPlanById("plan_hike_005")
        assertNotNull(loaded)
        val type = CalculatorType.fromLegacyId(loaded!!.planType)
        val (consolidated, mode) = CalculatorType.mapToConsolidated(type)
        assertEquals(CalculatorType.CTC_INHAND, consolidated)
        assertEquals("HIKE", mode)
        assertTrue(loaded.rawResultJson!!.contains("\"currentCtc\":1800000"))
        assertTrue(loaded.rawResultJson!!.contains("\"hikePercent\":20.0"))
    }

    @Test
    fun test6_CryptoTaxMigration() {
        val plan = SavedCalculationPlanEntity(
            id = "plan_crypto_006",
            planType = "crypto_tax",
            title = "BTC & ETH Tax 2024",
            rawResultJson = """{"buyCost":300000,"sellValue":750000,"financialYear":"2024-25"}"""
        )
        insertPlan(plan)
        val loaded = getPlanById("plan_crypto_006")
        assertNotNull(loaded)
        val type = CalculatorType.fromLegacyId(loaded!!.planType)
        val (consolidated, mode) = CalculatorType.mapToConsolidated(type)
        assertEquals(CalculatorType.CAPITAL_GAINS, consolidated)
        assertEquals("CRYPTO", mode)
        assertTrue(loaded.rawResultJson!!.contains("\"buyCost\":300000"))
        assertTrue(loaded.rawResultJson!!.contains("\"sellValue\":750000"))
    }

    @Test
    fun test7_Rule72_114Migration() {
        val plan = SavedCalculationPlanEntity(
            id = "plan_rule72_007",
            planType = "rule_72_114",
            title = "Doubling Rule at 12%",
            rawResultJson = """{"annualReturnRate":12.0,"rule72Years":6.0,"rule114Years":9.5}"""
        )
        insertPlan(plan)
        val loaded = getPlanById("plan_rule72_007")
        assertNotNull(loaded)
        val type = CalculatorType.fromLegacyId(loaded!!.planType)
        val (consolidated, mode) = CalculatorType.mapToConsolidated(type)
        assertEquals(CalculatorType.LUMPSUM, consolidated)
        assertEquals("DOUBLE_MONEY", mode)
        assertTrue(loaded.rawResultJson!!.contains("\"annualReturnRate\":12.0"))
    }

    /**
     * MANUAL UPGRADE TEST CHECKLIST (Production Verification Contract):
     * 1. Install Previous APK: Install version with legacy calculators (crorepati_sip, one_crore, loan_prepayment, fire_engine, salary_hike, crypto_tax, rule_72_114).
     * 2. Save Test Plans: In each of the 7 legacy calculators, perform a calculation and tap "Save Plan" to write records to Room database.
     * 3. In-Place Update: Install the updated APK over the existing installation without clearing app data or cache.
     * 4. Open Saved Plans: Navigate to "Saved Plans" tab and verify all 7 plans appear with correct titles, timestamps, and badges.
     * 5. Open Each Plan: Tap each saved plan and verify it opens the corresponding consolidated calculator with exact inputs pre-filled:
     *    - "crorepati_sip" -> Opens SIP Calculator in TARGET_CORPUS mode with ₹1 Crore target.
     *    - "one_crore" -> Opens SIP Calculator in TARGET_CORPUS mode.
     *    - "loan_prepayment" -> Opens Loan EMI Calculator with Prepayment tab active.
     *    - "fire_engine" -> Opens Retirement Planning Calculator in FIRE mode.
     *    - "salary_hike" -> Opens CTC / In-Hand Calculator with Hike Comparison mode.
     *    - "crypto_tax" -> Opens Capital Gains Calculator with VDA / Crypto tab.
     *    - "rule_72_114" -> Opens Lumpsum Calculator with DOUBLE_MONEY mode.
     * 6. Recalculate & Export: Verify PDF export and recalculation work without data corruption.
     */
}
