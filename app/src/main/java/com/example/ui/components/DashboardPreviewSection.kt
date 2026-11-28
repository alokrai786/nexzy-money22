package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AffiliateRepository
import com.example.model.CalculatorType
import com.example.model.FinancialDashboardState
import com.example.model.GlobalCurrency
import com.example.ui.components.AffiliateOfferDetailSheet
import com.example.ui.theme.*
import com.example.utils.CurrencyFormatter
import com.example.utils.EmiReminderManager
import com.example.utils.FinancialCalculators
import com.example.utils.SavingsGoalManager
import kotlin.math.roundToInt

@Composable
fun DashboardPreviewSection(
    dashboardState: FinancialDashboardState,
    onStateChange: (FinancialDashboardState) -> Unit,
    onOpenCalculator: (CalculatorType) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCustomizerDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section Header with Illustrative Disclaimer & Customize button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "FINANCIAL DASHBOARD",
                        color = LimeAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0x2210B981))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "PREVIEW",
                            color = SageGreen,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    text = "Wealth Intelligence Hub",
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            // Customize Preview Button
            OutlinedButton(
                onClick = { showCustomizerDialog = true },
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = SageGreen
                ),
                border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderEmerald),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.testTag("customize_preview_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Adjust Values",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Illustrative Banner Note
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0x1A059669))
                .border(1.dp, Color(0x3310B981), RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = SageGreen,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Illustrative sample metrics. NexzyMoney does not link bank accounts — adjust values anytime to model your personal finances.",
                color = TextSecondary,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
        }

        // ==============================================================
        // TOP-LEVEL PORTFOLIO SNAPSHOT (Net Worth, Asset Distribution, Growth Trends)
        // ==============================================================
        PortfolioSnapshotCard(
            dashboardState = dashboardState,
            onOpenCalculator = onOpenCalculator,
            onAdjustValuesRequested = { showCustomizerDialog = true }
        )

        // Card 1: Income Overview
        IncomeOverviewCard(dashboardState = dashboardState)

        // Card 2: Cash Flow (Income, Expenses, Monthly Surplus, Savings Rate)
        CashFlowCard(
            dashboardState = dashboardState,
            onOpenBudgetCalculator = { onOpenCalculator(CalculatorType.SALARY_HIKE) }
        )

        // Card 3: Monthly Spending (Essentials, Shopping, Dining, Progress Bars)
        MonthlySpendingCard(dashboardState = dashboardState)

        // Card 4: Spotlight "Crorepati" SIP & SWP Wealth Engines (Highlighted in preview)
        SpotlightCrorepatiAndSwpCard(
            onOpenCalculator = onOpenCalculator
        )

        // Card 5: Investment Portfolio Allocation (Equity, Debt, Gold/Cash + Donut Chart)
        InvestmentPortfolioCard(
            dashboardState = dashboardState,
            onOpenCrorepati = { onOpenCalculator(CalculatorType.CROREPATI_SIP) },
            onOpenSwp = { onOpenCalculator(CalculatorType.SWP) }
        )

        // Card 5: Financial Health Score (Transparent, user-entered inputs)
        FinancialHealthScoreCard(
            dashboardState = dashboardState,
            onOpenFullHealthAudit = { onOpenCalculator(CalculatorType.HEALTH_SCORE) }
        )

        // Card 6: Savings Goal Tracker (Multi-Target Progress & Monthly Savings Rate)
        SavingsGoalProgressCard(
            dashboardState = dashboardState,
            onOpenGoalTracker = { onOpenCalculator(CalculatorType.SAVINGS_GOAL_TRACKER) }
        )

        // Card 7: Global Currency to INR Converter (Travel & Overseas Investments)
        GlobalCurrencyPreviewCard(
            onOpenCurrencyConverter = { onOpenCalculator(CalculatorType.CURRENCY_CONVERTER) }
        )

        // Card 8: Automated EMI Payment Reminder & Calendar Alerts
        EmiReminderPreviewCard(
            onOpenEmiReminder = { onOpenCalculator(CalculatorType.EMI_REMINDER) }
        )

        // Card 9: Retirement Planning Calculator
        RetirementPlanningPreviewCard(
            onOpenRetirement = { onOpenCalculator(CalculatorType.RETIREMENT) }
        )

        // Card 10: FIRE Number Engine (Retirement Corpus & Withdrawal Rate Solver)
        FireNumberEngineCard(
            onOpenFullCalculator = { onOpenCalculator(CalculatorType.FIRE_ENGINE) }
        )
    }

    if (showCustomizerDialog) {
        DashboardCustomizerDialog(
            currentState = dashboardState,
            onDismiss = { showCustomizerDialog = false },
            onSave = { updated ->
                onStateChange(updated)
                showCustomizerDialog = false
            }
        )
    }
}

// -------------------------------------------------------------
// CARD 1: INCOME OVERVIEW
// -------------------------------------------------------------
@Composable
fun IncomeOverviewCard(dashboardState: FinancialDashboardState) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_income_overview")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0x3310B981)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Payments,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Income Overview",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Monthly take-home & growth",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }
                }

                // Growth badge
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x2210B981))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.TrendingUp,
                        contentDescription = null,
                        tint = LimeAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "+${dashboardState.incomeGrowthPercent}% vs prev",
                        color = LimeAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = "Current Monthly In-Hand",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    Text(
                        text = CurrencyFormatter.formatInr(dashboardState.monthlyIncome),
                        color = TextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "Previous: ${CurrencyFormatter.formatInr(dashboardState.previousMonthIncome)}",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }

                // Sparkline
                MiniTrendSparkline(
                    modifier = Modifier
                        .width(100.dp)
                        .height(36.dp),
                    color = LimeAccent
                )
            }
        }
    }
}

