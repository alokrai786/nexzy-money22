package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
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
import com.example.model.GstCalculationMode
import com.example.model.GstRateOption
import com.example.model.GstResult
import com.example.model.GstSupplyType
import com.example.ui.components.FinancialResultActionsRow
import com.example.ui.components.GlassCard
import com.example.ui.theme.*
import com.example.utils.CurrencyFormatter
import com.example.utils.FinancialCalculators
import kotlin.math.roundToInt

/**
 * Production-ready Goods & Services Tax (GST) Calculator Composable.
 * Features:
 * - Add GST (Exclusive mode) & Remove GST (Inclusive / Reverse GST mode)
 * - Standard statutory slabs (0%, 3%, 5%, 12%, 18%, 28%) & Custom rate input (e.g. 0.25% for gems)
 * - Intra-State (CGST + SGST/UTGST) vs Inter-State (IGST) supply toggle
 * - Reverse Charge Mechanism (RCM) advisory
 * - Standardized FinancialResultActionsRow (PDF export, WhatsApp share, Milestone Card, Ask Gemini)
 */
@Composable
fun GstCalculatorView(
    modifier: Modifier = Modifier
) {
    var mode by remember { mutableStateOf(GstCalculationMode.ADD_GST) }
    var amountInput by remember { mutableStateOf(50_000.0) }
    var amountText by remember { mutableStateOf("50000") }
    var selectedRateOption by remember { mutableStateOf(GstRateOption.EIGHTEEN) }
    var customRateText by remember { mutableStateOf("3.0") }
    var customRate by remember { mutableStateOf(3.0) }
    var supplyType by remember { mutableStateOf(GstSupplyType.INTRA_STATE) }
    var isRcmApplicable by remember { mutableStateOf(false) }

    val effectiveRate = if (selectedRateOption == GstRateOption.CUSTOM) customRate else selectedRateOption.ratePercent
    val isInclusive = (mode == GstCalculationMode.REMOVE_GST)
    val isInterState = (supplyType == GstSupplyType.INTER_STATE)

    val gstResult: GstResult = remember(amountInput, effectiveRate, isInclusive, isInterState, isRcmApplicable) {
        FinancialCalculators.calculateGst(
            amount = amountInput,
            ratePercent = effectiveRate,
            isGstInclusive = isInclusive,
            isInterState = isInterState,
            reverseChargeApplicable = isRcmApplicable
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("gst_calculator_view"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // MODE SELECTOR: Add GST vs Remove GST
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0x18FFFFFF))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            GstCalculationMode.entries.forEach { calcMode ->
                val isSelected = (mode == calcMode)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) EmeraldPrimary else Color.Transparent)
                        .clickable { mode = calcMode }
                        .padding(vertical = 10.dp)
                        .testTag("gst_mode_${calcMode.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = calcMode.displayName,
                        color = if (isSelected) Color(0xFF022C22) else TextSecondary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // AMOUNT INPUT FIELD & SLIDER
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = if (isInclusive) "Total Invoice Value (GST Inclusive)" else "Taxable Amount / Base Price (GST Exclusive)",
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
                prefix = { Text("₹ ", color = EmeraldPrimary, fontWeight = FontWeight.Bold) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldPrimary,
                    unfocusedBorderColor = Color(0x33FFFFFF),
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                shape = RoundedCornerShape(10.dp)
            )

            // Slider for rapid exploration
            Slider(
                value = amountInput.coerceIn(500.0, 1_000_000.0).toFloat(),
                onValueChange = {
                    amountInput = it.roundToInt().toDouble()
                    amountText = amountInput.toInt().toString()
                },
                valueRange = 500f..1_000_000f,
                steps = 99,
                colors = SliderDefaults.colors(
                    thumbColor = EmeraldPrimary,
                    activeTrackColor = EmeraldPrimary,
                    inactiveTrackColor = Color(0x22FFFFFF)
                ),
                modifier = Modifier.testTag("gst_amount_slider")
            )
        }

        // STATUTORY GST RATE SLABS
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Statutory GST Rate Slab", color = TextSecondary, fontSize = 13.sp)
                Text(
                    text = "Applied: ${gstResult.effectiveRateString}",
                    color = LimeAccent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Chips for 0%, 3%, 5%, 12%, 18%, 28%, Custom
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    GstRateOption.ZERO,
                    GstRateOption.THREE,
                    GstRateOption.FIVE,
                    GstRateOption.TWELVE,
                    GstRateOption.EIGHTEEN,
                    GstRateOption.TWENTY_EIGHT
                ).forEach { option ->
                    val isSelected = (selectedRateOption == option)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) Color(0x3310B981) else Color(0x14FFFFFF))
                            .border(
                                width = 1.dp,
                                color = if (isSelected) EmeraldPrimary else Color.Transparent,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable { selectedRateOption = option }
                            .padding(vertical = 8.dp)
                            .testTag("gst_slab_${option.label}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = option.label,
                            color = if (isSelected) LimeAccent else TextSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Custom Slab Chip
                val isCustomSelected = (selectedRateOption == GstRateOption.CUSTOM)
                Box(
                    modifier = Modifier
                        .weight(1.2f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isCustomSelected) Color(0x3310B981) else Color(0x14FFFFFF))
                        .border(
                            width = 1.dp,
                            color = if (isCustomSelected) EmeraldPrimary else Color.Transparent,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { selectedRateOption = GstRateOption.CUSTOM }
                        .padding(vertical = 8.dp)
                        .testTag("gst_slab_custom"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Custom",
                        color = if (isCustomSelected) LimeAccent else TextSecondary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Custom Rate Input Row (if selected)
            AnimatedVisibility(visible = selectedRateOption == GstRateOption.CUSTOM) {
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
                        label = { Text("Custom Rate (e.g. 0.25% Diamonds, 6% Bricks)", fontSize = 11.sp) },
                        suffix = { Text("%", color = LimeAccent, fontWeight = FontWeight.Bold) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("gst_custom_rate_input"),
                        shape = RoundedCornerShape(8.dp)
                    )
                }
            }
        }

        // SUPPLY TYPE TOGGLE (Intra-State vs Inter-State)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(text = "Transaction Supply Type", color = TextSecondary, fontSize = 13.sp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0x18FFFFFF))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                GstSupplyType.entries.forEach { st ->
                    val isSelected = (supplyType == st)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) Color(0x3310B981) else Color.Transparent)
                            .border(
                                width = 1.dp,
                                color = if (isSelected) EmeraldPrimary else Color.Transparent,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable { supplyType = st }
                            .padding(vertical = 8.dp)
                            .testTag("gst_supply_${st.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (st == GstSupplyType.INTRA_STATE) "Intra-State (CGST+SGST)" else "Inter-State (IGST)",
                            color = if (isSelected) LimeAccent else TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // REVERSE CHARGE MECHANISM (RCM) ADVISORY TOGGLE
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0x0FFFFFFF))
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
                    checkedThumbColor = EmeraldPrimary,
                    checkedTrackColor = Color(0x3310B981)
                ),
                modifier = Modifier.testTag("gst_rcm_switch")
            )
        }

        // RESULTS INVOICE BREAKDOWN CARD
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = DarkSurfaceElevated,
            border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderEmerald)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CBIC Invoice Breakdown",
                        color = SageGreen,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = gstResult.effectiveRateString,
                        color = LimeAccent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 1.dp)

                // Taxable Value
                ResultMetricRow(
                    title = "Taxable Base Value",
                    value = CurrencyFormatter.formatInr(gstResult.taxableAmount),
                    valueColor = TextPrimary
                )

                // Dual Tax Components
                if (gstResult.isInterState) {
                    ResultMetricRow(
                        title = "Integrated GST (IGST ${gstResult.effectiveRateString})",
                        value = CurrencyFormatter.formatInr(gstResult.igst),
                        valueColor = LimeAccent
                    )
                } else {
                    val halfRate = gstResult.ratePercent / 2.0
                    val halfRateStr = if (halfRate % 1.0 == 0.0) "${halfRate.toInt()}%" else "%.2f%%".format(halfRate)
                    ResultMetricRow(
                        title = "Central GST (CGST $halfRateStr)",
                        value = CurrencyFormatter.formatInr(gstResult.cgst),
                        valueColor = LimeAccent
                    )
                    ResultMetricRow(
                        title = "State/UT GST (SGST $halfRateStr)",
                        value = CurrencyFormatter.formatInr(gstResult.sgst),
                        valueColor = LimeAccent
                    )
                }

                // Total GST
                ResultMetricRow(
                    title = "Total Tax Amount (GST)",
                    value = CurrencyFormatter.formatInr(gstResult.totalGstAmount),
                    valueColor = Color(0xFFFDA4AF),
                    isBold = true
                )

                HorizontalDivider(color = Color(0x2210B981), thickness = 1.dp)

                // Final Invoice Value
                ResultMetricRow(
                    title = "Final Gross Invoice Amount",
                    value = CurrencyFormatter.formatInr(gstResult.finalTotalAmount),
                    valueColor = EmeraldPrimary,
                    isBold = true
                )

                // Statutory Note Chip
                if (gstResult.statutoryNotes.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x1410B981))
                            .padding(8.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = SageGreen,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = gstResult.statutoryNotes.first(),
                                color = TextSecondary,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }
            }
        }

        // STANDARDIZED FINANCIAL RESULT ACTIONS (PDF, WhatsApp, Milestone Card, Ask Gemini)
        FinancialResultActionsRow(
            calculatorTitle = "Goods & Services Tax (GST) Calculator",
            category = "Loans & Taxes",
            goalStatement = "Invoice Total: ${CurrencyFormatter.formatInr(gstResult.finalTotalAmount)} (${gstResult.effectiveRateString} GST)",
            metrics = listOf(
                "Taxable Value" to CurrencyFormatter.formatInr(gstResult.taxableAmount),
                (if (gstResult.isInterState) "IGST (${gstResult.effectiveRateString})" else "CGST + SGST") to CurrencyFormatter.formatInr(gstResult.totalGstAmount),
                "Total GST Tax" to CurrencyFormatter.formatInr(gstResult.totalGstAmount),
                "Final Invoice Total" to CurrencyFormatter.formatInr(gstResult.finalTotalAmount)
            ),
            planSummaryText = "GST Calculation: Mode: ${mode.displayName}, Rate: ${gstResult.effectiveRateString}, Supply: ${supplyType.displayName}, Taxable Base: ${CurrencyFormatter.formatInr(gstResult.taxableAmount)}, Total GST: ${CurrencyFormatter.formatInr(gstResult.totalGstAmount)}, Final Invoice: ${CurrencyFormatter.formatInr(gstResult.finalTotalAmount)}."
        )
    }
}
