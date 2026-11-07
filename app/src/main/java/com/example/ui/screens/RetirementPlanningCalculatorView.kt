package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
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
import com.example.model.RetirementResult
import com.example.ui.components.ChartSlice
import com.example.ui.components.DonutChart
import com.example.ui.components.DownloadReportButton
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
import kotlin.math.roundToInt

@Composable
fun RetirementPlanningCalculatorView(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // Primary Inputs requested by user:
    // current age, retirement age, monthly savings, expected inflation
    var currentAge by remember { mutableStateOf(30) }
    var retirementAge by remember { mutableStateOf(60) }
    var monthlySavings by remember { mutableStateOf(25000.0) }
    var inflationRate by remember { mutableStateOf(6.0) }
    var fireWithdrawalRatePercent by remember { mutableDoubleStateOf(3.5) }

    // Advanced Assumptions (collapsible)
    var monthlyExpenseToday by remember { mutableStateOf(50000.0) }
    var preRetirementReturnRate by remember { mutableStateOf(12.0) }
    var postRetirementReturnRate by remember { mutableStateOf(7.5) }
    var lifeExpectancy by remember { mutableStateOf(85) }
    var showAdvancedSettings by remember { mutableStateOf(false) }

    // Export PDF Dialog
    var showExportDialog by remember { mutableStateOf(false) }

    // Ensure valid age constraints
    val safeRetirementAge = if (retirementAge <= currentAge) currentAge + 1 else retirementAge
    val safeLifeExpectancy = if (lifeExpectancy <= safeRetirementAge) safeRetirementAge + 5 else lifeExpectancy

    val result: RetirementResult = remember(
        currentAge,
        safeRetirementAge,
        monthlySavings,
        inflationRate,
        monthlyExpenseToday,
        preRetirementReturnRate,
        postRetirementReturnRate,
        safeLifeExpectancy
    ) {
        FinancialCalculators.calculateRetirement(
            currentAge = currentAge,
            retirementAge = safeRetirementAge,
            monthlyExpense = monthlyExpenseToday,
            inflationRate = inflationRate,
            postRetirementReturnRate = postRetirementReturnRate,
            lifeExpectancy = safeLifeExpectancy,
            monthlySavings = monthlySavings,
            preRetirementReturnRate = preRetirementReturnRate
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("retirement_planning_calculator_view"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Quick Scenario Presets
        RetirementScenarioPresetsRow(
            onSelectScenario = { age, retAge, savings, inf, exp ->
                currentAge = age
                retirementAge = retAge
                monthlySavings = savings
                inflationRate = inf
                monthlyExpenseToday = exp
            }
        )

        // ==========================================
        // 1. PRIMARY INPUTS (USER REQUESTED INPUTS)
        // ==========================================
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 16.dp
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Retirement Inputs",
                        color = LimeAccent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Inputs for Projection",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }

                // 1. Current Age
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Current Age", color = TextSecondary, fontSize = 13.sp)
                        Text(
                            text = "$currentAge Years",
                            color = LimeAccent,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = currentAge.toFloat(),
                        onValueChange = { currentAge = it.roundToInt() },
                        valueRange = 20f..65f,
                        steps = 44,
                        colors = SliderDefaults.colors(
                            thumbColor = EmeraldPrimary,
                            activeTrackColor = EmeraldPrimary,
                            inactiveTrackColor = Color(0x22FFFFFF)
                        ),
                        modifier = Modifier.testTag("slider_current_age")
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(25, 30, 35, 40, 45, 50).forEach { ageOption ->
                            QuickChip(
                                label = "$ageOption yrs",
                                isSelected = currentAge == ageOption,
                                onClick = { currentAge = ageOption }
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color(0x1AFFFFFF), thickness = 1.dp)

                // 2. Desired Retirement Age
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Desired Retirement Age", color = TextSecondary, fontSize = 13.sp)
                        Text(
                            text = "$safeRetirementAge Years",
                            color = EmeraldLight,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = safeRetirementAge.toFloat(),
                        onValueChange = { retirementAge = it.roundToInt() },
                        valueRange = (currentAge + 1).toFloat()..75f,
                        steps = (75 - (currentAge + 1)),
                        colors = SliderDefaults.colors(
                            thumbColor = EmeraldLight,
                            activeTrackColor = EmeraldLight,
                            inactiveTrackColor = Color(0x22FFFFFF)
                        ),
                        modifier = Modifier.testTag("slider_retirement_age")
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(50, 55, 58, 60, 65).filter { it > currentAge }.forEach { retOption ->
                            QuickChip(
                                label = "$retOption yrs",
                                isSelected = safeRetirementAge == retOption,
                                onClick = { retirementAge = retOption }
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color(0x1AFFFFFF), thickness = 1.dp)

                // 3. Monthly Savings
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Current Monthly Savings", color = TextSecondary, fontSize = 13.sp)
                        Text(
                            text = CurrencyFormatter.formatInr(monthlySavings) + "/mo",
                            color = EmeraldPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = monthlySavings.toFloat(),
                        onValueChange = { monthlySavings = it.toDouble() },
                        valueRange = 2000f..250000f,
                        steps = 124,
                        colors = SliderDefaults.colors(
                            thumbColor = EmeraldPrimary,
                            activeTrackColor = EmeraldPrimary,
                            inactiveTrackColor = Color(0x22FFFFFF)
                        ),
                        modifier = Modifier.testTag("slider_monthly_savings")
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(10000.0, 25000.0, 50000.0, 75000.0, 100000.0).forEach { savingsOption ->
                            QuickChip(
                                label = CurrencyFormatter.formatInr(savingsOption),
                                isSelected = (monthlySavings - savingsOption).let { kotlin.math.abs(it) < 500 },
                                onClick = { monthlySavings = savingsOption }
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color(0x1AFFFFFF), thickness = 1.dp)

                // 4. Expected Inflation
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(text = "Expected Inflation Rate", color = TextSecondary, fontSize = 13.sp)
                            Text(text = "Erodes purchasing power", color = TextSecondary.copy(alpha = 0.6f), fontSize = 10.sp)
                        }
                        Text(
                            text = "${String.format("%.1f", inflationRate)}% p.a.",
                            color = Color(0xFFFDA4AF),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = inflationRate.toFloat(),
                        onValueChange = { inflationRate = (it * 10).roundToInt() / 10.0 },
                        valueRange = 3.0f..12.0f,
                        steps = 90,
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFFFDA4AF),
                            activeTrackColor = Color(0xFFF43F5E),
                            inactiveTrackColor = Color(0x22FFFFFF)
                        ),
                        modifier = Modifier.testTag("slider_inflation_rate")
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            5.0 to "5% Moderate",
                            6.0 to "6% RBI Avg",
                            7.0 to "7% Urban",
                            8.0 to "8% High / Health"
                        ).forEach { (infVal, label) ->
                            QuickChip(
                                label = label,
                                isSelected = kotlin.math.abs(inflationRate - infVal) < 0.1,
                                onClick = { inflationRate = infVal }
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color(0x1AFFFFFF), thickness = 1.dp)

                // 5. Assumed Post-Retirement Return Rate
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(text = "Assumed Post-Retirement Return", color = TextSecondary, fontSize = 13.sp)
                            Text(text = "Conservative debt & hybrid portfolio return", color = TextSecondary.copy(alpha = 0.6f), fontSize = 10.sp)
                        }
                        Text(
                            text = "${String.format("%.1f", postRetirementReturnRate)}% p.a.",
                            color = LimeAccent,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = postRetirementReturnRate.toFloat(),
                        onValueChange = { postRetirementReturnRate = (it * 10).roundToInt() / 10.0 },
                        valueRange = 4.0f..12.0f,
                        steps = 80,
                        colors = SliderDefaults.colors(
                            thumbColor = LimeAccent,
                            activeTrackColor = EmeraldPrimary,
                            inactiveTrackColor = Color(0x22FFFFFF)
                        ),
                        modifier = Modifier.testTag("slider_post_retirement_return")
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            6.0 to "6% Debt",
                            7.0 to "7% Conservative",
                            7.5 to "7.5% Balanced",
                            8.0 to "8% Hybrid",
                            9.0 to "9% Growth"
                        ).forEach { (retVal, label) ->
                            QuickChip(
                                label = label,
                                isSelected = kotlin.math.abs(postRetirementReturnRate - retVal) < 0.1,
                                onClick = { postRetirementReturnRate = retVal }
                            )
                        }
                    }
                }
            }
        }

        // ==========================================
        // ADVANCED / LIFESTYLE ASSUMPTIONS (Collapsible)
        // ==========================================
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 16.dp
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showAdvancedSettings = !showAdvancedSettings },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            tint = LimeAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Advanced Assumptions & Return Rates",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Icon(
                        imageVector = if (showAdvancedSettings) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                AnimatedVisibility(visible = showAdvancedSettings) {
                    Column(
                        modifier = Modifier.padding(top = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Current monthly expense
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Current Monthly Living Expense", color = TextSecondary, fontSize = 12.sp)
                                Text(
                                    CurrencyFormatter.formatInr(monthlyExpenseToday) + "/mo",
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Slider(
                                value = monthlyExpenseToday.toFloat(),
                                onValueChange = { monthlyExpenseToday = it.toDouble() },
                                valueRange = 15000f..250000f,
                                steps = 47,
                                colors = SliderDefaults.colors(
                                    thumbColor = EmeraldPrimary,
                                    activeTrackColor = EmeraldPrimary,
                                    inactiveTrackColor = Color(0x22FFFFFF)
                                )
                            )
                        }

                        // Pre-retirement return
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Pre-Retirement Return Rate (Equity/SIP)", color = TextSecondary, fontSize = 12.sp)
                                Text(
                                    "${String.format("%.1f", preRetirementReturnRate)}% p.a.",
                                    color = EmeraldLight,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Slider(
                                value = preRetirementReturnRate.toFloat(),
                                onValueChange = { preRetirementReturnRate = (it * 10).roundToInt() / 10.0 },
                                valueRange = 7.0f..16.0f,
                                steps = 18,
                                colors = SliderDefaults.colors(
                                    thumbColor = EmeraldLight,
                                    activeTrackColor = EmeraldLight,
                                    inactiveTrackColor = Color(0x22FFFFFF)
                                )
                            )
                        }

                        // Post-retirement return
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Post-Retirement Return Rate (Debt/Annuity)", color = TextSecondary, fontSize = 12.sp)
                                Text(
                                    "${String.format("%.1f", postRetirementReturnRate)}% p.a.",
                                    color = LimeAccent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Slider(
                                value = postRetirementReturnRate.toFloat(),
                                onValueChange = { postRetirementReturnRate = (it * 10).roundToInt() / 10.0 },
                                valueRange = 5.0f..10.0f,
                                steps = 10,
                                colors = SliderDefaults.colors(
                                    thumbColor = LimeAccent,
                                    activeTrackColor = LimeAccent,
                                    inactiveTrackColor = Color(0x22FFFFFF)
                                )
                            )
                        }

                        // Life expectancy
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Life Expectancy (Years)", color = TextSecondary, fontSize = 12.sp)
                                Text(
                                    "$safeLifeExpectancy Years",
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Slider(
                                value = safeLifeExpectancy.toFloat(),
                                onValueChange = { lifeExpectancy = it.roundToInt() },
                                valueRange = (safeRetirementAge + 2).toFloat()..95f,
                                steps = (95 - (safeRetirementAge + 2)),
                                colors = SliderDefaults.colors(
                                    thumbColor = TextPrimary,
                                    activeTrackColor = TextPrimary,
                                    inactiveTrackColor = Color(0x22FFFFFF)
                                )
                            )
                        }
                    }
                }
            }
        }

        // ==========================================
        // 2. PROJECTED REQUIRED CORPUS HERO (Standardized Results Card)
        // ==========================================
        val shortfallOrSurplus = result.corpusGapOrSurplus
        val standardResultData = StandardResultData(
            calculatorTitle = "Retirement Planning & Corpus",
            category = "Wealth Planning & Independence",
            badgeTitle = "RETIREMENT FREEDOM CORPUS",
            badgeIcon = Icons.Default.Shield,
            highlightBadgeText = if (result.isOnTrack) "On Track • 100% Ready" else "Shortfall Gap",
            primaryResultLabel = "Target Corpus (Future Money at Age $safeRetirementAge)",
            primaryResultValue = CurrencyFormatter.formatInr(result.requiredCorpus),
            primaryResultSubValue = "Equivalent to ${CurrencyFormatter.formatInr(result.corpusInTodaysMoney)} in Today's Money | Projected: ${CurrencyFormatter.formatInr(result.projectedAccumulatedCorpus)}",
            breakdownItems = listOf(
                ResultBreakdownItem("Target Corpus (Future Money)", CurrencyFormatter.formatInr(result.requiredCorpus), EmeraldLight, isPrimaryHighlight = true),
                ResultBreakdownItem("Equivalent in Today's Money", CurrencyFormatter.formatInr(result.corpusInTodaysMoney), Color(0xFF38BDF8), isPrimaryHighlight = true),
                ResultBreakdownItem("Total Principal Saved", CurrencyFormatter.formatInr(result.totalInvested), EmeraldPrimary),
                ResultBreakdownItem("Compounded Wealth Creation", "+${CurrencyFormatter.formatInr(result.wealthGain)}", LimeAccent, isPrimaryHighlight = true),
                ResultBreakdownItem("Projected Accumulated Corpus", CurrencyFormatter.formatInr(result.projectedAccumulatedCorpus), if (result.isOnTrack) EmeraldLight else Color(0xFFFBBF24)),
                ResultBreakdownItem("Monthly Living at Retirement", CurrencyFormatter.formatInr(result.futureMonthlyExpense) + "/mo", Color(0xFFFDA4AF)),
                if (!result.isOnTrack) {
                    ResultBreakdownItem("Corpus Shortfall Gap", "-${CurrencyFormatter.formatInr(kotlin.math.abs(shortfallOrSurplus))}", Color(0xFFF43F5E), isPrimaryHighlight = true)
                } else {
                    ResultBreakdownItem("Corpus Surplus Buffer", "+${CurrencyFormatter.formatInr(shortfallOrSurplus)}", EmeraldLight, isPrimaryHighlight = true)
                }
            ),
            chartSlices = listOf(
                ChartSlice("Invested Principal", result.totalInvested, EmeraldPrimary),
                ChartSlice("Wealth Gains", result.wealthGain, LimeAccent),
                if (!result.isOnTrack) ChartSlice("Corpus Shortfall", kotlin.math.abs(shortfallOrSurplus), Color(0xFFF43F5E))
                else ChartSlice("Surplus Buffer", shortfallOrSurplus, FiroziElectric)
            ),
            chartCenterTitle = CurrencyFormatter.formatCompactInr(result.requiredCorpus),
            chartCenterSubtitle = "Required Corpus",
            metricChips = listOf(
                ResultMetricChip("Years to Retire", "${result.yearsToRetire} Yrs", Icons.Default.Timer, EmeraldPrimary),
                ResultMetricChip("Retirement Span", "${result.yearsInRetirement} Yrs", Icons.Default.Schedule, FiroziElectric),
                ResultMetricChip("Today's Money", CurrencyFormatter.formatCompactInr(result.corpusInTodaysMoney), Icons.Default.AccountBalanceWallet, Color(0xFF38BDF8)),
                ResultMetricChip("Suggested SIP", "${CurrencyFormatter.formatCompactInr(result.suggestedMonthlySavings)}/mo", Icons.Default.TrendingUp, AmberAccent)
            ),
            goalStatement = "My goal: Retire at age $safeRetirementAge with ${CurrencyFormatter.formatInr(result.requiredCorpus)} (Future Money).",
            planSummaryText = """
                NexzyMoney Retirement Plan:
                • Current Age: ${result.currentAge} | Desired Retirement: ${result.retirementAge}
                • Monthly Savings: ${CurrencyFormatter.formatInr(result.monthlySavings)}/mo
                • Expected Inflation: ${result.inflationRate}%
                • Target Corpus (Future Money): ${CurrencyFormatter.formatInr(result.requiredCorpus)}
                • Equivalent in Today's Money: ${CurrencyFormatter.formatInr(result.corpusInTodaysMoney)}
                • Projected Corpus: ${CurrencyFormatter.formatInr(result.projectedAccumulatedCorpus)}
                • Status: ${if (result.isOnTrack) "On Track (Surplus ${CurrencyFormatter.formatInr(result.corpusGapOrSurplus)})" else "Shortfall of ${CurrencyFormatter.formatInr(kotlin.math.abs(result.corpusGapOrSurplus))}"}
            """.trimIndent(),
            additionalNotes = listOf(
                "Expenses inflation: Monthly living expense of ₹${CurrencyFormatter.formatInr(monthlyExpenseToday)} today will grow to ${CurrencyFormatter.formatInr(result.futureMonthlyExpense)} per month at retirement due to ${String.format("%.1f", inflationRate)}% annual inflation.",
                "Valuation distinction: Required corpus is ${CurrencyFormatter.formatInr(result.requiredCorpus)} in Future Money at age $safeRetirementAge, which has identical purchasing power to ${CurrencyFormatter.formatInr(result.corpusInTodaysMoney)} in Today's Money.",
                if (!result.isOnTrack) "Increase monthly savings by ${CurrencyFormatter.formatInr(result.additionalMonthlySavingsNeeded)} to fully bridge the shortfall." else "Current savings schedule fully covers life expectancy up to Age $safeLifeExpectancy.",
                "Maintain 3 years of living expenses in debt/arbitrage funds post-retirement to mitigate sequence-of-returns risk."
            )
        )

        StandardCalculatorResultCard(
            data = standardResultData,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("retirement_standard_result_card")
        )

        // ==========================================
        // 3B. FIRE MILESTONES (LEAN / STANDARD / FAT FIRE)
        // ==========================================
        val swrPercent = fireWithdrawalRatePercent
        val leanFireCorpus = (result.futureAnnualExpense * 0.75) / (swrPercent / 100.0)
        val standardFireCorpus = result.futureAnnualExpense / (swrPercent / 100.0)
        val fatFireCorpus = (result.futureAnnualExpense * 1.50) / (swrPercent / 100.0)
        val multiplierX = String.format(java.util.Locale.US, "%.1f", 100.0 / swrPercent)

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.dp, Color(0x33FF2E93))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Whatshot,
                            contentDescription = "FIRE Engine",
                            tint = Color(0xFFFF2E93),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "FIRE Targets (Adjustable Assumption)",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0x26FF2E93)
                    ) {
                        Text(
                            text = "Rule of ${multiplierX}x",
                            color = Color(0xFFFF2E93),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    text = "Financial Independence, Retire Early targets based on your projected future lifestyle expenses of ${CurrencyFormatter.formatCompactInr(result.futureAnnualExpense)}/yr.",
                    color = TextSecondary,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp
                )

                // Interactive Safe Withdrawal Rate Slider & Label
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x15FFFFFF))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Safe Withdrawal Rate (SWR)",
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Adjustable assumption (3.0% – 4.0%, not an official rate)",
                                color = TextMuted,
                                fontSize = 10.sp
                            )
                        }
                        Text(
                            text = "${String.format(java.util.Locale.US, "%.1f", fireWithdrawalRatePercent)}%",
                            color = Color(0xFFFF2E93),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Slider(
                        value = fireWithdrawalRatePercent.toFloat(),
                        onValueChange = { fireWithdrawalRatePercent = (it * 10).roundToInt() / 10.0 },
                        valueRange = 3.0f..4.0f,
                        steps = 9,
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFFFF2E93),
                            activeTrackColor = Color(0xFFFF2E93),
                            inactiveTrackColor = Color(0x33FF2E93)
                        ),
                        modifier = Modifier.testTag("slider_fire_swr")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Lean FIRE
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x1F38BDF8))
                            .border(1.dp, Color(0x3338BDF8), RoundedCornerShape(12.dp))
                            .padding(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Lean FIRE", color = Color(0xFF38BDF8), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("75% Expenses", color = TextMuted, fontSize = 9.sp)
                            Text(
                                CurrencyFormatter.formatCompactInr(leanFireCorpus),
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    // Standard FIRE
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x1F10B981))
                            .border(1.dp, GlassBorderEmerald, RoundedCornerShape(12.dp))
                            .padding(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Standard FIRE", color = EmeraldPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("100% Expenses", color = TextMuted, fontSize = 9.sp)
                            Text(
                                CurrencyFormatter.formatCompactInr(standardFireCorpus),
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    // Fat FIRE
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x1FFF2E93))
                            .border(1.dp, Color(0x33FF2E93), RoundedCornerShape(12.dp))
                            .padding(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Fat FIRE", color = Color(0xFFFF2E93), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("150% Luxury", color = TextMuted, fontSize = 9.sp)
                            Text(
                                CurrencyFormatter.formatCompactInr(fatFireCorpus),
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }

        // ==========================================
        // 4. DETAILED FINANCIAL METRICS
        // ==========================================
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Retirement Financial Breakdown",
                    color = LimeAccent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )

                RetirementMetricRow(
                    label = "Time Left to Build Corpus",
                    value = "${result.yearsToRetire} Years (Till Age $safeRetirementAge)",
                    valueColor = TextPrimary
                )

                RetirementMetricRow(
                    label = "Retirement Consumption Period",
                    value = "${result.yearsInRetirement} Years (Age $safeRetirementAge to $safeLifeExpectancy)",
                    valueColor = TextSecondary
                )

                RetirementMetricRow(
                    label = "Monthly Expense at Retirement",
                    value = CurrencyFormatter.formatInr(result.futureMonthlyExpense) + "/mo",
                    valueColor = Color(0xFFFDA4AF),
                    sublabel = "Due to ${String.format("%.1f", inflationRate)}% annual inflation"
                )

                RetirementMetricRow(
                    label = "Annual Expense at Retirement",
                    value = CurrencyFormatter.formatInr(result.futureAnnualExpense) + "/yr",
                    valueColor = Color(0xFFFDA4AF)
                )

                HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 1.dp)

                RetirementMetricRow(
                    label = "Total Principal You Will Save",
                    value = CurrencyFormatter.formatInr(result.totalInvested),
                    valueColor = TextSecondary
                )

                RetirementMetricRow(
                    label = "Compounded Wealth Creation",
                    value = CurrencyFormatter.formatInr(result.wealthGain),
                    valueColor = EmeraldLight
                )

                RetirementMetricRow(
                    label = "Projected Accumulated Corpus",
                    value = CurrencyFormatter.formatInr(result.projectedAccumulatedCorpus),
                    valueColor = if (result.isOnTrack) EmeraldPrimary else Color(0xFFFBBF24),
                    isBold = true
                )

                RetirementMetricRow(
                    label = "Required Retirement Corpus",
                    value = CurrencyFormatter.formatInr(result.requiredCorpus),
                    valueColor = EmeraldLight,
                    isBold = true
                )

                if (!result.isOnTrack) {
                    HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 1.dp)
                    RetirementMetricRow(
                        label = "Recommended Monthly Savings",
                        value = CurrencyFormatter.formatInr(result.suggestedMonthlySavings) + "/mo",
                        valueColor = LimeAccent,
                        isBold = true,
                        sublabel = "To reach 100% of required corpus (+${CurrencyFormatter.formatInr(result.additionalMonthlySavingsNeeded)}/mo extra)"
                    )
                }
            }
        }

        // ==========================================
        // 5. VISUAL GROWTH CHART (RECHARTS STYLE)
        // ==========================================
        if (result.schedule.isNotEmpty()) {
            SavingsGrowthVisualization(
                points = result.schedule,
                title = "Wealth Accumulation Schedule",
                subtitle = "Growth trajectory from Age $currentAge to Age $safeRetirementAge"
            )
        }

        // ==========================================
        // 6. DONUT CHART (WEALTH COMPOSITION)
        // ==========================================
        RetirementCompositionCard(result = result)

        // ==========================================
        // 7. RETIREMENT MILESTONE CHECKPOINTS
        // ==========================================
        RetirementMilestonesCard(result = result)

        // ==========================================
        // 8. ASSET ALLOCATION STRATEGY
        // ==========================================
        RetirementAssetAllocationCard(yearsToRetire = result.yearsToRetire)

    }

    // PDF Export Dialog
    if (showExportDialog) {
        DownloadReportDialog(
            calculatorTitle = "Retirement Planning Report",
            category = "Wealth Planning & Independence",
            onDismiss = { showExportDialog = false },
            buildReportData = { email, mobile ->
                PdfReportData(
                    calculatorTitle = "Retirement Planning & Corpus Projection",
                    category = "Wealth Planning",
                    userEmail = email,
                    userMobile = mobile,
                    summaryMetrics = listOf(
                        PdfReportItem("Current Age", "${result.currentAge} Years"),
                        PdfReportItem("Desired Retirement Age", "${result.retirementAge} Years"),
                        PdfReportItem("Current Monthly Savings", CurrencyFormatter.formatInr(result.monthlySavings) + "/mo"),
                        PdfReportItem("Expected Inflation Rate", "${result.inflationRate}% p.a."),
                        PdfReportItem("Required Retirement Corpus", CurrencyFormatter.formatInr(result.requiredCorpus), isHighlight = true),
                        PdfReportItem("Projected Accumulated Corpus", CurrencyFormatter.formatInr(result.projectedAccumulatedCorpus), isHighlight = result.isOnTrack),
                        PdfReportItem("Target Readiness", "${String.format("%.1f", result.readinessPercent)}%"),
                        PdfReportItem("Living Expense at Retirement", CurrencyFormatter.formatInr(result.futureMonthlyExpense) + "/mo"),
                        PdfReportItem("Suggested Monthly SIP", CurrencyFormatter.formatInr(result.suggestedMonthlySavings) + "/mo")
                    ),
                    additionalNotes = listOf(
                        "Required corpus accounts for inflation-adjusted living expenses till Age $safeLifeExpectancy.",
                        "Projected corpus assumes ${String.format("%.1f", preRetirementReturnRate)}% p.a. pre-retirement growth.",
                        if (result.isOnTrack) {
                            "You are currently on track with a projected surplus of ${CurrencyFormatter.formatInr(result.corpusGapOrSurplus)}."
                        } else {
                            "To bridge the gap of ${CurrencyFormatter.formatInr(kotlin.math.abs(result.corpusGapOrSurplus))}, consider increasing your SIP by ${CurrencyFormatter.formatInr(result.additionalMonthlySavingsNeeded)}/month."
                        }
                    )
                )
            }
        )
    }
}

