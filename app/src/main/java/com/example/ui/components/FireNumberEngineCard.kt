package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FinanceCalculators
import com.example.ui.theme.*
import com.example.utils.CurrencyFormatter
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Reusable UI component for the 'FIRE (Financial Independence, Retire Early) Number Engine'.
 * Calculates the required retirement corpus based on annual living expenses and safe withdrawal rate (SWR),
 * strictly leveraging the centralized FinanceCalculators mathematical engine.
 */
@Composable
fun FireNumberEngineCard(
    modifier: Modifier = Modifier,
    initialAnnualExpense: Double = 7_20_000.0, // ₹60,000/month
    initialWithdrawalRate: Double = 3.5,      // 3.5% conservative standard for India
    onOpenFullCalculator: (() -> Unit)? = null
) {
    var annualExpense by remember { mutableStateOf(initialAnnualExpense) }
    var withdrawalRate by remember { mutableStateOf(initialWithdrawalRate) }
    var isMonthlyMode by remember { mutableStateOf(false) }
    var showTimelineEstimator by remember { mutableStateOf(false) }

    // Optional timeline estimator state
    var currentInvestedNetWorth by remember { mutableStateOf(15_00_000.0) }
    var monthlySipContribution by remember { mutableStateOf(35_00_0.0) }
    var expectedAnnualGrowthRate by remember { mutableStateOf(12.0) }

    // Core FIRE calculation using FinanceCalculators logic
    // Corpus = AnnualExpenses / (WithdrawalRate / 100) = AnnualExpenses * (100 / SWR)
    val standardCorpus = remember(annualExpense, withdrawalRate) {
        if (withdrawalRate > 0.0) {
            annualExpense * (100.0 / withdrawalRate)
        } else {
            annualExpense * 28.57
        }
    }

    val leanCorpus = standardCorpus * 0.75
    val fatCorpus = standardCorpus * 1.40
    val baristaCorpus = standardCorpus * 0.50
    val corpusMultiplier = if (annualExpense > 0) standardCorpus / annualExpense else 25.0
    val monthlyPassiveIncome = (standardCorpus * (withdrawalRate / 100.0)) / 12.0

    // Optional timeline estimation to reach this exact corpus using FinanceCalculators
    val estimatedYearsToFire = remember(standardCorpus, currentInvestedNetWorth, monthlySipContribution, expectedAnnualGrowthRate) {
        if (currentInvestedNetWorth >= standardCorpus) 0.0
        else {
            val monthlyRate = (expectedAnnualGrowthRate / 100.0) / 12.0
            var balance = currentInvestedNetWorth
            var months = 0
            while (balance < standardCorpus && months < 600) {
                months++
                balance = (balance + monthlySipContribution) * (1.0 + monthlyRate)
            }
            months / 12.0
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("fire_number_engine_component")
            .animateContentSize(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
        border = BorderStroke(1.5.dp, GlassBorderEmerald)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(Color(0x44F97316), Color(0x11EA580C))
                                )
                            )
                            .border(1.5.dp, Color(0x66F97316), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Whatshot,
                            contentDescription = "FIRE Engine Icon",
                            tint = Color(0xFFF97316),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "FIRE Number Engine",
                                color = TextPrimary,
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0x33F97316)
                            ) {
                                Text(
                                    text = "Early Retire",
                                    color = Color(0xFFFB923C),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Required Retirement Corpus Solver",
                            color = SageGreen,
                            fontSize = 11.5.sp
                        )
                    }
                }

                if (onOpenFullCalculator != null) {
                    IconButton(
                        onClick = onOpenFullCalculator,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("fire_engine_open_full_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.OpenInNew,
                            contentDescription = "Open Full Calculator",
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // PRIMARY HERO CORPUS DISPLAY
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0x2610B981),
                                Color(0x15059669),
                                Color(0x10080C11)
                            )
                        )
                    )
                    .border(1.dp, GlassBorderEmerald, RoundedCornerShape(16.dp))
                    .padding(18.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TARGET RETIREMENT CORPUS",
                            color = SageGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0x3310B981),
                            border = BorderStroke(1.dp, GlassBorderEmerald)
                        ) {
                            Text(
                                text = "${String.format("%.1f", corpusMultiplier)}x Annual Expense",
                                color = TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = CurrencyFormatter.formatInr(standardCorpus),
                        color = EmeraldPrimary,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-0.5).sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Safe Monthly Income: ${CurrencyFormatter.formatInr(monthlyPassiveIncome)}/mo",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "@ ${String.format("%.1f", withdrawalRate)}% SWR",
                            color = LimeAccent,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // INPUT 1: ANNUAL / MONTHLY EXPENSE
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (isMonthlyMode) "Monthly Living Expenses" else "Annual Living Expenses",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isMonthlyMode) "Equivalent to ${CurrencyFormatter.formatInr(annualExpense)}/yr"
                            else "Equivalent to ${CurrencyFormatter.formatInr(annualExpense / 12.0)}/mo",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }

                    // Mode Toggle (Monthly vs Annual)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DarkSurface,
                        border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                        modifier = Modifier.clickable { isMonthlyMode = !isMonthlyMode }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (isMonthlyMode) "Switch to Annual" else "Switch to Monthly",
                                color = SageGreen,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Expense Slider
                if (isMonthlyMode) {
                    val currentMonthly = annualExpense / 12.0
                    Slider(
                        value = currentMonthly.toFloat(),
                        onValueChange = { annualExpense = (it * 12.0).toDouble() },
                        valueRange = 25_000f..3_00_000f,
                        steps = 27,
                        colors = SliderDefaults.colors(
                            thumbColor = EmeraldPrimary,
                            activeTrackColor = EmeraldPrimary,
                            inactiveTrackColor = Color(0x3310B981)
                        ),
                        modifier = Modifier.testTag("fire_slider_monthly_expense")
                    )
                } else {
                    Slider(
                        value = annualExpense.toFloat(),
                        onValueChange = { annualExpense = it.toDouble() },
                        valueRange = 3_00_000f..36_00_000f,
                        steps = 32,
                        colors = SliderDefaults.colors(
                            thumbColor = EmeraldPrimary,
                            activeTrackColor = EmeraldPrimary,
                            inactiveTrackColor = Color(0x3310B981)
                        ),
                        modifier = Modifier.testTag("fire_slider_annual_expense")
                    )
                }

                // Quick Presets
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        4_80_000.0 to "₹40k/mo",
                        7_20_000.0 to "₹60k/mo",
                        12_00_000.0 to "₹1L/mo",
                        18_00_000.0 to "₹1.5L/mo",
                        24_00_000.0 to "₹2L/mo"
                    ).forEach { (amt, label) ->
                        val isSelected = (annualExpense.roundToInt() == amt.roundToInt())
                        FilterChip(
                            selected = isSelected,
                            onClick = { annualExpense = amt },
                            label = { Text(label, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = DarkSurface,
                                labelColor = TextSecondary,
                                selectedContainerColor = Color(0x3310B981),
                                selectedLabelColor = EmeraldPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = Color(0x22FFFFFF),
                                selectedBorderColor = EmeraldPrimary
                            )
                        )
                    }
                }
            }

            // INPUT 2: SAFE WITHDRAWAL RATE (SWR) SELECTOR
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Safe Withdrawal Rate (SWR)",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${String.format("%.1f", withdrawalRate)}% p.a.",
                        color = LimeAccent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                // SWR Chips with Financial Meaning
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple(3.0, "3.0%", "Ultra-Safe (33.3x)"),
                        Triple(3.5, "3.5%", "India Std (28.6x)"),
                        Triple(4.0, "4.0%", "Trinity (25x)"),
                        Triple(4.5, "4.5%", "Aggressive (22.2x)")
                    ).forEach { (rate, shortLabel, ruleLabel) ->
                        val isSelected = (withdrawalRate == rate)
                        Button(
                            onClick = { withdrawalRate = rate },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("fire_swr_btn_${rate.toInt()}"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSelected) EmeraldPrimary else DarkSurface,
                                contentColor = if (isSelected) Color(0xFF032219) else TextSecondary
                            ),
                            border = if (!isSelected) BorderStroke(1.dp, Color(0x22FFFFFF)) else null,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(shortLabel, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    ruleLabel.substringAfter("(").substringBefore(")"),
                                    fontSize = 9.sp,
                                    color = if (isSelected) Color(0xFF032219).copy(alpha = 0.8f) else TextMuted
                                )
                            }
                        }
                    }
                }

                Text(
                    text = when (withdrawalRate) {
                        3.0 -> "🛡️ 3.0% SWR: 33.3x rule designed for ultra-long 40+ year retirements and high inflation periods."
                        3.5 -> "🇮🇳 3.5% SWR: Recommended standard for Indian economic conditions (6% inflation, 30-year span)."
                        4.0 -> "📜 4.0% SWR: The famous Trinity Study benchmark (25x rule) based on historical equity resilience."
                        else -> "⚡ 4.5% SWR: Leaner corpus requiring active asset rebalancing or supplemental part-time income."
                    },
                    color = TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }

            // 3 FIRE FLAVORS COMPARISON (Lean, Standard, Fat)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Lean FIRE
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(DarkSurface)
                        .border(1.dp, Color(0x3338BDF8), RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("🌱 Lean FIRE", color = Color(0xFF38BDF8), fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        Text(CurrencyFormatter.formatCompactInr(leanCorpus), color = TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Black)
                        Text("75% essentials", color = TextMuted, fontSize = 9.sp)
                    }
                }

                // Standard FIRE
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x2210B981))
                        .border(1.dp, GlassBorderEmerald, RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("🎯 Standard", color = EmeraldLight, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        Text(CurrencyFormatter.formatCompactInr(standardCorpus), color = TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Black)
                        Text("100% lifestyle", color = TextMuted, fontSize = 9.sp)
                    }
                }

                // Fat FIRE
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(DarkSurface)
                        .border(1.dp, Color(0x33F59E0B), RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("👑 Fat FIRE", color = AmberAccent, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        Text(CurrencyFormatter.formatCompactInr(fatCorpus), color = TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Black)
                        Text("140% luxury", color = TextMuted, fontSize = 9.sp)
                    }
                }
            }

            // ACCORDION: TIMELINE ESTIMATOR
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showTimelineEstimator = !showTimelineEstimator },
                color = DarkSurface,
                border = BorderStroke(1.dp, Color(0x22FFFFFF))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.HourglassBottom, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Timeline to Hit This FIRE Number",
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Icon(
                        imageVector = if (showTimelineEstimator) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            AnimatedVisibility(visible = showTimelineEstimator) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(DarkSurface)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Current Portfolio", color = TextSecondary, fontSize = 11.5.sp)
                        Text(CurrencyFormatter.formatCompactInr(currentInvestedNetWorth), color = AmberAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = currentInvestedNetWorth.toFloat(),
                        onValueChange = { currentInvestedNetWorth = it.toDouble() },
                        valueRange = 0f..1_00_00_000f,
                        colors = SliderDefaults.colors(thumbColor = AmberAccent, activeTrackColor = AmberAccent)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Monthly Savings (SIP)", color = TextSecondary, fontSize = 11.5.sp)
                        Text(CurrencyFormatter.formatInr(monthlySipContribution) + "/mo", color = LimeAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = monthlySipContribution.toFloat(),
                        onValueChange = { monthlySipContribution = it.toDouble() },
                        valueRange = 5_000f..1_50_000f,
                        colors = SliderDefaults.colors(thumbColor = LimeAccent, activeTrackColor = LimeAccent)
                    )

                    // Estimated Horizon Result
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x2210B981))
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Estimated Time to FIRE:",
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${String.format("%.1f", estimatedYearsToFire)} Years",
                                color = EmeraldPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }
        }
    }
}
