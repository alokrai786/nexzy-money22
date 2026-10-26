package com.example.model

import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

enum class CalculatorCategory(val title: String) {
    ALL("All Calculators"),
    FAVORITES("★ Favorites"),
    INVESTING("Investing & Wealth"),
    LOANS_TAX("Loans & Taxes"),
    CAREER_GOALS("Career & Planning")
}

enum class CalculatorType(
    val id: String,
    val title: String,
    val shortDesc: String,
    val category: CalculatorCategory,
    val icon: ImageVector,
    val badge: String? = null
) {
    SIP(
        id = "sip",
        title = "SIP Calculator",
        shortDesc = "Calculate future wealth from regular monthly mutual fund investments.",
        category = CalculatorCategory.INVESTING,
        icon = Icons.Default.TrendingUp,
        badge = "Popular"
    ),
    CROREPATI_SIP(
        id = "crorepati_sip",
        title = "\"Crorepati\" SIP Calculator",
        shortDesc = "Calculate exact monthly SIP & timeline needed to build ₹1 Crore to ₹10 Crore wealth with step-up speedup.",
        category = CalculatorCategory.INVESTING,
        icon = Icons.Default.EmojiEvents,
        badge = "👑 Crore Milestone"
    ),
    SWP(
        id = "swp",
        title = "SWP (Systematic Withdrawal Plan)",
        shortDesc = "Model monthly passive income cashflows, total withdrawals & remaining corpus for retirement.",
        category = CalculatorCategory.INVESTING,
        icon = Icons.Default.Payments,
        badge = "🔥 Passive Income"
    ),
    STEP_UP_SIP(
        id = "step_up_sip",
        title = "Step-Up SIP Calculator",
        shortDesc = "Boost returns by increasing your monthly SIP amount each year as income rises.",
        category = CalculatorCategory.INVESTING,
        icon = Icons.Default.Timeline,
        badge = "High Growth"
    ),
    INCOME_TAX(
        id = "income_tax",
        title = "Income Tax Calculator",
        shortDesc = "Compare New vs Old Tax Regime for FY 2024-25 & 2025-26 with slabs & rebate.",
        category = CalculatorCategory.LOANS_TAX,
        icon = Icons.Default.ReceiptLong,
        badge = "FY 24-25 / 25-26"
    ),
    HRA(
        id = "hra",
        title = "HRA Exemption Calculator",
        shortDesc = "Find your tax-exempt House Rent Allowance under Section 10(13A).",
        category = CalculatorCategory.LOANS_TAX,
        icon = Icons.Default.Apartment,
        badge = "Tax Saving"
    ),
    CAPITAL_GAINS(
        id = "capital_gains",
        title = "Capital Gains Tax Calculator",
        shortDesc = "Calculate Budget 2024 LTCG & STCG on Equity, Mutual Funds & Property.",
        category = CalculatorCategory.LOANS_TAX,
        icon = Icons.Default.CurrencyExchange,
        badge = "Budget 2024"
    ),
    CRYPTO_TAX(
        id = "crypto_tax",
        title = "Crypto Tax Calculator",
        shortDesc = "Compute flat 30% tax + 1% TDS on Virtual Digital Assets (Section 115BBH).",
        category = CalculatorCategory.LOANS_TAX,
        icon = Icons.Default.MonetizationOn,
        badge = "Flat 30%"
    ),
    PERSONAL_LOAN(
        id = "personal_loan",
        title = "Personal Loan EMI Calculator",
        shortDesc = "Calculate monthly EMI, interest load, and total repayment for personal credit.",
        category = CalculatorCategory.LOANS_TAX,
        icon = Icons.Default.CreditCard
    ),
    CAR_LOAN(
        id = "car_loan",
        title = "Car Loan Calculator",
        shortDesc = "Compute monthly installments and total ownership interest on your vehicle loan.",
        category = CalculatorCategory.LOANS_TAX,
        icon = Icons.Default.DirectionsCar
    ),
    HOME_LOAN_EMI(
        id = "home_loan_emi",
        title = "Home Loan EMI Calculator",
        shortDesc = "Compute monthly EMI, total interest payable, and amortization breakdown.",
        category = CalculatorCategory.LOANS_TAX,
        icon = Icons.Default.Home
    ),
    LOAN_PREPAYMENT(
        id = "loan_prepayment",
        title = "Loan Prepayment Calculator",
        shortDesc = "See how much interest and tenure you save by prepaying principal early.",
        category = CalculatorCategory.LOANS_TAX,
        icon = Icons.Default.AccountBalance,
        badge = "Save Lakhs"
    ),
    RENT_VS_BUY(
        id = "rent_vs_buy",
        title = "Rent vs Buy Calculator",
        shortDesc = "Comprehensive wealth comparison between buying a home vs renting & investing.",
        category = CalculatorCategory.CAREER_GOALS,
        icon = Icons.Default.RealEstateAgent,
        badge = "Decision Maker"
    ),
    RULE_OF_72_114(
        id = "rule_72_114",
        title = "Rule of 72 / 114 / 144",
        shortDesc = "Instant estimation of how many years it takes to double or triple your money.",
        category = CalculatorCategory.INVESTING,
        icon = Icons.Default.FlashOn,
        badge = "Quick Math"
    ),
    NPS(
        id = "nps",
        title = "NPS Calculator",
        shortDesc = "National Pension System corpus & monthly pension estimation with 80CCD tax benefits.",
        category = CalculatorCategory.INVESTING,
        icon = Icons.Default.Elderly,
        badge = "Pension"
    ),
    EPF(
        id = "epf",
        title = "EPF Calculator",
        shortDesc = "Calculate Employee Provident Fund maturity corpus at 8.25% interest rate.",
        category = CalculatorCategory.INVESTING,
        icon = Icons.Default.Work,
        badge = "8.25% p.a."
    ),
    CAGR(
        id = "cagr",
        title = "CAGR Calculator",
        shortDesc = "Find the Compound Annual Growth Rate of your stock, mutual fund, or asset.",
        category = CalculatorCategory.INVESTING,
        icon = Icons.Default.Percent
    ),
    FD(
        id = "fd",
        title = "FD Calculator",
        shortDesc = "Determine maturity value and quarterly compounding interest for Fixed Deposits.",
        category = CalculatorCategory.INVESTING,
        icon = Icons.Default.Savings
    ),
    PPF(
        id = "ppf",
        title = "PPF Calculator",
        shortDesc = "Track tax-free compounding under Public Provident Fund at 7.1% interest.",
        category = CalculatorCategory.INVESTING,
        icon = Icons.Default.DateRange
    ),
    RETIREMENT(
        id = "retirement",
        title = "Retirement Calculator",
        shortDesc = "Estimate inflation-adjusted retirement corpus needed for financial independence.",
        category = CalculatorCategory.CAREER_GOALS,
        icon = Icons.Default.Assessment
    ),
    ONE_CRORE_GOAL(
        id = "one_crore",
        title = "₹1 Crore Goal Calculator",
        shortDesc = "Find exact monthly SIP required to reach the milestone of ₹1 Crore.",
        category = CalculatorCategory.CAREER_GOALS,
        icon = Icons.Default.EmojiEvents,
        badge = "Milestone"
    ),
    SALARY_HIKE(
        id = "salary_hike",
        title = "Salary Hike Calculator",
        shortDesc = "Calculate your revised CTC and realistic monthly in-hand bump after appraisal.",
        category = CalculatorCategory.CAREER_GOALS,
        icon = Icons.Default.Payments
    ),
    JOB_OFFER_COMPARE(
        id = "job_compare",
        title = "Job Offer Comparison",
        shortDesc = "Compare 2 job offers across fixed CTC, variable bonus, and monthly take-home.",
        category = CalculatorCategory.CAREER_GOALS,
        icon = Icons.Default.CompareArrows
    ),
    HEALTH_SCORE(
        id = "health_score",
        title = "Financial Health Score",
        shortDesc = "Get an explainable 0-100 score based on savings, EMI ratio & emergency buffer.",
        category = CalculatorCategory.CAREER_GOALS,
        icon = Icons.Default.HealthAndSafety,
        badge = "Transparent"
    ),
    SAVINGS_GOAL_TRACKER(
        id = "savings_goal_tracker",
        title = "Savings Goal Tracker",
        shortDesc = "Define financial targets (travel, home down payment) & track progress with your monthly savings rate.",
        category = CalculatorCategory.CAREER_GOALS,
        icon = Icons.Default.TrackChanges,
        badge = "🎯 Interactive"
    ),
    CURRENCY_CONVERTER(
        id = "currency_converter",
        title = "Currency Converter",
        shortDesc = "Quickly convert between major currencies (USD, EUR, GBP, AED, SGD, JPY, THB, etc.) and INR for travel planning & personal wealth tracking.",
        category = CalculatorCategory.INVESTING,
        icon = Icons.Default.CurrencyExchange,
        badge = "✈️ Forex & Trips"
    ),
    EMI_REMINDER(
        id = "emi_reminder",
        title = "EMI Payment Reminder & Calendar",
        shortDesc = "Schedule automated notifications for upcoming loan EMIs & track due dates in an interactive calendar view.",
        category = CalculatorCategory.LOANS_TAX,
        icon = Icons.Default.EventNote,
        badge = "🔔 Automated Alerts"
    ),
    FIRE_ENGINE(
        id = "fire_engine",
        title = "FIRE Number Engine",
        shortDesc = "Calculate Lean, Standard & Fat FIRE corpus, safe withdrawal rate (SWR), and timeline to early retirement.",
        category = CalculatorCategory.CAREER_GOALS,
        icon = Icons.Default.Whatshot,
        badge = "🔥 Early Retire"
    ),
    LOAN_SWITCH(
        id = "loan_switch",
        title = "Loan Switch & Balance Transfer",
        shortDesc = "Evaluate balance transfer to a lower interest rate bank with processing fees and breakeven payback period.",
        category = CalculatorCategory.LOANS_TAX,
        icon = Icons.Default.SwapHoriz,
        badge = "💡 Save Lakhs"
    ),
    GST(
        id = "gst",
        title = "GST Calculator",
        shortDesc = "Calculate Add/Remove GST, CGST, SGST, IGST and invoice breakdown for Goods & Services.",
        category = CalculatorCategory.LOANS_TAX,
        icon = Icons.Default.Receipt,
        badge = "CBIC Compliant"
    ),
    DEBT_AVALANCHE_SNOWBALL(
        id = "debt_avalanche_snowball",
        title = "Debt Avalanche vs Snowball",
        shortDesc = "Input multiple debts and compare repayment strategies to eliminate loans faster with interest savings.",
        category = CalculatorCategory.LOANS_TAX,
        icon = Icons.Default.PriceCheck,
        badge = "⚡ Debt Free"
    ),
    SAVED_PLANS(
        id = "saved_plans",
        title = "Saved Plans & Comparisons",
        shortDesc = "Locally persisted financial calculation scenarios from FIRE engine and Loan Switcher for offline comparison.",
        category = CalculatorCategory.CAREER_GOALS,
        icon = Icons.Default.BookmarkBorder,
        badge = "📁 Offline Saved"
    ),
    GOLD_JEWELLERY(
        id = "gold_jewellery",
        title = "Gold Jewellery & Making Charge",
        shortDesc = "Estimate jewellery price across Indian cities with 24K/22K rates, making charges, wastage (V/A) & 3% GST.",
        category = CalculatorCategory.LOANS_TAX,
        icon = Icons.Default.Diamond,
        badge = "✨ 3% GST"
    ),
    STOCK_AVERAGE(
        id = "stock_average",
        title = "Stock Average & P&L Calculator",
        shortDesc = "Calculate weighted average purchase price across multiple stock tranches, break-even price & net P&L.",
        category = CalculatorCategory.INVESTING,
        icon = Icons.Default.TrendingUp,
        badge = "📈 Multi-Lot"
    ),
    GOLD_LOAN(
        id = "gold_loan",
        title = "Gold Loan Eligibility & EMI",
        shortDesc = "Assess collateral valuation, RBI 75% LTV ceiling, monthly EMI and bullet repayment schedules.",
        category = CalculatorCategory.LOANS_TAX,
        icon = Icons.Default.AccountBalance,
        badge = "🏛️ RBI 75% LTV"
    )
}

