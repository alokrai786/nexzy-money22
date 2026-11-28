package com.example.model

import androidx.compose.ui.graphics.Color

enum class AffiliateCategory(val title: String) {
    MUTUAL_FUNDS("Direct Mutual Funds"),
    HIGH_YIELD_DEBT("High-Yield FDs & SWP"),
    HOME_LOANS("Pre-Approved Loans"),
    TERM_INSURANCE("Term Life Insurance"),
    TAX_SAVING("Tax & NPS Advisory"),
    FOREX_TRAVEL("Zero Forex & Global Investing")
}

data class AffiliatePartnerOffer(
    val id: String,
    val title: String,
    val partnerName: String,
    val category: AffiliateCategory,
    val badgeTag: String,
    val rating: Double,
    val headlineBenefit: String,
    val description: String,
    val keyPerks: List<String>,
    val ctaText: String,
    val promoCode: String = "",
    val partnerUrl: String? = null,
    val isIntegrationActive: Boolean = false,
    val accentColor: Color = Color(0xFF10B981),
    val disclaimerText: String = "SEBI / RBI Regulated Partner • Zero fee charged by NexzyMoney"
) {
    val hasVerifiedDestination: Boolean
        get() = isIntegrationActive &&
            !partnerUrl.isNullOrBlank() &&
            partnerUrl.startsWith("https://", ignoreCase = true)
}

object AffiliateRepository {
    /**
     * Global release gate for affiliate partner placements.
     * Kept false until contracted partner URLs and regulatory disclosures are verified.
     */
    const val isAffiliateEnabled: Boolean = false
    val featuredOffers = listOf(
        AffiliatePartnerOffer(
            id = "zerodha_coin_direct_sip",
            title = "0% Commission Direct Mutual Funds",
            partnerName = "Zerodha Coin & Direct MF",
            category = AffiliateCategory.MUTUAL_FUNDS,
            badgeTag = "🔥 Top Rated for SIPs",
            rating = 4.9,
            headlineBenefit = "Save up to 1.5% expense ratio yearly vs regular plans",
            description = "Start your Crorepati SIP with zero distributor commissions. Over 15 years, Direct Plans save up to ₹8.5 Lakhs in extra wealth directly in your folio.",
            keyPerks = listOf(
                "Zero brokerage & ₹0 account opening",
                "100% Direct Mutual Funds (No agent commissions)",
                "Automated monthly SIP via UPI AutoPay & Netbanking",
                "Instant paperless KYC in under 5 minutes"
            ),
            ctaText = "Start 0% Commission SIP",
            accentColor = Color(0xFF10B981)
        ),
        AffiliatePartnerOffer(
            id = "stable_money_high_yield_swp",
            title = "High-Yield FDs & Fixed Income for SWP",
            partnerName = "Stable Money (RBI Regulated)",
            category = AffiliateCategory.HIGH_YIELD_DEBT,
            badgeTag = "💰 Up to 9.1% p.a.",
            rating = 4.8,
            headlineBenefit = "Predictable monthly cashflow with zero stock market volatility",
            description = "The premier companion for SWP: lock in up to 9.1% p.a. fixed returns with RBI-regulated scheduled banks & CRISIL AAA rated corporate deposits.",
            keyPerks = listOf(
                "Earn up to 9.10% p.a. interest rates",
                "DICGC insured up to ₹5,00,000 for bank deposits",
                "Direct monthly interest payout straight to savings account",
                "Zero charges for account setup & tracking"
            ),
            ctaText = "Explore High-Yield SWP Funds",
            accentColor = Color(0xFFA3E635)
        ),
        AffiliatePartnerOffer(
            id = "bankbazaar_lowest_home_loan",
            title = "Pre-Approved Home Loans from 8.35%",
            partnerName = "BankBazaar / PaisaBazaar",
            category = AffiliateCategory.HOME_LOANS,
            badgeTag = "🏷️ Lowest Rates",
            rating = 4.8,
            headlineBenefit = "Compare 30+ lenders (SBI, HDFC, ICICI) with 0 credit score impact",
            description = "Buying a home or transferring your existing high-cost loan? Compare pre-approved lowest EMI options instantly with dedicated loan managers.",
            keyPerks = listOf(
                "Interest rates starting from 8.35% p.a.",
                "Zero impact on CIBIL score during comparison",
                "Exclusive processing fee discount vouchers",
                "Digital in-principle sanction letter in 15 mins"
            ),
            ctaText = "Check Pre-Approved Rates",
            accentColor = Color(0xFF38BDF8)
        ),
        AffiliatePartnerOffer(
            id = "policybazaar_crore_term_insurance",
            title = "₹1 Crore Term Life Cover from ₹490/mo",
            partnerName = "PolicyBazaar & Leading Insurers",
            category = AffiliateCategory.TERM_INSURANCE,
            badgeTag = "🛡️ Pure Protection",
            rating = 4.9,
            headlineBenefit = "Secure your family's future & guarantee the ₹1 Crore milestone",
            description = "Ensure your wealth goals stay bulletproof even in emergencies. Compare top insurers with 99.5%+ claim settlement ratios.",
            keyPerks = listOf(
                "₹1,00,00,000 pure life cover from ~₹16/day",
                "Up to ₹1,50,000 tax deduction under Section 80C",
                "Add-on critical illness and accidental disability protection",
                "Zero agent bias, 100% transparent policy comparisons"
            ),
            ctaText = "Get Free ₹1 Cr Quote",
            accentColor = Color(0xFFFBBF24)
        ),
        AffiliatePartnerOffer(
            id = "niyo_zero_forex_card",
            title = "Zero Forex Markup International Card",
            partnerName = "Niyo Global / Scapia (RBI Partner)",
            category = AffiliateCategory.FOREX_TRAVEL,
            badgeTag = "✈️ Save 3.5% + GST",
            rating = 4.9,
            headlineBenefit = "Zero currency markup on international POS spends & ATM withdrawals",
            description = "Traditional bank cards charge 3.5% to 5% hidden forex markup + 18% GST. With Niyo Global, spend at live interbank exchange rates with zero markup across 180+ countries.",
            keyPerks = listOf(
                "0% Forex markup on international shopping, hotels & dining",
                "Accepted across 180+ countries (USD, EUR, GBP, AED, THB, SGD)",
                "Complimentary international airport lounge access",
                "Instant digital account creation with zero annual maintenance fee"
            ),
            ctaText = "Get Zero-Forex Card Free",
            accentColor = Color(0xFF38BDF8)
        )
    )