// -------------------------------------------------------------
// CARD 2: CASH FLOW
// -------------------------------------------------------------
@Composable
fun CashFlowCard(
    dashboardState: FinancialDashboardState,
    onOpenBudgetCalculator: () -> Unit
) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_cash_flow")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0x3338BDF8)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBalanceWallet,
                            contentDescription = null,
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Cash Flow & Surplus",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Income minus spending & EMIs",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }
                }

                Text(
                    text = "${dashboardState.savingsRatePercent.roundToInt()}% Savings Rate",
                    color = EmeraldPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Metrics row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(text = "Total Expenses", color = TextSecondary, fontSize = 11.sp)
                    Text(
                        text = CurrencyFormatter.formatInr(dashboardState.totalSpending + dashboardState.monthlyEmi),
                        color = Color(0xFFFDA4AF),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(text = "Monthly Surplus (Investable)", color = TextSecondary, fontSize = 11.sp)
                    Text(
                        text = CurrencyFormatter.formatInr(dashboardState.monthlySurplus),
                        color = EmeraldLight,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            // Visual bar of income distribution
            val income = dashboardState.monthlyIncome.coerceAtLeast(1.0)
            val expenseRatio = ((dashboardState.totalSpending) / income).toFloat().coerceIn(0f, 1f)
            val emiRatio = ((dashboardState.monthlyEmi) / income).toFloat().coerceIn(0f, 1f)
            val surplusRatio = ((dashboardState.monthlySurplus) / income).toFloat().coerceIn(0f, 1f)

            SmoothProgressBar(
                progress = surplusRatio,
                height = 10.dp,
                brush = Brush.horizontalGradient(listOf(EmeraldPrimary, LimeAccent))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Surplus: ${CurrencyFormatter.formatCompactInr(dashboardState.monthlySurplus)}",
                    color = SageGreen,
                    fontSize = 11.sp
                )
                Text(
                    text = "EMIs: ${CurrencyFormatter.formatCompactInr(dashboardState.monthlyEmi)}",
                    color = Color(0xFFFBBF24),
                    fontSize = 11.sp
                )
            }
        }
    }
}

