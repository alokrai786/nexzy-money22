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
import com.example.ui.components.ChartSlice
import com.example.ui.components.FinancialResultActionsRow
import com.example.ui.components.GlassCard
import com.example.ui.components.ResultBreakdownItem
import com.example.ui.components.ResultMetricChip
import com.example.ui.components.StandardCalculatorResultCard
import com.example.ui.components.StandardResultData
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

    var capitalGainsTab by remember { mutableIntStateOf(0) } // 0: Stocks, 1: Property, 2: Crypto
    var cryptoBuyCost by remember { mutableStateOf(100_000.0) }
    var cryptoSellValue by remember { mutableStateOf(250_000.0) }

    val cryptoResult = remember(cryptoBuyCost, cryptoSellValue) {
        FinancialCalculators.calculateCryptoTax(cryptoBuyCost, cryptoSellValue)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("capital_gains_calculator_view"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Mode Selector: Stocks, Property, Crypto
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0x1A10B981))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("Stocks & MF", "Property", "Crypto (VDA)").forEachIndexed { index, title ->
                val isSelected = capitalGainsTab == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) EmeraldPrimary else Color.Transparent)
                        .clickable {
                            capitalGainsTab = index
                            if (index == 0) selectedAsset = CapitalGainsAssetClass.LISTED_EQUITY
                            if (index == 1) selectedAsset = CapitalGainsAssetClass.REAL_ESTATE
                        }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        color = if (isSelected) Color.Black else TextSecondary,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 12.5.sp
                    )
                }
            }
        }

        if (capitalGainsTab == 2) {
            // Crypto (Section 115BBH) View
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 16.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Crypto & Virtual Digital Asset (VDA) Tax",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )

                    CalculatorSliderField(
                        label = "Crypto Acquisition Cost (Buy Price)",
                        valueText = CurrencyFormatter.formatInr(cryptoBuyCost),
                        currentValue = cryptoBuyCost.toFloat(),
                        valueRange = 5_000f..2_000_000f,
                        steps = 39,
                        onValueChange = { cryptoBuyCost = it.toDouble() }
                    )

                    CalculatorSliderField(
                        label = "Crypto Sale Consideration (Sell Price)",
                        valueText = CurrencyFormatter.formatInr(cryptoSellValue),
                        currentValue = cryptoSellValue.toFloat(),
                        valueRange = 5_000f..3_000_000f,
                        steps = 59,
                        onValueChange = { cryptoSellValue = it.toDouble() }
                    )
                }
            }

            val cryptoSlices = remember(cryptoResult) {
                listOf(
                    ChartSlice("Net In-Hand", cryptoResult.netInHand, EmeraldPrimary),
                    ChartSlice("Tax (31.2%)", cryptoResult.totalTaxPayable, Color(0xFFF43F5E)),
                    ChartSlice("TDS 1%", cryptoResult.tds1Percent, Color(0xFFFBBF24))
                )
            }

            val cryptoStandardData = StandardResultData(
                calculatorTitle = "Crypto Tax (Section 115BBH)",
                calculatorCategory = "Loans & Taxes",
                description = "Flat 30% tax on Virtual Digital Assets (VDAs) + 4% health & education cess with 1% TDS under Section 194S.",
                primaryResultLabel = "Net Realization In-Hand",
                primaryResultValue = CurrencyFormatter.formatInr(cryptoResult.netInHand),
                donutSlices = cryptoSlices,
                donutCenterTitle = CurrencyFormatter.formatCompactInr(cryptoResult.netInHand),
                donutCenterSubtitle = "Net Proceeds",
                breakdownItems = listOf(
                    ResultBreakdownItem("Net In-Hand Proceeds", CurrencyFormatter.formatInr(cryptoResult.netInHand), EmeraldPrimary, isPrimaryHighlight = true),
                    ResultBreakdownItem("Flat 30% Tax + 4% Cess (31.2%)", CurrencyFormatter.formatInr(cryptoResult.totalTaxPayable), Color(0xFFFDA4AF), isPrimaryHighlight = true),
                    ResultBreakdownItem("1% TDS Withheld (Sec 194S)", CurrencyFormatter.formatInr(cryptoResult.tds1Percent), Color(0xFFFBBF24)),
                    ResultBreakdownItem("Net Crypto Capital Profit", CurrencyFormatter.formatInr(cryptoResult.profit), TextPrimary)
                ),
                metricChips = listOf(
                    ResultMetricChip("Acquisition Cost", CurrencyFormatter.formatCompactInr(cryptoBuyCost), Icons.Default.Payments),
                    ResultMetricChip("Sale Value", CurrencyFormatter.formatCompactInr(cryptoSellValue), Icons.Default.TrendingUp),
                    ResultMetricChip("Gross Profit", CurrencyFormatter.formatCompactInr(cryptoResult.profit), Icons.Default.CurrencyBitcoin),
                    ResultMetricChip("Tax Rate", "31.2% Flat", Icons.Default.Shield)
                ),
                goalStatement = "Net realization from crypto sale: ${CurrencyFormatter.formatInr(cryptoResult.netInHand)} after paying ${CurrencyFormatter.formatInr(cryptoResult.totalTaxPayable)} tax.",
                planSummaryText = "Buy: ${CurrencyFormatter.formatInr(cryptoBuyCost)}, Sell: ${CurrencyFormatter.formatInr(cryptoSellValue)}, Profit: ${CurrencyFormatter.formatInr(cryptoResult.profit)}, Tax: ${CurrencyFormatter.formatInr(cryptoResult.totalTaxPayable)}, Net In-Hand: ${CurrencyFormatter.formatInr(cryptoResult.netInHand)}.",
                additionalNotes = listOf(
                    "Section 115BBH does not allow deduction of any expenses (such as internet, mining rigs, electricity) except acquisition cost.",
                    "Losses in one crypto cannot be set off against gains in another crypto or any other income head.",
                    "No basic exemption limit applies against VDA gains.",
                    "TDS under Section 194S can be claimed as a credit when filing your Annual ITR-2 / ITR-3."
                )
            )

            StandardCalculatorResultCard(data = cryptoStandardData)
        } else {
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

        val capitalGainsSlices = remember(result) {
            listOf(
                ChartSlice("Net In-Hand", result.netPostTaxInHand, EmeraldPrimary),
                ChartSlice("Tax Payable", result.totalTaxPayable, Color(0xFFF43F5E)),
                ChartSlice("Exemption", result.exemptionSection112AUsed, LimeAccent)
            )
        }

        val standardData = StandardResultData(
            calculatorTitle = "Capital Gains Tax Engine (FY 2025–26)",
            calculatorCategory = "Loans & Taxes",
            description = "Statutory capital gains calculation under Finance Act 2024 for ${selectedAsset.displayName} (${result.statutorySection}).",
            primaryResultLabel = if (result.isLoss) "Capital Loss" else "Total Capital Gains Tax",
            primaryResultValue = if (result.isLoss) CurrencyFormatter.formatInr(kotlin.math.abs(result.grossGainOrLoss)) else CurrencyFormatter.formatInr(result.totalTaxPayable),
            donutSlices = capitalGainsSlices,
            donutCenterTitle = CurrencyFormatter.formatCompactInr(result.totalTaxPayable),
            donutCenterSubtitle = if (result.isLoss) "Loss" else "Tax Due",
            breakdownItems = listOf(
                ResultBreakdownItem("Net Post-Tax In-Hand Proceeds", CurrencyFormatter.formatInr(result.netPostTaxInHand), EmeraldPrimary, isPrimaryHighlight = true),
                ResultBreakdownItem("Total Tax Payable (${result.baseTaxRatePercent}% + 4% cess)", CurrencyFormatter.formatInr(result.totalTaxPayable), Color(0xFFFDA4AF), isPrimaryHighlight = true),
                ResultBreakdownItem(if (result.isLoss) "Gross Capital Loss" else "Gross Capital Gain", CurrencyFormatter.formatInr(kotlin.math.abs(result.grossGainOrLoss)), TextPrimary),
                ResultBreakdownItem("Net Taxable Gain", CurrencyFormatter.formatInr(result.taxableGain), Color(0xFF38BDF8)),
                ResultBreakdownItem("Exemption (Sec 112A up to ₹1.25L)", CurrencyFormatter.formatInr(result.exemptionSection112AUsed), LimeAccent)
            ),
            metricChips = listOf(
                ResultMetricChip("Asset", selectedAsset.shortName, Icons.Default.Category),
                ResultMetricChip("Holding", "${result.holdingPeriodMonths} Months", Icons.Default.Schedule),
                ResultMetricChip("Type", if (result.isLongTerm) "LTCG" else "STCG", Icons.Default.Stars),
                ResultMetricChip("Base Rate", "${result.baseTaxRatePercent}%", Icons.Default.Percent)
            ),
            goalStatement = "Capital gains on ${selectedAsset.displayName}: ${CurrencyFormatter.formatInr(result.totalTaxPayable)} tax due with ${CurrencyFormatter.formatInr(result.netPostTaxInHand)} net in-hand.",
            planSummaryText = "Capital Gains (${selectedAsset.displayName}): Buy: ${CurrencyFormatter.formatInr(result.buyPrice)}, Sell: ${CurrencyFormatter.formatInr(result.sellPrice)}, Holding: ${result.holdingPeriodMonths}m, Classification: ${if (result.isLongTerm) "LTCG" else "STCG"}, Exemption Used: ${CurrencyFormatter.formatInr(result.exemptionSection112AUsed)}, Tax Payable: ${CurrencyFormatter.formatInr(result.totalTaxPayable)}, Net Post-Tax: ${CurrencyFormatter.formatInr(result.netPostTaxInHand)}.",
            additionalNotes = result.statutoryNotes
        )

        StandardCalculatorResultCard(data = standardData)
        }
    }
}
