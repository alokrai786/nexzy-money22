package com.example.utils

import java.math.BigDecimal

data class TaxSlabEntry(
    val cap: BigDecimal?, // null for upper unbounded slab
    val ratePercent: BigDecimal,
    val slabLabel: String
)

data class SurchargeTier(
    val threshold: BigDecimal,
    val ratePercent: BigDecimal
)

data class DeductionLimitsConfig(
    val max80C: BigDecimal = BigDecimal("150000.00"),
    val max80DSelfGeneral: BigDecimal = BigDecimal("25000.00"),
    val max80DSelfSenior: BigDecimal = BigDecimal("50000.00"),
    val max80DParentsGeneral: BigDecimal = BigDecimal("25000.00"),
    val max80DParentsSenior: BigDecimal = BigDecimal("50000.00"),
    val max80CCD1B: BigDecimal = BigDecimal("50000.00"),
    val employerNps80CCD2RateNewRegimePercent: BigDecimal = BigDecimal("14.0"),
    val employerNps80CCD2RateOldRegimePrivatePercent: BigDecimal = BigDecimal("10.0"),
    val employerNps80CCD2RateOldRegimeGovtPercent: BigDecimal = BigDecimal("14.0"),
    val max24bSelfOccupiedInterest: BigDecimal = BigDecimal("200000.00"),
    val maxHousePropertyLossSetOffOldRegime: BigDecimal = BigDecimal("200000.00"),
    val max80TTAGeneralInterest: BigDecimal = BigDecimal("10000.00"),
    val max80TTBSeniorInterest: BigDecimal = BigDecimal("50000.00")
)

data class CapitalGainsSpecialRatesConfig(
    val equityStcgRatePercent: BigDecimal = BigDecimal("20.0"),
    val equityLtcgRatePercent: BigDecimal = BigDecimal("12.5"),
    val equityLtcgAnnualExemption: BigDecimal = BigDecimal("125000.00"),
    val specialCapitalGainsSurchargeCapPercent: BigDecimal = BigDecimal("15.0")
)

data class TaxConfigYear(
    val schemaVersion: Int = 2,
    val configVersion: String = "2026.27.1",
    val taxYearLabel: String,
    val financialYear: String,
    val assessmentYear: String = "2027-28",
    val effectiveFrom: String = "2026-04-01",
    val effectiveUntil: String = "2027-03-31",
    val actCitation: String,
    val sourceUrl: String = "https://incometaxindia.gov.in/",
    val standardDeductionNewRegime: BigDecimal,
    val standardDeductionOldRegime: BigDecimal,
    val rebateLimitNewRegime87A: BigDecimal,
    val rebateMaxAmountNewRegime87A: BigDecimal = BigDecimal("60000.00"),
    val rebateMarginalReliefNewRegime: Boolean = true,
    val rebateLimitOldRegime87A: BigDecimal,
    val rebateMaxAmountOldRegime87A: BigDecimal = BigDecimal("12500.00"),
    val rebateMarginalReliefOldRegime: Boolean = false,
    val newRegimeSlabs: List<TaxSlabEntry>,
    val oldRegimeSlabs: List<TaxSlabEntry>,
    val oldRegimeSeniorSlabs: List<TaxSlabEntry> = defaultOldRegimeSeniorSlabs(),
    val oldRegimeSuperSeniorSlabs: List<TaxSlabEntry> = defaultOldRegimeSuperSeniorSlabs(),
    val surchargeTiers: List<SurchargeTier>, // New Regime tiers (capped at 25%)
    val oldRegimeSurchargeTiers: List<SurchargeTier> = defaultOldRegimeSurchargeTiers(), // Old Regime includes 37% > 5Cr
    val cessRatePercent: BigDecimal,
    val deductionLimits: DeductionLimitsConfig = DeductionLimitsConfig(),
    val capitalGainsRates: CapitalGainsSpecialRatesConfig = CapitalGainsSpecialRatesConfig()
)

fun defaultOldRegimeSeniorSlabs(): List<TaxSlabEntry> = listOf(
    TaxSlabEntry(BigDecimal("300000.00"), BigDecimal.ZERO, "₹0 to ₹3,00,000 (0%)"),
    TaxSlabEntry(BigDecimal("500000.00"), BigDecimal("5.0"), "₹3,00,001 to ₹5,00,000 (5%)"),
    TaxSlabEntry(BigDecimal("1000000.00"), BigDecimal("20.0"), "₹5,00,001 to ₹10,00,000 (20%)"),
    TaxSlabEntry(null, BigDecimal("30.0"), "Above ₹10,00,000 (30%)")
)

fun defaultOldRegimeSuperSeniorSlabs(): List<TaxSlabEntry> = listOf(
    TaxSlabEntry(BigDecimal("500000.00"), BigDecimal.ZERO, "₹0 to ₹5,00,000 (0%)"),
    TaxSlabEntry(BigDecimal("1000000.00"), BigDecimal("20.0"), "₹5,00,001 to ₹10,00,000 (20%)"),
    TaxSlabEntry(null, BigDecimal("30.0"), "Above ₹10,00,000 (30%)")
)

fun defaultOldRegimeSurchargeTiers(): List<SurchargeTier> = listOf(
    SurchargeTier(BigDecimal("5000000.00"), BigDecimal("10.0")),
    SurchargeTier(BigDecimal("10000000.00"), BigDecimal("15.0")),
    SurchargeTier(BigDecimal("20000000.00"), BigDecimal("25.0")),
    SurchargeTier(BigDecimal("50000000.00"), BigDecimal("37.0"))
)

