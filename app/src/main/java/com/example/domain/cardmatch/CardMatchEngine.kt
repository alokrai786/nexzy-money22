package com.example.domain.cardmatch

import com.example.data.repository.IndianCreditCardRepository
import com.example.model.CardCategoryRecommendations
import com.example.model.CardDataConfidence
import com.example.model.CardFeePreference
import com.example.model.CardFeeTier
import com.example.model.CardMatchDisclaimers
import com.example.model.CardMatchEvaluation
import com.example.model.CardMatchGoal
import com.example.model.CardMatchUserProfile
import com.example.model.CardMatchWeights
import com.example.model.CardRecommendationCategory
import com.example.model.CardRewardEstimate
import com.example.model.CardScoreBreakdown
import com.example.model.CardSpendingCategory
import com.example.model.CreditCardProduct
import com.example.model.CreditScoreRange
import com.example.model.EmploymentType
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * Pure deterministic matching & ranking engine for Nexzy CardMatch.
 * Evaluates verified Indian credit cards across 5 configurable weighted factors:
 * - Spending Category Match (30%)
 * - Estimated Reward Value (25%)
 * - Annual Fees vs Benefits (20%)
 * - User Preferences (15%)
 * - Eligibility Confidence (10%)
 */
object CardMatchEngine {

    fun evaluateCards(
        profile: CardMatchUserProfile,
        cards: List<CreditCardProduct> = IndianCreditCardRepository.activeVerifiedCards(),
        weights: CardMatchWeights = CardMatchWeights()
    ): List<CardMatchEvaluation> {
        val verifiedCards = cards.filter {
            it.isActive && it.dataConfidence != CardDataConfidence.NOT_VERIFIED
        }
        if (verifiedCards.isEmpty()) return emptyList()

        val w = weights.normalized()
        val estimatesById = verifiedCards.associate { card ->
            card.id to CardRewardCalculator.estimateRewards(card, profile)
        }
        val maxNetBenefit = estimatesById.values.maxOfOrNull { it.estimatedNetBenefitInr }
            ?.coerceAtLeast(1_000.0) ?: 1_000.0

        return verifiedCards.map { card ->
            val estimate = estimatesById.getValue(card.id)
            val categoryMatch = computeCategoryMatchScore(card, profile)
            val rewardValue = computeRewardValueScore(card, estimate, profile, maxNetBenefit)
            val feeBenefit = computeFeeBenefitScore(card, estimate, profile)
            val preference = computePreferenceScore(card, profile)
            val eligibility = computeEligibilityScore(card, profile)

            val weightedTotal = (categoryMatch * w.spendingCategoryMatch) +
                (rewardValue * w.estimatedRewardValue) +
                (feeBenefit * w.annualFeesVsBenefits) +
                (preference * w.userPreferences) +
                (eligibility * w.eligibilityConfidence)

            val matchScore = weightedTotal.roundToInt().coerceIn(0, 100)
            val breakdown = CardScoreBreakdown(
                categoryMatchScore = round1(categoryMatch),
                rewardValueScore = round1(rewardValue),
                feeBenefitScore = round1(feeBenefit),
                preferenceScore = round1(preference),
                eligibilityScore = round1(eligibility)
            )

            CardMatchEvaluation(
                card = card,
                rewardEstimate = estimate,
                matchScore = matchScore,
                scoreBreakdown = breakdown,
                matchReasons = buildMatchReasons(card, estimate, profile),
                importantWarnings = buildImportantWarnings(card, estimate, profile),
                disclaimerText = CardMatchDisclaimers.GENERAL_DISCLAIMER
            )
        }.sortedWith(
            compareByDescending<CardMatchEvaluation> { it.matchScore }
                .thenByDescending { it.rewardEstimate.estimatedNetBenefitInr }
                .thenBy { it.rewardEstimate.estimatedYearlyFeeInr }
                .thenBy { it.card.cardName }
        )
    }

