package com.example.model

data class SpendingCategory(
    val name: String,
    val amount: Double,
    val percentOfTotal: Float,
    val colorHex: Long
)

data class FinancialDashboardState(
    // Income Overview
    val monthlyIncome: Double = 165_000.0,
    val previousMonthIncome: Double = 150_000.0,
    val incomeGrowthPercent: Double = 10.0,

    // Monthly Spending
    val essentialExpenses: Double = 42_000.0,
    val shoppingExpenses: Double = 14_500.0,
    val diningOutExpenses: Double = 9_500.0,
    val otherExpenses: Double = 6_000.0,

    // Portfolio
    val totalPortfolioValue: Double = 2_850_000.0,
    val equityAllocationPercent: Float = 0.65f, // 65%
    val debtAllocationPercent: Float = 0.25f,   // 25%
    val goldCashAllocationPercent: Float = 0.10f, // 10%

    // Savings Goal
    val goalName: String = "Dream Home Down-payment",
    val goalTargetAmount: Double = 2_500_000.0,
    val goalCurrentSaved: Double = 1_875_000.0,

    // Financial Health Inputs
    val emergencyFundSaved: Double = 450_000.0,
    val monthlyEmi: Double = 22_000.0,
    val hasHealthInsurance: Boolean = true,
    val hasTermInsurance: Boolean = true,

    // Portfolio Snapshot & Net Worth
    val totalAssets: Double = 6_890_000.0,
    val totalLiabilities: Double = 1_650_000.0,
    val equityAllocation: Float = 0.52f, // 52%
    val debtAllocation: Float = 0.24f,   // 24% (EPF, PPF, Bonds)
    val realEstateAllocation: Float = 0.14f, // 14% (Property equity)
    val goldAllocation: Float = 0.06f,   // 6% (SGB, Gold ETFs)
    val liquidCashAllocation: Float = 0.04f, // 4% (Emergency funds, savings)
    val annualizedGrowthRate: Double = 14.8 // 14.8% p.a.
) {
    val totalNetWorth: Double
        get() = (totalAssets - totalLiabilities).coerceAtLeast(0.0)

    val debtToAssetRatioPercent: Double
        get() = if (totalAssets > 0) (totalLiabilities / totalAssets) * 100.0 else 0.0
    val totalSpending: Double
        get() = essentialExpenses + shoppingExpenses + diningOutExpenses + otherExpenses

    val monthlySurplus: Double
        get() = monthlyIncome - totalSpending - monthlyEmi

    val savingsRatePercent: Double
        get() = if (monthlyIncome > 0) ((monthlySurplus) / monthlyIncome) * 100.0 else 0.0

    val goalProgressRatio: Float
        get() = if (goalTargetAmount > 0) (goalCurrentSaved / goalTargetAmount).toFloat().coerceIn(0f, 1f) else 0f

    val spendingCategories: List<SpendingCategory>
        get() {
            val total = totalSpending.coerceAtLeast(1.0)
            return listOf(
                SpendingCategory("Essentials (Rent, Bills)", essentialExpenses, (essentialExpenses / total).toFloat(), 0xFF10B981),
                SpendingCategory("Shopping & Lifestyle", shoppingExpenses, (shoppingExpenses / total).toFloat(), 0xFFA3E635),
                SpendingCategory("Dining & Outings", diningOutExpenses, (diningOutExpenses / total).toFloat(), 0xFF38BDF8),
                SpendingCategory("Misc & Utilities", otherExpenses, (otherExpenses / total).toFloat(), 0xFF818CF8)
            )
        }
}
