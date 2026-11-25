package com.example.ui.screens.cardmatch

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CardCategoryRecommendations
import com.example.model.CardMatchDisclaimers
import com.example.model.CardMatchEvaluation
import com.example.model.CardMatchUserProfile
import com.example.model.CardRecommendationCategory
import com.example.ui.theme.FinancialFigureStyle

@Composable
internal fun CardMatchResultsView(
    profile: CardMatchUserProfile,
    categoryBuckets: List<CardCategoryRecommendations>,
    selectedCategory: CardRecommendationCategory,
    comparedCardIds: List<String>,
    compareLimitNotice: String?,
    palette: CardMatchPalette,
    onSelectCategory: (CardRecommendationCategory) -> Unit,
    onEditPreferences: () -> Unit,
    onOpenCardDetail: (CardMatchEvaluation) -> Unit,
    onToggleCompare: (String) -> Unit,
    onClearCompare: () -> Unit,
    onOpenCompare: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeBucket = categoryBuckets.firstOrNull { it.category == selectedCategory }
        ?: categoryBuckets.firstOrNull()
    val displayedEvaluations = activeBucket?.evaluations.orEmpty()

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Summary & Edit Preferences Header Row
            Surface(
                color = palette.surface,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${displayedEvaluations.size} verified matches",
                            color = palette.primaryText,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (profile.monthlySpending.totalMonthlySpendInr > 0.0) {
                                "Based on ${formatInr(profile.monthlySpending.totalMonthlySpendInr)}/mo spend • ${profile.feePreference.label}"
                            } else {
                                "₹0 monthly spend entered • ${profile.feePreference.label}"
                            },
                            color = palette.secondaryText,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = onEditPreferences,
                        border = BorderStroke(1.dp, palette.border),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("card_match_edit_preferences_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Answers",
                            tint = palette.accentBlue,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Edit",
                            color = palette.accentBlue,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Category Filter Tabs
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card_match_category_tabs"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categoryBuckets, key = { it.category.name }) { bucket ->
                    val isSelected = activeBucket?.category == bucket.category
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectCategory(bucket.category) },
                        label = {
                            Text(
                                text = "${bucket.category.title} (${bucket.evaluations.size})",
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.buttonBlue,
                            selectedLabelColor = Color.White,
                            containerColor = palette.surface,
                            labelColor = palette.primaryText
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = palette.border,
                            selectedBorderColor = palette.buttonBlue
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("card_match_cat_tab_${bucket.category.name.lowercase()}")
                    )
                }
            }

            if (compareLimitNotice != null) {
                Surface(
                    color = palette.warningContainer,
                    border = BorderStroke(1.dp, palette.warningText.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("card_match_compare_limit_notice")
                ) {
                    Text(
                        text = compareLimitNotice,
                        color = palette.warningText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("card_match_results_list"),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = if (comparedCardIds.isNotEmpty()) 96.dp else 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "results_disclaimer") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("card_match_results_disclaimer")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Methodology notice",
                                tint = palette.accentBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = CardMatchDisclaimers.GENERAL_DISCLAIMER,
                                color = palette.secondaryText,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }

                items(displayedEvaluations, key = { it.card.id }) { evaluation ->
                    val isCompared = comparedCardIds.contains(evaluation.card.id)
                    CardMatchResultCard(
                        evaluation = evaluation,
                        isCompared = isCompared,
                        palette = palette,
                        onOpenDetail = { onOpenCardDetail(evaluation) },
                        onToggleCompare = { onToggleCompare(evaluation.card.id) }
                    )
                }
            }
        }

        // Sticky Compare Bar
        if (comparedCardIds.isNotEmpty()) {
            Surface(
                color = palette.heroCardBackground,
                shadowElevation = 8.dp,
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .testTag("card_match_compare_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Compare (${comparedCardIds.size}/3 selected)",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (comparedCardIds.size < 2) {
                                "Select at least 2 cards to compare side by side"
                            } else {
                                "Ready to compare ${comparedCardIds.size} cards"
                            },
                            color = com.example.ui.theme.CardMatchDarkSecondaryText,
                            fontSize = 11.5.sp
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = onClearCompare,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(
                                text = "Clear",
                                color = com.example.ui.theme.CardMatchDarkSecondaryText,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Button(
                            onClick = onOpenCompare,
                            enabled = comparedCardIds.size >= 2,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = com.example.ui.theme.CardMatchElectricBlueButton,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("card_match_open_compare_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CompareArrows,
                                contentDescription = "Compare Cards",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Compare", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CardMatchResultCard(
    evaluation: CardMatchEvaluation,
    isCompared: Boolean,
    palette: CardMatchPalette,
    onOpenDetail: () -> Unit,
    onToggleCompare: () -> Unit
) {
    val card = evaluation.card
    val estimate = evaluation.rewardEstimate

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.surface,
        shadowElevation = 2.dp,
        border = BorderStroke(
            width = if (isCompared) 2.dp else 1.dp,
            color = if (isCompared) palette.buttonBlue else palette.border
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_match_item_${card.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header: Bank + Name + Match Score Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = card.bankName,
                            color = palette.accentBlue,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (card.isLifetimeFree) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = palette.benefitContainer
                            ) {
                                Text(
                                    text = "LTF",
                                    color = palette.benefitHighlight,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (card.isRuPayAvailable) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = palette.surfaceElevated
                            ) {
                                Text(
                                    text = if (card.supportsUpiRewards) "RuPay UPI" else "RuPay",
                                    color = palette.primaryText,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = card.cardName,
                        color = palette.primaryText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = card.feeSummaryText,
                        color = palette.secondaryText,
                        fontSize = 12.sp
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CardDataConfidenceBadge(
                            confidence = card.dataConfidence,
                            palette = palette
                        )
                        Text(
                            text = "Updated ${card.lastVerifiedDate}",
                            color = palette.secondaryText,
                            fontSize = 10.5.sp
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.heroCardBackground
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${evaluation.matchScore}/100",
                            color = com.example.ui.theme.CardMatchLime,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            style = FinancialFigureStyle
                        )
                        Text(
                            text = "Profile Fit",
                            color = com.example.ui.theme.CardMatchDarkSecondaryText,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Net Yearly Benefit Metrics Row
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.surfaceElevated,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Est. Net Benefit",
                            color = palette.secondaryText,
                            fontSize = 11.sp
                        )
                        Text(
                            text = "${formatInr(estimate.estimatedNetBenefitInr, includeSign = true)}/yr",
                            color = if (estimate.estimatedNetBenefitInr >= 0.0) palette.benefitHighlight else palette.warningText,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Black,
                            style = FinancialFigureStyle
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Est. Rewards",
                            color = palette.secondaryText,
                            fontSize = 11.sp
                        )
                        Text(
                            text = formatInr(estimate.estimatedYearlyRewardsInr),
                            color = palette.primaryText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            style = FinancialFigureStyle
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Eff. Return",
                            color = palette.secondaryText,
                            fontSize = 11.sp
                        )
                        Text(
                            text = formatRatePercent(estimate.effectiveRewardRatePercent),
                            color = palette.primaryText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            style = FinancialFigureStyle
                        )
                    }
                }
            }

            // Key Match Reason & Limitation
            evaluation.matchReasons.firstOrNull()?.let { reason ->
                Text(
                    text = "Why it matches: $reason",
                    color = palette.primaryText,
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp
                )
            }

            evaluation.importantWarnings.firstOrNull()?.let { warning ->
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.WarningAmber,
                        contentDescription = "Key limitation",
                        tint = palette.warningText,
                        modifier = Modifier.size(14.dp).padding(top = 2.dp)
                    )
                    Text(
                        text = warning,
                        color = palette.secondaryText,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )
                }
            }

            // Action Buttons Row (Details + Compare)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onToggleCompare,
                    border = BorderStroke(
                        1.dp,
                        if (isCompared) palette.buttonBlue else palette.border
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (isCompared) palette.surfaceElevated else Color.Transparent,
                        contentColor = if (isCompared) palette.accentBlue else palette.primaryText
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("card_match_compare_toggle_${card.id}")
                ) {
                    Text(
                        text = if (isCompared) "Added to Compare" else "+ Compare",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = onOpenDetail,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.buttonBlue,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("card_match_details_${card.id}")
                ) {
                    Text(
                        text = "View Details",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
