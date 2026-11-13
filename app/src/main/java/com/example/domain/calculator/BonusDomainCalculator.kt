package com.example.domain.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Domain calculation engine for NexzyMoney Bonus Calculator (#42).
 *
 * Implements:
 * - Mode A: Statutory Bonus Estimator (India) under Code on Wages, 2019 (Chapter IV, Secs. 26–41),
 *   S.O. 4710(E) & S.O. 4711(E) (notified 25 Aug 2026, retrospective effect 21 Nov 2025), and
 *   Payment of Bonus Act, 1965 for pre-commencement accounting years.
 * - Mode B: Company / Performance Bonus Estimator across Percentage-Only, Fixed-Only, and
 *   Fixed + Variable structures with anti-double-counting guards.
 */

enum class BonusCalculatorMode {
    STATUTORY_INDIA,
    COMPANY_PERFORMANCE
}

enum class BonusAccountingYear(
    val displayLabel: String,
    val regimeSummary: String,
    val sourceCitation: String,
    val effectiveDateNote: String
) {
    FY_2026_27(
        displayLabel = "FY 2026–27",
        regimeSummary = "Code on Wages, 2019 (Chapter IV)",
        sourceCitation = "Code on Wages, 2019 (Secs. 2(y), 2(k), 26–41); Gazette S.O. 4710(E) & S.O. 4711(E) (25 Aug 2026)",
        effectiveDateNote = "Effective from 21 November 2025"
    ),
    FY_2027_28(
        displayLabel = "FY 2027–28",
        regimeSummary = "Code on Wages, 2019 (Chapter IV)",
        sourceCitation = "Code on Wages, 2019 (Secs. 2(y), 2(k), 26–41); Gazette S.O. 4710(E) & S.O. 4711(E) (25 Aug 2026)",
        effectiveDateNote = "Effective from 21 November 2025"
    ),
    FY_2025_26_TRANSITION(
        displayLabel = "FY 2025–26 (Transition)",
        regimeSummary = "Dual-Regime Transition Year (Apr–Nov 2025: 1965 Act | 21 Nov 2025–Mar 2026: Code on Wages)",
        sourceCitation = "Payment of Bonus Act, 1965 (repealed Sec. 69 on 21 Nov 2025) & Code on Wages, 2019 + S.O. 4710(E)/4711(E)",
        effectiveDateNote = "Code on Wages effective 21 November 2025; no statutory single-year apportionment verified"
    ),
    FY_2024_25_OR_EARLIER(
        displayLabel = "FY 2024–25 & Earlier",
        regimeSummary = "Payment of Bonus Act, 1965",
        sourceCitation = "Payment of Bonus Act, 1965 (Secs. 2(21), 8, 10–14, 32)",
        effectiveDateNote = "Pre-Code on Wages regime (prior to 21 November 2025 repeal)"
    )
}

enum class BonusWageInputMode {
    COMPONENT_BREAKDOWN,
    DIRECT_MONTHLY_WAGE
}

enum class CentralMinWageSelection {
    NOT_REQUIRED_WAGES_UP_TO_7000,
    USER_ENTERED,
    UNKNOWN
}

enum class EstablishmentCoverageStatus {
    COVERED_20_OR_MORE,
    BELOW_20_EMPLOYEES,
    UNKNOWN
}

enum class EstablishmentExemptionCategory(val label: String, val provision: String) {
    NONE("Standard Covered Establishment", "Code on Wages Sec. 41(2) — Non-exempt"),
    GOVT_OR_LOCAL_AUTHORITY("Central / State Govt or Local Authority", "Section 41(1)(c)/(d)"),
    PUBLIC_FINANCIAL_OR_INSURANCE("LIC, RBI, Public Sector Bank / FI (Statutory Corp.)", "Section 41(1)(a)/(b)/(e)"),
    NON_PROFIT_EDUCATIONAL_HOSPITAL("Universities, Educational, Hospital, Red Cross / Non-Profit", "Section 41(1)(f)"),
    SEAMEN_DOCK_INLAND_WATER("Merchant Shipping Seamen / Inland Water / Dock Workers", "Section 41(1)(g)/(h)"),
    GOVT_NOTIFIED_EXEMPT("Establishment Exempted by Appropriate Government", "Section 41(3)")
}

enum class NewEstablishmentProfitStatus(val label: String) {
    ESTABLISHED_OVER_5_YEARS("Established > 5 Years (Minimum Bonus Applies Even Without Profit)"),
    FIRST_5_YEARS_PROFITABLE("First 5 Accounting Years — Derives Profit (Sec. 26(6))"),
    FIRST_5_YEARS_NO_PROFIT("First 5 Accounting Years — No Profit Derived (Sec. 26(6) Exempt)"),
    FIRST_5_YEARS_PROFIT_UNKNOWN("First 5 Accounting Years — Profitability Unknown")
}

enum class BonusWorkerCategory(val label: String) {
    REGULAR_OR_CONTRACT_EMPLOYEE("Employee (Regular / Contractual / Probationer / Wage Trainee)"),
    APPRENTICE_UNDER_1961_ACT("Apprentice Engaged Under Apprentices Act, 1961"),
    WORKER_STATUS_UNCLEAR("Apprenticeship / Engagement Classification Unclear")
}

enum class Section29DisqualificationReason(val label: String, val provision: String) {
    NONE("No Disqualification Ground", "Eligible if conditions met"),
    DISMISSED_FOR_FRAUD("Dismissed for Fraud", "Section 29(a)"),
    DISMISSED_FOR_RIOTOUS_VIOLENCE("Dismissed for Riotous / Violent Behaviour on Premises", "Section 29(b)"),
    DISMISSED_FOR_THEFT_SABOTAGE("Dismissed for Theft, Misappropriation or Sabotage", "Section 29(c)"),
    DISMISSED_FOR_SEXUAL_HARASSMENT("Dismissed After Conviction for Sexual Harassment", "Section 29(d)")
}

enum class BonusEligibilityStatus {
    ELIGIBLE,
    INELIGIBLE,
    INDETERMINATE
}

enum class BonusReasonCode {
    ELIGIBLE_CONFIRMED,
    TRANSITION_YEAR_LIMITATION_FY2025_26,
    WAGES_EXCEED_21000_CEILING,
    BELOW_30_DAY_SERVICE_THRESHOLD,
    THIRTY_DAY_GATE_DEPENDS_ON_SEC28_SCOPE,
    ESTABLISHMENT_EXEMPT_SEC41,
    ESTABLISHMENT_BELOW_20_EMPLOYEES,
    ESTABLISHMENT_HEADCOUNT_UNKNOWN,
    NEW_ESTABLISHMENT_NO_PROFIT_SEC26_6,
    NEW_ESTABLISHMENT_PROFIT_UNKNOWN,
    APPRENTICE_1961_ACT_EXCLUDED,
    WORKER_CATEGORY_UNCLEAR,
    DISQUALIFIED_SECTION_29,
    ALL_IN_KIND_WAGES_REQUIRES_LEGAL_REVIEW,
    UNKNOWN_CENTRAL_MIN_WAGE,
    ESTABLISHMENT_WORKING_DAYS_REQUIRED,
    REQUIRES_VERIFIED_MONTHLY_CAPPED_PAYROLL,
    REQUIRES_VERIFIED_EARNED_WAGES,
    INVALID_INPUTS
}

data class StatutoryBonusInputs(
    val accountingYear: BonusAccountingYear = BonusAccountingYear.FY_2026_27,
    val wageInputMode: BonusWageInputMode = BonusWageInputMode.COMPONENT_BREAKDOWN,
    // Component breakdown inputs (Monthly)
    val basicPayMonthly: BigDecimal = BigDecimal("12000"),
    val dearnessAllowanceMonthly: BigDecimal = BigDecimal.ZERO,
    val retainingAllowanceMonthly: BigDecimal = BigDecimal.ZERO,
    val nonExcludedAllowancesMonthly: BigDecimal = BigDecimal.ZERO,
    val excludedAllowancesAtoIMonthly: BigDecimal = BigDecimal.ZERO,
    val terminationBenefitsJtoKMonthly: BigDecimal = BigDecimal.ZERO,
    val remunerationInKindMonthly: BigDecimal = BigDecimal.ZERO,
    // Direct wage mode input (Monthly)
    val directMonthlyStatutoryWage: BigDecimal = BigDecimal("15000"),
    // Central Government minimum wage ceiling (S.O. 4710(E))
    val centralMinWageSelection: CentralMinWageSelection = CentralMinWageSelection.USER_ENTERED,
    val centralMinWageMonthly: BigDecimal = BigDecimal("10000"),
    // Working days & partial-year inputs (NO default 305/365 denominator)
    val workedAllWorkingDays: Boolean = true,
    val actualDaysWorked: Int = 30,
    val paidLeaveDays: Int = 0,
    val paidMaternityLeaveDays: Int = 0,
    val layOffDays: Int = 0,
    val tempDisablementDays: Int = 0,
    val unpaidAbsenceDays: Int = 0,
    val establishmentTotalWorkingDays: Int? = null,
    // Strict partial-year payroll / Active_Service_Months inputs
    val activeServiceMonths: Int? = null,
    val hasPartialJoiningOrExitMonth: Boolean = false,
    val hasNonCalendarPayrollPeriod: Boolean = false,
    val actualAnnualStatutoryWagesEarned: BigDecimal? = null,
    val verifiedPayrollSec26_2CappedWages: BigDecimal? = null,
    // Selected bonus rate (8.33% to 20% statutory ceiling)
    val selectedBonusRatePercent: BigDecimal = BigDecimal("8.33"),
    // Coverage, worker & disqualification flags
    val coverageStatus: EstablishmentCoverageStatus = EstablishmentCoverageStatus.COVERED_20_OR_MORE,
    val exemptionCategory: EstablishmentExemptionCategory = EstablishmentExemptionCategory.NONE,
    val newEstablishmentStatus: NewEstablishmentProfitStatus = NewEstablishmentProfitStatus.ESTABLISHED_OVER_5_YEARS,
    val workerCategory: BonusWorkerCategory = BonusWorkerCategory.REGULAR_OR_CONTRACT_EMPLOYEE,
    val disqualificationReason: Section29DisqualificationReason = Section29DisqualificationReason.NONE,
    // Optional provisional illustration toggle for FY 2025-26 transition year
    val showProvisionalTransitionIllustration: Boolean = false
)

data class Section2yWageBreakdown(
    val coreWagesMonthly: BigDecimal,
    val nonExcludedAllowancesMonthly: BigDecimal,
    val excludedAllowancesAtoIMonthly: BigDecimal,
    val terminationBenefitsJtoKExcluded: BigDecimal,
    val allCashRemunerationMonthly: BigDecimal,
    val exclusionLimit50PctMonthly: BigDecimal,
    val excessAddBackMonthly: BigDecimal,
    val cashStatutoryWagesMonthly: BigDecimal,
    val rawInKindMonthly: BigDecimal,
    val deemedInKindWagesMonthly: BigDecimal,
    val disregardedInKindExcessMonthly: BigDecimal,
    val totalMonthlyStatutoryWagesExact: BigDecimal,
    val inKindInterpretationNote: String
)

data class StatutoryBonusResult(
    val eligibilityStatus: BonusEligibilityStatus,
    val reasonCode: BonusReasonCode,
    val statusHeadline: String,
    val statusExplanation: String,
    val accountingYear: BonusAccountingYear,
    val wageBreakdown: Section2yWageBreakdown,
    val effectiveCalculationCeilingExact: BigDecimal?,
    val monthlyCappedWageExact: BigDecimal?,
    val effectiveWorkingDaysSec27: Int,
    val annualEligibleWagesCappedExact: BigDecimal?,
    // Confirmed outputs (null whenever INELIGIBLE or INDETERMINATE)
    val confirmedMinimumBonus: BigDecimal?,
    val confirmedReducedFlatFloorSec27: BigDecimal?,
    val confirmedSelectedRateIllustration: BigDecimal?,
    val confirmedStatutoryMax20PctIllustration: BigDecimal?,
    // Separate verified or provisional diagnostic outputs when INDETERMINATE
    val verifiedSec27ReducedFloorOnly: BigDecimal? = null,
    val provisionalIllustrationLabel: String? = null,
    val provisionalMinimumBonusFloor: BigDecimal? = null,
    val provisionalMax20PctFloor: BigDecimal? = null,
    val conditionalLegalReadings: List<String> = emptyList(),
    val auditNotes: List<String> = emptyList()
) {
    val isProvisionalOrIndeterminate: Boolean
        get() = eligibilityStatus == BonusEligibilityStatus.INDETERMINATE
}

enum class CompanyBonusStructure(val label: String) {
    PERCENTAGE_ONLY("Percentage of Basic (+ DA)"),
    FIXED_ONLY("Fixed Bonus Amount"),
    FIXED_PLUS_VARIABLE("Fixed + Variable Bonus")
}

data class CompanyBonusInputs(
    val structure: CompanyBonusStructure = CompanyBonusStructure.PERCENTAGE_ONLY,
    val monthlyBasic: BigDecimal = BigDecimal("50000"),
    val monthlyDa: BigDecimal = BigDecimal.ZERO,
    val bonusPercent: BigDecimal = BigDecimal("12"),
    val annualFixedBonus: BigDecimal = BigDecimal.ZERO,
    val performanceMultiplier: BigDecimal = BigDecimal.ONE,
    val eligibleMonths: Int = 12,
    val applyMultiplierToFixedBonus: Boolean = false,
    val optionalAnnualFixedCtcExclBonus: BigDecimal? = null
)

data class CompanyBonusResult(
    val annualBonusWageBase: BigDecimal,
    val proratedAnnualWageBase: BigDecimal,
    val fixedBonusComponent: BigDecimal,
    val variableBonusComponent: BigDecimal,
    val estimatedTotalBonus: BigDecimal,
    val monthlyEquivalentAnnualized: BigDecimal,
    val monthlyEquivalentPerServedMonth: BigDecimal,
    val totalAnnualCompensation: BigDecimal?,
    val basicPlusDaAndBonusSubtotal: BigDecimal,
    val hasVerifiedFullCtc: Boolean,
    val serviceFactorPercent: BigDecimal,
    val antiDoubleCountNote: String
)

object BonusDomainCalculator {

    val ELIGIBILITY_WAGE_CEILING: BigDecimal = BigDecimal("21000")
    val STATUTORY_BASE_CALCULATION_FLOOR: BigDecimal = BigDecimal("7000")
    val STATUTORY_ANNUAL_FLAT_FLOOR: BigDecimal = BigDecimal("100")
    val MIN_BONUS_PERCENT_DISPLAY: BigDecimal = BigDecimal("8.33")
    val MAX_BONUS_PERCENT: BigDecimal = BigDecimal("20")
    const val MIN_SERVICE_DAYS: Int = 30

    private val MC: MathContext = MathContext.DECIMAL128
    private val TWELVE: BigDecimal = BigDecimal("12")
    private val HUNDRED: BigDecimal = BigDecimal("100")
    private val FIFTY_PERCENT: BigDecimal = BigDecimal("0.50")
    private val THREE: BigDecimal = BigDecimal("3")
    private val SEVENTEEN: BigDecimal = BigDecimal("17")

    const val IN_KIND_STATUTORY_LIMITATION_NOTE: String =
        "Section 2(y) Explanation deems remuneration in kind not exceeding 15% of 'total wages payable' as wages. " +
            "This calculator computes cap = (3/17) × Cash Statutory Wages so deemed in-kind never exceeds 15% of final statutory wages " +
            "(avoiding circularity and >15% drift). Note: Neither the Code on Wages, 2019 nor notified Central Rules have " +
            "authoritatively settled whether 'total wages payable' refers to final statutory wages, pre-cap gross remuneration, or cash wages alone."

    fun calculateStatutoryBonus(inputs: StatutoryBonusInputs): StatutoryBonusResult {
        val auditNotes = mutableListOf<String>()
        val isLegacy1965Act = inputs.accountingYear == BonusAccountingYear.FY_2024_25_OR_EARLIER

        // 0. Validate non-negative monetary & day inputs
        val monetaryError = validateMonetaryInputs(inputs)
        if (monetaryError != null) {
            return buildInvalidResult(inputs, monetaryError)
        }

        // 1. Derive Section 2(y) (or Legacy Sec. 2(21)) Monthly Statutory Wages at full DECIMAL128 precision
        val wageResult = computeMonthlyStatutoryWages(inputs, isLegacy1965Act)
        val wageBreakdown = wageResult.breakdown
        auditNotes.add(wageBreakdown.inKindInterpretationNote)
        if (wageResult.allInKindZeroCash) {
            return StatutoryBonusResult(
                eligibilityStatus = BonusEligibilityStatus.INDETERMINATE,
                reasonCode = BonusReasonCode.ALL_IN_KIND_WAGES_REQUIRES_LEGAL_REVIEW,
                statusHeadline = "Indeterminate — All-In-Kind Compensation",
                statusExplanation = "Cash statutory wages are ₹0 while remuneration in kind is > ₹0. Under the 3/17 final-wages interpretation, 15% of final wages cannot be resolved above ₹0 without verifying statutory minimum cash-wage compliance.",
                accountingYear = inputs.accountingYear,
                wageBreakdown = wageBreakdown,
                effectiveCalculationCeilingExact = null,
                monthlyCappedWageExact = null,
                effectiveWorkingDaysSec27 = inputs.actualDaysWorked,
                annualEligibleWagesCappedExact = null,
                confirmedMinimumBonus = null,
                confirmedReducedFlatFloorSec27 = null,
                confirmedSelectedRateIllustration = null,
                confirmedStatutoryMax20PctIllustration = null,
                auditNotes = auditNotes
            )
        }

        val monthlyWageExact = wageBreakdown.totalMonthlyStatutoryWagesExact

        // 2. FY 2025-26 Transition Year Gate (Retained as default Indeterminate)
        if (inputs.accountingYear == BonusAccountingYear.FY_2025_26_TRANSITION) {
            auditNotes.add("FY 2025–26 straddles Payment of Bonus Act, 1965 (1 Apr – 20 Nov 2025) and Code on Wages, 2019 + S.O. 4710(E)/4711(E) (21 Nov 2025 – 31 Mar 2026).")
            auditNotes.add("Sec. 2(21) Basic+DA vs Sec. 2(y) 50% allowance add-back and Appropriate Govt vs Central Govt minimum wage rules differ mid-year.")

            var provisionalMin: BigDecimal? = null
            var provisionalMax: BigDecimal? = null
            var provisionalLabel: String? = null
            if (inputs.showProvisionalTransitionIllustration) {
                val illustrativeInputs = inputs.copy(
                    accountingYear = BonusAccountingYear.FY_2026_27,
                    showProvisionalTransitionIllustration = false
                )
                val illustrative = calculateCodeOrLegacyInternal(illustrativeInputs, isLegacy1965Act = false)
                provisionalMin = illustrative.confirmedMinimumBonus ?: illustrative.provisionalMinimumBonusFloor
                provisionalMax = illustrative.confirmedStatutoryMax20PctIllustration ?: illustrative.provisionalMax20PctFloor
                provisionalLabel = "Provisional Code on Wages Illustration Only — NOT Confirmed Statutory Liability for FY 2025–26"
            }

            return StatutoryBonusResult(
                eligibilityStatus = BonusEligibilityStatus.INDETERMINATE,
                reasonCode = BonusReasonCode.TRANSITION_YEAR_LIMITATION_FY2025_26,
                statusHeadline = "Transition Year (FY 2025–26) — Verification Required",
                statusExplanation = "Code on Wages, 2019 & S.O. 4710(E)/4711(E) took effect on 21 November 2025, repealing the Payment of Bonus Act, 1965 mid-year. A single full-year statutory liability cannot be confirmed without verified split-period payroll reconciliation.",
                accountingYear = inputs.accountingYear,
                wageBreakdown = wageBreakdown,
                effectiveCalculationCeilingExact = null,
                monthlyCappedWageExact = null,
                effectiveWorkingDaysSec27 = inputs.actualDaysWorked,
                annualEligibleWagesCappedExact = null,
                confirmedMinimumBonus = null,
                confirmedReducedFlatFloorSec27 = null,
                confirmedSelectedRateIllustration = null,
                confirmedStatutoryMax20PctIllustration = null,
                provisionalIllustrationLabel = provisionalLabel,
                provisionalMinimumBonusFloor = provisionalMin,
                provisionalMax20PctFloor = provisionalMax,
                auditNotes = auditNotes
            )
        }

        return calculateCodeOrLegacyInternal(inputs, isLegacy1965Act)
    }

    private fun calculateCodeOrLegacyInternal(
        inputs: StatutoryBonusInputs,
        isLegacy1965Act: Boolean
    ): StatutoryBonusResult {
        val auditNotes = mutableListOf<String>()
        val wageResult = computeMonthlyStatutoryWages(inputs, isLegacy1965Act)
        val wageBreakdown = wageResult.breakdown
        val monthlyWageExact = wageBreakdown.totalMonthlyStatutoryWagesExact
        auditNotes.add(wageBreakdown.inKindInterpretationNote)

        // Effective working days (Sec. 28 / Legacy Sec. 14)
        val rawSec28Total = inputs.actualDaysWorked +
            inputs.paidLeaveDays +
            inputs.paidMaternityLeaveDays +
            inputs.layOffDays +
            inputs.tempDisablementDays

        val effectiveDaysSec27 = if (!inputs.workedAllWorkingDays && inputs.establishmentTotalWorkingDays != null && inputs.establishmentTotalWorkingDays > 0) {
            minOf(rawSec28Total, inputs.establishmentTotalWorkingDays)
        } else {
            rawSec28Total
        }

        // Check Section 41 Exemptions & Establishment Headcount
        if (inputs.exemptionCategory != EstablishmentExemptionCategory.NONE) {
            return ineligibleResult(
                inputs, wageBreakdown, effectiveDaysSec27,
                BonusReasonCode.ESTABLISHMENT_EXEMPT_SEC41,
                "Exempt Establishment (${inputs.exemptionCategory.provision})",
                "${inputs.exemptionCategory.label} is excluded under ${inputs.exemptionCategory.provision}. Statutory bonus under Chapter IV does not apply.",
                auditNotes
            )
        }

        when (inputs.coverageStatus) {
            EstablishmentCoverageStatus.BELOW_20_EMPLOYEES -> return ineligibleResult(
                inputs, wageBreakdown, effectiveDaysSec27,
                BonusReasonCode.ESTABLISHMENT_BELOW_20_EMPLOYEES,
                "Establishment Below 20 Employees",
                "Chapter IV applies to establishments employing 20 or more persons on any day during the accounting year (Section 41(2)).",
                auditNotes
            )
            EstablishmentCoverageStatus.UNKNOWN -> return indeterminateResult(
                inputs, wageBreakdown, effectiveDaysSec27,
                BonusReasonCode.ESTABLISHMENT_HEADCOUNT_UNKNOWN,
                "Indeterminate — Establishment Headcount Unknown",
                "Verify whether the establishment employed 20 or more persons on any day in the accounting year under Section 41(2).",
                auditNotes = auditNotes
            )
            EstablishmentCoverageStatus.COVERED_20_OR_MORE -> Unit
        }

        // Check Section 26(6) New Establishment Infancy Rule
        when (inputs.newEstablishmentStatus) {
            NewEstablishmentProfitStatus.FIRST_5_YEARS_NO_PROFIT -> return ineligibleResult(
                inputs, wageBreakdown, effectiveDaysSec27,
                BonusReasonCode.NEW_ESTABLISHMENT_NO_PROFIT_SEC26_6,
                "Exempt — New Establishment Without Profit (Sec. 26(6))",
                "In the first 5 accounting years following initial sale/service, bonus is payable only for accounting years in which the employer derives profit (Section 26(6)).",
                auditNotes
            )
            NewEstablishmentProfitStatus.FIRST_5_YEARS_PROFIT_UNKNOWN -> return indeterminateResult(
                inputs, wageBreakdown, effectiveDaysSec27,
                BonusReasonCode.NEW_ESTABLISHMENT_PROFIT_UNKNOWN,
                "Indeterminate — New Establishment Profitability Unknown",
                "For establishments within their first 5 accounting years, bonus liability depends on whether profit is derived under Section 26(6).",
                auditNotes = auditNotes
            )
            NewEstablishmentProfitStatus.FIRST_5_YEARS_PROFITABLE -> {
                auditNotes.add("Sec. 26(6): Employer derives profit within initial 5 years; statutory bonus applies per Section 26(1)–(3).")
            }
            NewEstablishmentProfitStatus.ESTABLISHED_OVER_5_YEARS -> Unit
        }

        // Check Section 2(k) Worker Category (Apprenticeship vs Employee)
        when (inputs.workerCategory) {
            BonusWorkerCategory.APPRENTICE_UNDER_1961_ACT -> return ineligibleResult(
                inputs, wageBreakdown, effectiveDaysSec27,
                BonusReasonCode.APPRENTICE_1961_ACT_EXCLUDED,
                "Excluded — Apprentice Under Apprentices Act, 1961",
                "Section 2(k) expressly excludes apprentices engaged under the Apprentices Act, 1961. (Probationers and wage-paid non-1961 trainees are NOT excluded.)",
                auditNotes
            )
            BonusWorkerCategory.WORKER_STATUS_UNCLEAR -> return indeterminateResult(
                inputs, wageBreakdown, effectiveDaysSec27,
                BonusReasonCode.WORKER_CATEGORY_UNCLEAR,
                "Indeterminate — Engagement Classification Unclear",
                "Confirm whether the individual is an apprentice registered under the Apprentices Act, 1961 (excluded under Sec. 2(k)) or a regular/probation/trainee employee.",
                auditNotes = auditNotes
            )
            BonusWorkerCategory.REGULAR_OR_CONTRACT_EMPLOYEE -> Unit
        }

        // Check Section 29 Disqualification Grounds
        if (inputs.disqualificationReason != Section29DisqualificationReason.NONE) {
            return ineligibleResult(
                inputs, wageBreakdown, effectiveDaysSec27,
                BonusReasonCode.DISQUALIFIED_SECTION_29,
                "Disqualified (${inputs.disqualificationReason.provision})",
                "Employee is disqualified from receiving bonus due to dismissal for: ${inputs.disqualificationReason.label} (${inputs.disqualificationReason.provision}).",
                auditNotes
            )
        }

        // Check Unrounded ₹21,000 Eligibility Ceiling (S.O. 4711(E))
        if (monthlyWageExact.compareTo(ELIGIBILITY_WAGE_CEILING) > 0) {
            return ineligibleResult(
                inputs, wageBreakdown, effectiveDaysSec27,
                BonusReasonCode.WAGES_EXCEED_21000_CEILING,
                "Ineligible — Monthly Statutory Wages Exceed ₹21,000",
                "Unrounded monthly statutory wages exceed the ₹21,000 eligibility ceiling notified under Section 26(1) (S.O. 4711(E)). Consider Company / Performance Bonus mode instead.",
                auditNotes
            )
        }

        // Validate partial-year day counts if workedAllWorkingDays == false
        if (!inputs.workedAllWorkingDays) {
            val totalEstDays = inputs.establishmentTotalWorkingDays
            if (totalEstDays == null || totalEstDays <= 0) {
                return indeterminateResult(
                    inputs, wageBreakdown, effectiveDaysSec27,
                    BonusReasonCode.ESTABLISHMENT_WORKING_DAYS_REQUIRED,
                    "Indeterminate — Establishment Working Days Required",
                    "No 305/365 default is assumed. Provide actual establishment total working days for the accounting year to evaluate Section 27.",
                    auditNotes = auditNotes
                )
            }
            if (rawSec28Total > totalEstDays || inputs.actualDaysWorked + inputs.unpaidAbsenceDays > totalEstDays) {
                return buildInvalidResult(inputs, "Total days worked/absent cannot exceed establishment working days ($totalEstDays).")
            }
            if (inputs.actualDaysWorked < MIN_SERVICE_DAYS) {
                if (effectiveDaysSec27 < MIN_SERVICE_DAYS) {
                    return ineligibleResult(
                        inputs, wageBreakdown, effectiveDaysSec27,
                        BonusReasonCode.BELOW_30_DAY_SERVICE_THRESHOLD,
                        "Ineligible — Less Than 30 Days Work",
                        "Section 26(1) requires at least 30 days of work in the accounting year (actual: ${inputs.actualDaysWorked}, effective with Sec. 28: $effectiveDaysSec27).",
                        auditNotes
                    )
                } else {
                    return indeterminateResult(
                        inputs, wageBreakdown, effectiveDaysSec27,
                        BonusReasonCode.THIRTY_DAY_GATE_DEPENDS_ON_SEC28_SCOPE,
                        "Indeterminate — 30-Day Gate vs Section 28 Deemed Days",
                        "Actual days worked (${inputs.actualDaysWorked}) < 30, while actual + Section 28 deemed days ($effectiveDaysSec27) >= 30. Section 28 opens 'For the purposes of section 27', creating a documented legal split on initial eligibility.",
                        conditionalReadings = listOf(
                            "Strict Sec. 26(1) / Sec. 28 Textual Reading: Ineligible — actual work (${inputs.actualDaysWorked} days) is under 30 and Sec. 28 applies on its face only to Sec. 27.",
                            "Liberal Welfare Reading (Legacy Sec. 8 r/w Sec. 14 Parallel): Conditionally eligible only if employer policy or adjudication counts Sec. 28 paid/protected days toward the 30-day gate."
                        ),
                        auditNotes = auditNotes
                    )
                }
            }
        } else if (inputs.actualDaysWorked < MIN_SERVICE_DAYS) {
            // Rare case: establishment operated fewer than 30 days in accounting year
            if (effectiveDaysSec27 < MIN_SERVICE_DAYS) {
                return ineligibleResult(
                    inputs, wageBreakdown, effectiveDaysSec27,
                    BonusReasonCode.BELOW_30_DAY_SERVICE_THRESHOLD,
                    "Ineligible — Less Than 30 Days Work",
                    "Section 26(1) requires at least 30 days of work in the accounting year.",
                    auditNotes
                )
            }
        }

        // Central Government Minimum Wage & Calculation Ceiling (S.O. 4710(E))
        if (monthlyWageExact > STATUTORY_BASE_CALCULATION_FLOOR &&
            inputs.centralMinWageSelection == CentralMinWageSelection.UNKNOWN
        ) {
            val totalEstDays = inputs.establishmentTotalWorkingDays
            val floorMonthly = STATUTORY_BASE_CALCULATION_FLOOR
            val provAnnual = if (inputs.workedAllWorkingDays) {
                floorMonthly.multiply(TWELVE)
            } else if (totalEstDays != null && totalEstDays > 0 &&
                inputs.unpaidAbsenceDays == 0 && inputs.layOffDays == 0 && inputs.tempDisablementDays == 0 &&
                !inputs.hasPartialJoiningOrExitMonth && !inputs.hasNonCalendarPayrollPeriod &&
                inputs.activeServiceMonths != null && inputs.activeServiceMonths in 1..12
            ) {
                floorMonthly.multiply(BigDecimal(inputs.activeServiceMonths))
            } else null

            val provMin = provAnnual?.let { computeMinBonusWithSec27(it, inputs, effectiveDaysSec27, totalEstDays).first }
            val provMax = provAnnual?.multiply(BigDecimal("0.20"))?.roundCurrency()

            return indeterminateResult(
                inputs, wageBreakdown, effectiveDaysSec27,
                BonusReasonCode.UNKNOWN_CENTRAL_MIN_WAGE,
                "Indeterminate — Central Govt Minimum Wage Unknown",
                "Under S.O. 4710(E), when monthly wages exceed ₹7,000, the calculation ceiling is max(₹7,000, Central Government minimum wage). A final statutory liability cannot be confirmed without entering the applicable minimum wage.",
                ceilingExact = null,
                cappedWageExact = null,
                provisionalLabel = if (provMin != null) "Provisional Lower-Bound Floor Only (at ₹7,000/mo Floor) — NOT Final Statutory Bonus" else null,
                provisionalMin = provMin,
                provisionalMax = provMax,
                auditNotes = auditNotes
            )
        }

        val calculationCeilingExact: BigDecimal = when {
            monthlyWageExact <= STATUTORY_BASE_CALCULATION_FLOOR -> monthlyWageExact
            inputs.centralMinWageSelection == CentralMinWageSelection.NOT_REQUIRED_WAGES_UP_TO_7000 ->
                STATUTORY_BASE_CALCULATION_FLOOR
            else -> STATUTORY_BASE_CALCULATION_FLOOR.max(inputs.centralMinWageMonthly)
        }

        val monthlyCappedWageExact: BigDecimal = monthlyWageExact.min(calculationCeilingExact)

        // Annual Eligible Wages Determination (Strict Sec. 26(2) & Active_Service_Months Validation)
        val annualResolution = resolveAnnualEligibleWages(
            inputs = inputs,
            monthlyWageExact = monthlyWageExact,
            calculationCeilingExact = calculationCeilingExact,
            monthlyCappedWageExact = monthlyCappedWageExact,
            effectiveDaysSec27 = effectiveDaysSec27,
            auditNotes = auditNotes
        )

        if (annualResolution.annualWagesCappedExact == null) {
            return indeterminateResult(
                inputs, wageBreakdown, effectiveDaysSec27,
                annualResolution.reasonCode!!,
                annualResolution.headline!!,
                annualResolution.explanation!!,
                ceilingExact = calculationCeilingExact,
                cappedWageExact = monthlyCappedWageExact,
                verifiedSec27FloorOnly = annualResolution.verifiedSec27ReducedFloor,
                auditNotes = auditNotes
            )
        }

        val annualWagesExact = annualResolution.annualWagesCappedExact
        val (minBonusRounded, reducedFloorRounded) = computeMinBonusWithSec27(
            annualWagesExact = annualWagesExact,
            inputs = inputs,
            effectiveDaysSec27 = effectiveDaysSec27,
            totalEstDays = inputs.establishmentTotalWorkingDays
        )

        val clampedRate = inputs.selectedBonusRatePercent
            .max(MIN_BONUS_PERCENT_DISPLAY)
            .min(MAX_BONUS_PERCENT)

        val rawSelectedRateAmount = annualWagesExact.multiply(clampedRate).divide(HUNDRED, MC)
        val minBonusUnrounded = computeMinBonusUnrounded(
            annualWagesExact = annualWagesExact,
            inputs = inputs,
            effectiveDaysSec27 = effectiveDaysSec27,
            totalEstDays = inputs.establishmentTotalWorkingDays
        )
        val selectedRateRounded = rawSelectedRateAmount.max(minBonusUnrounded).roundCurrency()
        val max20PctRounded = annualWagesExact.multiply(BigDecimal("0.20")).max(minBonusUnrounded).roundCurrency()

        return StatutoryBonusResult(
            eligibilityStatus = BonusEligibilityStatus.ELIGIBLE,
            reasonCode = BonusReasonCode.ELIGIBLE_CONFIRMED,
            statusHeadline = "Statutorily Eligible (${inputs.accountingYear.displayLabel})",
            statusExplanation = "All statutory eligibility conditions checked against ${inputs.accountingYear.sourceCitation} (${inputs.accountingYear.effectiveDateNote}). Note: 8⅓% (1/12) is mandatory; rates up to 20% are hypothetical upper-limit illustrations subject to employer allocable surplus (Secs. 31–36).",
            accountingYear = inputs.accountingYear,
            wageBreakdown = wageBreakdown,
            effectiveCalculationCeilingExact = calculationCeilingExact,
            monthlyCappedWageExact = monthlyCappedWageExact,
            effectiveWorkingDaysSec27 = effectiveDaysSec27,
            annualEligibleWagesCappedExact = annualWagesExact,
            confirmedMinimumBonus = minBonusRounded,
            confirmedReducedFlatFloorSec27 = reducedFloorRounded,
            confirmedSelectedRateIllustration = selectedRateRounded,
            confirmedStatutoryMax20PctIllustration = max20PctRounded,
            auditNotes = auditNotes
        )
    }

    private data class WageComputationInternal(
        val breakdown: Section2yWageBreakdown,
        val allInKindZeroCash: Boolean
    )

    private fun computeMonthlyStatutoryWages(
        inputs: StatutoryBonusInputs,
        isLegacy1965Act: Boolean
    ): WageComputationInternal {
        if (inputs.wageInputMode == BonusWageInputMode.DIRECT_MONTHLY_WAGE) {
            val direct = inputs.directMonthlyStatutoryWage
            val note = if (isLegacy1965Act) {
                "Direct monthly salary/wage entered under Payment of Bonus Act, 1965 Sec. 2(21) (Basic + DA)."
            } else {
                "Direct monthly statutory wages entered. Ensure Section 2(y) 50% allowance add-back and 15% in-kind limits have already been applied."
            }
            return WageComputationInternal(
                breakdown = Section2yWageBreakdown(
                    coreWagesMonthly = direct,
                    nonExcludedAllowancesMonthly = BigDecimal.ZERO,
                    excludedAllowancesAtoIMonthly = BigDecimal.ZERO,
                    terminationBenefitsJtoKExcluded = BigDecimal.ZERO,
                    allCashRemunerationMonthly = direct,
                    exclusionLimit50PctMonthly = direct.multiply(FIFTY_PERCENT),
                    excessAddBackMonthly = BigDecimal.ZERO,
                    cashStatutoryWagesMonthly = direct,
                    rawInKindMonthly = BigDecimal.ZERO,
                    deemedInKindWagesMonthly = BigDecimal.ZERO,
                    disregardedInKindExcessMonthly = BigDecimal.ZERO,
                    totalMonthlyStatutoryWagesExact = direct,
                    inKindInterpretationNote = note
                ),
                allInKindZeroCash = false
            )
        }

        val core = inputs.basicPayMonthly
            .add(inputs.dearnessAllowanceMonthly)
            .add(inputs.retainingAllowanceMonthly)

        if (isLegacy1965Act) {
            // Under Payment of Bonus Act, 1965 Sec. 2(21): Basic + DA (+ retaining allowance); no Sec. 2(y) 50% add-back
            return WageComputationInternal(
                breakdown = Section2yWageBreakdown(
                    coreWagesMonthly = core,
                    nonExcludedAllowancesMonthly = BigDecimal.ZERO,
                    excludedAllowancesAtoIMonthly = inputs.excludedAllowancesAtoIMonthly,
                    terminationBenefitsJtoKExcluded = inputs.terminationBenefitsJtoKMonthly,
                    allCashRemunerationMonthly = core,
                    exclusionLimit50PctMonthly = BigDecimal.ZERO,
                    excessAddBackMonthly = BigDecimal.ZERO,
                    cashStatutoryWagesMonthly = core,
                    rawInKindMonthly = inputs.remunerationInKindMonthly,
                    deemedInKindWagesMonthly = BigDecimal.ZERO,
                    disregardedInKindExcessMonthly = inputs.remunerationInKindMonthly,
                    totalMonthlyStatutoryWagesExact = core,
                    inKindInterpretationNote = "Payment of Bonus Act, 1965 Sec. 2(21) applies Basic + DA without the Code on Wages Sec. 2(y) 50% add-back or 15% in-kind formula."
                ),
                allInKindZeroCash = false
            )
        }

        val allCash = core
            .add(inputs.nonExcludedAllowancesMonthly)
            .add(inputs.excludedAllowancesAtoIMonthly)
        // Termination items (j) and (k) are excluded completely outside All_Cash_Remuneration

        val limit50Pct = allCash.multiply(FIFTY_PERCENT)
        val excessAddBack = inputs.excludedAllowancesAtoIMonthly.subtract(limit50Pct).max(BigDecimal.ZERO)
        val cashStatutory = core.add(inputs.nonExcludedAllowancesMonthly).add(excessAddBack)

        val rawInKind = inputs.remunerationInKindMonthly
        if (rawInKind > BigDecimal.ZERO && cashStatutory.compareTo(BigDecimal.ZERO) == 0) {
            return WageComputationInternal(
                breakdown = Section2yWageBreakdown(
                    coreWagesMonthly = core,
                    nonExcludedAllowancesMonthly = inputs.nonExcludedAllowancesMonthly,
                    excludedAllowancesAtoIMonthly = inputs.excludedAllowancesAtoIMonthly,
                    terminationBenefitsJtoKExcluded = inputs.terminationBenefitsJtoKMonthly,
                    allCashRemunerationMonthly = allCash,
                    exclusionLimit50PctMonthly = limit50Pct,
                    excessAddBackMonthly = excessAddBack,
                    cashStatutoryWagesMonthly = cashStatutory,
                    rawInKindMonthly = rawInKind,
                    deemedInKindWagesMonthly = BigDecimal.ZERO,
                    disregardedInKindExcessMonthly = rawInKind,
                    totalMonthlyStatutoryWagesExact = BigDecimal.ZERO,
                    inKindInterpretationNote = IN_KIND_STATUTORY_LIMITATION_NOTE
                ),
                allInKindZeroCash = true
            )
        }

        val maxInKindAllowedExact = if (rawInKind > BigDecimal.ZERO) {
            cashStatutory.multiply(THREE).divide(SEVENTEEN, MC)
        } else {
            BigDecimal.ZERO
        }
        val deemedInKindExact = rawInKind.min(maxInKindAllowedExact)
        val disregardedInKind = rawInKind.subtract(deemedInKindExact).max(BigDecimal.ZERO)
        val finalStatutoryWagesExact = cashStatutory.add(deemedInKindExact)

        return WageComputationInternal(
            breakdown = Section2yWageBreakdown(
                coreWagesMonthly = core,
                nonExcludedAllowancesMonthly = inputs.nonExcludedAllowancesMonthly,
                excludedAllowancesAtoIMonthly = inputs.excludedAllowancesAtoIMonthly,
                terminationBenefitsJtoKExcluded = inputs.terminationBenefitsJtoKMonthly,
                allCashRemunerationMonthly = allCash,
                exclusionLimit50PctMonthly = limit50Pct,
                excessAddBackMonthly = excessAddBack,
                cashStatutoryWagesMonthly = cashStatutory,
                rawInKindMonthly = rawInKind,
                deemedInKindWagesMonthly = deemedInKindExact,
                disregardedInKindExcessMonthly = disregardedInKind,
                totalMonthlyStatutoryWagesExact = finalStatutoryWagesExact,
                inKindInterpretationNote = IN_KIND_STATUTORY_LIMITATION_NOTE
            ),
            allInKindZeroCash = false
        )
    }

    private data class AnnualWageResolution(
        val annualWagesCappedExact: BigDecimal?,
        val reasonCode: BonusReasonCode? = null,
        val headline: String? = null,
        val explanation: String? = null,
        val verifiedSec27ReducedFloor: BigDecimal? = null
    )

    private fun resolveAnnualEligibleWages(
        inputs: StatutoryBonusInputs,
        monthlyWageExact: BigDecimal,
        calculationCeilingExact: BigDecimal,
        monthlyCappedWageExact: BigDecimal,
        effectiveDaysSec27: Int,
        auditNotes: MutableList<String>
    ): AnnualWageResolution {
        // Full-year working-days path
        if (inputs.workedAllWorkingDays) {
            val fullYearCap = monthlyCappedWageExact.multiply(TWELVE)
            val resolved = when {
                inputs.verifiedPayrollSec26_2CappedWages != null -> inputs.verifiedPayrollSec26_2CappedWages
                inputs.actualAnnualStatutoryWagesEarned != null ->
                    inputs.actualAnnualStatutoryWagesEarned.min(fullYearCap)
                else -> fullYearCap
            }
            return AnnualWageResolution(annualWagesCappedExact = resolved)
        }

        // Partial-year paths
        val totalEstDays = inputs.establishmentTotalWorkingDays!!
        val sec27FloorIfReduced = computeReducedFlatFloor(effectiveDaysSec27, totalEstDays).roundCurrency()
        val wageBelowOrEqualCeiling = monthlyWageExact.compareTo(calculationCeilingExact) <= 0

        if (wageBelowOrEqualCeiling) {
            // Section 26(2) never truncates in any month when monthly wage <= calculation ceiling
            val verifiedRaw = inputs.verifiedPayrollSec26_2CappedWages ?: inputs.actualAnnualStatutoryWagesEarned
            if (verifiedRaw != null) {
                auditNotes.add("Monthly statutory wages <= calculation ceiling; verified actual annual earned wages used directly without Sec. 26(2) clipping.")
                return AnnualWageResolution(annualWagesCappedExact = verifiedRaw)
            }

            // Shortcut allowed only for clean full calendar months with zero unpaid/layoff/disablement breaks
            val cleanShortcutEligible =
                inputs.activeServiceMonths != null &&
                    inputs.activeServiceMonths in 1..12 &&
                    !inputs.hasPartialJoiningOrExitMonth &&
                    !inputs.hasNonCalendarPayrollPeriod &&
                    inputs.unpaidAbsenceDays == 0 &&
                    inputs.layOffDays == 0 &&
                    inputs.tempDisablementDays == 0

            if (cleanShortcutEligible) {
                return AnnualWageResolution(
                    annualWagesCappedExact = monthlyWageExact.multiply(BigDecimal(inputs.activeServiceMonths!!))
                )
            }

            return AnnualWageResolution(
                annualWagesCappedExact = null,
                reasonCode = BonusReasonCode.REQUIRES_VERIFIED_EARNED_WAGES,
                headline = "Indeterminate — Verified Earned Wages Required",
                explanation = "Partial-year bonus under Section 26(1) depends on actual statutory wages earned. Without verified earned payroll (especially with unpaid absence, lay-off, temporary disablement, or partial calendar months), earned wages cannot be guessed from day counts.",
                verifiedSec27ReducedFloor = sec27FloorIfReduced
            )
        }

        // Here Monthly_Statutory_Wages > Calculation_Ceiling -> Section 26(2) ("per mensem") applies!
        if (inputs.verifiedPayrollSec26_2CappedWages != null) {
            auditNotes.add("Using payroll-verified month-wise Section 26(2) capped annual wages.")
            return AnnualWageResolution(annualWagesCappedExact = inputs.verifiedPayrollSec26_2CappedWages)
        }

        val noUnpaidOrProtectedBreaks =
            inputs.unpaidAbsenceDays == 0 &&
                inputs.layOffDays == 0 &&
                inputs.tempDisablementDays == 0

        val paidDaysCount = inputs.actualDaysWorked + inputs.paidLeaveDays + inputs.paidMaternityLeaveDays

        // Full-year paid coverage (e.g. worked + Sec. 28(b)/(d) paid leave/maternity == total establishment working days)
        if (noUnpaidOrProtectedBreaks && paidDaysCount == totalEstDays) {
            val fullYearCap = monthlyCappedWageExact.multiply(TWELVE)
            val resolved = if (inputs.actualAnnualStatutoryWagesEarned != null) {
                inputs.actualAnnualStatutoryWagesEarned.min(fullYearCap)
            } else {
                fullYearCap
            }
            auditNotes.add("All $totalEstDays working days covered by worked + paid leave/maternity days; full 12-month Section 26(2) ceiling applies.")
            return AnnualWageResolution(annualWagesCappedExact = resolved)
        }

        // Strict Active_Service_Months shortcut (whole calendar months, no partial months, no non-calendar payroll, no LOP/layoff/disablement)
        val strictMonthsShortcutValid =
            noUnpaidOrProtectedBreaks &&
                !inputs.hasPartialJoiningOrExitMonth &&
                !inputs.hasNonCalendarPayrollPeriod &&
                inputs.activeServiceMonths != null &&
                inputs.activeServiceMonths in 1..12

        if (strictMonthsShortcutValid) {
            val monthlyPerMensemCap = monthlyCappedWageExact.multiply(BigDecimal(inputs.activeServiceMonths!!))
            val resolved = if (inputs.actualAnnualStatutoryWagesEarned != null) {
                inputs.actualAnnualStatutoryWagesEarned.min(monthlyPerMensemCap)
            } else {
                monthlyPerMensemCap
            }
            auditNotes.add("Applied Section 26(2) 'per mensem' ceiling for ${inputs.activeServiceMonths} whole calendar months without unpaid absence, lay-off, or disablement.")
            return AnnualWageResolution(annualWagesCappedExact = resolved)
        }

        // Cannot establish a legally supported partial-year Section 26(2) ceiling without guessing!
        return AnnualWageResolution(
            annualWagesCappedExact = null,
            reasonCode = BonusReasonCode.REQUIRES_VERIFIED_MONTHLY_CAPPED_PAYROLL,
            headline = "Indeterminate — Month-Wise Capped Payroll Required",
            explanation = "Monthly statutory wages exceed the Section 26(2) 'per mensem' ceiling and the service period involves partial months, non-calendar payroll, unpaid absence, lay-off, temporary disablement, or missing Active_Service_Months. Supply verified month-wise Section 26(2)-capped payroll instead of converting a monthly ceiling by working days.",
            verifiedSec27ReducedFloor = sec27FloorIfReduced
        )
    }

    private fun computeMinBonusUnrounded(
        annualWagesExact: BigDecimal,
        inputs: StatutoryBonusInputs,
        effectiveDaysSec27: Int,
        totalEstDays: Int?
    ): BigDecimal {
        val exactOneTwelfth = annualWagesExact.divide(TWELVE, MC)
        if (inputs.workedAllWorkingDays) {
            return exactOneTwelfth.max(STATUTORY_ANNUAL_FLAT_FLOOR)
        }
        return if (exactOneTwelfth < STATUTORY_ANNUAL_FLAT_FLOOR && totalEstDays != null && totalEstDays > 0) {
            val reducedFloor = computeReducedFlatFloor(effectiveDaysSec27, totalEstDays)
            exactOneTwelfth.max(reducedFloor)
        } else {
            exactOneTwelfth
        }
    }

    private fun computeMinBonusWithSec27(
        annualWagesExact: BigDecimal,
        inputs: StatutoryBonusInputs,
        effectiveDaysSec27: Int,
        totalEstDays: Int?
    ): Pair<BigDecimal, BigDecimal?> {
        val exactOneTwelfth = annualWagesExact.divide(TWELVE, MC)
        if (inputs.workedAllWorkingDays) {
            return Pair(exactOneTwelfth.max(STATUTORY_ANNUAL_FLAT_FLOOR).roundCurrency(), null)
        }
        if (exactOneTwelfth < STATUTORY_ANNUAL_FLAT_FLOOR && totalEstDays != null && totalEstDays > 0) {
            val reducedFloor = computeReducedFlatFloor(effectiveDaysSec27, totalEstDays)
            return Pair(
                exactOneTwelfth.max(reducedFloor).roundCurrency(),
                reducedFloor.roundCurrency()
            )
        }
        return Pair(exactOneTwelfth.roundCurrency(), null)
    }

    private fun computeReducedFlatFloor(effectiveDaysSec27: Int, totalEstDays: Int): BigDecimal {
        return STATUTORY_ANNUAL_FLAT_FLOOR
            .multiply(BigDecimal(effectiveDaysSec27))
            .divide(BigDecimal(totalEstDays), MC)
    }

    fun calculateCompanyBonus(inputs: CompanyBonusInputs): CompanyBonusResult {
        val safeMonths = inputs.eligibleMonths.coerceIn(1, 12)
        val safeBasic = inputs.monthlyBasic.max(BigDecimal.ZERO)
        val safeDa = inputs.monthlyDa.max(BigDecimal.ZERO)
        val safePercent = inputs.bonusPercent.max(BigDecimal.ZERO)
        val safeFixedBonus = inputs.annualFixedBonus.max(BigDecimal.ZERO)
        val safeMultiplier = inputs.performanceMultiplier.max(BigDecimal.ZERO)

        val monthlyBase = safeBasic.add(safeDa)
        val annualBase = monthlyBase.multiply(TWELVE)
        val serviceFactorExact = BigDecimal(safeMonths).divide(TWELVE, MC)
        val proratedAnnualBaseExact = annualBase.multiply(serviceFactorExact)

        val (fixedExact, variableExact) = when (inputs.structure) {
            CompanyBonusStructure.PERCENTAGE_ONLY -> {
                val variable = proratedAnnualBaseExact
                    .multiply(safePercent)
                    .divide(HUNDRED, MC)
                    .multiply(safeMultiplier)
                Pair(BigDecimal.ZERO, variable)
            }
            CompanyBonusStructure.FIXED_ONLY -> {
                val fixedProrated = safeFixedBonus.multiply(serviceFactorExact)
                val finalFixed = if (inputs.applyMultiplierToFixedBonus) {
                    fixedProrated.multiply(safeMultiplier)
                } else {
                    fixedProrated
                }
                Pair(finalFixed, BigDecimal.ZERO)
            }
            CompanyBonusStructure.FIXED_PLUS_VARIABLE -> {
                val fixedProrated = safeFixedBonus.multiply(serviceFactorExact)
                val finalFixed = if (inputs.applyMultiplierToFixedBonus) {
                    fixedProrated.multiply(safeMultiplier)
                } else {
                    fixedProrated
                }
                val variable = proratedAnnualBaseExact
                    .multiply(safePercent)
                    .divide(HUNDRED, MC)
                    .multiply(safeMultiplier)
                Pair(finalFixed, variable)
            }
        }

        val totalBonusExact = fixedExact.add(variableExact)
        val monthlyAnnualizedExact = totalBonusExact.divide(TWELVE, MC)
        val monthlyServedExact = totalBonusExact.divide(BigDecimal(safeMonths), MC)

        val ctcExclBonus = inputs.optionalAnnualFixedCtcExclBonus
        val hasVerifiedCtc = ctcExclBonus != null && ctcExclBonus > BigDecimal.ZERO
        val totalCompRounded = if (hasVerifiedCtc) {
            ctcExclBonus!!.add(totalBonusExact).roundCurrency()
        } else {
            null
        }

        return CompanyBonusResult(
            annualBonusWageBase = annualBase.roundCurrency(),
            proratedAnnualWageBase = proratedAnnualBaseExact.roundCurrency(),
            fixedBonusComponent = fixedExact.roundCurrency(),
            variableBonusComponent = variableExact.roundCurrency(),
            estimatedTotalBonus = totalBonusExact.roundCurrency(),
            monthlyEquivalentAnnualized = monthlyAnnualizedExact.roundCurrency(),
            monthlyEquivalentPerServedMonth = monthlyServedExact.roundCurrency(),
            totalAnnualCompensation = totalCompRounded,
            basicPlusDaAndBonusSubtotal = proratedAnnualBaseExact.add(totalBonusExact).roundCurrency(),
            hasVerifiedFullCtc = hasVerifiedCtc,
            serviceFactorPercent = serviceFactorExact.multiply(HUNDRED).setScale(1, RoundingMode.HALF_UP),
            antiDoubleCountNote = when (inputs.structure) {
                CompanyBonusStructure.PERCENTAGE_ONLY -> "Fixed bonus input ignored; Bonus = Prorated (Basic+DA) × Bonus% × Multiplier."
                CompanyBonusStructure.FIXED_ONLY -> "Bonus% ignored; Fixed Bonus is prorated by $safeMonths/12 months${if (inputs.applyMultiplierToFixedBonus) " and scaled by performance multiplier" else " without performance multiplier"}."
                CompanyBonusStructure.FIXED_PLUS_VARIABLE -> "Fixed Bonus and % Variable Bonus are computed independently without adding Fixed Bonus or CTC into the % wage base."
            }
        )
    }

    private fun validateMonetaryInputs(inputs: StatutoryBonusInputs): String? {
        val values = listOfNotNull(
            inputs.basicPayMonthly,
            inputs.dearnessAllowanceMonthly,
            inputs.retainingAllowanceMonthly,
            inputs.nonExcludedAllowancesMonthly,
            inputs.excludedAllowancesAtoIMonthly,
            inputs.terminationBenefitsJtoKMonthly,
            inputs.remunerationInKindMonthly,
            inputs.directMonthlyStatutoryWage,
            inputs.centralMinWageMonthly,
            inputs.actualAnnualStatutoryWagesEarned,
            inputs.verifiedPayrollSec26_2CappedWages
        )
        if (values.any { it < BigDecimal.ZERO }) {
            return "Monetary amounts cannot be negative."
        }
        if (inputs.actualDaysWorked < 0 || inputs.paidLeaveDays < 0 || inputs.paidMaternityLeaveDays < 0 ||
            inputs.layOffDays < 0 || inputs.tempDisablementDays < 0 || inputs.unpaidAbsenceDays < 0
        ) {
            return "Working/leave day counts cannot be negative."
        }
        return null
    }

    private fun buildInvalidResult(inputs: StatutoryBonusInputs, message: String): StatutoryBonusResult {
        val emptyBreakdown = Section2yWageBreakdown(
            coreWagesMonthly = BigDecimal.ZERO,
            nonExcludedAllowancesMonthly = BigDecimal.ZERO,
            excludedAllowancesAtoIMonthly = BigDecimal.ZERO,
            terminationBenefitsJtoKExcluded = BigDecimal.ZERO,
            allCashRemunerationMonthly = BigDecimal.ZERO,
            exclusionLimit50PctMonthly = BigDecimal.ZERO,
            excessAddBackMonthly = BigDecimal.ZERO,
            cashStatutoryWagesMonthly = BigDecimal.ZERO,
            rawInKindMonthly = BigDecimal.ZERO,
            deemedInKindWagesMonthly = BigDecimal.ZERO,
            disregardedInKindExcessMonthly = BigDecimal.ZERO,
            totalMonthlyStatutoryWagesExact = BigDecimal.ZERO,
            inKindInterpretationNote = IN_KIND_STATUTORY_LIMITATION_NOTE
        )
        return StatutoryBonusResult(
            eligibilityStatus = BonusEligibilityStatus.INDETERMINATE,
            reasonCode = BonusReasonCode.INVALID_INPUTS,
            statusHeadline = "Invalid Input Parameters",
            statusExplanation = message,
            accountingYear = inputs.accountingYear,
            wageBreakdown = emptyBreakdown,
            effectiveCalculationCeilingExact = null,
            monthlyCappedWageExact = null,
            effectiveWorkingDaysSec27 = 0,
            annualEligibleWagesCappedExact = null,
            confirmedMinimumBonus = null,
            confirmedReducedFlatFloorSec27 = null,
            confirmedSelectedRateIllustration = null,
            confirmedStatutoryMax20PctIllustration = null
        )
    }

    private fun ineligibleResult(
        inputs: StatutoryBonusInputs,
        wageBreakdown: Section2yWageBreakdown,
        effectiveDaysSec27: Int,
        reasonCode: BonusReasonCode,
        headline: String,
        explanation: String,
        auditNotes: List<String>
    ): StatutoryBonusResult {
        return StatutoryBonusResult(
            eligibilityStatus = BonusEligibilityStatus.INELIGIBLE,
            reasonCode = reasonCode,
            statusHeadline = headline,
            statusExplanation = explanation,
            accountingYear = inputs.accountingYear,
            wageBreakdown = wageBreakdown,
            effectiveCalculationCeilingExact = null,
            monthlyCappedWageExact = null,
            effectiveWorkingDaysSec27 = effectiveDaysSec27,
            annualEligibleWagesCappedExact = null,
            confirmedMinimumBonus = null,
            confirmedReducedFlatFloorSec27 = null,
            confirmedSelectedRateIllustration = null,
            confirmedStatutoryMax20PctIllustration = null,
            auditNotes = auditNotes
        )
    }

    private fun indeterminateResult(
        inputs: StatutoryBonusInputs,
        wageBreakdown: Section2yWageBreakdown,
        effectiveDaysSec27: Int,
        reasonCode: BonusReasonCode,
        headline: String,
        explanation: String,
        ceilingExact: BigDecimal? = null,
        cappedWageExact: BigDecimal? = null,
        verifiedSec27FloorOnly: BigDecimal? = null,
        provisionalLabel: String? = null,
        provisionalMin: BigDecimal? = null,
        provisionalMax: BigDecimal? = null,
        conditionalReadings: List<String> = emptyList(),
        auditNotes: List<String>
    ): StatutoryBonusResult {
        return StatutoryBonusResult(
            eligibilityStatus = BonusEligibilityStatus.INDETERMINATE,
            reasonCode = reasonCode,
            statusHeadline = headline,
            statusExplanation = explanation,
            accountingYear = inputs.accountingYear,
            wageBreakdown = wageBreakdown,
            effectiveCalculationCeilingExact = ceilingExact,
            monthlyCappedWageExact = cappedWageExact,
            effectiveWorkingDaysSec27 = effectiveDaysSec27,
            annualEligibleWagesCappedExact = null,
            confirmedMinimumBonus = null,
            confirmedReducedFlatFloorSec27 = null,
            confirmedSelectedRateIllustration = null,
            confirmedStatutoryMax20PctIllustration = null,
            verifiedSec27ReducedFloorOnly = verifiedSec27FloorOnly,
            provisionalIllustrationLabel = provisionalLabel,
            provisionalMinimumBonusFloor = provisionalMin,
            provisionalMax20PctFloor = provisionalMax,
            conditionalLegalReadings = conditionalReadings,
            auditNotes = auditNotes
        )
    }

    private fun BigDecimal.roundCurrency(): BigDecimal = this.setScale(2, RoundingMode.HALF_UP)
}
