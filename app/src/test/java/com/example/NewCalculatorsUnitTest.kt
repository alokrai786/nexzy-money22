package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.model.GoldJewelleryCalculationInput
import com.example.model.GoldLoanCalculationInput
import com.example.model.GoldLoanRepaymentType
import com.example.model.GoldPurity
import com.example.model.MakingChargeType
import com.example.model.StockAverageCalculationInput
import com.example.model.StockPurchaseLot
import com.example.utils.GoldLoanCalculator
import com.example.utils.GoldRateAndJewelleryCalculator
import com.example.utils.PdfGenerator
import com.example.utils.PdfReportData
import com.example.utils.PdfReportItem
import com.example.utils.StockAverageCalculator
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], shadows = [com.example.shadows.ShadowPdfDocument::class])
class NewCalculatorsUnitTest {

    // -------------------------------------------------------------
    // 1. Gold Rate by City + Jewellery Making Charge Calculator Tests
    // -------------------------------------------------------------

    @Test
    fun `test gold jewellery price calculation with percentage making charge and statutory 3% GST`() {
        val input = GoldJewelleryCalculationInput(
            city = "Mumbai",
            purity = GoldPurity.K22,
            weightGrams = 16.0,
            ratePerGram = 7225.0,
            makingChargeType = MakingChargeType.PERCENTAGE,
            makingChargeValue = 14.0, // 14%
            wastagePercent = 2.5,     // 2.5%
            stonesAndHallmarkingCharge = 45.0,
            discountAmount = 0.0,
            gstRatePercent = 3.0,
            hallmarkingGstRatePercent = 3.0
        )

        val result = GoldRateAndJewelleryCalculator.calculateJewelleryPrice(input)

        // Pure gold base: 16 * 7225 = 115600
        assertEquals(115600.0, result.grossGoldValue, 0.01)

        // Making charge: 14% of 115600 = 16184
        assertEquals(16184.0, result.makingChargeAmount, 0.01)

        // Wastage: 2.5% of 115600 = 2890
        assertEquals(2890.0, result.wastageChargeAmount, 0.01)

        // Taxable: 115600 + 16184 + 2890 + 45 = 134719
        assertEquals(134719.0, result.taxableAmount, 0.01)

        // GST 3%: 134719 * 0.03 = 4041.57
        assertEquals(4041.57, result.totalGstAmount, 0.01)
        assertEquals(2020.785, result.cgstAmount, 0.01)
        assertEquals(2020.785, result.sgstAmount, 0.01)

        // Final price: 134719 + 4041.57 = 138760.57
        assertEquals(138760.57, result.finalPrice, 0.01)

        // Cost per gram: 138760.57 / 16 = 8672.535
        assertEquals(8672.535, result.costPerGram, 0.01)

        // Effective making %: (16184 + 2890) / 115600 * 100 = 16.5%
        assertEquals(16.5, result.effectiveMakingPercentage, 0.01)
    }

    @Test
    fun `test gold jewellery with per gram and flat making charge methods`() {
        // Per Gram Method: ₹600/gram on 10g
        val perGramInput = GoldJewelleryCalculationInput(
            city = "Delhi",
            purity = GoldPurity.K22,
            weightGrams = 10.0,
            ratePerGram = 7240.0,
            makingChargeType = MakingChargeType.PER_GRAM,
            makingChargeValue = 600.0,
            wastagePercent = 0.0,
            stonesAndHallmarkingCharge = 0.0,
            discountAmount = 0.0
        )
        val perGramResult = GoldRateAndJewelleryCalculator.calculateJewelleryPrice(perGramInput)
        assertEquals(6000.0, perGramResult.makingChargeAmount, 0.01)

        // Flat Amount Method: flat ₹4500
        val flatInput = perGramInput.copy(
            makingChargeType = MakingChargeType.FLAT_AMOUNT,
            makingChargeValue = 4500.0
        )
        val flatResult = GoldRateAndJewelleryCalculator.calculateJewelleryPrice(flatInput)
        assertEquals(4500.0, flatResult.makingChargeAmount, 0.01)
    }

    @Test
    fun `test gold jewellery discount deduction and 18K purity rate`() {
        val input = GoldJewelleryCalculationInput(
            city = "Bengaluru",
            purity = GoldPurity.K18,
            weightGrams = 20.0,
            ratePerGram = 5915.0,
            makingChargeType = MakingChargeType.PERCENTAGE,
            makingChargeValue = 18.0,
            wastagePercent = 2.0,
            stonesAndHallmarkingCharge = 12000.0, // Diamond stones
            discountAmount = 2500.0,             // Festive discount
            gstRatePercent = 3.0
        )

        val result = GoldRateAndJewelleryCalculator.calculateJewelleryPrice(input)
        assertTrue(result.discountAmount == 2500.0)
        assertTrue(result.taxableAmount == result.grossSubtotal - 2500.0)
        assertTrue(result.finalPrice > result.taxableAmount)
    }