    fun buildCategoryRecommendations(
        profile: CardMatchUserProfile,
        cards: List<CreditCardProduct> = IndianCreditCardRepository.activeVerifiedCards(),
        weights: CardMatchWeights = CardMatchWeights()
    ): List<CardCategoryRecommendations> {
        val evaluated = evaluateCards(profile, cards, weights)
        if (evaluated.isEmpty()) return emptyList()

        return CardRecommendationCategory.entries.mapNotNull { category ->
            val filtered = when (category) {
                CardRecommendationCategory.BEST_MATCH -> evaluated
                CardRecommendationCategory.BEST_LIFETIME_FREE -> {
                    evaluated.filter { it.card.isLifetimeFree }
                }
                CardRecommendationCategory.BEST_LOW_FEE -> {
                    evaluated.filter {
                        it.card.annualFeeInr in 0.0..1_000.0 &&
                            (it.card.recommendationTags.contains(category) || it.card.feeTier == CardFeeTier.LOW_FEE)
                    }
                }
                CardRecommendationCategory.BEST_RUPAY_UPI -> {
                    evaluated.filter {
                        it.card.isRuPayAvailable &&
                            (it.card.supportsUpiRewards || it.card.recommendationTags.contains(category))
                    }.sortedWith(
                        compareByDescending<CardMatchEvaluation> { it.card.supportsUpiRewards }
                            .thenByDescending { it.card.upiRewardRatePercent }
                            .thenByDescending { it.matchScore }
                    )
                }
                CardRecommendationCategory.BEST_FUEL -> {
                    evaluated.filter {
                        it.card.recommendationTags.contains(category) ||
                            it.card.categoryRules.any { r -> r.category == CardSpendingCategory.FUEL }
                    }.sortedWith(
                        compareByDescending<CardMatchEvaluation> {
                            it.card.categoryRules.firstOrNull { r -> r.category == CardSpendingCategory.FUEL }?.earnRatePercent ?: 0.0
                        }.thenByDescending { it.matchScore }
                    )
                }
                CardRecommendationCategory.BEST_TRAVEL -> {
                    evaluated.filter {
                        it.card.recommendationTags.contains(category) ||
                            it.card.isZeroOrLowForex
                    }
                }
                CardRecommendationCategory.BEST_CASHBACK,
                CardRecommendationCategory.BEST_SHOPPING -> {
                    evaluated.filter { it.card.recommendationTags.contains(category) }
                }
            }

            if (filtered.isEmpty()) null
            else CardCategoryRecommendations(category = category, evaluations = filtered)
        }
    }

    fun isCardStale(
        lastVerifiedDate: String,
        referenceDate: String = IndianCreditCardRepository.DATASET_VERIFIED_DATE,
        maxAgeDays: Long = 180L
    ): Boolean {
        return try {
            val verified = LocalDate.parse(lastVerifiedDate)
            val reference = LocalDate.parse(referenceDate)
            ChronoUnit.DAYS.between(verified, reference) > maxAgeDays
        } catch (_: Exception) {
            true
        }
    }

    private fun computeCategoryMatchScore(
        card: CreditCardProduct,
        profile: CardMatchUserProfile
    ): Double {
        val spending = profile.monthlySpending
        val totalSpend = spending.totalMonthlySpendInr
        val goals = profile.selectedGoals

        val spendAlignScore: Double = if (totalSpend > 0.0) {
            val weightedRate = CardSpendingCategory.entries.sumOf { cat ->
                val weight = spending.amountFor(cat) / totalSpend
                val effectiveRate = effectiveCategoryEarnRate(card, cat)
                // 5%+ -> 100 pts, 2% -> 75 pts, 1% -> 50 pts, 0% -> 10 pts
                val normalizedRateScore = when {
                    effectiveRate >= 5.0 -> 100.0
                    effectiveRate >= 3.0 -> 85.0
                    effectiveRate >= 1.5 -> 72.0
                    effectiveRate >= 1.0 -> 55.0
                    effectiveRate > 0.0 -> 35.0
                    else -> 10.0
                }
                weight * normalizedRateScore
            }
            weightedRate.coerceIn(0.0, 100.0)
        } else {
            // Goal-driven fallback when spend is ₹0
            if (goals.isEmpty()) 60.0
            else {
                val goalMatches = goals.count { matchesGoal(card, it) }
                ((goalMatches.toDouble() / goals.size) * 85.0 + 15.0).coerceIn(0.0, 100.0)
            }
        }

        if (goals.isEmpty()) return spendAlignScore
        val goalMatchRatio = goals.count { matchesGoal(card, it) }.toDouble() / goals.size
        val goalScore = (goalMatchRatio * 100.0).coerceIn(0.0, 100.0)
        return (spendAlignScore * 0.65 + goalScore * 0.35).coerceIn(0.0, 100.0)
    }

