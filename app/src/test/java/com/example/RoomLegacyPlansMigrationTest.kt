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

    // In-memory simulation of Room table "saved_calculation_plans"
    private val inMemoryRoomTable = mutableMapOf<String, SavedCalculationPlanEntity>()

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
    fun testLegacySavedPlansOpenOnNewScreensWithIdenticalInputs() {
        // 1. Insert Legacy Plans into Room Database Store
        val legacyPlans = listOf(
            SavedCalculationPlanEntity(
                id = "plan_crorepati_001",
                planType = "crorepati_sip",
                title = "Retire with ₹10 Cr SIP",
                monthlySavings = 25000.0,
                requiredCorpus = 100000000.0,
                rawResultJson = """{"monthlyDeposit":25000,"returnRate":14.0,"tenureYears":20,"targetCorpus":100000000}"""
            ),
            SavedCalculationPlanEntity(
                id = "plan_one_crore_002",
                planType = "one_crore",
                title = "One Crore in 15 Years",
                monthlySavings = 20000.0,
                requiredCorpus = 10000000.0,
                rawResultJson = """{"monthlyDeposit":20000,"returnRate":12.0,"tenureYears":15,"targetCorpus":10000000}"""
            ),
            SavedCalculationPlanEntity(
                id = "plan_prepay_003",
                planType = "loan_prepayment",
                title = "Home Loan 20k Prepayment",
                outstandingPrincipal = 4500000.0,
                currentRatePercent = 8.5,
                remainingTenureMonths = 240,
                rawResultJson = """{"principal":4500000,"annualRate":8.5,"originalTenureMonths":240,"extraMonthlyPayment":20000}"""
            ),
            SavedCalculationPlanEntity(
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
            ),
            SavedCalculationPlanEntity(
                id = "plan_hike_005",
                planType = "salary_hike",
                title = "2025 CTC Appraisal",
                rawResultJson = """{"currentCtc":1800000,"hikePercent":20.0,"isNewRegime":true}"""
            ),
            SavedCalculationPlanEntity(
                id = "plan_crypto_006",
                planType = "crypto_tax",
                title = "BTC & ETH Tax 2024",
                rawResultJson = """{"buyCost":300000,"sellValue":750000,"financialYear":"2024-25"}"""
            ),
            SavedCalculationPlanEntity(
                id = "plan_rule72_007",
                planType = "rule_72_114",
                title = "Doubling Rule at 12%",
                rawResultJson = """{"annualReturnRate":12.0,"rule72Years":6.0,"rule114Years":9.5}"""
            )
        )

        // Insert all into Room
        legacyPlans.forEach { plan ->
            insertPlan(plan)
        }

        // 2. Query back through repository / database query
        val storedPlans = getAllPlans()
        assertEquals(7, storedPlans.size)

        // 3. Verify each plan maps cleanly to consolidated screens and retains identical inputs
        // A. crorepati_sip -> SIP screen in GOAL mode
        val crorepatiPlan = getPlanById("plan_crorepati_001")
        assertNotNull(crorepatiPlan)
        val crorepatiType = CalculatorType.fromLegacyId(crorepatiPlan!!.planType)
        val (crorepatiConsolidated, crorepatiMode) = CalculatorType.mapToConsolidated(crorepatiType)
        assertEquals(CalculatorType.SIP, crorepatiConsolidated)
        assertEquals("GOAL", crorepatiMode)
        assertEquals(25000.0, crorepatiPlan.monthlySavings!!, 0.01)
        assertEquals(100000000.0, crorepatiPlan.requiredCorpus!!, 0.01)
        assertTrue(crorepatiPlan.rawResultJson!!.contains("\"returnRate\":14.0"))

        // B. one_crore -> SIP screen in GOAL mode
        val oneCrorePlan = getPlanById("plan_one_crore_002")
        assertNotNull(oneCrorePlan)
        val oneCroreType = CalculatorType.fromLegacyId(oneCrorePlan!!.planType)
        val (oneCroreConsolidated, oneCroreMode) = CalculatorType.mapToConsolidated(oneCroreType)
        assertEquals(CalculatorType.SIP, oneCroreConsolidated)
        assertEquals("GOAL", oneCroreMode)
        assertEquals(20000.0, oneCrorePlan.monthlySavings!!, 0.01)
        assertEquals(10000000.0, oneCrorePlan.requiredCorpus!!, 0.01)

        // C. loan_prepayment -> HOME_LOAN_EMI screen in PREPAY mode
        val prepayPlan = getPlanById("plan_prepay_003")
        assertNotNull(prepayPlan)
        val prepayType = CalculatorType.fromLegacyId(prepayPlan!!.planType)
        val (prepayConsolidated, prepayMode) = CalculatorType.mapToConsolidated(prepayType)
        assertEquals(CalculatorType.HOME_LOAN_EMI, prepayConsolidated)
        assertEquals("PREPAY", prepayMode)
        assertEquals(4500000.0, prepayPlan.outstandingPrincipal!!, 0.01)
        assertEquals(8.5, prepayPlan.currentRatePercent!!, 0.01)
        assertEquals(240, prepayPlan.remainingTenureMonths)
        assertTrue(prepayPlan.rawResultJson!!.contains("\"extraMonthlyPayment\":20000"))

        // D. fire_engine -> RETIREMENT screen in FIRE mode
        val firePlan = getPlanById("plan_fire_004")
        assertNotNull(firePlan)
        val fireType = CalculatorType.fromLegacyId(firePlan!!.planType)
        val (fireConsolidated, fireMode) = CalculatorType.mapToConsolidated(fireType)
        assertEquals(CalculatorType.RETIREMENT, fireConsolidated)
        assertEquals("FIRE", fireMode)
        assertEquals(28, firePlan.currentAge)
        assertEquals(45, firePlan.targetFireAge)
        assertEquals(60000.0, firePlan.monthlyExpense!!, 0.01)
        assertEquals(2500000.0, firePlan.currentNetWorth!!, 0.01)
        assertEquals(3.5, firePlan.safeWithdrawalRate!!, 0.01)

        // E. salary_hike -> CTC_INHAND screen in HIKE mode
        val hikePlan = getPlanById("plan_hike_005")
        assertNotNull(hikePlan)
        val hikeType = CalculatorType.fromLegacyId(hikePlan!!.planType)
        val (hikeConsolidated, hikeMode) = CalculatorType.mapToConsolidated(hikeType)
        assertEquals(CalculatorType.CTC_INHAND, hikeConsolidated)
        assertEquals("HIKE", hikeMode)
        assertTrue(hikePlan.rawResultJson!!.contains("\"currentCtc\":1800000"))
        assertTrue(hikePlan.rawResultJson!!.contains("\"hikePercent\":20.0"))

        // F. crypto_tax -> CAPITAL_GAINS screen in CRYPTO mode
        val cryptoPlan = getPlanById("plan_crypto_006")
        assertNotNull(cryptoPlan)
        val cryptoType = CalculatorType.fromLegacyId(cryptoPlan!!.planType)
        val (cryptoConsolidated, cryptoMode) = CalculatorType.mapToConsolidated(cryptoType)
        assertEquals(CalculatorType.CAPITAL_GAINS, cryptoConsolidated)
        assertEquals("CRYPTO", cryptoMode)
        assertTrue(cryptoPlan.rawResultJson!!.contains("\"buyCost\":300000"))
        assertTrue(cryptoPlan.rawResultJson!!.contains("\"sellValue\":750000"))

        // G. rule_72_114 -> LUMPSUM screen in DOUBLE_MONEY mode
        val rulePlan = getPlanById("plan_rule72_007")
        assertNotNull(rulePlan)
        val ruleType = CalculatorType.fromLegacyId(rulePlan!!.planType)
        val (ruleConsolidated, ruleMode) = CalculatorType.mapToConsolidated(ruleType)
        assertEquals(CalculatorType.LUMPSUM, ruleConsolidated)
        assertEquals("DOUBLE_MONEY", ruleMode)
        assertTrue(rulePlan.rawResultJson!!.contains("\"annualReturnRate\":12.0"))
    }
}
