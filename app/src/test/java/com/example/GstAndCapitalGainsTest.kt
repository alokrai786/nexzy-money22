package com.example

import com.example.model.*
import com.example.utils.CapitalGainsEngine
import com.example.utils.FinancialCalculators
import com.example.utils.GstEngine
import org.junit.Assert.*
import org.junit.Test

/**
 * Rigorous Unit Test Suite for:
 * 1. Phase 2: Goods & Services Tax (GST) Engine (CBIC Compliant)
 * 2. Phase 3: FY 2025–26 Statutory Capital Gains Engine (Finance Act 2024 & Income Tax Department)
 *
 * All expected values independently calculated and verified against official statutory provisions.
 */
class GstAndCapitalGainsTest {

    // =========================================================================
    // PHASE 2: GST CALCULATION TESTS
    // =========================================================================

    @Test
    fun `test exclusive GST 18 percent intra-state calculation`() {
        // Taxable Base: ₹1,00,000, Rate: 18%, Mode: Exclusive (Add GST), Intra-State
        val result = GstEngine.calculateGst(
            amount = 100_000.0,
            ratePercent = 18.0,
            isGstInclusive = false,
            isInterState = false
        )

        assertEquals(100_000.0, result.taxableAmount, 0.01)
        assertEquals(18_000.0, result.totalGstAmount, 0.01)
        assertEquals(9_000.0, result.cgst, 0.01)
        assertEquals(9_000.0, result.sgst, 0.01)
        assertEquals(0.0, result.igst, 0.01)
        assertEquals(118_000.0, result.finalTotalAmount, 0.01)
        assertEquals("18%", result.effectiveRateString)
        assertFalse(result.isInterState)
    }

    @Test
    fun `test exclusive GST 18 percent inter-state calculation`() {
        // Taxable Base: ₹1,00,000, Rate: 18%, Mode: Exclusive (Add GST), Inter-State
        val result = GstEngine.calculateGst(
            amount = 100_000.0,
            ratePercent = 18.0,
            isGstInclusive = false,
            isInterState = true
        )

        assertEquals(100_000.0, result.taxableAmount, 0.01)
        assertEquals(18_000.0, result.totalGstAmount, 0.01)
        assertEquals(0.0, result.cgst, 0.01)
        assertEquals(0.0, result.sgst, 0.01)
        assertEquals(18_000.0, result.igst, 0.01)
        assertEquals(118_000.0, result.finalTotalAmount, 0.01)
        assertTrue(result.isInterState)
    }

    @Test
    fun `test inclusive GST 18 percent intra-state calculation`() {
        // Gross Invoice: ₹1,18,000, Rate: 18%, Mode: Inclusive (Remove GST), Intra-State
        val result = GstEngine.calculateGst(
            amount = 118_000.0,
            ratePercent = 18.0,
            isGstInclusive = true,
            isInterState = false
        )

        assertEquals(100_000.0, result.taxableAmount, 0.01)
        assertEquals(18_000.0, result.totalGstAmount, 0.01)
        assertEquals(9_000.0, result.cgst, 0.01)
        assertEquals(9_000.0, result.sgst, 0.01)
        assertEquals(118_000.0, result.finalTotalAmount, 0.01)
    }

    @Test
    fun `test inclusive GST 5 percent essential goods calculation`() {
        // Gross Invoice: ₹10,500, Rate: 5%, Mode: Inclusive (Remove GST)
        val result = GstEngine.calculateGst(
            amount = 10_500.0,
            ratePercent = 5.0,
            isGstInclusive = true,
            isInterState = false
        )

        assertEquals(10_000.0, result.taxableAmount, 0.01)
        assertEquals(500.0, result.totalGstAmount, 0.01)
        assertEquals(250.0, result.cgst, 0.01)
        assertEquals(250.0, result.sgst, 0.01)
        assertEquals(10_500.0, result.finalTotalAmount, 0.01)
    }

    @Test
    fun `test custom rate for gold jewellery 3 percent`() {
        // Gold Base: ₹2,00,000, Rate: 3% (Custom), Exclusive
        val result = GstEngine.calculateGst(
            amount = 200_000.0,
            ratePercent = 3.0,
            isGstInclusive = false,
            isInterState = false
        )

        assertEquals(200_000.0, result.taxableAmount, 0.01)
        assertEquals(6_000.0, result.totalGstAmount, 0.01)
        assertEquals(3_000.0, result.cgst, 0.01)
        assertEquals(3_000.0, result.sgst, 0.01)
        assertEquals(206_000.0, result.finalTotalAmount, 0.01)
        assertEquals("3%", result.effectiveRateString)
    }

