package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.Canvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.components.ChartSlice
import com.example.ui.components.FinancialResultActionsRow
import com.example.ui.components.GlassCard
import com.example.ui.components.ResultBreakdownItem
import com.example.ui.components.ResultMetricChip
import com.example.ui.components.StandardCalculatorResultCard
import com.example.ui.components.StandardResultData
import com.example.ui.theme.*
import com.example.utils.CurrencyFormatter
import com.example.utils.DebtComparisonResult
import com.example.utils.DebtItem
import com.example.utils.DebtPayoffEngine
import com.example.utils.DebtRepaymentStrategy
import com.example.utils.DebtStrategySimulationResult
import kotlin.math.roundToInt

private enum class PayoffDisplayTab(val title: String) {
    COMPARISON("Comparison"),
    AVALANCHE("Avalanche"),
    SNOWBALL("Snowball")
}

@Composable
fun DebtPayoffCalculatorView(
    modifier: Modifier = Modifier
) {
    var debts by remember { mutableStateOf(DebtPayoffEngine.getDefaultDebts()) }
    var extraMonthlyPayment by remember { mutableStateOf(5000.0) }
    var selectedTab by remember { mutableStateOf(PayoffDisplayTab.COMPARISON) }

    var showAddDebtDialog by remember { mutableStateOf(false) }
    var editingDebt by remember { mutableStateOf<DebtItem?>(null) }

    // Run simulation whenever debts or extra monthly payment changes
    val comparisonResult: DebtComparisonResult = remember(debts, extraMonthlyPayment) {
        DebtPayoffEngine.compareStrategies(debts, extraMonthlyPayment)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("debt_payoff_calculator_view"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Strategy Decision Banner
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            border = null
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0x2210B981)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "⚡", fontSize = 18.sp)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Debt Freedom Strategy Engine",
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "Mathematically optimize vs psychologically conquer your loans",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                HorizontalDivider(color = DividerColor, thickness = 0.5.dp)

                // Recommendation text box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (comparisonResult.interestSavingsWithAvalanche > 5000) Color(0x1810B981) else Color(0x1838BDF8))
                        .padding(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (comparisonResult.interestSavingsWithAvalanche > 5000) Icons.Default.CheckCircle else Icons.Default.Lightbulb,
                            contentDescription = null,
                            tint = if (comparisonResult.interestSavingsWithAvalanche > 5000) EmeraldPrimary else BlueAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = comparisonResult.recommendationSummary,
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }

        // Segmented Tab Selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ChipUnselectedBg)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            PayoffDisplayTab.entries.forEach { tab ->
                val isSelected = selectedTab == tab
                val debtTabScheme = MaterialTheme.colorScheme
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) debtTabScheme.primary else Color.Transparent)
                        .clickable { selectedTab = tab }
                        .padding(vertical = 8.dp)
                        .testTag("tab_debt_${tab.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.title,
                        color = if (isSelected) debtTabScheme.onPrimary else TextSecondary,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Extra Monthly Acceleration Budget
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Extra Monthly Debt Acceleration",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "Surplus funds allocated above minimum payments",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Text(
                        text = CurrencyFormatter.formatInr(extraMonthlyPayment),
                        color = EmeraldPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                }

                Slider(
                    value = extraMonthlyPayment.toFloat(),
                    onValueChange = { extraMonthlyPayment = (it / 500).roundToInt() * 500.0 },
                    valueRange = 0f..50000f,
                    steps = 99,
                    colors = SliderDefaults.colors(
                        thumbColor = EmeraldPrimary,
                        activeTrackColor = EmeraldPrimary,
                        inactiveTrackColor = ChipUnselectedBg
                    ),
                    modifier = Modifier.testTag("slider_extra_debt_payment")
                )

                // Quick preset chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0.0, 2000.0, 5000.0, 10000.0, 20000.0).forEach { amount ->
                        val isSelected = extraMonthlyPayment == amount
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) Color(0x3310B981) else ChipUnselectedBg)
                                .border(
                                    1.dp,
                                    if (isSelected) EmeraldPrimary else Color.Transparent,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { extraMonthlyPayment = amount }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (amount == 0.0) "₹0" else "+₹${(amount / 1000).toInt()}k",
                                color = if (isSelected) EmeraldPrimary else TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }

        // Active Debts List Header & Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Your Debts (${debts.size})",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Text(
                    text = "Total Principal: ${CurrencyFormatter.formatInr(comparisonResult.initialTotalDebt)} • Min Monthly: ${CurrencyFormatter.formatInr(comparisonResult.totalMinimumMonthly)}",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                // Reset Button
                IconButton(
                    onClick = {
                        debts = DebtPayoffEngine.getDefaultDebts()
                        extraMonthlyPayment = 5000.0
                    },
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(ChipUnselectedBg)
                        .testTag("btn_reset_debts")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Reset sample debts",
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                // Add Debt Button
                Button(
                    onClick = {
                        editingDebt = null
                        showAddDebtDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricBlueButton,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("btn_add_debt")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Add Debt",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // Debt Cards
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            debts.forEach { debt ->
                DebtItemCard(
                    debt = debt,
                    onEdit = {
                        editingDebt = debt
                        showAddDebtDialog = true
                    },
                    onDelete = {
                        debts = debts.filter { it.id != debt.id }
                    }
                )
            }
        }

        val shareSummary = """
            ⚡ NexzyMoney Debt Freedom Strategy:
            • Total Outstanding Debt: ${CurrencyFormatter.formatInr(comparisonResult.initialTotalDebt)}
            • Monthly Budget: ${CurrencyFormatter.formatInr(comparisonResult.totalMonthlyBudget)} (Min: ${CurrencyFormatter.formatInr(comparisonResult.totalMinimumMonthly)} + Extra: ${CurrencyFormatter.formatInr(extraMonthlyPayment)})
            
            🏔️ Debt Avalanche:
            - Debt Free in: ${comparisonResult.avalanche.totalMonths} months (${String.format("%.1f", comparisonResult.avalanche.totalYears)} yrs)
            - Total Interest: ${CurrencyFormatter.formatInr(comparisonResult.avalanche.totalInterestPaid)}
            
            ⛄ Debt Snowball:
            - Debt Free in: ${comparisonResult.snowball.totalMonths} months (${String.format("%.1f", comparisonResult.snowball.totalYears)} yrs)
            - Total Interest: ${CurrencyFormatter.formatInr(comparisonResult.snowball.totalInterestPaid)}
            
            💡 Interest Saved by Avalanche: ${CurrencyFormatter.formatInr(comparisonResult.interestSavingsWithAvalanche)}
            ${comparisonResult.recommendationSummary}
        """.trimIndent()

        // Standardized Calculator Result Card
        val debtResultData = StandardResultData(
            calculatorTitle = "Debt Avalanche vs Snowball",
            category = "Loans & Debt",
            badgeTitle = "DEBT FREEDOM ENGINE",
            badgeIcon = Icons.Default.Bolt,
            highlightBadgeText = "${comparisonResult.avalanche.totalMonths} Mos to Free",
            primaryResultLabel = "Interest Saved by Avalanche Method",
            primaryResultValue = CurrencyFormatter.formatInr(comparisonResult.interestSavingsWithAvalanche),
            primaryResultSubValue = "Debt Free in ${comparisonResult.avalanche.totalMonths} months (${String.format("%.1f", comparisonResult.avalanche.totalYears)} yrs)",
            breakdownItems = listOf(
                ResultBreakdownItem("Total Debt Principal", CurrencyFormatter.formatInr(comparisonResult.initialTotalDebt), EmeraldPrimary),
                ResultBreakdownItem("Avalanche Interest", CurrencyFormatter.formatInr(comparisonResult.avalanche.totalInterestPaid), AmberAccent),
                ResultBreakdownItem("Snowball Interest", CurrencyFormatter.formatInr(comparisonResult.snowball.totalInterestPaid), Color(0xFF38BDF8)),
                ResultBreakdownItem("Net Interest Saved", CurrencyFormatter.formatInr(comparisonResult.interestSavingsWithAvalanche), LimeAccent, isPrimaryHighlight = true)
            ),
            chartSlices = listOf(
                ChartSlice("Principal Debt", comparisonResult.initialTotalDebt, EmeraldPrimary),
                ChartSlice("Avalanche Interest", comparisonResult.avalanche.totalInterestPaid, AmberAccent),
                ChartSlice("Snowball Extra Cost", kotlin.math.max(0.0, comparisonResult.snowball.totalInterestPaid - comparisonResult.avalanche.totalInterestPaid), Color(0xFFF43F5E))
            ),
            chartCenterTitle = CurrencyFormatter.formatCompactInr(comparisonResult.initialTotalDebt),
            chartCenterSubtitle = "Total Debt",
            metricChips = listOf(
                ResultMetricChip("Avalanche Tenure", "${comparisonResult.avalanche.totalMonths} Mos", Icons.Default.Timer, EmeraldPrimary),
                ResultMetricChip("Snowball Tenure", "${comparisonResult.snowball.totalMonths} Mos", Icons.Default.Schedule, Color(0xFF38BDF8)),
                ResultMetricChip("Monthly Budget", CurrencyFormatter.formatCompactInr(comparisonResult.totalMonthlyBudget), Icons.Default.Payments, LimeAccent),
                ResultMetricChip("First Debt Win", "Mo ${comparisonResult.firstSnowballWinMonth ?: 1}", Icons.Default.EmojiEvents, AmberAccent)
            ),
            goalStatement = "Eliminate ${CurrencyFormatter.formatInr(comparisonResult.initialTotalDebt)} in debt and save ${CurrencyFormatter.formatInr(comparisonResult.interestSavingsWithAvalanche)} in interest",
            planSummaryText = shareSummary,
            additionalNotes = listOf(
                comparisonResult.recommendationSummary,
                "Avalanche mathematically minimizes total interest by targeting highest APR debts first.",
                "Snowball clears smallest balance debts first for psychological momentum."
            )
        )

        StandardCalculatorResultCard(
            data = debtResultData,
            modifier = Modifier.fillMaxWidth().testTag("debt_standard_result_card")
        )

        // Detailed Tab Comparisons
        when (selectedTab) {
            PayoffDisplayTab.COMPARISON -> {
                SideBySideComparisonCard(comparison = comparisonResult)
            }
            PayoffDisplayTab.AVALANCHE -> {
                StrategyDetailCard(result = comparisonResult.avalanche)
            }
            PayoffDisplayTab.SNOWBALL -> {
                StrategyDetailCard(result = comparisonResult.snowball)
            }
        }
    }

    // Add / Edit Debt Dialog
    if (showAddDebtDialog) {
        DebtInputDialog(
            existingDebt = editingDebt,
            onDismiss = { showAddDebtDialog = false },
            onSave = { savedDebt ->
                debts = if (editingDebt != null) {
                    debts.map { if (it.id == savedDebt.id) savedDebt else it }
                } else {
                    debts + savedDebt
                }
                showAddDebtDialog = false
            }
        )
    }
}

