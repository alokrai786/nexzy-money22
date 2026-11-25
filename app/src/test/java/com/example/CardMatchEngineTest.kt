package com.example

import com.example.data.repository.IndianCreditCardRepository
import com.example.domain.cardmatch.CardMatchEngine
import com.example.domain.cardmatch.CardRewardCalculator
import com.example.model.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CardMatchEngineTest {

    @Test
    fun `repository contains 20 active verified Indian cards with official HTTPS sources and zero ungrounded guesses`() {
        val cards = IndianCreditCardRepository.activeVerifiedCards()
        assertEquals(20, cards.size)

        cards.forEach { card ->
            assertTrue("${card.id} must be active", card.isActive)
            assertTrue("${card.id} must have official HTTPS URLs", card.officialSources.isNotEmpty() && card.officialSources.all { it.url.startsWith("https://") })
            assertEquals(IndianCreditCardRepository.DATASET_VERIFIED_DATE, card.lastVerifiedDate)
            assertTrue("${card.id} must list excluded transactions", card.excludedTransactions.isNotEmpty())
            assertTrue("${card.id} must list pros", card.pros.isNotEmpty())
            assertTrue("${card.id} must list cons", card.cons.isNotEmpty())
        }

        // Verify unverified underwriting criteria are explicitly marked Not verified
        val sbiCashback = IndianCreditCardRepository.findById("sbi_cashback")!!
        assertTrue(sbiCashback.officialIncomeEligibility.contains("Not verified", ignoreCase = true))
        assertTrue(sbiCashback.officialCreditScorePolicy.contains("Not verified", ignoreCase = true))
    }

    @Test
    fun `zero spend and negative or NaN spend inputs are sanitized safely without crashes`() {
        val invalidProfile = MonthlySpendingProfile.of(
            CardSpendingCategory.ONLINE_SHOPPING to -5_000.0,
            CardSpendingCategory.DINING to Double.NaN,
            CardSpendingCategory.TRAVEL to Double.POSITIVE_INFINITY
        )
        assertEquals(0.0, invalidProfile.totalMonthlySpendInr, 0.001)
        assertEquals(0.0, invalidProfile.totalAnnualSpendInr, 0.001)

        val sbiCashback = IndianCreditCardRepository.findById("sbi_cashback")!!
        val estimate = CardRewardCalculator.estimateRewards(sbiCashback, invalidProfile)

        assertEquals(0.0, estimate.estimatedYearlyRewardsInr, 0.001)
        assertEquals(0.0, estimate.effectiveRewardRatePercent, 0.001)
        // ₹999 + 18% GST = ₹1,178.82
        assertEquals(999.0 * 1.18, estimate.estimatedYearlyFeeInr, 0.01)
        assertEquals(-(999.0 * 1.18), estimate.estimatedNetBenefitInr, 0.01)
    }

    @Test
    fun `SBI Cashback enforces 5 percent online monthly cap, excludes fuel and utilities, and waives fee at 2L spend`() {
        val sbiCashback = IndianCreditCardRepository.findById("sbi_cashback")!!
        // ₹60,000/mo online -> uncapped 5% is ₹3,000/mo, capped at ₹2,000/mo (₹24,000/yr)
        // ₹5,000/mo fuel -> excluded (₹0)
        // ₹5,000/mo utilities -> excluded (₹0)
        // Total annual spend = ₹8,40,000 >= ₹2,00,000 waiver -> ₹0 annual fee
        val profile = CardMatchUserProfile(
            selectedGoals = setOf(CardMatchGoal.CASHBACK, CardMatchGoal.ONLINE_SHOPPING),
            monthlySpending = MonthlySpendingProfile.of(
                CardSpendingCategory.ONLINE_SHOPPING to 60_000.0,
                CardSpendingCategory.FUEL to 5_000.0,
                CardSpendingCategory.UTILITIES to 5_000.0
            ),
            feePreference = CardFeePreference.LOW_ANNUAL_FEE
        )

        val estimate = CardRewardCalculator.estimateRewards(sbiCashback, profile)

        assertEquals(24_000.0, estimate.estimatedYearlyRewardsInr, 0.01)
        assertTrue(estimate.feeWaivedBySpend)
        assertEquals(0.0, estimate.estimatedYearlyFeeInr, 0.01)
        assertEquals(24_000.0, estimate.estimatedNetBenefitInr, 0.01)

        val fuelDetail = estimate.categoryBreakdown.first { it.category == CardSpendingCategory.FUEL }
        val utilityDetail = estimate.categoryBreakdown.first { it.category == CardSpendingCategory.UTILITIES }
        assertEquals(0.0, fuelDetail.cappedRewardInr, 0.01)
        assertEquals(0.0, utilityDetail.cappedRewardInr, 0.01)
    }

    @Test
    fun `Swiggy HDFC enforces shared 1500 monthly cap across dining and groceries`() {
        val swiggyHdfc = IndianCreditCardRepository.findById("swiggy_hdfc")!!
        // ₹15,000 Dining (10% = ₹1,500) + ₹15,000 Groceries (10% = ₹1,500) -> shares ₹1,500/mo cap -> ₹18,000/yr total
        val profile = MonthlySpendingProfile.of(
            CardSpendingCategory.DINING to 15_000.0,
            CardSpendingCategory.GROCERIES to 15_000.0
        )

        val estimate = CardRewardCalculator.estimateRewards(swiggyHdfc, profile)
        assertEquals(18_000.0, estimate.estimatedYearlyRewardsInr, 0.01)
        assertTrue(estimate.feeWaivedBySpend) // ₹3,60,000 >= ₹2,00,000
    }

    @Test
    fun `all 8 recommendation categories populate cleanly and exclude inactive or unverified cards`() {
        val profile = CardMatchUserProfile(
            selectedGoals = setOf(CardMatchGoal.CASHBACK, CardMatchGoal.RUPAY, CardMatchGoal.TRAVEL),
            monthlySpending = MonthlySpendingProfile.of(
                CardSpendingCategory.ONLINE_SHOPPING to 15_000.0,
                CardSpendingCategory.GROCERIES to 8_000.0,
                CardSpendingCategory.FUEL to 4_000.0,
                CardSpendingCategory.TRAVEL to 6_000.0
            ),
            feePreference = CardFeePreference.ANNUAL_FEE_JUSTIFIED
        )

        val fakeUnverifiedCard = IndianCreditCardRepository.allCards.first().copy(
            id = "unverified_dummy",
            cardName = "Unverified Dummy Card",
            dataConfidence = CardDataConfidence.NOT_VERIFIED
        )

        val buckets = CardMatchEngine.buildCategoryRecommendations(
            profile = profile,
            cards = IndianCreditCardRepository.allCards + fakeUnverifiedCard
        )

        assertEquals(CardRecommendationCategory.entries.size, buckets.size)
        buckets.forEach { bucket ->
            assertTrue("${bucket.category.name} must not be empty", bucket.evaluations.isNotEmpty())
            assertFalse(
                "NOT_VERIFIED cards must be excluded from ${bucket.category.name}",
                bucket.evaluations.any { it.card.id == "unverified_dummy" }
            )
        }

        // Verify Lifetime Free bucket contains only ₹0 fee cards
        val ltfBucket = buckets.first { it.category == CardRecommendationCategory.BEST_LIFETIME_FREE }
        assertTrue(ltfBucket.evaluations.all { it.card.isLifetimeFree })

        // Verify RuPay/UPI bucket contains only RuPay-available cards
        val rupayBucket = buckets.first { it.category == CardRecommendationCategory.BEST_RUPAY_UPI }
        assertTrue(rupayBucket.evaluations.all { it.card.isRuPayAvailable })
    }

    @Test
    fun `configurable scoring weights influence rankings transparently`() {
        val profile = CardMatchUserProfile(
            selectedGoals = setOf(CardMatchGoal.LIFETIME_FREE, CardMatchGoal.ONLINE_SHOPPING),
            monthlySpending = MonthlySpendingProfile.of(
                CardSpendingCategory.ONLINE_SHOPPING to 10_000.0
            ),
            feePreference = CardFeePreference.LIFETIME_FREE_ONLY
        )

        val heavyFeeWeights = CardMatchWeights(
            spendingCategoryMatch = 0.05,
            estimatedRewardValue = 0.05,
            annualFeesVsBenefits = 0.80,
            userPreferences = 0.05,
            eligibilityConfidence = 0.05
        )

        val ranked = CardMatchEngine.evaluateCards(profile = profile, weights = heavyFeeWeights)
        assertTrue(ranked.first().card.isLifetimeFree)
        assertTrue(ranked.first().matchReasons.isNotEmpty())
        assertTrue(ranked.first().importantWarnings.isNotEmpty())
    }

    @Test
    fun `dataset staleness check flags stale or malformed dates accurately`() {
        assertFalse(CardMatchEngine.isCardStale("2026-11-21", referenceDate = "2026-11-21"))
        assertFalse(CardMatchEngine.isCardStale("2026-08-01", referenceDate = "2026-11-21"))
        assertTrue(CardMatchEngine.isCardStale("2025-01-01", referenceDate = "2026-11-21"))
        assertTrue(CardMatchEngine.isCardStale("invalid-date", referenceDate = "2026-11-21"))
    }
}
