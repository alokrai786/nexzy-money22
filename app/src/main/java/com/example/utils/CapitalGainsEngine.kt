package com.example.utils

import com.example.model.*
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

/**
 * FY 2024-25 & FY 2025-26 Capital Gains Calculation Engine (Assessment Years 2025-26 & 2026-27).
 * Strictly verified against statutory sources:
 * - Income-tax Act, 1961 (Sections 2(42A), 48, 50AA, 55(2)(ac), 70, 71, 74, 111A, 112, 112A)
 * - Finance (No. 2) Act, 2024 (effective for transfers on or after 23-July-2024)
 * - Central Board of Direct Taxes (CBDT) Notification No. 44/2024 (CII for FY 2024-25/2025-26 = 363)
 */
object CapitalGainsEngine {

    const val SECTION_112A_EXEMPTION_POST_JULY_2024 = 125_000.0 // ₹1.25 Lakh per financial year
    const val SECTION_112A_EXEMPTION_PRE_JULY_2024 = 100_000.0  // ₹1.00 Lakh legacy limit
    const val HEALTH_AND_EDUCATION_CESS_PERCENT = 4.0          // 4% statutory cess

    /**
     * Cost Inflation Index (CII) Table notified by the Central Government under Section 48.
     * Base Year: FY 2001-02 = 100.
     */
    val COST_INFLATION_INDEX_TABLE = linkedMapOf(
        "2001-02" to 100,
        "2002-03" to 105,
        "2003-04" to 109,
        "2004-05" to 113,
        "2005-06" to 117,
        "2006-07" to 122,
        "2007-08" to 129,
        "2008-09" to 137,
        "2009-10" to 148,
        "2010-11" to 167,
        "2011-12" to 184,
        "2012-13" to 200,
        "2013-14" to 220,
        "2014-15" to 240,
        "2015-16" to 254,
        "2016-17" to 264,
        "2017-18" to 272,
        "2018-19" to 280,
        "2019-20" to 289,
        "2020-21" to 301,
        "2021-22" to 317,
        "2022-23" to 331,
        "2023-24" to 348,
        "2024-25" to 363,
        "2025-26" to 363 // Latest notified benchmark
    )

    const val LATEST_CII_YEAR = "2024-25"
    const val LATEST_CII_VALUE = 363

    /**
     * Section 55(2)(ac) Grandfathering Provision for Listed Equity Shares & Equity Mutual Funds
     * acquired on or before 31-January-2018:
     *
     * Cost of Acquisition is determined as:
     * Value A = Lower of (Fair Market Value as on 31-Jan-2018) and (Full Value of Consideration / Sale Price)
     * Grandfathered Cost = Higher of (Actual Purchase Price) and (Value A)
     */
    fun calculateGrandfatheredCostEquity(
        actualBuyPrice: Double,
        fmvAsOn31Jan2018: Double,
        salePrice: Double
    ): Double {
        val safeBuy = max(0.0, actualBuyPrice)
        val safeFmv = max(0.0, fmvAsOn31Jan2018)
        val safeSale = max(0.0, salePrice)

        val valueA = min(safeFmv, safeSale)
        return max(safeBuy, valueA)
    }