// -------------------------------------------------------------
// CARD 3: MONTHLY SPENDING
// -------------------------------------------------------------
@Composable
fun MonthlySpendingCard(dashboardState: FinancialDashboardState) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_monthly_spending")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0x33F43F5E)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShoppingCart,
                            contentDescription = null,
                            tint = Color(0xFFFB7185),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Monthly Spending",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Lifestyle & Essential Breakup",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }
                }

                Text(
                    text = CurrencyFormatter.formatInr(dashboardState.totalSpending),
                    color = TextPrimary,
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp
                )
            }

            // Category progress bars
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                dashboardState.spendingCategories.forEach { category ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = category.name,
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                            Row {
                                Text(
                                    text = CurrencyFormatter.formatInr(category.amount),
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "(${(category.percentOfTotal * 100).roundToInt()}%)",
                                    color = TextMuted,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        SmoothProgressBar(
                            progress = category.percentOfTotal,
                            height = 6.dp,
                            brush = Brush.horizontalGradient(
                                listOf(Color(category.colorHex), Color(category.colorHex).copy(alpha = 0.7f))
                            )
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// CARD 4: SPOTLIGHT "CROREPATI" SIP & SWP WEALTH ENGINES
// -------------------------------------------------------------
@Composable
fun SpotlightCrorepatiAndSwpCard(
    onOpenCalculator: (CalculatorType) -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) } // 0: Crorepati SIP, 1: SWP
    var crorepatiTimelineYears by remember { mutableStateOf(15) }
    var swpCorpusLakhs by remember { mutableStateOf(50.0) }
    var swpMonthlyWithdrawalThousand by remember { mutableStateOf(35.0) }
    var showAffiliateDetail by remember { mutableStateOf(false) }
    var selectedOffer by remember { mutableStateOf(AffiliateRepository.featuredOffers[0]) }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_spotlight_crorepati_swp"),
        border = androidx.compose.foundation.BorderStroke(
            1.5.dp,
            if (selectedTab == 0) LimeAccent.copy(alpha = 0.6f) else SageGreen.copy(alpha = 0.6f)
        )
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Header with Highlight Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(if (selectedTab == 0) Color(0x33A3E635) else Color(0x3310B981)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (selectedTab == 0) Icons.Default.EmojiEvents else Icons.Default.Payments,
                            contentDescription = null,
                            tint = if (selectedTab == 0) LimeAccent else SageGreen,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (selectedTab == 0) "\"Crorepati\" SIP Engine" else "SWP Cashflow Engine",
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = if (selectedTab == 0) "₹1 Crore Wealth Simulator" else "Systematic Monthly Withdrawal",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }
                }

                // Spotlight Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selectedTab == 0) Color(0x33A3E635) else Color(0x3310B981))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (selectedTab == 0) "👑 ₹1 Cr Goal" else "🔥 Passive Income",
                        color = if (selectedTab == 0) LimeAccent else SageGreen,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Interactive Switcher Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x33000000))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = if (selectedTab == 0) EmeraldPrimary else Color.Transparent
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "👑 \"Crorepati\" SIP",
                            color = if (selectedTab == 0) Color(0xFF032219) else TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }

                Surface(
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = if (selectedTab == 1) EmeraldPrimary else Color.Transparent
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🔄 SWP Plan",
                            color = if (selectedTab == 1) Color(0xFF032219) else TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            // Dynamic Body
            if (selectedTab == 0) {
                // CROREPATI SIP PREVIEW
                val crorepatiResult = remember(crorepatiTimelineYears) {
                    FinancialCalculators.calculateCrorepatiSip(
                        targetCorpus = 10_000_000.0,
                        targetYears = crorepatiTimelineYears,
                        expectedReturnRate = 12.0
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Target Horizon to reach ₹1 Crore:",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "$crorepatiTimelineYears Years",
                            color = LimeAccent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Slider(
                        value = crorepatiTimelineYears.toFloat(),
                        onValueChange = { crorepatiTimelineYears = it.roundToInt() },
                        valueRange = 5f..25f,
                        steps = 19,
                        colors = SliderDefaults.colors(
                            thumbColor = LimeAccent,
                            activeTrackColor = EmeraldPrimary,
                            inactiveTrackColor = Color(0x33FFFFFF)
                        ),
                        modifier = Modifier.height(28.dp)
                    )

                    // Stats Grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Required Monthly SIP
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0x2210B981))
                                .border(1.dp, GlassBorderEmerald, RoundedCornerShape(10.dp))
                                .padding(10.dp)
                        ) {
                            Column {
                                Text("Monthly SIP Needed", color = TextMuted, fontSize = 10.sp)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = CurrencyFormatter.formatInr(crorepatiResult.requiredMonthlySip),
                                    color = EmeraldPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text("At 12% p.a. returns", color = TextSecondary, fontSize = 9.sp)
                            }
                        }

                        // Compounding Gain
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0x1AFFFFFF))
                                .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(10.dp))
                                .padding(10.dp)
                        ) {
                            Column {
                                Text("Compounding Gain", color = TextMuted, fontSize = 10.sp)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = CurrencyFormatter.formatCompactInr(crorepatiResult.wealthGained),
                                    color = LimeAccent,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text("On ₹${CurrencyFormatter.formatCompactInr(crorepatiResult.totalInvested)} invested", color = TextSecondary, fontSize = 9.sp)
                            }
                        }
                    }

                    // 10% Step-Up Alternative pill
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x1A38BDF8))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(imageVector = Icons.Default.FlashOn, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "10% Annual Step-up: Start with only ${CurrencyFormatter.formatInr(crorepatiResult.requiredSipWith10PercentStepUp)}/mo!",
                            color = Color(0xFF38BDF8),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // Primary Button to Full Calculator
                    Button(
                        onClick = { onOpenCalculator(CalculatorType.CROREPATI_SIP) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = Color(0xFF032219)
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_crorepati_calculator_preview_cta")
                    ) {
                        Text(
                            text = "Launch Full \"Crorepati\" SIP Calculator",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(imageVector = Icons.Default.ArrowForward, contentDescription = null, modifier = Modifier.size(14.dp))
                    }

                    val sipOffer = AffiliateRepository.getActiveOfferForCalculator(CalculatorType.SIP)
                    if (sipOffer != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0x1410B981))
                                .border(1.dp, Color(0x3310B981), RoundedCornerShape(8.dp))
                                .clickable {
                                    selectedOffer = sipOffer
                                    showAffiliateDetail = true
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(imageVector = Icons.Default.Verified, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = sipOffer.title,
                                    color = SageGreen,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Icon(imageVector = Icons.Default.ChevronRight, contentDescription = null, tint = SageGreen, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            } else {
                // SWP (SYSTEMATIC WITHDRAWAL PLAN) PREVIEW
                val swpResult = remember(swpCorpusLakhs, swpMonthlyWithdrawalThousand) {
                    FinancialCalculators.calculateSwp(
                        initialCorpus = swpCorpusLakhs * 100_000.0,
                        monthlyWithdrawal = swpMonthlyWithdrawalThousand * 1_000.0,
                        annualReturnRate = 8.5,
                        tenureYears = 15
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Corpus Slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Retirement Corpus:", color = TextSecondary, fontSize = 12.sp)
                        Text(
                            text = CurrencyFormatter.formatInr(swpCorpusLakhs * 100_000.0),
                            color = EmeraldLight,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = swpCorpusLakhs.toFloat(),
                        onValueChange = { swpCorpusLakhs = it.toDouble() },
                        valueRange = 10f..200f,
                        steps = 37,
                        colors = SliderDefaults.colors(
                            thumbColor = SageGreen,
                            activeTrackColor = EmeraldPrimary,
                            inactiveTrackColor = Color(0x33FFFFFF)
                        ),
                        modifier = Modifier.height(26.dp)
                    )

                    // Monthly Withdrawal Slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Monthly Payout (SWP):", color = TextSecondary, fontSize = 12.sp)
                        Text(
                            text = "${CurrencyFormatter.formatInr(swpMonthlyWithdrawalThousand * 1_000.0)} /mo",
                            color = LimeAccent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = swpMonthlyWithdrawalThousand.toFloat(),
                        onValueChange = { swpMonthlyWithdrawalThousand = it.toDouble() },
                        valueRange = 10f..100f,
                        steps = 17,
                        colors = SliderDefaults.colors(
                            thumbColor = LimeAccent,
                            activeTrackColor = LimeAccent,
                            inactiveTrackColor = Color(0x33FFFFFF)
                        ),
                        modifier = Modifier.height(26.dp)
                    )

                    // Stats Grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0x2238BDF8))
                                .border(1.dp, Color(0x4438BDF8), RoundedCornerShape(10.dp))
                                .padding(10.dp)
                        ) {
                            Column {
                                Text("Total Withdrawn (15 Yrs)", color = TextMuted, fontSize = 10.sp)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = CurrencyFormatter.formatCompactInr(swpResult.totalWithdrawn),
                                    color = Color(0xFF38BDF8),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text("Direct to bank monthly", color = TextSecondary, fontSize = 9.sp)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0x2210B981))
                                .border(1.dp, GlassBorderEmerald, RoundedCornerShape(10.dp))
                                .padding(10.dp)
                        ) {
                            Column {
                                Text("Remaining Final Corpus", color = TextMuted, fontSize = 10.sp)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = CurrencyFormatter.formatCompactInr(swpResult.finalRemainingCorpus),
                                    color = EmeraldPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text(if (swpResult.finalRemainingCorpus >= swpCorpusLakhs * 100_000.0) "Capital Grew! 🌿" else "Sustainable 🛡️", color = SageGreen, fontSize = 9.sp)
                            }
                        }
                    }

                    // Primary Button to Full SWP Calculator
                    Button(
                        onClick = { onOpenCalculator(CalculatorType.SWP) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = Color(0xFF032219)
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_swp_calculator_preview_cta")
                    ) {
                        Text(
                            text = "Launch Full SWP Calculator",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(imageVector = Icons.Default.ArrowForward, contentDescription = null, modifier = Modifier.size(14.dp))
                    }

                    val swpOffer = AffiliateRepository.getActiveOfferForCalculator(CalculatorType.SWP)
                    if (swpOffer != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0x14A3E635))
                                .border(1.dp, Color(0x33A3E635), RoundedCornerShape(8.dp))
                                .clickable {
                                    selectedOffer = swpOffer
                                    showAffiliateDetail = true
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(imageVector = Icons.Default.Verified, contentDescription = null, tint = LimeAccent, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = swpOffer.title,
                                    color = LimeAccent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Icon(imageVector = Icons.Default.ChevronRight, contentDescription = null, tint = LimeAccent, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }
    }

    if (showAffiliateDetail && AffiliateRepository.isAffiliateEnabled && selectedOffer.hasVerifiedDestination) {
        AffiliateOfferDetailSheet(
            offer = selectedOffer,
            onDismiss = { showAffiliateDetail = false }
        )
    }
}

// -------------------------------------------------------------
// CARD 5: INVESTMENT PORTFOLIO
// -------------------------------------------------------------
@Composable
fun InvestmentPortfolioCard(
    dashboardState: FinancialDashboardState,
    onOpenCrorepati: () -> Unit,
    onOpenSwp: () -> Unit
) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_investment_portfolio")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0x33A3E635)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PieChart,
                            contentDescription = null,
                            tint = LimeAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Investment Portfolio",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Illustrative Asset Allocation",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = onOpenCrorepati,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(text = "👑 Crore SIP", color = LimeAccent, fontSize = 11.sp)
                    }
                    TextButton(
                        onClick = onOpenSwp,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(text = "🔄 SWP", color = SageGreen, fontSize = 11.sp)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Donut Chart
                val slices = listOf(
                    ChartSlice("Equity", dashboardState.equityAllocationPercent.toDouble(), EmeraldPrimary),
                    ChartSlice("Debt", dashboardState.debtAllocationPercent.toDouble(), Color(0xFF38BDF8)),
                    ChartSlice("Gold/Cash", dashboardState.goldCashAllocationPercent.toDouble(), Color(0xFFFBBF24))
                )

                DonutChart(
                    slices = slices,
                    modifier = Modifier.size(110.dp),
                    strokeWidth = 18.dp,
                    centerTitle = CurrencyFormatter.formatCompactInr(dashboardState.totalPortfolioValue),
                    centerSubtitle = "Corpus"
                )

                Spacer(modifier = Modifier.width(18.dp))

                // Legends
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PortfolioLegendItem(
                        title = "Equity (Mutual Funds & Stocks)",
                        percent = (dashboardState.equityAllocationPercent * 100).roundToInt(),
                        color = EmeraldPrimary,
                        amount = dashboardState.totalPortfolioValue * dashboardState.equityAllocationPercent
                    )
                    PortfolioLegendItem(
                        title = "Debt (PPF, EPF & FD)",
                        percent = (dashboardState.debtAllocationPercent * 100).roundToInt(),
                        color = Color(0xFF38BDF8),
                        amount = dashboardState.totalPortfolioValue * dashboardState.debtAllocationPercent
                    )
                    PortfolioLegendItem(
                        title = "Gold & Liquid Cash",
                        percent = (dashboardState.goldCashAllocationPercent * 100).roundToInt(),
                        color = Color(0xFFFBBF24),
                        amount = dashboardState.totalPortfolioValue * dashboardState.goldCashAllocationPercent
                    )
                }
            }
        }
    }
}

