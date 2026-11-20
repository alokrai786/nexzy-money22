package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.theme.*

/**
 * Step 5 Result View for "Explain My Loan / Card Terms":
 * - Top & bottom mandatory disclaimer in the user's selected language
 * - Key Facts summary card at the top
 * - Highlighted Red Flags card with colour-coded severity (High = Red, Medium = Orange, Low = Yellow)
 * - Clean, scannable Fees & Charges table
 * - Expandable cards for all remaining agreement sections
 * - Action buttons: Check real cost in EMI Calculator (loans), Share summary, Delete my document now
 */
@Composable
fun LoanCardTermsResultSection(
    outcome: TermsAnalysisOutcome,
    onCheckInEmiCalculator: (LoanTermsCalculatorPrefill) -> Unit,
    onShareSummary: () -> Unit,
    onDeleteDocumentNow: () -> Unit,
    onAnalyzeAnother: () -> Unit
) {
    when (outcome) {
        is TermsAnalysisOutcome.LoanResult -> {
            LoanResultContent(
                explanation = outcome.explanation,
                language = outcome.language,
                onCheckInEmiCalculator = {
                    onCheckInEmiCalculator(LoanTermsCalculatorPrefill.fromLoanExplanation(outcome.explanation))
                },
                onShareSummary = onShareSummary,
                onDeleteDocumentNow = onDeleteDocumentNow,
                onAnalyzeAnother = onAnalyzeAnother
            )
        }
        is TermsAnalysisOutcome.CardResult -> {
            CardResultContent(
                explanation = outcome.explanation,
                language = outcome.language,
                onShareSummary = onShareSummary,
                onDeleteDocumentNow = onDeleteDocumentNow,
                onAnalyzeAnother = onAnalyzeAnother
            )
        }
        is TermsAnalysisOutcome.Error -> Unit
    }
}

