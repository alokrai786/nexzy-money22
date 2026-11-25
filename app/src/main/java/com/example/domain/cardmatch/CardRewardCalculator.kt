package com.example.domain.cardmatch

import com.example.model.CardMatchUserProfile
import com.example.model.CardRewardEstimate
import com.example.model.CardSpendingCategory
import com.example.model.CategoryRewardEstimateDetail
import com.example.model.CategoryRewardRule
import com.example.model.CreditCardProduct
import com.example.model.MonthlySpendingProfile
import kotlin.math.min
import kotlin.math.roundToLong

/**
 * Deterministic reward, cap, exclusion, fee waiver, and net-benefit estimator for Indian credit cards.
 * Operates purely locally on bundled official rate rules without external tracking or guesswork.
 */
object CardRewardCalculator {

    private data class RawCategoryCalculation(
        val category: CardSpendingCategory,
        val monthlySpendInr: Double,
        val rule: CategoryRewardRule?,
        val uncappedMonthlyRewardInr: Double,
        val ruleCappedMonthlyRewardInr: Double,
        val appliedCapNote: String?,
        val isAcceleratedRule: Boolean
    )

    fun estimateRewards(
        card: CreditCardProduct,
        profile: CardMatchUserProfile
    ): CardRewardEstimate = estimateRewards(card, profile.monthlySpending)