    private fun computeRewardValueScore(
        card: CreditCardProduct,
        estimate: CardRewardEstimate,
        profile: CardMatchUserProfile,
        maxNetBenefit: Double
    ): Double {
        val totalAnnual = profile.monthlySpending.totalAnnualSpendInr
        if (totalAnnual <= 0.0) {
            // Without spend inputs, score base + top earn potential conservatively
            val topRate = maxOf(
                card.baseRewardPercent,
                card.categoryRules.maxOfOrNull { it.earnRatePercent } ?: 0.0
            )
            return ((topRate / 10.0) * 65.0 + (card.baseRewardPercent / 2.0) * 35.0).coerceIn(15.0, 95.0)
        }

        val relativeNet = (estimate.estimatedNetBenefitInr.coerceAtLeast(0.0) / maxNetBenefit) * 70.0
        val effectiveRateComponent = (estimate.effectiveRewardRatePercent / 5.0).coerceAtMost(1.0) * 30.0
        val negativePenalty = if (estimate.estimatedNetBenefitInr < 0.0) 15.0 else 0.0
        return (relativeNet + effectiveRateComponent - negativePenalty).coerceIn(0.0, 100.0)
    }

    private fun computeFeeBenefitScore(
        card: CreditCardProduct,
        estimate: CardRewardEstimate,
        profile: CardMatchUserProfile
    ): Double {
        val effectiveFee = estimate.estimatedYearlyFeeInr
        val feePref = profile.feePreference

        val basePrefAlignment = when (feePref) {
            CardFeePreference.LIFETIME_FREE_ONLY -> when {
                card.isLifetimeFree -> 100.0
                estimate.feeWaivedBySpend && card.joiningFeeInr == 0.0 -> 60.0
                card.annualFeeInr <= 500.0 -> 28.0
                else -> 5.0
            }
            CardFeePreference.LOW_ANNUAL_FEE -> when {
                card.isLifetimeFree -> 98.0
                estimate.feeWaivedBySpend && card.annualFeeInr <= 1_000.0 -> 94.0
                card.annualFeeInr <= 1_000.0 -> 78.0
                card.annualFeeInr <= 1_500.0 -> 55.0
                else -> 20.0
            }
            CardFeePreference.ANNUAL_FEE_JUSTIFIED -> when {
                estimate.estimatedNetBenefitInr > effectiveFee * 2.5 && effectiveFee > 0.0 -> 95.0
                card.isLifetimeFree && estimate.estimatedNetBenefitInr > 0.0 -> 90.0
                estimate.feeWaivedBySpend -> 92.0
                estimate.estimatedNetBenefitInr > 0.0 -> 75.0
                else -> 30.0
            }
            CardFeePreference.PREMIUM_ACCEPTABLE -> when {
                card.feeTier == CardFeeTier.PREMIUM && estimate.estimatedNetBenefitInr >= 0.0 -> 92.0
                estimate.estimatedNetBenefitInr > 0.0 -> 82.0
                else -> 45.0
            }
        }

        // Adjust if fee waiver achieved or positive net benefit vs fee
        val waiverBonus = if (estimate.feeWaivedBySpend && card.annualFeeInr > 0.0) 6.0 else 0.0
        return (basePrefAlignment + waiverBonus).coerceIn(0.0, 100.0)
    }