// -------------------------------------------------------------
// Data classes for calculation results
// -------------------------------------------------------------

data class SipResult(
    val investedAmount: Double,
    val estReturns: Double,
    val totalValue: Double
)

data class StepUpSipResult(
    val totalInvested: Double,
    val estReturns: Double,
    val maturityValue: Double,
    val finalMonthlySip: Double
)

data class IncomeTaxResult(
    val taxableIncome: Double,
    val newRegimeTax: Double,
    val oldRegimeTax: Double,
    val recommendation: String,
    val taxSaved: Double
)

data class HraResult(
    val actualHra: Double,
    val exemptHra: Double,
    val taxableHra: Double,
    val approxTaxSaved: Double,
    val calculationCondition: String
)

data class CapitalGainsResult(
    val assetType: String,
    val buyPrice: Double,
    val sellPrice: Double,
    val totalGain: Double,
    val taxRatePercent: Double,
    val exemptionUsed: Double,
    val taxableGain: Double,
    val taxPayable: Double,
    val netPostTaxInHand: Double
)

data class CryptoTaxResult(
    val sellValue: Double,
    val buyCost: Double,
    val profit: Double,
    val flatTax30: Double,
    val cess4: Double,
    val tds1Percent: Double,
    val totalTaxPayable: Double,
    val netInHand: Double
)