    fun estimateRewards(
        card: CreditCardProduct,
        spending: MonthlySpendingProfile
    ): CardRewardEstimate {
        val totalMonthlySpend = spending.totalMonthlySpendInr
        val totalAnnualSpend = totalMonthlySpend * 12.0

        if (totalAnnualSpend <= 0.0) {
            val yearlyFee = card.effectiveAnnualFeeWithGstInr
            return CardRewardEstimate(
                estimatedYearlyRewardsInr = 0.0,
                estimatedYearlyFeeInr = yearlyFee,
                feeWaivedBySpend = card.annualFeeInr <= 0.0,
                estimatedNetBenefitInr = -yearlyFee,
                effectiveRewardRatePercent = 0.0,
                categoryBreakdown = emptyList(),
                cappedNotices = buildZeroSpendNotices(card),
                dataSufficiencyNote = buildDataSufficiencyNote(card, totalAnnualSpend = 0.0)
            )
        }

        val excludedJoined = card.excludedTransactions.joinToString(" ").lowercase()
        val rawCalculations = CardSpendingCategory.entries.mapNotNull { category ->
            val monthlySpend = spending.amountFor(category)
            if (monthlySpend <= 0.0) return@mapNotNull null

            val explicitRule = card.categoryRules.firstOrNull { it.category == category }
            if (explicitRule != null) {
                val rate = explicitRule.earnRatePercent.coerceAtLeast(0.0)
                val uncappedMonthly = monthlySpend * (rate / 100.0)
                var cappedMonthly = uncappedMonthly
                var note: String? = null

                explicitRule.monthlyCapInr?.let { cap ->
                    if (cappedMonthly > cap) {
                        cappedMonthly = cap
                        note = "Monthly cap of ₹${formatWhole(cap)} applied on ${category.label}"
                    }
                }
                explicitRule.quarterlyCapInr?.let { qCap ->
                    val monthlyEquivalent = qCap / 3.0
                    if (cappedMonthly > monthlyEquivalent) {
                        cappedMonthly = monthlyEquivalent
                        note = "Quarterly cap of ₹${formatWhole(qCap)} applied on ${category.label}"
                    }
                }
                explicitRule.annualCapInr?.let { aCap ->
                    val monthlyEquivalent = aCap / 12.0
                    if (cappedMonthly > monthlyEquivalent) {
                        cappedMonthly = monthlyEquivalent
                        note = "Annual cap of ₹${formatWhole(aCap)} applied on ${category.label}"
                    }
                }

                RawCategoryCalculation(
                    category = category,
                    monthlySpendInr = monthlySpend,
                    rule = explicitRule,
                    uncappedMonthlyRewardInr = uncappedMonthly,
                    ruleCappedMonthlyRewardInr = cappedMonthly,
                    appliedCapNote = note,
                    isAcceleratedRule = true
                )
            } else {
                val isExcluded = isCategoryExcludedFromBase(category, excludedJoined)
                val rate = if (isExcluded) 0.0 else card.baseRewardPercent.coerceAtLeast(0.0)
                val uncappedMonthly = monthlySpend * (rate / 100.0)
                val note = if (isExcluded) {
                    "${category.label} earns 0% rewards per issuer exclusions"
                } else {
                    null
                }

                RawCategoryCalculation(
                    category = category,
                    monthlySpendInr = monthlySpend,
                    rule = null,
                    uncappedMonthlyRewardInr = uncappedMonthly,
                    ruleCappedMonthlyRewardInr = uncappedMonthly,
                    appliedCapNote = note,
                    isAcceleratedRule = false
                )
            }
        }

        val finalMonthlyByCategory = rawCalculations.associate {
            it.category to it.ruleCappedMonthlyRewardInr
        }.toMutableMap()
        val notesByCategory = rawCalculations.associate {
            it.category to it.appliedCapNote
        }.toMutableMap()
        val notices = mutableListOf<String>()

        // 1. Enforce shared-rule monthly caps (e.g. Swiggy Dineout + Instamart ₹1,500 shared cap, BPCL 5,000 RP shared cap)
        val sharedCapGroups = rawCalculations
            .filter { calc ->
                val rule = calc.rule
                calc.isAcceleratedRule &&
                    rule != null &&
                    rule.monthlyCapInr != null &&
                    (rule.partnerNote.contains("share", ignoreCase = true) ||
                        rawCalculations.count { other ->
                            other.isAcceleratedRule &&
                                other.rule?.monthlyCapInr == rule.monthlyCapInr &&
                                other.rule?.partnerNote?.contains("share", ignoreCase = true) == true
                        } > 0)
            }
            .groupBy { it.rule!!.monthlyCapInr!! }

        sharedCapGroups.forEach { (sharedCap, items) ->
            if (items.size > 1) {
                val sum = items.sumOf { finalMonthlyByCategory[it.category] ?: 0.0 }
                if (sum > sharedCap && sum > 0.0) {
                    val ratio = sharedCap / sum
                    items.forEach { item ->
                        finalMonthlyByCategory[item.category] =
                            (finalMonthlyByCategory[item.category] ?: 0.0) * ratio
                        notesByCategory[item.category] =
                            "Shared monthly cap of ₹${formatWhole(sharedCap)} applied"
                    }
                    notices.add("Shared ₹${formatWhole(sharedCap)}/month partner cap applied across ${items.joinToString(", ") { it.category.label }}")
                }
            }
        }

        // 2. Enforce overall combined monthly accelerated cap if declared on the card
        card.combinedMonthlyAcceleratedCapInr?.let { combinedCap ->
            val acceleratedItems = rawCalculations.filter { it.isAcceleratedRule }
            val acceleratedSum = acceleratedItems.sumOf { finalMonthlyByCategory[it.category] ?: 0.0 }
            if (acceleratedSum > combinedCap && acceleratedSum > 0.0) {
                val ratio = combinedCap / acceleratedSum
                acceleratedItems.forEach { item ->
                    finalMonthlyByCategory[item.category] =
                        (finalMonthlyByCategory[item.category] ?: 0.0) * ratio
                    notesByCategory[item.category] =
                        "Combined accelerated cap of ₹${formatWhole(combinedCap)}/mo applied"
                }
                notices.add("Combined accelerated reward cap of ₹${formatWhole(combinedCap)}/month applied")
            }
        }

        // 3. Enforce base monthly cap across non-accelerated base categories
        card.baseMonthlyCapInr?.let { baseCap ->
            val baseItems = rawCalculations.filter { !it.isAcceleratedRule }
            val baseSum = baseItems.sumOf { finalMonthlyByCategory[it.category] ?: 0.0 }
            if (baseSum > baseCap && baseSum > 0.0) {
                val ratio = baseCap / baseSum
                baseItems.forEach { item ->
                    finalMonthlyByCategory[item.category] =
                        (finalMonthlyByCategory[item.category] ?: 0.0) * ratio
                    notesByCategory[item.category] =
                        "Base reward cap of ₹${formatWhole(baseCap)}/mo applied"
                }
                notices.add("Base reward cap of ₹${formatWhole(baseCap)}/month applied")
            }
        }

        val breakdown = rawCalculations.map { raw ->
            val cappedMonthly = finalMonthlyByCategory[raw.category] ?: 0.0
            val note = notesByCategory[raw.category]
            if (note != null && !notices.contains(note)) {
                notices.add(note)
            }
            CategoryRewardEstimateDetail(
                category = raw.category,
                annualSpendInr = roundInr(raw.monthlySpendInr * 12.0),
                uncappedRewardInr = roundInr(raw.uncappedMonthlyRewardInr * 12.0),
                cappedRewardInr = roundInr(cappedMonthly * 12.0),
                appliedCapNote = note
            )
        }

        val grossAnnualRewards = breakdown.sumOf { it.cappedRewardInr }
        val annualRedemptionCost = if (card.redemptionCostInr > 0.0 && grossAnnualRewards > 0.0) {
            val withGst = if (card.gstApplicable) card.redemptionCostInr * 1.18 else card.redemptionCostInr
            notices.add("Deducted estimated ₹${formatWhole(withGst)} annual reward redemption fee")
            withGst
        } else {
            0.0
        }

        val netAnnualRewards = (grossAnnualRewards - annualRedemptionCost).coerceAtLeast(0.0)

        val feeWaivedBySpend = when {
            card.annualFeeInr <= 0.0 -> true
            card.annualFeeWaiverSpendInr != null -> totalAnnualSpend >= card.annualFeeWaiverSpendInr
            else -> false
        }

        val estimatedYearlyFee = if (feeWaivedBySpend) 0.0 else card.effectiveAnnualFeeWithGstInr
        if (feeWaivedBySpend && card.annualFeeInr > 0.0 && card.annualFeeWaiverSpendInr != null) {
            notices.add(
                "Annual fee waived (annual spend ₹${formatWhole(totalAnnualSpend)} meets ₹${formatWhole(card.annualFeeWaiverSpendInr)} threshold)"
            )
        } else if (card.joiningFeeInr > 0.0 && card.annualFeeWaiverSpendInr != null && feeWaivedBySpend) {
            notices.add("Note: Year 1 joining fee still applies unless waived by issuer offer")
        }

        val roundedRewards = roundInr(netAnnualRewards)
        val roundedFee = roundInr(estimatedYearlyFee)
        val netBenefit = roundInr(roundedRewards - roundedFee)
        val effectiveRate = if (totalAnnualSpend > 0.0) {
            ((roundedRewards / totalAnnualSpend) * 10000.0).roundToLong() / 100.0
        } else {
            0.0
        }

        return CardRewardEstimate(
            estimatedYearlyRewardsInr = roundedRewards,
            estimatedYearlyFeeInr = roundedFee,
            feeWaivedBySpend = feeWaivedBySpend,
            estimatedNetBenefitInr = netBenefit,
            effectiveRewardRatePercent = effectiveRate,
            categoryBreakdown = breakdown,
            cappedNotices = notices.distinct(),
            dataSufficiencyNote = buildDataSufficiencyNote(card, totalAnnualSpend)
        )
    }