    @Test
    fun `test city gold benchmark repository lookup and fallback`() {
        val mumbai = GoldRateAndJewelleryCalculator.getBenchmarkForCity("Mumbai")
        assertEquals(7880.0, mumbai.rate24KPerGram, 0.01)
        assertEquals(7225.0, mumbai.rate22KPerGram, 0.01)

        val chennai = GoldRateAndJewelleryCalculator.getBenchmarkForCity("Chennai")
        assertEquals(7920.0, chennai.rate24KPerGram, 0.01)

        // Fallback for unknown city returns default valid benchmark
        val fallback = GoldRateAndJewelleryCalculator.getBenchmarkForCity("UnknownTown")
        assertNotNull(fallback)
        assertTrue(fallback.rate22KPerGram > 0.0)
    }

    @Test
    fun `test jeweller quotation comparison`() {
        val inputA = GoldJewelleryCalculationInput(
            city = "Mumbai",
            purity = GoldPurity.K22,
            weightGrams = 25.0,
            ratePerGram = 7225.0,
            makingChargeType = MakingChargeType.PERCENTAGE,
            makingChargeValue = 16.0,
            wastagePercent = 3.0,
            discountAmount = 0.0
        )

        val inputB = inputA.copy(
            makingChargeValue = 10.0,
            wastagePercent = 1.5,
            discountAmount = 1000.0
        )

        val comparison = GoldRateAndJewelleryCalculator.compareJewellers(
            jewellerAName = "Brand Store",
            inputA = inputA,
            jewellerBName = "Local Artisan",
            inputB = inputB
        )

        assertEquals("Local Artisan", comparison.cheaperJeweller)
        assertTrue(comparison.priceDifference > 0.0)
        assertTrue(comparison.savingsPercentage > 0.0)
    }

    // -------------------------------------------------------------
    // 2. Stock Average Price + Profit/Loss Calculator Tests
    // -------------------------------------------------------------

    @Test
    fun `test stock weighted average purchase price and total cost with charges`() {
        val lots = listOf(
            StockPurchaseLot(id = "1", lotNumber = 1, pricePerShare = 500.0, quantity = 100, transactionCharges = 30.0),
            StockPurchaseLot(id = "2", lotNumber = 2, pricePerShare = 400.0, quantity = 200, transactionCharges = 50.0)
        )

        val input = StockAverageCalculationInput(
            lots = lots,
            currentMarketPrice = 480.0,
            simulatedSellingCharges = 20.0
        )

        val result = StockAverageCalculator.calculateStockAverage(input)

        // Total shares: 100 + 200 = 300
        assertEquals(300, result.totalShares)

        // Pure cost before charges: (100 * 500) + (200 * 400) = 50000 + 80000 = 130000
        assertEquals(130000.0, result.totalCostBeforeCharges, 0.01)

        // Pure weighted average: 130000 / 300 = 433.333
        assertEquals(433.333, result.weightedAveragePurchasePrice, 0.01)

        // Total charges: 30 + 50 = 80
        assertEquals(80.0, result.totalCharges, 0.01)

        // Invested capital: 130000 + 80 = 130080
        assertEquals(130080.0, result.totalInvestedCapital, 0.01)

        // Average cost with charges: 130080 / 300 = 433.60
        assertEquals(433.60, result.averageCostWithCharges, 0.01)

        // Current holding value: 300 * 480 = 144000
        assertEquals(144000.0, result.currentHoldingValue, 0.01)

        // Unrealized P&L: 144000 - 130080 = 13920
        assertEquals(13920.0, result.unrealizedProfitLoss, 0.01)
        assertTrue(result.isProfitable)

        // Unrealized P&L %: 13920 / 130080 * 100 = 10.701%
        assertEquals(10.701, result.unrealizedProfitLossPercent, 0.01)

        // Break-even selling price: (130080 + 20) / 300 = 433.666
        assertEquals(433.666, result.breakEvenSellingPrice, 0.01)
    }