data class PersonalLoanResult(
    val emi: Double,
    val totalInterest: Double,
    val totalPayment: Double,
    val processingFeeApprox: Double
)

data class CarLoanResult(
    val onRoadPrice: Double,
    val downPayment: Double,
    val loanAmount: Double,
    val emi: Double,
    val totalInterest: Double,
    val totalCostOfCar: Double
)

data class RentVsBuyResult(
    val buyingWealth: Double,
    val rentingWealth: Double,
    val wealthDifference: Double,
    val betterOption: String,
    val monthlyEmi: Double,
    val initialRent: Double,
    val futurePropertyValue: Double,
    val totalRentPaid: Double,
    val investedSipCorpus: Double
)

data class Rule72Result(
    val returnRate: Double,
    val yearsToDouble: Double,
    val yearsToTriple: Double,
    val yearsToQuadruple: Double,
    val benchmarkInfo: String
)

data class NpsResult(
    val totalInvested: Double,
    val expectedReturns: Double,
    val totalCorpusAt60: Double,
    val lumpSumWithdrawal: Double, // 60%
    val annuityInvested: Double,   // 40%
    val expectedMonthlyPension: Double
)

data class EpfResult(
    val employeeContribution: Double,
    val employerContribution: Double,
    val totalInterestEarned: Double,
    val finalMaturityCorpus: Double
)