@Composable
fun PortfolioLegendItem(
    title: String,
    percent: Int,
    color: Color,
    amount: Double
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "$percent% $title".take(18) + "...",
                color = TextSecondary,
                fontSize = 11.sp
            )
        }
        Text(
            text = CurrencyFormatter.formatCompactInr(amount),
            color = TextPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

// -------------------------------------------------------------
// CARD 5: FINANCIAL HEALTH SCORE
// -------------------------------------------------------------
@Composable
fun FinancialHealthScoreCard(
    dashboardState: FinancialDashboardState,
    onOpenFullHealthAudit: () -> Unit
) {
    // Calculated deterministically and transparently from actual inputs
    val healthResult = remember(dashboardState) {
        FinancialCalculators.calculateFinancialHealthScore(
            monthlyIncome = dashboardState.monthlyIncome,
            monthlyExpenses = dashboardState.totalSpending,
            monthlyEmi = dashboardState.monthlyEmi,
            emergencyFund = dashboardState.emergencyFundSaved,
            monthlyInvestment = dashboardState.monthlySurplus,
            hasHealthInsurance = dashboardState.hasHealthInsurance,
            hasTermInsurance = dashboardState.hasTermInsurance
        )
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_financial_health_score")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0x3310B981)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.HealthAndSafety,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Financial Health Score",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Transparent audit from user inputs",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }
                }

                Button(
                    onClick = onOpenFullHealthAudit,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0x3310B981),
                        contentColor = SageGreen
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(text = "Full Audit", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FinancialHealthGauge(
                    score = healthResult.overallScore,
                    size = 120.dp
                )

                Spacer(modifier = Modifier.width(16.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = healthResult.rating,
                        color = LimeAccent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Score is calculated from 4 pillars: Emergency Fund, Savings Rate, EMI Load & Insurance.",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "No arbitrary visitor estimation",
                            color = TextMuted,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// CARD 6: SAVINGS GOAL TRACKER (MULTI-TARGET PROGRESS)
// -------------------------------------------------------------
@Composable
fun SavingsGoalProgressCard(
    dashboardState: FinancialDashboardState,
    onOpenGoalTracker: () -> Unit
) {
    val context = LocalContext.current
    val goals = remember { SavingsGoalManager.getGoals(context) }
    var selectedGoalIndex by remember { mutableStateOf(0) }
    val activeGoal = if (goals.isNotEmpty()) goals[selectedGoalIndex.coerceIn(0, goals.size - 1)] else null

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_savings_goal_progress"),
        border = androidx.compose.foundation.BorderStroke(1.dp, LimeAccent.copy(alpha = 0.35f))
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0x33A3E635)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.TrackChanges,
                            contentDescription = null,
                            tint = LimeAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Savings Goal Tracker",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "${goals.size} Active Financial Targets",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }
                }

                TextButton(
                    onClick = onOpenGoalTracker,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(text = "Manage All", color = LimeAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (activeGoal != null) {
                // Goal Selection Chips
                if (goals.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        goals.forEachIndexed { idx, g ->
                            val isSelected = idx == selectedGoalIndex
                            Surface(
                                onClick = { selectedGoalIndex = idx },
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) EmeraldPrimary else Color(0x1AFFFFFF),
                                border = androidx.compose.foundation.BorderStroke(1.dp, if (isSelected) LimeAccent else Color(0x22FFFFFF))
                            ) {
                                Text(
                                    text = g.name,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    color = if (isSelected) Color(0xFF032219) else TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }

                // Selected Goal Details with Progress Bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x1AFFFFFF))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = activeGoal.category.icon,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = activeGoal.name,
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = "${activeGoal.progressPercent}%",
                            color = if (activeGoal.isCompleted) LimeAccent else EmeraldLight,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    // Progress Bar
                    LinearProgressIndicator(
                        progress = { activeGoal.progressRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (activeGoal.isCompleted) LimeAccent else EmeraldPrimary,
                        trackColor = Color(0x33FFFFFF)
                    )

                    // Numbers Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Saved: ${CurrencyFormatter.formatInr(activeGoal.currentSaved)}",
                            color = SageGreen,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Target: ${CurrencyFormatter.formatInr(activeGoal.targetAmount)}",
                            color = TextSecondary,
                            fontSize = 11.5.sp
                        )
                    }

                    // Monthly Savings Rate & Timeline
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x2210B981))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Rate: ${CurrencyFormatter.formatInr(activeGoal.monthlySavingsRate)}/mo",
                            color = TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "⏱️ ${activeGoal.timeEstimateLabel}",
                            color = LimeAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onOpenGoalTracker,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderEmerald)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = LimeAccent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Open Goal Tracker • Add Targets (Travel, Home...)",
                    color = TextPrimary,
                    fontSize = 12.sp
                )
            }
        }
    }
}

