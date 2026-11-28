package com.example.model

import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

enum class CalculatorCategory(val title: String) {
    ALL("All Calculators"),
    FAVORITES("★ Favorites"),
    INVESTING("Investing & Wealth"),
    LOANS_TAX("Loans & Taxes"),
    GOLD("Gold"),
    CAREER_GOALS("Career & Planning")
}

/**
 * Maps a home group card category to an existing Material 3 theme color token
 * without defining any new colors.
 */
enum class HomeCategoryAccent {
    PRIMARY,
    SECONDARY,
    TERTIARY
}

/**
 * Registry-driven category grouping for Home screen group cards.
 * Every [CalculatorType] belongs to exactly one [HomeCalculatorCategory].
 */
enum class HomeCalculatorCategory(
    val title: String,
    val subtitle: String,
    val accent: HomeCategoryAccent,
    val sortOrder: Int
) {
    LOANS_EMI(
        title = "Loans & EMI",
        subtitle = "EMI, loans, balance transfer & debt payoff",
        accent = HomeCategoryAccent.PRIMARY,
        sortOrder = 1
    ),
    INVESTING_WEALTH(
        title = "Investing & Wealth",
        subtitle = "SIP, SWP, lumpsum, CAGR & wealth goals",
        accent = HomeCategoryAccent.SECONDARY,
        sortOrder = 2
    ),
    SAVINGS_DEPOSITS(
        title = "Savings & Deposits",
        subtitle = "FD, RD, PPF, SSY & pension schemes",
        accent = HomeCategoryAccent.TERTIARY,
        sortOrder = 3
    ),
    TAX_GST_SALARY(
        title = "Tax, GST & Salary",
        subtitle = "Tax, HRA, GST, CTC, EPF & gratuity",
        accent = HomeCategoryAccent.PRIMARY,
        sortOrder = 4
    ),
    STOCKS_TRADING(
        title = "Stocks & Trading",
        subtitle = "Average, P&L, brokerage & dividends",
        accent = HomeCategoryAccent.SECONDARY,
        sortOrder = 5
    ),
    EVERYDAY_TOOLS(
        title = "Everyday Tools",
        subtitle = "Forex & gold jewellery price tools",
        accent = HomeCategoryAccent.TERTIARY,
        sortOrder = 6
    ),
    MORE_TOOLS(
        title = "More Tools",
        subtitle = "Home buying, money score & saved plans",
        accent = HomeCategoryAccent.PRIMARY,
        sortOrder = 7
    )
}

/**
 * Unified 5-group Tools discovery taxonomy organizing all registered calculators
 * into user-friendly personal finance workflows.
 */
enum class ToolsGroupCategory(
    val title: String,
    val subtitle: String,
    val accent: HomeCategoryAccent,
    val sortOrder: Int
) {
    INVEST_GROW(
        title = "Invest & Grow",
        subtitle = "SIP, SWP, mutual funds, FDs, stocks & compounding",
        accent = HomeCategoryAccent.SECONDARY,
        sortOrder = 1
    ),
    LOANS_CREDIT(
        title = "Loans & Credit",
        subtitle = "Home, car & personal EMIs, prepay, switch & debt payoff",
        accent = HomeCategoryAccent.PRIMARY,
        sortOrder = 2
    ),
    SALARY_TAX(
        title = "Salary & Tax",
        subtitle = "CTC take-home, HRA, GST, capital gains, EPF & gratuity",
        accent = HomeCategoryAccent.PRIMARY,
        sortOrder = 3
    ),
    RETIREMENT_PLANNING(
        title = "Retirement & Financial Planning",
        subtitle = "Retirement, FIRE engine, NPS, goals, money score & plans",
        accent = HomeCategoryAccent.TERTIARY,
        sortOrder = 4
    ),
    GOLD_OTHER(
        title = "Gold & Other Tools",
        subtitle = "Gold jewellery pricing, forex & rent vs buy decisions",
        accent = HomeCategoryAccent.TERTIARY,
        sortOrder = 5
    )
}

/**
 * Approved Prompt 8C/8D 6-category Home & Calculators taxonomy organizing all 45 calculators
 * in exact product order without altering calculator IDs, formulas, or visibility gates.
 */
