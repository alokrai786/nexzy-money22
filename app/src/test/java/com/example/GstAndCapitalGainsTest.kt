package com.example

import com.example.model.*
import com.example.utils.CapitalGainsEngine
import com.example.utils.FinancialCalculators
import com.example.utils.GstEngine
import com.example.utils.NexzyRemoteConfig
import com.example.utils.GoldRateAndJewelleryCalculator
import com.example.utils.TaxSlabConfig
import java.math.BigDecimal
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
    // GOLDEN TESTS MANDATED BY SPECIFICATION
    // =========================================================================

    @Test
    fun `test golden GST exclusive 10000 at 18 percent`() {
        // ₹10,000 exclusive at 18%: GST ₹1,800, total ₹11,800 (CGST ₹900, SGST ₹900)
        val result = GstEngine.calculateGst(
            amount = BigDecimal("10000.00"),
            ratePercent = BigDecimal("18.00"),
            isGstInclusive = false,
            isInterState = false
        )
        println("GOLDEN TEST 1 [₹10,000 Exclusive @ 18%]: Taxable=${result.taxableAmountBd}, GST=${result.totalGstAmountBd}, Total=${result.finalTotalAmountBd}, CGST=${result.cgstBd}, SGST=${result.sgstBd}")
        assertEquals(BigDecimal("10000.00"), result.taxableAmountBd)
        assertEquals(BigDecimal("1800.00"), result.totalGstAmountBd)
        assertEquals(BigDecimal("11800.00"), result.finalTotalAmountBd)
        assertEquals(BigDecimal("900.00"), result.cgstBd)
        assertEquals(BigDecimal("900.00"), result.sgstBd)
    }

    @Test
    fun `test golden GST inclusive 11800 at 18 percent`() {
        // ₹11,800 inclusive at 18%: base ₹10,000, GST ₹1,800
        val result = GstEngine.calculateGst(
            amount = BigDecimal("11800.00"),
            ratePercent = BigDecimal("18.00"),
            isGstInclusive = true,
            isInterState = false
        )
        println("GOLDEN TEST 2 [₹11,800 Inclusive @ 18%]: Base=${result.taxableAmountBd}, GST=${result.totalGstAmountBd}, Gross=${result.finalTotalAmountBd}")
        assertEquals(BigDecimal("10000.00"), result.taxableAmountBd)
        assertEquals(BigDecimal("1800.00"), result.totalGstAmountBd)
        assertEquals(BigDecimal("11800.00"), result.finalTotalAmountBd)
    }

    @Test
    fun `test golden GST inclusive 10500 at 5 percent`() {
        // ₹10,500 inclusive at 5%: base ₹10,000, GST ₹500
        val result = GstEngine.calculateGst(
            amount = BigDecimal("10500.00"),
            ratePercent = BigDecimal("5.00"),
            isGstInclusive = true,
            isInterState = false
        )
        println("GOLDEN TEST 3 [₹10,500 Inclusive @ 5%]: Base=${result.taxableAmountBd}, GST=${result.totalGstAmountBd}, Gross=${result.finalTotalAmountBd}")
        assertEquals(BigDecimal("10000.00"), result.taxableAmountBd)
        assertEquals(BigDecimal("500.00"), result.totalGstAmountBd)
        assertEquals(BigDecimal("10500.00"), result.finalTotalAmountBd)
    }

    @Test
    fun `test golden GST exclusive 10000 at 40 percent luxury and sin goods`() {
        // ₹10,000 exclusive at 40%: GST ₹4,000, total ₹14,000
        val result = GstEngine.calculateGst(
            amount = BigDecimal("10000.00"),
            ratePercent = BigDecimal("40.00"),
            isGstInclusive = false,
            isInterState = false
        )
        println("GOLDEN TEST 4 [₹10,000 Exclusive @ 40%]: Base=${result.taxableAmountBd}, GST=${result.totalGstAmountBd}, Total=${result.finalTotalAmountBd}")
        assertEquals(BigDecimal("10000.00"), result.taxableAmountBd)
        assertEquals(BigDecimal("4000.00"), result.totalGstAmountBd)
        assertEquals(BigDecimal("14000.00"), result.finalTotalAmountBd)
        assertEquals(BigDecimal("2000.00"), result.cgstBd)
        assertEquals(BigDecimal("2000.00"), result.sgstBd)
    }

    @Test
    fun `test golden GST exclusive 10000 at 3 percent gold rate`() {
        // ₹10,000 exclusive at 3%: GST ₹300, total ₹10,300
        val result = GstEngine.calculateGst(
            amount = BigDecimal("10000.00"),
            ratePercent = BigDecimal("3.00"),
            isGstInclusive = false,
            isInterState = false
        )
        println("GOLDEN TEST 5 [₹10,000 Exclusive @ 3%]: Base=${result.taxableAmountBd}, GST=${result.totalGstAmountBd}, Total=${result.finalTotalAmountBd}")
        assertEquals(BigDecimal("10000.00"), result.taxableAmountBd)
        assertEquals(BigDecimal("300.00"), result.totalGstAmountBd)
        assertEquals(BigDecimal("10300.00"), result.finalTotalAmountBd)
        assertEquals(BigDecimal("150.00"), result.cgstBd)
        assertEquals(BigDecimal("150.00"), result.sgstBd)
    }

    @Test
    fun `test golden old slab before 22 Sep 2025 at 12 and 28 percent`() {
        // Old slab check with date before 22 Sep 2025: ₹10,000 at 12% = ₹1,200 and at 28% = ₹2,800
        val oldRates = NexzyRemoteConfig.getGstRatesForDate("2025-09-20")
        assertTrue(oldRates.contains(12.0))
        assertTrue(oldRates.contains(28.0))
        assertFalse(oldRates.contains(40.0))

        val result12 = GstEngine.calculateGst(
            amount = BigDecimal("10000.00"),
            ratePercent = BigDecimal("12.00"),
            isGstInclusive = false
        )
        println("GOLDEN TEST 6A [Old Slab ₹10,000 @ 12%]: GST=${result12.totalGstAmountBd}, Total=${result12.finalTotalAmountBd}")
        assertEquals(BigDecimal("1200.00"), result12.totalGstAmountBd)
        assertEquals(BigDecimal("11200.00"), result12.finalTotalAmountBd)

        val result28 = GstEngine.calculateGst(
            amount = BigDecimal("10000.00"),
            ratePercent = BigDecimal("28.00"),
            isGstInclusive = false
        )
        println("GOLDEN TEST 6B [Old Slab ₹10,000 @ 28%]: GST=${result28.totalGstAmountBd}, Total=${result28.finalTotalAmountBd}")
        assertEquals(BigDecimal("2800.00"), result28.totalGstAmountBd)
        assertEquals(BigDecimal("12800.00"), result28.finalTotalAmountBd)
    }

    @Test
    fun `test golden odd-paise case 1001 exclusive at 5 percent`() {
        // Odd-paise case: ₹1,001 exclusive at 5% (tax ₹50.05, CGST ₹25.03, SGST ₹25.02)
        val result = GstEngine.calculateGst(
            amount = BigDecimal("1001.00"),
            ratePercent = BigDecimal("5.00"),
            isGstInclusive = false,
            isInterState = false
        )
        println("GOLDEN TEST 7 [Odd-Paisa ₹1,001 @ 5%]: Tax=${result.totalGstAmountBd}, CGST=${result.cgstBd}, SGST=${result.sgstBd}")
        assertEquals(BigDecimal("50.05"), result.totalGstAmountBd)
        assertEquals(BigDecimal("25.03"), result.cgstBd)
        assertEquals(BigDecimal("25.02"), result.sgstBd)
        assertEquals(BigDecimal("1051.05"), result.finalTotalAmountBd)
        // Verify odd-paisa rule: CGST + SGST == total GST exactly to the paisa
        assertEquals(result.totalGstAmountBd, result.cgstBd.add(result.sgstBd))
    }

    @Test
    fun `test gold jewellery calculation with 18 percent hallmarking and job work`() {
        // 10 grams, 22K @ ₹7,225/g = ₹72,250 gold value.
        // Making charges = 10% = ₹7,225.
        // Wastage = 0%
        // Hallmarking fee = ₹45 with 18% GST = ₹8.10.
        val inputRetail = GoldJewelleryCalculationInput(
            city = "Mumbai",
            purity = GoldPurity.K22,
            weightGrams = 10.0,
            ratePerGram = 7225.0,
            makingChargeType = MakingChargeType.PERCENTAGE,
            makingChargeValue = 10.0,
            wastagePercent = 0.0,
            stonesAndHallmarkingCharge = 45.0,
            discountAmount = 0.0,
            gstRatePercent = 3.0,
            isJobWork = false,
            hallmarkingFeePerPiece = 45.0,
            numberOfPieces = 1,
            hallmarkingGstRatePercent = 18.0,
            jobWorkGstRatePercent = 5.0
        )
        val resultRetail = GoldRateAndJewelleryCalculator.calculateJewelleryPrice(inputRetail)
        // Retail: Gold ₹72,250 + Making ₹7,225 + Hallmark fee ₹45 + Gold GST ₹2,167.50 + Making GST ₹216.75 + Hallmark GST ₹8.10 = ₹81,912.35
        println("RETAIL BREAKDOWN: Gold=₹${resultRetail.grossGoldValue} + Making=₹${resultRetail.makingChargeAmount} + Hallmark=₹${resultRetail.stonesAndHallmarkingCharge} + Gold GST=₹${resultRetail.goldGstAmount} + Making GST=₹${resultRetail.makingGstAmount} + Hallmark GST=₹${resultRetail.hallmarkingGstAmount} -> Total=₹${resultRetail.finalPrice}")
        assertEquals(72250.0, resultRetail.grossGoldValue, 0.01)
        assertEquals(7225.0, resultRetail.makingChargeAmount, 0.01)
        assertEquals(45.0, resultRetail.stonesAndHallmarkingCharge, 0.01)
        assertEquals(2167.50, resultRetail.goldGstAmount, 0.01)
        assertEquals(216.75, resultRetail.makingGstAmount, 0.01)
        assertEquals(8.10, resultRetail.hallmarkingGstAmount, 0.01)
        assertEquals(2392.35, resultRetail.totalGstAmount, 0.01)
        assertEquals(81912.35, resultRetail.finalPrice, 0.01)

        // Job Work: Customer provides gold! Gold value ₹72,250 is shown separately and not payable.
        // Customer pays: Making ₹7,225 + Hallmark fee ₹45 + Making GST (5%) ₹361.25 + Hallmark GST (18%) ₹8.10 = ₹7,639.35
        val inputJobWork = inputRetail.copy(isJobWork = true)
        val resultJobWork = GoldRateAndJewelleryCalculator.calculateJewelleryPrice(inputJobWork)
        println("JOB WORK BREAKDOWN: Customer Gold=₹${resultJobWork.grossGoldValue} (Not Payable), Making=₹${resultJobWork.makingChargeAmount}, GST on Making=₹${resultJobWork.makingGstAmount}, Hallmark Fee=₹${resultJobWork.stonesAndHallmarkingCharge}, GST on Hallmark=₹${resultJobWork.hallmarkingGstAmount} -> Amount Payable=₹${resultJobWork.finalPrice}")
        assertEquals(72250.0, resultJobWork.grossGoldValue, 0.01)
        assertEquals(7225.0, resultJobWork.makingChargeAmount, 0.01)
        assertEquals(45.0, resultJobWork.stonesAndHallmarkingCharge, 0.01)
        assertEquals(0.0, resultJobWork.goldGstAmount, 0.01)
        assertEquals(361.25, resultJobWork.makingGstAmount, 0.01)
        assertEquals(8.10, resultJobWork.hallmarkingGstAmount, 0.01)
        assertEquals(369.35, resultJobWork.totalGstAmount, 0.01)
        assertEquals(7639.35, resultJobWork.finalPrice, 0.01)
    }

    @Test
    fun `test malformed or missing tax_config JSON falls back to statutory defaults`() {
        val config2026 = NexzyRemoteConfig.getTaxConfig("2026-27")
        assertNotNull(config2026)
        assertEquals(BigDecimal("75000.00"), config2026.standardDeductionNewRegime)
        assertEquals(BigDecimal("50000.00"), config2026.standardDeductionOldRegime)
        assertEquals(BigDecimal("1200000.00"), config2026.rebateLimitNewRegime87A)
        assertEquals(7, config2026.newRegimeSlabs.size)
        assertEquals(BigDecimal("4.0"), config2026.cessRatePercent)

        // Invalid financial year falls back gracefully
        val fallback = NexzyRemoteConfig.getTaxConfig("INVALID_YEAR_9999")
        assertNotNull(fallback)
        assertEquals(BigDecimal("75000.00"), fallback.standardDeductionNewRegime)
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