    private fun isCategoryExcludedFromBase(
        category: CardSpendingCategory,
        excludedLowercase: String
    ): Boolean {
        return when (category) {
            CardSpendingCategory.FUEL -> true // Standard Indian cards exclude fuel unless explicit rule exists
            CardSpendingCategory.UTILITIES -> excludedLowercase.contains("utilit")
            else -> false
        }
    }

    private fun buildZeroSpendNotices(card: CreditCardProduct): List<String> {
        val list = mutableListOf("Enter monthly spending to estimate yearly rewards and fee waiver impact.")
        if (card.annualFeeInr > 0.0) {
            list.add("Estimated renewal fee ₹${formatWhole(card.effectiveAnnualFeeWithGstInr)} (incl. 18% GST) applies unless spend waiver is met.")
        }
        return list
    }

    private fun buildDataSufficiencyNote(
        card: CreditCardProduct,
        totalAnnualSpend: Double
    ): String {
        val pointNote = if (card.pointValueInr != null) {
            "Assumes 1 ${card.rewardUnitType.label} ≈ ₹${card.pointValueInr}"
        } else {
            "Point conversion value varies by redemption partner"
        }
        val expiryNote = if (card.rewardExpiryPolicy.contains("Not verified", ignoreCase = true)) {
            " • Expiry: Not verified"
        } else {
            " • Expiry: ${card.rewardExpiryPolicy}"
        }
        val spendSuffix = if (totalAnnualSpend <= 0.0) " • ₹0 spend entered" else ""
        return "$pointNote$expiryNote$spendSuffix"
    }

    private fun roundInr(value: Double): Double =
        min(value.coerceAtLeast(-10_000_000.0), 100_000_000.0).let {
            (it * 100.0).roundToLong() / 100.0
        }

    private fun formatWhole(value: Double): String {
        return java.text.NumberFormat.getNumberInstance(java.util.Locale("en", "IN"))
            .apply { maximumFractionDigits = 0 }
            .format(value.roundToLong())
    }
}
