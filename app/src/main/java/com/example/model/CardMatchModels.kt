package com.example.model

/**
 * Step 1: User benefit & reward goals (multi-select).
 */
enum class CardMatchGoal(val label: String, val subtitle: String) {
    CASHBACK("Cashback", "Direct statement or wallet cashback"),
    ONLINE_SHOPPING("Online Shopping", "Amazon, Flipkart, Myntra & portals"),
    GROCERY("Grocery", "Supermarkets & quick-commerce apps"),
    TRAVEL("Travel", "Flights, hotels, miles & zero forex"),
    AIRPORT_LOUNGE("Airport Lounge", "Complimentary domestic & global lounges"),
    FUEL("Fuel", "Fuel surcharge waivers & pump rewards"),
    DINING("Dining", "Restaurants, Zomato, Swiggy & EazyDiner"),
    ENTERTAINMENT("Entertainment", "Movies, events & OTT perks"),
    UPI_REWARDS("UPI Rewards", "Scan & pay merchant rewards via UPI"),
    RUPAY("RuPay", "RuPay credit card on UPI network"),
    LIFETIME_FREE("Lifetime Free", "Zero joining & zero annual fee"),
    LOW_ANNUAL_FEE("Low Annual Fee", "Up to ₹1,000 + GST or easy waiver"),
    PREMIUM_BENEFITS("Premium Benefits", "Concierge, golf, higher caps & lounges")
}

/**
 * Step 2: Monthly spending categories (INR).
 */
enum class CardSpendingCategory(val label: String, val hint: String) {
    ONLINE_SHOPPING("Online Shopping", "E-commerce, fashion, electronics"),
    OFFLINE_SHOPPING("Offline Shopping", "Malls, retail stores, POS"),
    GROCERIES("Groceries", "Supermarkets, Blinkit, Instamart"),
    DINING("Dining & Food", "Restaurants, Swiggy, Zomato"),
    FUEL("Fuel", "Petrol, diesel & CNG pumps"),
    TRAVEL("Travel", "Flights, trains, hotels, cabs"),
    UTILITIES("Utilities", "Electricity, broadband, mobile bills"),
    ENTERTAINMENT("Entertainment", "Movies, concerts, streaming"),
    OTHER("Other Spends", "Miscellaneous eligible retail spends")
}

/**
 * Step 3: User annual fee preference.
 */
enum class CardFeePreference(val label: String, val description: String) {
    LIFETIME_FREE_ONLY("Lifetime free only", "₹0 joining and ₹0 renewal fee"),
    LOW_ANNUAL_FEE("Low annual fee", "Up to ₹1,000 + GST or spend-waivable"),
    ANNUAL_FEE_JUSTIFIED("Annual fee acceptable if benefits justify it", "Focus on net yearly value after fees"),
    PREMIUM_ACCEPTABLE("Premium cards acceptable", "Open to ₹2,500+ cards for top perks")
}

/**
 * Step 4 (Optional): Non-sensitive informational bands.
 * Never collects PAN, CVV, OTP, card numbers, bank passwords, or credentials.
 */
enum class IncomeBand(val label: String, val estimatedMonthlyInr: Double) {
    UP_TO_30K("Up to ₹30,000 / mo", 25_000.0),
    FROM_30K_TO_60K("₹30,000 – ₹60,000 / mo", 45_000.0),
    FROM_60K_TO_1_2L("₹60,000 – ₹1.2L / mo", 90_000.0),
    FROM_1_2L_TO_2_5L("₹1.2L – ₹2.5L / mo", 180_000.0),
    ABOVE_2_5L("Above ₹2.5L / mo", 300_000.0)
}

enum class EmploymentType(val label: String) {
    SALARIED("Salaried"),
    SELF_EMPLOYED("Self-Employed / Business"),
    STUDENT("Student"),
    FREELANCER("Freelancer / Consultant"),
    PREFER_NOT_TO_SAY("Prefer not to say")
}

enum class CreditScoreRange(val label: String, val tierRank: Int) {
    NEW_TO_CREDIT("New to credit / No score yet", 1),
    BELOW_700("Below 700", 1),
    RANGE_700_749("700 – 749", 2),
    RANGE_750_PLUS("750+ (Strong)", 3),
    UNKNOWN("Not sure", 0)
}

enum class CardNetwork(val displayName: String) {
    VISA("Visa"),
    MASTERCARD("Mastercard"),
    RUPAY("RuPay"),
    AMEX("American Express"),
    DINERS_CLUB("Diners Club")
}

