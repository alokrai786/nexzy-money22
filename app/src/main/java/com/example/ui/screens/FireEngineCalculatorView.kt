package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import com.example.data.local.AppDatabase
import com.example.data.repository.SavedCalculationPlanRepository
import kotlinx.coroutines.launch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FinanceCalculators
import com.example.model.FireResult
import com.example.ui.components.DownloadReportDialog
import com.example.ui.components.FinancialResultActionsRow
import com.example.ui.components.GlassCard
import com.example.ui.theme.*
import com.example.utils.CurrencyFormatter
import com.example.utils.PdfReportData
import com.example.utils.PdfReportItem
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun FireEngineCalculatorView(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // Core User Inputs
    var currentAge by remember { mutableStateOf(30) }
    var targetFireAge by remember { mutableStateOf(45) }
    var monthlyExpense by remember { mutableStateOf(60_000.0) }
    var currentNetWorth by remember { mutableStateOf(15_00_000.0) }
    var monthlySavings by remember { mutableStateOf(40_000.0) }

    // Advanced Economic Inputs
    var showAdvancedSettings by remember { mutableStateOf(false) }
    var safeWithdrawalRate by remember { mutableStateOf(3.5) } // Standard for Indian inflation
    var inflationRate by remember { mutableStateOf(6.0) }
    var expectedReturn by remember { mutableStateOf(12.0) }
    var showPdfReportDialog by remember { mutableStateOf(false) }
    var showSavePlanDialog by remember { mutableStateOf(false) }
    var planTitleInput by remember { mutableStateOf("") }
    var planNotesInput by remember { mutableStateOf("") }

    val coroutineScope = rememberCoroutineScope()
    val database = remember { AppDatabase.getInstance(context) }
    val planRepository = remember { SavedCalculationPlanRepository(database.savedCalculationPlanDao()) }

    val effectiveTargetAge = max(currentAge + 1, targetFireAge)

    val fireResult: FireResult = remember(
        currentAge,
        effectiveTargetAge,
        monthlyExpense,
        currentNetWorth,
        monthlySavings,
        safeWithdrawalRate,
        inflationRate,
        expectedReturn
    ) {
        FinanceCalculators.calculateFireEngine(
            currentAge = currentAge,
            targetFireAge = effectiveTargetAge,
            monthlyExpense = monthlyExpense,
            currentInvestedCorpus = currentNetWorth,
            monthlySavings = monthlySavings,
            safeWithdrawalRatePercent = safeWithdrawalRate,
            inflationRatePercent = inflationRate,
            preRetirementReturnPercent = expectedReturn
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("fire_engine_calculator_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // TOP INTRO CARD
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = DarkSurfaceElevated,
            border = BorderStroke(1.dp, GlassBorderEmerald)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0x3310B981))
                            .border(1.dp, GlassBorderEmerald, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Whatshot,
                            contentDescription = null,
                            tint = Color(0xFFF97316),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "FIRE Number Engine",
                            color = TextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Financial Independence, Retire Early",
                            color = SageGreen,
                            fontSize = 11.5.sp
                        )
                    }
                }
                Text(
                    text = "Calculate your exact FIRE corpus across Lean, Standard, and Fat FIRE milestones. Uses Trinity-rule 3.5% SWR adjusted for Indian inflation, predicting your debt-free early retirement horizon.",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }
        }

        // INPUT SECTION 1: AGES & TIMELINE
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = DarkSurface,
            border = BorderStroke(1.dp, GlassBorderEmerald)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Age & Timeline Parameters",
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Current Age
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Current Age: $currentAge yrs",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Slider(
                            value = currentAge.toFloat(),
                            onValueChange = {
                                currentAge = it.roundToInt()
                                if (targetFireAge <= currentAge) {
                                    targetFireAge = currentAge + 5
                                }
                            },
                            valueRange = 18f..60f,
                            steps = 41,
                            colors = SliderDefaults.colors(
                                thumbColor = EmeraldPrimary,
                                activeTrackColor = EmeraldPrimary
                            ),
                            modifier = Modifier.testTag("slider_current_age")
                        )
                    }

                    // Target FIRE Age
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Target FIRE Age: $effectiveTargetAge yrs",
                            color = LimeAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Slider(
                            value = effectiveTargetAge.toFloat(),
                            onValueChange = { targetFireAge = it.roundToInt() },
                            valueRange = (currentAge + 1).toFloat()..65f,
                            steps = max(0, 65 - (currentAge + 1) - 1),
                            colors = SliderDefaults.colors(
                                thumbColor = LimeAccent,
                                activeTrackColor = LimeAccent
                            ),
                            modifier = Modifier.testTag("slider_target_fire_age")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Years to Target: ${effectiveTargetAge - currentAge} years left",
                        color = SageGreen,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Earliest achievable: ${fireResult.projectedFireAge} yrs",
                        color = AmberAccent,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // INPUT SECTION 2: MONTHLY EXPENSES
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = DarkSurface,
            border = BorderStroke(1.dp, GlassBorderEmerald)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Monthly Living Expenses (Today)",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Annual: ${CurrencyFormatter.formatInr(monthlyExpense * 12)}/yr",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }
                    Text(
                        text = CurrencyFormatter.formatInr(monthlyExpense),
                        color = EmeraldPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                Slider(
                    value = monthlyExpense.toFloat(),
                    onValueChange = { monthlyExpense = it.toDouble() },
                    valueRange = 20_000f..3_00_000f,
                    steps = 27,
                    colors = SliderDefaults.colors(
                        thumbColor = EmeraldPrimary,
                        activeTrackColor = EmeraldPrimary
                    ),
                    modifier = Modifier.testTag("slider_monthly_expense")
                )

                // Quick Expense Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(30_000.0, 50_000.0, 75_000.0, 1_00_000.0, 1_50_000.0).forEach { expense ->
                        val isSelected = (monthlyExpense == expense)
                        FilterChip(
                            selected = isSelected,
                            onClick = { monthlyExpense = expense },
                            label = {
                                Text(
                                    text = CurrencyFormatter.formatCompactInr(expense),
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = DarkSurfaceElevated,
                                labelColor = TextSecondary,
                                selectedContainerColor = Color(0x3310B981),
                                selectedLabelColor = EmeraldPrimary
                            )
                        )
                    }
                }
            }
        }

        // INPUT SECTION 3: CURRENT INVESTMENTS & MONTHLY SIP
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = DarkSurface,
            border = BorderStroke(1.dp, GlassBorderEmerald)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Existing Net Worth
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Current Invested Portfolio", color = TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        Text(CurrencyFormatter.formatInr(currentNetWorth), color = AmberAccent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = currentNetWorth.toFloat(),
                        onValueChange = { currentNetWorth = it.toDouble() },
                        valueRange = 0f..2_00_00_000f,
                        steps = 39,
                        colors = SliderDefaults.colors(
                            thumbColor = AmberAccent,
                            activeTrackColor = AmberAccent
                        ),
                        modifier = Modifier.testTag("slider_current_networth")
                    )
                }

                // Monthly Savings Allocation
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Monthly Savings & Investment (SIP)", color = TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        Text(CurrencyFormatter.formatInr(monthlySavings) + "/mo", color = LimeAccent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = monthlySavings.toFloat(),
                        onValueChange = { monthlySavings = it.toDouble() },
                        valueRange = 5_000f..2_00_000f,
                        steps = 38,
                        colors = SliderDefaults.colors(
                            thumbColor = LimeAccent,
                            activeTrackColor = LimeAccent
                        ),
                        modifier = Modifier.testTag("slider_monthly_savings")
                    )
                }
            }
        }

        // INPUT SECTION 4: ADVANCED SETTINGS (EXPANDABLE)
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = DarkSurface,
            border = BorderStroke(1.dp, GlassBorderEmerald)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showAdvancedSettings = !showAdvancedSettings },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Economic Assumptions (SWR, Inflation & Returns)",
                        color = TextPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = if (showAdvancedSettings) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "Toggle Settings",
                        tint = EmeraldPrimary
                    )
                }

                AnimatedVisibility(visible = showAdvancedSettings) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // SWR
                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Safe Withdrawal Rate (SWR)", color = TextSecondary, fontSize = 11.5.sp)
                                Text("${String.format("%.1f", safeWithdrawalRate)}%", color = TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = safeWithdrawalRate.toFloat(),
                                onValueChange = { safeWithdrawalRate = (it * 10).roundToInt() / 10.0 },
                                valueRange = 2.5f..5.0f,
                                steps = 24,
                                colors = SliderDefaults.colors(thumbColor = EmeraldPrimary, activeTrackColor = EmeraldPrimary)
                            )
                        }

                        // Inflation
                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Assumed Inflation Rate", color = TextSecondary, fontSize = 11.5.sp)
                                Text("${String.format("%.1f", inflationRate)}%", color = TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = inflationRate.toFloat(),
                                onValueChange = { inflationRate = (it * 10).roundToInt() / 10.0 },
                                valueRange = 4.0f..9.0f,
                                steps = 24,
                                colors = SliderDefaults.colors(thumbColor = EmeraldPrimary, activeTrackColor = EmeraldPrimary)
                            )
                        }

                        // Return Rate
                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Pre-Retirement Investment Growth", color = TextSecondary, fontSize = 11.5.sp)
                                Text("${String.format("%.1f", expectedReturn)}%", color = TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = expectedReturn.toFloat(),
                                onValueChange = { expectedReturn = (it * 10).roundToInt() / 10.0 },
                                valueRange = 8.0f..16.0f,
                                steps = 15,
                                colors = SliderDefaults.colors(thumbColor = EmeraldPrimary, activeTrackColor = EmeraldPrimary)
                            )
                        }
                    }
                }
            }
        }

        // =========================================================
        // PRIMARY FIRE READINESS HERO CARD
        // =========================================================
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("fire_readiness_hero_card"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
            border = BorderStroke(1.5.dp, GlassBorderEmerald)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Standard FIRE Target Corpus",
                            color = SageGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = CurrencyFormatter.formatInr(fireResult.standardFireCorpus),
                            color = EmeraldPrimary,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    // Readiness Badge
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (fireResult.readinessPercent >= 100) EmeraldPrimary else Color(0x3310B981),
                        border = BorderStroke(1.dp, GlassBorderEmerald)
                    ) {
                        Text(
                            text = "${fireResult.readinessPercent}% Ready",
                            color = if (fireResult.readinessPercent >= 100) Color(0xFF032219) else TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                // Progress Bar
                LinearProgressIndicator(
                    progress = { (fireResult.readinessPercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = EmeraldPrimary,
                    trackColor = Color(0x3310B981)
                )

                // Sub-metrics
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Projected FIRE Age", color = TextMuted, fontSize = 10.5.sp)
                        Text("${fireResult.projectedFireAge} yrs", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Years to Financial Freedom", color = TextMuted, fontSize = 10.5.sp)
                        Text("${String.format("%.1f", fireResult.yearsToFire)} yrs", color = LimeAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Required Monthly SIP", color = TextMuted, fontSize = 10.5.sp)
                        Text(CurrencyFormatter.formatCompactInr(fireResult.requiredMonthlySavings), color = AmberAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // =========================================================
        // 4 FIRE FLAVORS (Lean, Standard, Fat, Barista)
        // =========================================================
        Text(
            text = "4 FIRE Milestone Corridors",
            color = TextPrimary,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Lean FIRE
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
                border = BorderStroke(1.dp, Color(0x3338BDF8))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("🌱 Lean FIRE", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                    Text(CurrencyFormatter.formatCompactInr(fireResult.leanFireCorpus), color = TextPrimary, fontWeight = FontWeight.Black, fontSize = 15.sp)
                    Text("75% essential expenses", color = TextMuted, fontSize = 9.5.sp)
                }
            }

            // Standard FIRE
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
                border = BorderStroke(1.dp, GlassBorderEmerald)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("🎯 Standard FIRE", color = EmeraldLight, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                    Text(CurrencyFormatter.formatCompactInr(fireResult.standardFireCorpus), color = TextPrimary, fontWeight = FontWeight.Black, fontSize = 15.sp)
                    Text("100% current lifestyle", color = TextMuted, fontSize = 9.5.sp)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Fat FIRE
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
                border = BorderStroke(1.dp, Color(0x33F59E0B))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("👑 Fat FIRE", color = AmberAccent, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                    Text(CurrencyFormatter.formatCompactInr(fireResult.fatFireCorpus), color = TextPrimary, fontWeight = FontWeight.Black, fontSize = 15.sp)
                    Text("140% luxury buffer", color = TextMuted, fontSize = 9.5.sp)
                }
            }

            // Barista FIRE
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
                border = BorderStroke(1.dp, Color(0x33A3E635))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("☕ Barista FIRE", color = LimeAccent, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                    Text(CurrencyFormatter.formatCompactInr(fireResult.baristaFireCorpus), color = TextPrimary, fontWeight = FontWeight.Black, fontSize = 15.sp)
                    Text("50% passive + part-time", color = TextMuted, fontSize = 9.5.sp)
                }
            }
        }

        // STRATEGIC ADVICE
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0x1A10B981)),
            border = BorderStroke(1.dp, Color(0x3310B981))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(Icons.Default.Shield, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "3-Year Cash Bucket Strategy",
                        color = EmeraldPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Keep 3 years of living expenses in Arbitrage/Liquid funds post-FIRE so you never need to sell equities in a market crash. The remaining 22+ years of corpus can stay invested in index mutual funds compounding ahead of inflation.",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }
            }
        }

        // ACTION BUTTONS: SHARE & EXPORT PDF
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // PDF Export
            Button(
                onClick = { showPdfReportDialog = true },
                modifier = Modifier
                    .weight(1f)
                    .testTag("fire_export_pdf_btn"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0x2210B981),
                    contentColor = EmeraldLight
                ),
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.5f))
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Export PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            // Save Scenario to Room
            Button(
                onClick = {
                    planTitleInput = "FIRE Plan (Target Age $effectiveTargetAge)"
                    showSavePlanDialog = true
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("fire_save_scenario_btn"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0x33F59E0B),
                    contentColor = AmberAccent
                ),
                border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.5f))
            ) {
                Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save Plan", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            // Share Action
            Button(
                onClick = {
                    val shareText = """
                        🔥 My FIRE Number Projection (NexzyMoney):
                        • Current Age: $currentAge | Target FIRE Age: $effectiveTargetAge
                        • Standard FIRE Target: ${CurrencyFormatter.formatInr(fireResult.standardFireCorpus)}
                        • Lean FIRE Target: ${CurrencyFormatter.formatInr(fireResult.leanFireCorpus)}
                        • Fat FIRE Target: ${CurrencyFormatter.formatInr(fireResult.fatFireCorpus)}
                        • Readiness: ${fireResult.readinessPercent}% completed
                        • Projected FIRE Age: ${fireResult.projectedFireAge} yrs
                    """.trimIndent()
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        putExtra(Intent.EXTRA_TEXT, shareText)
                        type = "text/plain"
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "Share FIRE Projection"))
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("fire_share_plan_btn"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = Color(0xFF032219)
                )
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Share Plan", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Standardized Financial Result Actions (PDF, WhatsApp Share, Milestone Card, Ask Gemini)
        FinancialResultActionsRow(
            calculatorTitle = "FIRE & Early Retirement Engine",
            category = "Career & Financial Independence",
            goalStatement = "My goal: Reach Financial Independence by age $effectiveTargetAge.",
            metrics = listOf(
                "Standard FIRE" to CurrencyFormatter.formatInr(fireResult.standardFireCorpus),
                "Lean FIRE" to CurrencyFormatter.formatInr(fireResult.leanFireCorpus),
                "Current Savings" to CurrencyFormatter.formatInr(currentNetWorth),
                "Monthly Savings" to CurrencyFormatter.formatInr(monthlySavings)
            ),
            planSummaryText = "Current Age: $currentAge, Target Age: $effectiveTargetAge, Standard FIRE Corpus: ${CurrencyFormatter.formatInr(fireResult.standardFireCorpus)}, Current Savings: ${CurrencyFormatter.formatInr(currentNetWorth)}, Monthly Savings: ${CurrencyFormatter.formatInr(monthlySavings)}, Readiness: ${fireResult.readinessPercent}%."
        )
    }

    // Save Scenario Dialog
    if (showSavePlanDialog) {
        AlertDialog(
            onDismissRequest = { showSavePlanDialog = false },
            title = { Text("Save FIRE Scenario", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Save this calculation run to local storage for offline comparison in 'Saved Plans'.",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    OutlinedTextField(
                        value = planTitleInput,
                        onValueChange = { planTitleInput = it },
                        label = { Text("Plan Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_save_fire_plan_title"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldPrimary,
                            unfocusedBorderColor = Color(0x33FFFFFF)
                        )
                    )
                    OutlinedTextField(
                        value = planNotesInput,
                        onValueChange = { planNotesInput = it },
                        label = { Text("Notes (Optional)") },
                        modifier = Modifier.fillMaxWidth().testTag("input_save_fire_plan_notes"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldPrimary,
                            unfocusedBorderColor = Color(0x33FFFFFF)
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            planRepository.saveFirePlan(
                                title = planTitleInput,
                                currentAge = currentAge,
                                targetFireAge = effectiveTargetAge,
                                monthlyExpense = monthlyExpense,
                                currentNetWorth = currentNetWorth,
                                monthlySavings = monthlySavings,
                                safeWithdrawalRate = safeWithdrawalRate,
                                fireResult = fireResult,
                                userNotes = planNotesInput.ifBlank { null }
                            )
                            showSavePlanDialog = false
                            Toast.makeText(context, "FIRE Plan saved locally to Saved Plans!", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color(0xFF032219))
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSavePlanDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            containerColor = DarkSurfaceElevated
        )
    }

    // PDF Dialog
    if (showPdfReportDialog) {
        DownloadReportDialog(
            calculatorTitle = "FIRE Number Engine",
            category = "Career & Goals",
            onDismiss = { showPdfReportDialog = false },
            buildReportData = { email, mobile ->
                PdfReportData(
                    calculatorTitle = "FIRE Number Engine & Early Retirement Plan",
                    category = "Career & Goals",
                    userEmail = email,
                    userMobile = mobile,
                    summaryMetrics = listOf(
                        PdfReportItem("Current Age", "$currentAge yrs"),
                        PdfReportItem("Target Early Retirement Age", "$effectiveTargetAge yrs"),
                        PdfReportItem("Current Monthly Expense", CurrencyFormatter.formatInr(monthlyExpense)),
                        PdfReportItem("Current Invested Corpus", CurrencyFormatter.formatInr(currentNetWorth)),
                        PdfReportItem("Monthly Investment Allocation", CurrencyFormatter.formatInr(monthlySavings)),
                        PdfReportItem("Safe Withdrawal Rate (SWR)", "$safeWithdrawalRate%"),
                        PdfReportItem("Lean FIRE Target", CurrencyFormatter.formatInr(fireResult.leanFireCorpus)),
                        PdfReportItem("Standard FIRE Target", CurrencyFormatter.formatInr(fireResult.standardFireCorpus), isHighlight = true),
                        PdfReportItem("Fat FIRE Target", CurrencyFormatter.formatInr(fireResult.fatFireCorpus)),
                        PdfReportItem("Barista FIRE Target", CurrencyFormatter.formatInr(fireResult.baristaFireCorpus)),
                        PdfReportItem("Readiness Ratio", "${fireResult.readinessPercent}%", isHighlight = true),
                        PdfReportItem("Projected FIRE Age", "${fireResult.projectedFireAge} yrs"),
                        PdfReportItem("Required Monthly SIP to Hit Age $effectiveTargetAge", CurrencyFormatter.formatInr(fireResult.requiredMonthlySavings))
                    ),
                    additionalNotes = listOf(
                        "Calculated based on 3.5% SWR (Trinity Study adapted for Indian inflation & equity risk).",
                        "Recommended post-FIRE buffer: 3 years in liquid/arbitrage funds."
                    )
                )
            }
        )
    }
}