    @Test
    fun `test stock partial sale exit simulation and realized P&L`() {
        val lots = listOf(
            StockPurchaseLot(id = "1", lotNumber = 1, pricePerShare = 100.0, quantity = 500, transactionCharges = 0.0)
        )

        val input = StockAverageCalculationInput(
            lots = lots,
            currentMarketPrice = 120.0,
            simulatedSaleQuantity = 200,
            simulatedSalePrice = 130.0,
            simulatedSellingCharges = 50.0
        )

        val result = StockAverageCalculator.calculateStockAverage(input)

        assertEquals(200, result.simulatedSaleQty)
        assertEquals(26000.0, result.grossSaleProceeds, 0.01)
        assertEquals(25950.0, result.netSaleProceeds, 0.01)

        // Cost basis for 200 shares @ 100 = 20000
        // Realized profit: 25950 - 20000 = 5950
        assertEquals(5950.0, result.realizedProfitLoss, 0.01)
    }

    @Test
    fun `test stock average handles empty lots and zero values without crashing`() {
        val emptyInput = StockAverageCalculationInput(
            lots = emptyList(),
            currentMarketPrice = 0.0
        )
        val result = StockAverageCalculator.calculateStockAverage(emptyInput)
        assertEquals(0, result.totalShares)
        assertEquals(0.0, result.weightedAveragePurchasePrice, 0.01)
        assertEquals(0.0, result.unrealizedProfitLoss, 0.01)
    }

    @Test
    fun `test statutory equity delivery charges calculation with Oct 2024 SEBI unified rates`() {
        // Turnover: 100 shares @ ₹1000 = ₹1,00,000
        val charges = StockAverageCalculator.estimateIndianTransactionCharges(
            pricePerShare = 1000.0,
            quantity = 100,
            flatBrokerage = 20.0
        )
        // Expected Breakdown:
        // Brokerage = ₹20.0
        // STT (0.1% under Finance Act 2024) = ₹100.0
        // Exchange fee (0.00297% NSE revised w.e.f. Oct 1, 2024) = ₹2.97
        // SEBI fee (₹10/crore) = ₹0.10
        // Stamp duty (0.015% buyer) = ₹15.00
        // GST (18% on ₹20 + ₹2.97 + ₹0.10 = ₹23.07) = ₹4.1526
        // Total = 20 + 100 + 2.97 + 0.10 + 15 + 4.1526 = 142.2226
        assertEquals(142.2226, charges, 0.01)
    }

    // -------------------------------------------------------------
    // 3. Gold Loan Eligibility + EMI Calculator Tests
    // -------------------------------------------------------------

    @Test
    fun `test gold loan eligibility and RBI 75% LTV ceiling enforcement`() {
        val input = GoldLoanCalculationInput(
            grossWeightGrams = 50.0,
            stoneDeductionGrams = 2.0, // Net 48g
            referenceGoldRatePerGram = 7200.0,
            purity = GoldPurity.K22,
            ltvPercent = 85.0, // User requested 85%, must be capped at 75%
            desiredLoanAmount = 300000.0,
            annualInterestRatePercent = 9.5,
            tenureMonths = 12
        )

        val result = GoldLoanCalculator.calculateGoldLoan(input)

        assertEquals(48.0, result.netGoldWeightGrams, 0.01)
        assertFalse(result.isRbiLtvCompliant) // Flagged because user requested > 75%

        // Collateral valuation: 48g * (7200 * 22/24) = 48 * 6600 = 316800
        assertEquals(316800.0, result.collateralValuation, 0.01)

        // Capped at 75% LTV: 316800 * 0.75 = 237600
        assertEquals(237600.0, result.maxEligibleLoanAmount, 0.01)

        // Approved loan is min(desired, maxEligible) = min(300000, 237600) = 237600
        assertEquals(237600.0, result.approvedLoanAmount, 0.01)
    }

    @Test
    fun `test gold loan repayment modes - EMI vs Bullet vs Interest Only`() {
        val baseInput = GoldLoanCalculationInput(
            grossWeightGrams = 100.0,
            stoneDeductionGrams = 0.0,
            referenceGoldRatePerGram = 6000.0,
            purity = GoldPurity.K24,
            ltvPercent = 75.0,
            desiredLoanAmount = 200000.0,
            annualInterestRatePercent = 12.0,
            tenureMonths = 12,
            processingFeePercent = 0.5
        )

        // 1. Regular EMI Mode
        val emiResult = GoldLoanCalculator.calculateGoldLoan(
            baseInput.copy(repaymentType = GoldLoanRepaymentType.REGULAR_EMI)
        )
        assertTrue(emiResult.monthlyInstallmentOrInterest > 0.0)
        assertTrue(emiResult.repaymentSchedule.size == 12)
        assertEquals(0.0, emiResult.repaymentSchedule.last().remainingBalance, 1.0)

        // 2. Bullet Repayment Mode (Lump sum at maturity)
        val bulletResult = GoldLoanCalculator.calculateGoldLoan(
            baseInput.copy(repaymentType = GoldLoanRepaymentType.BULLET_REPAYMENT)
        )
        assertEquals(0.0, bulletResult.monthlyInstallmentOrInterest, 0.01)
        // Simple interest: 200000 * 12% * 1 year = 24000
        assertEquals(24000.0, bulletResult.totalInterestPayable, 0.01)
        assertEquals(224000.0, bulletResult.totalRepaymentAmount, 0.01)

        // 3. Monthly Interest Only Mode
        val interestOnlyResult = GoldLoanCalculator.calculateGoldLoan(
            baseInput.copy(repaymentType = GoldLoanRepaymentType.MONTHLY_INTEREST_ONLY)
        )
        // Monthly interest: 200000 * (12%/12) = 2000 /mo
        assertEquals(2000.0, interestOnlyResult.monthlyInstallmentOrInterest, 0.01)
        assertEquals(24000.0, interestOnlyResult.totalInterestPayable, 0.01)
    }

