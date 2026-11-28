package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CalculatorType
import com.example.model.ExploreCategory
import com.example.ui.theme.LocalIsDarkTheme

@Immutable
data class CalculatorFaqItem(
    val id: String,
    val question: String,
    val answer: String,
    val category: ExploreCategory,
    val relatedCalculator: CalculatorType,
    val actionLabel: String
)

object CalculatorFaqCatalog {
    val items: List<CalculatorFaqItem> = listOf(
        CalculatorFaqItem(
            id = "faq_sip_one_crore",
            question = "How much monthly SIP do I need to reach ₹1 Crore?",
            answer = "At an illustrative 12% annual return, investing roughly ₹10,000/month builds ₹1 Crore in about 20 years, while ₹20,000/month reaches it in ~15 years. Increasing your SIP annually as income grows shortens the timeline further.",
            category = ExploreCategory.GENZ_FINANCE,
            relatedCalculator = CalculatorType.ONE_CRORE_GOAL,
            actionLabel = "Open ₹1 Cr Goal"
        ),
        CalculatorFaqItem(
            id = "faq_emergency_fund",
            question = "How big should my emergency fund be before starting equity SIPs?",
            answer = "Keep 6 months of essential living expenses (rent, groceries, EMIs, and insurance premiums) in liquid savings or sweep-in FDs before locking funds into equity mutual funds, so sudden expenses do not force premature redemptions.",
            category = ExploreCategory.GENZ_FINANCE,
            relatedCalculator = CalculatorType.HEALTH_SCORE,
            actionLabel = "Check Money Score"
        ),
        CalculatorFaqItem(
            id = "faq_loan_tenure_vs_emi",
            question = "When I prepay a loan, should I reduce tenure or reduce EMI?",
            answer = "Reducing tenure keeps your monthly EMI unchanged and cuts total interest far more than lowering the EMI. Under RBI rules, floating-rate loans to individual borrowers for non-business purposes carry zero foreclosure or prepayment charges (fixed-rate or business loans may differ).",
            category = ExploreCategory.LOANS_EMI,
            relatedCalculator = CalculatorType.LOAN_PREPAYMENT,
            actionLabel = "Simulate Prepayment"
        ),
        CalculatorFaqItem(
            id = "faq_step_up_sip",
            question = "Why does a Step-Up SIP beat a flat monthly SIP?",
            answer = "Raising your SIP by 10% every year aligns investments with salary increments and compounds higher contributions earlier. Over 15–20 years, a 10% annual step-up can grow your final corpus noticeably larger than keeping the monthly amount fixed.",
            category = ExploreCategory.SIP_MUTUAL_FUNDS,
            relatedCalculator = CalculatorType.STEP_UP_SIP,
            actionLabel = "Try Step-Up SIP"
        ),
        CalculatorFaqItem(
            id = "faq_fd_vs_sip",
            question = "Should I pick a Fixed Deposit or Mutual Fund SIP for a 1–3 year goal?",
            answer = "For goals under 3 years—such as a wedding, down payment, or emergency reserve—prioritize capital stability with FDs, RDs, or short-duration debt rather than equity SIPs, which carry short-term market volatility. Equity SIPs suit 5+ year horizons.",
            category = ExploreCategory.SIP_MUTUAL_FUNDS,
            relatedCalculator = CalculatorType.FD,
            actionLabel = "Compare FD Returns"
        ),
        CalculatorFaqItem(
            id = "faq_tax_regime_fy26_27",
            question = "FY 2026-27 New vs Old Tax Regime: when does Old Regime still win?",
            answer = "Under the default New Regime for FY 2026-27, salaried taxpayers enjoy ₹75,000 standard deduction and Section 87A rebate making normal-rate income up to ₹12,00,000 taxable (₹12.75L gross salary) tax-free—excluding special-rate capital gains (equity LTCG > ₹1.25L at 12.5%, STCG at 20%). Old Regime usually wins only with large combined deductions across 80C, 80D, HRA, NPS 80CCD(1B), and Section 24(b) home loan interest.",
            category = ExploreCategory.TAX_SALARY,
            relatedCalculator = CalculatorType.INCOME_TAX,
            actionLabel = "Compare Tax Regimes"
        ),
        CalculatorFaqItem(
            id = "faq_fire_corpus",
            question = "What Safe Withdrawal Rate works best for FIRE planning in India?",
            answer = "The classic 4% rule (25x annual expenses) assumes a 30-year retirement. For early retirement in India spanning 40–50 years with sticky healthcare and lifestyle inflation, many planners model a more conservative 3%–3.5% withdrawal rate (29x–33x annual expenses).",
            category = ExploreCategory.RETIREMENT_INSURANCE,
            relatedCalculator = CalculatorType.FIRE_ENGINE,
            actionLabel = "Run FIRE Engine"
        ),
        CalculatorFaqItem(
            id = "faq_gst_inclusive_exclusive",
            question = "What is the difference between GST-inclusive and GST-exclusive billing?",
            answer = "GST-exclusive adds GST on top of your base price (Base × (1 + Rate)). GST-inclusive extracts GST already embedded in the final MRP (Base = Total / (1 + Rate)). Intra-state supplies split equally into CGST + SGST, while inter-state supplies charge IGST.",
            category = ExploreCategory.BUSINESS_GST,
            relatedCalculator = CalculatorType.GST,
            actionLabel = "Open GST Calculator"
        )
    )