// -------------------------------------------------------------
// CARD 7: GLOBAL CURRENCY TO INR PREVIEW (TRIPS & INVESTING)
// -------------------------------------------------------------
@Composable
fun GlobalCurrencyPreviewCard(
    onOpenCurrencyConverter: () -> Unit
) {
    var selectedCurrency by remember { mutableStateOf(GlobalCurrency.USD) }
    var amountValue by remember { mutableStateOf(1000.0) }

    val convertedInr = amountValue * selectedCurrency.defaultInrRate
    val standardBankFee = convertedInr * 0.035 * 1.18

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_global_currency_preview"),
        border = androidx.compose.foundation.BorderStroke(1.dp, LimeAccent.copy(alpha = 0.35f))
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0x3310B981)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CurrencyExchange,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Currency Converter",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Live FX • Travel Planning • Wealth Tracking",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }
                }

                TextButton(
                    onClick = onOpenCurrencyConverter,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(text = "Open Tool", color = LimeAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Quick Currency Selector Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val previewCurrencies = listOf(
                    GlobalCurrency.USD,
                    GlobalCurrency.EUR,
                    GlobalCurrency.GBP,
                    GlobalCurrency.AED,
                    GlobalCurrency.SGD,
                    GlobalCurrency.THB,
                    GlobalCurrency.JPY
                )
                previewCurrencies.forEach { curr ->
                    val isSelected = curr == selectedCurrency
                    Surface(
                        onClick = { selectedCurrency = curr },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) EmeraldPrimary else Color(0x1AFFFFFF),
                        border = androidx.compose.foundation.BorderStroke(1.dp, if (isSelected) LimeAccent else Color(0x22FFFFFF))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = curr.flagEmoji, fontSize = 13.sp)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${curr.code} • ₹${curr.defaultInrRate}",
                                color = if (isSelected) Color(0xFF032219) else TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }

            // Interactive Conversion Hero Box
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x1AFFFFFF))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${selectedCurrency.symbol}${amountValue.toInt()} ${selectedCurrency.code} =",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )

                    Text(
                        text = CurrencyFormatter.formatInr(convertedInr),
                        color = LimeAccent,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                // Quick preset amounts
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val quickAmounts = listOf(100.0, 500.0, 1000.0, 2500.0, 5000.0)
                    quickAmounts.forEach { amt ->
                        val isSelected = amountValue == amt
                        Surface(
                            onClick = { amountValue = amt },
                            shape = RoundedCornerShape(6.dp),
                            color = if (isSelected) Color(0x33A3E635) else Color(0x14FFFFFF),
                            border = androidx.compose.foundation.BorderStroke(1.dp, if (isSelected) LimeAccent else Color.Transparent),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "${selectedCurrency.symbol}${amt.toInt()}",
                                modifier = Modifier.padding(vertical = 4.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                color = if (isSelected) LimeAccent else TextSecondary,
                                fontSize = 10.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                // Spends / Investing Feature Highlights
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0x2210B981))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "1 ${selectedCurrency.code} = ₹${selectedCurrency.defaultInrRate} INR",
                        color = SageGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Zero-Forex Saves ₹${standardBankFee.toInt()}",
                        color = LimeAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            OutlinedButton(
                onClick = onOpenCurrencyConverter,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderEmerald)
            ) {
                Icon(
                    imageVector = Icons.Default.FlightTakeoff,
                    contentDescription = null,
                    tint = LimeAccent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Trip Budget Planner • US Stocks • Zero-Forex Card",
                    color = TextPrimary,
                    fontSize = 12.sp
                )
            }
        }
    }
}

