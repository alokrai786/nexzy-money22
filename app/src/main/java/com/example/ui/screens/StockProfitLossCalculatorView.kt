package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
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
fun StockProfitLossCalculatorView(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val database = remember { AppDatabase.getInstance(context) }
    val planRepository = remember {
        SavedCalculationPlanRepository(database.savedCalculationPlanDao(), database.historyDao())
    }
    val isDark = LocalIsDarkTheme.current

    var mode by remember { mutableStateOf(StockProfitLossMode.REALIZED) }
    var buyPriceText by remember { mutableStateOf("500") }
    var sellPriceText by remember { mutableStateOf("620") }
    var quantityText by remember { mutableStateOf("100") }
    var buyChargesText by remember { mutableStateOf("50") }
    var sellChargesText by remember { mutableStateOf("80") }

    val buyPriceVal = buyPriceText.toBigDecimalOrNull()
    val sellPriceVal = sellPriceText.toBigDecimalOrNull()
    val qtyVal = quantityText.toLongOrNull()
    val buyChargesVal = if (buyChargesText.isBlank()) BigDecimal.ZERO else buyChargesText.toBigDecimalOrNull()
    val sellChargesVal = if (sellChargesText.isBlank()) BigDecimal.ZERO else sellChargesText.toBigDecimalOrNull()

    val buyPriceError = when {
        buyPriceText.isBlank() -> "Buy price is required"
        buyPriceVal == null || buyPriceVal <= BigDecimal.ZERO -> "Buy price must be greater than ₹0"
        else -> null
    }
    val sellPriceError = when {
        sellPriceText.isBlank() -> if (mode == StockProfitLossMode.REALIZED) "Sell price is required" else "Market price is required"
        sellPriceVal == null || sellPriceVal < BigDecimal.ZERO -> "Price cannot be negative"
        else -> null
    }
    val quantityError = when {
        quantityText.isBlank() -> "Quantity is required"
        qtyVal == null || qtyVal <= 0L -> "Quantity must be at least 1 share"
        else -> null
    }
    val buyChargesError = when {
        buyChargesVal == null || buyChargesVal < BigDecimal.ZERO -> "Buy charges cannot be negative"
        else -> null
    }
    val sellChargesError = when {
        sellChargesVal == null || sellChargesVal < BigDecimal.ZERO -> "Sell charges cannot be negative"
        else -> null
    }

    val inputsValid = buyPriceError == null &&
        sellPriceError == null &&
        quantityError == null &&
        buyChargesError == null &&
        sellChargesError == null

    val evaluation = remember(
        mode, buyPriceVal, sellPriceVal, qtyVal, buyChargesVal, sellChargesVal, inputsValid
    ) {
        if (!inputsValid) {
            null
        } else {
            StockProfitLossCalculator.calculateValidated(
                StockProfitLossInputs(
                    buyPricePerShare = buyPriceVal!!,
                    sellOrCurrentPricePerShare = sellPriceVal!!,
                    quantity = qtyVal!!,
                    buySideCharges = buyChargesVal!!,
                    sellSideCharges = sellChargesVal!!,
                    mode = mode
                )
            )
        }
    }

    val validResult = (evaluation as? StockProfitLossValidationResult.Valid)?.result

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stock_profit_loss_calculator_view"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Realized vs Unrealized Mode Selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ChipUnselectedBg)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            StockProfitLossMode.entries.forEach { itemMode ->
                val selected = mode == itemMode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) EmeraldPrimary else Color.Transparent)
                        .clickable { mode = itemMode }
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                        .testTag("stock_pnl_mode_${itemMode.name.lowercase()}"),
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

        // Inputs Card
        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (mode == StockProfitLossMode.REALIZED) "TRADE EXECUTION DETAILS" else "CURRENT HOLDING POSITION",
                    color = EmeraldPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )

                StockDecimalField(
                    value = buyPriceText,
                    onValueChange = { buyPriceText = it },
                    label = "Buy Price per Share (₹)",
                    error = buyPriceError,
                    parsedAmount = buyPriceVal,
                    testTag = "stock_pnl_buy_price_input"
                )

                StockDecimalField(
                    value = sellPriceText,
                    onValueChange = { sellPriceText = it },
                    label = if (mode == StockProfitLossMode.REALIZED) {
                        "Sell Price per Share (₹)"
                    } else {
                        "Current Market Price (CMP) per Share (₹)"
                    },
                    error = sellPriceError,
                    parsedAmount = sellPriceVal,
                    testTag = "stock_pnl_sell_price_input"
                )

                OutlinedTextField(
                    value = quantityText,
                    onValueChange = { raw -> quantityText = raw.filter { it.isDigit() } },
                    label = { Text("Number of Shares (Quantity)", fontSize = 12.sp) },
                    isError = quantityError != null,
                    supportingText = quantityError?.let { err -> { Text(err) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stock_pnl_quantity_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        StockDecimalField(
                            value = buyChargesText,
                            onValueChange = { buyChargesText = it },
                            label = "Buy Charges (₹)",
                            error = buyChargesError,
                            parsedAmount = null,
                            testTag = "stock_pnl_buy_charges_input"
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        StockDecimalField(
                            value = sellChargesText,
                            onValueChange = { sellChargesText = it },
                            label = if (mode == StockProfitLossMode.REALIZED) "Sell Charges (₹)" else "Est. Exit Charges (₹)",
                            error = sellChargesError,
                            parsedAmount = null,
                            testTag = "stock_pnl_sell_charges_input"
                        )
                    }
                }
            }
        }

        if (validResult == null) {
            Surface(
                color = Color(0x1AF43F5E),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0x55F43F5E)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stock_pnl_validation_banner")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.ErrorOutline, contentDescription = "Validation error", tint = RoseExpense)
                    Text(
                        text = listOfNotNull(buyPriceError, sellPriceError, quantityError, buyChargesError, sellChargesError)
                            .firstOrNull() ?: "Enter valid positive trade inputs to calculate P&L.",
                        color = TextPrimary,
                        fontSize = 12.5.sp
                    )
                }
            }
        } else {
            val pnlPositive = validResult.netProfitLoss >= BigDecimal.ZERO
            val statusColor = when (validResult.status) {
                StockProfitLossStatus.PROFIT -> if (isDark) Color(0xFF34D399) else Color(0xFF059669)
                StockProfitLossStatus.LOSS -> RoseExpense
                StockProfitLossStatus.BREAK_EVEN -> AmberAccent
            }

            // Status Banner (Realized vs Unrealized clearly distinguished)
            Surface(
                color = statusColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stock_pnl_status_banner")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (pnlPositive) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                        contentDescription = validResult.statusLabel,
                        tint = statusColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = validResult.statusLabel,
                            color = statusColor,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (mode == StockProfitLossMode.REALIZED) {
                                "Net Return: ${CurrencyFormatter.formatPercent(validResult.netReturnPercent)} after all buy & sell charges"
                            } else {
                                "Paper Return: ${CurrencyFormatter.formatPercent(validResult.netReturnPercent)} (unbooked against current CMP)"
                            },
                            color = TextSecondary,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }

            val standardData = remember(validResult, isDark) {
                val sign = if (validResult.netProfitLoss > BigDecimal.ZERO) "+" else ""
                val slices = listOf(
                    ChartSlice("Acquisition Cost", validResult.totalAcquisitionCost.toDouble(), FiroziElectric),
                    ChartSlice(
                        if (validResult.netProfitLoss >= BigDecimal.ZERO) "Net Profit" else "Net Loss",
                        validResult.netProfitLoss.abs().toDouble(),
                        if (validResult.netProfitLoss >= BigDecimal.ZERO) Color(0xFF10B981) else RoseExpense
                    )
                ).filter { it.value > 0 }

                val breakdown = listOf(
                    ResultBreakdownItem(
                        "Total Purchase Value",
                        CurrencyFormatter.formatInr(validResult.totalPurchaseValue, showDecimals = true),
                        FiroziElectric
                    ),
                    ResultBreakdownItem(
                        "Total Buy Charges",
                        CurrencyFormatter.formatInr(validResult.totalBuyCharges, showDecimals = true),
                        AmberAccent
                    ),
                    ResultBreakdownItem(
                        "Total Acquisition Cost",
                        CurrencyFormatter.formatInr(validResult.totalAcquisitionCost, showDecimals = true),
                        SageGreen
                    ),
                    ResultBreakdownItem(
                        "Gross Profit / Loss",
                        "${if (validResult.grossProfitLoss > BigDecimal.ZERO) "+" else ""}${CurrencyFormatter.formatInr(validResult.grossProfitLoss, showDecimals = true)}",
                        if (validResult.grossProfitLoss >= BigDecimal.ZERO) Color(0xFF34D399) else RoseExpense
                    ),
                    ResultBreakdownItem(
                        "Total Sell Charges",
                        CurrencyFormatter.formatInr(validResult.totalSellCharges, showDecimals = true),
                        Color(0xFFA78BFA)
                    ),
                    ResultBreakdownItem(
                        "Net Selling Proceeds (After Charges)",
                        CurrencyFormatter.formatInr(validResult.totalSellingProceedsAfterCharges, showDecimals = true),
                        FiroziLightOrPrimary(isDark)
                    ),
                    ResultBreakdownItem(
                        "Break-Even Selling Price / Share",
                        CurrencyFormatter.formatInr(validResult.breakEvenSellingPrice, showDecimals = true),
                        LimeAccent,
                        isPrimaryHighlight = true
                    ),
                    ResultBreakdownItem(
                        "Net Profit / Loss (${validResult.netReturnPercent}%)",
                        "$sign${CurrencyFormatter.formatInr(validResult.netProfitLoss, showDecimals = true)}",
                        if (validResult.netProfitLoss >= BigDecimal.ZERO) Color(0xFF10B981) else RoseExpense,
                        isPrimaryHighlight = true
                    )
                )

                val chips = listOf(
                    ResultMetricChip("Mode", if (mode == StockProfitLossMode.REALIZED) "Realized" else "Unrealized", Icons.AutoMirrored.Filled.ShowChart),
                    ResultMetricChip("Net Return", "${validResult.netReturnPercent}%", Icons.AutoMirrored.Filled.TrendingUp),
                    ResultMetricChip("Break-Even", CurrencyFormatter.formatInr(validResult.breakEvenSellingPrice, showDecimals = true), Icons.Default.Balance),
                    ResultMetricChip("Shares", "${validResult.quantity}", Icons.Default.Inventory2)
                )

                StandardResultData(
                    calculatorTitle = "Stock Profit/Loss Calculator",
                    category = "Investing & Wealth",
                    badgeTitle = if (mode == StockProfitLossMode.REALIZED) "REALIZED P&L" else "UNREALIZED P&L",
                    badgeIcon = Icons.AutoMirrored.Filled.ShowChart,
                    highlightBadgeText = validResult.statusLabel,
                    primaryResultLabel = if (mode == StockProfitLossMode.REALIZED) "Net Realized Profit / Loss" else "Net Unrealized Gain / Loss",
                    primaryResultValue = "$sign${CurrencyFormatter.formatInr(validResult.netProfitLoss, showDecimals = true)}",
                    primaryResultSubValue = "Return: ${validResult.netReturnPercent}%  •  Break-Even: ${CurrencyFormatter.formatInr(validResult.breakEvenSellingPrice, showDecimals = true)}/sh",
                    chartSlices = slices,
                    chartCenterTitle = CurrencyFormatter.formatCompactInr(validResult.netProfitLoss),
                    chartCenterSubtitle = "Net P&L",
                    breakdownItems = breakdown,
                    metricChips = chips,
                    goalStatement = "${validResult.statusLabel}: $sign${CurrencyFormatter.formatInr(validResult.netProfitLoss, showDecimals = true)} (${validResult.netReturnPercent}% return) on ${validResult.quantity} shares.",
                    planSummaryText = "Mode: ${mode.label}, Qty: ${validResult.quantity}, Buy: ${CurrencyFormatter.formatInr(validResult.buyPricePerShare, true)}, Exit/CMP: ${CurrencyFormatter.formatInr(validResult.sellOrCurrentPricePerShare, true)}, Net P&L: $sign${CurrencyFormatter.formatInr(validResult.netProfitLoss, true)}, Break-Even: ${CurrencyFormatter.formatInr(validResult.breakEvenSellingPrice, true)}.",
                    additionalNotes = listOf(
                        "Break-even price = (Total Acquisition Cost + Sell-Side Charges) ÷ Quantity.",
                        "Capital Gains Tax (STCG u/s 111A or LTCG u/s 112A) depends on holding period and is excluded."
                    )
                )
            }

            StandardCalculatorResultCard(
                data = standardData,
                modifier = Modifier.testTag("stock_pnl_result_card")
            )

            // Save to History & Saved Scenarios
            Button(
                onClick = {
                    coroutineScope.launch {
                        val sign = if (validResult.netProfitLoss > BigDecimal.ZERO) "+" else ""
                        val summary = "${mode.label} | Qty: ${validResult.quantity} | Net P&L: $sign${CurrencyFormatter.formatInr(validResult.netProfitLoss, true)} (${validResult.netReturnPercent}%) | Break-Even: ${CurrencyFormatter.formatInr(validResult.breakEvenSellingPrice, true)}"
                        planRepository.saveGenericPlan(
                            planType = "STOCK_PROFIT_LOSS",
                            title = "Stock P&L (${validResult.quantity} sh • ${validResult.statusLabel})",
                            userNotes = "Buy ${CurrencyFormatter.formatInr(validResult.buyPricePerShare, true)} -> ${CurrencyFormatter.formatInr(validResult.sellOrCurrentPricePerShare, true)}",
                            rawResultJson = summary
                        )
                        Toast.makeText(context, "Saved Stock P&L to History!", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btn_save_stock_pnl_scenario"),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.BookmarkBorder, contentDescription = "Save scenario", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save Scenario to History", fontWeight = FontWeight.Bold)
            }
        }

        HowItIsCalculatedCard(
            formulaTitle = "Stock Profit/Loss & Break-Even Formulas",
            formulaExpression = "Purchase Value = Buy Price × Quantity\n" +
                "Acquisition Cost = Purchase Value + Buy Charges\n" +
                "Gross P&L = (Sell Price − Buy Price) × Quantity\n" +
                "Net P&L = (Sell Price × Qty − Sell Charges) − Acquisition Cost\n" +
                "Net Return (%) = (Net P&L ÷ Acquisition Cost) × 100\n" +
                "Break-Even Price = (Acquisition Cost + Sell Charges) ÷ Quantity",
            workedExampleTitle = "Worked Example (100 shares @ ₹500 buy, ₹620 sell, ₹50 buy + ₹80 sell fees)",
            workedExampleDetails = listOf(
                "Purchase Value = ₹500 × 100 = ₹50,000.00",
                "Total Acquisition Cost = ₹50,000 + ₹50 = ₹50,050.00",
                "Gross P&L = (₹620 − ₹500) × 100 = ₹12,000.00",
                "Net Proceeds After Charges = ₹62,000 − ₹80 = ₹61,920.00",
                "Net P&L = ₹61,920 − ₹50,050 = +₹11,870.00 (23.72% return)",
                "Break-Even Sell Price = (₹50,050 + ₹80) ÷ 100 = ₹501.30/share"
            )
        )

        EducationalDisclaimerCard()
    }
}

private fun FiroziLightOrPrimary(isDark: Boolean): Color =
    if (isDark) FiroziElectric else FiroziDark

@Composable
internal fun StockDecimalField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    error: String?,
    parsedAmount: BigDecimal?,
    testTag: String,
    isCurrency: Boolean = true,
    suffix: String? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        OutlinedTextField(
            value = value,
            onValueChange = { raw ->
                val filtered = buildString {
                    var seenDot = false
                    raw.forEach { ch ->
                        if (ch.isDigit()) append(ch)
                        else if (ch == '.' && !seenDot) {
                            seenDot = true
                            append(ch)
                        }
                    }
                }
                onValueChange(filtered)
            },
            label = { Text(label, fontSize = 11.5.sp) },
            prefix = if (isCurrency) {
                { Text("₹ ", color = EmeraldPrimary, fontWeight = FontWeight.Bold) }
            } else null,
            suffix = if (suffix != null) {
                { Text(suffix, color = TextSecondary, fontSize = 12.sp) }
            } else null,
            isError = error != null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
        if (isCurrency && parsedAmount != null && parsedAmount > BigDecimal.ZERO) {
            InWordsAmountHint(amount = parsedAmount)
        }
        if (error != null) {
            Text(error, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
        }
    }
}