data class CagrResult(
    val initialAmount: Double,
    val finalAmount: Double,
    val tenureYears: Double,
    val cagrPercent: Double,
    val absoluteReturnPercent: Double,
    val wealthMultiplier: Double
)

data class SalaryHikeResult(
    val newCtc: Double,
    val annualIncrement: Double,
    val approxCurrentMonthlyInHand: Double,
    val approxNewMonthlyInHand: Double,
    val monthlyIncrement: Double
)

data class EmiResult(
    val monthlyEmi: Double,
    val totalInterest: Double,
    val totalPayment: Double,
    val principalRatio: Float,
    val interestRatio: Float
)

data class PrepaymentResult(
    val originalEmi: Double,
    val originalTotalInterest: Double,
    val newTotalInterest: Double,
    val totalInterestSaved: Double,
    val originalTenureMonths: Int,
    val newTenureMonths: Int,
    val monthsSaved: Int
)

data class FdResult(
    val principal: Double,
    val interestEarned: Double,
    val maturityAmount: Double
)

data class CompoundInterestResult(
    val principal: Double,
    val annualRatePercent: Double,
    val tenureYears: Double,
    val compoundingFrequencyPerYear: Int,
    val futureValue: Double,
    val totalInterestEarned: Double
)

data class PpfResult(
    val totalDeposited: Double,
    val totalInterest: Double,
    val maturityAmount: Double
)