// -------------------------------------------------------------
// INTERACTIVE CUSTOMIZER DIALOG
// -------------------------------------------------------------
@Composable
fun DashboardCustomizerDialog(
    currentState: FinancialDashboardState,
    onDismiss: () -> Unit,
    onSave: (FinancialDashboardState) -> Unit
) {
    var income by remember { mutableStateOf(currentState.monthlyIncome) }
    var essentials by remember { mutableStateOf(currentState.essentialExpenses) }
    var shopping by remember { mutableStateOf(currentState.shoppingExpenses) }
    var dining by remember { mutableStateOf(currentState.diningOutExpenses) }
    var emi by remember { mutableStateOf(currentState.monthlyEmi) }
    var emergencyFund by remember { mutableStateOf(currentState.emergencyFundSaved) }
    var goalTarget by remember { mutableStateOf(currentState.goalTargetAmount) }
    var goalSaved by remember { mutableStateOf(currentState.goalCurrentSaved) }
    var assets by remember { mutableStateOf(currentState.totalAssets) }
    var liabilities by remember { mutableStateOf(currentState.totalLiabilities) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurfaceElevated,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = "Model Your Financial Metrics",
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Adjust the sliders below to see the entire dashboard recalculate live with your numbers:",
                    color = TextSecondary,
                    fontSize = 12.sp
                )

                // Monthly Income Slider
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Monthly Take-home:", color = TextSecondary, fontSize = 12.sp)
                        Text(
                            text = CurrencyFormatter.formatInr(income),
                            color = LimeAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = income.toFloat(),
                        onValueChange = { income = it.toDouble() },
                        valueRange = 25_000f..500_000f,
                        steps = 19,
                        colors = SliderDefaults.colors(thumbColor = EmeraldPrimary, activeTrackColor = EmeraldPrimary)
                    )
                }

                // Monthly EMI
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Monthly EMIs:", color = TextSecondary, fontSize = 12.sp)
                        Text(
                            text = CurrencyFormatter.formatInr(emi),
                            color = Color(0xFFFBBF24),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = emi.toFloat(),
                        onValueChange = { emi = it.toDouble() },
                        valueRange = 0f..200_000f,
                        steps = 20,
                        colors = SliderDefaults.colors(thumbColor = AmberAccent, activeTrackColor = AmberAccent)
                    )
                }

                // Essential Living Expenses
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Essential Expenses:", color = TextSecondary, fontSize = 12.sp)
                        Text(
                            text = CurrencyFormatter.formatInr(essentials),
                            color = SageGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = essentials.toFloat(),
                        onValueChange = { essentials = it.toDouble() },
                        valueRange = 10_000f..200_000f,
                        steps = 19,
                        colors = SliderDefaults.colors(thumbColor = SageGreen, activeTrackColor = SageGreen)
                    )
                }

                // Emergency Fund Buffer
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Emergency Fund Buffer:", color = TextSecondary, fontSize = 12.sp)
                        Text(
                            text = CurrencyFormatter.formatInr(emergencyFund),
                            color = EmeraldLight,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = emergencyFund.toFloat(),
                        onValueChange = { emergencyFund = it.toDouble() },
                        valueRange = 0f..1_500_000f,
                        steps = 15,
                        colors = SliderDefaults.colors(thumbColor = EmeraldPrimary, activeTrackColor = EmeraldPrimary)
                    )
                }

                // Total Gross Assets
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Total Gross Assets:", color = TextSecondary, fontSize = 12.sp)
                        Text(
                            text = CurrencyFormatter.formatInr(assets),
                            color = EmeraldPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = assets.toFloat(),
                        onValueChange = { assets = it.toDouble() },
                        valueRange = 500_000f..25_000_000f,
                        steps = 24,
                        colors = SliderDefaults.colors(thumbColor = EmeraldPrimary, activeTrackColor = EmeraldPrimary)
                    )
                }

                // Total Debt / Liabilities
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Total Debt / Liabilities:", color = TextSecondary, fontSize = 12.sp)
                        Text(
                            text = CurrencyFormatter.formatInr(liabilities),
                            color = AmberAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = liabilities.toFloat(),
                        onValueChange = { liabilities = it.toDouble() },
                        valueRange = 0f..10_000_000f,
                        steps = 20,
                        colors = SliderDefaults.colors(thumbColor = AmberAccent, activeTrackColor = AmberAccent)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        currentState.copy(
                            monthlyIncome = income,
                            essentialExpenses = essentials,
                            monthlyEmi = emi,
                            emergencyFundSaved = emergencyFund,
                            totalAssets = assets,
                            totalLiabilities = liabilities
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Text(text = "Apply Changes", color = Color(0xFF022C22), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancel", color = TextSecondary)
            }
        }
    )
}