data class CardOptionalProfile(
    val incomeBand: IncomeBand? = null,
    val employmentType: EmploymentType? = null,
    val creditScoreRange: CreditScoreRange? = null,
    val existingCardIssuers: String = "",
    val preferredNetwork: CardNetwork? = null,
    val preferRuPayUpi: Boolean = false
)

data class MonthlySpendingProfile(
    val amountsByCategory: Map<CardSpendingCategory, Double> = emptyMap()
) {
    fun amountFor(category: CardSpendingCategory): Double =
        (amountsByCategory[category] ?: 0.0).coerceAtLeast(0.0)

    val totalMonthlySpendInr: Double
        get() = CardSpendingCategory.entries.sumOf { amountFor(it) }

    val totalAnnualSpendInr: Double
        get() = totalMonthlySpendInr * 12.0

    companion object {
        fun of(vararg entries: Pair<CardSpendingCategory, Double>): MonthlySpendingProfile {
            val sanitized = entries.associate { (cat, amt) ->
                cat to if (amt.isFinite() && amt > 0.0) amt else 0.0
            }
            return MonthlySpendingProfile(sanitized)
        }
    }
}

data class CardMatchUserProfile(
    val selectedGoals: Set<CardMatchGoal> = emptySet(),
    val monthlySpending: MonthlySpendingProfile = MonthlySpendingProfile(),
    val feePreference: CardFeePreference = CardFeePreference.LOW_ANNUAL_FEE,
    val optionalProfile: CardOptionalProfile = CardOptionalProfile()
)

enum class CardDataConfidence(val label: String, val description: String) {
    VERIFIED_OFFICIAL("Verified Official", "Terms cross-checked with issuer schedule / MITC"),
    PARTIALLY_VERIFIED("Partially Verified", "Core fees & earn rates verified; some limits unstated"),
    NOT_VERIFIED("Not Verified", "Insufficient official verification")
}

enum class RewardUnitType(val label: String) {
    CASHBACK_INR("Direct Cashback (₹)"),
    CASHBACK_POINTS("CashPoints"),
    REWARD_POINTS("Reward Points"),
    MILES("Miles / EDGE Miles"),
    NEUCOINS("NeuCoins")
}

enum class CardFeeTier {
    LIFETIME_FREE,
    LOW_FEE,
    MID_TIER,
    PREMIUM
}

enum class CardRecommendationCategory(val title: String, val subtitle: String) {
    BEST_MATCH("Best Match for You", "Highest overall score for your spend & goals"),
    BEST_CASHBACK("Best Cashback", "Strongest net value back on everyday spends"),
    BEST_SHOPPING("Best Shopping", "Top returns for online & brand shopping"),
    BEST_TRAVEL("Best Travel", "Airlines, hotels, lounges & low forex markup"),
    BEST_FUEL("Best Fuel", "Fuel rewards & pump surcharge waivers"),
    BEST_LIFETIME_FREE("Best Lifetime Free", "₹0 joining and ₹0 annual fee cards"),
    BEST_LOW_FEE("Best Low-Fee", "Annual fee ≤ ₹1,000 + GST or easy waiver"),
    BEST_RUPAY_UPI("Best RuPay/UPI", "RuPay credit cards supporting UPI merchant rewards")
}

data class CategoryRewardRule(
    val category: CardSpendingCategory,
    val earnRatePercent: Double,
    val monthlyCapInr: Double? = null,
    val quarterlyCapInr: Double? = null,
    val annualCapInr: Double? = null,
    val partnerNote: String
)

data class OfficialCardSource(
    val label: String,
    val url: String
)

