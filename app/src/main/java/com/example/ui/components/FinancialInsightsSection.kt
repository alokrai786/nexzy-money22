package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CalculatorType
import com.example.ui.theme.*

data class FinancialInsightItem(
    val id: String,
    val title: String,
    val category: String,
    val readTime: String,
    val snippet: String,
    val metricHighlight: String,
    val metricSubtext: String,
    val relatedGuideId: String,
    val relatedGuideTitle: String,
    val relatedCalculator: CalculatorType,
    val icon: ImageVector,
    val accentColor: Color,
    val keyActionTip: String
)

/**
 * 'Financial Insights • Learn & Grow' section for the NexzyMoney homepage.
 * Features 4 actionable financial strategies with direct links to full guides and calculators.
 */
@Composable
fun FinancialInsightsSection(
    onOpenGuide: (String) -> Unit,
    onViewAllGuides: () -> Unit,
    onOpenCalculator: (CalculatorType) -> Unit,
    modifier: Modifier = Modifier
) {
    val insights = remember {
        listOf(
            FinancialInsightItem(
                id = "step_up_sip",
                title = "The 10% Annual Step-Up Advantage",
                category = "Investing & SIP",
                readTime = "3 min guide",
                snippet = "Instead of maintaining a static monthly SIP, boosting your contribution by just 10% annually aligns with yearly appraisals and can nearly double your 15-year wealth accumulation at 12% returns.",
                metricHighlight = "+80% Final Wealth",
                metricSubtext = "vs static SIP over 15 yrs",
                relatedGuideId = "step_up_sip",
                relatedGuideTitle = "Why Step-Up SIP Outperforms Normal SIP",
                relatedCalculator = CalculatorType.SIP,
                icon = Icons.Default.TrendingUp,
                accentColor = EmeraldPrimary,
                keyActionTip = "Action Tip: Automate an annual 10% top-up mandate during your April appraisal cycle."
            ),
            FinancialInsightItem(
                id = "prepayment_math",
                title = "Home Loan: The 1 Extra EMI Rule",
                category = "Debt Acceleration",
                readTime = "4 min guide",
                snippet = "Paying just one additional EMI each year directly knocks principal down before compounding strikes. On a 20-year home loan, this single trick shaves off 5 to 7 years of debt and saves lakhs in cumulative interest.",
                metricHighlight = "Save 5–7 Years",
                metricSubtext = "Cut 30%+ total interest paid",
                relatedGuideId = "prepayment_math",
                relatedGuideTitle = "Home Loan Prepayment: The 1 Extra EMI Trick",
                relatedCalculator = CalculatorType.LOAN_PREPAYMENT,
                icon = Icons.Default.Home,
                accentColor = CyanAccent,
                keyActionTip = "Action Tip: Allocate your annual Diwali/performance bonus towards principal reduction with 0% penalty."
            ),
            FinancialInsightItem(
                id = "tax_regimes",
                title = "FY 2026-27 New Regime Sweet Spot",
                category = "Tax Optimization",
                readTime = "4 min guide",
                snippet = "With the ₹75,000 standard deduction and Section 87A rebate, normal-rate income up to ₹12 Lakh taxable (₹12.75 Lakh gross salary) is tax-free under the New Tax Regime. Old Regime only wins with very large combined deductions.",
                metricHighlight = "₹0 Tax ≤ ₹12.75L",
                metricSubtext = "Salaried New Regime rebate",
                relatedGuideId = "tax_regimes",
                relatedGuideTitle = "Income Tax 2026-27: New vs Old Tax Regime (80C/80D/NPS Rules)",
                relatedCalculator = CalculatorType.INCOME_TAX,
                icon = Icons.Default.ReceiptLong,
                accentColor = AmberAccent,
                keyActionTip = "Action Tip: Compare both regimes in the Income Tax calculator before submitting employer declarations."
            ),
            FinancialInsightItem(
                id = "swp_cashflow",
                title = "SWP: Inflation-Beating Retirement Income",
                category = "Retirement & SWP",
                readTime = "3 min guide",
                snippet = "Rather than locking your entire nest egg into fixed deposits that suffer purchasing-power loss, a Systematic Withdrawal Plan allows your corpus to compound in mutual funds while funding regular monthly cash flows.",
                metricHighlight = "Zero Erosion",
                metricSubtext = "When withdrawal rate < returns",
                relatedGuideId = "emergency_fortress",
                relatedGuideTitle = "Building a 6-Month Emergency Fortress & SWP",
                relatedCalculator = CalculatorType.SWP,
                icon = Icons.Default.Savings,
                accentColor = LimeAccent,
                keyActionTip = "Action Tip: Limit annual SWP withdrawals to 6–8% in a balanced portfolio to safeguard capital indefinitely."
            )
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("financial_insights_section"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Section Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(LimeAccent)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "LEARN & GROW",
                        color = LimeAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Financial Insights",
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "Bite-sized, actionable frameworks connected directly to our calculators.",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }

            TextButton(
                onClick = onViewAllGuides,
                modifier = Modifier.testTag("view_all_insights_guides_button")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "All Guides",
                        color = SageGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.ArrowForward,
                        contentDescription = "View All Guides",
                        tint = SageGreen,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        // 4 Actionable Cards
        insights.forEachIndexed { index, insight ->
            FinancialInsightCard(
                insight = insight,
                index = index,
                onOpenGuide = { onOpenGuide(insight.relatedGuideId) },
                onOpenCalculator = { onOpenCalculator(insight.relatedCalculator) }
            )
        }
    }
}

@Composable
private fun FinancialInsightCard(
    insight: FinancialInsightItem,
    index: Int,
    onOpenGuide: () -> Unit,
    onOpenCalculator: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("financial_insight_card_$index"),
        cornerRadius = 16.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Row: Category + Read Time + Metric Highlight Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(insight.accentColor.copy(alpha = 0.15f))
                            .border(1.dp, insight.accentColor.copy(alpha = 0.4f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = insight.icon,
                            contentDescription = null,
                            tint = insight.accentColor,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = insight.category,
                            color = insight.accentColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = insight.readTime,
                            color = TextMuted,
                            fontSize = 10.sp
                        )
                    }
                }

                // Highlight Metric Tag
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(insight.accentColor.copy(alpha = 0.12f))
                        .border(1.dp, insight.accentColor.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = insight.metricHighlight,
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = insight.metricSubtext,
                            color = TextSecondary,
                            fontSize = 9.sp
                        )
                    }
                }
            }

            // Title
            Text(
                text = insight.title,
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )

            // Snippet Description
            Text(
                text = insight.snippet,
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )

            // Key Action Tip Callout
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(DarkBg.copy(alpha = 0.6f))
                    .border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Default.Lightbulb,
                        contentDescription = null,
                        tint = LimeAccent,
                        modifier = Modifier
                            .size(15.dp)
                            .padding(top = 1.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = insight.keyActionTip,
                        color = TextPrimary,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }
            }

            // Action Buttons Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Link to detailed guide
                TextButton(
                    onClick = onOpenGuide,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("insight_read_guide_$index")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Read Full Guide",
                            color = EmeraldPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.ArrowForward,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }

                // Link to matching calculator (hidden if calculator is disabled in current release)
                if (insight.relatedCalculator.isReleaseEnabled) {
                    OutlinedButton(
                        onClick = onOpenCalculator,
                        shape = RoundedCornerShape(8.dp),
                        border = ButtonDefaults.outlinedButtonBorder.copy(
                            brush = Brush.horizontalGradient(listOf(GlassBorderEmerald, GlassBorderEmerald))
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("insight_open_calc_$index")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Calculate,
                                contentDescription = null,
                                tint = SageGreen,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Try Tool",
                                color = SageGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}
