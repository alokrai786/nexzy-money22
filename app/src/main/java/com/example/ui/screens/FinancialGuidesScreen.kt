package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
    val category: String, // "INVESTING", "TAXES", "BUDGETING", "LOANS"
    val readTime: String,
    val summary: String,
    val detailedBody: String,
    val keyPoints: List<String>,
    val exampleCalculation: String? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinancialGuidesScreen(
    initialExpandedGuideId: String? = null,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") }

    val guides = remember {
        listOf(
            FinancialGuideArticle(
                id = "understanding_sips",
                title = "Understanding SIPs: The Power of Compounding & Rupee Cost Averaging",
                tag = "Investing",
                category = "INVESTING",
                readTime = "4 min read",
                summary = "A Systematic Investment Plan (SIP) allows disciplined, automated investing in mutual funds at regular intervals, eliminating the risk of timing the market.",
                detailedBody = "Instead of making lump-sum bets, a SIP deploys a fixed sum (e.g. ₹5,000 on the 5th of every month). When the market drops, your fixed installment buys more units (NAV is lower). When the market rises, you buy fewer units at higher prices. Over multi-year horizons, your average purchase cost per unit is substantially lower than market peaks—a principle known as Rupee Cost Averaging. Coupled with the eighth wonder of compounding, small regular monthly SIPs yield monumental wealth.",
                keyPoints = listOf(
                    "Rupee Cost Averaging: Automatically buys more mutual fund units when markets correct and fewer when expensive.",
                    "Discipline over Timing: Removes emotional bias and panic selling during market corrections.",
                    "Compounding Horizon: Money makes returns, and those returns generate their own returns. Wealth growth accelerates exponentially after year 7.",
                    "Flexibility: You can start from as low as ₹500/month, pause, or increase via Step-Up mandates anytime."
                ),
                exampleCalculation = "A disciplined ₹10,000/month SIP compounding at an annualized 12%:\n• 10 Years: Invested ₹12 Lakhs ➔ Value ~₹23.2 Lakhs (Gain: +₹11.2L)\n• 15 Years: Invested ₹18 Lakhs ➔ Value ~₹50.5 Lakhs (Gain: +₹32.5L)\n• 20 Years: Invested ₹24 Lakhs ➔ Value ~₹99.9 Lakhs (Gain: +₹75.9L)"
            ),
            FinancialGuideArticle(
                id = "tax_saving_fy24_25",
                title = "Tax Saving Strategies for FY 2024-25 & Budget 2024 Updates",
                tag = "Tax Planning",
                category = "TAXES",
                readTime = "5 min read",
                summary = "Optimize your income tax liability under Section 80C, 80D, 80CCD, and navigate the revised capital gains tax rules and new regime slabs.",
                detailedBody = "The Union Budget 2024 established the New Tax Regime as default, raising the standard deduction to ₹75,000 and widening the 0% slab up to ₹7.75 Lakhs under Section 87A rebate. However, taxpayers with significant home loan interest (Section 24b up to ₹2L), HRA, 80C (PPF/ELSS up to ₹1.5L), and 80D (Health Insurance up to ₹75,000) may still save more under the Old Regime. For equity investors, long-term capital gains (LTCG) above ₹1.25 Lakh are now taxed at 12.5%, while short-term capital gains (STCG) are taxed at 20%.",
                keyPoints = listOf(
                    "New Regime Threshold: Zero tax liability for salaried individuals with taxable income up to ₹7.75 Lakhs (with standard deduction).",
                    "Section 80C Trio: Maximize ₹1.5 Lakh limit using ELSS (3-yr shortest lock-in), PPF (15-yr sovereign tax-free interest), or EPF.",
                    "Section 80D Health Cover: Claim up to ₹25,000 for self/family and up to ₹50,000 for senior citizen parents.",
                    "NPS Section 80CCD(1B): Exclusive extra ₹50,000 tax deduction available over and above the ₹1.5 Lakh 80C cap.",
                    "Budget 2024 Capital Gains: Equity LTCG increased to 12.5% (annual exemption raised to ₹1.25L); STCG increased to 20%."
                ),
                exampleCalculation = "Breakeven Formula:\nIf your eligible deductions (80C + 80D + HRA + Home Loan Interest) exceed ₹3.75 Lakhs, the Old Regime usually yields lower tax. Below ₹3.75 Lakhs, the New Regime provides a lower tax outflow and requires zero paperwork."
            ),
            FinancialGuideArticle(
                id = "beginners_mutual_funds",
                title = "Beginner's Guide to Mutual Funds: Categories, NAV & Direct Plans",
                tag = "Mutual Funds",
                category = "INVESTING",
                readTime = "4 min read",
                summary = "Master the basics of mutual funds: equity vs debt vs hybrid funds, expense ratios, active vs passive index funds, and Direct vs Regular plans.",
                detailedBody = "A mutual fund pools capital from thousands of investors to purchase a diversified portfolio of equities, government securities, and bonds managed by a professional fund manager. Net Asset Value (NAV) represents the market value per unit. The Expense Ratio is the annual fee charged by the Asset Management Company (AMC). Always choose 'Direct-Growth' plans rather than 'Regular' plans—Direct plans bypass broker distributor commissions, saving 0.5% to 1.5% annually which compounds to millions over 20 years.",
                keyPoints = listOf(
                    "Large Cap Index Funds (Nifty 50): Lowest expense ratio, invests in India's top 50 blue-chip companies; best starting foundation.",
                    "Flexi Cap Funds: Freedom to allocate across large, mid, and small-cap stocks dynamically based on economic cycles.",
                    "Debt / Liquid Funds: Extremely low volatility, ideal for parking emergency funds or short-term goals under 3 years.",
                    "Direct vs Regular: Direct plans have lower expense ratios because no commission is paid to intermediaries; 1% saved equals ~20% more wealth over 25 years.",
                    "Growth vs IDCW: Growth reinvests profits for compounding; IDCW pays periodic taxable dividends."
                ),
                exampleCalculation = "Cost of 1% Distributor Commission over 20 Years:\n• Regular Plan (Expense Ratio 1.8%): ₹10,000/mo at 12% ➔ ~₹83.2 Lakhs\n• Direct Plan (Expense Ratio 0.8%): ₹10,000/mo at 13% ➔ ~₹99.9 Lakhs\nDirect plan delivers an extra ₹16.7 Lakhs in your pocket for the exact same underlying portfolio!"
            ),
            FinancialGuideArticle(
                id = "50_30_20_rule",
                title = "The 50:30:20 Budgeting Rule for Indian Households",
                tag = "Budgeting",
                category = "BUDGETING",
                readTime = "3 min read",
                summary = "Allocate 50% of net in-hand income to essentials, 30% to lifestyle desires, and automate at least 20% towards wealth creation.",
                detailedBody = "Balancing rising Tier-1 city living expenses with long-term retirement goals requires a clear ratio framework. 50% covers mandatory needs: rent/EMI, groceries, school fees, utilities, and medicines. 30% allows guilt-free discretionary lifestyle: dining out, vacations, gadgets, and entertainment. The remaining 20% must be auto-debited on salary day into investments before you spend a single rupee.",
                keyPoints = listOf(
                    "Essentials (50%): Housing, food, utilities, health insurance, and debt minimums.",
                    "Wants (30%): Weekend leisure, shopping, streaming subscriptions, and lifestyle upgrades.",
                    "Savings & Wealth (20%+): Equity SIPs, PPF, emergency fund replenishment.",
                    "Metro Adjustment: In cities like Mumbai, Bengaluru, or Delhi-NCR where rents exceed 30%, flex to a 60:15:25 model."
                )
            ),
            FinancialGuideArticle(
                id = "home_loan_prepayment",
                title = "Home Loan Prepayment: The 1 Extra EMI Trick",
                tag = "Loan Strategy",
                category = "LOANS",
                readTime = "4 min read",
                summary = "Paying just one additional EMI per year directly reduces loan principal and slashes 5 to 7 years off a 20-year home loan.",
                detailedBody = "In the initial 5 to 8 years of a home loan, up to 75% of your monthly EMI is consumed by interest payments, barely touching the borrowed principal. When you make an additional prepayment, 100% of that payment directly reduces the outstanding principal balance. This permanently prevents compounding interest from accumulating on that portion.",
                keyPoints = listOf(
                    "Early Impact: Prepayments made in years 1-5 have 4x the impact of prepayments made in years 15-20.",
                    "The 1 Extra EMI Rule: Paying 13 EMIs in a 12-month calendar year shaves ~5 years off a 20-year loan.",
                    "Principal Reduction: Always instruct your bank to reduce tenure rather than monthly EMI to maximize interest savings.",
                    "Zero Penalty: Floating rate home loans carry zero prepayment penalty under RBI statutory mandates."
                )
            ),
            FinancialGuideArticle(
                id = "emergency_fortress",
                title = "Building a 6-Month Emergency Fortress",
                tag = "Risk Mitigation",
                category = "BUDGETING",
                readTime = "3 min read",
                summary = "Before risking capital in equities or crypto, secure 6 months of mandatory household expenses in liquid, low-volatility accounts.",
                detailedBody = "An emergency fund protects your long-term equity SIPs from being liquidated at a loss during untimely emergencies such as job loss, medical hospitalizations, or home repairs. The fund should never be treated as an investment to maximize yield—its sole objective is capital preservation and instant liquidity.",
                keyPoints = listOf(
                    "Calculate Target: (Monthly Rent/EMI + Utilities + Groceries + Insurance) × 6 months.",
                    "Allocation Split: 50% in an auto-sweep savings bank account; 50% in top-rated overnight or liquid mutual funds.",
                    "Psychological Moat: Prevents taking high-interest personal loans or credit card rollover debt during sudden crises."
                )
            )
        )
    }

    val filteredGuides = remember(guides, searchQuery, selectedCategory) {
        guides.filter { guide ->
            val matchesCategory = selectedCategory == "ALL" || guide.category == selectedCategory
            val matchesQuery = searchQuery.isBlank() ||
                    guide.title.contains(searchQuery, ignoreCase = true) ||
                    guide.summary.contains(searchQuery, ignoreCase = true) ||
                    guide.tag.contains(searchQuery, ignoreCase = true)
            matchesCategory && matchesQuery
        }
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
                    text = "FINANCIAL ACADEMY",
                    color = LimeAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "Indian Wealth & Tax Guides",
                    color = TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "Practical, quantitative financial strategies simplified for Indian investors.",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            }
        }

        // Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search guides by topic, keyword, or section...", fontSize = 13.sp) },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = "Search", tint = TextSecondary, modifier = Modifier.size(18.dp))
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear", tint = TextSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldPrimary,
                    unfocusedBorderColor = GlassBorderSubtle,
                    focusedContainerColor = DarkSurfaceElevated,
                    unfocusedContainerColor = DarkSurfaceElevated,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_search_guides")
            )
        }

        // Category Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "ALL" to "All Topics",
                    "INVESTING" to "SIP & Investing",
                    "TAXES" to "Tax Saving",
                    "LOANS" to "Loan Management",
                    "BUDGETING" to "Budgeting"
                ).forEach { (catKey, label) ->
                    val isSelected = selectedCategory == catKey
                    Surface(
                        color = if (isSelected) EmeraldPrimary.copy(alpha = 0.25f) else ChipUnselectedBg,
                        shape = RoundedCornerShape(16.dp),
                        border = CardDefaults.outlinedCardBorder().copy(
                            brush = Brush.horizontalGradient(
                                if (isSelected) listOf(EmeraldPrimary, Color(0xFF00F2FE))
                                else listOf(ChipUnselectedBorder, ChipUnselectedBorder)
                            )
                        ),
                        modifier = Modifier.clickable { selectedCategory = catKey }
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) EmeraldLight else TextSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Guides Cards List
        items(filteredGuides, key = { it.id }) { guide ->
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
                        Surface(
                            color = Color(0x3310B981),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = guide.tag,
                                color = LimeAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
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
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp
                    )

                    AnimatedVisibility(visible = expanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 1.dp)

                            // Detailed Body Text
                            Text(
                                text = guide.detailedBody,
                                color = TextPrimary,
                                fontSize = 12.5.sp,
                                lineHeight = 19.sp
                            )

                            // Key Actionable Takeaways
                            Surface(
                                color = Color(0x1A10B981),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Actionable Takeaways:",
                                        color = EmeraldLight,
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
                                                fontSize = 11.5.sp,
                                                lineHeight = 17.sp
                                            )
                                        }
                                    }
                                }
                            }

                            // Practical Example Calculation if available
                            if (guide.exampleCalculation != null) {
                                Surface(
                                    color = Color(0x1F38BDF8),
                                    shape = RoundedCornerShape(10.dp),
                                    border = CardDefaults.outlinedCardBorder().copy(
                                        brush = Brush.horizontalGradient(listOf(Color(0xFF38BDF8).copy(alpha = 0.5f), Color(0xFF818CF8).copy(alpha = 0.4f)))
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Practical Compounding Model:",
                                            color = Color(0xFF38BDF8),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = guide.exampleCalculation,
                                            color = TextPrimary,
                                            fontSize = 11.5.sp,
                                            lineHeight = 17.sp
                                        )
                                    }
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
                            text = if (expanded) "Show Less" else "Read Full Guide",
                            color = EmeraldLight,
                            fontSize = 11.5.sp,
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
