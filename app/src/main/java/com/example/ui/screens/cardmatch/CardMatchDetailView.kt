package com.example.ui.screens.cardmatch

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CardMatchDisclaimers
import com.example.model.CardMatchEvaluation

@Composable
internal fun CardMatchDetailView(
    evaluation: CardMatchEvaluation,
    isCompared: Boolean,
    palette: CardMatchPalette,
    onToggleCompare: () -> Unit,
    modifier: Modifier = Modifier
) {
    val card = evaluation.card
    val estimate = evaluation.rewardEstimate
    val uriHandler = LocalUriHandler.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("card_match_detail_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            CreditCardMockupBanner(
                card = card,
                netBenefitInr = estimate.estimatedNetBenefitInr,
                matchScore = evaluation.matchScore
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CardDataConfidenceBadge(
                    confidence = card.dataConfidence,
                    palette = palette
                )
                Text(
                    text = "Verified: ${card.lastVerifiedDate}",
                    color = palette.secondaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.testTag("card_match_detail_verified_date")
                )
            }
        }

        item {
            OutlinedButton(
                onClick = onToggleCompare,
                border = BorderStroke(1.dp, palette.buttonBlue),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("card_match_detail_compare_button")
            ) {
                Text(
                    text = if (isCompared) "Remove from Compare" else "Add to Compare (Up to 3 Cards)",
                    color = palette.accentBlue,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Net Yearly Benefit Breakdown
        item {
            DetailSectionCard(title = "Estimated Yearly Reward Math", palette = palette) {
                DetailMetricRow("Estimated Yearly Rewards", formatInr(estimate.estimatedYearlyRewardsInr), palette)
                DetailMetricRow(
                    "Estimated Renewal Fee",
                    if (estimate.feeWaivedBySpend && card.annualFeeInr > 0.0) {
                        "₹0 (Waived on spend)"
                    } else {
                        formatInr(estimate.estimatedYearlyFeeInr)
                    },
                    palette
                )
                HorizontalDivider(color = palette.border, modifier = Modifier.padding(vertical = 4.dp))
                DetailMetricRow(
                    "Net Yearly Benefit",
                    "${formatInr(estimate.estimatedNetBenefitInr, includeSign = true)}/yr",
                    palette,
                    valueColor = palette.benefitHighlight,
                    boldValue = true
                )
                DetailMetricRow(
                    "Effective Reward Rate",
                    formatRatePercent(estimate.effectiveRewardRatePercent),
                    palette
                )
                if (estimate.categoryBreakdown.isNotEmpty()) {
                    HorizontalDivider(color = palette.border, modifier = Modifier.padding(vertical = 4.dp))
                    Text(
                        text = "Category Breakdown (After Caps)",
                        color = palette.secondaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    estimate.categoryBreakdown.forEach { detail ->
                        DetailMetricRow(
                            detail.category.label,
                            "${formatInr(detail.cappedRewardInr)}/yr",
                            palette
                        )
                        detail.appliedCapNote?.let { note ->
                            Text(
                                text = "• $note",
                                color = palette.warningText,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
                Text(
                    text = estimate.dataSufficiencyNote,
                    color = palette.secondaryText,
                    fontSize = 11.5.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        // Fees & Reward Rules
        item {
            DetailSectionCard(title = "Fees, Caps & Redemption Terms", palette = palette) {
                DetailMetricRow("Fee Schedule", card.feeSummaryText, palette)
                DetailMetricRow("Joining Fee (incl. GST)", formatInr(card.effectiveJoiningFeeWithGstInr), palette)
                DetailMetricRow("Annual Fee (incl. GST)", formatInr(card.effectiveAnnualFeeWithGstInr), palette)
                DetailMetricRow(
                    "Fee Waiver Threshold",
                    card.annualFeeWaiverSpendInr?.let { "${formatInr(it)} annual spend" } ?: "None",
                    palette
                )
                DetailMetricRow("Reward Unit", card.rewardUnitType.label, palette)
                DetailMetricRow("Base Earn Rate", formatRatePercent(card.baseRewardPercent), palette)
                DetailMetricRow("Redemption Cost", if (card.redemptionCostInr > 0.0) "${formatInr(card.redemptionCostInr)} + GST" else "₹0", palette)
                DetailMetricRow("Expiry Policy", card.rewardExpiryPolicy, palette)
                DetailMetricRow("Min Spend / Condition", card.minimumSpendRule, palette)
                DetailMetricRow("Redemption Rules", card.redemptionRestrictions, palette)
            }
        }

        // Accelerated Category Rules
        if (card.categoryRules.isNotEmpty()) {
            item {
                DetailSectionCard(title = "Accelerated Earn Rules & Caps", palette = palette) {
                    card.categoryRules.forEach { rule ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${rule.category.label} • ${formatRatePercent(rule.earnRatePercent)}",
                                color = palette.accentBlue,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = rule.partnerNote,
                                color = palette.primaryText,
                                fontSize = 12.sp
                            )
                            val capSummary = listOfNotNull(
                                rule.monthlyCapInr?.let { "Monthly cap ${formatInr(it)}" },
                                rule.quarterlyCapInr?.let { "Quarterly cap ${formatInr(it)}" },
                                rule.annualCapInr?.let { "Annual cap ${formatInr(it)}" }
                            ).joinToString(" • ")
                            if (capSummary.isNotEmpty()) {
                                Text(
                                    text = capSummary,
                                    color = palette.warningText,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }
        }

        // Lifestyle & Travel Perks
        item {
            DetailSectionCard(title = "Lounge, Fuel, Travel & UPI Benefits", palette = palette) {
                DetailLabeledParagraph("Airport Lounge Access", card.loungeAccessSummary, palette)
                DetailLabeledParagraph("Fuel Benefits", card.fuelBenefitsSummary, palette)
                DetailLabeledParagraph("Travel & Forex", "${card.travelBenefitsSummary} (Forex: ${card.forexMarkupText})", palette)
                DetailLabeledParagraph("Shopping Benefits", card.shoppingBenefitsSummary, palette)
                DetailLabeledParagraph("Dining Benefits", card.diningBenefitsSummary, palette)
                DetailLabeledParagraph("RuPay / UPI Support", card.upiCompatibilitySummary, palette)
            }
        }

        // Exclusions & Limitations
        item {
            DetailSectionCard(title = "Excluded Spends & Limitations", palette = palette) {
                card.excludedTransactions.forEach { ex ->
                    Text(
                        text = "• Excluded: $ex",
                        color = palette.primaryText,
                        fontSize = 12.sp
                    )
                }
                card.importantLimitations.forEach { lim ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = "Limitation",
                            tint = palette.warningText,
                            modifier = Modifier.size(15.dp).padding(top = 2.dp)
                        )
                        Text(
                            text = lim,
                            color = palette.secondaryText,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // Eligibility & Pros/Cons
        item {
            DetailSectionCard(title = "Eligibility & Verification", palette = palette) {
                DetailLabeledParagraph(
                    "Income Criteria",
                    card.officialIncomeEligibility,
                    palette,
                    modifier = Modifier.testTag("card_match_detail_income_eligibility")
                )
                DetailLabeledParagraph(
                    "Credit Score Policy",
                    card.officialCreditScorePolicy,
                    palette,
                    modifier = Modifier.testTag("card_match_detail_credit_policy")
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Pros",
                    color = palette.benefitHighlight,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                card.pros.forEach { pro ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = palette.benefitHighlight,
                            modifier = Modifier.size(14.dp).padding(top = 2.dp)
                        )
                        Text(text = pro, color = palette.primaryText, fontSize = 12.sp)
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Cons",
                    color = palette.warningText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                card.cons.forEach { con ->
                    Text(text = "• $con", color = palette.secondaryText, fontSize = 12.sp)
                }
            }
        }

        // Official Bank Sources
        item {
            DetailSectionCard(title = "Official Issuer Sources", palette = palette) {
                card.officialSources.forEach { src ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                runCatching { uriHandler.openUri(src.url) }
                            }
                            .testTag("card_match_official_source_${card.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = src.label,
                                    color = palette.accentBlue,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = src.url,
                                    color = palette.secondaryText,
                                    fontSize = 11.sp
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = "Open official issuer URL",
                                tint = palette.accentBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Transparency & Regulatory Footer
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.surfaceElevated,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = CardMatchDisclaimers.GENERAL_DISCLAIMER,
                        color = palette.secondaryText,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )
                    Text(
                        text = CardMatchDisclaimers.AFFILIATE_DISCLOSURE,
                        color = palette.secondaryText,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailSectionCard(
    title: String,
    palette: CardMatchPalette,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                color = palette.primaryText,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold
            )
            content()
        }
    }
}

@Composable
private fun DetailMetricRow(
    label: String,
    value: String,
    palette: CardMatchPalette,
    valueColor: Color = palette.primaryText,
    boldValue: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            color = palette.secondaryText,
            fontSize = 12.5.sp,
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 12.5.sp,
            fontWeight = if (boldValue) FontWeight.Black else FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun DetailLabeledParagraph(
    label: String,
    body: String,
    palette: CardMatchPalette,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            color = palette.accentBlue,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = body,
            color = palette.primaryText,
            fontSize = 12.5.sp,
            lineHeight = 17.sp
        )
    }
}
