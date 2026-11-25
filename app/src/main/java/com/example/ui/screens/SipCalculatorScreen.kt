package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AffiliateRepository
import com.example.ui.components.AffiliateContextualCard
import com.example.ui.components.ChartSlice
import com.example.ui.components.DonutChart
import com.example.ui.components.DownloadReportDialog
import com.example.ui.components.FinancialResultActionsRow
import com.example.ui.components.GlassCard
import com.example.ui.components.HowItIsCalculatedCard
import com.example.ui.components.SavingsGrowthVisualization
import com.example.ui.theme.*
import com.example.utils.CurrencyFormatter
import com.example.utils.FinancialCalculators
import com.example.utils.PdfReportData
import com.example.domain.calculator.UnifiedCompoundingEngine
import com.example.utils.PdfReportItem
import kotlin.math.roundToInt

@Composable
fun SipCalculatorScreen(
    initialMode: String = "REGULAR",
    initialTargetCorpus: Double = 10_000_000.0,
    onConsultAi: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedMode by remember { mutableStateOf(initialMode) } // "REGULAR", "STEP_UP", "GOAL"
    var monthlyInvestmentText by remember { mutableStateOf("10000") }
    var expectedReturnRateText by remember { mutableStateOf("12.0") }
    var timePeriodYearsText by remember { mutableStateOf("10") }
    var stepUpRateText by remember { mutableStateOf("10.0") }
    var targetGoalText by remember { mutableStateOf(initialTargetCorpus.toLong().toString()) }
    var isStartOfMonth by remember { mutableStateOf(true) } // Investment timing convention: Start of month vs End of month
    var showDownloadDialog by remember { mutableStateOf(false) }

    val monthlyInvestment = monthlyInvestmentText.toDoubleOrNull() ?: 10000.0
    val expectedReturnRate = expectedReturnRateText.toDoubleOrNull() ?: 12.0
    val timePeriodYears = (timePeriodYearsText.toIntOrNull() ?: 10).coerceIn(1, 40)
    val stepUpRate = stepUpRateText.toDoubleOrNull() ?: 10.0
    val targetGoal = targetGoalText.toDoubleOrNull() ?: 10_000_000.0

    // Calculations based on mode
    val regularResult = remember(monthlyInvestment, expectedReturnRate, timePeriodYears, isStartOfMonth) {
        UnifiedCompoundingEngine.calculateRegularSip(
            monthlyInvestment = monthlyInvestment,
            annualReturnRate = expectedReturnRate,
            tenureYears = timePeriodYears,
            isStartOfMonth = isStartOfMonth
        )
    }

    val stepUpResult = remember(monthlyInvestment, stepUpRate, expectedReturnRate, timePeriodYears, isStartOfMonth) {
        UnifiedCompoundingEngine.calculateStepUpSip(
            initialMonthlyInvestment = monthlyInvestment,
            annualStepUpPercent = stepUpRate,
            expectedReturnRate = expectedReturnRate,
            tenureYears = timePeriodYears,
            isStartOfMonth = isStartOfMonth
        )
    }

    val goalResult = remember(targetGoal, timePeriodYears, expectedReturnRate, stepUpRate, isStartOfMonth) {
        UnifiedCompoundingEngine.calculateGoalSip(
            targetCorpus = targetGoal,
            targetYears = timePeriodYears,
            expectedReturnRate = expectedReturnRate,
            annualStepUpPercent = stepUpRate,
            isStartOfMonth = isStartOfMonth
        )
    }

    // Active displayed metrics
    val displayPrimaryValue = when (selectedMode) {
        "GOAL" -> CurrencyFormatter.formatInr(goalResult.requiredMonthlySip) + "/mo"
        "STEP_UP" -> CurrencyFormatter.formatInr(stepUpResult.maturityValue)
        else -> CurrencyFormatter.formatInr(regularResult.totalValue)
    }

    val displayPrimaryLabel = when (selectedMode) {
        "GOAL" -> "Required Monthly SIP"
        "STEP_UP" -> "Estimated Step-Up Corpus"
        else -> "Estimated Total Maturity Corpus"
    }

    val displayTotalInvested = when (selectedMode) {
        "GOAL" -> goalResult.totalInvested
        "STEP_UP" -> stepUpResult.totalInvested
        else -> regularResult.investedAmount
    }

    val displayEstReturns = when (selectedMode) {
        "GOAL" -> goalResult.wealthGained
        "STEP_UP" -> stepUpResult.estReturns
        else -> regularResult.estReturns
    }

    val displayFinalValue = when (selectedMode) {
        "GOAL" -> goalResult.targetCorpus
        "STEP_UP" -> stepUpResult.maturityValue
        else -> regularResult.totalValue
    }

    val wealthMultiplier = if (displayTotalInvested > 0) {
        String.format(java.util.Locale.US, "%.1f", displayFinalValue / displayTotalInvested)
    } else "1.0"

    val growthSchedule = remember(monthlyInvestment, expectedReturnRate, timePeriodYears) {
        UnifiedCompoundingEngine.generateSipGrowthSchedule(
            monthlyInvestment = if (selectedMode == "GOAL") goalResult.requiredMonthlySip else monthlyInvestment,
            annualReturnRate = expectedReturnRate,
            tenureYears = timePeriodYears
        )
    }

    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Screen Title & Badge
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(colorScheme.primaryContainer)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "WEALTH ACCUMULATOR",
                            color = colorScheme.onPrimaryContainer,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Mutual Funds & Equities",
                        color = colorScheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SIP Calculator",
                        color = colorScheme.onBackground,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Black
                    )

                    FilledTonalButton(
                        onClick = { showDownloadDialog = true },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = colorScheme.primaryContainer,
                            contentColor = colorScheme.onPrimaryContainer
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .testTag("sip_download_report_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Download Report",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Text(
                    text = "Estimate wealth compounding across regular SIP, annual step-up growth, and target milestone goals.",
                    color = colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Mode Selector Chips [Regular, Step-Up, Goal]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colorScheme.surface)
                        .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("REGULAR" to "Regular SIP", "STEP_UP" to "Step-Up SIP", "GOAL" to "Goal Planner").forEach { (mode, label) ->
                        val isSelected = selectedMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) colorScheme.primary else Color.Transparent)
                                .clickable { selectedMode = mode }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (isSelected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }

                // Investment Timing Toggle: Start vs End of Month
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Investment Timing",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = if (isStartOfMonth) "Start of month (Annuity Due: +1 mo compounding)" else "End of month (Ordinary Annuity)",
                            fontSize = 10.5.sp,
                            color = colorScheme.primary
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(colorScheme.surface)
                            .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                            .padding(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isStartOfMonth) colorScheme.primary else Color.Transparent)
                                .clickable { isStartOfMonth = true }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "Start of Month",
                                fontSize = 11.sp,
                                fontWeight = if (isStartOfMonth) FontWeight.Bold else FontWeight.Normal,
                                color = if (isStartOfMonth) colorScheme.onPrimary else colorScheme.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (!isStartOfMonth) colorScheme.primary else Color.Transparent)
                                .clickable { isStartOfMonth = false }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "End of Month",
                                fontSize = 11.sp,
                                fontWeight = if (!isStartOfMonth) FontWeight.Bold else FontWeight.Normal,
                                color = if (!isStartOfMonth) colorScheme.onPrimary else colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // ==============================================================
        // PROJECTED WEALTH CARD WITH MIDNIGHT NAVY & ELECTRIC BLUE ACCENT
        // ==============================================================
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("projected_wealth_card"),
                cornerRadius = 22.dp,
                borderBrush = Brush.linearGradient(
                    colors = listOf(
                        colorScheme.primary.copy(alpha = 0.7f),
                        colorScheme.outlineVariant
                    )
                ),
                borderWidth = 1.5.dp,
                backgroundColor = colorScheme.surface
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header Pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(Brush.horizontalGradient(listOf(RoyalBlue, ElectricBlueButton)))
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.TrendingUp,
                                contentDescription = null,
                                tint = LimeAccentBrand,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "PROJECTED WEALTH",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp
                            )
                        }

                        // Multiplier Pill
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isDark) LimeAccentBrand.copy(alpha = 0.16f) else colorScheme.secondaryContainer)
                                .border(
                                    1.dp,
                                    if (isDark) LimeAccentBrand.copy(alpha = 0.45f) else colorScheme.outlineVariant,
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${wealthMultiplier}x Growth",
                                color = TextLimeHighlight,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Large Total Wealth Display
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = displayPrimaryLabel,
                            color = colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                        Text(
                            text = displayPrimaryValue,
                            style = FinancialFigureStyle.copy(
                                fontSize = 31.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-0.5).sp
                            ),
                            color = colorScheme.onSurface
                        )
                    }

                    HorizontalDivider(color = colorScheme.outlineVariant, thickness = 1.dp)

                    // Chart & Metrics Breakdown
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val slices = listOf(
                            ChartSlice("Invested", displayTotalInvested, Color(0xFF64748B)),
                            ChartSlice("Returns", displayEstReturns, colorScheme.primary)
                        )

                        DonutChart(
                            slices = slices,
                            modifier = Modifier.size(110.dp),
                            strokeWidth = 16.dp,
                            centerTitle = CurrencyFormatter.formatCompactInr(displayFinalValue)
                        )

                        Spacer(modifier = Modifier.width(18.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF64748B))
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = "Total Invested", color = colorScheme.onSurfaceVariant, fontSize = 11.sp)
                                }
                                Text(
                                    text = CurrencyFormatter.formatInr(displayTotalInvested),
                                    style = FinancialFigureStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                                    color = colorScheme.onSurface
                                )
                            }

                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(colorScheme.primary)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Wealth Gain (Returns)",
                                        color = colorScheme.primary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(
                                    text = "+${CurrencyFormatter.formatInr(displayEstReturns)}",
                                    style = FinancialFigureStyle.copy(fontSize = 17.sp, fontWeight = FontWeight.ExtraBold),
                                    color = TextLimeHighlight
                                )
                            }
                        }
                    }

                    // Financial Result Actions Row
                    FinancialResultActionsRow(
                        calculatorTitle = "SIP Wealth Planner",
                        category = "Investing & Wealth",
                        goalStatement = "My goal: Accumulate ${CurrencyFormatter.formatInr(displayFinalValue)} in $timePeriodYears years.",
                        metrics = listOf(
                            (if (selectedMode == "GOAL") "Required SIP" else "Monthly SIP") to (if (selectedMode == "GOAL") CurrencyFormatter.formatInr(goalResult.requiredMonthlySip) else CurrencyFormatter.formatInr(monthlyInvestment)),
                            "Total Invested" to CurrencyFormatter.formatInr(displayTotalInvested),
                            "Est. Wealth Gain" to CurrencyFormatter.formatInr(displayEstReturns),
                            "Maturity Corpus" to CurrencyFormatter.formatInr(displayFinalValue)
                        ),
                        planSummaryText = "Mode: $selectedMode, Tenure: $timePeriodYears years, Return: ${expectedReturnRate}%, Invested: ${CurrencyFormatter.formatInr(displayTotalInvested)}, Wealth Gain: ${CurrencyFormatter.formatInr(displayEstReturns)}, Total Corpus: ${CurrencyFormatter.formatInr(displayFinalValue)}."
                    )
                }
            }
        }

        // ==============================================================
        // INPUT CONTROLS SECTION
        // ==============================================================
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sip_inputs_card")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    Text(
                        text = "Customize Your SIP Parameters",
                        color = colorScheme.onSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )

                    if (selectedMode == "GOAL") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Target Wealth Goal",
                                    color = colorScheme.onSurfaceVariant,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = CurrencyFormatter.formatInr(targetGoal),
                                    style = FinancialFigureStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                                    color = colorScheme.primary
                                )
                            }

                            OutlinedTextField(
                                value = targetGoalText,
                                onValueChange = { input ->
                                    if (input.all { it.isDigit() }) {
                                        targetGoalText = input
                                    }
                                },
                                prefix = { Text("₹ ", color = colorScheme.primary, fontWeight = FontWeight.Bold) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = colorScheme.primary,
                                    unfocusedBorderColor = colorScheme.outlineVariant,
                                    focusedContainerColor = colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    unfocusedContainerColor = colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    focusedTextColor = colorScheme.onSurface,
                                    unfocusedTextColor = colorScheme.onSurface
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sip_goal_input_amount")
                            )

                            // Quick Milestone Chips
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    5_000_000L to "₹50 Lakh",
                                    10_000_000L to "₹1 Crore",
                                    25_000_000L to "₹2.5 Crore",
                                    50_000_000L to "₹5 Crore",
                                    100_000_000L to "₹10 Crore"
                                ).forEach { (preset, label) ->
                                    val isSelected = targetGoal.toLong() == preset
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (isSelected) colorScheme.primary else colorScheme.surfaceVariant)
                                            .clickable { targetGoalText = preset.toString() }
                                            .padding(horizontal = 11.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (isSelected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // 1. Monthly Investment Amount Field (for Regular & Step-Up)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (selectedMode == "STEP_UP") "Initial Monthly Investment" else "Monthly Investment Amount",
                                    color = colorScheme.onSurfaceVariant,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = CurrencyFormatter.formatInr(monthlyInvestment),
                                    style = FinancialFigureStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                                    color = colorScheme.primary
                                )
                            }

                            OutlinedTextField(
                                value = monthlyInvestmentText,
                                onValueChange = { input ->
                                    if (input.all { it.isDigit() }) {
                                        monthlyInvestmentText = input
                                    }
                                },
                                prefix = { Text("₹ ", color = colorScheme.primary, fontWeight = FontWeight.Bold) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = colorScheme.primary,
                                    unfocusedBorderColor = colorScheme.outlineVariant,
                                    focusedContainerColor = colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    unfocusedContainerColor = colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    focusedTextColor = colorScheme.onSurface,
                                    unfocusedTextColor = colorScheme.onSurface
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sip_input_amount")
                            )

                            Slider(
                                value = monthlyInvestment.toFloat().coerceIn(500f, 150_000f),
                                onValueChange = { monthlyInvestmentText = it.roundToInt().toString() },
                                valueRange = 500f..150_000f,
                                steps = 149,
                                colors = SliderDefaults.colors(
                                    thumbColor = colorScheme.primary,
                                    activeTrackColor = colorScheme.primary,
                                    inactiveTrackColor = colorScheme.outlineVariant
                                )
                            )

                            // Quick Preset Chips for Monthly Amount
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(2500, 5000, 10000, 25000, 50000).forEach { preset ->
                                    val isSelected = monthlyInvestment.roundToInt() == preset
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (isSelected) colorScheme.primary else colorScheme.surfaceVariant)
                                            .clickable { monthlyInvestmentText = preset.toString() }
                                            .padding(horizontal = 11.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = CurrencyFormatter.formatCompactInr(preset.toDouble()),
                                            color = if (isSelected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (selectedMode == "STEP_UP") {
                        HorizontalDivider(color = colorScheme.outlineVariant, thickness = 1.dp)

                        // Annual Step-Up %
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Annual Step-Up Increment (% p.a.)",
                                    color = colorScheme.onSurfaceVariant,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = "${stepUpRate.roundToInt()}%",
                                    style = FinancialFigureStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                                    color = TextLimeHighlight
                                )
                            }

                            Slider(
                                value = stepUpRate.toFloat().coerceIn(1f, 30f),
                                onValueChange = { stepUpRateText = it.roundToInt().toString() },
                                valueRange = 1f..30f,
                                steps = 29,
                                colors = SliderDefaults.colors(
                                    thumbColor = colorScheme.primary,
                                    activeTrackColor = colorScheme.primary,
                                    inactiveTrackColor = colorScheme.outlineVariant
                                )
                            )
                        }
                    }

                    HorizontalDivider(color = colorScheme.outlineVariant, thickness = 1.dp)

                    // 2. Expected Annual Return Rate Field
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Expected Annual Return Rate (p.a.)",
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "${expectedReturnRate}%",
                                style = FinancialFigureStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                                color = TextLimeHighlight
                            )
                        }

                        OutlinedTextField(
                            value = expectedReturnRateText,
                            onValueChange = { input ->
                                if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d*$"))) {
                                    expectedReturnRateText = input
                                }
                            },
                            suffix = { Text("% p.a.", color = colorScheme.primary, fontWeight = FontWeight.Bold) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colorScheme.primary,
                                unfocusedBorderColor = colorScheme.outlineVariant,
                                focusedContainerColor = colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                unfocusedContainerColor = colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                focusedTextColor = colorScheme.onSurface,
                                unfocusedTextColor = colorScheme.onSurface
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sip_input_return_rate")
                        )

                        Slider(
                            value = expectedReturnRate.toFloat().coerceIn(5f, 30f),
                            onValueChange = { expectedReturnRateText = String.format(java.util.Locale.US, "%.1f", it) },
                            valueRange = 5f..30f,
                            steps = 50,
                            colors = SliderDefaults.colors(
                                thumbColor = colorScheme.primary,
                                activeTrackColor = colorScheme.primary,
                                inactiveTrackColor = colorScheme.outlineVariant
                            )
                        )

                        // Benchmarks
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                8.0 to "Debt / Hybrid (8%)",
                                12.0 to "Large Cap Index (12%)",
                                15.0 to "Flexi / Mid Cap (15%)",
                                18.0 to "Small Cap Aggressive (18%)"
                            ).forEach { (rate, label) ->
                                val isSelected = expectedReturnRate == rate
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (isSelected) colorScheme.primary else colorScheme.surfaceVariant)
                                        .clickable { expectedReturnRateText = rate.toString() }
                                        .padding(horizontal = 11.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = label,
                                        color = if (isSelected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = colorScheme.outlineVariant, thickness = 1.dp)

                    // 3. Time Period Field
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Investment Time Horizon",
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "$timePeriodYears Years",
                                style = FinancialFigureStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                                color = colorScheme.primary
                            )
                        }

                        OutlinedTextField(
                            value = timePeriodYearsText,
                            onValueChange = { input ->
                                if (input.all { it.isDigit() }) {
                                    timePeriodYearsText = input
                                }
                            },
                            suffix = { Text("Years", color = colorScheme.onSurfaceVariant) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colorScheme.primary,
                                unfocusedBorderColor = colorScheme.outlineVariant,
                                focusedContainerColor = colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                unfocusedContainerColor = colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                focusedTextColor = colorScheme.onSurface,
                                unfocusedTextColor = colorScheme.onSurface
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sip_input_tenure")
                        )

                        Slider(
                            value = timePeriodYears.toFloat().coerceIn(1f, 40f),
                            onValueChange = { timePeriodYearsText = it.roundToInt().toString() },
                            valueRange = 1f..40f,
                            steps = 39,
                            colors = SliderDefaults.colors(
                                thumbColor = colorScheme.primary,
                                activeTrackColor = colorScheme.primary,
                                inactiveTrackColor = colorScheme.outlineVariant
                            )
                        )

                        // Quick Tenure Chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(3, 5, 10, 15, 20, 25, 30).forEach { yr ->
                                val isSelected = timePeriodYears == yr
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (isSelected) colorScheme.primary else colorScheme.surfaceVariant)
                                        .clickable { timePeriodYearsText = yr.toString() }
                                        .padding(horizontal = 11.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "$yr Yrs",
                                        color = if (isSelected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ==============================================================
        // RECHARTS-STYLE SAVINGS GROWTH TIMELINE (LINE & BAR VISUALIZATION)
        // ==============================================================
        item {
            SavingsGrowthVisualization(
                points = growthSchedule,
                title = "Wealth Accumulation Timeline",
                subtitle = "Recharts-style interactive growth curve & compounding milestones"
            )
        }

        // ==============================================================
        // MILESTONE PROGRESSION TABLE
        // ==============================================================
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Year-by-Year Growth Checkpoints",
                        color = SageGreen,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )

                    val checkpoints = listOf(1, 3, 5, 10, 15, 20, 25, 30).filter { it <= timePeriodYears }
                    val finalCheckpoints = if (checkpoints.contains(timePeriodYears)) checkpoints else (checkpoints + timePeriodYears).sorted()

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "Horizon", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(text = "Amount Invested", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(text = "Projected Corpus", color = LimeAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 1.dp)

                        finalCheckpoints.forEach { year ->
                            val checkpointSip = FinancialCalculators.calculateSip(monthlyInvestment, expectedReturnRate, year)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = "$year Year${if (year > 1) "s" else ""}", color = TextSecondary, fontSize = 12.sp)
                                Text(text = CurrencyFormatter.formatCompactInr(checkpointSip.investedAmount), color = TextSecondary, fontSize = 12.sp)
                                Text(
                                    text = CurrencyFormatter.formatCompactInr(checkpointSip.totalValue),
                                    color = if (year == timePeriodYears) EmeraldPrimary else TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = if (year == timePeriodYears) FontWeight.ExtraBold else FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // How This Is Calculated Card
        item {
            HowItIsCalculatedCard(
                formulaTitle = "SIP Wealth Compounding Formulas",
                formulaExpression = if (isStartOfMonth)
                    "Start of Month (Annuity Due): FV = P × [((1 + r)^n - 1) / r] × (1 + r)\nGoal SIP: Required SIP = Target / { [((1 + r)^n - 1) / r] × (1 + r) }"
                else
                    "End of Month (Ordinary Annuity): FV = P × [((1 + r)^n - 1) / r]\nGoal SIP: Required SIP = Target / [((1 + r)^n - 1) / r]",
                workedExampleTitle = "Convention & Worked Example (₹10k/mo, 12% p.a., 10 Yrs)",
                workedExampleDetails = listOf(
                    "Monthly Return Rate (r) = 12% / 12 = 1.0% (0.01)",
                    "Number of Installments (n) = 10 Years × 12 = 120 Months",
                    "Total Principal Invested = ₹10,000 × 120 = ₹12,00,000",
                    if (isStartOfMonth)
                        "Active Convention: Start-of-Month (Annuity Due) gives ₹23,23,391 maturity (each installment compounds for 1 full extra month)."
                    else
                        "Active Convention: End-of-Month (Ordinary Annuity) gives ₹23,00,387 maturity.",
                    "Goal Planning: Target ₹1 Crore in 15 yrs needs ${if (isStartOfMonth) "₹19,819/mo (Start of Month)" else "₹20,017/mo (End of Month)"}."
                )
            )
        }

        // Contextual Affiliate Card
        item {
            AffiliateContextualCard(
                offer = AffiliateRepository.featuredOffers[0],
                customTitle = "🚀 Start Your SIP with 0% Commission Direct Mutual Funds"
            )
        }
    }

    if (showDownloadDialog) {
        DownloadReportDialog(
            calculatorTitle = "SIP Wealth Accumulation Plan",
            category = "Investment & Wealth",
            onDismiss = { showDownloadDialog = false },
            buildReportData = { email, mobile ->
                PdfReportData(
                    calculatorTitle = "Systematic Investment Plan (SIP)",
                    category = "Mutual Funds & Equities",
                    userEmail = email,
                    userMobile = mobile,
                    summaryMetrics = listOf(
                        PdfReportItem("Monthly Investment", CurrencyFormatter.formatInr(monthlyInvestment)),
                        PdfReportItem("Expected Return (p.a.)", "${expectedReturnRate.roundToInt()}%"),
                        PdfReportItem("Time Horizon", "$timePeriodYears Years"),
                        PdfReportItem("Total Invested", CurrencyFormatter.formatInr(displayTotalInvested)),
                        PdfReportItem("Estimated Returns", CurrencyFormatter.formatInr(displayEstReturns)),
                        PdfReportItem("Projected Corpus", CurrencyFormatter.formatInr(displayFinalValue), isHighlight = true),
                        PdfReportItem("Wealth Multiplier", "${wealthMultiplier}x", isHighlight = true)
                    ),
                    tableHeaders = listOf("Horizon", "Invested", "Returns", "Total Corpus"),
                    tableRows = growthSchedule.filter { it.year == 1 || it.year % 5 == 0 || it.year == timePeriodYears }.map { pt ->
                        listOf(
                            "${pt.year} Yrs",
                            CurrencyFormatter.formatCompactInr(pt.investedAmount),
                            CurrencyFormatter.formatCompactInr(pt.returnsEarned),
                            CurrencyFormatter.formatCompactInr(pt.totalValue)
                        )
                    },
                    additionalNotes = listOf(
                        "Compounding accelerates in the latter half of the tenure due to exponential yield on reinvested returns.",
                        "Consider stepping up your SIP by 10% annually to potentially beat inflation and achieve goals faster.",
                        "Calculations assume monthly compounding at constant rate without factoring in taxation or expense ratio."
                    )
                )
            }
        )
    }
}