// -------------------------------------------------------------
// SUB-COMPONENTS
// -------------------------------------------------------------

@Composable
private fun QuickChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) Color(0x3310B981) else Color(0x14FFFFFF))
            .border(
                1.dp,
                if (isSelected) EmeraldPrimary else Color(0x22FFFFFF),
                RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            color = if (isSelected) EmeraldLight else TextSecondary,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun RetirementScenarioPresetsRow(
    onSelectScenario: (age: Int, retAge: Int, savings: Double, inf: Double, exp: Double) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "⚡ Quick Scenario Presets",
            color = TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ScenarioPresetChip("Standard Age 60", "30 yrs → 60 yrs, ₹25k/mo") {
                onSelectScenario(30, 60, 25000.0, 6.0, 50000.0)
            }
            ScenarioPresetChip("Early FIRE 50", "28 yrs → 50 yrs, ₹50k/mo") {
                onSelectScenario(28, 50, 50000.0, 6.0, 45000.0)
            }
            ScenarioPresetChip("Mid-Career 58", "38 yrs → 58 yrs, ₹40k/mo") {
                onSelectScenario(38, 58, 40000.0, 6.5, 60000.0)
            }
            ScenarioPresetChip("High Inflation Shield", "32 yrs → 60 yrs, 8% Inf") {
                onSelectScenario(32, 60, 35000.0, 8.0, 55000.0)
            }
        }
    }
}

