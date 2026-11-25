package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.calculator.FinanceEngine
import com.example.model.GstCalculationMode
import com.example.model.GstResult
import com.example.model.GstSupplyType
import com.example.ui.components.ChartSlice
import com.example.ui.components.GlassCard
import com.example.ui.components.ResultBreakdownItem
import com.example.ui.components.ResultMetricChip
import com.example.ui.components.StandardCalculatorResultCard
import com.example.ui.components.StandardResultData
import com.example.ui.theme.*
import com.example.utils.CurrencyFormatter
import com.example.utils.NexzyRemoteConfig
import java.math.BigDecimal
import kotlin.math.roundToInt

/**
 * Production-ready Goods & Services Tax (GST) Calculator Composable.
 * Features:
 * - Add GST (Exclusive mode) & Remove GST (Inclusive / Reverse GST mode)
 * - Remote Config-driven GST rate schedule with Date of Supply switch:
 *   - On/after 22 Sep 2025: 0%, 3%, 5%, 18%, 40% ("Luxury and sin goods")
 *   - Before 22 Sep 2025: 0%, 3%, 5%, 12%, 18%, 28% (Legacy invoice verification)
 * - Intra-State (CGST + SGST with odd-paisa rounding) vs Inter-State (IGST 100%)
 * - Dual precision: 2 decimal places + optional "Round to nearest rupee" toggle
 * - Reverse Charge Mechanism (RCM) advisory
 * - "How this is calculated" explanation section & CBIC statutory disclaimer
 */
