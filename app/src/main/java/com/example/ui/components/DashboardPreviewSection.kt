package com.example.ui.components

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CalculatorType
import com.example.model.FinancialDashboardState
import com.example.ui.theme.*
import com.example.utils.CurrencyFormatter
import com.example.utils.FinancialCalculators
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

        // Card 1: Income Overview
        IncomeOverviewCard(dashboardState = dashboardState)

        // Card 2: Cash Flow (Income, Expenses, Monthly Surplus, Savings Rate)
        CashFlowCard(
            dashboardState = dashboardState,
            onOpenBudgetCalculator = { onOpenCalculator(CalculatorType.SALARY_HIKE) }
        )

        // Card 3: Monthly Spending (Essentials, Shopping, Dining, Progress Bars)
        MonthlySpendingCard(dashboardState = dashboardState)

        // Card 4: Investment Portfolio Allocation (Equity, Debt, Gold/Cash + Donut Chart)
        InvestmentPortfolioCard(
            dashboardState = dashboardState,
            onOpenSip = { onOpenCalculator(CalculatorType.SIP) }
        )

        // Card 5: Financial Health Score (Transparent, user-entered inputs)
        FinancialHealthScoreCard(
            dashboardState = dashboardState,
            onOpenFullHealthAudit = { onOpenCalculator(CalculatorType.HEALTH_SCORE) }
        )

        // Card 6: Savings Goal Progress (Dream Home Down-payment, Donut & Target)
        SavingsGoalProgressCard(
            dashboardState = dashboardState,
            onOpenGoalCalculator = { onOpenCalculator(CalculatorType.ONE_CRORE_GOAL) }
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
// CARD 4: INVESTMENT PORTFOLIO
// -------------------------------------------------------------
@Composable
fun InvestmentPortfolioCard(
    dashboardState: FinancialDashboardState,
    onOpenSip: () -> Unit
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

                TextButton(
                    onClick = onOpenSip,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(text = "Calculate SIP", color = EmeraldLight, fontSize = 12.sp)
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
// CARD 6: SAVINGS GOAL PROGRESS
// -------------------------------------------------------------
@Composable
fun SavingsGoalProgressCard(
    dashboardState: FinancialDashboardState,
    onOpenGoalCalculator: () -> Unit
) {
    val progress = dashboardState.goalProgressRatio
    val percentInt = (progress * 100).roundToInt()

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_savings_goal_progress")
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
                            .background(Color(0x33A3E635)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = LimeAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Savings Goal Progress",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = dashboardState.goalName,
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }
                }

                Text(
                    text = "$percentInt%",
                    color = LimeAccent,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Donut for goal
                val slices = listOf(
                    ChartSlice("Saved", dashboardState.goalCurrentSaved, LimeAccent),
                    ChartSlice("Remaining", (dashboardState.goalTargetAmount - dashboardState.goalCurrentSaved).coerceAtLeast(0.0), Color(0x33FFFFFF))
                )

                DonutChart(
                    slices = slices,
                    modifier = Modifier.size(90.dp),
                    strokeWidth = 14.dp,
                    centerTitle = "$percentInt%"
                )

                Spacer(modifier = Modifier.width(16.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Accumulated", color = TextSecondary, fontSize = 11.sp)
                        Text(
                            text = CurrencyFormatter.formatInr(dashboardState.goalCurrentSaved),
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Target Corpus", color = TextSecondary, fontSize = 11.sp)
                        Text(
                            text = CurrencyFormatter.formatInr(dashboardState.goalTargetAmount),
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }

                    val remaining = dashboardState.goalTargetAmount - dashboardState.goalCurrentSaved
                    if (remaining > 0) {
                        Text(
                            text = "Remaining: ${CurrencyFormatter.formatInr(remaining)}",
                            color = SageGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onOpenGoalCalculator,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderEmerald)
            ) {
                Icon(
                    imageVector = Icons.Default.Timeline,
                    contentDescription = null,
                    tint = LimeAccent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Simulate ₹1 Crore / Custom Milestone SIP",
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
                            emergencyFundSaved = emergencyFund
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