    @Test
    fun `test zero percent exempt goods and edge cases`() {
        // 0% rate: Taxable base should equal final amount with 0 GST
        val exempt = GstEngine.calculateGst(
            amount = 45_000.0,
            ratePercent = 0.0,
            isGstInclusive = false
        )
        assertEquals(45_000.0, exempt.taxableAmount, 0.01)
        assertEquals(0.0, exempt.totalGstAmount, 0.01)
        assertEquals(45_000.0, exempt.finalTotalAmount, 0.01)

        // Zero input amount
        val zero = GstEngine.calculateGst(
            amount = 0.0,
            ratePercent = 18.0,
            isGstInclusive = true
        )
        assertEquals(0.0, zero.taxableAmount, 0.01)
        assertEquals(0.0, zero.totalGstAmount, 0.01)
        assertEquals(0.0, zero.finalTotalAmount, 0.01)

        // Negative input amount safely handled as 0.0
        val negative = GstEngine.calculateGst(
            amount = -500.0,
            ratePercent = 18.0,
            isGstInclusive = false
        )
        assertEquals(0.0, negative.taxableAmount, 0.01)
        assertEquals(0.0, negative.totalGstAmount, 0.01)
    }

    @Test
    fun `test reverse charge mechanism RCM indicator and note generation`() {
        val rcmResult = GstEngine.calculateGst(
            amount = 50_000.0,
            ratePercent = 18.0,
            isGstInclusive = false,
            isInterState = false,
            reverseChargeApplicable = true
        )
        assertTrue(rcmResult.reverseChargeApplicable)
        assertTrue(rcmResult.statutoryNotes.any { it.contains("Reverse Charge Mechanism") })
    }

    // =========================================================================
    // PHASE 3: CAPITAL GAINS FY 2025–26 TESTS
    // =========================================================================

    @Test
    fun `test listed equity STCG Section 111A post 23-July-2024 at 20 percent`() {
        // Buy: ₹1,00,000, Sell: ₹2,50,000, Holding: 6 months (<= 12m)
        val result = CapitalGainsEngine.calculateCapitalGains(
            assetClass = CapitalGainsAssetClass.LISTED_EQUITY,
            buyPrice = 100_000.0,
            sellPrice = 250_000.0,
            holdingPeriodMonths = 6,
            transferDateBracket = TransferDateBracket.ON_OR_AFTER_23_JULY_2024
        )

        assertFalse(result.isLongTerm)
        assertEquals(150_000.0, result.grossGainOrLoss, 0.01)
        assertEquals(150_000.0, result.taxableGain, 0.01)
        assertEquals(0.0, result.exemptionSection112AUsed, 0.01)
        assertEquals(20.0, result.baseTaxRatePercent, 0.01)
        assertEquals(30_000.0, result.baseTaxPayable, 0.01) // 20% of 1,50,000
        assertEquals(1_200.0, result.cess4Percent, 0.01)    // 4% cess on 30,000
        assertEquals(31_200.0, result.totalTaxPayable, 0.01)
        assertEquals(218_800.0, result.netPostTaxInHand, 0.01) // 250,000 - 31,200
        assertEquals("Section 111A", result.statutorySection)
    }

    @Test
    fun `test listed equity LTCG Section 112A post 23-July-2024 with 1-25 Lakh exemption`() {
        // Buy: ₹5,00,000, Sell: ₹8,50,000, Holding: 24 months (> 12m)
        val result = CapitalGainsEngine.calculateCapitalGains(
            assetClass = CapitalGainsAssetClass.LISTED_EQUITY,
            buyPrice = 500_000.0,
            sellPrice = 850_000.0,
            holdingPeriodMonths = 24,
            transferDateBracket = TransferDateBracket.ON_OR_AFTER_23_JULY_2024
        )

        assertTrue(result.isLongTerm)
        assertEquals(350_000.0, result.grossGainOrLoss, 0.01)
        assertEquals(125_000.0, result.exemptionSection112AUsed, 0.01) // ₹1.25 Lakh exemption
        assertEquals(225_000.0, result.taxableGain, 0.01)             // 350,000 - 125,000
        assertEquals(12.5, result.baseTaxRatePercent, 0.01)
        assertEquals(28_125.0, result.baseTaxPayable, 0.01)           // 12.5% on 225,000
        assertEquals(1_125.0, result.cess4Percent, 0.01)              // 4% cess on 28,125
        assertEquals(29_250.0, result.totalTaxPayable, 0.01)
        assertEquals(820_750.0, result.netPostTaxInHand, 0.01)
        assertEquals("Section 112A", result.statutorySection)
    }