enum class ExploreCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: HomeCategoryAccent,
    val sortOrder: Int
) {
    GENZ_FINANCE(
        id = "genz_finance",
        title = "GenZ Finance",
        subtitle = "₹1 Cr goal, money score, forex & plans",
        icon = Icons.Default.AutoAwesome,
        accent = HomeCategoryAccent.PRIMARY,
        sortOrder = 1
    ),
    LOANS_EMI(
        id = "loans_emi",
        title = "Loans & EMI",
        subtitle = "Home, car, personal EMI, prepay & debt",
        icon = Icons.Default.AccountBalance,
        accent = HomeCategoryAccent.SECONDARY,
        sortOrder = 2
    ),
    SIP_MUTUAL_FUNDS(
        id = "sip_mutual_funds",
        title = "SIP & Mutual Funds",
        subtitle = "SIP, SWP, lumpsum, deposits & stocks",
        icon = Icons.Default.TrendingUp,
        accent = HomeCategoryAccent.PRIMARY,
        sortOrder = 3
    ),
    TAX_SALARY(
        id = "tax_salary",
        title = "Tax & Salary",
        subtitle = "Income tax, HRA, CTC, bonus & gratuity",
        icon = Icons.Default.ReceiptLong,
        accent = HomeCategoryAccent.TERTIARY,
        sortOrder = 4
    ),
    RETIREMENT_INSURANCE(
        id = "retirement_insurance",
        title = "Retirement & Insurance",
        subtitle = "Retirement, FIRE, NPS, EPF, PPF & SSY",
        icon = Icons.Default.Security,
        accent = HomeCategoryAccent.SECONDARY,
        sortOrder = 5
    ),
    BUSINESS_GST(
        id = "business_gst",
        title = "Business & GST",
        subtitle = "GST billing, brokerage & jewellery",
        icon = Icons.Default.Receipt,
        accent = HomeCategoryAccent.TERTIARY,
        sortOrder = 6
    )
}

