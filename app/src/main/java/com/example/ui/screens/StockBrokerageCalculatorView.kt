package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AppDatabase
import com.example.data.repository.SavedCalculationPlanRepository
import com.example.domain.calculator.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.CurrencyFormatter
import kotlinx.coroutines.launch
import java.math.BigDecimal

@Composable
fun StockBrokerageCalculatorView(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val database = remember { AppDatabase.getInstance(context) }
    val planRepository = remember {
        SavedCalculationPlanRepository(database.savedCalculationPlanDao(), database.historyDao())
    }

    var selectedPreset by remember { mutableStateOf(StockBrokeragePresets.NSE_DISCOUNT_CAPPED_20) }
    var tradingMode by remember { mutableStateOf(EquityTradingMode.EQUITY_DELIVERY) }

    var buyTurnoverText by remember { mutableStateOf("50000") }
    var sellTurnoverText by remember { mutableStateOf("55000") }
    var brokeragePercentText by remember { mutableStateOf(selectedPreset.deliveryBrokeragePercent.toPlainString()) }
    var hasBrokerageCap by remember { mutableStateOf(selectedPreset.deliveryBrokerageCapPerOrder != null) }
    var brokerageCapText by remember { mutableStateOf(selectedPreset.deliveryBrokerageCapPerOrder?.toPlainString() ?: "20") }
    var buyOrdersText by remember { mutableStateOf("1") }
    var sellOrdersText by remember { mutableStateOf("1") }

    var sttRateText by remember { mutableStateOf(selectedPreset.deliverySttRatePercent.toPlainString()) }
    var exchangeRateText by remember { mutableStateOf(selectedPreset.exchangeTransactionChargeRatePercent.toPlainString()) }
    var sebiFeeRateText by remember { mutableStateOf(selectedPreset.sebiTurnoverFeeRatePercent.toPlainString()) }
    var gstRateText by remember { mutableStateOf(selectedPreset.gstRatePercent.toPlainString()) }
    var stampDutyRateText by remember { mutableStateOf(selectedPreset.deliveryStampDutyRatePercent.toPlainString()) }
    var dpChargeText by remember { mutableStateOf(selectedPreset.deliveryDpCharge.toPlainString()) }
    var includeDpInGst by remember { mutableStateOf(false) }

    fun applyPresetAndMode(preset: BrokerageRatePreset, mode: EquityTradingMode) {
        selectedPreset = preset
        tradingMode = mode
        if (mode == EquityTradingMode.EQUITY_DELIVERY) {
            brokeragePercentText = preset.deliveryBrokeragePercent.toPlainString()
            hasBrokerageCap = preset.deliveryBrokerageCapPerOrder != null
            brokerageCapText = preset.deliveryBrokerageCapPerOrder?.toPlainString() ?: "20"
            sttRateText = preset.deliverySttRatePercent.toPlainString()
            stampDutyRateText = preset.deliveryStampDutyRatePercent.toPlainString()
            dpChargeText = preset.deliveryDpCharge.toPlainString()
        } else {
            brokeragePercentText = preset.intradayBrokeragePercent.toPlainString()
            hasBrokerageCap = preset.intradayBrokerageCapPerOrder != null
            brokerageCapText = preset.intradayBrokerageCapPerOrder?.toPlainString() ?: "20"
            sttRateText = preset.intradaySttRatePercent.toPlainString()
            stampDutyRateText = preset.intradayStampDutyRatePercent.toPlainString()
        }
        exchangeRateText = preset.exchangeTransactionChargeRatePercent.toPlainString()
        sebiFeeRateText = preset.sebiTurnoverFeeRatePercent.toPlainString()
        gstRateText = preset.gstRatePercent.toPlainString()
    }

    val buyTurnoverVal = if (buyTurnoverText.isBlank()) BigDecimal.ZERO else buyTurnoverText.toBigDecimalOrNull()
    val sellTurnoverVal = if (sellTurnoverText.isBlank()) BigDecimal.ZERO else sellTurnoverText.toBigDecimalOrNull()
    val brokeragePctVal = brokeragePercentText.toBigDecimalOrNull()
    val brokerageCapVal = if (!hasBrokerageCap) null else brokerageCapText.toBigDecimalOrNull()
    val buyOrderCountVal = buyOrdersText.toIntOrNull()
    val sellOrderCountVal = sellOrdersText.toIntOrNull()
    val sttRateVal = sttRateText.toBigDecimalOrNull()
    val exchangeRateVal = exchangeRateText.toBigDecimalOrNull()
    val sebiRateVal = if (sebiFeeRateText.isBlank()) BigDecimal.ZERO else sebiFeeRateText.toBigDecimalOrNull()
    val gstRateVal = gstRateText.toBigDecimalOrNull()
    val stampRateVal = stampDutyRateText.toBigDecimalOrNull()
    val dpChargeVal = if (dpChargeText.isBlank()) BigDecimal.ZERO else dpChargeText.toBigDecimalOrNull()

    val turnoverError = when {
        buyTurnoverVal == null || buyTurnoverVal < BigDecimal.ZERO -> "Buy turnover cannot be negative"
        sellTurnoverVal == null || sellTurnoverVal < BigDecimal.ZERO -> "Sell turnover cannot be negative"
        buyTurnoverVal.add(sellTurnoverVal) <= BigDecimal.ZERO -> "Enter Buy or Sell turnover greater than ₹0"
        else -> null
    }
    val ordersError = when {
        buyOrderCountVal == null || buyOrderCountVal < 0 -> "Invalid buy order count"
        sellOrderCountVal == null || sellOrderCountVal < 0 -> "Invalid sell order count"
        buyTurnoverVal != null && buyTurnoverVal > BigDecimal.ZERO && buyOrderCountVal <= 0 -> "Buy order count must be >= 1"
        sellTurnoverVal != null && sellTurnoverVal > BigDecimal.ZERO && sellOrderCountVal <= 0 -> "Sell order count must be >= 1"
        else -> null
    }
    val ratesError = when {
        brokeragePctVal == null || brokeragePctVal < BigDecimal.ZERO -> "Invalid brokerage %"
        hasBrokerageCap && (brokerageCapVal == null || brokerageCapVal < BigDecimal.ZERO) -> "Invalid brokerage cap"
        sttRateVal == null || sttRateVal < BigDecimal.ZERO -> "Invalid STT rate %"
        exchangeRateVal == null || exchangeRateVal < BigDecimal.ZERO -> "Invalid exchange rate %"
        sebiRateVal == null || sebiRateVal < BigDecimal.ZERO -> "Invalid SEBI rate %"
        gstRateVal == null || gstRateVal < BigDecimal.ZERO -> "Invalid GST rate %"
        stampRateVal == null || stampRateVal < BigDecimal.ZERO -> "Invalid stamp duty rate %"
        dpChargeVal == null || dpChargeVal < BigDecimal.ZERO -> "Invalid DP charge"
        else -> null
    }

    val inputsValid = turnoverError == null && ordersError == null && ratesError == null

    val evaluation = remember(
        tradingMode, buyTurnoverVal, sellTurnoverVal, brokeragePctVal, hasBrokerageCap,
        brokerageCapVal, buyOrderCountVal, sellOrderCountVal, sttRateVal, exchangeRateVal,
        sebiRateVal, gstRateVal, stampRateVal, dpChargeVal, includeDpInGst, inputsValid
    ) {
        if (!inputsValid) null
        else StockBrokerageCalculator.calculateValidated(
            StockBrokerageInputs(
                tradingMode = tradingMode,
                buyTurnover = buyTurnoverVal!!,
                sellTurnover = sellTurnoverVal!!,
                brokeragePercent = brokeragePctVal!!,
                brokerageCapPerOrder = if (hasBrokerageCap) brokerageCapVal else null,
                buyOrderCount = buyOrderCountVal!!,
                sellOrderCount = sellOrderCountVal!!,
                sttRatePercent = sttRateVal!!,
                exchangeTransactionChargeRatePercent = exchangeRateVal!!,
                sebiTurnoverFeeRatePercent = sebiRateVal!!,
                gstRatePercent = gstRateVal!!,
                stampDutyRatePercent = stampRateVal!!,
                dpCharge = dpChargeVal!!,
                includeDpChargeInGstBase = includeDpInGst
            )
        )
    }

    val validResult = (evaluation as? StockBrokerageValidationResult.Valid)?.result

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stock_brokerage_calculator_view"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Explicit Assumption / Preset Disclosure Banner
        Surface(
            color = Color(0x1AF59E0B),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, Color(0x4DF59E0B)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Default.Info, contentDescription = "Rate disclosure", tint = AmberAccent, modifier = Modifier.size(20.dp))
                Text(
                    text = "${selectedPreset.assumptionDisclosure} Estimate only — actual broker contract-note charges may differ.",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
        }

        // Delivery vs Intraday Mode Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ChipUnselectedBg)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            EquityTradingMode.entries.forEach { itemMode ->
                val selected = tradingMode == itemMode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) EmeraldPrimary else Color.Transparent)
                        .clickable { applyPresetAndMode(selectedPreset, itemMode) }
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                        .testTag("brokerage_mode_${itemMode.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = itemMode.label,
                        color = if (selected) Color.White else TextSecondary,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 12.5.sp
                    )
                }
            }
        }

        // Broker/Exchange Benchmark Presets (Editable)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "ILLUSTRATIVE RATE PRESETS (ALL FIELDS EDITABLE BELOW)",
                color = TextSecondary,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StockBrokeragePresets.ALL_PRESETS.forEach { preset ->
                    FilterChip(
                        selected = selectedPreset.id == preset.id,
                        onClick = { applyPresetAndMode(preset, tradingMode) },
                        label = { Text(preset.label, fontSize = 11.sp) },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("brokerage_preset_${preset.id}")
                    )
                }
            }
        }

        // Turnover & Orders Card
        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "TURNOVER & ORDER COUNTS",
                    color = EmeraldPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(modifier = Modifier.weight(1.4f)) {
                        StockDecimalField(
                            value = buyTurnoverText,
                            onValueChange = { buyTurnoverText = it },
                            label = "Buy Turnover (₹)",
                            error = null,
                            parsedAmount = buyTurnoverVal,
                            testTag = "brokerage_buy_turnover_input"
                        )
                    }
                    Box(modifier = Modifier.weight(0.8f)) {
                        OutlinedTextField(
                            value = buyOrdersText,
                            onValueChange = { raw -> buyOrdersText = raw.filter { it.isDigit() } },
                            label = { Text("Buy Orders", fontSize = 11.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("brokerage_buy_orders_input")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(modifier = Modifier.weight(1.4f)) {
                        StockDecimalField(
                            value = sellTurnoverText,
                            onValueChange = { sellTurnoverText = it },
                            label = "Sell Turnover (₹)",
                            error = null,
                            parsedAmount = sellTurnoverVal,
                            testTag = "brokerage_sell_turnover_input"
                        )
                    }
                    Box(modifier = Modifier.weight(0.8f)) {
                        OutlinedTextField(
                            value = sellOrdersText,
                            onValueChange = { raw -> sellOrdersText = raw.filter { it.isDigit() } },
                            label = { Text("Sell Orders", fontSize = 11.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("brokerage_sell_orders_input")
                        )
                    }
                }

                if (turnoverError != null || ordersError != null) {
                    Text(
                        text = turnoverError ?: ordersError ?: "",
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 11.5.sp
                    )
                }

                HorizontalDivider(color = DividerColor)

                Text(
                    text = "BROKERAGE & STATUTORY RATES (EDITABLE)",
                    color = EmeraldPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        StockDecimalField(
                            value = brokeragePercentText,
                            onValueChange = { brokeragePercentText = it },
                            label = "Brokerage (%)",
                            error = null,
                            parsedAmount = null,
                            isCurrency = false,
                            suffix = "%",
                            testTag = "brokerage_pct_input"
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        StockDecimalField(
                            value = if (hasBrokerageCap) brokerageCapText else "",
                            onValueChange = { brokerageCapText = it },
                            label = if (hasBrokerageCap) "Cap / Order (₹)" else "Uncapped %",
                            error = null,
                            parsedAmount = null,
                            isCurrency = hasBrokerageCap,
                            testTag = "brokerage_cap_input"
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Apply per-order brokerage cap (e.g. max ₹20/order)",
                        color = TextSecondary,
                        fontSize = 11.5.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = hasBrokerageCap,
                        onCheckedChange = { hasBrokerageCap = it },
                        modifier = Modifier.testTag("brokerage_cap_toggle")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        StockDecimalField(
                            value = sttRateText,
                            onValueChange = { sttRateText = it },
                            label = if (tradingMode == EquityTradingMode.EQUITY_DELIVERY) "STT % (Buy+Sell)" else "STT % (Sell Only)",
                            error = null,
                            parsedAmount = null,
                            isCurrency = false,
                            suffix = "%",
                            testTag = "brokerage_stt_rate_input"
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        StockDecimalField(
                            value = exchangeRateText,
                            onValueChange = { exchangeRateText = it },
                            label = "Exchange Txn (%)",
                            error = null,
                            parsedAmount = null,
                            isCurrency = false,
                            suffix = "%",
                            testTag = "brokerage_exchange_rate_input"
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        StockDecimalField(
                            value = gstRateText,
                            onValueChange = { gstRateText = it },
                            label = "GST Rate (%)",
                            error = null,
                            parsedAmount = null,
                            isCurrency = false,
                            suffix = "%",
                            testTag = "brokerage_gst_rate_input"
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        StockDecimalField(
                            value = stampDutyRateText,
                            onValueChange = { stampDutyRateText = it },
                            label = "Stamp Duty % (Buy)",
                            error = null,
                            parsedAmount = null,
                            isCurrency = false,
                            suffix = "%",
                            testTag = "brokerage_stamp_duty_input"
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        StockDecimalField(
                            value = sebiFeeRateText,
                            onValueChange = { sebiFeeRateText = it },
                            label = "SEBI Turnover (%)",
                            error = null,
                            parsedAmount = null,
                            isCurrency = false,
                            suffix = "%",
                            testTag = "brokerage_sebi_rate_input"
                        )
                    }
                    if (tradingMode == EquityTradingMode.EQUITY_DELIVERY) {
                        Box(modifier = Modifier.weight(1f)) {
                            StockDecimalField(
                                value = dpChargeText,
                                onValueChange = { dpChargeText = it },
                                label = "DP Charge (Sell ₹)",
                                error = null,
                                parsedAmount = null,
                                testTag = "brokerage_dp_charge_input"
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(top = 12.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = "DP Charge: ₹0 (Intraday exempt)",
                                color = EmeraldLight,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                if (tradingMode == EquityTradingMode.EQUITY_DELIVERY) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Add 18% GST on DP charge (turn off if DP already includes GST)",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = includeDpInGst,
                            onCheckedChange = { includeDpInGst = it },
                            modifier = Modifier.testTag("brokerage_dp_gst_switch")
                        )
                    }
                }

                if (ratesError != null) {
                    Text(ratesError, color = MaterialTheme.colorScheme.error, fontSize = 11.5.sp)
                }
            }
        }

        if (validResult != null) {
            val secondaryColor = TextSecondary
            val standardData = remember(validResult, secondaryColor) {
                val slices = listOf(
                    ChartSlice("Brokerage", validResult.brokerage.toDouble(), FiroziElectric),
                    ChartSlice("STT", validResult.stt.toDouble(), AmberAccent),
                    ChartSlice("GST", validResult.gst.toDouble(), GenZPink),
                    ChartSlice("Stamp + Exch + DP", (validResult.stampDuty + validResult.exchangeTransactionCharges + validResult.sebiTurnoverFee + validResult.dpCharges).toDouble(), EmeraldPrimary)
                ).filter { it.value > 0 }

                val breakdown = buildList {
                    add(
                        ResultBreakdownItem(
                            "Total Turnover (Buy + Sell)",
                            CurrencyFormatter.formatInr(validResult.totalTurnover, showDecimals = true),
                            FiroziElectric
                        )
                    )
                    add(
                        ResultBreakdownItem(
                            "Brokerage (Buy ${CurrencyFormatter.formatInr(validResult.buyBrokerage, true)} + Sell ${CurrencyFormatter.formatInr(validResult.sellBrokerage, true)})",
                            CurrencyFormatter.formatInr(validResult.brokerage, showDecimals = true),
                            Color(0xFF38BDF8)
                        )
                    )
                    add(
                        ResultBreakdownItem(
                            if (validResult.tradingMode == EquityTradingMode.EQUITY_DELIVERY) "STT (Buy + Sell Delivery)" else "STT (Sell Leg Intraday)",
                            CurrencyFormatter.formatInr(validResult.stt, showDecimals = true),
                            AmberAccent
                        )
                    )
                    add(
                        ResultBreakdownItem(
                            "Exchange Transaction Charges",
                            CurrencyFormatter.formatInr(validResult.exchangeTransactionCharges, showDecimals = true),
                            Color(0xFFA78BFA)
                        )
                    )
                    if (validResult.sebiTurnoverFee > BigDecimal.ZERO) {
                        add(
                            ResultBreakdownItem(
                                "SEBI Turnover Fee",
                                CurrencyFormatter.formatInr(validResult.sebiTurnoverFee, showDecimals = true),
                                secondaryColor
                            )
                        )
                    }
                    add(
                        ResultBreakdownItem(
                            "Stamp Duty (Buy Turnover)",
                            CurrencyFormatter.formatInr(validResult.stampDuty, showDecimals = true),
                            SageGreen
                        )
                    )
                    add(
                        ResultBreakdownItem(
                            if (validResult.tradingMode == EquityTradingMode.EQUITY_DELIVERY) "DP Charges (Delivery Sell)" else "DP Charges (Not Applicable)",
                            CurrencyFormatter.formatInr(validResult.dpCharges, showDecimals = true),
                            Color(0xFFF472B6)
                        )
                    )
                    add(
                        ResultBreakdownItem(
                            "GST (Base: ${CurrencyFormatter.formatInr(validResult.gstTaxableBase, true)})",
                            CurrencyFormatter.formatInr(validResult.gst, showDecimals = true),
                            GenZPink
                        )
                    )
                    add(
                        ResultBreakdownItem(
                            "Total Estimated Transaction Charges",
                            CurrencyFormatter.formatInr(validResult.totalEstimatedTransactionCharges, showDecimals = true),
                            LimeAccent,
                            isPrimaryHighlight = true
                        )
                    )
                }

                val chips = listOf(
                    ResultMetricChip("Mode", validResult.tradingMode.label, Icons.Default.SwapHoriz),
                    ResultMetricChip("Turnover %", "${validResult.effectiveChargePercentOfTurnover}%", Icons.Default.Percent),
                    ResultMetricChip("Break-Even Move", "${validResult.breakEvenPointsPercent}%", Icons.Default.Balance)
                )

                StandardResultData(
                    calculatorTitle = "Stock Brokerage & Charges",
                    category = "Investing & Wealth",
                    badgeTitle = if (validResult.tradingMode == EquityTradingMode.EQUITY_DELIVERY) "DELIVERY ESTIMATE" else "INTRADAY ESTIMATE",
                    badgeIcon = Icons.Default.ReceiptLong,
                    highlightBadgeText = "${validResult.effectiveChargePercentOfTurnover}% of Turnover",
                    primaryResultLabel = "Total Estimated Transaction Charges",
                    primaryResultValue = CurrencyFormatter.formatInr(validResult.totalEstimatedTransactionCharges, showDecimals = true),
                    primaryResultSubValue = "Total Turnover: ${CurrencyFormatter.formatInr(validResult.totalTurnover, showDecimals = true)}  •  Break-Even Move: ${validResult.breakEvenPointsPercent}%",
                    chartSlices = slices,
                    chartCenterTitle = CurrencyFormatter.formatInr(validResult.totalEstimatedTransactionCharges, showDecimals = true),
                    chartCenterSubtitle = "Est. Charges",
                    breakdownItems = breakdown,
                    metricChips = chips,
                    goalStatement = "Estimated ${validResult.tradingMode.label} charges: ${CurrencyFormatter.formatInr(validResult.totalEstimatedTransactionCharges, showDecimals = true)} on ${CurrencyFormatter.formatInr(validResult.totalTurnover, showDecimals = true)} turnover.",
                    planSummaryText = "Mode: ${validResult.tradingMode.label}, Turnover: ${CurrencyFormatter.formatInr(validResult.totalTurnover, true)}, Brokerage: ${CurrencyFormatter.formatInr(validResult.brokerage, true)}, STT: ${CurrencyFormatter.formatInr(validResult.stt, true)}, Total Charges: ${CurrencyFormatter.formatInr(validResult.totalEstimatedTransactionCharges, true)}.",
                    additionalNotes = listOf(
                        "Illustrative estimate only; actual contract-note levies depend on broker plan, exchange, and applicable regulatory circulars.",
                        "DP charges apply solely to Equity Delivery sell transactions and are excluded in Intraday."
                    )
                )
            }

            StandardCalculatorResultCard(
                data = standardData,
                modifier = Modifier.testTag("stock_brokerage_result_card")
            )

            Button(
                onClick = {
                    coroutineScope.launch {
                        val summary = "${validResult.tradingMode.label} | Turnover: ${CurrencyFormatter.formatInr(validResult.totalTurnover, true)} | Charges: ${CurrencyFormatter.formatInr(validResult.totalEstimatedTransactionCharges, true)} (${validResult.effectiveChargePercentOfTurnover}%)"
                        planRepository.saveGenericPlan(
                            planType = "STOCK_BROKERAGE",
                            title = "Brokerage (${validResult.tradingMode.label} • ${CurrencyFormatter.formatCompactInr(validResult.totalTurnover)})",
                            userNotes = selectedPreset.label,
                            rawResultJson = summary
                        )
                        Toast.makeText(context, "Saved Brokerage estimate to History!", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btn_save_stock_brokerage_scenario"),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.BookmarkBorder, contentDescription = "Save scenario", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save Scenario to History", fontWeight = FontWeight.Bold)
            }
        }

        HowItIsCalculatedCard(
            formulaTitle = "Indian Equity Charges Breakdown Formulas",
            formulaExpression = "Leg Brokerage = min(Leg Turnover × Brokerage%, Cap × Order Count)\n" +
                "STT: Delivery = (Buy + Sell) × STT%  |  Intraday = Sell × STT%\n" +
                "Exchange Txn = (Buy + Sell) × Exchange Rate%\n" +
                "Stamp Duty = Buy Turnover × Stamp Duty%\n" +
                "DP Charge = Applied only on Delivery Sell (> ₹0)\n" +
                "GST = (Brokerage + Exchange + SEBI Fee) × GST%",
            workedExampleTitle = "Worked Example (₹50k Buy + ₹55k Sell Delivery, 1+1 orders, 0.05% ₹20 cap)",
            workedExampleDetails = listOf(
                "Total Turnover = ₹1,05,000.00",
                "Brokerage = ₹20.00 (Buy) + ₹20.00 (Sell) = ₹40.00",
                "STT (0.1% Buy+Sell) = ₹105.00; Stamp Duty (0.015% Buy) = ₹7.50",
                "NSE Exchange Txn (0.00297%) = ₹3.12; DP Charge = ₹15.93",
                "GST (18% on Brokerage + Exch) = ₹7.76",
                "Total Estimated Charges ≈ ₹179.31 (excluding optional SEBI fee)"
            )
        )

        EducationalDisclaimerCard()
    }
}