data class RetirementResult(
    val yearsToRetire: Int,
    val yearsInRetirement: Int,
    val futureMonthlyExpense: Double,
    val requiredCorpus: Double,
    val suggestedMonthlySavings: Double,
    val currentAge: Int = 30,
    val retirementAge: Int = 60,
    val monthlySavings: Double = 25000.0,
    val inflationRate: Double = 6.0,
    val futureAnnualExpense: Double = 0.0,
    val projectedAccumulatedCorpus: Double = 0.0,
    val totalInvested: Double = 0.0,
    val wealthGain: Double = 0.0,
    val corpusGapOrSurplus: Double = 0.0,
    val isOnTrack: Boolean = false,
    val readinessPercent: Double = 0.0,
    val additionalMonthlySavingsNeeded: Double = 0.0,
    val schedule: List<YearlyGrowthPoint> = emptyList()
)

data class OneCroreResult(
    val requiredMonthlySip: Double,
    val totalInvested: Double,
    val wealthGained: Double
)

data class SwpResult(
    val initialCorpus: Double,
    val monthlyWithdrawal: Double,
    val totalWithdrawn: Double,
    val finalRemainingCorpus: Double,
    val totalValueCreated: Double,
    val totalReturnsAccrued: Double,
    val isDepleted: Boolean,
    val depletionYear: Int? = null,
    val statusSummary: String
)

data class CrorepatiResult(
    val targetCorpus: Double,
    val targetYears: Int,
    val expectedReturnRate: Double,
    val requiredMonthlySip: Double,
    val totalInvested: Double,
    val wealthGained: Double,
    val wealthMultiplier: Double,
    val requiredSipWith10PercentStepUp: Double,
    val yearsSavedWithStepUp: Double
)

data class JobOfferComparisonResult(
    val offerAName: String,
    val offerBName: String,
    val offerAFixedMonthly: Double,
    val offerBFixedMonthly: Double,
    val monthlyDiff: Double,
    val betterOffer: String
)

data class HealthScoreBreakdown(
    val title: String,
    val score: Int,
    val maxScore: Int,
    val description: String,
    val statusText: String
)

data class HealthScoreResult(
    val overallScore: Int,
    val rating: String,
    val summary: String,
    val breakdowns: List<HealthScoreBreakdown>,
    val recommendations: List<String>
)

// -------------------------------------------------------------
// Recharts-style Chart Models: Growth & Amortization Schedules
// -------------------------------------------------------------

data class YearlyGrowthPoint(
    val year: Int,
    val yearLabel: String,
    val investedAmount: Double,
    val totalValue: Double,
    val returnsEarned: Double
)

data class YearlyAmortizationPoint(
    val year: Int,
    val yearLabel: String,
    val principalPaidYear: Double,
    val interestPaidYear: Double,
    val totalPrincipalPaidSoFar: Double,
    val totalInterestPaidSoFar: Double,
    val remainingBalance: Double
)

data class FireResult(
    val annualExpenses: Double,
    val leanFireCorpus: Double,
    val standardFireCorpus: Double,
    val fatFireCorpus: Double,
    val baristaFireCorpus: Double,
    val currentNetWorth: Double,
    val monthlySavings: Double,
    val projectedFireAge: Int,
    val yearsToFire: Double,
    val readinessPercent: Int,
    val requiredMonthlySavings: Double,
    val safeWithdrawalRate: Double,
    val monthlyIncomePostFire: Double,
    val isFireAchieved: Boolean,
    val yearlyGrowthSchedule: List<YearlyGrowthPoint> = emptyList()
)

data class LoanSwitchResult(
    val outstandingBalance: Double,
    val remainingTenureMonths: Int,
    val currentRatePercent: Double,
    val newRatePercent: Double,
    val currentMonthlyEmi: Double,
    val newMonthlyEmi: Double,
    val monthlyEmiSavings: Double,
    val currentTotalInterestRemaining: Double,
    val newTotalInterestRemaining: Double,
    val grossInterestSavings: Double,
    val processingFeeCost: Double,
    val otherSwitchingCharges: Double,
    val totalSwitchingCost: Double,
    val netLifetimeSavings: Double,
    val breakevenMonths: Int,
    val isSwitchRecommended: Boolean,
    val recommendationSummary: String,
    val alternativeTenureMonths: Int = 0,
    val tenureMonthsSaved: Int = 0
)


