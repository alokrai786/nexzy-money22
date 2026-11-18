package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Thematic Campaign Packs based on cultural landscape trends:
 * 1. Gen-Z / Millennial Wealth: Focus heavily on FIRE Calculator, Side Hustle ROI, and Crypto Tax.
 * 2. Major Life Decisions: Group Rent vs Buy, Child Education Fund Planner, and Home Loan EMI.
 * 3. Debt Freedom: Highlight Debt Snowball vs Avalanche and Credit Card / Personal Loan Payoff.
 * 4. Tax & Wealth Optimization: Group Budget 2024 Regimes, Capital Gains, GST & Long-Term Compounding.
 */
enum class CampaignPack(
    val id: String,
    val title: String,
    val headline: String,
    val culturalHook: String,
    val promotionalChannels: String,
    val audienceTarget: String,
    val icon: ImageVector,
    val accentColor: Color,
    val featuredCalculators: List<CalculatorType>,
    val allCalculators: List<CalculatorType>
) {
    GEN_Z_WEALTH(
        id = "gen_z_wealth",
        title = "Gen-Z / Millennial Wealth",
        headline = "Early FIRE, Side Hustles & Crypto Tax",
        culturalHook = "⚡ Wealth Independence & Early Retirement",
        promotionalChannels = "Promoted on TikTok, Reddit & YouTube Shorts",
        audienceTarget = "Digital creators, tech professionals & early retirement seekers",
        icon = Icons.Default.Whatshot,
        accentColor = Color(0xFFEC4899), // Gen-Z Vibrant Pink
        featuredCalculators = listOf(
            CalculatorType.FIRE_ENGINE,
            CalculatorType.SALARY_HIKE,
            CalculatorType.CRYPTO_TAX
        ),
        allCalculators = listOf(
            CalculatorType.FIRE_ENGINE,
            CalculatorType.SALARY_HIKE,
            CalculatorType.CRYPTO_TAX,
            CalculatorType.CROREPATI_SIP,
            CalculatorType.ONE_CRORE_GOAL,
            CalculatorType.SWP,
            CalculatorType.RULE_OF_72_114,
            CalculatorType.STEP_UP_SIP,
            CalculatorType.CURRENCY_CONVERTER,
            CalculatorType.HEALTH_SCORE,
            CalculatorType.LUMPSUM,
            CalculatorType.CTC_INHAND,
            CalculatorType.RD
        )
    ),

    MAJOR_LIFE_DECISIONS(
        id = "life_decisions",
        title = "Major Life Decisions",
        headline = "Homes, Growing Families & Life Crossroads",
        culturalHook = "🏡 Targeted for Growing Families via SEO",
        promotionalChannels = "Parenting forums, real estate platforms & SEO searches",
        audienceTarget = "Couples planning homes, parents building education funds & career movers",
        icon = Icons.Default.FamilyRestroom,
        accentColor = Color(0xFF0891B2), // Firozi
        featuredCalculators = listOf(
            CalculatorType.RENT_VS_BUY,
            CalculatorType.SAVINGS_GOAL_TRACKER,
            CalculatorType.HOME_LOAN_EMI
        ),
        allCalculators = listOf(
            CalculatorType.RENT_VS_BUY,
            CalculatorType.SAVINGS_GOAL_TRACKER,
            CalculatorType.HOME_LOAN_EMI,
            CalculatorType.CAR_LOAN,
            CalculatorType.JOB_OFFER_COMPARE,
            CalculatorType.RETIREMENT,
            CalculatorType.NPS,
            CalculatorType.EPF,
            CalculatorType.PPF,
            CalculatorType.FD,
            CalculatorType.SSY,
            CalculatorType.GRATUITY,
            CalculatorType.BONUS
        )
    ),

    DEBT_FREEDOM(
        id = "debt_freedom",
        title = "Debt Freedom Pack",
        headline = "Snowball vs. Avalanche & Payoff Roadmap",
        culturalHook = "⚡ High Emotional Relief & Financial Peace",
        promotionalChannels = "Debt support communities, financial wellness forums & turnaround searches",
        audienceTarget = "Borrowers seeking instant stress relief, loan consolidation & payoff speed",
        icon = Icons.Default.PriceCheck,
        accentColor = Color(0xFF8B5CF6), // Electric Violet
        featuredCalculators = listOf(
            CalculatorType.DEBT_AVALANCHE_SNOWBALL,
            CalculatorType.PERSONAL_LOAN,
            CalculatorType.LOAN_SWITCH
        ),
        allCalculators = listOf(
            CalculatorType.DEBT_AVALANCHE_SNOWBALL,
            CalculatorType.PERSONAL_LOAN,
            CalculatorType.LOAN_SWITCH,
            CalculatorType.LOAN_PREPAYMENT,
            CalculatorType.EMI_REMINDER,
            CalculatorType.SAVED_PLANS
        )
    ),

    TAX_AND_WEALTH(
        id = "tax_wealth",
        title = "Tax & Wealth Optimization",
        headline = "Budget 2024 Regimes, Capital Gains & High Alpha",
        culturalHook = "📊 CBIC Compliant & Capital Preservation",
        promotionalChannels = "Tax season guides, CA forums & salaried investor groups",
        audienceTarget = "Taxpayers optimizing 80C/10(13A), equity investors & business owners",
        icon = Icons.Default.AccountBalance,
        accentColor = Color(0xFFF59E0B),
        featuredCalculators = listOf(
            CalculatorType.INCOME_TAX,
            CalculatorType.CAPITAL_GAINS,
            CalculatorType.SIP
        ),
        allCalculators = listOf(
            CalculatorType.INCOME_TAX,
            CalculatorType.CAPITAL_GAINS,
            CalculatorType.HRA,
            CalculatorType.GST,
            CalculatorType.SIP,
            CalculatorType.CAGR,
            CalculatorType.CTC_INHAND,
            CalculatorType.GRATUITY,
            CalculatorType.SSY,
            CalculatorType.LUMPSUM,
            CalculatorType.BONUS,
            CalculatorType.STOCK_PROFIT_LOSS,
            CalculatorType.STOCK_BROKERAGE,
            CalculatorType.DIVIDEND_INCOME
        )
    );

    val activeFeaturedCalculators: List<CalculatorType>
        get() = featuredCalculators.filter { it.isReleaseEnabled }

    val activeCalculators: List<CalculatorType>
        get() = allCalculators.filter { it.isReleaseEnabled }

    companion object {
        fun findCampaignForCalculator(calculator: CalculatorType): CampaignPack {
            return entries.firstOrNull { it.allCalculators.contains(calculator) } ?: GEN_Z_WEALTH
        }
    }
}