    @Test
    fun `test Section 55 2 ac grandfathering for equity bought before 31-Jan-2018`() {
        // Acquired: ₹2,00,000, FMV as on 31-Jan-2018: ₹4,00,000, Sold in 2024: ₹7,00,000
        // Grandfathered Cost = max(200000, min(400000, 700000)) = ₹4,00,000
        val grandfatheredCost = CapitalGainsEngine.calculateGrandfatheredCostEquity(
            actualBuyPrice = 200_000.0,
            fmvAsOn31Jan2018 = 400_000.0,
            salePrice = 700_000.0
        )
        assertEquals(400_000.0, grandfatheredCost, 0.01)

        val result = CapitalGainsEngine.calculateCapitalGains(
            assetClass = CapitalGainsAssetClass.LISTED_EQUITY,
            buyPrice = 200_000.0,
            sellPrice = 700_000.0,
            holdingPeriodMonths = 72,
            transferDateBracket = TransferDateBracket.ON_OR_AFTER_23_JULY_2024,
            fmvAsOn31Jan2018 = 400_000.0
        )

        assertEquals(400_000.0, result.grandfatheredCostUsed, 0.01)
        assertEquals(300_000.0, result.grossGainOrLoss, 0.01) // 700,000 - 400,000
        assertEquals(125_000.0, result.exemptionSection112AUsed, 0.01)
        assertEquals(175_000.0, result.taxableGain, 0.01)
        assertEquals(21_875.0, result.baseTaxPayable, 0.01)   // 12.5% of 175,000
        assertEquals(875.0, result.cess4Percent, 0.01)        // 4% cess on 21,875
        assertEquals(22_750.0, result.totalTaxPayable, 0.01)
    }

    @Test
    fun `test real estate grandfathering comparison Section 112 Proviso`() {
        // Property purchased in 2015-16 for ₹40 Lakh, Sold in 2024-25 for ₹75 Lakh
        // CII: 2015-16 = 254, 2024-25 = 363
        val comparison = CapitalGainsEngine.compareRealEstateGrandfathering(
            buyPrice = 4_000_000.0,
            sellPrice = 7_500_000.0,
            purchaseYear = "2015-16",
            saleYear = "2024-25",
            isResidentIndividualOrHuf = true
        )

        assertTrue(comparison.isEligibleForGrandfathering)
        assertEquals(254, comparison.purchaseCii)
        assertEquals(363, comparison.saleCii)

        // Method 1 (12.5% without indexation):
        // Gain: 75L - 40L = 35L. Tax: 35L * 0.125 * 1.04 = ₹4,55,000.00
        assertEquals(3_500_000.0, comparison.gainWithoutIndexation, 0.01)
        assertEquals(455_000.0, comparison.taxAt12Point5PercentWithoutIndexation, 0.01)

        // Method 2 (20% with indexation):
        // Indexed cost: 40L * 363 / 254 = 57,16,535.43
        // Gain: 75L - 57,16,535.43 = 17,83,464.57
        // Tax: 17,83,464.57 * 0.20 * 1.04 = ₹3,70,960.63
        assertTrue(comparison.gainWithIndexation < comparison.gainWithoutIndexation)
        assertTrue(comparison.taxAt20PercentWithIndexation < comparison.taxAt12Point5PercentWithoutIndexation)

        // Statutory Recommendation must pick the lower tax!
        assertEquals(comparison.taxAt20PercentWithIndexation, comparison.recommendedTaxAmount, 0.01)
        assertTrue(comparison.recommendedMethod.contains("20% with Indexation"))
        assertTrue(comparison.taxSavings > 80_000.0) // Saves ~₹84,039
    }

    @Test
    fun `test specified debt mutual funds under Section 50AA are always STCG`() {
        // Specified debt mutual funds (<= 35% equity) are ALWAYS STCG under Section 50AA
        // even if held for 36 months!
        val debtMfResult = CapitalGainsEngine.calculateCapitalGains(
            assetClass = CapitalGainsAssetClass.SPECIFIED_DEBT_MF,
            buyPrice = 300_000.0,
            sellPrice = 450_000.0,
            holdingPeriodMonths = 36,
            applicableSlabRatePercent = 30.0
        )

        assertFalse(debtMfResult.isLongTerm) // Mandated by Sec 50AA
        assertEquals("Section 50AA", debtMfResult.statutorySection)
        assertEquals(150_000.0, debtMfResult.taxableGain, 0.01)
        assertEquals(0.0, debtMfResult.exemptionSection112AUsed, 0.01)
        assertEquals(30.0, debtMfResult.baseTaxRatePercent, 0.01)
        assertEquals(45_000.0, debtMfResult.baseTaxPayable, 0.01)
        assertEquals(1_800.0, debtMfResult.cess4Percent, 0.01)
        assertEquals(46_800.0, debtMfResult.totalTaxPayable, 0.01)
    }

