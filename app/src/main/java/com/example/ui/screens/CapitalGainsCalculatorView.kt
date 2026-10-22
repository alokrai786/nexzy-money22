package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import com.example.model.CapitalGainsAssetClass
import com.example.model.CapitalGainsFY2025Result
import com.example.model.TransferDateBracket
import com.example.ui.components.FinancialResultActionsRow
import com.example.ui.components.GlassCard
import com.example.ui.theme.*
import com.example.utils.CapitalGainsEngine
import com.example.utils.CurrencyFormatter
import com.example.utils.FinancialCalculators
import kotlin.math.roundToInt

/**
 * FY 2024-25 & FY 2025-26 Capital Gains Engine Composable.
 * Features:
 * - Asset-specific holding periods (12m Equity, 24m Real Estate/Gold/Unlisted, 0m Debt MF under Sec 50AA)
 * - Finance Act 2024 Rates (STCG 20% Sec 111A, LTCG 12.5% Sec 112A with ₹1.25 Lakh exemption)
 * - Section 55(2)(ac) Grandfathering for equity acquired on/before 31-Jan-2018 (FMV comparison)
 * - Section 112 Grandfathering Proviso for pre-23-Jul-2024 real estate (12.5% vs 20% with indexation comparison)
 * - Loss Set-Off Simulator (Section 70, 71, 74)
 * - Standardized FinancialResultActionsRow (PDF Report, WhatsApp Share, Milestone Card, Ask Gemini)
 */
