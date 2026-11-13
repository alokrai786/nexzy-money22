package com.example

import com.example.domain.calculator.*
import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal

class BonusCalculatorTest {

    // -------------------------------------------------------------------------
    // 1. EXACT 1/12 VS 0.0833 & LARGE WAGE BASES / ROUNDING
    // -------------------------------------------------------------------------

    @Test
    fun exactOneTwelfth_at7000Ceiling_equalsExact7000Not6997_20() {
        val result = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                accountingYear = BonusAccountingYear.FY_2026_27,
                wageInputMode = BonusWageInputMode.DIRECT_MONTHLY_WAGE,
                directMonthlyStatutoryWage = BigDecimal("15000"),
                centralMinWageSelection = CentralMinWageSelection.USER_ENTERED,
                centralMinWageMonthly = BigDecimal("7000"),
                workedAllWorkingDays = true,
                selectedBonusRatePercent = BigDecimal("20")
            )
        )

        assertEquals(BonusEligibilityStatus.ELIGIBLE, result.eligibilityStatus)
        assertEquals(0, BigDecimal("7000.00").compareTo(result.confirmedMinimumBonus!!))
        assertEquals(0, BigDecimal("16800.00").compareTo(result.confirmedSelectedRateIllustration!!))
        assertEquals(0, BigDecimal("16800.00").compareTo(result.confirmedStatutoryMax20PctIllustration!!))
    }

    @Test
    fun exactOneTwelfth_largeWageBase20000Ceiling_equals20000Not19992() {
        val result = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                accountingYear = BonusAccountingYear.FY_2026_27,
                wageInputMode = BonusWageInputMode.DIRECT_MONTHLY_WAGE,
                directMonthlyStatutoryWage = BigDecimal("20500"),
                centralMinWageSelection = CentralMinWageSelection.USER_ENTERED,
                centralMinWageMonthly = BigDecimal("20000"),
                workedAllWorkingDays = true,
                selectedBonusRatePercent = BigDecimal("15")
            )
        )

        assertEquals(BonusEligibilityStatus.ELIGIBLE, result.eligibilityStatus)
        // 20,000 * 12 = 2,40,000 -> 2,40,000 / 12 = 20,000.00 (not 19,992.00 from 0.0833)
        assertEquals(0, BigDecimal("20000.00").compareTo(result.confirmedMinimumBonus!!))
        // 15% hypothetical illustration = 36,000.00; 20% statutory max = 48,000.00
        assertEquals(0, BigDecimal("36000.00").compareTo(result.confirmedSelectedRateIllustration!!))
        assertEquals(0, BigDecimal("48000.00").compareTo(result.confirmedStatutoryMax20PctIllustration!!))
    }

    @Test
    fun exactOneTwelfth_nonTerminatingFraction_roundsOnlyFinalOutput() {
        // 19,999/mo across 7 whole months => 1,39,993 / 12 = 11,666.083333... -> 11,666.08
        val result = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                accountingYear = BonusAccountingYear.FY_2026_27,
                wageInputMode = BonusWageInputMode.DIRECT_MONTHLY_WAGE,
                directMonthlyStatutoryWage = BigDecimal("19999"),
                centralMinWageSelection = CentralMinWageSelection.USER_ENTERED,
                centralMinWageMonthly = BigDecimal("19999"),
                workedAllWorkingDays = false,
                actualDaysWorked = 175,
                establishmentTotalWorkingDays = 300,
                activeServiceMonths = 7
            )
        )

        assertEquals(BonusEligibilityStatus.ELIGIBLE, result.eligibilityStatus)
        assertEquals(0, BigDecimal("11666.08").compareTo(result.confirmedMinimumBonus!!))
    }

    // -------------------------------------------------------------------------
    // 2. ₹21,000 UNROUNDED ELIGIBILITY BOUNDARIES (S.O. 4711(E))
    // -------------------------------------------------------------------------

    @Test
    fun eligibilityBoundary_immediatelyBelowAtAndAbove21000() {
        val below = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                wageInputMode = BonusWageInputMode.DIRECT_MONTHLY_WAGE,
                directMonthlyStatutoryWage = BigDecimal("20999.99"),
                centralMinWageMonthly = BigDecimal("20999.99")
            )
        )
        assertEquals(BonusEligibilityStatus.ELIGIBLE, below.eligibilityStatus)
        assertEquals(0, BigDecimal("20999.99").compareTo(below.confirmedMinimumBonus!!))

        val exact = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                wageInputMode = BonusWageInputMode.DIRECT_MONTHLY_WAGE,
                directMonthlyStatutoryWage = BigDecimal("21000.00"),
                centralMinWageMonthly = BigDecimal("21000.00")
            )
        )
        assertEquals(BonusEligibilityStatus.ELIGIBLE, exact.eligibilityStatus)
        assertEquals(0, BigDecimal("21000.00").compareTo(exact.confirmedMinimumBonus!!))

        val above = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                wageInputMode = BonusWageInputMode.DIRECT_MONTHLY_WAGE,
                directMonthlyStatutoryWage = BigDecimal("21000.01"),
                centralMinWageMonthly = BigDecimal("21000.00")
            )
        )
        assertEquals(BonusEligibilityStatus.INELIGIBLE, above.eligibilityStatus)
        assertEquals(BonusReasonCode.WAGES_EXCEED_21000_CEILING, above.reasonCode)
        assertNull(above.confirmedMinimumBonus)
    }

    @Test
    fun eligibilityBoundary_unroundedSec2y50PctRule_20999_995vs21000_005() {
        // Core = 10,000, Excluded = 31,999.99 => All = 41,999.99 => 50% = 20,999.995 <= 21,000 -> ELIGIBLE
        val justBelow = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                wageInputMode = BonusWageInputMode.COMPONENT_BREAKDOWN,
                basicPayMonthly = BigDecimal("10000"),
                excludedAllowancesAtoIMonthly = BigDecimal("31999.99"),
                centralMinWageMonthly = BigDecimal("7000")
            )
        )
        assertEquals(BonusEligibilityStatus.ELIGIBLE, justBelow.eligibilityStatus)
        assertEquals(0, BigDecimal("20999.995").compareTo(justBelow.wageBreakdown.totalMonthlyStatutoryWagesExact))

        // Core = 10,000, Excluded = 32,000.01 => All = 42,000.01 => 50% = 21,000.005 > 21,000 -> INELIGIBLE (must NOT round down to 21,000.00)
        val justAbove = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                wageInputMode = BonusWageInputMode.COMPONENT_BREAKDOWN,
                basicPayMonthly = BigDecimal("10000"),
                excludedAllowancesAtoIMonthly = BigDecimal("32000.01"),
                centralMinWageMonthly = BigDecimal("7000")
            )
        )
        assertEquals(BonusEligibilityStatus.INELIGIBLE, justAbove.eligibilityStatus)
        assertEquals(BonusReasonCode.WAGES_EXCEED_21000_CEILING, justAbove.reasonCode)
    }

    @Test
    fun eligibilityBoundary_unroundedInKind3Over17_justBelowAtAndAbove21000() {
        // Cash = 17,849.99 + Kind = 4,000 (capped at 17,849.99 * 3/17) => 17,849.99 * 20 / 17 = 20,999.9882... <= 21,000 -> ELIGIBLE
        val below = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                basicPayMonthly = BigDecimal("17849.99"),
                remunerationInKindMonthly = BigDecimal("4000"),
                centralMinWageMonthly = BigDecimal("7000")
            )
        )
        assertEquals(BonusEligibilityStatus.ELIGIBLE, below.eligibilityStatus)

        // Cash = 17,850.00 + Kind = 3,150.00 => 17,850 * 3/17 = 3,150.00 => exact 21,000.00 -> ELIGIBLE
        val exact = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                basicPayMonthly = BigDecimal("17850.00"),
                remunerationInKindMonthly = BigDecimal("3150.00"),
                centralMinWageMonthly = BigDecimal("7000")
            )
        )
        assertEquals(BonusEligibilityStatus.ELIGIBLE, exact.eligibilityStatus)
        assertEquals(0, BigDecimal("21000").compareTo(exact.wageBreakdown.totalMonthlyStatutoryWagesExact))

        // Cash = 17,850.01 + Kind = 4,000 => 17,850.01 * 20/17 = 21,000.0117... > 21,000 -> INELIGIBLE
        val above = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                basicPayMonthly = BigDecimal("17850.01"),
                remunerationInKindMonthly = BigDecimal("4000"),
                centralMinWageMonthly = BigDecimal("7000")
            )
        )
        assertEquals(BonusEligibilityStatus.INELIGIBLE, above.eligibilityStatus)
        assertEquals(BonusReasonCode.WAGES_EXCEED_21000_CEILING, above.reasonCode)
    }

    // -------------------------------------------------------------------------
    // 3. SECTION 2(y) 50% ADD-BACK & 3/17 REMUNERATION IN KIND
    // -------------------------------------------------------------------------

    @Test
    fun sec2y_excludedAllowancesWithin50Pct_noAddBack_andTerminationJKExcluded() {
        // Basic 10,000 + DA 2,000 = 12,000; Excluded(a-i) = 8,000 (40% of 20,000); Termination(j-k) = 15,000 ignored completely
        val result = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                basicPayMonthly = BigDecimal("10000"),
                dearnessAllowanceMonthly = BigDecimal("2000"),
                excludedAllowancesAtoIMonthly = BigDecimal("8000"),
                terminationBenefitsJtoKMonthly = BigDecimal("15000"),
                centralMinWageMonthly = BigDecimal("7000")
            )
        )

        assertEquals(BonusEligibilityStatus.ELIGIBLE, result.eligibilityStatus)
        assertEquals(0, BigDecimal.ZERO.compareTo(result.wageBreakdown.excessAddBackMonthly))
        assertEquals(0, BigDecimal("12000").compareTo(result.wageBreakdown.totalMonthlyStatutoryWagesExact))
    }

    @Test
    fun sec2y_excludedAllowancesExceed50Pct_addsBackExcess() {
        // Core = 10,000 (Basic 8,000 + DA 2,000); Excluded(a-i) = 14,000; All = 24,000; 50% cap = 12,000; Excess = 2,000 -> Statutory = 12,000
        val result = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                basicPayMonthly = BigDecimal("8000"),
                dearnessAllowanceMonthly = BigDecimal("2000"),
                excludedAllowancesAtoIMonthly = BigDecimal("14000"),
                centralMinWageMonthly = BigDecimal("12500")
            )
        )

        assertEquals(BonusEligibilityStatus.ELIGIBLE, result.eligibilityStatus)
        assertEquals(0, BigDecimal("2000").compareTo(result.wageBreakdown.excessAddBackMonthly))
        assertEquals(0, BigDecimal("12000").compareTo(result.wageBreakdown.totalMonthlyStatutoryWagesExact))
        assertEquals(0, BigDecimal("12000.00").compareTo(result.confirmedMinimumBonus!!))
    }

    @Test
    fun sec2y_remunerationInKind_belowAtAbove15Pct_andZeroCashIndeterminate() {
        // Below 15%: Cash 18,000 + Kind 2,000 = 20,000 (10%)
        val below = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                basicPayMonthly = BigDecimal("18000"),
                remunerationInKindMonthly = BigDecimal("2000"),
                centralMinWageMonthly = BigDecimal("7000")
            )
        )
        assertEquals(0, BigDecimal("2000").compareTo(below.wageBreakdown.deemedInKindWagesMonthly))
        assertEquals(0, BigDecimal("20000").compareTo(below.wageBreakdown.totalMonthlyStatutoryWagesExact))

        // At 15%: Cash 17,000 + Kind 3,000 = 20,000 (exact 15%)
        val atCap = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                basicPayMonthly = BigDecimal("15000"),
                dearnessAllowanceMonthly = BigDecimal("2000"),
                remunerationInKindMonthly = BigDecimal("3000"),
                centralMinWageMonthly = BigDecimal("7000")
            )
        )
        assertEquals(0, BigDecimal("3000").compareTo(atCap.wageBreakdown.deemedInKindWagesMonthly))
        assertEquals(0, BigDecimal("20000").compareTo(atCap.wageBreakdown.totalMonthlyStatutoryWagesExact))

        // Above 15%: Cash 15,000 + Kind 5,000 -> Deemed = (15,000 * 3) / 17 = 2,647.0588..., Final = 300,000 / 17 -> Deemed / Final = 0.15 exact!
        val above = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                basicPayMonthly = BigDecimal("15000"),
                remunerationInKindMonthly = BigDecimal("5000"),
                centralMinWageMonthly = BigDecimal("7000")
            )
        )
        val deemedRatio = above.wageBreakdown.deemedInKindWagesMonthly
            .divide(above.wageBreakdown.totalMonthlyStatutoryWagesExact, java.math.MathContext.DECIMAL128)
        assertTrue(deemedRatio <= BigDecimal("0.15000000001"))
        assertTrue(above.wageBreakdown.inKindInterpretationNote.contains("3/17"))
        assertTrue(above.wageBreakdown.inKindInterpretationNote.contains("settled", ignoreCase = true))

        // Zero Cash + Positive Kind -> INDETERMINATE
        val zeroCash = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                basicPayMonthly = BigDecimal.ZERO,
                remunerationInKindMonthly = BigDecimal("10000"),
                centralMinWageMonthly = BigDecimal("7000")
            )
        )
        assertEquals(BonusEligibilityStatus.INDETERMINATE, zeroCash.eligibilityStatus)
        assertEquals(BonusReasonCode.ALL_IN_KIND_WAGES_REQUIRES_LEGAL_REVIEW, zeroCash.reasonCode)
    }

    // -------------------------------------------------------------------------
    // 4. SECTION 26(1) 30-DAY ELIGIBILITY VS SECTION 28 DEEMED DAYS
    // -------------------------------------------------------------------------

    @Test
    fun thirtyDayGate_below30ActualAndDeemed_isIneligible() {
        val result = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                basicPayMonthly = BigDecimal("10000"),
                workedAllWorkingDays = false,
                actualDaysWorked = 20,
                paidLeaveDays = 5,
                establishmentTotalWorkingDays = 300
            )
        )
        assertEquals(BonusEligibilityStatus.INELIGIBLE, result.eligibilityStatus)
        assertEquals(BonusReasonCode.BELOW_30_DAY_SERVICE_THRESHOLD, result.reasonCode)
    }

    @Test
    fun thirtyDayGate_actual20WithSec28PaidLeave15_returnsIndeterminateWithBothReadings() {
        val result = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                basicPayMonthly = BigDecimal("10000"),
                workedAllWorkingDays = false,
                actualDaysWorked = 20,
                paidLeaveDays = 15,
                establishmentTotalWorkingDays = 300
            )
        )
        assertEquals(BonusEligibilityStatus.INDETERMINATE, result.eligibilityStatus)
        assertEquals(BonusReasonCode.THIRTY_DAY_GATE_DEPENDS_ON_SEC28_SCOPE, result.reasonCode)
        assertEquals(2, result.conditionalLegalReadings.size)
        assertNull(result.confirmedMinimumBonus)
    }

    @Test
    fun thirtyDayGate_actual30ZeroDeemed_passesServiceGate() {
        val result = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                basicPayMonthly = BigDecimal("6000"),
                workedAllWorkingDays = false,
                actualDaysWorked = 30,
                establishmentTotalWorkingDays = 300,
                actualAnnualStatutoryWagesEarned = BigDecimal("6000")
            )
        )
        assertEquals(BonusEligibilityStatus.ELIGIBLE, result.eligibilityStatus)
        assertEquals(0, BigDecimal("500.00").compareTo(result.confirmedMinimumBonus!!))
    }

    // -------------------------------------------------------------------------
    // 5. SECTION 26(2), ACTIVE_SERVICE_MONTHS, SECTION 27 & 28 PARTIAL-YEAR CASES
    // -------------------------------------------------------------------------

    @Test
    fun partialYear_midYearJoiner_cleanCalendarMonths_appliesMonthlyCeiling() {
        val result = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                wageInputMode = BonusWageInputMode.DIRECT_MONTHLY_WAGE,
                directMonthlyStatutoryWage = BigDecimal("18000"),
                centralMinWageSelection = CentralMinWageSelection.USER_ENTERED,
                centralMinWageMonthly = BigDecimal("10000"),
                workedAllWorkingDays = false,
                actualDaysWorked = 150,
                establishmentTotalWorkingDays = 300,
                activeServiceMonths = 6,
                actualAnnualStatutoryWagesEarned = BigDecimal("108000")
            )
        )
        assertEquals(BonusEligibilityStatus.ELIGIBLE, result.eligibilityStatus)
        assertEquals(0, BigDecimal("60000").compareTo(result.annualEligibleWagesCappedExact!!))
        assertEquals(0, BigDecimal("5000.00").compareTo(result.confirmedMinimumBonus!!))
    }

    @Test
    fun partialYear_aboveCeiling_blocksShortcutOnPartialMonthNonCalendarOrMissingMonths() {
        // Mid-month joining flagged -> shortcut disallowed -> INDETERMINATE
        val partialMonth = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                wageInputMode = BonusWageInputMode.DIRECT_MONTHLY_WAGE,
                directMonthlyStatutoryWage = BigDecimal("18000"),
                centralMinWageMonthly = BigDecimal("10000"),
                workedAllWorkingDays = false,
                actualDaysWorked = 140,
                establishmentTotalWorkingDays = 300,
                activeServiceMonths = 6,
                hasPartialJoiningOrExitMonth = true
            )
        )
        assertEquals(BonusEligibilityStatus.INDETERMINATE, partialMonth.eligibilityStatus)
        assertEquals(BonusReasonCode.REQUIRES_VERIFIED_MONTHLY_CAPPED_PAYROLL, partialMonth.reasonCode)

        // Non-calendar payroll flagged -> INDETERMINATE
        val nonCalendar = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                wageInputMode = BonusWageInputMode.DIRECT_MONTHLY_WAGE,
                directMonthlyStatutoryWage = BigDecimal("18000"),
                centralMinWageMonthly = BigDecimal("10000"),
                workedAllWorkingDays = false,
                actualDaysWorked = 150,
                establishmentTotalWorkingDays = 300,
                activeServiceMonths = 6,
                hasNonCalendarPayrollPeriod = true
            )
        )
        assertEquals(BonusEligibilityStatus.INDETERMINATE, nonCalendar.eligibilityStatus)
        assertEquals(BonusReasonCode.REQUIRES_VERIFIED_MONTHLY_CAPPED_PAYROLL, nonCalendar.reasonCode)

        // Missing establishment working days -> INDETERMINATE (no 305/365 default)
        val missingDays = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                wageInputMode = BonusWageInputMode.DIRECT_MONTHLY_WAGE,
                directMonthlyStatutoryWage = BigDecimal("18000"),
                centralMinWageMonthly = BigDecimal("10000"),
                workedAllWorkingDays = false,
                actualDaysWorked = 150,
                establishmentTotalWorkingDays = null
            )
        )
        assertEquals(BonusEligibilityStatus.INDETERMINATE, missingDays.eligibilityStatus)
        assertEquals(BonusReasonCode.ESTABLISHMENT_WORKING_DAYS_REQUIRED, missingDays.reasonCode)
    }

    @Test
    fun partialYear_paidLeaveEqualsTotalWorkingDays_usesFull12MonthCeiling() {
        val result = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                wageInputMode = BonusWageInputMode.DIRECT_MONTHLY_WAGE,
                directMonthlyStatutoryWage = BigDecimal("18000"),
                centralMinWageMonthly = BigDecimal("10000"),
                workedAllWorkingDays = false,
                actualDaysWorked = 260,
                paidLeaveDays = 40,
                establishmentTotalWorkingDays = 300
            )
        )
        assertEquals(BonusEligibilityStatus.ELIGIBLE, result.eligibilityStatus)
        assertEquals(0, BigDecimal("120000").compareTo(result.annualEligibleWagesCappedExact!!))
        assertEquals(0, BigDecimal("10000.00").compareTo(result.confirmedMinimumBonus!!))
    }

    @Test
    fun partialYear_unpaidAbsence_belowVsAboveCeilingTreatment() {
        // Below ceiling + verified actual earned wages -> ELIGIBLE
        val belowCeiling = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                basicPayMonthly = BigDecimal("6500"),
                workedAllWorkingDays = false,
                actualDaysWorked = 280,
                unpaidAbsenceDays = 20,
                establishmentTotalWorkingDays = 300,
                actualAnnualStatutoryWagesEarned = BigDecimal("72800")
            )
        )
        assertEquals(BonusEligibilityStatus.ELIGIBLE, belowCeiling.eligibilityStatus)
        assertEquals(0, BigDecimal("6066.67").compareTo(belowCeiling.confirmedMinimumBonus!!))

        // Above ceiling + unpaid absence without month-wise capped payroll -> INDETERMINATE
        val aboveCeiling = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                wageInputMode = BonusWageInputMode.DIRECT_MONTHLY_WAGE,
                directMonthlyStatutoryWage = BigDecimal("18000"),
                centralMinWageMonthly = BigDecimal("10000"),
                workedAllWorkingDays = false,
                actualDaysWorked = 280,
                unpaidAbsenceDays = 20,
                establishmentTotalWorkingDays = 300,
                activeServiceMonths = 12,
                actualAnnualStatutoryWagesEarned = BigDecimal("200000")
            )
        )
        assertEquals(BonusEligibilityStatus.INDETERMINATE, aboveCeiling.eligibilityStatus)
        assertEquals(BonusReasonCode.REQUIRES_VERIFIED_MONTHLY_CAPPED_PAYROLL, aboveCeiling.reasonCode)
    }

    @Test
    fun partialYear_layOffAndTempDisablement_verifiedPayrollVsIndeterminateWithSec27Floor() {
        // Lay-off without verified payroll -> INDETERMINATE + shows Sec. 27 reduced ₹100 floor (140/300 = 46.67)
        val layOffMissing = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                wageInputMode = BonusWageInputMode.DIRECT_MONTHLY_WAGE,
                directMonthlyStatutoryWage = BigDecimal("12000"),
                centralMinWageMonthly = BigDecimal("10000"),
                workedAllWorkingDays = false,
                actualDaysWorked = 100,
                layOffDays = 40,
                establishmentTotalWorkingDays = 300
            )
        )
        assertEquals(BonusEligibilityStatus.INDETERMINATE, layOffMissing.eligibilityStatus)
        assertEquals(0, BigDecimal("46.67").compareTo(layOffMissing.verifiedSec27ReducedFloorOnly!!))
        assertNull(layOffMissing.confirmedMinimumBonus)

        // Lay-off with verified month-wise Sec. 26(2)-capped payroll -> ELIGIBLE
        val layOffVerified = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                wageInputMode = BonusWageInputMode.DIRECT_MONTHLY_WAGE,
                directMonthlyStatutoryWage = BigDecimal("12000"),
                centralMinWageMonthly = BigDecimal("10000"),
                workedAllWorkingDays = false,
                actualDaysWorked = 100,
                layOffDays = 40,
                establishmentTotalWorkingDays = 300,
                verifiedPayrollSec26_2CappedWages = BigDecimal("44000")
            )
        )
        assertEquals(BonusEligibilityStatus.ELIGIBLE, layOffVerified.eligibilityStatus)
        assertEquals(0, BigDecimal("3666.67").compareTo(layOffVerified.confirmedMinimumBonus!!))

        // Temporary disablement with low verified earned wages (₹180 -> 1/12 = ₹15 < ₹20 reduced ₹100 floor) -> Sec. 27 reduced floor ₹20.00 governs
        val tempDisablementLow = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                basicPayMonthly = BigDecimal("600"),
                workedAllWorkingDays = false,
                actualDaysWorked = 30,
                tempDisablementDays = 30,
                establishmentTotalWorkingDays = 300,
                actualAnnualStatutoryWagesEarned = BigDecimal("180")
            )
        )
        assertEquals(BonusEligibilityStatus.ELIGIBLE, tempDisablementLow.eligibilityStatus)
        assertEquals(0, BigDecimal("20.00").compareTo(tempDisablementLow.confirmedReducedFlatFloorSec27!!))
        assertEquals(0, BigDecimal("20.00").compareTo(tempDisablementLow.confirmedMinimumBonus!!))
    }

    // -------------------------------------------------------------------------
    // 6. UNKNOWN CENTRAL MIN WAGE & FY 2025-26 TRANSITION LIMITATION
    // -------------------------------------------------------------------------

    @Test
    fun unknownCentralMinWage_wagesAbove7000_returnsIndeterminateWithProvisionalFloorOnly() {
        val result = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                wageInputMode = BonusWageInputMode.DIRECT_MONTHLY_WAGE,
                directMonthlyStatutoryWage = BigDecimal("15000"),
                centralMinWageSelection = CentralMinWageSelection.UNKNOWN,
                workedAllWorkingDays = true
            )
        )

        assertEquals(BonusEligibilityStatus.INDETERMINATE, result.eligibilityStatus)
        assertEquals(BonusReasonCode.UNKNOWN_CENTRAL_MIN_WAGE, result.reasonCode)
        assertNull(result.confirmedMinimumBonus)
        assertTrue(result.isProvisionalOrIndeterminate)
        assertEquals(0, BigDecimal("7000.00").compareTo(result.provisionalMinimumBonusFloor!!))
        assertTrue(result.provisionalIllustrationLabel!!.contains("Provisional", ignoreCase = true))
    }

    @Test
    fun fy2025_26_transitionYear_defaultsToIndeterminate_andOptionalIllustrationStaysNonBinding() {
        val defaultTransition = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                accountingYear = BonusAccountingYear.FY_2025_26_TRANSITION,
                basicPayMonthly = BigDecimal("15000"),
                centralMinWageMonthly = BigDecimal("10000"),
                showProvisionalTransitionIllustration = false
            )
        )
        assertEquals(BonusEligibilityStatus.INDETERMINATE, defaultTransition.eligibilityStatus)
        assertEquals(BonusReasonCode.TRANSITION_YEAR_LIMITATION_FY2025_26, defaultTransition.reasonCode)
        assertNull(defaultTransition.confirmedMinimumBonus)
        assertNull(defaultTransition.provisionalMinimumBonusFloor)

        val withProvisional = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                accountingYear = BonusAccountingYear.FY_2025_26_TRANSITION,
                wageInputMode = BonusWageInputMode.DIRECT_MONTHLY_WAGE,
                directMonthlyStatutoryWage = BigDecimal("15000"),
                centralMinWageMonthly = BigDecimal("10000"),
                showProvisionalTransitionIllustration = true
            )
        )
        assertEquals(BonusEligibilityStatus.INDETERMINATE, withProvisional.eligibilityStatus)
        assertNull(withProvisional.confirmedMinimumBonus)
        assertEquals(0, BigDecimal("10000.00").compareTo(withProvisional.provisionalMinimumBonusFloor!!))
        assertTrue(withProvisional.provisionalIllustrationLabel!!.contains("NOT Confirmed", ignoreCase = true))
    }

    // -------------------------------------------------------------------------
    // 7. COVERAGE, EXEMPTIONS (SEC. 41 & 26(6)), SEC. 2(k) APPRENTICE & SEC. 29
    // -------------------------------------------------------------------------

    @Test
    fun coverageExemptionsApprenticeAndSection29Disqualifications() {
        val sec41Exempt = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                basicPayMonthly = BigDecimal("12000"),
                exemptionCategory = EstablishmentExemptionCategory.NON_PROFIT_EDUCATIONAL_HOSPITAL
            )
        )
        assertEquals(BonusEligibilityStatus.INELIGIBLE, sec41Exempt.eligibilityStatus)
        assertEquals(BonusReasonCode.ESTABLISHMENT_EXEMPT_SEC41, sec41Exempt.reasonCode)

        val below20 = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                basicPayMonthly = BigDecimal("12000"),
                coverageStatus = EstablishmentCoverageStatus.BELOW_20_EMPLOYEES
            )
        )
        assertEquals(BonusEligibilityStatus.INELIGIBLE, below20.eligibilityStatus)
        assertEquals(BonusReasonCode.ESTABLISHMENT_BELOW_20_EMPLOYEES, below20.reasonCode)

        val apprenticeExcluded = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                basicPayMonthly = BigDecimal("12000"),
                workerCategory = BonusWorkerCategory.APPRENTICE_UNDER_1961_ACT
            )
        )
        assertEquals(BonusEligibilityStatus.INELIGIBLE, apprenticeExcluded.eligibilityStatus)
        assertEquals(BonusReasonCode.APPRENTICE_1961_ACT_EXCLUDED, apprenticeExcluded.reasonCode)

        // Regular/Probationer/Wage-Trainee is covered
        val probationerCovered = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                basicPayMonthly = BigDecimal("12000"),
                centralMinWageMonthly = BigDecimal("10000"),
                workerCategory = BonusWorkerCategory.REGULAR_OR_CONTRACT_EMPLOYEE
            )
        )
        assertEquals(BonusEligibilityStatus.ELIGIBLE, probationerCovered.eligibilityStatus)

        val newFirmNoProfit = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                basicPayMonthly = BigDecimal("12000"),
                newEstablishmentStatus = NewEstablishmentProfitStatus.FIRST_5_YEARS_NO_PROFIT
            )
        )
        assertEquals(BonusEligibilityStatus.INELIGIBLE, newFirmNoProfit.eligibilityStatus)
        assertEquals(BonusReasonCode.NEW_ESTABLISHMENT_NO_PROFIT_SEC26_6, newFirmNoProfit.reasonCode)

        val disqualified = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                basicPayMonthly = BigDecimal("12000"),
                disqualificationReason = Section29DisqualificationReason.DISMISSED_FOR_FRAUD
            )
        )
        assertEquals(BonusEligibilityStatus.INELIGIBLE, disqualified.eligibilityStatus)
        assertEquals(BonusReasonCode.DISQUALIFIED_SECTION_29, disqualified.reasonCode)
    }

    // -------------------------------------------------------------------------
    // 8. MODE B — ALL THREE COMPANY BONUS STRUCTURES & ANTI-DOUBLE COUNTING
    // -------------------------------------------------------------------------

    @Test
    fun companyBonus_allThreeModes_noDoubleCountingAndMissingCtcGuard() {
        // Basic 50,000, Bonus% 12%, Fixed Bonus 40,000, Multiplier 1.10, Eligible Months 9 (0.75 factor), CTC 12,00,000
        val pctOnly = BonusDomainCalculator.calculateCompanyBonus(
            CompanyBonusInputs(
                structure = CompanyBonusStructure.PERCENTAGE_ONLY,
                monthlyBasic = BigDecimal("50000"),
                bonusPercent = BigDecimal("12"),
                annualFixedBonus = BigDecimal("40000"), // must be ignored in PERCENTAGE_ONLY
                performanceMultiplier = BigDecimal("1.10"),
                eligibleMonths = 9,
                optionalAnnualFixedCtcExclBonus = BigDecimal("1200000")
            )
        )
        // 6,00,000 * 0.75 * 12% * 1.10 = 59,400.00
        assertEquals(0, BigDecimal.ZERO.compareTo(pctOnly.fixedBonusComponent))
        assertEquals(0, BigDecimal("59400.00").compareTo(pctOnly.estimatedTotalBonus))
        assertEquals(0, BigDecimal("4950.00").compareTo(pctOnly.monthlyEquivalentAnnualized))
        assertEquals(0, BigDecimal("1259400.00").compareTo(pctOnly.totalAnnualCompensation!!))

        val fixedOnly = BonusDomainCalculator.calculateCompanyBonus(
            CompanyBonusInputs(
                structure = CompanyBonusStructure.FIXED_ONLY,
                monthlyBasic = BigDecimal("50000"),
                bonusPercent = BigDecimal("12"), // must be ignored in FIXED_ONLY
                annualFixedBonus = BigDecimal("40000"),
                performanceMultiplier = BigDecimal("1.10"),
                eligibleMonths = 9,
                applyMultiplierToFixedBonus = false,
                optionalAnnualFixedCtcExclBonus = BigDecimal("1200000")
            )
        )
        // 40,000 * 0.75 = 30,000.00
        assertEquals(0, BigDecimal("30000.00").compareTo(fixedOnly.estimatedTotalBonus))
        assertEquals(0, BigDecimal.ZERO.compareTo(fixedOnly.variableBonusComponent))
        assertEquals(0, BigDecimal("2500.00").compareTo(fixedOnly.monthlyEquivalentAnnualized))
        assertEquals(0, BigDecimal("1230000.00").compareTo(fixedOnly.totalAnnualCompensation!!))

        val fixedPlusVar = BonusDomainCalculator.calculateCompanyBonus(
            CompanyBonusInputs(
                structure = CompanyBonusStructure.FIXED_PLUS_VARIABLE,
                monthlyBasic = BigDecimal("50000"),
                bonusPercent = BigDecimal("12"),
                annualFixedBonus = BigDecimal("40000"),
                performanceMultiplier = BigDecimal("1.10"),
                eligibleMonths = 9,
                optionalAnnualFixedCtcExclBonus = null // Missing full Fixed CTC -> null Total Annual Comp
            )
        )
        // 30,000 + 59,400 = 89,400.00
        assertEquals(0, BigDecimal("89400.00").compareTo(fixedPlusVar.estimatedTotalBonus))
        assertEquals(0, BigDecimal("7450.00").compareTo(fixedPlusVar.monthlyEquivalentAnnualized))
        assertNull(fixedPlusVar.totalAnnualCompensation)
        assertFalse(fixedPlusVar.hasVerifiedFullCtc)
    }
}