@Composable
private fun LoanResultContent(
    explanation: LoanTermsExplanation,
    language: ExplainerLanguage,
    onCheckInEmiCalculator: () -> Unit,
    onShareSummary: () -> Unit,
    onDeleteDocumentNow: () -> Unit,
    onAnalyzeAnother: () -> Unit
) {
    val basics = explanation.loanBasics

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("loan_terms_result_container"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. TOP MANDATORY DISCLAIMER
        TranslatedDisclaimerBanner(
            language = language,
            testTag = "terms_disclaimer_top"
        )

        // 2. KEY FACTS CARD AT THE TOP
        KeyFactsCard(
            title = "Key Facts — ${basics.loanType}",
            subtitle = basics.lenderName,
            facts = listOf(
                "Loan Amount" to basics.loanAmount,
                "Interest Rate" to basics.interestRate,
                "Tenure" to basics.tenureMonths,
                "Monthly EMI" to basics.emiAmount
            ),
            extraRows = listOf(
                "Rate Type" to basics.rateType,
                "Floating Benchmark" to basics.benchmarkIfFloating,
                "First EMI Date" to basics.firstEmiDate,
                "APR (if stated)" to basics.aprIfStated
            ),
            testTag = "loan_key_facts_card"
        )

        // 3. DIRECT CTA TO EXISTING EMI CALCULATOR
        Button(
            onClick = onCheckInEmiCalculator,
            colors = ButtonDefaults.buttonColors(
                containerColor = EmeraldPrimary,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("btn_check_real_cost_emi")
        ) {
            Icon(
                imageVector = Icons.Default.Calculate,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Check real cost in EMI Calculator",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // 4. HIGHLIGHTED RED FLAGS CARD (COLOUR-CODED SEVERITY)
        RedFlagsHighlightedCard(
            redFlags = explanation.redFlags,
            emptyText = "No major red flags were detected in the pages provided.",
            testTag = "loan_red_flags_card"
        )

        // 5. SIMPLE SUMMARY (EXPANDED BY DEFAULT)
        ExpandableTermsCard(
            title = "Simple Summary",
            icon = Icons.Default.Description,
            iconTint = EmeraldPrimary,
            initiallyExpanded = true,
            testTag = "section_loan_summary"
        ) {
            Text(
                text = explanation.simpleSummary,
                color = TextPrimary,
                fontSize = 15.sp,
                lineHeight = 23.sp
            )
        }

        // 6. FEES AND CHARGES (CLEAN SCANNABLE TABLE)
        ExpandableTermsCard(
            title = "Fees & Charges (${explanation.feesAndCharges.size})",
            icon = Icons.Default.ReceiptLong,
            iconTint = AmberAccent,
            initiallyExpanded = true,
            testTag = "section_loan_fees"
        ) {
            FeesAndChargesTable(
                fees = explanation.feesAndCharges,
                emptyText = language.notMentionedText
            )
        }

        // 7. PREPAYMENT & FORECLOSURE
        ExpandableTermsCard(
            title = "Prepayment & Foreclosure",
            icon = Icons.Default.FastForward,
            iconTint = Color(0xFF38BDF8),
            initiallyExpanded = false,
            testTag = "section_loan_prepayment"
        ) {
            LabeledDetailBlock("Rules", explanation.prepaymentAndForeclosure.rules)
            Spacer(modifier = Modifier.height(10.dp))
            LabeledDetailBlock("Charges", explanation.prepaymentAndForeclosure.charges)
        }

        // 8. PENALTIES
        ExpandableTermsCard(
            title = "Penalties & Late Charges",
            icon = Icons.Default.Gavel,
            iconTint = RoseExpense,
            initiallyExpanded = false,
            testTag = "section_loan_penalties"
        ) {
            LabeledDetailBlock("Late Payment", explanation.penalties.latePayment)
            Spacer(modifier = Modifier.height(8.dp))
            LabeledDetailBlock("Bounce Charges", explanation.penalties.bounceCharges)
            Spacer(modifier = Modifier.height(8.dp))
            LabeledDetailBlock("Penal Interest / Charges", explanation.penalties.penalInterest)
            Spacer(modifier = Modifier.height(8.dp))
            LabeledDetailBlock("Default Consequences", explanation.penalties.defaultConsequences)
        }

        // 9. INSURANCE OR BUNDLED PRODUCTS
        ExpandableTermsCard(
            title = "Insurance & Bundled Products",
            icon = Icons.Default.HealthAndSafety,
            iconTint = Color(0xFFA78BFA),
            initiallyExpanded = false,
            testTag = "section_loan_insurance"
        ) {
            Text(
                text = explanation.insuranceOrBundledProducts,
                color = TextPrimary,
                fontSize = 14.5.sp,
                lineHeight = 22.sp
            )
        }

        // 10. COLLATERAL & GUARANTOR
        ExpandableTermsCard(
            title = "Collateral & Guarantor",
            icon = Icons.Default.Security,
            iconTint = Color(0xFF06B6D4),
            initiallyExpanded = false,
            testTag = "section_loan_collateral"
        ) {
            Text(
                text = explanation.collateralAndGuarantor,
                color = TextPrimary,
                fontSize = 14.5.sp,
                lineHeight = 22.sp
            )
        }

        // 11. LENDER RIGHTS & YOUR RIGHTS
        ExpandableTermsCard(
            title = "Lender Rights & Your Options",
            icon = Icons.Default.Balance,
            iconTint = EmeraldPrimary,
            initiallyExpanded = false,
            testTag = "section_loan_rights"
        ) {
            Text(
                text = "Lender's Rights",
                color = TextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            BulletListSection(
                items = explanation.lenderRights,
                emptyText = language.notMentionedText
            )
            HorizontalDivider(
                color = DividerColor,
                modifier = Modifier.padding(vertical = 12.dp)
            )
            Text(
                text = "Your Rights & Options",
                color = EmeraldPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            BulletListSection(
                items = explanation.yourRightsAndOptions,
                emptyText = language.notMentionedText
            )
        }

        // 12. QUESTIONS TO ASK LENDER
        ExpandableTermsCard(
            title = "Questions to Ask Your Lender",
            icon = Icons.Default.HelpOutline,
            iconTint = AmberAccent,
            initiallyExpanded = false,
            testTag = "section_loan_questions"
        ) {
            BulletListSection(
                items = explanation.questionsToAskLender,
                emptyText = "Confirm all fees, rate reset dates, and foreclosure rules in writing before signing."
            )
        }

        // 13. GLOSSARY
        if (explanation.glossary.isNotEmpty()) {
            ExpandableTermsCard(
                title = "Simple Glossary (${explanation.glossary.size})",
                icon = Icons.Default.MenuBook,
                iconTint = Color(0xFF38BDF8),
                initiallyExpanded = false,
                testTag = "section_loan_glossary"
            ) {
                GlossaryList(explanation.glossary)
            }
        }

        // 14. SHARE & DELETE ACTION BUTTONS
        ResultFooterActions(
            onShareSummary = onShareSummary,
            onDeleteDocumentNow = onDeleteDocumentNow,
            onAnalyzeAnother = onAnalyzeAnother
        )

        // 15. BOTTOM MANDATORY DISCLAIMER
        TranslatedDisclaimerBanner(
            language = language,
            testTag = "terms_disclaimer_bottom"
        )
    }
}

@Composable
private fun CardResultContent(
    explanation: CardTermsExplanation,
    language: ExplainerLanguage,
    onShareSummary: () -> Unit,
    onDeleteDocumentNow: () -> Unit,
    onAnalyzeAnother: () -> Unit
) {
    val basics = explanation.cardBasics

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_terms_result_container"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. TOP MANDATORY DISCLAIMER
        TranslatedDisclaimerBanner(
            language = language,
            testTag = "terms_disclaimer_top"
        )

        // 2. KEY FACTS CARD AT THE TOP (Annual fee, Monthly rate, Interest-free days)
        KeyFactsCard(
            title = "Key Facts — ${basics.cardName}",
            subtitle = basics.issuerName,
            facts = listOf(
                "Annual Fee" to basics.annualFee,
                "Monthly Rate" to basics.monthlyInterestRate,
                "Interest-Free Days" to basics.interestFreePeriod,
                "Annual APR" to basics.annualApr
            ),
            extraRows = listOf(
                "Joining Fee" to basics.joiningFee,
                "Fee Waiver Condition" to basics.feeWaiverCondition
            ),
            testTag = "card_key_facts_card"
        )

        // 3. HIGHLIGHTED RED FLAGS CARD (COLOUR-CODED SEVERITY)
        RedFlagsHighlightedCard(
            redFlags = explanation.redFlags,
            emptyText = "No major red flags were detected in the pages provided.",
            testTag = "card_red_flags_card"
        )

        // 4. SIMPLE SUMMARY (EXPANDED BY DEFAULT)
        ExpandableTermsCard(
            title = "Simple Summary",
            icon = Icons.Default.Description,
            iconTint = EmeraldPrimary,
            initiallyExpanded = true,
            testTag = "section_card_summary"
        ) {
            Text(
                text = explanation.simpleSummary,
                color = TextPrimary,
                fontSize = 15.sp,
                lineHeight = 23.sp
            )
        }

        // 5. FEES AND CHARGES (CLEAN SCANNABLE TABLE)
        ExpandableTermsCard(
            title = "Fees & Charges (${explanation.feesAndCharges.size})",
            icon = Icons.Default.ReceiptLong,
            iconTint = AmberAccent,
            initiallyExpanded = true,
            testTag = "section_card_fees"
        ) {
            FeesAndChargesTable(
                fees = explanation.feesAndCharges,
                emptyText = language.notMentionedText
            )
        }

        // 6. INTEREST & FINANCE CHARGES
        ExpandableTermsCard(
            title = "Interest & Finance Charges",
            icon = Icons.Default.Percent,
            iconTint = RoseExpense,
            initiallyExpanded = false,
            testTag = "section_card_interest"
        ) {
            LabeledDetailBlock(
                "How Interest Is Charged",
                explanation.interestAndFinanceCharges.howInterestIsCharged
            )
            Spacer(modifier = Modifier.height(10.dp))
            LabeledDetailBlock(
                "When Interest-Free Period Is Lost",
                explanation.interestAndFinanceCharges.whenInterestFreePeriodIsLost
            )
        }

        // 7. LATE PAYMENT & MINIMUM DUE
        ExpandableTermsCard(
            title = "Late Payment & Minimum Due",
            icon = Icons.Default.EventBusy,
            iconTint = AmberAccent,
            initiallyExpanded = false,
            testTag = "section_card_minimum_due"
        ) {
            LabeledDetailBlock("Minimum Due Rule", explanation.latePaymentAndMinimumDue.minimumDueRule)
            Spacer(modifier = Modifier.height(8.dp))
            LabeledDetailBlock("Late Fee Slabs", explanation.latePaymentAndMinimumDue.lateFeeSlabs)
            Spacer(modifier = Modifier.height(8.dp))
            LabeledDetailBlock(
                "Why Paying Only Minimum Is Costly",
                explanation.latePaymentAndMinimumDue.whyPayingOnlyMinimumIsCostly
            )
        }

        // 8. CASH ADVANCE & FOREX
        ExpandableTermsCard(
            title = "Cash Withdrawal & Forex Charges",
            icon = Icons.Default.CurrencyExchange,
            iconTint = Color(0xFF38BDF8),
            initiallyExpanded = false,
            testTag = "section_card_cash_forex"
        ) {
            LabeledDetailBlock(
                "Cash Withdrawal Fee & Interest",
                explanation.cashAdvanceAndForex.cashWithdrawalFeeAndInterest
            )
            Spacer(modifier = Modifier.height(8.dp))
            LabeledDetailBlock(
                "Foreign Currency Markup",
                explanation.cashAdvanceAndForex.foreignCurrencyMarkup
            )
            Spacer(modifier = Modifier.height(8.dp))
            LabeledDetailBlock(
                "Over-Limit & Other Fees",
                explanation.cashAdvanceAndForex.overLimitAndOtherFees
            )
        }

        // 9. REWARDS & EXCLUSIONS
        ExpandableTermsCard(
            title = "Rewards & Exclusions",
            icon = Icons.Default.CardGiftcard,
            iconTint = Color(0xFFA78BFA),
            initiallyExpanded = false,
            testTag = "section_card_rewards"
        ) {
            LabeledDetailBlock("Earning & Expiry", explanation.rewardsAndExclusions.earningAndExpiry)
            Spacer(modifier = Modifier.height(8.dp))
            LabeledDetailBlock("Excluded Categories", explanation.rewardsAndExclusions.excludedCategories)
        }

        // 10. QUESTIONS TO ASK ISSUER
        ExpandableTermsCard(
            title = "Questions to Ask Your Card Issuer",
            icon = Icons.Default.HelpOutline,
            iconTint = EmeraldPrimary,
            initiallyExpanded = false,
            testTag = "section_card_questions"
        ) {
            BulletListSection(
                items = explanation.questionsToAskIssuer,
                emptyText = "Confirm annual fee waiver spend limits, GST on charges, and billing cycle dates with the issuer."
            )
        }

        // 11. GLOSSARY
        if (explanation.glossary.isNotEmpty()) {
            ExpandableTermsCard(
                title = "Simple Glossary (${explanation.glossary.size})",
                icon = Icons.Default.MenuBook,
                iconTint = Color(0xFF38BDF8),
                initiallyExpanded = false,
                testTag = "section_card_glossary"
            ) {
                GlossaryList(explanation.glossary)
            }
        }

        // 12. SHARE & DELETE ACTION BUTTONS
        ResultFooterActions(
            onShareSummary = onShareSummary,
            onDeleteDocumentNow = onDeleteDocumentNow,
            onAnalyzeAnother = onAnalyzeAnother
        )

        // 13. BOTTOM MANDATORY DISCLAIMER
        TranslatedDisclaimerBanner(
            language = language,
            testTag = "terms_disclaimer_bottom"
        )
    }
}

@Composable
fun TranslatedDisclaimerBanner(
    language: ExplainerLanguage,
    testTag: String
) {
    val isDark = LocalIsDarkTheme.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isDark) Color(0x26F59E0B) else Color(0xFFFFFBEB),
        border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = language.disclaimerTitle,
                tint = AmberAccent,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = language.disclaimerTitle,
                    color = if (isDark) Color(0xFFFCD34D) else Color(0xFF92400E),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = language.disclaimerText,
                    color = TextPrimary,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp
                )
            }
        }
    }
}