@Composable
private fun DebtItemCard(
    debt: DebtItem,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val interestColor = when {
        debt.interestRate >= 30.0 -> RoseExpense // Credit cards
        debt.interestRate >= 15.0 -> AmberAccent // High interest personal loan
        debt.interestRate >= 10.0 -> BlueAccent // Moderate auto / gold loan
        else -> EmeraldPrimary // Low interest secured / student loan
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = debt.name,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(interestColor.copy(alpha = 0.15f))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "${debt.interestRate}% p.a.",
                            color = interestColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Balance: ${CurrencyFormatter.formatInr(debt.balance)}",
                        color = TextSecondary,
                        fontSize = 11.5.sp
                    )
                    Text(
                        text = "Min EMI: ${CurrencyFormatter.formatInr(debt.minimumPayment)}",
                        color = TextMuted,
                        fontSize = 11.5.sp
                    )
                }
            }

            Row {
                IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit debt",
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete debt",
                        tint = RoseExpense.copy(alpha = 0.8f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SideBySideComparisonCard(
    comparison: DebtComparisonResult
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Head-to-head metric cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Avalanche Card
            GlassCard(
                modifier = Modifier.weight(1f),
                border = BorderStroke(1.dp, GlassBorderEmerald)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "🏔️", fontSize = 14.sp)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Avalanche",
                            color = EmeraldPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                    Text(
                        text = "Highest Rate First",
                        color = TextMuted,
                        fontSize = 10.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${comparison.avalanche.totalMonths} Months",
                        color = TextPrimary,
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp
                    )
                    Text(
                        text = "Interest: ${CurrencyFormatter.formatInr(comparison.avalanche.totalInterestPaid)}",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "Total: ${CurrencyFormatter.formatInr(comparison.avalanche.totalAmountPaid)}",
                        color = TextMuted,
                        fontSize = 10.5.sp
                    )
                }
            }

            // Snowball Card
            GlassCard(
                modifier = Modifier.weight(1f),
                border = BorderStroke(1.dp, GlassBorderSubtle)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "⛄", fontSize = 14.sp)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Snowball",
                            color = CyanAccent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                    Text(
                        text = "Lowest Balance First",
                        color = TextMuted,
                        fontSize = 10.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${comparison.snowball.totalMonths} Months",
                        color = TextPrimary,
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp
                    )
                    Text(
                        text = "Interest: ${CurrencyFormatter.formatInr(comparison.snowball.totalInterestPaid)}",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "Total: ${CurrencyFormatter.formatInr(comparison.snowball.totalAmountPaid)}",
                        color = TextMuted,
                        fontSize = 10.5.sp
                    )
                }
            }
        }

        // Visual Debt Reduction Timeline Chart (Snowball vs Avalanche trajectory)
        DebtReductionTimelineChart(comparison = comparison)

        // Head-to-Head Difference Highlights
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Key Strategic Differences",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Interest Saved with Avalanche", color = TextSecondary, fontSize = 12.sp)
                    Text(
                        text = CurrencyFormatter.formatInr(comparison.interestSavingsWithAvalanche),
                        color = EmeraldPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Tenure Difference", color = TextSecondary, fontSize = 12.sp)
                    Text(
                        text = if (comparison.monthsDifference > 0) "${comparison.monthsDifference} mos faster with Avalanche"
                        else if (comparison.monthsDifference < 0) "${-comparison.monthsDifference} mos faster with Snowball"
                        else "Identical tenure",
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "First Paid-Off Debt Victory", color = TextSecondary, fontSize = 12.sp)
                    Text(
                        text = "Month ${comparison.firstSnowballWinMonth ?: "-"} (Snowball) vs Month ${comparison.firstAvalancheWinMonth ?: "-"} (Avalanche)",
                        color = BlueAccent,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Which method should you choose?
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Which strategy fits you best?",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "• Choose Debt Avalanche if: You are analytical, cost-conscious, and your primary goal is maximizing wealth by avoiding every possible rupee in high credit card/personal loan interest.",
                        color = TextSecondary,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )
                    Text(
                        text = "• Choose Debt Snowball if: You need fast psychological wins, want to simplify your monthly bills from 4 loans to 2 quickly, and value emotional momentum to stick with your plan.",
                        color = TextSecondary,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun StrategyDetailCard(
    result: DebtStrategySimulationResult
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // High Level Metrics
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${result.strategy.iconLabel} ${result.strategy.title}",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Text(
                    text = result.strategy.shortDesc,
                    color = TextSecondary,
                    fontSize = 11.sp
                )

                HorizontalDivider(color = DividerColor, thickness = 0.5.dp)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(text = "Timeline to Freedom", color = TextMuted, fontSize = 11.sp)
                        Text(
                            text = "${result.totalMonths} Months",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "${String.format("%.1f", result.totalYears)} years",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(text = "Total Interest Paid", color = TextMuted, fontSize = 11.sp)
                        Text(
                            text = CurrencyFormatter.formatInr(result.totalInterestPaid),
                            color = RoseExpense,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "Total: ${CurrencyFormatter.formatInr(result.totalAmountPaid)}",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        // Payoff Milestones Timeline
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Debt Payoff Order & Elimination Milestones",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp
                )

                if (result.milestones.isEmpty()) {
                    Text(text = "No debts cleared.", color = TextMuted, fontSize = 12.sp)
                } else {
                    result.milestones.forEachIndexed { index, milestone ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(ChipUnselectedBg)
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${index + 1}",
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 11.sp
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = milestone.debtName,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp
                                    )
                                    Text(
                                        text = "Initial: ${CurrencyFormatter.formatInr(milestone.initialBalance)} @ ${milestone.interestRate}%",
                                        color = TextSecondary,
                                        fontSize = 10.5.sp
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0x3310B981))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "Month ${milestone.payoffMonth}",
                                        color = EmeraldPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                                Text(
                                    text = "Interest: ${CurrencyFormatter.formatInr(milestone.interestPaidOnDebt)}",
                                    color = TextMuted,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DebtInputDialog(
    existingDebt: DebtItem?,
    onDismiss: () -> Unit,
    onSave: (DebtItem) -> Unit
) {
    var name by remember { mutableStateOf(existingDebt?.name ?: "") }
    var balanceText by remember { mutableStateOf(existingDebt?.balance?.roundToInt()?.toString() ?: "") }
    var rateText by remember { mutableStateOf(existingDebt?.interestRate?.toString() ?: "12.0") }
    var minPaymentText by remember { mutableStateOf(existingDebt?.minimumPayment?.roundToInt()?.toString() ?: "") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = DarkSurfaceElevated,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("dialog_debt_input")
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (existingDebt == null) "Add Debt Obligation" else "Edit Debt",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Debt Name / Bank") },
                    placeholder = { Text("e.g. HDFC Credit Card, Car Loan") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = ChipUnselectedBorder
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("input_debt_name")
                )

                OutlinedTextField(
                    value = balanceText,
                    onValueChange = { balanceText = it.filter { char -> char.isDigit() } },
                    label = { Text("Remaining Principal Balance (₹)") },
                    placeholder = { Text("e.g. 85000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = ChipUnselectedBorder
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("input_debt_balance")
                )

                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it.filter { char -> char.isDigit() || char == '.' } },
                    label = { Text("Annual Interest Rate (% p.a.)") },
                    placeholder = { Text("e.g. 42 for credit card, 12 for personal loan") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = ChipUnselectedBorder
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("input_debt_rate")
                )

                OutlinedTextField(
                    value = minPaymentText,
                    onValueChange = { minPaymentText = it.filter { char -> char.isDigit() } },
                    label = { Text("Minimum Monthly Payment (₹)") },
                    placeholder = { Text("e.g. 4500") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = ChipUnselectedBorder
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("input_debt_min_payment")
                )

                errorMessage?.let { msg ->
                    Text(text = msg, color = RoseExpense, fontSize = 11.5.sp)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(text = "Cancel", color = TextSecondary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val bal = balanceText.toDoubleOrNull()
                            val rate = rateText.toDoubleOrNull()
                            val minPay = minPaymentText.toDoubleOrNull()

                            if (name.isBlank()) {
                                errorMessage = "Please enter a debt name."
                            } else if (bal == null || bal <= 0) {
                                errorMessage = "Please enter a valid balance > 0."
                            } else if (rate == null || rate < 0) {
                                errorMessage = "Please enter a valid interest rate >= 0."
                            } else if (minPay == null || minPay <= 0) {
                                errorMessage = "Please enter a valid minimum monthly payment > 0."
                            } else {
                                onSave(
                                    DebtItem(
                                        id = existingDebt?.id ?: java.util.UUID.randomUUID().toString(),
                                        name = name.trim(),
                                        balance = bal,
                                        interestRate = rate,
                                        minimumPayment = minPay
                                    )
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricBlueButton,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.testTag("btn_save_debt")
                    ) {
                        Text(text = "Save Debt", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun DebtReductionTimelineChart(
    comparison: DebtComparisonResult,
    modifier: Modifier = Modifier
) {
    val avalancheSchedule = comparison.avalanche.monthlySchedule
    val snowballSchedule = comparison.snowball.monthlySchedule

    val initialDebt = comparison.initialTotalDebt
    val maxMonths = kotlin.math.max(comparison.avalanche.totalMonths, comparison.snowball.totalMonths).coerceAtLeast(1)

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        border = BorderStroke(1.dp, GlassBorderEmerald)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Debt Balance Reduction Timeline",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp
                    )
                    Text(
                        text = "Visual comparison of outstanding balance trajectory over time",
                        color = TextSecondary,
                        fontSize = 10.5.sp
                    )
                }
            }

            // Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(EmeraldPrimary)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Avalanche (${comparison.avalanche.totalMonths} mos)",
                        color = EmeraldPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(CyanAccent)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Snowball (${comparison.snowball.totalMonths} mos)",
                        color = CyanAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            val chartGridColor = MaterialTheme.colorScheme.outlineVariant
            // Canvas Chart
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x20000000))
                    .padding(horizontal = 8.dp, vertical = 12.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // Grid lines (horizontal)
                    val gridLevels = 3
                    for (i in 0..gridLevels) {
                        val y = (h * i) / gridLevels
                        drawLine(
                            color = chartGridColor,
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1f
                        )
                    }

                    if (initialDebt <= 0 || maxMonths <= 0) return@Canvas

                    fun toOffset(month: Int, balance: Double): Offset {
                        val x = (month.toFloat() / maxMonths.toFloat()) * w
                        val fractionRemaining = (balance / initialDebt).coerceIn(0.0, 1.0).toFloat()
                        val y = (1f - fractionRemaining) * h
                        return Offset(x, y)
                    }

                    // Build Avalanche Path
                    val avaPath = Path()
                    avaPath.moveTo(0f, 0f)
                    var lastAvaOffset = Offset(0f, 0f)
                    avalancheSchedule.forEach { snap ->
                        val pt = toOffset(snap.month, snap.totalRemainingBalance)
                        avaPath.lineTo(pt.x, pt.y)
                        lastAvaOffset = pt
                    }
                    if (avalancheSchedule.isEmpty() || avalancheSchedule.last().totalRemainingBalance > 0) {
                        val pt = toOffset(comparison.avalanche.totalMonths, 0.0)
                        avaPath.lineTo(pt.x, pt.y)
                        lastAvaOffset = pt
                    }

                    // Build Snowball Path
                    val snowPath = Path()
                    snowPath.moveTo(0f, 0f)
                    var lastSnowOffset = Offset(0f, 0f)
                    snowballSchedule.forEach { snap ->
                        val pt = toOffset(snap.month, snap.totalRemainingBalance)
                        snowPath.lineTo(pt.x, pt.y)
                        lastSnowOffset = pt
                    }
                    if (snowballSchedule.isEmpty() || snowballSchedule.last().totalRemainingBalance > 0) {
                        val pt = toOffset(comparison.snowball.totalMonths, 0.0)
                        snowPath.lineTo(pt.x, pt.y)
                        lastSnowOffset = pt
                    }

                    // Draw shaded area under Avalanche curve
                    val avaArea = Path().apply {
                        addPath(avaPath)
                        lineTo(lastAvaOffset.x, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(
                        path = avaArea,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                EmeraldPrimary.copy(alpha = 0.20f),
                                Color.Transparent
                            )
                        )
                    )

                    // Draw lines
                    drawPath(
                        path = avaPath,
                        color = EmeraldPrimary,
                        style = Stroke(width = 4f)
                    )
                    drawPath(
                        path = snowPath,
                        color = CyanAccent,
                        style = Stroke(width = 3f)
                    )

                    // Terminal payoff markers
                    drawCircle(color = EmeraldPrimary, radius = 6f, center = lastAvaOffset)
                    drawCircle(color = CyanAccent, radius = 6f, center = lastSnowOffset)
                }
            }

            // Timeline markers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "Start (${CurrencyFormatter.formatCompactInr(initialDebt)})", color = TextMuted, fontSize = 10.sp)
                Text(text = "Month ${maxMonths / 2}", color = TextMuted, fontSize = 10.sp)
                Text(text = "Debt-Free (₹0)", color = EmeraldPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
