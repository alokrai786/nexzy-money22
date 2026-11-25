package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    val exampleCalculation: String? = null,
    val disclaimer: String
)

object FinancialGuidesCatalog {
    const val STANDARD_EDUCATIONAL_DISCLAIMER =
        "Disclaimer: For general educational and illustrative purposes only. This article is not personalized investment, tax, or legal advice. Verify current statutory rules, RBI/SEBI/CBDT circulars, and consult a qualified professional before acting."

    val articles: List<FinancialGuideArticle> = listOf(
        FinancialGuideArticle(
            id = "understanding_sips",
            title = "Understanding SIPs: The Power of Compounding & Rupee Cost Averaging",
            tag = "Investing",
            category = "INVESTING",
            readTime = "4 min read",
            summary = "A Systematic Investment Plan (SIP) allows disciplined, automated investing in mutual funds at regular intervals, reducing the risk of timing the market.",
            detailedBody = "Instead of making lump-sum bets, a SIP deploys a fixed sum (e.g. ₹5,000 on the 5th of every month). When the market drops, your fixed installment buys more units (NAV is lower). When the market rises, you buy fewer units at higher prices. Over multi-year horizons, your average purchase cost per unit is smoothed across market cycles—a principle known as Rupee Cost Averaging. Coupled with long-term compounding, regular monthly SIPs can build meaningful wealth over time.",
            keyPoints = listOf(
                "Rupee Cost Averaging: Automatically buys more mutual fund units when markets correct and fewer when valuations are elevated.",
                "Discipline over Timing: Reduces emotional bias and panic selling during market volatility.",
                "Compounding Horizon: Reinvested returns generate returns over longer holding periods.",
                "Flexibility: Many funds allow starting from ₹500/month, pausing, or using Step-Up mandates."
            ),
            exampleCalculation = "Illustrative SIP Projection (assumed constant 12% p.a. compounded monthly, beginning-of-month installments; actual market returns vary):\n• 10 Years: Invested ₹12 Lakhs ➔ Illustrative Value ~₹23.23 Lakhs\n• 15 Years: Invested ₹18 Lakhs ➔ Illustrative Value ~₹50.46 Lakhs\n• 20 Years: Invested ₹24 Lakhs ➔ Illustrative Value ~₹99.91 Lakhs",
            disclaimer = "Disclaimer: Mutual fund investments are subject to market risks; SIP illustrations assume constant rates of return that are not guaranteed. Read all scheme-related documents carefully. $STANDARD_EDUCATIONAL_DISCLAIMER"
        ),
        FinancialGuideArticle(
            id = "tax_saving_ty26_27",
            title = "Tax Planning for Tax Year 2026-27: New Regime vs Old Regime",
            tag = "Tax Planning",
            category = "TAXES",
            readTime = "5 min read",
            summary = "Understand Tax Year 2026-27 rules: zero tax up to ₹12L taxable income (₹12.75L for salaried) under the New Regime, while Section 80C, 80D, and 80CCD(1B) apply only in the Old Regime.",
            detailedBody = "For Tax Year 2026-27, the New Tax Regime is the default regime. Under the New Regime, resident individuals have zero normal-rate income tax up to ₹12,00,000 (₹12L) of taxable income through the Section 87A rebate (excluding special-rate incomes such as capital gains). For salaried taxpayers, adding the ₹75,000 standard deduction makes gross salary up to ₹12.75 Lakhs effectively tax-free under the New Regime. Traditional Chapter VI-A deductions—including Section 80C (up to ₹1.5L), Section 80D (health insurance), and Section 80CCD(1B) (extra ₹50,000 NPS)—are available ONLY in the Old Regime and cannot be claimed under the New Regime. For listed equity investments, LTCG above ₹1.25 Lakh is taxed at 12.5% (Section 112A) and STCG at 20% (Section 111A) as special-rate income.",
            keyPoints = listOf(
                "New Regime Zero-Tax Threshold (Tax Year 2026-27): Zero income tax up to ₹12L taxable income (and up to ₹12.75L gross salary for salaried individuals with the ₹75,000 standard deduction) on normal slab income via rebate.",
                "Section 80C (Old Regime ONLY): Up to ₹1.5 Lakh deduction (ELSS, PPF, EPF, life insurance, tuition fees) is available strictly in the Old Regime—not allowed in the New Regime.",
                "Section 80D Health Cover (Old Regime ONLY): Up to ₹25,000 for self/family and up to ₹50,000 for senior citizen parents is available strictly in the Old Regime—not allowed in the New Regime.",
                "NPS Section 80CCD(1B) (Old Regime ONLY): Extra ₹50,000 deduction over and above Section 80C is available strictly in the Old Regime—not allowed in the New Regime.",
                "Capital Gains (Special Rates): Listed equity LTCG above ₹1.25L is taxed at 12.5% and STCG at 20%; special-rate incomes do not qualify for the Section 87A rebate."
            ),
            exampleCalculation = "Illustrative Regime Comparison (Tax Year 2026-27):\n• Salaried gross income ₹12.75L → ₹75,000 standard deduction → ₹12.00L taxable income → ₹0 normal slab tax under New Regime.\n• Taxpayers claiming large Old Regime-only deductions (80C + 80D + 80CCD(1B) + HRA + Section 24(b) home loan interest) should compare exact liability under both regimes before opting out of the default New Regime.",
            disclaimer = "Disclaimer: Tax rules for Tax Year 2026-27 (Income-tax Act provisions, rebates, surcharges, and special-rate exclusions) are summarized for general education only and are not tax filing advice. Consult a Chartered Accountant or refer to official Income Tax Department notifications."
        ),
        FinancialGuideArticle(
            id = "beginners_mutual_funds",
            title = "Beginner's Guide to Mutual Funds: Categories, NAV & Direct vs Regular Plans",
            tag = "Mutual Funds",
            category = "INVESTING",
            readTime = "4 min read",
            summary = "Understand equity vs debt vs hybrid funds, NAV, expense ratios, and an illustrative comparison of Direct vs Regular plans under an explicit assumed expense-ratio gap.",
            detailedBody = "A mutual fund pools capital from investors into a diversified portfolio of equities, government securities, or bonds managed by an Asset Management Company (AMC). Net Asset Value (NAV) reflects the per-unit value after deducting the fund's Total Expense Ratio (TER). Direct plans do not include distributor trail commissions, so their expense ratio is lower than the Regular plan of the exact same scheme—while investors who want ongoing distributor guidance may still opt for Regular plans. The long-term difference depends entirely on the actual expense-ratio gap and realized market returns.",
            keyPoints = listOf(
                "Large Cap Index Funds (e.g. Nifty 50): Generally lower expense ratios, tracking a broad index of large companies.",
                "Flexi Cap Funds: Active allocation across large, mid, and small-cap stocks at the fund manager's discretion.",
                "Debt / Liquid Funds: Lower volatility than equity funds, commonly used for short-term goals or liquidity buffers.",
                "Direct vs Regular Plans: Same underlying portfolio, different expense ratios because Regular plans include distributor commission; the compounding gap depends on the actual expense-ratio difference.",
                "Growth vs IDCW: Growth retains gains within NAV; IDCW distributes periodic payouts that are taxable at your slab rate."
            ),
            exampleCalculation = "Illustration — Assumed 1.0% Expense-Ratio Gap (₹10,000/month SIP for 20 years, assuming 12.8% p.a. gross return compounded monthly, beginning-of-month installments):\n• Direct Plan (assumed 0.8% TER ➔ 12.0% net p.a.): ~₹99.91 Lakhs\n• Regular Plan (assumed 1.8% TER ➔ 11.0% net p.a.): ~₹87.36 Lakhs\n• Illustrative Gap for an assumed 1.0% TER difference: ~₹12.56 Lakhs.\n(Illustration only: actual expense-ratio gaps vary widely by fund category, e.g., ~0.2%–0.5% in index/debt funds and ~0.6%–1.2% in active equity funds.)",
            disclaimer = "Disclaimer: The Direct vs Regular comparison is a mathematical illustration based on an assumed 1.0% expense-ratio gap and constant gross return. Actual expense ratios, distributor value-add, and scheme returns vary and are not guaranteed. Mutual fund investments are subject to market risks."
        ),
        FinancialGuideArticle(
            id = "50_30_20_rule",
            title = "The 50:30:20 Budgeting Rule for Indian Households",
            tag = "Budgeting",
            category = "BUDGETING",
            readTime = "3 min read",
            summary = "Allocate 50% of net in-hand income to essentials, 30% to lifestyle desires, and automate at least 20% towards savings and wealth creation.",
            detailedBody = "Balancing rising urban living expenses with long-term financial goals requires a structured ratio framework. 50% covers mandatory needs: rent/EMI, groceries, school fees, utilities, and insurance. 30% covers discretionary lifestyle spending: dining out, travel, gadgets, and entertainment. The remaining 20% (or more) is automated on salary day toward emergency buffers and long-term investments before discretionary spending begins.",
            keyPoints = listOf(
                "Essentials (50%): Housing, food, utilities, health/term insurance, and mandatory debt obligations.",
                "Wants (30%): Leisure, dining, shopping, subscriptions, and lifestyle upgrades.",
                "Savings & Wealth (20%+): Emergency fund replenishment, retirement accounts, and diversified investments.",
                "Metro Adjustment: In high-rent cities where essentials exceed 50%, adapt the split (e.g., 60:15:25) while protecting your savings rate."
            ),
            disclaimer = "Disclaimer: The 50:30:20 ratio is a general budgeting guideline and may not fit every household income level, debt obligation, or family responsibility. $STANDARD_EDUCATIONAL_DISCLAIMER"
        ),
        FinancialGuideArticle(
            id = "home_loan_prepayment",
            title = "Home Loan Prepayment: The 1 Extra EMI Trick",
            tag = "Loan Strategy",
            category = "LOANS",
            readTime = "4 min read",
            summary = "Making periodic principal prepayments—such as one extra EMI per year—can significantly reduce total interest outgo and shorten a long-tenure home loan.",
            detailedBody = "In the early years of a long-tenure amortizing home loan, a large portion of each monthly EMI goes toward interest rather than principal. When you make a lump-sum prepayment toward principal, future interest accrues on a smaller outstanding balance, compounding your interest savings over the remaining tenure. Before prepaying, check your loan sanction letter for prepayment terms: RBI's zero-prepayment-charge mandate applies specifically to floating-rate loans sanctioned to individual borrowers for non-business purposes, whereas fixed-rate loans, dual-rate loans during the fixed period, and business/non-individual loans may still carry prepayment penalties.",
            keyPoints = listOf(
                "Early Impact: Principal prepayments made in the first 5 years save substantially more interest than identical prepayments late in the loan tenure.",
                "The 1 Extra EMI Habit: Paying 13 EMIs per year instead of 12 can shave several years off a typical 20-year loan (exact savings depend on interest rate and timing).",
                "Tenure vs EMI Reduction: Requesting tenure reduction (keeping EMI unchanged) typically maximizes total interest saved compared to reducing monthly EMI.",
                "Zero Prepayment Charges Scope: Under RBI rules, zero prepayment/foreclosure charges apply ONLY to floating-rate loans for individual borrowers (non-business purposes). Fixed-rate loans and non-individual/business loans may attract lender charges."
            ),
            disclaimer = "Disclaimer: Loan prepayment terms, minimum prepayment amounts, and foreclosure charges depend on your lender's sanction letter and applicable RBI directives (zero-charge protection applies only to floating-rate loans for individual borrowers on non-business loans). Confirm exact terms with your bank/HFC before prepaying."
        ),
        FinancialGuideArticle(
            id = "emergency_fortress",
            title = "Building a 6-Month Emergency Fortress",
            tag = "Risk Mitigation",
            category = "BUDGETING",
            readTime = "3 min read",
            summary = "Before taking equity market risk, set aside 6 months of essential household expenses in liquid, low-volatility instruments.",
            detailedBody = "An emergency fund protects your long-term investments from forced liquidation during unexpected shocks such as job loss, medical emergencies, or urgent home repairs. Its goal is capital preservation and rapid liquidity—not return maximization.",
            keyPoints = listOf(
                "Calculate Target: (Monthly Rent/EMI + Utilities + Groceries + Insurance + School Fees) × 6 months.",
                "Liquidity Split: Keep a portion in an instant-access savings account / sweep FD and the remainder in low-volatility liquid or overnight funds.",
                "Avoid High-Cost Debt: Helps prevent relying on credit card rollover interest or high-APR personal loans during emergencies."
            ),
            disclaimer = "Disclaimer: Required emergency fund size depends on income stability, dependents, insurance cover, and liabilities. Liquid and overnight mutual funds are not bank deposits and carry market/credit risks. $STANDARD_EDUCATIONAL_DISCLAIMER"
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinancialGuidesScreen(
    initialExpandedGuideId: String? = null,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") }

    val guides = remember { FinancialGuidesCatalog.articles }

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
                    val colorScheme = MaterialTheme.colorScheme
                    Surface(
                        onClick = { selectedCategory = catKey },
                        color = if (isSelected) colorScheme.primaryContainer else ChipUnselectedBg,
                        shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) colorScheme.primary else ChipUnselectedBorder
                        ),
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = label,
                                color = if (isSelected) colorScheme.onPrimaryContainer else TextSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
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
                                            text = "Illustrative Example:",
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

                    // Explicit Disclaimer rendered on every article card
                    Surface(
                        color = Color(0x1AF59E0B),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("guide_disclaimer_${guide.id}")
                    ) {
                        Text(
                            text = guide.disclaimer,
                            color = TextSecondary,
                            fontSize = 10.5.sp,
                            lineHeight = 15.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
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
