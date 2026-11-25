package com.example.ui.screens.cardmatch

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CardMatchDisclaimers
import com.example.model.CardMatchEvaluation

import com.example.ui.theme.FinancialFigureStyle

@Composable
internal fun CardMatchCompareView(
    comparedEvaluations: List<CardMatchEvaluation>,
    palette: CardMatchPalette,
    onOpenDetail: (CardMatchEvaluation) -> Unit,
    onRemoveFromCompare: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val cardsToCompare = comparedEvaluations.take(3)
    val horizontalScrollState = rememberScrollState()

    if (cardsToCompare.size < 2) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Select at least 2 cards (up to 3) from Results to compare them side by side.",
                color = palette.secondaryText,
                fontSize = 14.sp
            )
        }
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("card_match_compare_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Card Headers Strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(horizontalScrollState),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                cardsToCompare.forEach { eval ->
                    val card = eval.card
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.heroCardBackground,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier
                            .width(if (cardsToCompare.size == 2) 172.dp else 184.dp)
                            .testTag("card_match_compare_header_${card.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = card.bankName,
                                    color = com.example.ui.theme.CardMatchDarkSecondaryText,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onRemoveFromCompare(card.id) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove ${card.cardName} from comparison",
                                        tint = com.example.ui.theme.CardMatchDarkSecondaryText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = card.cardName,
                                color = Color.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "${eval.matchScore}/100 Fit • ${formatInr(eval.rewardEstimate.estimatedNetBenefitInr, includeSign = true)}/yr",
                                color = com.example.ui.theme.CardMatchLime,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                style = FinancialFigureStyle
                            )
                            TextButton(
                                onClick = { onOpenDetail(eval) },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text(
                                    text = "View Details →",
                                    color = Color(0xFF9AC5FF),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        val rows: List<Pair<String, (CardMatchEvaluation) -> String>> = listOf(
            "Estimated Net Benefit" to { "${formatInr(it.rewardEstimate.estimatedNetBenefitInr, includeSign = true)} / year" },
            "Estimated Yearly Rewards" to { "${formatInr(it.rewardEstimate.estimatedYearlyRewardsInr)} / year" },
            "Effective Reward Rate" to { formatRatePercent(it.rewardEstimate.effectiveRewardRatePercent) },
            "Joining & Annual Fee" to {
                "Join: ${formatInr(it.card.effectiveJoiningFeeWithGstInr)} | Annual: ${formatInr(it.card.effectiveAnnualFeeWithGstInr)}"
            },
            "Fee Waiver Condition" to {
                val waiver = it.card.annualFeeWaiverSpendInr?.let { amt -> "${formatInr(amt)} annual spend" } ?: "No waiver / N/A"
                val status = if (it.rewardEstimate.feeWaivedBySpend && it.card.annualFeeInr > 0.0) " (Waived at your spend)" else ""
                waiver + status
            },
            "Caps & Exclusions" to {
                val capNote = it.card.importantLimitations.firstOrNull() ?: "Standard issuer limits"
                val excl = it.card.excludedTransactions.firstOrNull() ?: "Check issuer MITC"
                "$capNote • Excluded: $excl"
            },
            "Airport Lounge Access" to { it.card.loungeAccessSummary },
            "Fuel Benefits" to { it.card.fuelBenefitsSummary },
            "Travel Benefits" to { it.card.travelBenefitsSummary },
            "Shopping Benefits" to { it.card.shoppingBenefitsSummary },
            "Dining Benefits" to { it.card.diningBenefitsSummary },
            "RuPay / UPI Compatibility" to { it.card.upiCompatibilitySummary },
            "Forex Markup" to { it.card.forexMarkupText },
            "Data Confidence & Verified" to { "${it.card.dataConfidence.label} (${it.card.lastVerifiedDate})" }
        )

        rows.forEach { (attributeTitle, valueExtractor) ->
            item(key = "cmp_${attributeTitle}") {
                CompareAttributeBlock(
                    attributeTitle = attributeTitle,
                    evaluations = cardsToCompare,
                    valueExtractor = valueExtractor,
                    scrollState = horizontalScrollState,
                    palette = palette
                )
            }
        }

        item {
            Text(
                text = CardMatchDisclaimers.GENERAL_DISCLAIMER,
                color = palette.secondaryText,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun CompareAttributeBlock(
    attributeTitle: String,
    evaluations: List<CardMatchEvaluation>,
    valueExtractor: (CardMatchEvaluation) -> String,
    scrollState: androidx.compose.foundation.ScrollState,
    palette: CardMatchPalette
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = attributeTitle,
                color = palette.accentBlue,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                evaluations.forEach { eval ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.surfaceElevated,
                        modifier = Modifier.width(if (evaluations.size == 2) 160.dp else 172.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = eval.card.cardName,
                                color = palette.secondaryText,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = valueExtractor(eval),
                                color = palette.primaryText,
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
