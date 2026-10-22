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
import com.example.model.LoanSwitchResult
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
fun LoanSwitchCalculatorView(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // Core Loan Switch Inputs
    var outstandingPrincipal by remember { mutableStateOf(45_00_000.0) }
    var remainingTenureYears by remember { mutableStateOf(15) }
    var currentRatePercent by remember { mutableStateOf(9.25) }
    var newRatePercent by remember { mutableStateOf(8.35) }

    // Switching Cost Parameters
    var showAdvancedCostSettings by remember { mutableStateOf(false) }
    var processingFeePercent by remember { mutableStateOf(0.40) }
    var legalAndModCharges by remember { mutableStateOf(5000.0) }
    var foreclosureFeePercent by remember { mutableStateOf(0.0) }
    var includeGstOnProcessingFee by remember { mutableStateOf(true) }

    // Strategy Selection: 0 = Lower EMI, 1 = Reduce Tenure
    var selectedStrategyTab by remember { mutableStateOf(0) }

    var showPdfReportDialog by remember { mutableStateOf(false) }
    var showSavePlanDialog by remember { mutableStateOf(false) }
    var planTitleInput by remember { mutableStateOf("") }
    var planNotesInput by remember { mutableStateOf("") }

    val coroutineScope = rememberCoroutineScope()
    val database = remember { AppDatabase.getInstance(context) }
    val planRepository = remember { SavedCalculationPlanRepository(database.savedCalculationPlanDao()) }

    val remainingMonths = remainingTenureYears * 12

    val switchResult: LoanSwitchResult = remember(
        outstandingPrincipal,
        remainingMonths,
        currentRatePercent,
        newRatePercent,
        processingFeePercent,
        legalAndModCharges,
        foreclosureFeePercent,
        includeGstOnProcessingFee
    ) {
        FinanceCalculators.calculateLoanSwitch(
            outstandingPrincipal = outstandingPrincipal,
            remainingTenureMonths = remainingMonths,
            currentRatePercent = currentRatePercent,
            newRatePercent = newRatePercent,
            processingFeePercent = processingFeePercent,
            legalAndStampCharges = legalAndModCharges,
            foreclosureFeePercent = foreclosureFeePercent,
            includeGstOnProcessingFee = includeGstOnProcessingFee
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("loan_switch_calculator_screen"),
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
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Loan Switch & Balance Transfer",
                            color = TextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Evaluate Home & Personal Loan Refinancing ROI",
                            color = SageGreen,
                            fontSize = 11.5.sp
                        )
                    }
                }
                Text(
                    text = "A balance transfer to a lower interest rate bank can save several lakhs. However, processing fees, MOD charges, and stamp duty reduce your net benefit. This engine calculates your true net savings and breakeven horizon.",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }
        }

        // INPUT SECTION 1: OUTSTANDING LOAN BALANCE
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = DarkSurface,
            border = BorderStroke(1.dp, GlassBorderEmerald)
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
                    Column {
                        Text(
                            text = "Outstanding Loan Principal",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Current balance to be transferred",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }
                    Text(
                        text = CurrencyFormatter.formatInr(outstandingPrincipal),
                        color = EmeraldPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                Slider(
                    value = outstandingPrincipal.toFloat(),
                    onValueChange = { outstandingPrincipal = it.toDouble() },
                    valueRange = 5_00_000f..2_00_00_000f,
                    steps = 38,
                    colors = SliderDefaults.colors(
                        thumbColor = EmeraldPrimary,
                        activeTrackColor = EmeraldPrimary,
                        inactiveTrackColor = Color(0x3310B981)
                    ),
                    modifier = Modifier.testTag("slider_loan_principal")
                )

                // Quick Presets
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(15_00_000.0, 30_00_000.0, 50_00_000.0, 75_00_000.0, 1_00_00_000.0).forEach { amount ->
                        val isSelected = (outstandingPrincipal == amount)
                        FilterChip(
                            selected = isSelected,
                            onClick = { outstandingPrincipal = amount },
                            label = {
                                Text(
                                    text = CurrencyFormatter.formatCompactInr(amount),
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = DarkSurfaceElevated,
                                labelColor = TextSecondary,
                                selectedContainerColor = Color(0x3310B981),
                                selectedLabelColor = EmeraldPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = Color(0x33FFFFFF),
                                selectedBorderColor = EmeraldPrimary
                            ),
                            modifier = Modifier.testTag("chip_principal_${amount.toLong()}")
                        )
                    }
                }
            }
        }

        // INPUT SECTION 2: REMAINING TENURE
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = DarkSurface,
            border = BorderStroke(1.dp, GlassBorderEmerald)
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
                    Column {
                        Text(
                            text = "Remaining Tenure",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${remainingTenureYears * 12} EMIs remaining",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }
                    Text(
                        text = "$remainingTenureYears Years",
                        color = LimeAccent,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                Slider(
                    value = remainingTenureYears.toFloat(),
                    onValueChange = { remainingTenureYears = it.roundToInt() },
                    valueRange = 1f..30f,
                    steps = 28,
                    colors = SliderDefaults.colors(
                        thumbColor = LimeAccent,
                        activeTrackColor = LimeAccent,
                        inactiveTrackColor = Color(0x33A3E635)
                    ),
                    modifier = Modifier.testTag("slider_loan_tenure")
                )

                // Quick Tenure Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(5, 10, 15, 20, 25).forEach { yrs ->
                        val isSelected = remainingTenureYears == yrs
                        Button(
                            onClick = { remainingTenureYears = yrs },
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSelected) LimeAccent else DarkSurfaceElevated,
                                contentColor = if (isSelected) Color(0xFF1E293B) else TextSecondary
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("$yrs Y", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // INPUT SECTION 3: INTEREST RATES COMPARISON
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = DarkSurface,
            border = BorderStroke(1.dp, GlassBorderEmerald)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Interest Rate Comparison",
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Current Bank Rate
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Current Bank", color = TextSecondary, fontSize = 11.5.sp)
                            Text(
                                text = "${String.format("%.2f", currentRatePercent)}%",
                                color = Color(0xFFF87171),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = currentRatePercent.toFloat(),
                            onValueChange = { currentRatePercent = (it * 100).roundToInt() / 100.0 },
                            valueRange = 7.0f..15.0f,
                            steps = 79,
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFFF87171),
                                activeTrackColor = Color(0xFFF87171)
                            ),
                            modifier = Modifier.testTag("slider_current_rate")
                        )
                    }

                    // New Bank Rate
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("New Bank Offer", color = SageGreen, fontSize = 11.5.sp)
                            Text(
                                text = "${String.format("%.2f", newRatePercent)}%",
                                color = EmeraldPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = newRatePercent.toFloat(),
                            onValueChange = { newRatePercent = (it * 100).roundToInt() / 100.0 },
                            valueRange = 6.5f..13.0f,
                            steps = 64,
                            colors = SliderDefaults.colors(
                                thumbColor = EmeraldPrimary,
                                activeTrackColor = EmeraldPrimary
                            ),
                            modifier = Modifier.testTag("slider_new_rate")
                        )
                    }
                }

                // Rate Spread Highlight
                val rateDifference = max(0.0, currentRatePercent - newRatePercent)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0x2210B981))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Rate Reduction Spread:",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "▼ ${String.format("%.2f", rateDifference)}% p.a. ( ${(rateDifference * 100).roundToInt()} bps)",
                        color = if (rateDifference > 0.0) EmeraldPrimary else TextSecondary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // INPUT SECTION 4: SWITCHING COSTS & FEES (EXPANDABLE)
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showAdvancedCostSettings = !showAdvancedCostSettings },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Switching Costs & Processing Charges",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Total estimated switching cost: ${CurrencyFormatter.formatInr(switchResult.totalSwitchingCost)}",
                            color = if (switchResult.totalSwitchingCost > 0) AmberAccent else TextMuted,
                            fontSize = 11.5.sp
                        )
                    }
                    Icon(
                        imageVector = if (showAdvancedCostSettings) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "Toggle Fees",
                        tint = EmeraldPrimary
                    )
                }

                AnimatedVisibility(visible = showAdvancedCostSettings) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Processing Fee %
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("New Bank Processing Fee", color = TextSecondary, fontSize = 11.5.sp)
                                Text(
                                    "${String.format("%.2f", processingFeePercent)}% (${CurrencyFormatter.formatInr(switchResult.processingFeeCost)})",
                                    color = TextPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Slider(
                                value = processingFeePercent.toFloat(),
                                onValueChange = { processingFeePercent = (it * 100).roundToInt() / 100.0 },
                                valueRange = 0.0f..1.5f,
                                steps = 14,
                                colors = SliderDefaults.colors(
                                    thumbColor = AmberAccent,
                                    activeTrackColor = AmberAccent
                                ),
                                modifier = Modifier.testTag("slider_processing_fee")
                            )
                        }

                        // Legal, MOD, Valuation Charges
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Legal, Valuation & MODTD Stamp Charges", color = TextSecondary, fontSize = 11.5.sp)
                                Text(
                                    CurrencyFormatter.formatInr(legalAndModCharges),
                                    color = TextPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Slider(
                                value = legalAndModCharges.toFloat(),
                                onValueChange = { legalAndModCharges = it.toDouble() },
                                valueRange = 0f..25000f,
                                steps = 24,
                                colors = SliderDefaults.colors(
                                    thumbColor = AmberAccent,
                                    activeTrackColor = AmberAccent
                                ),
                                modifier = Modifier.testTag("slider_legal_charges")
                            )
                        }

                        // GST Checkbox
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = includeGstOnProcessingFee,
                                onCheckedChange = { includeGstOnProcessingFee = it },
                                colors = CheckboxDefaults.colors(checkedColor = EmeraldPrimary)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Include 18% GST on Processing Fees",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // =========================================================
        // PRIMARY DECISION ENGINE BANNER
        // =========================================================
        val recommendationColor = when {
            switchResult.isSwitchRecommended && switchResult.netLifetimeSavings > 1_00_000.0 -> EmeraldPrimary
            switchResult.isSwitchRecommended -> SageGreen
            switchResult.netLifetimeSavings > 0.0 -> AmberAccent
            else -> Color(0xFFEF4444)
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("loan_switch_recommendation_banner"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
            border = BorderStroke(1.5.dp, recommendationColor.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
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
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(recommendationColor.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (switchResult.isSwitchRecommended) Icons.Default.CheckCircle else Icons.Default.Info,
                                contentDescription = null,
                                tint = recommendationColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = if (switchResult.isSwitchRecommended) "SWITCH RECOMMENDED" else "SWITCH WITH CAUTION",
                            color = recommendationColor,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp
                        )
                    }

                    // Breakeven Pill
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0x3310B981),
                        border = BorderStroke(1.dp, GlassBorderEmerald)
                    ) {
                        Text(
                            text = if (switchResult.breakevenMonths < 999) "Breakeven: ${switchResult.breakevenMonths} Mo" else "No Breakeven",
                            color = TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Text(
                    text = switchResult.recommendationSummary,
                    color = TextPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 19.sp
                )
            }
        }

        // 4 KEY METRIC CARDS
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Net Lifetime Savings
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
                border = BorderStroke(1.dp, GlassBorderEmerald)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Net Lifetime Savings", color = SageGreen, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = CurrencyFormatter.formatCompactInr(switchResult.netLifetimeSavings),
                        color = if (switchResult.netLifetimeSavings >= 0) EmeraldPrimary else Color(0xFFEF4444),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text("After upfront fees", color = TextMuted, fontSize = 10.sp)
                }
            }

            // Monthly EMI Savings
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
                border = BorderStroke(1.dp, Color(0x33A3E635))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Monthly EMI Saved", color = LimeAccent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = CurrencyFormatter.formatInr(switchResult.monthlyEmiSavings) + "/mo",
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text("Immediate cash relief", color = TextMuted, fontSize = 10.sp)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Gross Interest Savings
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
                border = BorderStroke(1.dp, Color(0x33FFFFFF))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Gross Interest Cut", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = CurrencyFormatter.formatCompactInr(switchResult.grossInterestSavings),
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text("Pure interest avoided", color = TextMuted, fontSize = 10.sp)
                }
            }

            // Upfront Switching Cost
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
                border = BorderStroke(1.dp, Color(0x33F59E0B))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Total Switching Cost", color = AmberAccent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = CurrencyFormatter.formatInr(switchResult.totalSwitchingCost),
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text("Fees + MOD + GST", color = TextMuted, fontSize = 10.sp)
                }
            }
        }

        // =========================================================
        // REFINANCING STRATEGY TOGGLE: OPTION A vs. OPTION B
        // =========================================================
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = BorderStroke(1.dp, GlassBorderEmerald)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Refinancing Execution Strategies",
                    color = TextPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )

                TabRow(
                    selectedTabIndex = selectedStrategyTab,
                    containerColor = DarkSurfaceElevated,
                    contentColor = EmeraldPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                ) {
                    Tab(
                        selected = selectedStrategyTab == 0,
                        onClick = { selectedStrategyTab = 0 },
                        text = { Text("Strategy A: Cut EMI", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
                    )
                    Tab(
                        selected = selectedStrategyTab == 1,
                        onClick = { selectedStrategyTab = 1 },
                        text = { Text("Strategy B: Cut Tenure", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
                    )
                }

                if (selectedStrategyTab == 0) {
                    // Option A: Reduce EMI
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x2210B981))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "💡 Strategy A: Maximize Monthly Cash Flow",
                            color = EmeraldPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp
                        )
                        Text(
                            text = "Keep your tenure at $remainingTenureYears years. Your monthly EMI drops from ${CurrencyFormatter.formatInr(switchResult.currentMonthlyEmi)} to ${CurrencyFormatter.formatInr(switchResult.newMonthlyEmi)}. This frees up ${CurrencyFormatter.formatInr(switchResult.monthlyEmiSavings)} every month to invest in SIPs or emergency funds.",
                            color = TextSecondary,
                            fontSize = 11.5.sp,
                            lineHeight = 16.5.sp
                        )
                    }
                } else {
                    // Option B: Keep EMI same and shorten tenure
                    val tenureYearsSaved = switchResult.tenureMonthsSaved / 12.0
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x22A3E635))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "🚀 Strategy B: Become Debt-Free Faster",
                            color = LimeAccent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp
                        )
                        Text(
                            text = "Keep paying your current EMI of ${CurrencyFormatter.formatInr(switchResult.currentMonthlyEmi)}. Because of the lower rate, your loan will close in ${switchResult.alternativeTenureMonths / 12} yrs ${switchResult.alternativeTenureMonths % 12} mos, saving you ${switchResult.tenureMonthsSaved} EMIs (approx ${String.format("%.1f", tenureYearsSaved)} years of loan life eliminated!).",
                            color = TextSecondary,
                            fontSize = 11.5.sp,
                            lineHeight = 16.5.sp
                        )
                    }
                }
            }
        }

        // =========================================================
        // SIDE-BY-SIDE BANK COMPARISON TABLE
        // =========================================================
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = BorderStroke(1.dp, GlassBorderEmerald)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Side-by-Side Bank Comparison",
                    color = TextPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )

                // Headers
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(DarkSurfaceElevated)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Parameter", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.2f))
                    Text("Current Bank", color = Color(0xFFF87171), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("New Bank", color = EmeraldPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                }

                listOf(
                    Triple("Interest Rate", "${String.format("%.2f", currentRatePercent)}%", "${String.format("%.2f", newRatePercent)}%"),
                    Triple("Monthly EMI", CurrencyFormatter.formatInr(switchResult.currentMonthlyEmi), CurrencyFormatter.formatInr(switchResult.newMonthlyEmi)),
                    Triple("Total Interest", CurrencyFormatter.formatCompactInr(switchResult.currentTotalInterestRemaining), CurrencyFormatter.formatCompactInr(switchResult.newTotalInterestRemaining)),
                    Triple("Total Outflow", CurrencyFormatter.formatCompactInr(outstandingPrincipal + switchResult.currentTotalInterestRemaining), CurrencyFormatter.formatCompactInr(outstandingPrincipal + switchResult.newTotalInterestRemaining + switchResult.totalSwitchingCost))
                ).forEach { (param, currentVal, newVal) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(param, color = TextPrimary, fontSize = 11.5.sp, modifier = Modifier.weight(1.2f))
                        Text(currentVal, color = TextSecondary, fontSize = 11.5.sp, modifier = Modifier.weight(1f))
                        Text(newVal, color = TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    }
                    HorizontalDivider(color = Color(0x1AFFFFFF), thickness = 0.5.dp)
                }
            }
        }

        // =========================================================
        // PRO TIP: INTERNAL REPRICING FIRST
        // =========================================================
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0x1A38BDF8)),
            border = BorderStroke(1.dp, Color(0x3338BDF8))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(Icons.Default.Lightbulb, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(20.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Negotiation Pro-Tip: Request Internal Repricing First",
                        color = Color(0xFF38BDF8),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Before initiating an external balance transfer, contact your existing bank and ask for an 'Internal Conversion / Concessional Rate'. Most top banks (SBI, HDFC, ICICI) will match the new rate for a nominal administrative fee of ₹1,000 to ₹5,000 without requiring new title deeds or MODTD charges.",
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
                    .testTag("loan_switch_export_pdf_btn"),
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
                    planTitleInput = "Loan Switch (${String.format("%.2f", currentRatePercent)}% ➔ ${String.format("%.2f", newRatePercent)}%)"
                    showSavePlanDialog = true
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("loan_switch_save_scenario_btn"),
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
                        🏦 Loan Switch & Balance Transfer Analysis (NexzyMoney):
                        • Loan Balance: ${CurrencyFormatter.formatInr(outstandingPrincipal)}
                        • Rate Spread: ${String.format("%.2f", currentRatePercent)}% ➔ ${String.format("%.2f", newRatePercent)}%
                        • Monthly EMI Savings: ${CurrencyFormatter.formatInr(switchResult.monthlyEmiSavings)}/mo
                        • Net Lifetime Savings: ${CurrencyFormatter.formatInr(switchResult.netLifetimeSavings)}
                        • Breakeven Horizon: ${switchResult.breakevenMonths} months
                        • Verdict: ${switchResult.recommendationSummary}
                    """.trimIndent()
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        putExtra(Intent.EXTRA_TEXT, shareText)
                        type = "text/plain"
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "Share Balance Transfer Analysis"))
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("loan_switch_share_plan_btn"),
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
            calculatorTitle = "Loan Switch & Balance Transfer",
            category = "Loans & Taxes",
            goalStatement = "My goal: Save ${CurrencyFormatter.formatInr(switchResult.netLifetimeSavings)} on loan balance transfer.",
            metrics = listOf(
                "Loan Balance" to CurrencyFormatter.formatInr(outstandingPrincipal),
                "Rate Spread" to "${String.format("%.2f", currentRatePercent)}% ➔ ${String.format("%.2f", newRatePercent)}%",
                "EMI Savings" to "${CurrencyFormatter.formatInr(switchResult.monthlyEmiSavings)}/mo",
                "Net Savings" to CurrencyFormatter.formatInr(switchResult.netLifetimeSavings)
            ),
            planSummaryText = "Outstanding: ${CurrencyFormatter.formatInr(outstandingPrincipal)}, Current Rate: $currentRatePercent%, New Rate: $newRatePercent%, Monthly EMI Savings: ${CurrencyFormatter.formatInr(switchResult.monthlyEmiSavings)}, Net Lifetime Savings: ${CurrencyFormatter.formatInr(switchResult.netLifetimeSavings)}, Breakeven: ${switchResult.breakevenMonths} months."
        )
    }

    // Save Scenario Dialog
    if (showSavePlanDialog) {
        AlertDialog(
            onDismissRequest = { showSavePlanDialog = false },
            title = { Text("Save Loan Switch Scenario", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Save this balance transfer calculation to local storage for offline comparison in 'Saved Plans'.",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    OutlinedTextField(
                        value = planTitleInput,
                        onValueChange = { planTitleInput = it },
                        label = { Text("Plan Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_save_loan_plan_title"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldPrimary,
                            unfocusedBorderColor = Color(0x33FFFFFF)
                        )
                    )
                    OutlinedTextField(
                        value = planNotesInput,
                        onValueChange = { planNotesInput = it },
                        label = { Text("Notes (Optional)") },
                        modifier = Modifier.fillMaxWidth().testTag("input_save_loan_plan_notes"),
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
                            planRepository.saveLoanSwitchPlan(
                                title = planTitleInput,
                                outstandingPrincipal = outstandingPrincipal,
                                remainingTenureMonths = remainingMonths,
                                currentRatePercent = currentRatePercent,
                                newRatePercent = newRatePercent,
                                switchResult = switchResult,
                                userNotes = planNotesInput.ifBlank { null }
                            )
                            showSavePlanDialog = false
                            Toast.makeText(context, "Loan Switch Plan saved locally to Saved Plans!", Toast.LENGTH_SHORT).show()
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
            calculatorTitle = "Loan Switch & Balance Transfer",
            category = "Loans, Real Estate & Taxes",
            onDismiss = { showPdfReportDialog = false },
            buildReportData = { email, mobile ->
                PdfReportData(
                    calculatorTitle = "Loan Switch & Balance Transfer Optimization Report",
                    category = "Loans, Real Estate & Taxes",
                    userEmail = email,
                    userMobile = mobile,
                    summaryMetrics = listOf(
                        PdfReportItem("Outstanding Loan Principal", CurrencyFormatter.formatInr(outstandingPrincipal)),
                        PdfReportItem("Remaining Tenure", "$remainingTenureYears Years ($remainingMonths EMIs)"),
                        PdfReportItem("Current Bank Interest Rate", "${String.format("%.2f", currentRatePercent)}% p.a."),
                        PdfReportItem("New Bank Interest Rate", "${String.format("%.2f", newRatePercent)}% p.a."),
                        PdfReportItem("Current Monthly EMI", CurrencyFormatter.formatInr(switchResult.currentMonthlyEmi)),
                        PdfReportItem("New Monthly EMI", CurrencyFormatter.formatInr(switchResult.newMonthlyEmi)),
                        PdfReportItem("Monthly EMI Savings", CurrencyFormatter.formatInr(switchResult.monthlyEmiSavings), isHighlight = true),
                        PdfReportItem("Gross Interest Savings", CurrencyFormatter.formatInr(switchResult.grossInterestSavings)),
                        PdfReportItem("Total Switching Cost (Fees + GST)", CurrencyFormatter.formatInr(switchResult.totalSwitchingCost)),
                        PdfReportItem("Net Lifetime Savings", CurrencyFormatter.formatInr(switchResult.netLifetimeSavings), isHighlight = true),
                        PdfReportItem("Breakeven Payback Period", "${switchResult.breakevenMonths} Months"),
                        PdfReportItem("Alternative Tenure Reduction", "${switchResult.tenureMonthsSaved} Months (${String.format("%.1f", switchResult.tenureMonthsSaved / 12.0)} yrs)"),
                        PdfReportItem("Transfer Recommendation", switchResult.recommendationSummary, isHighlight = true)
                    ),
                    additionalNotes = listOf(
                        "Calculated using continuous reducing-balance amortization.",
                        "Upfront cost includes processing fee, 18% statutory GST, and legal/MOD charges.",
                        "Verify with existing lender for zero-cost internal repricing before finalizing switch."
                    )
                )
            }
        )
    }
}