@Composable
fun CapitalGainsCalculatorView(
    modifier: Modifier = Modifier
) {
    var selectedAsset by remember { mutableStateOf(CapitalGainsAssetClass.LISTED_EQUITY) }
    var transferDateBracket by remember { mutableStateOf(TransferDateBracket.ON_OR_AFTER_23_JULY_2024) }

    var buyPrice by remember { mutableStateOf(500_000.0) }
    var buyPriceText by remember { mutableStateOf("500000") }
    var sellPrice by remember { mutableStateOf(850_000.0) }
    var sellPriceText by remember { mutableStateOf("850000") }
    var holdingMonths by remember { mutableStateOf(18) }

    // Equity Grandfathering State (Section 55(2)(ac))
    var isEquityGrandfathered by remember { mutableStateOf(false) }
    var fmv2018Text by remember { mutableStateOf("600000") }

    // Real Estate Grandfathering State (Section 112 Proviso)
    var isPropertyPreJuly2024 by remember { mutableStateOf(true) }
    var selectedPurchaseYear by remember { mutableStateOf("2015-16") }

    // Loss Set-Off Simulator State
    var showLossSimulator by remember { mutableStateOf(false) }
    var stclInputText by remember { mutableStateOf("50000") }
    var ltclInputText by remember { mutableStateOf("30000") }

    val fmv2018 = if (isEquityGrandfathered) fmv2018Text.toDoubleOrNull() else null
    val purchaseYear = if (selectedAsset == CapitalGainsAssetClass.REAL_ESTATE && isPropertyPreJuly2024) selectedPurchaseYear else null

    val result: CapitalGainsFY2025Result = remember(
        selectedAsset,
        buyPrice,
        sellPrice,
        holdingMonths,
        transferDateBracket,
        fmv2018,
        purchaseYear
    ) {
        FinancialCalculators.calculateCapitalGainsFY2025(
            assetClass = selectedAsset,
            buyPrice = buyPrice,
            sellPrice = sellPrice,
            holdingPeriodMonths = holdingMonths,
            transferDateBracket = transferDateBracket,
            fmvAsOn31Jan2018 = fmv2018,
            propertyPurchaseYear = purchaseYear
        )
    }

    val lossSetOffResult = remember(
        result,
        showLossSimulator,
        stclInputText,
        ltclInputText
    ) {
        if (!showLossSimulator) null
        else {
            val stcl = stclInputText.toDoubleOrNull() ?: 0.0
            val ltcl = ltclInputText.toDoubleOrNull() ?: 0.0
            val stcg = if (!result.isLongTerm && !result.isLoss) result.taxableGain else 0.0
            val ltcg = if (result.isLongTerm && !result.isLoss) result.taxableGain else 0.0
            FinancialCalculators.calculateCapitalLossSetOff(
                stcgGross = stcg,
                ltcgGross = ltcg,
                stclAvailable = stcl,
                ltclAvailable = ltcl
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("capital_gains_calculator_view"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // ASSET CLASS SELECTOR (Horizontal Scroll Chips)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Select Asset Class (Statutory Classification)",
                color = TextSecondary,
                fontSize = 13.sp
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CapitalGainsAssetClass.entries.forEach { asset ->
                    val isSelected = (asset == selectedAsset)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) EmeraldPrimary else Color(0x18FFFFFF))
                            .border(
                                width = 1.dp,
                                color = if (isSelected) EmeraldPrimary else Color(0x22FFFFFF),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                selectedAsset = asset
                                if (asset == CapitalGainsAssetClass.LISTED_EQUITY && holdingMonths < 12) {
                                    holdingMonths = 18
                                } else if (asset == CapitalGainsAssetClass.REAL_ESTATE && holdingMonths < 24) {
                                    holdingMonths = 36
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("asset_${asset.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = asset.shortName,
                            color = if (isSelected) Color(0xFF022C22) else TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // TRANSFER DATE BRACKET SELECTOR (Budget 2024 / FY 2025-26 vs Legacy)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(text = "Transfer Date Period", color = TextSecondary, fontSize = 13.sp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0x18FFFFFF))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TransferDateBracket.entries.forEach { bracket ->
                    val isSelected = (transferDateBracket == bracket)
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
                            .clickable { transferDateBracket = bracket }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (bracket == TransferDateBracket.ON_OR_AFTER_23_JULY_2024) "Post 23-Jul-2024 (FY 2025-26)" else "Pre 23-Jul-2024 (Legacy)",
                            color = if (isSelected) LimeAccent else TextSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // INPUT 1: PURCHASE (BUY) PRICE
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "Purchase (Acquisition) Cost", color = TextSecondary, fontSize = 13.sp)
                Text(text = CurrencyFormatter.formatInr(buyPrice), color = LimeAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedTextField(
                value = buyPriceText,
                onValueChange = { input ->
                    buyPriceText = input
                    val parsed = input.toDoubleOrNull()
                    if (parsed != null && parsed >= 0.0) {
                        buyPrice = parsed
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("cg_buy_price_input"),
                prefix = { Text("₹ ", color = EmeraldPrimary, fontWeight = FontWeight.Bold) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(8.dp)
            )
            Slider(
                value = buyPrice.coerceIn(10_000.0, 20_000_000.0).toFloat(),
                onValueChange = {
                    buyPrice = it.roundToInt().toDouble()
                    buyPriceText = buyPrice.toInt().toString()
                },
                valueRange = 10_000f..20_000_000f,
                steps = 99,
                colors = SliderDefaults.colors(thumbColor = EmeraldPrimary, activeTrackColor = EmeraldPrimary)
            )
        }

        // INPUT 2: SALE (SELL) PRICE
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "Sale Consideration (Sell Price)", color = TextSecondary, fontSize = 13.sp)
                Text(text = CurrencyFormatter.formatInr(sellPrice), color = LimeAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedTextField(
                value = sellPriceText,
                onValueChange = { input ->
                    sellPriceText = input
                    val parsed = input.toDoubleOrNull()
                    if (parsed != null && parsed >= 0.0) {
                        sellPrice = parsed
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("cg_sell_price_input"),
                prefix = { Text("₹ ", color = EmeraldPrimary, fontWeight = FontWeight.Bold) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(8.dp)
            )
            Slider(
                value = sellPrice.coerceIn(10_000.0, 30_000_000.0).toFloat(),
                onValueChange = {
                    sellPrice = it.roundToInt().toDouble()
                    sellPriceText = sellPrice.toInt().toString()
                },
                valueRange = 10_000f..30_000_000f,
                steps = 99,
                colors = SliderDefaults.colors(thumbColor = EmeraldPrimary, activeTrackColor = EmeraldPrimary)
            )
        }

        // INPUT 3: HOLDING PERIOD (MONTHS)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "Holding Period", color = TextSecondary, fontSize = 13.sp)
                Text(
                    text = "$holdingMonths Months (${if (result.isLongTerm) "Long-Term (LTCG)" else "Short-Term (STCG)"})",
                    color = if (result.isLongTerm) EmeraldLight else AmberAccent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Slider(
                value = holdingMonths.toFloat(),
                onValueChange = { holdingMonths = it.roundToInt() },
                valueRange = 1f..120f,
                steps = 119,
                colors = SliderDefaults.colors(
                    thumbColor = if (result.isLongTerm) EmeraldPrimary else AmberAccent,
                    activeTrackColor = if (result.isLongTerm) EmeraldPrimary else AmberAccent
                ),
                modifier = Modifier.testTag("cg_holding_months_slider")
            )
        }

        // STATUTORY CONDITIONAL: EQUITY GRANDFATHERING (Section 55(2)(ac))
        if (selectedAsset == CapitalGainsAssetClass.LISTED_EQUITY && result.isLongTerm) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Acquired on/before 31-Jan-2018?",
                                color = TextPrimary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Section 55(2)(ac) Grandfathering relief",
                                color = SageGreen,
                                fontSize = 11.sp
                            )
                        }
                        Switch(
                            checked = isEquityGrandfathered,
                            onCheckedChange = { isEquityGrandfathered = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = EmeraldPrimary)
                        )
                    }

                    AnimatedVisibility(visible = isEquityGrandfathered) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Fair Market Value (FMV) as on 31-Jan-2018",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                            OutlinedTextField(
                                value = fmv2018Text,
                                onValueChange = { fmv2018Text = it },
                                modifier = Modifier.fillMaxWidth(),
                                prefix = { Text("₹ ", color = EmeraldPrimary) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(8.dp)
                            )
                            Text(
                                text = "Grandfathered Cost applied: ${CurrencyFormatter.formatInr(result.grandfatheredCostUsed)}",
                                color = LimeAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // STATUTORY CONDITIONAL: REAL ESTATE GRANDFATHERING (Section 112 Proviso)
        if (selectedAsset == CapitalGainsAssetClass.REAL_ESTATE && result.isLongTerm && transferDateBracket == TransferDateBracket.ON_OR_AFTER_23_JULY_2024) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Property Acquired Before 23-Jul-2024?",
                                color = TextPrimary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Section 112 Proviso: Compare 12.5% vs 20% with indexation",
                                color = SageGreen,
                                fontSize = 11.sp
                            )
                        }
                        Switch(
                            checked = isPropertyPreJuly2024,
                            onCheckedChange = { isPropertyPreJuly2024 = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = EmeraldPrimary)
                        )
                    }

                    AnimatedVisibility(visible = isPropertyPreJuly2024) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(text = "Purchase Financial Year (CII Base)", color = TextSecondary, fontSize = 12.sp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("2005-06", "2008-09", "2010-11", "2012-13", "2015-16", "2018-19", "2020-21", "2022-23").forEach { year ->
                                    val isYearSelected = (selectedPurchaseYear == year)
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isYearSelected) Color(0x3310B981) else Color(0x14FFFFFF))
                                            .border(1.dp, if (isYearSelected) EmeraldPrimary else Color.Transparent, RoundedCornerShape(8.dp))
                                            .clickable { selectedPurchaseYear = year }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(text = year, color = if (isYearSelected) LimeAccent else TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            // Show comparison box
                            result.realEstateGrandfatheringComparison?.let { comp ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0x1810B981))
                                        .padding(10.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "★ Statutory Comparison Result:",
                                            color = LimeAccent,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "• Method 1 (12.5% without indexation): Tax = ${CurrencyFormatter.formatInr(comp.taxAt12Point5PercentWithoutIndexation)}",
                                            color = TextPrimary,
                                            fontSize = 11.sp
                                        )
                                        Text(
                                            text = "• Method 2 (20% with CII ${comp.saleCii}/${comp.purchaseCii} indexation): Tax = ${CurrencyFormatter.formatInr(comp.taxAt20PercentWithIndexation)}",
                                            color = TextPrimary,
                                            fontSize = 11.sp
                                        )
                                        Text(
                                            text = "Recommended: ${comp.recommendedMethod} saves ${CurrencyFormatter.formatInr(comp.taxSavings)}!",
                                            color = EmeraldPrimary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // LOSS SET-OFF SIMULATOR TOGGLE
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Capital Loss Set-Off Simulator",
                            color = TextPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Simulate Sections 70, 71 & 74 loss adjustments",
                            color = SageGreen,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = showLossSimulator,
                        onCheckedChange = { showLossSimulator = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = EmeraldPrimary)
                    )
                }

                AnimatedVisibility(visible = showLossSimulator) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = stclInputText,
                                onValueChange = { stclInputText = it },
                                label = { Text("Available STCL", fontSize = 11.sp) },
                                prefix = { Text("₹ ", color = EmeraldPrimary) },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(8.dp)
                            )
                            OutlinedTextField(
                                value = ltclInputText,
                                onValueChange = { ltclInputText = it },
                                label = { Text("Available LTCL", fontSize = 11.sp) },
                                prefix = { Text("₹ ", color = EmeraldPrimary) },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(8.dp)
                            )
                        }

                        lossSetOffResult?.let { lso ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0x1810B981))
                                    .padding(8.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Net Taxable STCG after set-off: ${CurrencyFormatter.formatInr(lso.netTaxableStcg)}", color = TextPrimary, fontSize = 11.5.sp)
                                    Text("Net Taxable LTCG after set-off: ${CurrencyFormatter.formatInr(lso.netTaxableLtcg)}", color = TextPrimary, fontSize = 11.5.sp)
                                    Text("Carry Forward STCL (up to 8 AYs): ${CurrencyFormatter.formatInr(lso.carryForwardStcl)}", color = AmberAccent, fontSize = 11.sp)
                                    Text("Carry Forward LTCL (up to 8 AYs): ${CurrencyFormatter.formatInr(lso.carryForwardLtcl)}", color = AmberAccent, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // TAX COMPUTATION RESULTS GLASS CARD
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = DarkSurfaceElevated,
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
                            text = "FY 2025–26 Tax Computation",
                            color = SageGreen,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${result.statutorySection} (${if (result.isLongTerm) "LTCG" else "STCG"})",
                            color = LimeAccent,
                            fontSize = 11.5.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0x3310B981))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${result.baseTaxRatePercent}% + 4% cess",
                            color = LimeAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 1.dp)

                // Metric Rows
                ResultMetricRow(
                    title = if (result.isLoss) "Capital Loss" else "Gross Capital Gain",
                    value = CurrencyFormatter.formatInr(kotlin.math.abs(result.grossGainOrLoss)),
                    valueColor = if (result.isLoss) Color(0xFFFDA4AF) else TextPrimary
                )

                if (result.exemptionSection112AUsed > 0.0) {
                    ResultMetricRow(
                        title = "Exemption (Sec 112A up to ₹1.25L)",
                        value = "- ${CurrencyFormatter.formatInr(result.exemptionSection112AUsed)}",
                        valueColor = EmeraldLight
                    )
                }

                ResultMetricRow(
                    title = "Net Taxable Gain",
                    value = CurrencyFormatter.formatInr(result.taxableGain),
                    valueColor = TextPrimary
                )

                ResultMetricRow(
                    title = "Base Tax Payable",
                    value = CurrencyFormatter.formatInr(result.baseTaxPayable),
                    valueColor = Color(0xFFFDA4AF)
                )

                ResultMetricRow(
                    title = "Health & Education Cess (4%)",
                    value = CurrencyFormatter.formatInr(result.cess4Percent),
                    valueColor = TextSecondary
                )

                HorizontalDivider(color = Color(0x2210B981), thickness = 1.dp)

                ResultMetricRow(
                    title = "Total Capital Gains Tax Payable",
                    value = CurrencyFormatter.formatInr(result.totalTaxPayable),
                    valueColor = Color(0xFFFDA4AF),
                    isBold = true
                )

                ResultMetricRow(
                    title = "Net Post-Tax In-Hand Proceeds",
                    value = CurrencyFormatter.formatInr(result.netPostTaxInHand),
                    valueColor = EmeraldPrimary,
                    isBold = true
                )

                // Statutory Note
                if (result.statutoryNotes.isNotEmpty()) {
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
                            Icon(imageVector = Icons.Default.Info, contentDescription = null, tint = SageGreen, modifier = Modifier.size(15.dp))
                            Text(
                                text = result.statutoryNotes.first(),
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
            calculatorTitle = "Capital Gains Tax Engine (FY 2025–26)",
            category = "Loans & Taxes",
            goalStatement = "Net Capital Gain: ${CurrencyFormatter.formatInr(result.taxableGain)} on ${selectedAsset.shortName}",
            metrics = listOf(
                "Gross Gain" to CurrencyFormatter.formatInr(result.grossGainOrLoss),
                "Classification" to (if (result.isLongTerm) "LTCG (${result.statutorySection})" else "STCG (${result.statutorySection})"),
                "Tax Rate" to "${result.baseTaxRatePercent}% (+4% cess)",
                "Tax Payable" to CurrencyFormatter.formatInr(result.totalTaxPayable),
                "Net In-Hand" to CurrencyFormatter.formatInr(result.netPostTaxInHand)
            ),
            planSummaryText = "Capital Gains (${selectedAsset.displayName}): Buy: ${CurrencyFormatter.formatInr(result.buyPrice)}, Sell: ${CurrencyFormatter.formatInr(result.sellPrice)}, Holding: ${result.holdingPeriodMonths}m, Classification: ${if (result.isLongTerm) "LTCG" else "STCG"}, Exemption Used: ${CurrencyFormatter.formatInr(result.exemptionSection112AUsed)}, Tax Payable: ${CurrencyFormatter.formatInr(result.totalTaxPayable)}, Net Post-Tax: ${CurrencyFormatter.formatInr(result.netPostTaxInHand)}."
        )
    }
}