@Composable
private fun ScenarioPresetChip(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x1FFFFFFF))
            .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Column {
            Text(text = title, color = EmeraldLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(text = subtitle, color = TextSecondary, fontSize = 10.sp)
        }
    }
}

@Composable
private fun RetirementProjectionHeroCard(result: RetirementResult) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF064E3B).copy(alpha = 0.85f),
                        Color(0xFF0F172A).copy(alpha = 0.95f)
                    )
                )
            )
            .border(
                1.dp,
                Brush.linearGradient(listOf(EmeraldPrimary, LimeAccent.copy(alpha = 0.5f))),
                RoundedCornerShape(20.dp)
            )
            .padding(20.dp)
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
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0x3310B981)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = LimeAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "PROJECTED CORPUS",
                            color = LimeAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "At Desired Retirement Age ${result.retirementAge}",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (result.isOnTrack) Color(0x3310B981) else Color(0x33F59E0B))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (result.isOnTrack) "100% Target Met" else "${result.readinessPercent.toInt()}% Funded",
                        color = if (result.isOnTrack) EmeraldLight else Color(0xFFFBBF24),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Target Required Corpus Big Display
            Column {
                Text(
                    text = "Required Retirement Corpus",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
                Text(
                    text = CurrencyFormatter.formatInr(result.requiredCorpus),
                    color = EmeraldPrimary,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = "Sustains monthly expense of ${CurrencyFormatter.formatInr(result.futureMonthlyExpense)} till age ${result.retirementAge + result.yearsInRetirement}",
                    color = TextSecondary.copy(alpha = 0.8f),
                    fontSize = 11.sp
                )
            }

            HorizontalDivider(color = Color(0x22FFFFFF), thickness = 1.dp)

            // Projected from Monthly Savings
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Projected from Your Monthly Savings",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                    Text(
                        text = CurrencyFormatter.formatInr(result.projectedAccumulatedCorpus),
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (result.isOnTrack) "Projected Surplus" else "Corpus Gap",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                    Text(
                        text = (if (result.isOnTrack) "+" else "-") + CurrencyFormatter.formatInr(kotlin.math.abs(result.corpusGapOrSurplus)),
                        color = if (result.isOnTrack) LimeAccent else Color(0xFFF87171),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun RetirementReadinessCard(result: RetirementResult) {
    val progress = (result.readinessPercent / 100.0).toFloat().coerceIn(0f, 1f)
    val cardColor = if (result.isOnTrack) Color(0x2210B981) else Color(0x22F59E0B)
    val borderColor = if (result.isOnTrack) EmeraldPrimary.copy(alpha = 0.6f) else Color(0xFFF59E0B).copy(alpha = 0.6f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cardColor)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (result.isOnTrack) Icons.Default.CheckCircle else Icons.Default.Warning,
                        contentDescription = null,
                        tint = if (result.isOnTrack) EmeraldLight else Color(0xFFFBBF24),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (result.isOnTrack) "Financial Independence On Track" else "Action Needed: Corpus Shortfall",
                        color = if (result.isOnTrack) EmeraldLight else Color(0xFFFBBF24),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "${String.format("%.1f", result.readinessPercent)}%",
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Linear Progress Indicator
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = if (result.isOnTrack) EmeraldPrimary else Color(0xFFF59E0B),
                trackColor = Color(0x33FFFFFF)
            )

            Text(
                text = if (result.isOnTrack) {
                    "Great news! Your monthly savings of ${CurrencyFormatter.formatInr(result.monthlySavings)} will accumulate ${CurrencyFormatter.formatInr(result.projectedAccumulatedCorpus)}, comfortably surpassing your required corpus of ${CurrencyFormatter.formatInr(result.requiredCorpus)} with a surplus of ${CurrencyFormatter.formatInr(result.corpusGapOrSurplus)}."
                } else {
                    "You have a shortfall of ${CurrencyFormatter.formatInr(kotlin.math.abs(result.corpusGapOrSurplus))}. To achieve 100% retirement readiness, increase your monthly savings from ${CurrencyFormatter.formatInr(result.monthlySavings)} to ${CurrencyFormatter.formatInr(result.suggestedMonthlySavings)} (+${CurrencyFormatter.formatInr(result.additionalMonthlySavingsNeeded)}/mo)."
                },
                color = TextSecondary,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun RetirementMetricRow(
    label: String,
    value: String,
    valueColor: Color,
    isBold: Boolean = false,
    sublabel: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, color = TextSecondary, fontSize = 12.sp)
            if (sublabel != null) {
                Text(text = sublabel, color = TextSecondary.copy(alpha = 0.6f), fontSize = 10.sp)
            }
        }
        Text(
            text = value,
            color = valueColor,
            fontSize = if (isBold) 14.sp else 13.sp,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun RetirementCompositionCard(result: RetirementResult) {
    val totalInvested = result.totalInvested
    val returns = result.wealthGain
    val gap = if (result.isOnTrack) 0.0 else kotlin.math.abs(result.corpusGapOrSurplus)
    val surplus = if (result.isOnTrack) result.corpusGapOrSurplus else 0.0

    val slices = mutableListOf<ChartSlice>()
    if (totalInvested > 0) {
        slices.add(ChartSlice("Principal Saved", totalInvested, Color(0xFF38BDF8)))
    }
    if (returns > 0) {
        slices.add(ChartSlice("Wealth Gained", returns, EmeraldPrimary))
    }
    if (gap > 0) {
        slices.add(ChartSlice("Corpus Shortfall", gap, Color(0xFFF87171)))
    } else if (surplus > 0) {
        slices.add(ChartSlice("Projected Surplus", surplus, LimeAccent))
    }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Corpus Breakdown & Compounding Effect",
                color = LimeAccent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                DonutChart(
                    slices = slices,
                    modifier = Modifier.size(130.dp),
                    strokeWidth = 24.dp
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    slices.forEach { slice ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(slice.color)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = slice.label,
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = CurrencyFormatter.formatInr(slice.value),
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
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
private fun RetirementMilestonesCard(result: RetirementResult) {
    val currentAge = result.currentAge
    val retAge = result.retirementAge

    val step = ((retAge - currentAge) / 4).coerceAtLeast(3)
    val milestoneAges = listOf(
        currentAge + step,
        currentAge + step * 2,
        currentAge + step * 3,
        retAge
    ).filter { it <= retAge }.distinct()

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Retirement Roadmap Checkpoints",
                    color = LimeAccent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Target Milestones",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }

            milestoneAges.forEach { age ->
                val years = age - currentAge
                val pt = result.schedule.find { it.year == years }
                val targetValue = pt?.totalValue ?: (result.requiredCorpus * (years.toDouble() / result.yearsToRetire))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x14FFFFFF))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(if (age == retAge) EmeraldPrimary.copy(alpha = 0.3f) else Color(0x22FFFFFF)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$age",
                                color = if (age == retAge) LimeAccent else TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (age == retAge) "Age $age (Retirement Day)" else "Age $age ($years yrs from now)",
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = if (age == retAge) FontWeight.Bold else FontWeight.Normal
                            )
                            Text(
                                text = if (age == retAge) "Full Corpus Target" else "Accumulation checkpoint",
                                color = TextSecondary,
                                fontSize = 10.sp
                            )
                        }
                    }

                    Text(
                        text = CurrencyFormatter.formatInr(targetValue),
                        color = if (age == retAge) EmeraldPrimary else EmeraldLight,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun RetirementAssetAllocationCard(yearsToRetire: Int) {
    val (equity, debt, gold) = when {
        yearsToRetire > 15 -> Triple(70, 20, 10)
        yearsToRetire > 7 -> Triple(50, 40, 10)
        else -> Triple(30, 60, 10)
    }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Suggested Asset Allocation for Retirement",
                color = LimeAccent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Based on $yearsToRetire years remaining to retirement horizon",
                color = TextSecondary,
                fontSize = 11.sp
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp))
            ) {
                Box(
                    modifier = Modifier
                        .weight(equity.toFloat())
                        .fillMaxHeight()
                        .background(EmeraldPrimary)
                )
                Box(
                    modifier = Modifier
                        .weight(debt.toFloat())
                        .fillMaxHeight()
                        .background(Color(0xFF38BDF8))
                )
                Box(
                    modifier = Modifier
                        .weight(gold.toFloat())
                        .fillMaxHeight()
                        .background(Color(0xFFFBBF24))
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AssetLegendItem("Equity / Mutual Funds", "$equity%", EmeraldPrimary)
                AssetLegendItem("Debt / EPF / FD", "$debt%", Color(0xFF38BDF8))
                AssetLegendItem("Gold / Sovereign", "$gold%", Color(0xFFFBBF24))
            }
        }
    }
}

@Composable
private fun AssetLegendItem(label: String, percent: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Column {
            Text(text = percent, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(text = label, color = TextSecondary, fontSize = 9.sp)
        }
    }
}