@Composable
fun GstCalculatorView(
    modifier: Modifier = Modifier
) {
    var mode by remember { mutableStateOf(GstCalculationMode.ADD_GST) }
    var amountInput by remember { mutableStateOf(50_000.0) }
    var amountText by remember { mutableStateOf("50000") }
    var isLegacySupplyDate by remember { mutableStateOf(false) }
    var selectedRateValue by remember { mutableDoubleStateOf(18.0) }
    var isCustomRateSelected by remember { mutableStateOf(false) }
    var customRateText by remember { mutableStateOf("3.0") }
    var customRate by remember { mutableDoubleStateOf(3.0) }
    var supplyType by remember { mutableStateOf(GstSupplyType.INTRA_STATE) }
    var isRcmApplicable by remember { mutableStateOf(false) }
    var roundToNearestRupee by remember { mutableStateOf(false) }
    var showHowCalculated by remember { mutableStateOf(false) }

    // Remote-configured rate schedule
    val supplyDateStr = if (isLegacySupplyDate) "2025-09-21" else "2025-09-22"
    val availableRates = remember(supplyDateStr) {
        NexzyRemoteConfig.getGstRatesForDate(supplyDateStr)
    }

    // Auto-align selected rate when switching date of supply
    LaunchedEffect(availableRates) {
        if (!isCustomRateSelected && !availableRates.contains(selectedRateValue)) {
            selectedRateValue = if (availableRates.contains(18.0)) 18.0 else availableRates.first()
        }
    }

    val effectiveRate = if (isCustomRateSelected) customRate else selectedRateValue
    val isInclusive = (mode == GstCalculationMode.REMOVE_GST)
    val isInterState = (supplyType == GstSupplyType.INTER_STATE)

    // Execute through shared FinanceEngine with exact BigDecimal precision
    val gstResult: GstResult = remember(
        amountInput, effectiveRate, isInclusive, isInterState, roundToNearestRupee, isRcmApplicable
    ) {
        FinanceEngine.calculateGst(
            amount = BigDecimal.valueOf(amountInput),
            ratePercent = BigDecimal.valueOf(effectiveRate),
            isGstInclusive = isInclusive,
            isInterState = isInterState,
            roundToNearestRupee = roundToNearestRupee,
            reverseChargeApplicable = isRcmApplicable
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("gst_calculator_view"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. DATE OF SUPPLY (Statutory Slab Selection)
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 14.dp
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Date of Supply",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isLegacySupplyDate) "Invoices before 22 Sep 2025 (Old slabs: 12%, 28%)" else "Current GST Council rates (New 40% sin goods slab)",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    FilterChip(
                        selected = isLegacySupplyDate,
                        onClick = { isLegacySupplyDate = !isLegacySupplyDate },
                        label = {
                            Text(
                                text = if (isLegacySupplyDate) "Pre-22 Sep 2025" else "Current",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricBlueButton,
                            selectedLabelColor = Color.White,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            labelColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("gst_date_of_supply_chip")
                    )
                }
            }
        }

        // 2. MODE SELECTOR: Add GST vs Remove GST
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            GstCalculationMode.entries.forEach { calcMode ->
                val isSelected = (mode == calcMode)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) ElectricBlueButton else Color.Transparent)
                        .clickable { mode = calcMode }
                        .padding(vertical = 10.dp)
                        .testTag("gst_mode_${calcMode.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = calcMode.displayName,
                        color = if (isSelected) Color.White else TextSecondary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 3. AMOUNT INPUT FIELD & SLIDER
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = if (isInclusive) "Total Gross Invoice Value (GST Inclusive)" else "Taxable Amount / Base Price (GST Exclusive)",
                color = TextSecondary,
                fontSize = 13.sp
            )
            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    amountText = input
                    val parsed = input.toDoubleOrNull()
                    if (parsed != null && parsed >= 0.0) {
                        amountInput = parsed
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gst_amount_input"),
                prefix = { Text("₹ ", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) },
                singleLine = true,
                textStyle = FinancialFigureStyle.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedContainerColor = InputBoxBg,
                    unfocusedContainerColor = InputBoxBg,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                shape = RoundedCornerShape(12.dp)
            )

            Slider(
                value = amountInput.coerceIn(500.0, 1_000_000.0).toFloat(),
                onValueChange = {
                    amountInput = it.roundToInt().toDouble()
                    amountText = amountInput.toInt().toString()
                },
                valueRange = 500f..1_000_000f,
                steps = 99,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                ),
                modifier = Modifier.testTag("gst_amount_slider")
            )
        }

        // 4. RATE CHIPS (Remote Config + 40% Sin Goods + Custom)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Statutory GST Rate Slab", color = TextSecondary, fontSize = 13.sp)
                Text(
                    text = "Applied: ${gstResult.effectiveRateString}",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                availableRates.forEach { rate ->
                    val isSelected = (!isCustomRateSelected && selectedRateValue == rate)
                    val label = if (rate % 1.0 == 0.0) "${rate.toInt()}%" else "$rate%"
                    val isLuxury = (rate == 40.0)

                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else ChipUnselectedBg)
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else ChipUnselectedBorder,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                isCustomRateSelected = false
                                selectedRateValue = rate
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("gst_slab_$label"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = label,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (isLuxury) {
                                Text(
                                    text = "Luxury & sin goods",
                                    color = if (LocalIsDarkTheme.current) Color(0xFFFDA4AF) else SemanticErrorLightInk,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // Custom Slab Chip
                Box(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isCustomRateSelected) MaterialTheme.colorScheme.primaryContainer else ChipUnselectedBg)
                        .border(
                            width = if (isCustomRateSelected) 1.5.dp else 1.dp,
                            color = if (isCustomRateSelected) MaterialTheme.colorScheme.primary else ChipUnselectedBorder,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { isCustomRateSelected = true }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("gst_slab_custom"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Custom %",
                        color = if (isCustomRateSelected) MaterialTheme.colorScheme.onPrimaryContainer else TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Custom Rate Input Row (if selected)
            AnimatedVisibility(visible = isCustomRateSelected) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = customRateText,
                        onValueChange = { input ->
                            customRateText = input
                            val parsed = input.toDoubleOrNull()
                            if (parsed != null && parsed >= 0.0 && parsed <= 100.0) {
                                customRate = parsed
                            }
                        },
                        label = { Text("Custom Notified Rate %", fontSize = 11.sp) },
                        suffix = { Text("%", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("gst_custom_rate_input"),
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            }
        }

        // 5. SUPPLY TYPE (Intra-State vs Inter-State)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(text = "Transaction Supply Type", color = TextSecondary, fontSize = 13.sp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                GstSupplyType.entries.forEach { st ->
                    val isSelected = (supplyType == st)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                            .border(
                                width = 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable { supplyType = st }
                            .padding(vertical = 8.dp)
                            .testTag("gst_supply_${st.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (st == GstSupplyType.INTRA_STATE) "Intra-State (CGST + SGST)" else "Inter-State (IGST)",
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // 6. TOGGLES: Round to Nearest Rupee & RCM
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Round to Nearest Rupee",
                    color = TextPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Rounds tax and total to whole rupees (removes paise)",
                    color = TextMuted,
                    fontSize = 11.sp
                )
            }
            Switch(
                checked = roundToNearestRupee,
                onCheckedChange = { roundToNearestRupee = it },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = ElectricBlueButton
                ),
                modifier = Modifier.testTag("gst_round_rupee_switch")
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Reverse Charge Mechanism (RCM)",
                    color = TextPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Tax payable directly by recipient under Section 9(3)/9(4)",
                    color = TextMuted,
                    fontSize = 11.sp
                )
            }
            Switch(
                checked = isRcmApplicable,
                onCheckedChange = { isRcmApplicable = it },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = ElectricBlueButton
                ),
                modifier = Modifier.testTag("gst_rcm_switch")
            )
        }

        // 7. RESULT CARD
        val gstSlices = remember(gstResult) {
            listOf(
                ChartSlice("Taxable Base", gstResult.taxableAmount, EmeraldPrimary),
                ChartSlice("Total GST", gstResult.totalGstAmount, Color(0xFFF43F5E))
            )
        }

        val halfRate = gstResult.ratePercent / 2.0
        val halfRateStr = if (halfRate % 1.0 == 0.0) "${halfRate.toInt()}%" else "%.2f%%".format(halfRate)

        val breakdown = if (gstResult.isInterState) {
            listOf(
                ResultBreakdownItem("Final Gross Invoice Amount", CurrencyFormatter.formatInr(gstResult.finalTotalAmount), TextGreen, isPrimaryHighlight = true),
                ResultBreakdownItem("Total GST Tax (${gstResult.effectiveRateString})", CurrencyFormatter.formatInr(gstResult.totalGstAmount), RoseExpense, isPrimaryHighlight = true),
                ResultBreakdownItem("Taxable Base Value", CurrencyFormatter.formatInr(gstResult.taxableAmount), TextPrimary),
                ResultBreakdownItem("Integrated GST (IGST ${gstResult.effectiveRateString})", CurrencyFormatter.formatInr(gstResult.igst), MaterialTheme.colorScheme.primary)
            )
        } else {
            listOf(
                ResultBreakdownItem("Final Gross Invoice Amount", CurrencyFormatter.formatInr(gstResult.finalTotalAmount), TextGreen, isPrimaryHighlight = true),
                ResultBreakdownItem("Total GST Tax (${gstResult.effectiveRateString})", CurrencyFormatter.formatInr(gstResult.totalGstAmount), RoseExpense, isPrimaryHighlight = true),
                ResultBreakdownItem("Taxable Base Value", CurrencyFormatter.formatInr(gstResult.taxableAmount), TextPrimary),
                ResultBreakdownItem("Central GST (CGST $halfRateStr)", CurrencyFormatter.formatInr(gstResult.cgst), MaterialTheme.colorScheme.primary),
                ResultBreakdownItem("State/UT GST (SGST $halfRateStr)", CurrencyFormatter.formatInr(gstResult.sgst), MaterialTheme.colorScheme.primary)
            )
        }

        val tableHeaders = listOf("Component", "Applicable Rate", "Amount (₹)")
        val tableRows = if (gstResult.isInterState) {
            listOf(
                listOf("Taxable Base Value", "Ex-Tax Base", CurrencyFormatter.formatInr(gstResult.taxableAmount)),
                listOf("Integrated GST (IGST)", gstResult.effectiveRateString, CurrencyFormatter.formatInr(gstResult.igst)),
                listOf("Total Gross Invoice", gstResult.effectiveRateString, CurrencyFormatter.formatInr(gstResult.finalTotalAmount))
            )
        } else {
            listOf(
                listOf("Taxable Base Value", "Ex-Tax Base", CurrencyFormatter.formatInr(gstResult.taxableAmount)),
                listOf("Central GST (CGST)", halfRateStr, CurrencyFormatter.formatInr(gstResult.cgst)),
                listOf("State/UT GST (SGST)", halfRateStr, CurrencyFormatter.formatInr(gstResult.sgst)),
                listOf("Total Gross Invoice", gstResult.effectiveRateString, CurrencyFormatter.formatInr(gstResult.finalTotalAmount))
            )
        }

        val standardData = StandardResultData(
            calculatorTitle = "Goods & Services Tax (GST) Calculator",
            calculatorCategory = "Loans & Taxes",
            description = "CBIC-compliant statutory invoice computation with CGST, SGST, IGST, and RCM advisory.",
            primaryResultLabel = "Total Gross Invoice Amount",
            primaryResultValue = CurrencyFormatter.formatInr(gstResult.finalTotalAmount),
            donutSlices = gstSlices,
            donutCenterTitle = CurrencyFormatter.formatCompactInr(gstResult.totalGstAmount),
            donutCenterSubtitle = "GST Tax",
            breakdownItems = breakdown,
            metricChips = listOf(
                ResultMetricChip("Rate", gstResult.effectiveRateString, Icons.Default.Percent),
                ResultMetricChip("Supply", if (gstResult.isInterState) "Inter-State" else "Intra-State", Icons.Default.LocalShipping),
                ResultMetricChip("Mode", mode.displayName, Icons.Default.ReceiptLong),
                ResultMetricChip("Base", CurrencyFormatter.formatCompactInr(gstResult.taxableAmount), Icons.Default.Payments)
            ),
            goalStatement = "Invoice Total: ${CurrencyFormatter.formatInr(gstResult.finalTotalAmount)} including ${CurrencyFormatter.formatInr(gstResult.totalGstAmount)} GST (${gstResult.effectiveRateString}).",
            planSummaryText = "GST Calculation: Mode: ${mode.displayName}, Rate: ${gstResult.effectiveRateString}, Supply: ${supplyType.displayName}, Taxable Base: ${CurrencyFormatter.formatInr(gstResult.taxableAmount)}, Total GST: ${CurrencyFormatter.formatInr(gstResult.totalGstAmount)}, Final Invoice: ${CurrencyFormatter.formatInr(gstResult.finalTotalAmount)}.",
            additionalNotes = gstResult.statutoryNotes,
            progressionHeaders = tableHeaders,
            progressionRows = tableRows
        )

        StandardCalculatorResultCard(data = standardData)

        // 8. "HOW THIS IS CALCULATED" SECTION & STATUTORY DISCLAIMER
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 14.dp
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable { showHowCalculated = !showHowCalculated },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Calculate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "How this is calculated",
                            color = TextPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Icon(
                        imageVector = if (showHowCalculated) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                AnimatedVisibility(visible = showHowCalculated) {
                    Column(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "1. GST Exclusive (Add GST Mode):",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "• GST Amount = Base Taxable Amount × (Rate / 100)\n• Total Invoice = Base Taxable Amount + GST Amount",
                            color = TextSecondary,
                            fontSize = 11.5.sp
                        )

                        Text(
                            text = "2. GST Inclusive (Remove GST Mode):",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "• Base Taxable Amount = (Gross Amount × 100) / (100 + Rate)\n• GST Amount = Gross Amount − Base Taxable Amount",
                            color = TextSecondary,
                            fontSize = 11.5.sp
                        )

                        Text(
                            text = "3. Intra-State vs Inter-State & Odd-Paisa Rule:",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "• Intra-State (within state): Split into equal halves for CGST and SGST/UTGST. When total tax has an odd paisa, CGST is rounded up and SGST is the exact remainder (Total GST − CGST), preventing any rounding leakage.\n• Inter-State (across states): 100% levied as Integrated GST (IGST).",
                            color = TextSecondary,
                            fontSize = 11.5.sp
                        )

                        HorizontalDivider(color = DividerColor, thickness = 1.dp)

                        Text(
                            text = "Statutory Disclaimer: Computed as per the Central Goods and Services Tax Act, 2017, State GST Acts, and notifications issued by the GST Council. Actual tax liabilities may vary based on item HSN/SAC classification, composition scheme, reverse charge applicability, or input tax credit eligibility. Consult a tax professional or GST practitioner for official tax filings.",
                            color = TextMuted,
                            fontSize = 10.5.sp,
                            lineHeight = 15.sp
                        )
                    }
                }
            }
        }
    }
}
