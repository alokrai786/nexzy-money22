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

data class TaxConfigYear(
    val taxYearLabel: String,
    val financialYear: String,
    val actCitation: String,
    val standardDeductionNewRegime: BigDecimal,
    val standardDeductionOldRegime: BigDecimal,
    val rebateLimitNewRegime87A: BigDecimal,
    val rebateLimitOldRegime87A: BigDecimal,
    val newRegimeSlabs: List<TaxSlabEntry>,
    val oldRegimeSlabs: List<TaxSlabEntry>,
    val surchargeTiers: List<SurchargeTier>,
    val cessRatePercent: BigDecimal
)

/**
 * Hardcoded statutory fallback configurations as mandated by the Income-tax Act, 2025.
 * Used when Firebase Remote Config is offline or during cold bootstrap.
 */
object TaxSlabConfig {
    val CONFIG_2026_27 = TaxConfigYear(
        taxYearLabel = "Tax Year 2026-27 (FY 2026-27)",
        financialYear = "2026-27",
        actCitation = "Income-tax Act, 2025 (Standard Deduction ₹75,000, Tax Slabs & Rebate)",
        standardDeductionNewRegime = BigDecimal("75000.00"),
        standardDeductionOldRegime = BigDecimal("50000.00"),
        rebateLimitNewRegime87A = BigDecimal("1200000.00"),
        rebateLimitOldRegime87A = BigDecimal("500000.00"),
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
        surchargeTiers = listOf(
            SurchargeTier(BigDecimal("5000000.00"), BigDecimal("10.0")),
            SurchargeTier(BigDecimal("10000000.00"), BigDecimal("15.0")),
            SurchargeTier(BigDecimal("20000000.00"), BigDecimal("25.0"))
        ),
        cessRatePercent = BigDecimal("4.0")
    )

    val CONFIG_2025_26 = TaxConfigYear(
        taxYearLabel = "Tax Year 2025-26 (FY 2025-26)",
        financialYear = "2025-26",
        actCitation = "Income-tax Act, 2025 / Section 115BAC statutory slabs",
        standardDeductionNewRegime = BigDecimal("75000.00"),
        standardDeductionOldRegime = BigDecimal("50000.00"),
        rebateLimitNewRegime87A = BigDecimal("1200000.00"),
        rebateLimitOldRegime87A = BigDecimal("500000.00"),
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
        surchargeTiers = listOf(
            SurchargeTier(BigDecimal("5000000.00"), BigDecimal("10.0")),
            SurchargeTier(BigDecimal("10000000.00"), BigDecimal("15.0")),
            SurchargeTier(BigDecimal("20000000.00"), BigDecimal("25.0"))
        ),
        cessRatePercent = BigDecimal("4.0")
    )

    fun getFallbackConfig(financialYear: String): TaxConfigYear {
        return if (financialYear.contains("2026")) CONFIG_2026_27 else CONFIG_2025_26
    }
}