    @Test
    fun `test gold and jewellery 24 month threshold post-July 2024`() {
        // 18 months -> Short Term (Slab rate)
        val goldStcg = CapitalGainsEngine.calculateCapitalGains(
            assetClass = CapitalGainsAssetClass.GOLD_JEWELLERY,
            buyPrice = 200_000.0,
            sellPrice = 280_000.0,
            holdingPeriodMonths = 18,
            applicableSlabRatePercent = 30.0
        )
        assertFalse(goldStcg.isLongTerm)
        assertEquals(30.0, goldStcg.baseTaxRatePercent, 0.01)

        // 30 months -> Long Term (12.5% without indexation)
        val goldLtcg = CapitalGainsEngine.calculateCapitalGains(
            assetClass = CapitalGainsAssetClass.GOLD_JEWELLERY,
            buyPrice = 200_000.0,
            sellPrice = 350_000.0,
            holdingPeriodMonths = 30
        )
        assertTrue(goldLtcg.isLongTerm)
        assertEquals(12.5, goldLtcg.baseTaxRatePercent, 0.01)
        assertEquals(150_000.0, goldLtcg.taxableGain, 0.01)
        assertEquals(18_750.0, goldLtcg.baseTaxPayable, 0.01) // 12.5% on 150,000
        assertEquals(750.0, goldLtcg.cess4Percent, 0.01)
        assertEquals(19_500.0, goldLtcg.totalTaxPayable, 0.01)
    }

    @Test
    fun `test capital loss set-off and carry forward under Sections 70, 71 and 74`() {
        // Scenario 1: STCL can set off against STCG and LTCG; LTCL can only set off against LTCG
        // STCG = 1,00,000, LTCG = 2,00,000, STCL = 1,50,000, LTCL = 80,000
        val setOff1 = CapitalGainsEngine.calculateLossSetOff(
            stcgGross = 100_000.0,
            ltcgGross = 200_000.0,
            stclAvailable = 150_000.0,
            ltclAvailable = 80_000.0
        )

        assertEquals(100_000.0, setOff1.stclSetOffAgainstStcg, 0.01)
        assertEquals(50_000.0, setOff1.stclSetOffAgainstLtcg, 0.01)
        assertEquals(80_000.0, setOff1.ltclSetOffAgainstLtcg, 0.01)
        assertEquals(0.0, setOff1.netTaxableStcg, 0.01)
        assertEquals(70_000.0, setOff1.netTaxableLtcg, 0.01) // 200k - 80k LTCL - 50k STCL = 70k
        assertEquals(0.0, setOff1.carryForwardStcl, 0.01)
        assertEquals(0.0, setOff1.carryForwardLtcl, 0.01)

        // Scenario 2: Excess LTCL cannot set off against STCG
        // STCG = 1,00,000, LTCG = 50,000, STCL = 0, LTCL = 90,000
        val setOff2 = CapitalGainsEngine.calculateLossSetOff(
            stcgGross = 100_000.0,
            ltcgGross = 50_000.0,
            stclAvailable = 0.0,
            ltclAvailable = 90_000.0
        )

        assertEquals(50_000.0, setOff2.ltclSetOffAgainstLtcg, 0.01)
        assertEquals(100_000.0, setOff2.netTaxableStcg, 0.01) // Untouched! LTCL cannot offset STCG
        assertEquals(0.0, setOff2.netTaxableLtcg, 0.01)
        assertEquals(40_000.0, setOff2.carryForwardLtcl, 0.01) // 40k carried forward
    }

    @Test
    fun `test legacy calculateCapitalGains backward compatibility`() {
        // Ensure existing callers of FinancialCalculators.calculateCapitalGains continue to work identically
        val legacyEquity = FinancialCalculators.calculateCapitalGains(
            assetType = "Equity",
            buyPrice = 500_000.0,
            sellPrice = 850_000.0,
            holdingPeriodMonths = 18
        )
        assertEquals(350_000.0, legacyEquity.totalGain, 0.01)
        assertEquals(125_000.0, legacyEquity.exemptionUsed, 0.01)
        assertEquals(225_000.0, legacyEquity.taxableGain, 0.01)
        assertEquals(12.5, legacyEquity.taxRatePercent, 0.01)
        assertEquals(29_250.0, legacyEquity.taxPayable, 0.01)
    }
}