enum class CalculatorType(
    val id: String,
    val title: String,
    val shortDesc: String,
    val category: CalculatorCategory,
    val icon: ImageVector,
    val badge: String? = null,
    val isGridCalculator: Boolean = true,
    /**
     * Stage 7.4 release containment gate.
     * Set to `false` to hide a calculator from all UI entry points and block navigation
     * without deleting formulas, enum constants, or persisted user history/plans/favorites.
     */
    val isReleaseEnabled: Boolean = true,
    val homeCategory: HomeCalculatorCategory,
    val shortName: String
) {
    SIP(
        id = "sip",
        title = "SIP",
        shortDesc = "Systematic Investment Plan with regular, step-up & goal modes.",
        category = CalculatorCategory.INVESTING,
        icon = Icons.Default.TrendingUp,
        badge = "Popular",
        isGridCalculator = true,
        homeCategory = HomeCalculatorCategory.INVESTING_WEALTH,
        shortName = "SIP"
    ),
    CROREPATI_SIP(
        id = "crorepati_sip",
        title = "SIP Goal",
        shortDesc = "Calculate monthly SIP & timeline needed to build ₹1 Crore to ₹10 Crore wealth.",
        category = CalculatorCategory.INVESTING,
        icon = Icons.Default.EmojiEvents,
        badge = "👑 Crore Milestone",
        isGridCalculator = false,
        homeCategory = HomeCalculatorCategory.INVESTING_WEALTH,
        shortName = "SIP Goal"
    ),
    SWP(
        id = "swp",
        title = "SWP",
        shortDesc = "Systematic Withdrawal Plan for monthly passive retirement cashflow.",
        category = CalculatorCategory.INVESTING,
        icon = Icons.Default.Payments,
        badge = "🔥 Passive Income",
        isGridCalculator = true,
        homeCategory = HomeCalculatorCategory.INVESTING_WEALTH,
        shortName = "SWP"
    ),
    STEP_UP_SIP(
        id = "step_up_sip",
        title = "Step-Up SIP",
        shortDesc = "Boost returns by increasing your monthly SIP amount each year.",
        category = CalculatorCategory.INVESTING,
        icon = Icons.Default.Timeline,
        badge = "High Growth",
        isGridCalculator = false,
        homeCategory = HomeCalculatorCategory.INVESTING_WEALTH,
        shortName = "Step-Up SIP"
    ),
    INCOME_TAX(
        id = "income_tax",
        title = "Income Tax",
        shortDesc = "FY 2026-27 New vs Old regime slabs, 87A rebate, surcharge & tax-saving ideas.",
        category = CalculatorCategory.LOANS_TAX,
        icon = Icons.Default.ReceiptLong,
        badge = "FY 2026-27",
        isGridCalculator = true,
        isReleaseEnabled = true,
        homeCategory = HomeCalculatorCategory.TAX_GST_SALARY,
        shortName = "Income Tax"
    ),
    HRA(
        id = "hra",
        title = "HRA",
        shortDesc = "Section 10(13A) tax exemption & rent relief.",
        category = CalculatorCategory.LOANS_TAX,
        icon = Icons.Default.Apartment,
        badge = "Tax Saving",
        isGridCalculator = true,
        homeCategory = HomeCalculatorCategory.TAX_GST_SALARY,
        shortName = "HRA"
    ),
    CAPITAL_GAINS(
        id = "capital_gains",
        title = "Cap Gains",
        shortDesc = "FY 2026-27 LTCG & STCG for stocks, property & crypto.",
        category = CalculatorCategory.LOANS_TAX,
        icon = Icons.Default.CurrencyExchange,
        badge = "LTCG / STCG",
        isGridCalculator = true,
        homeCategory = HomeCalculatorCategory.TAX_GST_SALARY,
        shortName = "Cap Gains"
    ),
    CRYPTO_TAX(
        id = "crypto_tax",
        title = "Crypto Tax",
        shortDesc = "Flat 30% tax & 1% TDS on virtual digital assets.",
        category = CalculatorCategory.LOANS_TAX,
        icon = Icons.Default.MonetizationOn,
        badge = "Flat 30%",
        isGridCalculator = false,
        homeCategory = HomeCalculatorCategory.TAX_GST_SALARY,
        shortName = "Crypto Tax"
    ),
    PERSONAL_LOAN(
        id = "personal_loan",
        title = "Personal Loan",
        shortDesc = "Personal credit EMI, interest load & repayment.",
        category = CalculatorCategory.LOANS_TAX,
        icon = Icons.Default.CreditCard,
        isGridCalculator = false,
        homeCategory = HomeCalculatorCategory.LOANS_EMI,
        shortName = "Personal Loan"
    ),
    CAR_LOAN(
        id = "car_loan",
        title = "Car Loan",
        shortDesc = "Vehicle loan installments & interest breakdown.",
        category = CalculatorCategory.LOANS_TAX,
        icon = Icons.Default.DirectionsCar,
        isGridCalculator = false,
        homeCategory = HomeCalculatorCategory.LOANS_EMI,
        shortName = "Car Loan"
    ),
    HOME_LOAN_EMI(
        id = "home_loan_emi",
        title = "Loan EMI",
        shortDesc = "Home, Personal, Car & Education EMI + Prepay saver.",
        category = CalculatorCategory.LOANS_TAX,
        icon = Icons.Default.Home,
        badge = "All Loans",
        isGridCalculator = true,
        homeCategory = HomeCalculatorCategory.LOANS_EMI,
        shortName = "Loan EMI"
    ),
    LOAN_PREPAYMENT(
        id = "loan_prepayment",
        title = "Prepay Saver",
        shortDesc = "Reduce loan tenure and save interest via prepayment.",
        category = CalculatorCategory.LOANS_TAX,
        icon = Icons.Default.AccountBalance,
        badge = "Save Lakhs",
        isGridCalculator = false,
        homeCategory = HomeCalculatorCategory.LOANS_EMI,
        shortName = "Prepay Saver"
    ),
    RENT_VS_BUY(
        id = "rent_vs_buy",
        title = "Rent or Buy?",
        shortDesc = "Real estate purchase vs renting & investing wealth.",
        category = CalculatorCategory.CAREER_GOALS,
        icon = Icons.Default.RealEstateAgent,
        badge = "Decision Maker",
        isGridCalculator = true,
        homeCategory = HomeCalculatorCategory.MORE_TOOLS,
        shortName = "Rent vs Buy"
    ),
    RULE_OF_72_114(
        id = "rule_72_114",
        title = "Double Money",
        shortDesc = "Rule of 72, 114 & 144 doubling time estimator.",
        category = CalculatorCategory.INVESTING,
        icon = Icons.Default.FlashOn,
        badge = "Quick Math",
        isGridCalculator = false,
        homeCategory = HomeCalculatorCategory.INVESTING_WEALTH,
        shortName = "Double Money"
    ),
    NPS(
        id = "nps",
        title = "NPS",
        shortDesc = "National Pension System corpus & 80CCD tax benefits.",
        category = CalculatorCategory.INVESTING,
        icon = Icons.Default.Elderly,
        badge = "Pension",
        isGridCalculator = true,
        homeCategory = HomeCalculatorCategory.SAVINGS_DEPOSITS,
        shortName = "NPS"
    ),
    EPF(
        id = "epf",
        title = "EPF",
        shortDesc = "Employee Provident Fund maturity corpus at 8.25%.",
        category = CalculatorCategory.INVESTING,
        icon = Icons.Default.Work,
        badge = "8.25% p.a.",
        isGridCalculator = true,
        homeCategory = HomeCalculatorCategory.TAX_GST_SALARY,
        shortName = "EPF"
    ),
    CAGR(
        id = "cagr",
        title = "CAGR",
        shortDesc = "Compound annual growth rate of your assets.",
        category = CalculatorCategory.INVESTING,
        icon = Icons.Default.Percent,
        isGridCalculator = true,
        homeCategory = HomeCalculatorCategory.INVESTING_WEALTH,
        shortName = "CAGR"
    ),
    FD(
        id = "fd",
        title = "Bank Deposits",
        shortDesc = "Fixed Deposit & Recurring Deposit quarterly returns.",
        category = CalculatorCategory.INVESTING,
        icon = Icons.Default.Savings,
        badge = "FD & RD",
        isGridCalculator = true,
        homeCategory = HomeCalculatorCategory.SAVINGS_DEPOSITS,
        shortName = "FD Deposit"
    ),
    PPF(
        id = "ppf",
        title = "PPF",
        shortDesc = "Public Provident Fund tax-free compounding at 7.1%.",
        category = CalculatorCategory.INVESTING,
        icon = Icons.Default.DateRange,
        isGridCalculator = true,
        homeCategory = HomeCalculatorCategory.SAVINGS_DEPOSITS,
        shortName = "PPF"
    ),
    RETIREMENT(
        id = "retirement",
        title = "Retire",
        shortDesc = "Corpus targets & Lean, Standard, Fat FIRE planner.",
        category = CalculatorCategory.CAREER_GOALS,
        icon = Icons.Default.Assessment,
        badge = "FIRE Ready",
        isGridCalculator = true,
        homeCategory = HomeCalculatorCategory.INVESTING_WEALTH,
        shortName = "Retirement"
    ),
    ONE_CRORE_GOAL(
        id = "one_crore",
        title = "Goals",
        shortDesc = "Find exact monthly SIP required to reach ₹1 Crore.",
        category = CalculatorCategory.CAREER_GOALS,
        icon = Icons.Default.EmojiEvents,
        badge = "Milestone",
        isGridCalculator = false,
        homeCategory = HomeCalculatorCategory.INVESTING_WEALTH,
        shortName = "₹1 Cr Goal"
    ),
    SALARY_HIKE(
        id = "salary_hike",
        title = "Salary Hike",
        shortDesc = "Calculate revised CTC and monthly take-home bump.",
        category = CalculatorCategory.CAREER_GOALS,
        icon = Icons.Default.Payments,
        isGridCalculator = false,
        homeCategory = HomeCalculatorCategory.TAX_GST_SALARY,
        shortName = "Salary Hike"
    ),
    JOB_OFFER_COMPARE(
        id = "job_compare",
        title = "Compare Offers",
        shortDesc = "Compare 2 job offers across fixed CTC, bonus & take-home.",
        category = CalculatorCategory.CAREER_GOALS,
        icon = Icons.Default.CompareArrows,
        isGridCalculator = true,
        homeCategory = HomeCalculatorCategory.TAX_GST_SALARY,
        shortName = "Compare Offers"
    ),
    HEALTH_SCORE(
        id = "health_score",
        title = "Money Score",
        shortDesc = "Financial health score 0-100 across 5 pillars.",
        category = CalculatorCategory.CAREER_GOALS,
        icon = Icons.Default.HealthAndSafety,
        badge = "Transparent",
        isGridCalculator = true,
        homeCategory = HomeCalculatorCategory.MORE_TOOLS,
        shortName = "Money Score"
    ),
    SAVINGS_GOAL_TRACKER(
        id = "savings_goal_tracker",
        title = "Goals",
        shortDesc = "Target milestone savings tracker & roadmap.",
        category = CalculatorCategory.CAREER_GOALS,
        icon = Icons.Default.TrackChanges,
        badge = "🎯 Interactive",
        isGridCalculator = true,
        homeCategory = HomeCalculatorCategory.INVESTING_WEALTH,
        shortName = "Goal Tracker"
    ),
    CURRENCY_CONVERTER(
        id = "currency_converter",
        title = "Forex",
        shortDesc = "Indicative currency converter & trip budget.",
        category = CalculatorCategory.INVESTING,
        icon = Icons.Default.CurrencyExchange,
        badge = "✈️ Forex & Trips",
        isGridCalculator = true,
        homeCategory = HomeCalculatorCategory.EVERYDAY_TOOLS,
        shortName = "Forex"
    ),
    EMI_REMINDER(
        id = "emi_reminder",
        title = "EMI Reminder",
        shortDesc = "Schedule automated notifications for upcoming loan EMIs.",
        category = CalculatorCategory.LOANS_TAX,
        icon = Icons.Default.EventNote,
        badge = "🔔 Automated Alerts",
        isGridCalculator = false,
        homeCategory = HomeCalculatorCategory.LOANS_EMI,
        shortName = "EMI Reminder"
    ),
    FIRE_ENGINE(
        id = "fire_engine",
        title = "FIRE Engine",
        shortDesc = "Lean, Standard & Fat FIRE corpus and safe withdrawal rate.",
        category = CalculatorCategory.CAREER_GOALS,
        icon = Icons.Default.Whatshot,
        badge = "🔥 Early Retire",
        isGridCalculator = false,
        homeCategory = HomeCalculatorCategory.INVESTING_WEALTH,
        shortName = "FIRE Number"
    ),
    LOAN_SWITCH(
        id = "loan_switch",
        title = "Switch & Save",
        shortDesc = "Compare bank balance transfer savings and fees.",
        category = CalculatorCategory.LOANS_TAX,
        icon = Icons.Default.SwapHoriz,
        badge = "💡 Save Lakhs",
        isGridCalculator = true,
        homeCategory = HomeCalculatorCategory.LOANS_EMI,
        shortName = "Loan Switch"
    ),
    GST(
        id = "gst",
        title = "GST",
        shortDesc = "Add/Remove GST with CGST, SGST & IGST breakdown.",
        category = CalculatorCategory.LOANS_TAX,
        icon = Icons.Default.Receipt,
        badge = "CBIC Compliant",
        isGridCalculator = true,
        homeCategory = HomeCalculatorCategory.TAX_GST_SALARY,
        shortName = "GST"
    ),
    DEBT_AVALANCHE_SNOWBALL(
        id = "debt_avalanche_snowball",
        title = "Debt Free",
        shortDesc = "Avalanche vs Snowball debt payoff strategy.",
        category = CalculatorCategory.LOANS_TAX,
        icon = Icons.Default.PriceCheck,
        badge = "⚡ Debt Free",
        isGridCalculator = true,
        homeCategory = HomeCalculatorCategory.LOANS_EMI,
        shortName = "Debt Snowball"
    ),
    SAVED_PLANS(
        id = "saved_plans",
        title = "Saved Plans",
        shortDesc = "Locally persisted financial calculation scenarios for offline comparison.",
        category = CalculatorCategory.CAREER_GOALS,
        icon = Icons.Default.BookmarkBorder,
        badge = "📁 Offline Saved",
        isGridCalculator = false,
        homeCategory = HomeCalculatorCategory.MORE_TOOLS,
        shortName = "Saved Plans"
    ),
    GOLD_JEWELLERY(
        id = "gold_jewellery",
        title = "Jewellery Cost",
        shortDesc = "Live gold rate, making charges, wastage & 3% GST.",
        category = CalculatorCategory.GOLD,
        icon = Icons.Default.Diamond,
        badge = "✨ 3% GST",
        isGridCalculator = true,
        homeCategory = HomeCalculatorCategory.EVERYDAY_TOOLS,
        shortName = "Jewellery Cost"
    ),
    STOCK_AVERAGE(
        id = "stock_average",
        title = "Stock Average",
        shortDesc = "Multi-lot purchase averaging, break-even target & P&L.",
        category = CalculatorCategory.INVESTING,
        icon = Icons.Default.TrendingUp,
        badge = "📈 Multi-Lot",
        isGridCalculator = true,
        homeCategory = HomeCalculatorCategory.STOCKS_TRADING,
        shortName = "Stock Average"
    ),
    GOLD_LOAN(
        id = "gold_loan",
        title = "Gold Loan",
        shortDesc = "RBI 75% LTV eligibility, interest load & EMI.",
        category = CalculatorCategory.GOLD,
        icon = Icons.Default.AccountBalance,
        badge = "🏛️ RBI 75% LTV",
        isGridCalculator = true,
        homeCategory = HomeCalculatorCategory.LOANS_EMI,
        shortName = "Gold Loan"
    ),
    LUMPSUM(
        id = "lumpsum",
        title = "Lumpsum",
        shortDesc = "Mutual fund compounding, inflation & doubling time.",
        category = CalculatorCategory.INVESTING,
        icon = Icons.Default.TrendingUp,
        badge = "MF Lumpsum",
        isGridCalculator = true,
        homeCategory = HomeCalculatorCategory.INVESTING_WEALTH,
        shortName = "Lumpsum"
    ),
    CTC_INHAND(
        id = "ctc_inhand",
        title = "In-Hand Salary",
        shortDesc = "CTC to monthly take-home salary & hike comparison.",
        category = CalculatorCategory.CAREER_GOALS,
        icon = Icons.Default.Payments,
        badge = "Take-Home",
        isGridCalculator = true,
        homeCategory = HomeCalculatorCategory.TAX_GST_SALARY,
        shortName = "In-Hand Pay"
    ),
    RD(
        id = "rd",
        title = "RD",
        shortDesc = "Recurring Deposit quarterly compounding returns.",
        category = CalculatorCategory.INVESTING,
        icon = Icons.Default.Savings,
        badge = "Quarterly Compounding",
        isGridCalculator = false,
        homeCategory = HomeCalculatorCategory.SAVINGS_DEPOSITS,
        shortName = "RD Deposit"
    ),
    SSY(
        id = "ssy",
        title = "Sukanya (SSY)",
        shortDesc = "8.2% tax-free girl child savings scheme & maturity.",
        category = CalculatorCategory.INVESTING,
        icon = Icons.Default.ChildCare,
        badge = "8.2% Tax-Free",
        isGridCalculator = true,
        homeCategory = HomeCalculatorCategory.SAVINGS_DEPOSITS,
        shortName = "Sukanya SSY"
    ),
    GRATUITY(
        id = "gratuity",
        title = "Gratuity",
        shortDesc = "15/26 days statutory payout under Gratuity Act 1972.",
        category = CalculatorCategory.CAREER_GOALS,
        icon = Icons.Default.AccountBalance,
        badge = "₹20L Tax Free",
        isGridCalculator = true,
        homeCategory = HomeCalculatorCategory.TAX_GST_SALARY,
        shortName = "Gratuity"
    ),
    NPS_VATSALYA(
        id = "nps_vatsalya",
        title = "NPS Vatsalya",
        shortDesc = "PFRDA minor pension scheme until age 18 with Tier-I transition.",
        category = CalculatorCategory.INVESTING,
        icon = Icons.Default.ChildCare,
        badge = "👶 PFRDA Minor",
        isGridCalculator = true,
        homeCategory = HomeCalculatorCategory.SAVINGS_DEPOSITS,
        shortName = "NPS Vatsalya"
    ),
    BONUS(
        id = "bonus",
        title = "Bonus",
        shortDesc = "India Statutory Bonus (Code on Wages) & Company Performance Bonus.",
        category = CalculatorCategory.CAREER_GOALS,
        icon = Icons.Default.CardGiftcard,
        badge = "Code on Wages",
        isGridCalculator = true,
        homeCategory = HomeCalculatorCategory.TAX_GST_SALARY,
        shortName = "Bonus"
    ),
    STOCK_PROFIT_LOSS(
        id = "stock_profit_loss",
        title = "Stock P&L",
        shortDesc = "Realized & unrealized equity profit/loss, net return % and break-even price.",
        category = CalculatorCategory.INVESTING,
        icon = Icons.AutoMirrored.Filled.ShowChart,
        badge = "P&L & Break-Even",
        isGridCalculator = true,
        homeCategory = HomeCalculatorCategory.STOCKS_TRADING,
        shortName = "Stock P&L"
    ),
    STOCK_BROKERAGE(
        id = "stock_brokerage",
        title = "Brokerage",
        shortDesc = "Editable Delivery & Intraday brokerage, STT, exchange fees, stamp duty, DP & GST.",
        category = CalculatorCategory.INVESTING,
        icon = Icons.Default.ReceiptLong,
        badge = "Delivery & Intraday",
        isGridCalculator = true,
        homeCategory = HomeCalculatorCategory.STOCKS_TRADING,
        shortName = "Brokerage"
    ),
    DIVIDEND_INCOME(
        id = "dividend_income",
        title = "Dividend Yield",
        shortDesc = "Pre-tax annual & monthly dividend income, current yield, YoC and multi-year view.",
        category = CalculatorCategory.INVESTING,
        icon = Icons.Default.Payments,
        badge = "Yield & YoC",
        isGridCalculator = true,
        homeCategory = HomeCalculatorCategory.STOCKS_TRADING,
        shortName = "Dividends"
    );

    /**
     * Maps every calculator in the registry to one of the 5 user-friendly Tools discovery groups.
     */
    val toolsGroup: ToolsGroupCategory
        get() = when (this) {
            SIP, CROREPATI_SIP, SWP, STEP_UP_SIP, RULE_OF_72_114,
            CAGR, FD, PPF, LUMPSUM, RD, SSY,
            STOCK_AVERAGE, STOCK_PROFIT_LOSS, STOCK_BROKERAGE, DIVIDEND_INCOME ->
                ToolsGroupCategory.INVEST_GROW

            PERSONAL_LOAN, CAR_LOAN, HOME_LOAN_EMI, LOAN_PREPAYMENT,
            EMI_REMINDER, LOAN_SWITCH, DEBT_AVALANCHE_SNOWBALL, GOLD_LOAN ->
                ToolsGroupCategory.LOANS_CREDIT

            INCOME_TAX, HRA, CAPITAL_GAINS, CRYPTO_TAX,
            EPF, SALARY_HIKE, JOB_OFFER_COMPARE, GST,
            CTC_INHAND, GRATUITY, BONUS ->
                ToolsGroupCategory.SALARY_TAX

            NPS, RETIREMENT, ONE_CRORE_GOAL, HEALTH_SCORE,
            SAVINGS_GOAL_TRACKER, FIRE_ENGINE, SAVED_PLANS, NPS_VATSALYA ->
                ToolsGroupCategory.RETIREMENT_PLANNING

            RENT_VS_BUY, CURRENCY_CONVERTER, GOLD_JEWELLERY ->
                ToolsGroupCategory.GOLD_OTHER
        }

    /**
     * Maps every calculator in the registry to one of the 6 approved Prompt 8C/8D categories.
     */
    val exploreCategory: ExploreCategory
        get() = when (this) {
            ONE_CRORE_GOAL, CROREPATI_SIP, SAVINGS_GOAL_TRACKER, HEALTH_SCORE,
            RULE_OF_72_114, CURRENCY_CONVERTER, RENT_VS_BUY, SAVED_PLANS ->
                ExploreCategory.GENZ_FINANCE

            HOME_LOAN_EMI, PERSONAL_LOAN, CAR_LOAN, LOAN_PREPAYMENT,
            LOAN_SWITCH, DEBT_AVALANCHE_SNOWBALL, GOLD_LOAN, EMI_REMINDER ->
                ExploreCategory.LOANS_EMI

            SIP, STEP_UP_SIP, SWP, LUMPSUM, CAGR, FD, RD,
            STOCK_AVERAGE, STOCK_PROFIT_LOSS, DIVIDEND_INCOME ->
                ExploreCategory.SIP_MUTUAL_FUNDS

            INCOME_TAX, HRA, CAPITAL_GAINS, CRYPTO_TAX, CTC_INHAND,
            SALARY_HIKE, JOB_OFFER_COMPARE, GRATUITY, BONUS ->
                ExploreCategory.TAX_SALARY

            RETIREMENT, FIRE_ENGINE, NPS, NPS_VATSALYA, EPF, PPF, SSY ->
                ExploreCategory.RETIREMENT_INSURANCE

            GST, GOLD_JEWELLERY, STOCK_BROKERAGE ->
                ExploreCategory.BUSINESS_GST
        }

    companion object {
        fun mapToConsolidated(type: CalculatorType): Pair<CalculatorType, String?> {
            return when (type) {
                CROREPATI_SIP -> Pair(SIP, "GOAL")
                ONE_CRORE_GOAL -> Pair(SIP, "GOAL")
                STEP_UP_SIP -> Pair(SIP, "STEP_UP")
                PERSONAL_LOAN -> Pair(HOME_LOAN_EMI, "PERSONAL")
                CAR_LOAN -> Pair(HOME_LOAN_EMI, "CAR")
                LOAN_PREPAYMENT -> Pair(HOME_LOAN_EMI, "PREPAY")
                FIRE_ENGINE -> Pair(RETIREMENT, "FIRE")
                SALARY_HIKE -> Pair(CTC_INHAND, "HIKE")
                RD -> Pair(FD, "RD")
                CRYPTO_TAX -> Pair(CAPITAL_GAINS, "CRYPTO")
                RULE_OF_72_114 -> Pair(LUMPSUM, "DOUBLE_MONEY")
                else -> Pair(type, null)
            }
        }

        fun fromLegacyId(id: String): CalculatorType {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: SIP
        }

        val activeGridCalculators: List<CalculatorType>
            get() = entries.filter { it.isGridCalculator }

        /** Calculators enabled for end-user access in the current release. */
        val enabledCalculators: List<CalculatorType>
            get() = entries.filter { it.isReleaseEnabled }

        /** Grid calculators enabled for end-user access in the current release. */
        val enabledGridCalculators: List<CalculatorType>
            get() = entries.filter { it.isGridCalculator && it.isReleaseEnabled }

        /**
         * Groups registered calculators into non-empty [HomeCalculatorCategory] buckets sorted by [HomeCalculatorCategory.sortOrder].
         * Built dynamically from the registry so newly added calculators appear automatically.
         */
        fun groupedForHome(includeDisabled: Boolean = false): List<Pair<HomeCalculatorCategory, List<CalculatorType>>> {
            val source = if (includeDisabled) entries else enabledCalculators
            return HomeCalculatorCategory.entries
                .sortedBy { it.sortOrder }
                .mapNotNull { homeCat ->
                    val items = source.filter { it.homeCategory == homeCat }
                    if (items.isEmpty()) null else homeCat to items
                }
        }

        /**
         * Groups registered calculators into non-empty [ToolsGroupCategory] buckets sorted by [ToolsGroupCategory.sortOrder].
         */
        fun groupedForTools(includeDisabled: Boolean = false): List<Pair<ToolsGroupCategory, List<CalculatorType>>> {
            val source = if (includeDisabled) entries else enabledCalculators
            return ToolsGroupCategory.entries
                .sortedBy { it.sortOrder }
                .mapNotNull { group ->
                    val items = source.filter { it.toolsGroup == group }
                    if (items.isEmpty()) null else group to items
                }
        }

        private val sixCategoryOrderedCalculators: Map<ExploreCategory, List<CalculatorType>> = mapOf(
            ExploreCategory.GENZ_FINANCE to listOf(
                ONE_CRORE_GOAL,
                CROREPATI_SIP,
                SAVINGS_GOAL_TRACKER,
                HEALTH_SCORE,
                RULE_OF_72_114,
                CURRENCY_CONVERTER,
                RENT_VS_BUY,
                SAVED_PLANS
            ),
            ExploreCategory.LOANS_EMI to listOf(
                HOME_LOAN_EMI,
                PERSONAL_LOAN,
                CAR_LOAN,
                LOAN_PREPAYMENT,
                LOAN_SWITCH,
                DEBT_AVALANCHE_SNOWBALL,
                GOLD_LOAN,
                EMI_REMINDER
            ),
            ExploreCategory.SIP_MUTUAL_FUNDS to listOf(
                SIP,
                STEP_UP_SIP,
                SWP,
                LUMPSUM,
                CAGR,
                FD,
                RD,
                STOCK_AVERAGE,
                STOCK_PROFIT_LOSS,
                DIVIDEND_INCOME
            ),
            ExploreCategory.TAX_SALARY to listOf(
                INCOME_TAX,
                HRA,
                CAPITAL_GAINS,
                CRYPTO_TAX,
                CTC_INHAND,
                SALARY_HIKE,
                JOB_OFFER_COMPARE,
                GRATUITY,
                BONUS
            ),
            ExploreCategory.RETIREMENT_INSURANCE to listOf(
                RETIREMENT,
                FIRE_ENGINE,
                NPS,
                NPS_VATSALYA,
                EPF,
                PPF,
                SSY
            ),
            ExploreCategory.BUSINESS_GST to listOf(
                GST,
                GOLD_JEWELLERY,
                STOCK_BROKERAGE
            )
        )

        /**
         * Returns calculators belonging to [category] in the exact Prompt 8C/8D order.
         */
        fun orderedForExploreCategory(
            category: ExploreCategory,
            includeDisabled: Boolean = false
        ): List<CalculatorType> {
            val ordered = sixCategoryOrderedCalculators[category].orEmpty()
            return if (includeDisabled) ordered else ordered.filter { it.isReleaseEnabled }
        }

        /**
         * Groups all registered calculators into the 6 approved [ExploreCategory] buckets
         * sorted by [ExploreCategory.sortOrder].
         */
        fun groupedForSixCategories(
            includeDisabled: Boolean = false
        ): List<Pair<ExploreCategory, List<CalculatorType>>> {
            return ExploreCategory.entries
                .sortedBy { it.sortOrder }
                .mapNotNull { category ->
                    val items = orderedForExploreCategory(category, includeDisabled = includeDisabled)
                    if (items.isEmpty()) null else category to items
                }
        }

        fun isEnabled(type: CalculatorType): Boolean = type.isReleaseEnabled

        /**
         * Resolves a calculator ID or enum name for direct navigation/deep links,
         * returning null if unknown or disabled in the current release.
         */
        fun resolveEnabledById(rawId: String?): CalculatorType? {
            val normalized = rawId?.trim().orEmpty()
            if (normalized.isBlank()) return null
            return entries.firstOrNull { calc ->
                calc.isReleaseEnabled && (
                    calc.id.equals(normalized, ignoreCase = true) ||
                        calc.name.equals(normalized, ignoreCase = true)
                    )
            }
        }

        fun unavailableMessage(type: CalculatorType): String =
            "${type.title} calculator is temporarily unavailable while statutory rules are verified."
    }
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
    val schedule: List<YearlyGrowthPoint> = emptyList(),
    val corpusInTodaysMoney: Double = 0.0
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