    val activeOffers: List<AffiliatePartnerOffer>
        get() = if (isAffiliateEnabled) featuredOffers.filter { it.hasVerifiedDestination } else emptyList()

    fun getActiveOfferForCalculator(calculatorType: CalculatorType): AffiliatePartnerOffer? {
        if (!isAffiliateEnabled) return null
        return getOfferForCalculator(calculatorType).takeIf { it.hasVerifiedDestination }
    }

    fun getOfferForCalculator(calculatorType: CalculatorType): AffiliatePartnerOffer {
        return when (calculatorType) {
            CalculatorType.CURRENCY_CONVERTER ->
                featuredOffers[4] // Zero Forex Card
            CalculatorType.CROREPATI_SIP, CalculatorType.SIP, CalculatorType.STEP_UP_SIP, CalculatorType.ONE_CRORE_GOAL, CalculatorType.FIRE_ENGINE ->
                featuredOffers[0] // Zerodha Direct MF
            CalculatorType.SWP, CalculatorType.FD, CalculatorType.RETIREMENT, CalculatorType.PPF ->
                featuredOffers[1] // Stable Money High-Yield
            CalculatorType.HOME_LOAN_EMI, CalculatorType.PERSONAL_LOAN, CalculatorType.CAR_LOAN, CalculatorType.LOAN_PREPAYMENT, CalculatorType.RENT_VS_BUY, CalculatorType.LOAN_SWITCH ->
                featuredOffers[2] // Loans
            else ->
                featuredOffers[0]
        }
    }
}