    /**
     * Section 112 Grandfathering Proviso for Immovable Property (Real Estate):
     * For resident individuals and HUFs transferring land/building acquired before 23-July-2024,
     * taxpayer has the statutory choice to compute tax under:
     * 1) 12.5% tax without indexation
     * 2) 20% tax with Cost Inflation Index (CII) indexation
     * Taxpayer pays whichever tax is LOWER.
     */
    fun compareRealEstateGrandfathering(
        buyPrice: Double,
        sellPrice: Double,
        purchaseYear: String = "2015-16",
        saleYear: String = "2024-25",
        isResidentIndividualOrHuf: Boolean = true
    ): RealEstateComparisonResult {
        val safeBuy = max(0.0, buyPrice)
        val safeSell = max(0.0, sellPrice)

        val purchaseCii = COST_INFLATION_INDEX_TABLE[purchaseYear] ?: 254 // Default to 2015-16 if unknown
        val saleCii = COST_INFLATION_INDEX_TABLE[saleYear] ?: LATEST_CII_VALUE

        val indexedCost = roundTo2Decimals(safeBuy * (saleCii.toDouble() / purchaseCii.toDouble()))
        val gainWithIndexation = max(0.0, safeSell - indexedCost)
        val baseTaxWithIndexation = gainWithIndexation * 0.20
        val taxAt20PercentWithIndexation = roundTo2Decimals(baseTaxWithIndexation * 1.04) // with 4% cess

        val gainWithoutIndexation = max(0.0, safeSell - safeBuy)
        val baseTaxWithoutIndexation = gainWithoutIndexation * 0.125
        val taxAt12Point5PercentWithoutIndexation = roundTo2Decimals(baseTaxWithoutIndexation * 1.04) // with 4% cess

        val recommendedTax: Double
        val recommendedMethod: String
        val taxSavings: Double

        if (taxAt20PercentWithIndexation <= taxAt12Point5PercentWithoutIndexation) {
            recommendedTax = taxAt20PercentWithIndexation
            recommendedMethod = "20% with Indexation (Section 112 Proviso)"
            taxSavings = roundTo2Decimals(taxAt12Point5PercentWithoutIndexation - taxAt20PercentWithIndexation)
        } else {
            recommendedTax = taxAt12Point5PercentWithoutIndexation
            recommendedMethod = "12.5% without Indexation (Section 112 New Regime)"
            taxSavings = roundTo2Decimals(taxAt20PercentWithIndexation - taxAt12Point5PercentWithoutIndexation)
        }

        return RealEstateComparisonResult(
            isEligibleForGrandfathering = isResidentIndividualOrHuf,
            purchaseCii = purchaseCii,
            saleCii = saleCii,
            indexedCostOfAcquisition = indexedCost,
            gainWithIndexation = gainWithIndexation,
            taxAt20PercentWithIndexation = taxAt20PercentWithIndexation,
            gainWithoutIndexation = gainWithoutIndexation,
            taxAt12Point5PercentWithoutIndexation = taxAt12Point5PercentWithoutIndexation,
            recommendedTaxAmount = recommendedTax,
            recommendedMethod = recommendedMethod,
            taxSavings = taxSavings
        )
    }

