package com.example.model

/**
 * Capital Gains Asset Classes for FY 2024-25 & FY 2025-26 (AY 2025-26 & AY 2026-27).
 * Verified against Income Tax Department (incometax.gov.in) and Finance (No. 2) Act, 2024.
 */
enum class CapitalGainsAssetClass(
    val id: String,
    val displayName: String,
    val shortName: String,
    val holdingPeriodThresholdMonths: Int,
    val stcgRatePercent: Double,
    val ltcgRatePercent: Double,
    val statutorySection: String
) {
    LISTED_EQUITY(
        id = "listed_equity",
        displayName = "Listed Equity & Equity MFs (STT Paid)",
        shortName = "Equity / MF",
        holdingPeriodThresholdMonths = 12,
        stcgRatePercent = 20.0, // Section 111A amended from 15% to 20%
        ltcgRatePercent = 12.5, // Section 112A amended from 10% to 12.5%
        statutorySection = "Sec 111A / Sec 112A"
    ),
    UNLISTED_SHARES(
        id = "unlisted_shares",
        displayName = "Unlisted Shares (Startups / Private Cos)",
        shortName = "Unlisted Shares",
        holdingPeriodThresholdMonths = 24,
        stcgRatePercent = 30.0, // Normal slab rate
        ltcgRatePercent = 12.5, // Section 112 (without indexation)
        statutorySection = "Sec 112 (Unlisted)"
    ),
    REAL_ESTATE(
        id = "real_estate",
        displayName = "Immovable Property (Land & Building)",
        shortName = "Real Estate",
        holdingPeriodThresholdMonths = 24,
        stcgRatePercent = 30.0, // Normal slab rate
        ltcgRatePercent = 12.5, // Section 112 (or 20% with indexation if bought before 23-Jul-2024)
        statutorySection = "Sec 112 / Sec 48"
    ),
    GOLD_JEWELLERY(
        id = "gold_jewellery",
        displayName = "Gold, Jewellery & Gold ETFs",
        shortName = "Gold / Gold ETF",
        holdingPeriodThresholdMonths = 24, // Reduced from 36 to 24 months
        stcgRatePercent = 30.0, // Slab rate
        ltcgRatePercent = 12.5, // Section 112 without indexation
        statutorySection = "Sec 112 (Gold)"
    ),
    SPECIFIED_DEBT_MF(
        id = "specified_debt_mf",
        displayName = "Specified Debt MFs (<=35% Equity, Sec 50AA)",
        shortName = "Debt MF (Sec 50AA)",
        holdingPeriodThresholdMonths = 0, // Always deemed Short-Term
        stcgRatePercent = 30.0, // Slab rate
        ltcgRatePercent = 30.0, // Always STCG
        statutorySection = "Sec 50AA"
    ),
    BONDS_DEBENTURES(
        id = "bonds_debentures",
        displayName = "Bonds, Debentures & Hybrid Funds",
        shortName = "Bonds & Hybrids",
        holdingPeriodThresholdMonths = 24,
        stcgRatePercent = 30.0,
        ltcgRatePercent = 12.5,
        statutorySection = "Sec 112 (Bonds)"
    )
}

enum class TransferDateBracket(val label: String) {
    ON_OR_AFTER_23_JULY_2024("On or after 23-Jul-2024 (FY 2025-26 Rules)"),
    BEFORE_23_JULY_2024("Before 23-Jul-2024 (Legacy Rules)")
}

data class RealEstateComparisonResult(
    val isEligibleForGrandfathering: Boolean,
    val purchaseCii: Int,
    val saleCii: Int,
    val indexedCostOfAcquisition: Double,
    val gainWithIndexation: Double,
    val taxAt20PercentWithIndexation: Double,
    val gainWithoutIndexation: Double,
    val taxAt12Point5PercentWithoutIndexation: Double,
    val recommendedTaxAmount: Double,
    val recommendedMethod: String,
    val taxSavings: Double
)

data class CapitalGainsFY2025Result(
    val assetClass: CapitalGainsAssetClass,
    val buyPrice: Double,
    val sellPrice: Double,
    val holdingPeriodMonths: Int,
    val isLongTerm: Boolean,
    val thresholdMonths: Int,
    val transferDateBracket: TransferDateBracket,
    val grossGainOrLoss: Double,
    val isLoss: Boolean,
    val grandfatheredCostUsed: Double,
    val indexedCostUsed: Double?,
    val exemptionSection112AUsed: Double,
    val taxableGain: Double,
    val baseTaxRatePercent: Double,
    val baseTaxPayable: Double,
    val cess4Percent: Double,
    val totalTaxPayable: Double,
    val netPostTaxInHand: Double,
    val effectiveTaxRatePercent: Double,
    val realEstateGrandfatheringComparison: RealEstateComparisonResult? = null,
    val statutorySection: String,
    val statutoryNotes: List<String>
)

data class CapitalGainsLossSetOffResult(
    val stcgGross: Double,
    val ltcgGross: Double,
    val stclAvailable: Double,
    val ltclAvailable: Double,
    val stclSetOffAgainstStcg: Double,
    val stclSetOffAgainstLtcg: Double,
    val ltclSetOffAgainstLtcg: Double,
    val netTaxableStcg: Double,
    val netTaxableLtcg: Double,
    val carryForwardStcl: Double,
    val carryForwardLtcl: Double,
    val statutoryRulesApplied: List<String>
)