/**
 * Authoritative hardcoded statutory fallback configuration for the current applicable Indian Tax Year:
 * FY 2026-27 (AY 2027-28) under the Income-tax Act, 2025 & Finance Act, 2026.
 * Single source of truth used when Remote Config is offline, uninitialized, outdated, or invalid.
 */
object TaxSlabConfig {
    const val SUPPORTED_SCHEMA_VERSION = 2
    const val CURRENT_FINANCIAL_YEAR = "2026-27"
    const val CURRENT_ASSESSMENT_YEAR = "2027-28"

    val CONFIG_2026_27 = TaxConfigYear(
        schemaVersion = SUPPORTED_SCHEMA_VERSION,
        configVersion = "2026.27.1",
        taxYearLabel = "FY 2026-27 (AY 2027-28)",
        financialYear = CURRENT_FINANCIAL_YEAR,
        assessmentYear = CURRENT_ASSESSMENT_YEAR,
        effectiveFrom = "2026-04-01",
        effectiveUntil = "2027-03-31",
        actCitation = "Income-tax Act, 2025 & Finance Act, 2026 (Default New Regime up to ₹12L 87A Rebate + Marginal Relief; ₹75,000 Salaried Standard Deduction)",
        sourceUrl = "https://incometaxindia.gov.in/",
        standardDeductionNewRegime = BigDecimal("75000.00"),
        standardDeductionOldRegime = BigDecimal("50000.00"),
        rebateLimitNewRegime87A = BigDecimal("1200000.00"),
        rebateMaxAmountNewRegime87A = BigDecimal("60000.00"),
        rebateMarginalReliefNewRegime = true,
        rebateLimitOldRegime87A = BigDecimal("500000.00"),
        rebateMaxAmountOldRegime87A = BigDecimal("12500.00"),
        rebateMarginalReliefOldRegime = false,
        newRegimeSlabs = listOf(
            TaxSlabEntry(BigDecimal("400000.00"), BigDecimal.ZERO, "₹0 to ₹4,00,000 (0%)"),
            TaxSlabEntry(BigDecimal("800000.00"), BigDecimal("5.0"), "₹4,00,001 to ₹8,00,000 (5%)"),
            TaxSlabEntry(BigDecimal("1200000.00"), BigDecimal("10.0"), "₹8,00,001 to ₹12,00,000 (10%)"),
            TaxSlabEntry(BigDecimal("1600000.00"), BigDecimal("15.0"), "₹12,00,001 to ₹16,00,000 (15%)"),
            TaxSlabEntry(BigDecimal("2000000.00"), BigDecimal("20.0"), "₹16,00,001 to ₹20,00,000 (20%)"),
            TaxSlabEntry(BigDecimal("2400000.00"), BigDecimal("25.0"), "₹20,00,001 to ₹24,00,000 (25%)"),
            TaxSlabEntry(null, BigDecimal("30.0"), "Above ₹24,00,000 (30%)")
        ),
        oldRegimeSlabs = listOf(
            TaxSlabEntry(BigDecimal("250000.00"), BigDecimal.ZERO, "₹0 to ₹2,50,000 (0%)"),
            TaxSlabEntry(BigDecimal("500000.00"), BigDecimal("5.0"), "₹2,50,001 to ₹5,00,000 (5%)"),
            TaxSlabEntry(BigDecimal("1000000.00"), BigDecimal("20.0"), "₹5,00,001 to ₹10,00,000 (20%)"),
            TaxSlabEntry(null, BigDecimal("30.0"), "Above ₹10,00,000 (30%)")
        ),
        oldRegimeSeniorSlabs = defaultOldRegimeSeniorSlabs(),
        oldRegimeSuperSeniorSlabs = defaultOldRegimeSuperSeniorSlabs(),
        surchargeTiers = listOf(
            SurchargeTier(BigDecimal("5000000.00"), BigDecimal("10.0")),
            SurchargeTier(BigDecimal("10000000.00"), BigDecimal("15.0")),
            SurchargeTier(BigDecimal("20000000.00"), BigDecimal("25.0"))
        ),
        oldRegimeSurchargeTiers = defaultOldRegimeSurchargeTiers(),
        cessRatePercent = BigDecimal("4.0"),
        deductionLimits = DeductionLimitsConfig(),
        capitalGainsRates = CapitalGainsSpecialRatesConfig()
    )

    // Preserved as alias only for backward compatibility with CTC calculator callers.
    // IncomeTaxEngine strictly operates on CURRENT_FINANCIAL_YEAR (FY 2026-27 / AY 2027-28).
    val CONFIG_2025_26: TaxConfigYear
        get() = CONFIG_2026_27.copy(
            taxYearLabel = "Tax Year 2025-26 (FY 2025-26)",
            financialYear = "2025-26",
            assessmentYear = "2026-27",
            effectiveFrom = "2025-04-01",
            effectiveUntil = "2026-03-31"
        )

    fun getCurrentYearConfig(): TaxConfigYear = CONFIG_2026_27

    fun getFallbackConfig(financialYear: String): TaxConfigYear {
        return if (financialYear.contains("2025-26")) CONFIG_2025_26 else CONFIG_2026_27
    }
}
