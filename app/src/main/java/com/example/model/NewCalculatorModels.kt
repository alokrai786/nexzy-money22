package com.example.model

/**
 * -------------------------------------------------------------
 * 1. Gold Rate by City & Jewellery Making Charge Models
 * -------------------------------------------------------------
 */

enum class GoldPurity(
    val karats: Int,
    val purityFactor: Double,
    val displayName: String,
    val hallmarkingTag: String
) {
    K24(24, 1.0, "24K (99.9% Pure)", "BIS 999"),
    K22(22, 22.0 / 24.0, "22K (91.6% Hallmark)", "BIS 916"),
    K18(18, 18.0 / 24.0, "18K (75.0% Diamond)", "BIS 750"),
    K14(14, 14.0 / 24.0, "14K (58.5% Modern)", "BIS 585")
}

enum class MakingChargeType(val label: String) {
    PERCENTAGE("Percentage of Gold Value (%)"),
    PER_GRAM("Per Gram Charge (₹/gram)"),
    FLAT_AMOUNT("Flat Fixed Charge (₹)")
}

data class CityGoldBenchmark(
    val cityName: String,
    val stateName: String,
    val rate24KPerGram: Double,
    val rate22KPerGram: Double,
    val rate18KPerGram: Double,
    val rate14KPerGram: Double,
    val localPremiumPerGram: Double = 0.0,
    val lastUpdated: String = "26 Oct 2026, 09:30 AM IST",
    val source: String = "Indian Bullion and Jewellers Association (IBJA) City Reference Benchmark"
)

data class GoldJewelleryCalculationInput(
    val city: String,
    val purity: GoldPurity,
    val weightGrams: Double,
    val ratePerGram: Double,
    val isManualRate: Boolean = false,
    val makingChargeType: MakingChargeType = MakingChargeType.PERCENTAGE,
    val makingChargeValue: Double = 14.0,
    val wastagePercent: Double = 2.0,
    val stonesAndHallmarkingCharge: Double = 45.0, // Default ₹45 BIS Hallmarking fee
    val discountAmount: Double = 0.0,
    val gstRatePercent: Double = 3.0, // Statutory 3% GST on Gold Jewellery in India
    val isJobWork: Boolean = false, // Customer-supplied gold job work (making charges taxed at 5%)
    val hallmarkingFeePerPiece: Double = 45.0,
    val numberOfPieces: Int = 1,
    val hallmarkingGstRatePercent: Double = 18.0,
    val jobWorkGstRatePercent: Double = 5.0
)

data class GoldJewelleryCalculationResult(
    val grossGoldValue: Double,
    val makingChargeAmount: Double,
    val wastageChargeAmount: Double,
    val stonesAndHallmarkingCharge: Double,
    val grossSubtotal: Double,
    val discountAmount: Double,
    val taxableAmount: Double,
    val cgstAmount: Double,
    val sgstAmount: Double,
    val totalGstAmount: Double,
    val finalPrice: Double,
    val costPerGram: Double,
    val effectiveMakingPercentage: Double,
    val goldComponentPercentage: Double,
    val makingAndWastagePercentage: Double,
    val taxPercentage: Double,
    val goldGstAmount: Double = 0.0,
    val makingGstAmount: Double = 0.0,
    val hallmarkingGstAmount: Double = 0.0,
    val isJobWork: Boolean = false
)

data class JewellerComparisonResult(
    val jewellerAName: String,
    val jewellerBName: String,
    val jewellerAPrice: Double,
    val jewellerBPrice: Double,
    val priceDifference: Double,
    val cheaperJeweller: String,
    val savingsPercentage: Double
)

/**
 * -------------------------------------------------------------
 * 2. Stock Average Price + Profit/Loss Models
 * -------------------------------------------------------------
 */

data class StockPurchaseLot(
    val id: String,
    val lotNumber: Int,
    val date: String = "",
    val pricePerShare: Double,
    val quantity: Int,
    val transactionCharges: Double = 0.0
) {
    val totalLotCost: Double
        get() = (pricePerShare * quantity) + transactionCharges
}

