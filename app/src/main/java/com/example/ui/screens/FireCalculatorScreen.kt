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
import com.example.ui.components.ResultBreakdownItem
import com.example.ui.components.ResultMetricChip
import com.example.ui.components.SavingsGrowthVisualization
import com.example.ui.components.StandardCalculatorResultCard
import com.example.ui.components.StandardResultData
import com.example.ui.theme.*
import com.example.utils.CurrencyFormatter
import com.example.utils.FinancialCalculators
import com.example.utils.PdfReportData
import com.example.utils.PdfReportItem
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun FireCalculatorScreen(
    onConsultAi: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme

    // State parameters with sensible defaults
    var monthlyExpenseText by remember { mutableStateOf("50000") }
    var currentAgeText by remember { mutableStateOf("28") }
    var targetFireAgeText by remember { mutableStateOf("45") }
    var currentCorpusText by remember { mutableStateOf("1500000") }
    var monthlySavingsText by remember { mutableStateOf("40000") }
    var safeWithdrawalRateText by remember { mutableStateOf("3.5") }
    var inflationRateText by remember { mutableStateOf("6.0") }
    var expectedReturnText by remember { mutableStateOf("12.0") }
    var showDownloadDialog by remember { mutableStateOf(false) }

    val monthlyExpense = monthlyExpenseText.toDoubleOrNull() ?: 50000.0
    val currentAge = (currentAgeText.toIntOrNull() ?: 28).coerceIn(18, 70)
    val targetFireAge = (targetFireAgeText.toIntOrNull() ?: 45).coerceIn(currentAge + 1, 80)
    val currentCorpus = currentCorpusText.toDoubleOrNull() ?: 1500000.0
    val monthlySavings = monthlySavingsText.toDoubleOrNull() ?: 40000.0
    val safeWithdrawalRate = (safeWithdrawalRateText.toDoubleOrNull() ?: 3.5).coerceIn(2.0, 7.0)
    val inflationRate = (inflationRateText.toDoubleOrNull() ?: 6.0).coerceIn(2.0, 12.0)
    val expectedReturn = (expectedReturnText.toDoubleOrNull() ?: 12.0).coerceIn(4.0, 25.0)

    val fireResult = remember(
        currentAge,
        targetFireAge,
        monthlyExpense,
        currentCorpus,
        monthlySavings,
        safeWithdrawalRate,
        inflationRate,
        expectedReturn
    ) {
        FinancialCalculators.calculateFireEngine(
            currentAge = currentAge,
            targetFireAge = targetFireAge,
            monthlyExpense = monthlyExpense,
            currentInvestedCorpus = currentCorpus,
            monthlySavings = monthlySavings,
            safeWithdrawalRatePercent = safeWithdrawalRate,
            inflationRatePercent = inflationRate,
            preRetirementReturnPercent = expectedReturn
        )
    }

    val annualMultiplier = if (safeWithdrawalRate > 0) (100.0 / safeWithdrawalRate).roundToInt() else 28
    val additionalAccumulationNeeded = max(0.0, fireResult.standardFireCorpus - fireResult.currentNetWorth)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Screen Header: Title & Download Report Button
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
                            text = "FINANCIAL INDEPENDENCE",
                            color = colorScheme.onPrimaryContainer,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Retire Early (FIRE)",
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
                        text = "FIRE Calculator",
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
                            .testTag("fire_download_report_button")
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
                    text = "Calculate your exact target corpus for Lean, Standard, and Fat FIRE with safe withdrawal rate compounding.",
                    color = colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
        }

        // ==============================================================
        // PROJECTED FIRE CORPUS CARD (Standardized Results Card)
        // ==============================================================
        item {
            val standardResultData = StandardResultData(
                calculatorTitle = "FIRE Retirement Planner",
                category = "Financial Independence",
                badgeTitle = "TARGET FIRE CORPUS",
                badgeIcon = Icons.Default.Whatshot,
                highlightBadgeText = "${fireResult.readinessPercent}% Funded",
                primaryResultLabel = "Estimated Standard FIRE Target (${annualMultiplier}x Annual Expenses)",
                primaryResultValue = CurrencyFormatter.formatInr(fireResult.standardFireCorpus),
                primaryResultSubValue = "Target Age: $targetFireAge (${String.format(Locale.US, "%.1f", fireResult.yearsToFire)} yrs to freedom)",
                breakdownItems = listOf(
                    ResultBreakdownItem("Current Net Worth", CurrencyFormatter.formatInr(fireResult.currentNetWorth), colorScheme.primary),
                    ResultBreakdownItem("Accumulation Needed", "+${CurrencyFormatter.formatInr(additionalAccumulationNeeded)}", TextGold, isPrimaryHighlight = true),
                    ResultBreakdownItem("Monthly Savings Rate", CurrencyFormatter.formatInr(monthlySavings), TextLimeHighlight),
                    ResultBreakdownItem("Safe Withdrawal Rate", "$safeWithdrawalRate% ($annualMultiplier x)", colorScheme.secondary)
                ),
                chartSlices = listOf(
                    ChartSlice("Current Corpus", fireResult.currentNetWorth, colorScheme.primary),
                    ChartSlice("Accumulation Needed", additionalAccumulationNeeded, TextGold)
                ),
                chartCenterTitle = CurrencyFormatter.formatCompactInr(fireResult.standardFireCorpus),
                chartCenterSubtitle = "Target FIRE",
                metricChips = listOf(
                    ResultMetricChip("Lean FIRE", CurrencyFormatter.formatCompactInr(fireResult.leanFireCorpus), Icons.Default.Eco, colorScheme.primary),
                    ResultMetricChip("Fat FIRE", CurrencyFormatter.formatCompactInr(fireResult.fatFireCorpus), Icons.Default.Star, AmberAccent),
                    ResultMetricChip("Barista FIRE", CurrencyFormatter.formatCompactInr(fireResult.baristaFireCorpus), Icons.Default.Coffee, TextLimeHighlight),
                    ResultMetricChip("Projected Age", "${fireResult.projectedFireAge} yrs", Icons.Default.Schedule, colorScheme.secondary)
                ),
                goalStatement = "My goal: Achieve Financial Independence (FIRE) at age $targetFireAge with ${CurrencyFormatter.formatInr(fireResult.standardFireCorpus)} corpus.",
                planSummaryText = "🔥 My FIRE Number Projection (NexzyMoney):\n• Standard FIRE Target: ${CurrencyFormatter.formatInr(fireResult.standardFireCorpus)}\n• Current Age: $currentAge | Target Age: $targetFireAge (${String.format(Locale.US, "%.1f", fireResult.yearsToFire)} yrs)\n• Current Corpus: ${CurrencyFormatter.formatInr(currentCorpus)}\n• Monthly Savings: ${CurrencyFormatter.formatInr(monthlySavings)}\n• Readiness: ${fireResult.readinessPercent}% funded\n• Safe Withdrawal Rate: $safeWithdrawalRate%\n• Lean FIRE: ${CurrencyFormatter.formatCompactInr(fireResult.leanFireCorpus)} | Fat FIRE: ${CurrencyFormatter.formatCompactInr(fireResult.fatFireCorpus)}",
                additionalNotes = listOf(
                    "Standard FIRE target corresponds to ${annualMultiplier}x annual expenses under a $safeWithdrawalRate% safe withdrawal rate.",
                    "Post-FIRE, maintain 3 years of expenses in arbitrage/liquid funds to protect against equity market downturns.",
                    "Rebalance annually to preserve purchasing power against ${inflationRate}% estimated inflation."
                )
            )

            StandardCalculatorResultCard(
                data = standardResultData,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("projected_fire_card")
            )
        }

        // ==============================================================
        // FIRE MILESTONES TIERS COMPARISON (Lean, Standard, Fat, Barista)
        // ==============================================================
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fire_tiers_card")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "FIRE Milestone Targets",
                        color = colorScheme.onSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf(
                            Triple("Lean FIRE", fireResult.leanFireCorpus, "75% Basic Living"),
                            Triple("Standard FIRE", fireResult.standardFireCorpus, "100% Current Lifestyle"),
                            Triple("Fat FIRE", fireResult.fatFireCorpus, "150% Abundant Freedom"),
                            Triple("Barista FIRE", fireResult.baristaFireCorpus, "50% Partial Work")
                        ).forEach { (tierName, corpus, note) ->
                            val isStandard = tierName.contains("Standard")
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isStandard) colorScheme.primaryContainer else colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = androidx.compose.foundation.BorderStroke(
                                    width = if (isStandard) 1.5.dp else 1.dp,
                                    color = if (isStandard) colorScheme.primary else colorScheme.outlineVariant
                                ),
                                modifier = Modifier.width(170.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = tierName,
                                        color = if (isStandard) colorScheme.primary else colorScheme.onSurfaceVariant,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = CurrencyFormatter.formatCompactInr(corpus),
                                        style = FinancialFigureStyle.copy(fontSize = 16.sp, fontWeight = FontWeight.ExtraBold),
                                        color = if (isStandard) colorScheme.onPrimaryContainer else colorScheme.onSurface
                                    )
                                    Text(
                                        text = note,
                                        color = colorScheme.onSurfaceVariant,
                                        fontSize = 10.5.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ==============================================================
        // INPUT CONTROLS SECTION (Sliders and Preset Chips)
        // ==============================================================
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fire_inputs_card")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    Text(
                        text = "Customize Your FIRE Parameters",
                        color = colorScheme.onSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )

                    // 1. Monthly Living Expenses
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Monthly Living Expenses",
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 13.sp
                            )
                            Text(
                                text = CurrencyFormatter.formatInr(monthlyExpense),
                                style = FinancialFigureStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                                color = colorScheme.primary
                            )
                        }

                        OutlinedTextField(
                            value = monthlyExpenseText,
                            onValueChange = { input ->
                                if (input.all { it.isDigit() }) monthlyExpenseText = input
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
                            modifier = Modifier.fillMaxWidth()
                        )

                        Slider(
                            value = monthlyExpense.toFloat().coerceIn(15000f, 300000f),
                            onValueChange = { monthlyExpenseText = ((it / 5000).roundToInt() * 5000).toString() },
                            valueRange = 15000f..300000f,
                            steps = 56,
                            colors = SliderDefaults.colors(
                                thumbColor = colorScheme.primary,
                                activeTrackColor = colorScheme.primary,
                                inactiveTrackColor = colorScheme.outlineVariant
                            )
                        )

                        // Quick Presets
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(30000, 50000, 75000, 100000, 150000).forEach { preset ->
                                val isSelected = monthlyExpense.roundToInt() == preset
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (isSelected) colorScheme.primary else colorScheme.surfaceVariant)
                                        .clickable { monthlyExpenseText = preset.toString() }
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

                    HorizontalDivider(color = colorScheme.outlineVariant, thickness = 1.dp)

                    // 2. Current Age & Target FIRE Age
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Current Age
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Current Age", color = colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                Text("$currentAge yrs", color = colorScheme.onSurface, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = currentAge.toFloat(),
                                onValueChange = { currentAgeText = it.roundToInt().toString() },
                                valueRange = 18f..60f,
                                steps = 41,
                                colors = SliderDefaults.colors(
                                    thumbColor = colorScheme.primary,
                                    activeTrackColor = colorScheme.primary,
                                    inactiveTrackColor = colorScheme.outlineVariant
                                )
                            )
                        }

                        // Target FIRE Age
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Target FIRE Age", color = colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                Text("$targetFireAge yrs", color = TextGold, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = targetFireAge.toFloat(),
                                onValueChange = { targetFireAgeText = it.roundToInt().toString() },
                                valueRange = (currentAge + 1).toFloat()..70f,
                                colors = SliderDefaults.colors(
                                    thumbColor = colorScheme.primary,
                                    activeTrackColor = colorScheme.primary,
                                    inactiveTrackColor = colorScheme.outlineVariant
                                )
                            )
                        }
                    }

                    HorizontalDivider(color = colorScheme.outlineVariant, thickness = 1.dp)

                    // 3. Current Invested Corpus
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Current Invested Net Worth",
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 13.sp
                            )
                            Text(
                                text = CurrencyFormatter.formatInr(currentCorpus),
                                style = FinancialFigureStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                                color = colorScheme.primary
                            )
                        }

                        Slider(
                            value = currentCorpus.toFloat().coerceIn(0f, 20000000f),
                            onValueChange = { currentCorpusText = ((it / 50000).roundToInt() * 50000).toString() },
                            valueRange = 0f..20000000f,
                            colors = SliderDefaults.colors(
                                thumbColor = colorScheme.primary,
                                activeTrackColor = colorScheme.primary,
                                inactiveTrackColor = colorScheme.outlineVariant
                            )
                        )

                        // Presets
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(0, 500000, 1500000, 3000000, 5000000, 10000000).forEach { preset ->
                                val isSelected = currentCorpus.roundToInt() == preset
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (isSelected) colorScheme.primary else colorScheme.surfaceVariant)
                                        .clickable { currentCorpusText = preset.toString() }
                                        .padding(horizontal = 11.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (preset == 0) "₹0" else CurrencyFormatter.formatCompactInr(preset.toDouble()),
                                        color = if (isSelected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = colorScheme.outlineVariant, thickness = 1.dp)

                    // 4. Monthly Savings / Investment (SIP)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Monthly Savings / Investments",
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 13.sp
                            )
                            Text(
                                text = CurrencyFormatter.formatInr(monthlySavings),
                                style = FinancialFigureStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                                color = TextLimeHighlight
                            )
                        }

                        Slider(
                            value = monthlySavings.toFloat().coerceIn(5000f, 200000f),
                            onValueChange = { monthlySavingsText = ((it / 2000).roundToInt() * 2000).toString() },
                            valueRange = 5000f..200000f,
                            colors = SliderDefaults.colors(
                                thumbColor = colorScheme.primary,
                                activeTrackColor = colorScheme.primary,
                                inactiveTrackColor = colorScheme.outlineVariant
                            )
                        )
                    }

                    HorizontalDivider(color = colorScheme.outlineVariant, thickness = 1.dp)

                    // 5. Rates: Expected Return & Safe Withdrawal Rate
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Expected Return", color = colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                Text("$expectedReturn%", color = colorScheme.primary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = expectedReturn.toFloat(),
                                onValueChange = { expectedReturnText = ((it * 2).roundToInt() / 2.0).toString() },
                                valueRange = 6f..18f,
                                steps = 23,
                                colors = SliderDefaults.colors(
                                    thumbColor = colorScheme.primary,
                                    activeTrackColor = colorScheme.primary,
                                    inactiveTrackColor = colorScheme.outlineVariant
                                )
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Safe Withdrawal", color = colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                Text("$safeWithdrawalRate%", color = TextGold, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = safeWithdrawalRate.toFloat(),
                                onValueChange = { safeWithdrawalRateText = String.format(Locale.US, "%.1f", it) },
                                valueRange = 2.5f..5.5f,
                                steps = 5,
                                colors = SliderDefaults.colors(
                                    thumbColor = colorScheme.primary,
                                    activeTrackColor = colorScheme.primary,
                                    inactiveTrackColor = colorScheme.outlineVariant
                                )
                            )
                        }
                    }
                }
            }
        }

        // ==============================================================
        // SAVINGS GROWTH VISUALIZATION (Chart Over Time)
        // ==============================================================
        item {
            SavingsGrowthVisualization(
                points = fireResult.yearlyGrowthSchedule,
                title = "Corpus Accumulation Timeline (Age $currentAge to $targetFireAge)"
            )
        }

        // ==============================================================
        // KEY TAKEAWAYS & FINANCIAL STRATEGY
        // ==============================================================
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = null,
                            tint = TextGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "FIRE Compounding Insights",
                            color = colorScheme.onSurface,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = "• Rule of ${annualMultiplier}: With a $safeWithdrawalRate% safe withdrawal rate, you need $annualMultiplier times your annual living expenses invested in growth assets.",
                        color = TextSecondary,
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp
                    )

                    Text(
                        text = "• Target Age Outlook: At your current savings rate of ${CurrencyFormatter.formatInr(monthlySavings)}/month, you are on track to achieve financial freedom by Age ${fireResult.projectedFireAge}.",
                        color = TextSecondary,
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp
                    )

                    Text(
                        text = "• Post-FIRE Income: Your target corpus generates approximately ${CurrencyFormatter.formatInr(fireResult.monthlyIncomePostFire)} per month in inflation-adjusted sustainable passive cash flow.",
                        color = TextSecondary,
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp
                    )
                }
            }
        }

        // Contextual Partner Affiliate Card
        item {
            AffiliateContextualCard(
                offer = AffiliateRepository.getOfferForCalculator(com.example.model.CalculatorType.FIRE_ENGINE)
            )
        }
    }

    // PDF Report Download Dialog
    if (showDownloadDialog) {
        DownloadReportDialog(
            calculatorTitle = "FIRE Retirement Strategy",
            category = "Financial Independence",
            onDismiss = { showDownloadDialog = false },
            buildReportData = { email, mobile ->
                PdfReportData(
                    calculatorTitle = "FIRE Retirement Strategy Report",
                    category = "Financial Independence & Early Retirement",
                    userEmail = email,
                    userMobile = mobile,
                    summaryMetrics = listOf(
                        PdfReportItem("Monthly Living Expenses", CurrencyFormatter.formatInr(monthlyExpense)),
                        PdfReportItem("Current Age", "$currentAge Years"),
                        PdfReportItem("Target FIRE Age", "$targetFireAge Years"),
                        PdfReportItem("Current Invested Net Worth", CurrencyFormatter.formatInr(fireResult.currentNetWorth)),
                        PdfReportItem("Monthly Investments (SIP)", CurrencyFormatter.formatInr(monthlySavings)),
                        PdfReportItem("Safe Withdrawal Rate (SWR)", "$safeWithdrawalRate%"),
                        PdfReportItem("Target FIRE Corpus", CurrencyFormatter.formatInr(fireResult.standardFireCorpus), isHighlight = true),
                        PdfReportItem("Lean FIRE Target", CurrencyFormatter.formatInr(fireResult.leanFireCorpus)),
                        PdfReportItem("Fat FIRE Target", CurrencyFormatter.formatInr(fireResult.fatFireCorpus)),
                        PdfReportItem("Projected Freedom Age", "Age ${fireResult.projectedFireAge}", isHighlight = true)
                    ),
                    additionalNotes = listOf(
                        "Annual Living Expenses: ${CurrencyFormatter.formatInr(fireResult.annualExpenses)}.",
                        "Safe withdrawal rate of $safeWithdrawalRate% ensures portfolio sustainability over 30+ years.",
                        "Monthly passive cash flow post-FIRE: ${CurrencyFormatter.formatInr(fireResult.monthlyIncomePostFire)}."
                    ),
                    tableHeaders = listOf("Milestone", "Age", "Target Corpus", "Monthly Flow"),
                    tableRows = listOf(
                        listOf("Lean FIRE", "Age ${fireResult.projectedFireAge}", CurrencyFormatter.formatCompactInr(fireResult.leanFireCorpus), CurrencyFormatter.formatCompactInr(fireResult.monthlyIncomePostFire * 0.75)),
                        listOf("Standard FIRE", "Age $targetFireAge", CurrencyFormatter.formatCompactInr(fireResult.standardFireCorpus), CurrencyFormatter.formatCompactInr(fireResult.monthlyIncomePostFire)),
                        listOf("Fat FIRE", "Age ${targetFireAge + 5}", CurrencyFormatter.formatCompactInr(fireResult.fatFireCorpus), CurrencyFormatter.formatCompactInr(fireResult.monthlyIncomePostFire * 1.5))
                    )
                )
            }
        )
    }
}
