package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CityGoldBenchmark
import com.example.model.GoldJewelleryCalculationInput
import com.example.model.GoldPurity
import com.example.model.MakingChargeType
import com.example.ui.components.ChartSlice
import com.example.ui.components.GlassCard
import com.example.ui.components.ResultBreakdownItem
import com.example.ui.components.ResultMetricChip
import com.example.ui.components.StandardCalculatorResultCard
import com.example.ui.components.StandardResultData
import com.example.utils.NexzyRemoteConfig
import com.example.ui.theme.*
import com.example.utils.CurrencyFormatter
import com.example.utils.GoldRateAndJewelleryCalculator
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoldJewelleryCalculatorView(
    modifier: Modifier = Modifier
) {
    // 1. City & Benchmark State
    var selectedCityName by remember { mutableStateOf("Mumbai") }
    val benchmark = remember(selectedCityName) {
        GoldRateAndJewelleryCalculator.getBenchmarkForCity(selectedCityName)
    }

    // 2. Purity & Weight
    var selectedPurity by remember { mutableStateOf(GoldPurity.K22) }
    var weightText by remember { mutableStateOf("16") } // 16 grams (2 Sov/Pavans)
    val weightGrams = weightText.toDoubleOrNull() ?: 16.0

    // 3. Rate Handling (Live / Manual)
    var isManualRate by remember { mutableStateOf(false) }
    val defaultBenchmarkRate = remember(benchmark, selectedPurity) {
        GoldRateAndJewelleryCalculator.getRateForPurity(benchmark, selectedPurity)
    }
    var manualRateText by remember { mutableStateOf(defaultBenchmarkRate.toInt().toString()) }
    LaunchedEffect(defaultBenchmarkRate, isManualRate) {
        if (!isManualRate) {
            manualRateText = defaultBenchmarkRate.toInt().toString()
        }
    }
    val effectiveRate = if (isManualRate) {
        manualRateText.toDoubleOrNull() ?: defaultBenchmarkRate
    } else {
        defaultBenchmarkRate
    }

    // 4. Making Charge & Wastage
    var selectedMakingType by remember { mutableStateOf(MakingChargeType.PERCENTAGE) }
    var makingChargeValueText by remember { mutableStateOf("14") } // 14% or ₹800/g
    val makingChargeValue = makingChargeValueText.toDoubleOrNull() ?: 14.0

    var wastagePercentText by remember { mutableStateOf("2.5") } // 2.5% V/A
    val wastagePercent = wastagePercentText.toDoubleOrNull() ?: 2.5

    // 5. Stones, Hallmarking & Discounts
    var stoneChargesText by remember { mutableStateOf("45") } // ₹45 BIS fee
    val stoneCharges = stoneChargesText.toDoubleOrNull() ?: 45.0

    var discountText by remember { mutableStateOf("0") }
    val discountAmount = discountText.toDoubleOrNull() ?: 0.0

    // Job Work & Remote Config Statutory Rates
    var isJobWork by remember { mutableStateOf(false) }
    val goldGstRate = NexzyRemoteConfig.gstRateGold.toDouble()
    val jobWorkGstRate = NexzyRemoteConfig.gstRateJobWork.toDouble()
    val bisFee = NexzyRemoteConfig.bisHallmarkingFeeInr.toDouble()
    val servicesGstRate = NexzyRemoteConfig.gstRateServices.toDouble()

    // 6. Optional Jeweller Comparison Mode
    var enableComparison by remember { mutableStateOf(false) }
    var jewellerBName by remember { mutableStateOf("Local Jeweller") }
    var jewellerBMakingPctText by remember { mutableStateOf("10") }
    var jewellerBWastagePctText by remember { mutableStateOf("1.5") }
    var jewellerBDiscountText by remember { mutableStateOf("500") }

    // Calculation Engine Call
    val primaryInput = remember(
        selectedCityName, selectedPurity, weightGrams, effectiveRate, isManualRate,
        selectedMakingType, makingChargeValue, wastagePercent, stoneCharges, discountAmount,
        isJobWork, goldGstRate, jobWorkGstRate, bisFee, servicesGstRate
    ) {
        GoldJewelleryCalculationInput(
            city = selectedCityName,
            purity = selectedPurity,
            weightGrams = weightGrams,
            ratePerGram = effectiveRate,
            isManualRate = isManualRate,
            makingChargeType = selectedMakingType,
            makingChargeValue = makingChargeValue,
            wastagePercent = wastagePercent,
            stonesAndHallmarkingCharge = stoneCharges,
            discountAmount = discountAmount,
            gstRatePercent = goldGstRate,
            isJobWork = isJobWork,
            hallmarkingFeePerPiece = bisFee,
            jobWorkGstRatePercent = jobWorkGstRate,
            hallmarkingGstRatePercent = servicesGstRate
        )
    }

    val primaryResult = remember(primaryInput) {
        GoldRateAndJewelleryCalculator.calculateJewelleryPrice(primaryInput)
    }

    val comparisonResult = remember(
        enableComparison, primaryInput, jewellerBName, jewellerBMakingPctText, jewellerBWastagePctText, jewellerBDiscountText
    ) {
        if (!enableComparison) null
        else {
            val inputB = primaryInput.copy(
                makingChargeType = MakingChargeType.PERCENTAGE,
                makingChargeValue = jewellerBMakingPctText.toDoubleOrNull() ?: 10.0,
                wastagePercent = jewellerBWastagePctText.toDoubleOrNull() ?: 1.5,
                discountAmount = jewellerBDiscountText.toDoubleOrNull() ?: 500.0
            )
            GoldRateAndJewelleryCalculator.compareJewellers(
                jewellerAName = "Selected Jeweller",
                inputA = primaryInput,
                jewellerBName = jewellerBName,
                inputB = inputB
            )
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // A. City Benchmark & Live Rate Indicator Card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFBBF24).copy(alpha = 0.4f))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0x33FBBF24)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = Color(0xFFFBBF24),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "City Gold Reference Benchmark",
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${benchmark.cityName}, ${benchmark.stateName} • Offline Daily Indicative",
                                color = TextMuted,
                                fontSize = 11.sp
                            )
                        }
                    }

                    // Rate Source Badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isManualRate) Color(0x33F59E0B) else Color(0x3310B981))
                            .border(1.dp, if (isManualRate) Color(0x88F59E0B) else GlassBorderEmerald, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isManualRate) "User-Provided Quote" else "IBJA Benchmark (Offline)",
                            color = if (isManualRate) Color(0xFFFBBF24) else LimeAccent,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // City Selector Horizontal Scroll
                Text(text = "Select City:", color = TextSecondary, fontSize = 11.sp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GoldRateAndJewelleryCalculator.cityBenchmarks.forEach { cityItem ->
                        val isSelected = cityItem.cityName == selectedCityName
                        Surface(
                            onClick = { selectedCityName = cityItem.cityName },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) Color(0xFFFBBF24) else Color(0x1AFFFFFF),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isSelected) Color(0xFFF59E0B) else Color(0x22FFFFFF)
                            )
                        ) {
                            Text(
                                text = cityItem.cityName,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                color = if (isSelected) Color(0xFF1E1B4B) else TextSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium
                            )
                        }
                    }
                }

                // Display Rates Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x1FFBBF24))
                            .padding(10.dp)
                    ) {
                        Column {
                            Text("24K 99.9% Pure", color = TextMuted, fontSize = 10.sp)
                            Text(
                                text = "₹${benchmark.rate24KPerGram.toInt()} /g",
                                color = Color(0xFFFBBF24),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x1F10B981))
                            .padding(10.dp)
                    ) {
                        Column {
                            Text("22K 91.6% Hallmark", color = TextMuted, fontSize = 10.sp)
                            Text(
                                text = "₹${benchmark.rate22KPerGram.toInt()} /g",
                                color = EmeraldPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Manual Rate Entry Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Enter custom jeweller quote rate",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    Switch(
                        checked = isManualRate,
                        onCheckedChange = { isManualRate = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFFFBBF24),
                            checkedTrackColor = Color(0x66FBBF24)
                        ),
                        modifier = Modifier.testTag("gold_manual_rate_switch")
                    )
                }

                AnimatedVisibility(visible = isManualRate) {
                    OutlinedTextField(
                        value = manualRateText,
                        onValueChange = { manualRateText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Manual Rate for ${selectedPurity.displayName} (₹/gram)") },
                        leadingIcon = { Text("₹", color = Color(0xFFFBBF24), fontWeight = FontWeight.Bold) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_gold_rate_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                Text(
                    text = "Reference Source: ${benchmark.source} • Quote Timestamp: ${benchmark.lastUpdated}\n*Notice: Offline reference benchmark based on IBJA indicative closing prices. Not a live ticker or real-time exchange feed.",
                    color = TextMuted,
                    fontSize = 9.sp,
                    lineHeight = 12.sp
                )
            }
        }

        // B. Jewellery Specifications Form Card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Jewellery Specifications",
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )

                // Purity Selector Chips
                Text(text = "Gold Purity & Hallmarking:", color = TextMuted, fontSize = 11.sp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GoldPurity.entries.forEach { purity ->
                        val isSelected = purity == selectedPurity
                        Surface(
                            onClick = { selectedPurity = purity },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) EmeraldPrimary else Color(0x1AFFFFFF),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isSelected) LimeAccent else Color(0x22FFFFFF)
                            )
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Text(
                                    text = purity.displayName,
                                    color = if (isSelected) Color(0xFF032219) else TextPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = purity.hallmarkingTag,
                                    color = if (isSelected) Color(0xFF032219).copy(alpha = 0.8f) else TextMuted,
                                    fontSize = 9.5.sp
                                )
                            }
                        }
                    }
                }

                // Weight in Grams
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Ornament Weight in Grams") },
                    trailingIcon = { Text("grams", color = TextMuted, fontSize = 11.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gold_jewellery_weight_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                // Quick Weight Presets (e.g. 8g = 1 Pavan/Sovereign, 10g, 16g, 24g, 50g)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(4, 8, 10, 16, 24, 32, 50).forEach { preset ->
                        Surface(
                            onClick = { weightText = preset.toString() },
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0x1AFFFFFF),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x22FFFFFF))
                        ) {
                            Text(
                                text = if (preset == 8) "8g (1 Pavan)" else if (preset == 16) "16g (2 Pavans)" else "${preset}g",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color(0x1AFFFFFF))

                // Making Charge Type
                Text(text = "Making Charge Calculation Mode:", color = TextMuted, fontSize = 11.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MakingChargeType.entries.forEach { mode ->
                        val isSelected = mode == selectedMakingType
                        Surface(
                            onClick = { selectedMakingType = mode },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) Color(0x3310B981) else Color(0x14FFFFFF),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isSelected) GlassBorderEmerald else Color(0x22FFFFFF)
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = when (mode) {
                                    MakingChargeType.PERCENTAGE -> "Percentage (%)"
                                    MakingChargeType.PER_GRAM -> "Per Gram (₹/g)"
                                    MakingChargeType.FLAT_AMOUNT -> "Fixed (₹)"
                                },
                                modifier = Modifier.padding(vertical = 8.dp),
                                color = if (isSelected) LimeAccent else TextSecondary,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }

                // Making Charge Value Input
                OutlinedTextField(
                    value = makingChargeValueText,
                    onValueChange = { makingChargeValueText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = {
                        Text(
                            when (selectedMakingType) {
                                MakingChargeType.PERCENTAGE -> "Making Charge Percentage (e.g. 14%)"
                                MakingChargeType.PER_GRAM -> "Making Charge per Gram (₹)"
                                MakingChargeType.FLAT_AMOUNT -> "Total Flat Making Charge (₹)"
                            }
                        )
                    },
                    trailingIcon = {
                        Text(
                            when (selectedMakingType) {
                                MakingChargeType.PERCENTAGE -> "%"
                                MakingChargeType.PER_GRAM -> "₹/g"
                                MakingChargeType.FLAT_AMOUNT -> "₹"
                            },
                            color = FiroziElectric,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gold_making_charge_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                // Wastage % (V/A)
                OutlinedTextField(
                    value = wastagePercentText,
                    onValueChange = { wastagePercentText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Wastage / Melting Loss (V/A %)") },
                    trailingIcon = { Text("%", color = TextMuted) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                // Stones & BIS Hallmarking Fee
                OutlinedTextField(
                    value = stoneChargesText,
                    onValueChange = { stoneChargesText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Precious Stones + BIS Hallmarking (₹)") },
                    leadingIcon = { Text("₹", color = TextMuted) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                // Discount on subtotal
                OutlinedTextField(
                    value = discountText,
                    onValueChange = { discountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Promotional Discount / Festive Offer (₹)") },
                    leadingIcon = { Text("₹", color = LimeAccent) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                // Job Work (Customer-Supplied Gold) Toggle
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
                            text = "Job Work (Customer-Supplied Gold)",
                            color = TextPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (isJobWork) "Making charges taxed at 5% GST (Gold value untaxed)" else "Standard retail purchase (3% GST on gold & making charges)",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = isJobWork,
                        onCheckedChange = { isJobWork = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = EmeraldPrimary,
                            checkedTrackColor = Color(0x3310B981)
                        ),
                        modifier = Modifier.testTag("gold_job_work_switch")
                    )
                }

                // Jeweller Comparison Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Compare with Second Jeweller quote",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    Switch(
                        checked = enableComparison,
                        onCheckedChange = { enableComparison = it }
                    )
                }

                AnimatedVisibility(visible = enableComparison) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x1F38BDF8))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "2nd Jeweller Details (e.g. Local Goldsmith)",
                            color = FiroziElectric,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )

                        OutlinedTextField(
                            value = jewellerBName,
                            onValueChange = { jewellerBName = it },
                            label = { Text("Jeweller Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = jewellerBMakingPctText,
                                onValueChange = { jewellerBMakingPctText = it },
                                label = { Text("Making %") },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            OutlinedTextField(
                                value = jewellerBWastagePctText,
                                onValueChange = { jewellerBWastagePctText = it },
                                label = { Text("Wastage %") },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            )
                        }

                        OutlinedTextField(
                            value = jewellerBDiscountText,
                            onValueChange = { jewellerBDiscountText = it },
                            label = { Text("Discount (₹)") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }
            }
        }

        // C. Standardized Result Card with Charts, Breakdown & 4 Action Buttons
        val mutedTextColor = TextMuted
        val resultData = remember(primaryResult, primaryInput, selectedCityName, mutedTextColor) {
            val chartSlices = listOf(
                ChartSlice("Pure Gold Value", primaryResult.grossGoldValue, Color(0xFFFBBF24)),
                ChartSlice("Making Charges", primaryResult.makingChargeAmount, FiroziElectric),
                ChartSlice("Wastage & Stones", primaryResult.wastageChargeAmount + primaryResult.stonesAndHallmarkingCharge, AmberAccent),
                ChartSlice("Statutory GST (3%)", primaryResult.totalGstAmount, EmeraldPrimary)
            )

            val breakdownItems = if (primaryInput.isJobWork) {
                listOf(
                    ResultBreakdownItem("Customer's Own Gold (${primaryInput.weightGrams}g @ ₹${primaryInput.ratePerGram.toInt()}/g) [Not Payable]", CurrencyFormatter.formatInr(primaryResult.grossGoldValue), Color(0xFFFBBF24)),
                    ResultBreakdownItem("Making Charges", CurrencyFormatter.formatInr(primaryResult.makingChargeAmount), FiroziElectric),
                    ResultBreakdownItem("BIS Hallmarking Fee (₹45/piece)", CurrencyFormatter.formatInr(primaryResult.stonesAndHallmarkingCharge), mutedTextColor),
                    ResultBreakdownItem("GST on Making Charges (5%)", CurrencyFormatter.formatInr(primaryResult.makingGstAmount), EmeraldPrimary),
                    ResultBreakdownItem("GST on BIS Hallmarking (18%)", CurrencyFormatter.formatInr(primaryResult.hallmarkingGstAmount), EmeraldPrimary),
                    ResultBreakdownItem("Total Amount Payable", CurrencyFormatter.formatInr(primaryResult.finalPrice), LimeAccent, isPrimaryHighlight = true)
                )
            } else {
                listOf(
                    ResultBreakdownItem("Pure Gold Base Value (${primaryInput.weightGrams}g @ ₹${primaryInput.ratePerGram.toInt()}/g)", CurrencyFormatter.formatInr(primaryResult.grossGoldValue), Color(0xFFFBBF24)),
                    ResultBreakdownItem("Making Charges", CurrencyFormatter.formatInr(primaryResult.makingChargeAmount), FiroziElectric),
                    ResultBreakdownItem("BIS Hallmarking Fee (₹45/piece)", CurrencyFormatter.formatInr(primaryResult.stonesAndHallmarkingCharge), mutedTextColor),
                    ResultBreakdownItem("GST on Gold (3%)", CurrencyFormatter.formatInr(primaryResult.goldGstAmount), EmeraldPrimary),
                    ResultBreakdownItem("GST on Making Charges (3%)", CurrencyFormatter.formatInr(primaryResult.makingGstAmount), EmeraldPrimary),
                    ResultBreakdownItem("GST on BIS Hallmarking (18%)", CurrencyFormatter.formatInr(primaryResult.hallmarkingGstAmount), EmeraldPrimary),
                    ResultBreakdownItem("Total Jewellery Price (Gold + Making + Hallmark + GST)", CurrencyFormatter.formatInr(primaryResult.finalPrice), LimeAccent, isPrimaryHighlight = true)
                )
            }

            val metricChips = listOf(
                ResultMetricChip(if (primaryInput.isJobWork) "Payable / g" else "Cost / g", "₹${primaryResult.costPerGram.roundToInt()}/g", Icons.Default.Scale, LimeAccent),
                ResultMetricChip("Effective Making", "${"%.1f".format(primaryResult.effectiveMakingPercentage)}%", Icons.Default.Percent, FiroziElectric),
                ResultMetricChip("Total GST", CurrencyFormatter.formatCompactInr(primaryResult.totalGstAmount), Icons.Default.Receipt, EmeraldPrimary),
                ResultMetricChip("City Ref", selectedCityName, Icons.Default.Place, Color(0xFFFBBF24))
            )

            val notes = listOf(
                "Rate benchmark: ${primaryInput.purity.displayName} in $selectedCityName.",
                if (primaryInput.isJobWork) "Job Work: Making charges taxed at 5% GST; customer's own gold is untaxed." else "GST of 3% is statutory under Indian GST Council regulations for gold jewellery.",
                "BIS Hallmarking fee is ₹45 per piece + 18% GST ($45 × 1.18 = ₹53.10) under Bureau of Indian Standards regulations."
            )

            val headers = listOf("Component", "Amount (₹)", "Share (%)")
            val rows = if (primaryInput.isJobWork) {
                listOf(
                    listOf("Customer Gold (Not Payable)", CurrencyFormatter.formatInr(primaryResult.grossGoldValue), "-"),
                    listOf("Making Charges", CurrencyFormatter.formatInr(primaryResult.makingChargeAmount), "${"%.1f".format((primaryResult.makingChargeAmount / primaryResult.finalPrice) * 100.0)}%"),
                    listOf("BIS Hallmark Fee", CurrencyFormatter.formatInr(primaryResult.stonesAndHallmarkingCharge), "${"%.1f".format((primaryResult.stonesAndHallmarkingCharge / primaryResult.finalPrice) * 100.0)}%"),
                    listOf("GST on Making (5%)", CurrencyFormatter.formatInr(primaryResult.makingGstAmount), "${"%.1f".format((primaryResult.makingGstAmount / primaryResult.finalPrice) * 100.0)}%"),
                    listOf("GST on Hallmark (18%)", CurrencyFormatter.formatInr(primaryResult.hallmarkingGstAmount), "${"%.1f".format((primaryResult.hallmarkingGstAmount / primaryResult.finalPrice) * 100.0)}%"),
                    listOf("Total Payable", CurrencyFormatter.formatInr(primaryResult.finalPrice), "100.0%")
                )
            } else {
                listOf(
                    listOf("Pure Gold Value", CurrencyFormatter.formatInr(primaryResult.grossGoldValue), "${"%.1f".format(primaryResult.goldComponentPercentage)}%"),
                    listOf("Making & Wastage", CurrencyFormatter.formatInr(primaryResult.makingChargeAmount + primaryResult.wastageChargeAmount), "${"%.1f".format(primaryResult.makingAndWastagePercentage)}%"),
                    listOf("BIS Hallmark Fee", CurrencyFormatter.formatInr(primaryResult.stonesAndHallmarkingCharge), "${"%.1f".format(if (primaryResult.finalPrice > 0) (primaryResult.stonesAndHallmarkingCharge / primaryResult.finalPrice) * 100.0 else 0.0)}%"),
                    listOf("Total GST", CurrencyFormatter.formatInr(primaryResult.totalGstAmount), "${"%.1f".format(primaryResult.taxPercentage)}%"),
                    listOf("Final Estimated Price", CurrencyFormatter.formatInr(primaryResult.finalPrice), "100.0%")
                )
            }

            StandardResultData(
                calculatorTitle = "Gold Jewellery Making Charge Calculator",
                category = "Loans & Taxes",
                badgeTitle = if (primaryInput.isJobWork) "JOB WORK BREAKDOWN" else "JEWELLERY COST BREAKDOWN",
                badgeIcon = Icons.Default.Diamond,
                highlightBadgeText = if (primaryInput.isJobWork) "5% GST JOB WORK" else "3% GST COMPLIANT",
                primaryResultLabel = if (primaryInput.isJobWork) "Total Amount Payable (Making + Hallmark + Tax)" else "Final Estimated Jewellery Price",
                primaryResultValue = CurrencyFormatter.formatInr(primaryResult.finalPrice),
                primaryResultSubValue = "Effective Cost: ₹${primaryResult.costPerGram.roundToInt()}/g  •  Making: ${"%.1f".format(primaryResult.effectiveMakingPercentage)}%",
                breakdownItems = breakdownItems,
                chartSlices = chartSlices,
                chartCenterTitle = "₹${(primaryResult.finalPrice / 1000).toInt()}k",
                chartCenterSubtitle = "Total Cost",
                metricChips = metricChips,
                goalStatement = "Estimate retail jewellery purchase cost with city gold benchmark, making charges & statutory GST",
                planSummaryText = "Buying ${primaryInput.weightGrams}g of ${primaryInput.purity.displayName} in $selectedCityName with transparent itemization.",
                additionalNotes = notes,
                progressionHeaders = headers,
                progressionRows = rows
            )
        }

        StandardCalculatorResultCard(
            data = resultData,
            customChart = if (comparisonResult != null) {
                {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0x2210B981))
                            .border(1.dp, GlassBorderEmerald, RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "JEWELLER QUOTATION COMPARISON",
                            color = LimeAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(comparisonResult.jewellerAName, color = TextMuted, fontSize = 11.sp)
                                Text(
                                    CurrencyFormatter.formatInr(comparisonResult.jewellerAPrice),
                                    color = TextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(comparisonResult.jewellerBName, color = TextMuted, fontSize = 11.sp)
                                Text(
                                    CurrencyFormatter.formatInr(comparisonResult.jewellerBPrice),
                                    color = TextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        HorizontalDivider(color = Color(0x2610B981))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Cheaper Option: ${comparisonResult.cheaperJeweller}",
                                color = EmeraldPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Save ${CurrencyFormatter.formatInr(comparisonResult.priceDifference)} (${"%.1f".format(comparisonResult.savingsPercentage)}%)",
                                color = LimeAccent,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else null
        )
    }
}