data class StockAverageCalculationInput(
    val lots: List<StockPurchaseLot>,
    val currentMarketPrice: Double,
    val isCmpManual: Boolean = true,
    val simulatedSaleQuantity: Int? = null,
    val simulatedSalePrice: Double? = null,
    val simulatedSellingCharges: Double = 20.0
)

data class StockAverageCalculationResult(
    val totalShares: Int,
    val totalCostBeforeCharges: Double,
    val totalCharges: Double,
    val totalInvestedCapital: Double,
    val weightedAveragePurchasePrice: Double,
    val averageCostWithCharges: Double,
    val currentMarketPrice: Double,
    val currentHoldingValue: Double,
    val unrealizedProfitLoss: Double,
    val unrealizedProfitLossPercent: Double,
    val breakEvenSellingPrice: Double,
    val isProfitable: Boolean,
    // Realized simulation if sale inputs entered
    val simulatedSaleQty: Int = 0,
    val simulatedSalePrice: Double = 0.0,
    val grossSaleProceeds: Double = 0.0,
    val netSaleProceeds: Double = 0.0,
    val realizedProfitLoss: Double = 0.0,
    val realizedProfitLossPercent: Double = 0.0
)

/**
 * -------------------------------------------------------------
 * 3. Gold Loan Eligibility + EMI Calculator Models
 * -------------------------------------------------------------
 */

enum class GoldLoanRepaymentType(val label: String, val description: String) {
    REGULAR_EMI("Regular Monthly EMI", "Principal + Interest equated monthly installments over tenure"),
    BULLET_REPAYMENT("Bullet Repayment", "Lump sum principal + accumulated interest paid at maturity (RBI max 12 mo)"),
    MONTHLY_INTEREST_ONLY("Monthly Interest Only", "Pay interest monthly, principal repaid at end of tenure")
}

data class GoldLoanCalculationInput(
    val city: String = "All India Benchmark",
    val purity: GoldPurity = GoldPurity.K22,
    val grossWeightGrams: Double = 50.0,
    val stoneDeductionGrams: Double = 2.0,
    val referenceGoldRatePerGram: Double = 7600.0,
    val isManualRate: Boolean = false,
    val ltvPercent: Double = 75.0, // RBI regulatory cap is 75%
    val desiredLoanAmount: Double = 250000.0,
    val annualInterestRatePercent: Double = 9.5,
    val tenureMonths: Int = 12,
    val repaymentType: GoldLoanRepaymentType = GoldLoanRepaymentType.REGULAR_EMI,
    val processingFeePercent: Double = 0.5
)

data class GoldLoanRepaymentScheduleItem(
    val month: Int,
    val principalPaid: Double,
    val interestPaid: Double,
    val totalMonthlyPayment: Double,
    val remainingBalance: Double
)

data class GoldLoanCalculationResult(
    val grossGoldWeightGrams: Double,
    val netGoldWeightGrams: Double,
    val collateralValuation: Double,
    val maxEligibleLoanAmount: Double,
    val approvedLoanAmount: Double,
    val monthlyInstallmentOrInterest: Double,
    val totalInterestPayable: Double,
    val totalRepaymentAmount: Double,
    val processingFeeAmount: Double,
    val totalBorrowingCost: Double,
    val collateralSafetyMargin: Double,
    val effectiveLtvPercent: Double,
    val isRbiLtvCompliant: Boolean, // Must be <= 75.0%
    val isRbiBulletCompliant: Boolean = true, // Must be <= 12 months and <= ₹4 Lakhs for Bullet Repayment
    val bulletComplianceNote: String? = null,
    val processingFeeGstAmount: Double = 0.0,
    val repaymentSchedule: List<GoldLoanRepaymentScheduleItem> = emptyList()
)

data class LenderScenarioComparison(
    val lenderAName: String,
    val lenderBName: String,
    val lenderAEmi: Double,
    val lenderBEmi: Double,
    val lenderATotalCost: Double,
    val lenderBTotalCost: Double,
    val netDifference: Double,
    val recommendedLender: String
)