// -------------------------------------------------------------
// CARD 8: EMI PAYMENT REMINDER & CALENDAR PREVIEW
// -------------------------------------------------------------
@Composable
fun EmiReminderPreviewCard(
    onOpenEmiReminder: () -> Unit
) {
    val context = LocalContext.current
    val reminders = remember { EmiReminderManager.getAllReminders(context) }
    val nextDue = remember(reminders) { EmiReminderManager.getNextDueReminder(context) }
    val totalMonthlyLiability = remember(reminders) { EmiReminderManager.getTotalMonthlyOutflow(context) }

    val format = java.text.NumberFormat.getCurrencyInstance(java.util.Locale("en", "IN")).apply {
        maximumFractionDigits = 0
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("emi_reminder_preview_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = Brush.horizontalGradient(
                listOf(Color(0xFF38BDF8).copy(alpha = 0.5f), Color(0xFF818CF8).copy(alpha = 0.5f))
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF38BDF8).copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.EventNote,
                            contentDescription = "EMI Reminders",
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column {
                        Text(
                            text = "EMI Payment Reminders",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "Automated Alerts & Due Date Calendar",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF818CF8).copy(alpha = 0.15f),
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = Brush.horizontalGradient(
                            listOf(Color(0xFF818CF8), Color(0xFF38BDF8))
                        )
                    )
                ) {
                    Text(
                        text = "🔔 Alerts Active",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF818CF8),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Next Due Highlight Box
            if (nextDue != null) {
                val daysUntil = nextDue.getDaysUntilDue()
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    shape = RoundedCornerShape(12.dp),
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = Brush.horizontalGradient(
                            listOf(Color(0xFF38BDF8).copy(alpha = 0.3f), ChipUnselectedBorder)
                        )
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Next Due: ${nextDue.dueDayOfMonth}th of month",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF38BDF8)
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (daysUntil <= 2) Color(0xFFEF4444).copy(alpha = 0.2f) else Color(0xFF3B82F6).copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = if (daysUntil == 0) "Today!" else if (daysUntil == 1) "Tomorrow" else "in $daysUntil days",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (daysUntil <= 2) Color(0xFFF87171) else Color(0xFF60A5FA),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = nextDue.loanName,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "${nextDue.lenderBank} • ${if (nextDue.isAutoDebit) "NACH Auto Debit" else "Manual Payment"}",
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }

                        Text(
                            text = nextDue.formatEmi(),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF38BDF8)
                        )
                    }
                }
            }

            // Summary metrics
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
                    border = androidx.compose.foundation.BorderStroke(1.dp, DividerColor),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Total Monthly EMIs", fontSize = 10.sp, color = TextSecondary)
                        Text(format.format(totalMonthlyLiability), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    }
                }
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
                    border = androidx.compose.foundation.BorderStroke(1.dp, DividerColor),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Active Tracked Loans", fontSize = 10.sp, color = TextSecondary)
                        Text("${reminders.size} Loans Active", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF34D399))
                    }
                }
            }

            // CTA Button
            OutlinedButton(
                onClick = onOpenEmiReminder,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btn_open_emi_calendar_from_dashboard"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF38BDF8)),
                border = ButtonDefaults.outlinedButtonBorder.copy(
                    brush = Brush.horizontalGradient(listOf(Color(0xFF38BDF8), Color(0xFF818CF8)))
                )
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null,
                    tint = Color(0xFF38BDF8),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Open EMI Calendar & Notification Scheduler →",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = TextPrimary
                )
            }
        }
    }
}