    /**
     * Primary FY 2025–26 Capital Gains Calculation Engine.
     */
    fun calculateCapitalGains(
        assetClass: CapitalGainsAssetClass,
        buyPrice: Double,
        sellPrice: Double,
        holdingPeriodMonths: Int,
        transferDateBracket: TransferDateBracket = TransferDateBracket.ON_OR_AFTER_23_JULY_2024,
        fmvAsOn31Jan2018: Double? = null,
        propertyPurchaseYear: String? = null,
        propertySaleYear: String = "2024-25",
        isResidentIndividualOrHuf: Boolean = true,
        applicableSlabRatePercent: Double = 30.0
    ): CapitalGainsFY2025Result {
        val safeBuy = max(0.0, buyPrice)
        val safeSell = max(0.0, sellPrice)
        val safeMonths = max(0, holdingPeriodMonths)

        // 1. Holding Period Classification
        val thresholdMonths = assetClass.holdingPeriodThresholdMonths
        val isLongTerm = if (assetClass == CapitalGainsAssetClass.SPECIFIED_DEBT_MF) {
            // Under Section 50AA, specified debt mutual funds (<=35% domestic equity) are ALWAYS STCG
            false
        } else {
            safeMonths >= thresholdMonths
        }

        // 2. Cost of Acquisition (with grandfathering / indexation if applicable)
        var effectiveCost = safeBuy
        var grandfatheredCostUsed = safeBuy
        var indexedCostUsed: Double? = null
        var realEstateComparison: RealEstateComparisonResult? = null

        if (assetClass == CapitalGainsAssetClass.LISTED_EQUITY && fmvAsOn31Jan2018 != null && fmvAsOn31Jan2018 > 0.0) {
            grandfatheredCostUsed = calculateGrandfatheredCostEquity(safeBuy, fmvAsOn31Jan2018, safeSell)
            effectiveCost = grandfatheredCostUsed
        }

        val rawGainOrLoss = safeSell - effectiveCost
        val isLoss = rawGainOrLoss < 0.0
        val grossGain = max(0.0, rawGainOrLoss)

        // 3. Tax Rate & Exemption determination
        val isPostBudget2024 = (transferDateBracket == TransferDateBracket.ON_OR_AFTER_23_JULY_2024)
        var taxRatePercent = 0.0
        var exemptionUsed = 0.0
        var statutorySection = assetClass.statutorySection
        val statutoryNotes = mutableListOf<String>()

        if (isLoss) {
            statutoryNotes.add("Capital Loss incurred: ₹${CurrencyFormatter.formatInr(kotlin.math.abs(rawGainOrLoss))}. No tax payable.")
            if (isLongTerm) {
                statutoryNotes.add("Loss Rule (Sec 70(3)): Long-Term Capital Loss (LTCL) can ONLY be set off against Long-Term Capital Gains.")
            } else {
                statutoryNotes.add("Loss Rule (Sec 70(2)): Short-Term Capital Loss (STCL) can be set off against both STCG and LTCG.")
            }
            statutoryNotes.add("Carry Forward (Sec 74): Unadjusted loss can be carried forward up to 8 Assessment Years.")
        } else {
            when (assetClass) {
                CapitalGainsAssetClass.LISTED_EQUITY -> {
                    if (isLongTerm) {
                        statutorySection = "Section 112A"
                        if (isPostBudget2024) {
                            taxRatePercent = 12.5 // Finance Act 2024 rate
                            val exemptionLimit = SECTION_112A_EXEMPTION_POST_JULY_2024 // ₹1.25 Lakh
                            exemptionUsed = min(grossGain, exemptionLimit)
                            statutoryNotes.add("LTCG under Section 112A: 12.5% tax applied on gains in excess of ₹1.25 Lakh annual threshold.")
                        } else {
                            taxRatePercent = 10.0 // Legacy rate
                            val exemptionLimit = SECTION_112A_EXEMPTION_PRE_JULY_2024 // ₹1.00 Lakh
                            exemptionUsed = min(grossGain, exemptionLimit)
                            statutoryNotes.add("Legacy LTCG under Section 112A: 10% tax applied on gains in excess of ₹1.00 Lakh threshold.")
                        }
                    } else {
                        statutorySection = "Section 111A"
                        taxRatePercent = if (isPostBudget2024) 20.0 else 15.0
                        exemptionUsed = 0.0
                        statutoryNotes.add("STCG under Section 111A: Flat $taxRatePercent% tax applied (holding period < 12 months, STT paid).")
                    }
                }

                CapitalGainsAssetClass.REAL_ESTATE -> {
                    if (isLongTerm) {
                        statutorySection = "Section 112 / Section 48"
                        if (isPostBudget2024) {
                            if (propertyPurchaseYear != null && isResidentIndividualOrHuf) {
                                // Property acquired before 23-Jul-2024 by Resident: Compare methods!
                                val comparison = compareRealEstateGrandfathering(
                                    buyPrice = safeBuy,
                                    sellPrice = safeSell,
                                    purchaseYear = propertyPurchaseYear,
                                    saleYear = propertySaleYear,
                                    isResidentIndividualOrHuf = true
                                )
                                realEstateComparison = comparison
                                indexedCostUsed = comparison.indexedCostOfAcquisition
                                taxRatePercent = if (comparison.recommendedMethod.startsWith("20%")) 20.0 else 12.5
                                statutoryNotes.add("Section 112 Grandfathering Proviso: Option available to pay the lower of 12.5% without indexation or 20% with indexation.")
                                statutoryNotes.add("Recommended: ${comparison.recommendedMethod} saves ₹${CurrencyFormatter.formatInr(comparison.taxSavings)} in taxes.")
                            } else {
                                taxRatePercent = 12.5
                                statutoryNotes.add("LTCG under Section 112: Flat 12.5% without indexation applied for immovable property.")
                            }
                        } else {
                            // Legacy: 20% with indexation
                            taxRatePercent = 20.0
                            val purchaseCii = COST_INFLATION_INDEX_TABLE[propertyPurchaseYear ?: "2015-16"] ?: 254
                            val saleCii = COST_INFLATION_INDEX_TABLE[propertySaleYear] ?: LATEST_CII_VALUE
                            indexedCostUsed = roundTo2Decimals(safeBuy * (saleCii.toDouble() / purchaseCii.toDouble()))
                            effectiveCost = indexedCostUsed ?: safeBuy
                            statutoryNotes.add("Legacy LTCG under Section 112: 20% with indexation applied.")
                        }
                    } else {
                        statutorySection = "Section 2(42A) / Slab Rate"
                        taxRatePercent = applicableSlabRatePercent
                        statutoryNotes.add("STCG on Immovable Property: Taxed at applicable income tax slab rates ($applicableSlabRatePercent%).")
                    }
                }

                CapitalGainsAssetClass.GOLD_JEWELLERY -> {
                    if (isLongTerm) {
                        statutorySection = "Section 112"
                        taxRatePercent = if (isPostBudget2024) 12.5 else 20.0
                        statutoryNotes.add("LTCG on Gold & Jewellery: Flat 12.5% without indexation (holding period reduced to 24 months under Finance Act 2024).")
                    } else {
                        statutorySection = "Section 2(42A) / Slab Rate"
                        taxRatePercent = applicableSlabRatePercent
                        statutoryNotes.add("STCG on Gold & Jewellery (holding period <= 24 months): Taxed at applicable slab rate ($applicableSlabRatePercent%).")
                    }
                }

                CapitalGainsAssetClass.SPECIFIED_DEBT_MF -> {
                    statutorySection = "Section 50AA"
                    taxRatePercent = applicableSlabRatePercent
                    statutoryNotes.add("Section 50AA Specified Mutual Fund: Mutual fund investing <= 35% in equity acquired on/after 01-Apr-2023 is ALWAYS deemed Short-Term.")
                    statutoryNotes.add("Taxed at applicable slab rates ($applicableSlabRatePercent%) regardless of holding duration; no indexation or 12.5% LTCG benefit allowed.")
                }

                CapitalGainsAssetClass.UNLISTED_SHARES -> {
                    if (isLongTerm) {
                        statutorySection = "Section 112"
                        taxRatePercent = 12.5
                        statutoryNotes.add("LTCG on Unlisted Shares (holding period > 24 months): Taxed at 12.5% without indexation under Section 112.")
                    } else {
                        statutorySection = "Section 2(42A) / Slab Rate"
                        taxRatePercent = applicableSlabRatePercent
                        statutoryNotes.add("STCG on Unlisted Shares: Taxed at applicable slab rate ($applicableSlabRatePercent%).")
                    }
                }

                CapitalGainsAssetClass.BONDS_DEBENTURES -> {
                    if (isLongTerm) {
                        statutorySection = "Section 112"
                        taxRatePercent = 12.5
                        statutoryNotes.add("LTCG on Bonds & Debentures: Taxed at 12.5% without indexation under Section 112.")
                    } else {
                        statutorySection = "Section 2(42A) / Slab Rate"
                        taxRatePercent = applicableSlabRatePercent
                        statutoryNotes.add("STCG on Bonds & Debentures: Taxed at applicable slab rate ($applicableSlabRatePercent%).")
                    }
                }
            }
        }

        // 4. Tax Calculation
        val taxableGain: Double
        val baseTaxPayable: Double
        val totalTaxPayable: Double

        if (isLoss) {
            taxableGain = 0.0
            baseTaxPayable = 0.0
            totalTaxPayable = 0.0
        } else if (realEstateComparison != null) {
            taxableGain = if (realEstateComparison.recommendedMethod.startsWith("20%")) {
                realEstateComparison.gainWithIndexation
            } else {
                realEstateComparison.gainWithoutIndexation
            }
            totalTaxPayable = realEstateComparison.recommendedTaxAmount
            baseTaxPayable = roundTo2Decimals(totalTaxPayable / 1.04)
        } else {
            val netGainAfterIndexation = if (indexedCostUsed != null && isLongTerm) {
                max(0.0, safeSell - (indexedCostUsed ?: effectiveCost))
            } else {
                grossGain
            }
            taxableGain = max(0.0, netGainAfterIndexation - exemptionUsed)
            baseTaxPayable = roundTo2Decimals(taxableGain * (taxRatePercent / 100.0))
            val cessAmount = roundTo2Decimals(baseTaxPayable * (HEALTH_AND_EDUCATION_CESS_PERCENT / 100.0))
            totalTaxPayable = roundTo2Decimals(baseTaxPayable + cessAmount)
        }

        val cess4Percent = roundTo2Decimals(totalTaxPayable - baseTaxPayable)
        val netPostTaxInHand = roundTo2Decimals(safeSell - totalTaxPayable)
        val effectiveTaxRatePercent = if (grossGain > 0.0) {
            roundTo2Decimals((totalTaxPayable / grossGain) * 100.0)
        } else {
            0.0
        }

        statutoryNotes.add("Statutory Cess: 4% Health & Education Cess included in the final tax liability.")

        return CapitalGainsFY2025Result(
            assetClass = assetClass,
            buyPrice = safeBuy,
            sellPrice = safeSell,
            holdingPeriodMonths = safeMonths,
            isLongTerm = isLongTerm,
            thresholdMonths = thresholdMonths,
            transferDateBracket = transferDateBracket,
            grossGainOrLoss = rawGainOrLoss,
            isLoss = isLoss,
            grandfatheredCostUsed = grandfatheredCostUsed,
            indexedCostUsed = indexedCostUsed,
            exemptionSection112AUsed = exemptionUsed,
            taxableGain = taxableGain,
            baseTaxRatePercent = taxRatePercent,
            baseTaxPayable = baseTaxPayable,
            cess4Percent = cess4Percent,
            totalTaxPayable = totalTaxPayable,
            netPostTaxInHand = netPostTaxInHand,
            effectiveTaxRatePercent = effectiveTaxRatePercent,
            realEstateGrandfatheringComparison = realEstateComparison,
            statutorySection = statutorySection,
            statutoryNotes = statutoryNotes
        )
    }