    @Test
    fun `test gold loan lender scenario comparison`() {
        val bankInput = GoldLoanCalculationInput(
            desiredLoanAmount = 150000.0,
            annualInterestRatePercent = 9.25,
            tenureMonths = 12,
            processingFeePercent = 0.5
        )
        val nbfcInput = bankInput.copy(
            annualInterestRatePercent = 12.5,
            processingFeePercent = 1.0
        )

        val comparison = GoldLoanCalculator.compareLenderScenarios(
            lenderAName = "Public Sector Bank",
            inputA = bankInput,
            lenderBName = "Private NBFC",
            inputB = nbfcInput
        )

        assertEquals("Public Sector Bank", comparison.recommendedLender)
        assertTrue(comparison.netDifference > 0.0)
    }

    @Test
    fun `test gold loan bullet repayment compliance with RBI tenure and loan ceiling`() {
        // Compliant case: 12 months & ₹3,00,000 (<= 12M and <= ₹4 Lakhs)
        val compliantInput = GoldLoanCalculationInput(
            grossWeightGrams = 100.0,
            referenceGoldRatePerGram = 7000.0,
            purity = GoldPurity.K22,
            desiredLoanAmount = 300000.0,
            tenureMonths = 12,
            repaymentType = GoldLoanRepaymentType.BULLET_REPAYMENT
        )
        val compliantResult = GoldLoanCalculator.calculateGoldLoan(compliantInput)
        assertTrue(compliantResult.isRbiBulletCompliant)
        assertNull(compliantResult.bulletComplianceNote)

        // Non-compliant case: 18 months & ₹5,00,000 (> 12M and > ₹4 Lakhs)
        val nonCompliantInput = compliantInput.copy(
            desiredLoanAmount = 500000.0,
            tenureMonths = 18
        )
        val nonCompliantResult = GoldLoanCalculator.calculateGoldLoan(nonCompliantInput)
        assertFalse(nonCompliantResult.isRbiBulletCompliant)
        assertNotNull(nonCompliantResult.bulletComplianceNote)
    }

    // -------------------------------------------------------------
    // 4. PDF Generation & Branding Tests
    // -------------------------------------------------------------

    @Test
    fun `test PDF generation for new calculators with watermarks and branding`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val reportData = PdfReportData(
            calculatorTitle = "Gold Jewellery Making Charge Report",
            category = "Loans & Taxes",
            userEmail = "buyer@example.com",
            userMobile = "9876543210",
            summaryMetrics = listOf(
                PdfReportItem("Final Estimated Jewellery Price", "₹1,38,761", isHighlight = true),
                PdfReportItem("Pure Gold Base Value", "₹1,15,600"),
                PdfReportItem("Making Charges (14%)", "₹16,184"),
                PdfReportItem("Wastage / V/A (2.5%)", "₹2,890"),
                PdfReportItem("Statutory GST (3%)", "₹4,042")
            ),
            additionalNotes = listOf(
                "Benchmark quote for 22K in Mumbai.",
                "Statutory 3% GST applied under Indian tax code."
            ),
            tableHeaders = listOf("Component", "Amount (₹)", "Share (%)"),
            tableRows = listOf(
                listOf("Pure Gold Value", "₹1,15,600", "83.3%"),
                listOf("Making & Wastage", "₹19,074", "13.7%"),
                listOf("GST (3%)", "₹4,042", "2.9%")
            )
        )

        val result = PdfGenerator.generatePdf(context, reportData)
        assertTrue("generatePdf must succeed for new calculator report", result.isSuccess)
        val file: File? = result.getOrNull()
        assertNotNull(file)
        assertTrue(file!!.exists())
        assertTrue("File must be non-empty (> 1KB)", file.length() > 1024)
        assertTrue("Filename should contain calculator title", file.name.contains("Gold_Jewellery"))
    }
}