// -------------------------------------------------------------
// CARD 9: RETIREMENT PLANNING PREVIEW CARD
// -------------------------------------------------------------
@Composable
fun RetirementPlanningPreviewCard(
    onOpenRetirement: () -> Unit
) {
    var age by remember { mutableStateOf(30) }
    var retireAge by remember { mutableStateOf(60) }
    var monthlySavings by remember { mutableStateOf(25000.0) }
    var inflationRate by remember { mutableStateOf(6.0) }

    val safeRetireAge = if (retireAge <= age) age + 1 else retireAge

    val result = remember(age, safeRetireAge, monthlySavings, inflationRate) {
        FinancialCalculators.calculateRetirement(
            currentAge = age,
            retirementAge = safeRetireAge,
            monthlyExpense = 50000.0,
            inflationRate = inflationRate,
            postRetirementReturnRate = 7.5,
            lifeExpectancy = 85,
            monthlySavings = monthlySavings,
            preRetirementReturnRate = 12.0
        )
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_retirement_planning_preview"),
        border = androidx.compose.foundation.BorderStroke(1.dp, LimeAccent.copy(alpha = 0.35f))
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0x3310B981)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Assessment,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Retirement Planning",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Inflation-Adjusted Target Corpus & Savings Projection",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }
                }

                TextButton(
                    onClick = onOpenRetirement,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("Open Tool", color = LimeAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            // Target Corpus vs Projected Hero Row
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF064E3B).copy(alpha = 0.8f), Color(0xFF0F172A).copy(alpha = 0.9f))
                        )
                    )
                    .border(1.dp, EmeraldPrimary.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Required Retirement Corpus", color = TextSecondary, fontSize = 11.sp)
                            Text(
                                text = CurrencyFormatter.formatInr(result.requiredCorpus),
                                color = EmeraldPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (result.isOnTrack) Color(0x3310B981) else Color(0x33F59E0B))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = if (result.isOnTrack) "On Track" else "${result.readinessPercent.toInt()}% Funded",
                                color = if (result.isOnTrack) EmeraldLight else Color(0xFFFBBF24),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    HorizontalDivider(color = Color(0x22FFFFFF), thickness = 1.dp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Projected Savings Corpus", color = TextSecondary, fontSize = 10.sp)
                            Text(
                                text = CurrencyFormatter.formatInr(result.projectedAccumulatedCorpus),
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (result.isOnTrack) "Surplus" else "Shortfall",
                                color = TextSecondary,
                                fontSize = 10.sp
                            )
                            Text(
                                text = (if (result.isOnTrack) "+" else "-") + CurrencyFormatter.formatInr(kotlin.math.abs(result.corpusGapOrSurplus)),
                                color = if (result.isOnTrack) LimeAccent else Color(0xFFF87171),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Quick Inputs: Sliders for Current Age, Retirement Age, Monthly Savings, Inflation
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Ages Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x14FFFFFF))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Current Age", color = TextSecondary, fontSize = 10.sp)
                                Text("$age yrs", color = LimeAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = age.toFloat(),
                                onValueChange = { age = it.roundToInt() },
                                valueRange = 20f..60f,
                                steps = 39,
                                colors = SliderDefaults.colors(
                                    thumbColor = EmeraldPrimary,
                                    activeTrackColor = EmeraldPrimary,
                                    inactiveTrackColor = Color(0x22FFFFFF)
                                ),
                                modifier = Modifier.height(24.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x14FFFFFF))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Retire Age", color = TextSecondary, fontSize = 10.sp)
                                Text("$safeRetireAge yrs", color = EmeraldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = safeRetireAge.toFloat(),
                                onValueChange = { retireAge = it.roundToInt() },
                                valueRange = (age + 1).toFloat()..75f,
                                steps = (75 - (age + 1)),
                                colors = SliderDefaults.colors(
                                    thumbColor = EmeraldLight,
                                    activeTrackColor = EmeraldLight,
                                    inactiveTrackColor = Color(0x22FFFFFF)
                                ),
                                modifier = Modifier.height(24.dp)
                            )
                        }
                    }
                }

                // Monthly Savings Slider
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x14FFFFFF))
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Monthly Savings", color = TextSecondary, fontSize = 11.sp)
                            Text(
                                CurrencyFormatter.formatInr(monthlySavings) + "/mo",
                                color = EmeraldPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = monthlySavings.toFloat(),
                            onValueChange = { monthlySavings = it.toDouble() },
                            valueRange = 5000f..150000f,
                            steps = 29,
                            colors = SliderDefaults.colors(
                                thumbColor = EmeraldPrimary,
                                activeTrackColor = EmeraldPrimary,
                                inactiveTrackColor = Color(0x22FFFFFF)
                            ),
                            modifier = Modifier.height(24.dp)
                        )
                    }
                }

                // Inflation Slider
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x14FFFFFF))
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Expected Inflation Rate", color = TextSecondary, fontSize = 11.sp)
                            Text(
                                "${String.format("%.1f", inflationRate)}% p.a.",
                                color = Color(0xFFFDA4AF),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = inflationRate.toFloat(),
                            onValueChange = { inflationRate = (it * 10).roundToInt() / 10.0 },
                            valueRange = 4.0f..10.0f,
                            steps = 12,
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFFFDA4AF),
                                activeTrackColor = Color(0xFFF43F5E),
                                inactiveTrackColor = Color(0x22FFFFFF)
                            ),
                            modifier = Modifier.height(24.dp)
                        )
                    }
                }
            }

            // CTA Button
            OutlinedButton(
                onClick = onOpenRetirement,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btn_open_full_retirement_calculator"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = LimeAccent),
                border = ButtonDefaults.outlinedButtonBorder.copy(
                    brush = Brush.horizontalGradient(listOf(EmeraldPrimary, LimeAccent))
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Timeline,
                    contentDescription = null,
                    tint = LimeAccent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "View Full Retirement Roadmap & Asset Allocation →",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = TextPrimary
                )
            }
        }
    }
}