    private fun computePreferenceScore(
        card: CreditCardProduct,
        profile: CardMatchUserProfile
    ): Double {
        var score = 60.0
        val opt = profile.optionalProfile
        val goals = profile.selectedGoals

        val wantsRuPayUpi = opt.preferRuPayUpi ||
            opt.preferredNetwork == com.example.model.CardNetwork.RUPAY ||
            goals.contains(CardMatchGoal.RUPAY) ||
            goals.contains(CardMatchGoal.UPI_REWARDS)

        if (wantsRuPayUpi) {
            score += when {
                card.isRuPayAvailable && card.supportsUpiRewards -> 32.0
                card.isRuPayAvailable -> 18.0
                else -> -25.0
            }
        }

        opt.preferredNetwork?.let { net ->
            score += if (card.networks.contains(net)) 15.0 else -10.0
        }

        if (goals.contains(CardMatchGoal.AIRPORT_LOUNGE)) {
            val hasLounge = !card.loungeAccessSummary.contains("Not included", ignoreCase = true)
            score += if (hasLounge) 20.0 else -15.0
        }

        if (goals.contains(CardMatchGoal.TRAVEL) && card.isZeroOrLowForex) {
            score += 15.0
        }

        if (goals.contains(CardMatchGoal.LIFETIME_FREE)) {
            score += if (card.isLifetimeFree) 25.0 else -20.0
        }

        if (goals.contains(CardMatchGoal.PREMIUM_BENEFITS)) {
            score += if (card.feeTier == CardFeeTier.PREMIUM || card.feeTier == CardFeeTier.MID_TIER) 15.0 else 0.0
        }

        return score.coerceIn(0.0, 100.0)
    }

    private fun computeEligibilityScore(
        card: CreditCardProduct,
        profile: CardMatchUserProfile
    ): Double {
        val opt = profile.optionalProfile
        var score = 70.0 // Neutral profile-fit baseline (never claims guaranteed approval)

        val userIncome = opt.incomeBand?.estimatedMonthlyInr
        val minSuggested = card.minSuggestedMonthlyIncomeInr
        if (userIncome != null && minSuggested != null) {
            score = when {
                userIncome >= minSuggested * 1.25 -> 92.0
                userIncome >= minSuggested -> 80.0
                else -> 38.0
            }
        } else if (card.feeTier == CardFeeTier.PREMIUM && opt.incomeBand != null && userIncome != null && userIncome < 90_000.0) {
            score = 45.0
        }

        when (opt.creditScoreRange) {
            CreditScoreRange.NEW_TO_CREDIT, CreditScoreRange.BELOW_700 -> {
                score = if (card.feeTier == CardFeeTier.PREMIUM) minOf(score, 40.0) else minOf(score, 68.0)
            }
            CreditScoreRange.RANGE_700_749 -> {
                score = minOf(90.0, score + 5.0)
            }
            CreditScoreRange.RANGE_750_PLUS -> {
                score = minOf(95.0, score + 10.0)
            }
            CreditScoreRange.UNKNOWN, null -> Unit
        }

        if (opt.employmentType == EmploymentType.STUDENT && card.feeTier == CardFeeTier.PREMIUM) {
            score = minOf(score, 35.0)
        }

        return score.coerceIn(0.0, 100.0)
    }

    private fun effectiveCategoryEarnRate(
        card: CreditCardProduct,
        category: CardSpendingCategory
    ): Double {
        val explicit = card.categoryRules.firstOrNull { it.category == category }
        if (explicit != null) return explicit.earnRatePercent
        val excludedJoined = card.excludedTransactions.joinToString(" ").lowercase()
        if (category == CardSpendingCategory.FUEL) return 0.0
        if (category == CardSpendingCategory.UTILITIES && excludedJoined.contains("utilit")) return 0.0
        return card.baseRewardPercent
    }

    private fun matchesGoal(card: CreditCardProduct, goal: CardMatchGoal): Boolean {
        return when (goal) {
            CardMatchGoal.CASHBACK -> card.recommendationTags.contains(CardRecommendationCategory.BEST_CASHBACK)
            CardMatchGoal.ONLINE_SHOPPING -> card.bestRateForCategory(CardSpendingCategory.ONLINE_SHOPPING) >= 2.0 ||
                card.recommendationTags.contains(CardRecommendationCategory.BEST_SHOPPING)
            CardMatchGoal.GROCERY -> card.bestRateForCategory(CardSpendingCategory.GROCERIES) >= 1.5
            CardMatchGoal.TRAVEL -> card.recommendationTags.contains(CardRecommendationCategory.BEST_TRAVEL) || card.isZeroOrLowForex
            CardMatchGoal.AIRPORT_LOUNGE -> !card.loungeAccessSummary.contains("Not included", ignoreCase = true)
            CardMatchGoal.FUEL -> card.recommendationTags.contains(CardRecommendationCategory.BEST_FUEL)
            CardMatchGoal.DINING -> card.bestRateForCategory(CardSpendingCategory.DINING) >= 1.5
            CardMatchGoal.ENTERTAINMENT -> card.bestRateForCategory(CardSpendingCategory.ENTERTAINMENT) >= 1.25
            CardMatchGoal.UPI_REWARDS -> card.supportsUpiRewards
            CardMatchGoal.RUPAY -> card.isRuPayAvailable
            CardMatchGoal.LIFETIME_FREE -> card.isLifetimeFree
            CardMatchGoal.LOW_ANNUAL_FEE -> card.annualFeeInr in 0.0..1_000.0
            CardMatchGoal.PREMIUM_BENEFITS -> card.feeTier == CardFeeTier.PREMIUM || card.feeTier == CardFeeTier.MID_TIER
        }
    }