data class CreditCardProduct(
    val id: String,
    val bankName: String,
    val cardName: String,
    val networks: List<CardNetwork>,
    val isRuPayAvailable: Boolean,
    val supportsUpiRewards: Boolean,
    val upiRewardRatePercent: Double = 0.0,
    val upiMonthlyCapInr: Double? = null,
    val joiningFeeInr: Double,
    val annualFeeInr: Double,
    val gstApplicable: Boolean = true,
    val annualFeeWaiverSpendInr: Double? = null,
    val feeSummaryText: String,
    val rewardUnitType: RewardUnitType,
    val pointValueInr: Double?,
    val baseRewardPercent: Double,
    val baseMonthlyCapInr: Double? = null,
    val categoryRules: List<CategoryRewardRule>,
    val combinedMonthlyAcceleratedCapInr: Double? = null,
    val excludedTransactions: List<String>,
    val minimumSpendRule: String,
    val redemptionRestrictions: String,
    val redemptionCostInr: Double = 0.0,
    val rewardExpiryPolicy: String,
    val loungeAccessSummary: String,
    val fuelBenefitsSummary: String,
    val travelBenefitsSummary: String,
    val shoppingBenefitsSummary: String,
    val diningBenefitsSummary: String,
    val upiCompatibilitySummary: String,
    val forexMarkupText: String,
    val isZeroOrLowForex: Boolean = false,
    val officialIncomeEligibility: String,
    val minSuggestedMonthlyIncomeInr: Double? = null,
    val officialCreditScorePolicy: String,
    val pros: List<String>,
    val cons: List<String>,
    val importantLimitations: List<String>,
    val officialSources: List<OfficialCardSource>,
    val lastVerifiedDate: String,
    val dataConfidence: CardDataConfidence,
    val isActive: Boolean = true,
    val feeTier: CardFeeTier,
    val recommendationTags: Set<CardRecommendationCategory>
) {
    val effectiveAnnualFeeWithGstInr: Double
        get() = if (annualFeeInr <= 0.0) 0.0 else if (gstApplicable) annualFeeInr * 1.18 else annualFeeInr

    val effectiveJoiningFeeWithGstInr: Double
        get() = if (joiningFeeInr <= 0.0) 0.0 else if (gstApplicable) joiningFeeInr * 1.18 else joiningFeeInr

    val isLifetimeFree: Boolean
        get() = joiningFeeInr == 0.0 && annualFeeInr == 0.0

    fun bestRateForCategory(category: CardSpendingCategory): Double {
        val rule = categoryRules.firstOrNull { it.category == category }
        return maxOf(baseRewardPercent, rule?.earnRatePercent ?: 0.0)
    }
}

data class CardMatchWeights(
    val spendingCategoryMatch: Double = 0.30,
    val estimatedRewardValue: Double = 0.25,
    val annualFeesVsBenefits: Double = 0.20,
    val userPreferences: Double = 0.15,
    val eligibilityConfidence: Double = 0.10
) {
    val totalWeight: Double
        get() = spendingCategoryMatch + estimatedRewardValue + annualFeesVsBenefits + userPreferences + eligibilityConfidence

    fun normalized(): CardMatchWeights {
        val sum = totalWeight
        if (sum <= 0.0) return CardMatchWeights()
        return CardMatchWeights(
            spendingCategoryMatch = spendingCategoryMatch / sum,
            estimatedRewardValue = estimatedRewardValue / sum,
            annualFeesVsBenefits = annualFeesVsBenefits / sum,
            userPreferences = userPreferences / sum,
            eligibilityConfidence = eligibilityConfidence / sum
        )
    }
}

data class CategoryRewardEstimateDetail(
    val category: CardSpendingCategory,
    val annualSpendInr: Double,
    val uncappedRewardInr: Double,
    val cappedRewardInr: Double,
    val appliedCapNote: String? = null
)

data class CardRewardEstimate(
    val estimatedYearlyRewardsInr: Double,
    val estimatedYearlyFeeInr: Double,
    val feeWaivedBySpend: Boolean,
    val estimatedNetBenefitInr: Double,
    val effectiveRewardRatePercent: Double,
    val categoryBreakdown: List<CategoryRewardEstimateDetail>,
    val cappedNotices: List<String>,
    val dataSufficiencyNote: String
)

data class CardScoreBreakdown(
    val categoryMatchScore: Double,
    val rewardValueScore: Double,
    val feeBenefitScore: Double,
    val preferenceScore: Double,
    val eligibilityScore: Double
)

data class CardMatchEvaluation(
    val card: CreditCardProduct,
    val rewardEstimate: CardRewardEstimate,
    val matchScore: Int,
    val scoreBreakdown: CardScoreBreakdown,
    val matchReasons: List<String>,
    val importantWarnings: List<String>,
    val disclaimerText: String = CardMatchDisclaimers.GENERAL_DISCLAIMER
)

data class CardCategoryRecommendations(
    val category: CardRecommendationCategory,
    val evaluations: List<CardMatchEvaluation>
)

object CardMatchDisclaimers {
    const val GENERAL_DISCLAIMER =
        "Informational comparison only. Match scores measure profile fit, not approval odds or credit score. Verify latest fees, caps, and MITC directly on the issuer's official website before applying."
    const val PRIVACY_GUARANTEE =
        "Privacy First: CardMatch runs locally on your device. Never enter PAN, CVV, OTP, card numbers, or bank passwords."
    const val AFFILIATE_DISCLOSURE =
        "No paid or sponsored card placements in this version. Future affiliate partnerships, if introduced, will be explicitly labeled."
}
