package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.GlassCard
import com.example.ui.theme.*

data class FinancialGuideArticle(
    val id: String,
    val title: String,
    val tag: String,
    val readTime: String,
    val summary: String,
    val keyPoints: List<String>
)

@Composable
fun FinancialGuidesScreen(
    initialExpandedGuideId: String? = null,
    modifier: Modifier = Modifier
) {
    val guides = remember {
        listOf(
            FinancialGuideArticle(
                id = "50_30_20",
                title = "The 50:30:20 Budgeting Rule for Indians",
                tag = "Budgeting",
                readTime = "3 min read",
                summary = "Allocate 50% of net in-hand to essentials (rent, groceries, bills, EMIs), 30% to lifestyle desires, and at least 20% to automated investments.",
                keyPoints = listOf(
                    "Essentials (50%): Housing, utilities, healthcare, children education.",
                    "Discretionary (30%): Dining out, gadgets, vacations, OTT subscriptions.",
                    "Wealth Building (20%+): Mutual fund SIPs, PPF, emergency funds.",
                    "Tip: High inflation and urban rent in Tier-1 cities may require flexing to 60:20:20."
                )
            ),
            FinancialGuideArticle(
                id = "tax_regimes",
                title = "Budget 2024: New vs Old Tax Regime Guide",
                tag = "Taxes",
                readTime = "4 min read",
                summary = "Understand the updated tax slabs, ₹75,000 standard deduction, and rebate section 87A.",
                keyPoints = listOf(
                    "Income up to ₹7.75 Lakh is effectively zero tax under the New Regime (with standard deduction).",
                    "Choose New Regime if total deductions (80C, 80D, HRA) are less than ₹3.75 - ₹4.0 Lakhs.",
                    "Choose Old Regime if you claim substantial home loan interest (24b) and high HRA.",
                    "New regime simplifies filings with lower baseline tax rates across higher brackets."
                )
            ),
            FinancialGuideArticle(
                id = "step_up_sip",
                title = "Why Step-Up SIP Outperforms Normal SIP",
                tag = "Investing",
                readTime = "3 min read",
                summary = "Increasing your SIP contribution by just 10% each year can nearly double your final 15-year corpus compared to a static SIP.",
                keyPoints = listOf(
                    "Salaries typically increase 8-15% annually during appraisal cycles.",
                    "A static ₹10,000 SIP yields ~₹50 Lakhs in 15 years at 12%.",
                    "A 10% Step-Up SIP yields ~₹90+ Lakhs in the exact same timeframe.",
                    "Automate annual mandate increases with your mutual fund platform on April 1st."
                )
            ),
            FinancialGuideArticle(
                id = "prepayment_math",
                title = "Home Loan Prepayment: The 1 Extra EMI Trick",
                tag = "Loans",
                readTime = "4 min read",
                summary = "Paying just one additional EMI each year directly cuts down principal and saves 5-7 years off a 20-year home loan.",
                keyPoints = listOf(
                    "In the first 7 years of a home loan, ~70% of each EMI goes towards interest.",
                    "Prepaying even ₹50,000 to ₹1,00,000 in early years directly eliminates future interest compounding.",
                    "Always specify 'Principal Reduction' rather than EMI reduction when depositing extra funds.",
                    "Zero prepayment penalty applies to floating rate home loans under RBI guidelines."
                )
            ),
            FinancialGuideArticle(
                id = "emergency_fortress",
                title = "Building a 6-Month Emergency Fortress",
                tag = "Risk Mitigation",
                readTime = "2 min read",
                summary = "Before starting equity investments, keep 6 months of mandatory living costs safe in liquid funds or sweep-in FDs.",
                keyPoints = listOf(
                    "Never invest emergency money in equity, crypto, or volatile debt funds.",
                    "Split funds 50% in instant-access savings/sweep FD and 50% in high-rated liquid mutual funds.",
                    "Protects you from premature redemption of equity investments during market downturns."
                )
            )
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "FINANCIAL KNOWLEDGE",
                    color = LimeAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "Indian Wealth Guides",
                    color = TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "Curated frameworks for taxes, smart compounding, and debt reduction.",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            }
        }

        items(guides, key = { it.id }) { guide ->
            var expanded by remember(guide.id, initialExpandedGuideId) {
                mutableStateOf(guide.id == initialExpandedGuideId)
            }

            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .testTag("guide_card_${guide.id}"),
                cornerRadius = 16.dp
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0x3310B981))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = guide.tag,
                                color = LimeAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = guide.readTime,
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }

                    Text(
                        text = guide.title,
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = guide.summary,
                        color = TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )

                    AnimatedVisibility(visible = expanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 1.dp)
                            Text(
                                text = "Actionable Takeaways:",
                                color = SageGreen,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            guide.keyPoints.forEach { pt ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(text = "✔", color = EmeraldPrimary, fontSize = 11.sp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = pt,
                                        color = TextSecondary,
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (expanded) "Show Less" else "Read Details",
                            color = EmeraldLight,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = EmeraldLight,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