@Composable
private fun KeyFactsCard(
    title: String,
    subtitle: String,
    facts: List<Pair<String, String>>,
    extraRows: List<Pair<String, String>>,
    testTag: String
) {
    val isDark = LocalIsDarkTheme.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = DarkSurfaceElevated,
        border = BorderStroke(1.2.dp, EmeraldPrimary.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(EmeraldPrimary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.FactCheck,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            // 2x2 Key Facts grid
            facts.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { (label, value) ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, DividerColor),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = value,
                                    color = TextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 20.sp
                                )
                            }
                        }
                    }
                }
            }

            if (extraRows.isNotEmpty()) {
                HorizontalDivider(color = DividerColor)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    extraRows.forEach { (label, value) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = label,
                                color = TextSecondary,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(0.45f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = value,
                                color = TextPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(0.55f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RedFlagsHighlightedCard(
    redFlags: List<RedFlagItem>,
    emptyText: String,
    testTag: String
) {
    val isDark = LocalIsDarkTheme.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isDark) Color(0x26EF4444) else Color(0xFFFEF2F2),
        border = BorderStroke(1.2.dp, RoseExpense.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = "Red Flags",
                    tint = RoseExpense,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "Red Flags to Watch (${redFlags.size})",
                    color = if (isDark) Color(0xFFFCA5A5) else Color(0xFF991B1B),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (redFlags.isEmpty()) {
                Text(
                    text = emptyText,
                    color = TextPrimary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            } else {
                redFlags.forEach { flag ->
                    val (badgeBg, badgeText) = when (flag.severity) {
                        RedFlagSeverity.HIGH -> Color(0xFFDC2626) to Color.White
                        RedFlagSeverity.MEDIUM -> Color(0xFFEA580C) to Color.White
                        RedFlagSeverity.LOW -> Color(0xFFEAB308) to Color(0xFF1F2937)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DarkSurfaceElevated,
                        border = BorderStroke(1.dp, badgeBg.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = flag.issue,
                                    color = TextPrimary,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = badgeBg
                                ) {
                                    Text(
                                        text = flag.severity.label.uppercase(),
                                        color = badgeText,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = flag.whyItMatters,
                                color = TextSecondary,
                                fontSize = 14.sp,
                                lineHeight = 20.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeesAndChargesTable(
    fees: List<FeeOrChargeItem>,
    emptyText: String
) {
    if (fees.isEmpty()) {
        Text(
            text = emptyText,
            color = TextSecondary,
            fontSize = 14.sp
        )
        return
    }

    val isDark = LocalIsDarkTheme.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Table header row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(if (isDark) Color(0xFF0F172A) else Color(0xFFF1F5F9))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Charge",
                color = TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(0.55f)
            )
            Text(
                text = "Amount / Rate",
                color = TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(0.45f)
            )
        }

        fees.forEachIndexed { index, fee ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = fee.name,
                        color = TextPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(0.55f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = fee.amountOrRate,
                        color = AmberAccent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(0.45f)
                    )
                }
                Text(
                    text = "When: ${fee.whenCharged}",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
                Text(
                    text = fee.meaningInSimpleWords,
                    color = TextPrimary,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp
                )
                if (index < fees.lastIndex) {
                    HorizontalDivider(
                        color = DividerColor,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpandableTermsCard(
    title: String,
    icon: ImageVector,
    iconTint: Color,
    initiallyExpanded: Boolean,
    testTag: String,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = DarkSurfaceElevated,
        border = BorderStroke(1.dp, DividerColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = title,
                        color = TextPrimary,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                    tint = TextSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                ) {
                    HorizontalDivider(
                        color = DividerColor,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    content()
                }
            }
        }
    }
}

@Composable
private fun LabeledDetailBlock(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = label,
            color = TextSecondary,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = value,
            color = TextPrimary,
            fontSize = 14.5.sp,
            lineHeight = 21.sp
        )
    }
}

@Composable
private fun BulletListSection(items: List<String>, emptyText: String) {
    if (items.isEmpty()) {
        Text(text = emptyText, color = TextSecondary, fontSize = 14.sp, lineHeight = 20.sp)
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { item ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = "•",
                    color = EmeraldPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = item,
                    color = TextPrimary,
                    fontSize = 14.5.sp,
                    lineHeight = 21.sp,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun GlossaryList(items: List<GlossaryItem>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.forEachIndexed { index, item ->
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = item.term,
                    color = EmeraldPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = item.simpleMeaning,
                    color = TextPrimary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
                if (index < items.lastIndex) {
                    HorizontalDivider(
                        color = DividerColor,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ResultFooterActions(
    onShareSummary: () -> Unit,
    onDeleteDocumentNow: () -> Unit,
    onAnalyzeAnother: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onShareSummary,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, EmeraldPrimary),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp)
                    .testTag("btn_share_terms_summary")
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Share summary",
                    color = EmeraldPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = onAnalyzeAnother,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, DividerColor),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp)
                    .testTag("btn_explain_another_doc")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    tint = TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "New document",
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Button(
            onClick = onDeleteDocumentNow,
            colors = ButtonDefaults.buttonColors(
                containerColor = RoseExpense,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("btn_delete_document_now")
        ) {
            Icon(
                imageVector = Icons.Default.DeleteForever,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Delete my document now",
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