    /**
     * Loss Set-Off & Carry Forward Engine under Sections 70, 71, and 74 of the Income-tax Act, 1961:
     * - Section 70(2): Short-Term Capital Loss (STCL) can be set off against both STCG and LTCG.
     * - Section 70(3): Long-Term Capital Loss (LTCL) can ONLY be set off against LTCG. It CANNOT be set off against STCG.
     * - Section 74: Unabsorbed STCL and LTCL can be carried forward up to 8 Assessment Years.
     */
    fun calculateLossSetOff(
        stcgGross: Double,
        ltcgGross: Double,
        stclAvailable: Double,
        ltclAvailable: Double
    ): CapitalGainsLossSetOffResult {
        val safeStcg = max(0.0, stcgGross)
        val safeLtcg = max(0.0, ltcgGross)
        val safeStcl = max(0.0, stclAvailable)
        val safeLtcl = max(0.0, ltclAvailable)

        // Step 1: Set off LTCL against LTCG first (Section 70(3))
        val ltclSetOffAgainstLtcg = min(safeLtcg, safeLtcl)
        val remainingLtcgAfterLtcl = safeLtcg - ltclSetOffAgainstLtcg
        val remainingLtclToCarryForward = safeLtcl - ltclSetOffAgainstLtcg

        // Step 2: Set off STCL against STCG first (Section 70(2))
        val stclSetOffAgainstStcg = min(safeStcg, safeStcl)
        val remainingStcg = safeStcg - stclSetOffAgainstStcg
        val remainingStcl = safeStcl - stclSetOffAgainstStcg

        // Step 3: If leftover STCL, set off against remaining LTCG (Section 70(2))
        val stclSetOffAgainstLtcg = min(remainingLtcgAfterLtcl, remainingStcl)
        val finalTaxableLtcg = remainingLtcgAfterLtcl - stclSetOffAgainstLtcg
        val remainingStclToCarryForward = remainingStcl - stclSetOffAgainstLtcg

        val statutoryRules = listOf(
            "Section 70(2): STCL of ₹${CurrencyFormatter.formatInr(stclSetOffAgainstStcg)} set off against STCG; ₹${CurrencyFormatter.formatInr(stclSetOffAgainstLtcg)} set off against LTCG.",
            "Section 70(3): LTCL of ₹${CurrencyFormatter.formatInr(ltclSetOffAgainstLtcg)} set off against LTCG. Note: LTCL cannot be set off against STCG.",
            "Section 74: Remaining unabsorbed losses (STCL: ₹${CurrencyFormatter.formatInr(remainingStclToCarryForward)}, LTCL: ₹${CurrencyFormatter.formatInr(remainingLtclToCarryForward)}) are eligible for carry-forward up to 8 Assessment Years."
        )

        return CapitalGainsLossSetOffResult(
            stcgGross = safeStcg,
            ltcgGross = safeLtcg,
            stclAvailable = safeStcl,
            ltclAvailable = safeLtcl,
            stclSetOffAgainstStcg = roundTo2Decimals(stclSetOffAgainstStcg),
            stclSetOffAgainstLtcg = roundTo2Decimals(stclSetOffAgainstLtcg),
            ltclSetOffAgainstLtcg = roundTo2Decimals(ltclSetOffAgainstLtcg),
            netTaxableStcg = roundTo2Decimals(remainingStcg),
            netTaxableLtcg = roundTo2Decimals(finalTaxableLtcg),
            carryForwardStcl = roundTo2Decimals(remainingStclToCarryForward),
            carryForwardLtcl = roundTo2Decimals(remainingLtclToCarryForward),
            statutoryRulesApplied = statutoryRules
        )
    }

    private fun roundTo2Decimals(value: Double): Double {
        return (value * 100.0).roundToLong() / 100.0
    }
}