    private fun buildMatchReasons(
        card: CreditCardProduct,
        estimate: CardRewardEstimate,
        profile: CardMatchUserProfile
    ): List<String> {
        val reasons = mutableListOf<String>()
        val topUserCategories = CardSpendingCategory.entries
            .map { it to profile.monthlySpending.amountFor(it) }
            .filter { it.second > 0.0 }
            .sortedByDescending { it.second }
            .take(2)

        topUserCategories.forEach { (cat, _) ->
            val rule = card.categoryRules.firstOrNull { it.category == cat }
            if (rule != null && rule.earnRatePercent >= 1.5) {
                reasons.add("${formatPercent(rule.earnRatePercent)} earn rate on ${cat.label} (${rule.partnerNote})")
            }
        }

        if (card.isLifetimeFree) {
            reasons.add("Lifetime Free card (₹0 joining & ₹0 annual fee)")
        } else if (estimate.feeWaivedBySpend && card.annualFeeWaiverSpendInr != null) {
            reasons.add("Estimated annual spend meets ₹${formatWhole(card.annualFeeWaiverSpendInr)} renewal fee waiver threshold")
        }

        if ((profile.optionalProfile.preferRuPayUpi || profile.selectedGoals.contains(CardMatchGoal.RUPAY) || profile.selectedGoals.contains(CardMatchGoal.UPI_REWARDS)) &&
            card.isRuPayAvailable
        ) {
            reasons.add(
                if (card.supportsUpiRewards) {
                    "RuPay UPI rewards enabled (${formatPercent(card.upiRewardRatePercent)} UPI rate)"
                } else {
                    "Available on RuPay network for UPI payments"
                }
            )
        }

        if (card.isZeroOrLowForex && profile.selectedGoals.contains(CardMatchGoal.TRAVEL)) {
            reasons.add("Low international forex markup: ${card.forexMarkupText}")
        }

        if (reasons.isEmpty()) {
            reasons.addAll(card.pros.take(2))
        }
        return reasons.distinct().take(4)
    }

    private fun buildImportantWarnings(
        card: CreditCardProduct,
        estimate: CardRewardEstimate,
        profile: CardMatchUserProfile
    ): List<String> {
        val warnings = mutableListOf<String>()
        if (estimate.cappedNotices.isNotEmpty()) {
            warnings.add(estimate.cappedNotices.first())
        }
        if (card.importantLimitations.isNotEmpty()) {
            warnings.add(card.importantLimitations.first())
        }
        if (estimate.estimatedNetBenefitInr < 0.0 && profile.monthlySpending.totalMonthlySpendInr > 0.0) {
            warnings.add("Estimated renewal fee exceeds calculated rewards at your entered monthly spend.")
        }
        if (card.officialIncomeEligibility.contains("Not verified", ignoreCase = true) ||
            card.officialCreditScorePolicy.contains("Not verified", ignoreCase = true)
        ) {
            warnings.add("Exact approval eligibility criteria are not verified; final approval rests with ${card.bankName}.")
        }
        return warnings.distinct().take(3)
    }

    private fun round1(v: Double): Double = (v * 10.0).roundToLong() / 10.0

    private fun formatPercent(v: Double): String =
        if (v % 1.0 == 0.0) "${v.toInt()}%" else "$v%"

    private fun formatWhole(value: Double): String {
        return java.text.NumberFormat.getNumberInstance(java.util.Locale("en", "IN"))
            .apply { maximumFractionDigits = 0 }
            .format(value.roundToLong())
    }
}