    fun itemsForCategory(category: ExploreCategory?): List<CalculatorFaqItem> {
        if (category == null) return items
        return items.filter { it.category == category }.ifEmpty { items }
    }
}

@Composable
fun CalculatorsFaqSection(
    onOpenCalculator: (CalculatorType) -> Unit,
    activeCategory: ExploreCategory? = null,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    var showAllWhenFiltered by rememberSaveable(activeCategory) { mutableStateOf(false) }

    val visibleItems = remember(activeCategory, showAllWhenFiltered) {
        if (activeCategory != null && !showAllWhenFiltered) {
            CalculatorFaqCatalog.itemsForCategory(activeCategory)
        } else {
            CalculatorFaqCatalog.items
        }
    }

    var expandedIds by remember {
        mutableStateOf(setOf(CalculatorFaqCatalog.items.first().id))
    }

    val allVisibleExpanded = remember(visibleItems, expandedIds) {
        visibleItems.isNotEmpty() && visibleItems.all { it.id in expandedIds }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = NexzySpacing.md)
            .testTag("calculators_faq_section"),
        verticalArrangement = Arrangement.spacedBy(NexzySpacing.md)
    ) {
        HorizontalDivider(
            color = colorScheme.outlineVariant.copy(alpha = 0.65f),
            thickness = 1.dp
        )

        NexzySectionHeader(
            eyebrow = "Quick Guidance",
            title = "Frequently Asked Questions",
            subtitle = if (activeCategory != null && !showAllWhenFiltered) {
                "Key planning answers for ${activeCategory.title}"
            } else {
                "Plain-English answers on tax, SIPs, loans & retirement"
            },
            actionLabel = if (allVisibleExpanded) "Collapse All" else "Expand All",
            onActionClick = {
                expandedIds = if (allVisibleExpanded) {
                    expandedIds - visibleItems.map { it.id }.toSet()
                } else {
                    expandedIds + visibleItems.map { it.id }.toSet()
                }
            },
            actionTestTag = "faq_expand_all_button"
        )

        if (activeCategory != null) {
            val matchingCount = remember(activeCategory) {
                CalculatorFaqCatalog.itemsForCategory(activeCategory).size
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colorScheme.primaryContainer.copy(alpha = if (isDark) 0.55f else 0.7f),
                    border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.28f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = activeCategory.icon,
                            contentDescription = null,
                            tint = colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (showAllWhenFiltered) {
                                "All topics (${CalculatorFaqCatalog.items.size})"
                            } else {
                                "${activeCategory.title} ($matchingCount)"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                TextButton(
                    onClick = { showAllWhenFiltered = !showAllWhenFiltered },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("faq_filter_toggle_all")
                ) {
                    Text(
                        text = if (showAllWhenFiltered) {
                            "Only ${activeCategory.title}"
                        } else {
                            "Show all (${CalculatorFaqCatalog.items.size})"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            visibleItems.forEach { item ->
                val isExpanded = item.id in expandedIds
                CalculatorFaqAccordionCard(
                    item = item,
                    isExpanded = isExpanded,
                    isDark = isDark,
                    onToggle = {
                        expandedIds = if (isExpanded) {
                            expandedIds - item.id
                        } else {
                            expandedIds + item.id
                        }
                    },
                    onOpenCalculator = { onOpenCalculator(item.relatedCalculator) }
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.45f else 0.55f),
            border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Guidance disclaimer",
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(16.dp)
                )
                Text(
                    text = "Figures are illustrative for educational planning under FY 2026-27 rules and not personalized tax or SEBI-registered investment advice.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@Composable
private fun CalculatorFaqAccordionCard(
    item: CalculatorFaqItem,
    isExpanded: Boolean,
    isDark: Boolean,
    onToggle: () -> Unit,
    onOpenCalculator: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val (accentColor, accentContainer) = resolveCategoryAccentColors(item.category.accent, isDark)
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "faq_chevron_rotation"
    )

    NexzySurfaceCard(
        cornerRadius = 16.dp,
        elevated = isExpanded,
        borderColor = if (isExpanded) colorScheme.primary.copy(alpha = 0.65f) else colorScheme.outlineVariant,
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = if (isExpanded) "Collapse answer" else "Expand answer",
                        onClick = onToggle
                    )
                    .semantics {
                        stateDescription = if (isExpanded) "Expanded" else "Collapsed"
                        contentDescription = "${item.question}, ${item.category.title}"
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("faq_item_${item.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.HelpOutline,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = item.category.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.question,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurface,
                        lineHeight = 20.sp
                    )
                }

                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse" else "Expand",
                    tint = if (isExpanded) colorScheme.primary else colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(chevronRotation)
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn(animationSpec = tween(durationMillis = 180)) +
                    expandVertically(animationSpec = tween(durationMillis = 220)),
                exit = fadeOut(animationSpec = tween(durationMillis = 150)) +
                    shrinkVertically(animationSpec = tween(durationMillis = 200))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(
                        color = colorScheme.outlineVariant.copy(alpha = 0.55f),
                        thickness = 1.dp
                    )
                    Text(
                        text = item.answer,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                        lineHeight = 21.sp,
                        modifier = Modifier.testTag("faq_answer_${item.id}")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        NexzyTonalButton(
                            text = item.actionLabel,
                            icon = Icons.AutoMirrored.Filled.ArrowForward,
                            onClick = onOpenCalculator,
                            modifier = Modifier.testTag("faq_open_calculator_${item.id}")
                        )
                    }
                }
            }
        }
    }
}
