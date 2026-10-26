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
import com.example.model.StockAverageCalculationInput
import com.example.model.StockPurchaseLot
import com.example.ui.components.ChartSlice
import com.example.ui.components.GlassCard
import com.example.ui.components.ResultBreakdownItem
import com.example.ui.components.ResultMetricChip
import com.example.ui.components.StandardCalculatorResultCard
import com.example.ui.components.StandardResultData
import com.example.ui.theme.*
import com.example.utils.CurrencyFormatter
import com.example.utils.StockAverageCalculator
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockAverageCalculatorView(
    modifier: Modifier = Modifier
) {
    // 1. Stock Purchase Lots (Multiple Transactions)
    var purchaseLots by remember {
        mutableStateOf(
            listOf(
                StockPurchaseLot(id = UUID.randomUUID().toString(), lotNumber = 1, date = "10 Jan 2026", pricePerShare = 520.0, quantity = 100, transactionCharges = 35.0),
                StockPurchaseLot(id = UUID.randomUUID().toString(), lotNumber = 2, date = "15 Feb 2026", pricePerShare = 480.0, quantity = 150, transactionCharges = 42.0),
                StockPurchaseLot(id = UUID.randomUUID().toString(), lotNumber = 3, date = "20 Mar 2026", pricePerShare = 440.0, quantity = 250, transactionCharges = 58.0)
            )
        )
    }

    // Current Market Price (CMP)
    var cmpText by remember { mutableStateOf("510") }
    val currentMarketPrice = cmpText.toDoubleOrNull() ?: 510.0

    // Partial Sale Simulation
    var enableSaleSimulation by remember { mutableStateOf(false) }
    var saleQuantityText by remember { mutableStateOf("200") }
    var salePriceText by remember { mutableStateOf("540") }
    var sellingChargesText by remember { mutableStateOf("25") }

    // Dialog to add/edit a lot
    var editingLot by remember { mutableStateOf<StockPurchaseLot?>(null) }
    var showLotDialog by remember { mutableStateOf(false) }
    var tempLotPriceText by remember { mutableStateOf("") }
    var tempLotQtyText by remember { mutableStateOf("") }
    var tempLotDateText by remember { mutableStateOf("") }
    var tempLotChargesText by remember { mutableStateOf("") }

    // Calculation Engine
    val calculationInput = remember(
        purchaseLots, currentMarketPrice, enableSaleSimulation, saleQuantityText, salePriceText, sellingChargesText
    ) {
        StockAverageCalculationInput(
            lots = purchaseLots,
            currentMarketPrice = currentMarketPrice,
            isCmpManual = true,
            simulatedSaleQuantity = if (enableSaleSimulation) saleQuantityText.toIntOrNull() else null,
            simulatedSalePrice = if (enableSaleSimulation) salePriceText.toDoubleOrNull() else null,
            simulatedSellingCharges = sellingChargesText.toDoubleOrNull() ?: 20.0
        )
    }

    val result = remember(calculationInput) {
        StockAverageCalculator.calculateStockAverage(calculationInput)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // A. Current Market Price (CMP) Header Card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            border = androidx.compose.foundation.BorderStroke(1.dp, FiroziElectric.copy(alpha = 0.4f))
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
                                .background(Color(0x3338BDF8)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ShowChart,
                                contentDescription = null,
                                tint = FiroziElectric,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Current Market Price (CMP)",
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Verified Manual Quote Entry",
                                color = TextMuted,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x3310B981))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${result.totalShares} Shares Total",
                            color = LimeAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                OutlinedTextField(
                    value = cmpText,
                    onValueChange = { cmpText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Current Stock Market Price (₹ per share)") },
                    leadingIcon = { Text("₹", color = FiroziElectric, fontWeight = FontWeight.Bold) },
                    trailingIcon = { Text("INR/share", color = TextMuted, fontSize = 11.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stock_cmp_input_field"),
                    shape = RoundedCornerShape(12.dp)
                )

                // Quick Increment / Adjustment Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(-10.0, -5.0, -1.0, 1.0, 5.0, 10.0, 25.0).forEach { delta ->
                        Surface(
                            onClick = {
                                val current = cmpText.toDoubleOrNull() ?: 500.0
                                cmpText = "%.2f".format((current + delta).coerceAtLeast(1.0))
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0x1AFFFFFF),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x22FFFFFF))
                        ) {
                            Text(
                                text = if (delta > 0) "+₹${delta.toInt()}" else "-₹${abs(delta.toInt())}",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                color = if (delta > 0) LimeAccent else Color(0xFFF87171),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // B. Purchase Lots Management Card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Purchase Transactions (Lots)",
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Add multiple tranches to calculate dollar-cost average",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }

                    Button(
                        onClick = {
                            editingLot = null
                            tempLotPriceText = ""
                            tempLotQtyText = ""
                            tempLotDateText = ""
                            tempLotChargesText = ""
                            showLotDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = Color(0xFF032219)
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("add_stock_lot_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Lot", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // List of Lots
                if (purchaseLots.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No stock purchases entered yet. Tap '+ Add Lot' to start.", color = TextMuted, fontSize = 12.sp)
                    }
                } else {
                    purchaseLots.forEachIndexed { index, lot ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0x14FFFFFF),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x22FFFFFF)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Lot #${index + 1}",
                                            color = LimeAccent,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (lot.date.isNotBlank()) {
                                            Text(
                                                text = " • ${lot.date}",
                                                color = TextMuted,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${lot.quantity} shares @ ₹${"%.2f".format(lot.pricePerShare)}",
                                        color = TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Subtotal: ${CurrencyFormatter.formatInr(lot.pricePerShare * lot.quantity)}  +  Charges: ₹${lot.transactionCharges.toInt()}",
                                        color = TextSecondary,
                                        fontSize = 10.5.sp
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            editingLot = lot
                                            tempLotPriceText = lot.pricePerShare.toString()
                                            tempLotQtyText = lot.quantity.toString()
                                            tempLotDateText = lot.date
                                            tempLotChargesText = lot.transactionCharges.toString()
                                            showLotDialog = true
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit", tint = FiroziElectric, modifier = Modifier.size(16.dp))
                                    }

                                    IconButton(
                                        onClick = {
                                            purchaseLots = purchaseLots.filter { it.id != lot.id }
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFF87171), modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = Color(0x1AFFFFFF))

                // Partial / Exit Sale Simulation Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Simulate Exit / Profit Booking",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    Switch(
                        checked = enableSaleSimulation,
                        onCheckedChange = { enableSaleSimulation = it }
                    )
                }

                AnimatedVisibility(visible = enableSaleSimulation) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x1F10B981))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "Simulate Partial or Full Stock Exit",
                            color = LimeAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = saleQuantityText,
                                onValueChange = { saleQuantityText = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Shares to Sell") },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            OutlinedTextField(
                                value = salePriceText,
                                onValueChange = { salePriceText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                label = { Text("Selling Price (₹)") },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            )
                        }

                        OutlinedTextField(
                            value = sellingChargesText,
                            onValueChange = { sellingChargesText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Estimated Exit Charges (DP + STT + GST)") },
                            leadingIcon = { Text("₹", color = TextMuted) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }
            }
        }

        // C. Standardized Result Card with Chart & Breakdown
        val resultData = remember(result, purchaseLots, currentMarketPrice) {
            val chartSlices = listOf(
                ChartSlice("Total Invested", result.totalInvestedCapital, FiroziElectric),
                if (result.unrealizedProfitLoss >= 0) {
                    ChartSlice("Unrealized Profit", result.unrealizedProfitLoss, LimeAccent)
                } else {
                    ChartSlice("Unrealized Loss", abs(result.unrealizedProfitLoss), Color(0xFFEF4444))
                }
            )

            val pnlPrefix = if (result.unrealizedProfitLoss >= 0) "+" else ""
            val pnlColor = if (result.unrealizedProfitLoss >= 0) LimeAccent else Color(0xFFF87171)

            val breakdownItems = listOf(
                ResultBreakdownItem("Total Shares Accumulated", "${result.totalShares} Shares", FiroziElectric),
                ResultBreakdownItem("Weighted Average Purchase Price", "₹${"%.2f".format(result.weightedAveragePurchasePrice)}", Color(0xFFE2E8F0)),
                ResultBreakdownItem("Total Statutory & Brokerage Charges", CurrencyFormatter.formatInr(result.totalCharges), TextMuted),
                ResultBreakdownItem("Average Cost with Charges Basis", "₹${"%.2f".format(result.averageCostWithCharges)}", Color(0xFFFBBF24), isPrimaryHighlight = true),
                ResultBreakdownItem("Total Capital Invested", CurrencyFormatter.formatInr(result.totalInvestedCapital), FiroziElectric),
                ResultBreakdownItem("Current Holding Valuation (@ ₹${"%.2f".format(result.currentMarketPrice)})", CurrencyFormatter.formatInr(result.currentHoldingValue), Color(0xFFE2E8F0)),
                ResultBreakdownItem("Break-even Exit Selling Price", "₹${"%.2f".format(result.breakEvenSellingPrice)}", Color(0xFF38BDF8)),
                ResultBreakdownItem(
                    "Unrealized P&L",
                    "$pnlPrefix${CurrencyFormatter.formatInr(result.unrealizedProfitLoss)} ($pnlPrefix${"%.2f".format(result.unrealizedProfitLossPercent)}%)",
                    pnlColor,
                    isPrimaryHighlight = true
                )
            )

            val metricChips = listOf(
                ResultMetricChip("Avg Price", "₹${"%.2f".format(result.weightedAveragePurchasePrice)}", Icons.Default.Tag, FiroziElectric),
                ResultMetricChip("Cost w/ Fees", "₹${"%.2f".format(result.averageCostWithCharges)}", Icons.Default.Receipt, Color(0xFFFBBF24)),
                ResultMetricChip("Break-even", "₹${"%.2f".format(result.breakEvenSellingPrice)}", Icons.Default.Done, LimeAccent),
                ResultMetricChip("Shares", "${result.totalShares}", Icons.Default.Inventory2, Color(0xFFE2E8F0))
            )

            val notes = mutableListOf(
                "Accounting convention: Average cost basis includes acquisition charges.",
                "Break-even price includes purchase and exit statutory fees.",
                "Tax liability under Section 112A (LTCG) / 111A (STCG) depends on your holding period."
            )
            if (result.simulatedSaleQty > 0) {
                notes.add("Realized Exit Simulation: Sold ${result.simulatedSaleQty} shares @ ₹${result.simulatedSalePrice} yields Realized P&L of ${CurrencyFormatter.formatInr(result.realizedProfitLoss)}.")
            }

            val headers = listOf("Lot #", "Qty", "Buy Price", "Subtotal", "Cost Basis")
            val rows = purchaseLots.mapIndexed { idx, lot ->
                listOf(
                    "Lot #${idx + 1}",
                    "${lot.quantity}",
                    "₹${lot.pricePerShare.toInt()}",
                    CurrencyFormatter.formatInr(lot.pricePerShare * lot.quantity),
                    CurrencyFormatter.formatInr(lot.totalLotCost)
                )
            }

            StandardResultData(
                calculatorTitle = "Stock Average & P&L Calculator",
                category = "Investing & Wealth",
                badgeTitle = "EQUITY POSITION SUMMARY",
                badgeIcon = Icons.Default.TrendingUp,
                highlightBadgeText = if (result.isProfitable) "PROFITABLE POSITION" else "UNDERWATER POSITION",
                primaryResultLabel = "Unrealized Profit / Loss",
                primaryResultValue = "$pnlPrefix${CurrencyFormatter.formatInr(result.unrealizedProfitLoss)}",
                primaryResultSubValue = "Portfolio: ${CurrencyFormatter.formatInr(result.currentHoldingValue)}  •  Avg: ₹${"%.2f".format(result.averageCostWithCharges)}",
                breakdownItems = breakdownItems,
                chartSlices = chartSlices,
                chartCenterTitle = "₹${(result.currentHoldingValue / 1000).toInt()}k",
                chartCenterSubtitle = "Holding Value",
                metricChips = metricChips,
                goalStatement = "Track multi-lot stock position averaging, break-even targets, and exit simulations",
                planSummaryText = "Accumulated ${result.totalShares} shares at an average cost of ₹${"%.2f".format(result.averageCostWithCharges)} per share.",
                additionalNotes = notes,
                progressionHeaders = headers,
                progressionRows = rows
            )
        }

        StandardCalculatorResultCard(
            data = resultData,
            customChart = {
                // Interactive Lot-by-Lot Price Bar Visualizer
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0x1F0F172A))
                        .border(1.dp, GlassBorderEmerald, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "TRANSACTION TRANCHE COMPARISON",
                        color = LimeAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )

                    purchaseLots.forEachIndexed { idx, lot ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Lot #${idx + 1} (${lot.quantity} shares)", color = TextMuted, fontSize = 11.sp)
                                Text("₹${lot.pricePerShare.toInt()}", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }

                            val maxPrice = (purchaseLots.maxOfOrNull { it.pricePerShare } ?: 500.0).coerceAtLeast(result.currentMarketPrice)
                            val fraction = if (maxPrice > 0) (lot.pricePerShare / maxPrice).toFloat().coerceIn(0f, 1f) else 0.5f

                            LinearProgressIndicator(
                                progress = { fraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = if (lot.pricePerShare <= result.currentMarketPrice) LimeAccent else Color(0xFFF87171),
                                trackColor = Color(0x33FFFFFF)
                            )
                        }
                    }

                    HorizontalDivider(color = Color(0x22FFFFFF))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Weighted Avg: ₹${"%.2f".format(result.weightedAveragePurchasePrice)}", color = FiroziElectric, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("Current CMP: ₹${"%.2f".format(result.currentMarketPrice)}", color = LimeAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        )
    }

    // Lot Add/Edit Dialog
    if (showLotDialog) {
        AlertDialog(
            onDismissRequest = { showLotDialog = false },
            title = {
                Text(
                    text = if (editingLot == null) "Add Stock Purchase Lot" else "Edit Purchase Lot",
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = tempLotPriceText,
                        onValueChange = { tempLotPriceText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Buy Price per Share (₹)") },
                        leadingIcon = { Text("₹", color = EmeraldPrimary) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lot_dialog_price_input")
                    )

                    OutlinedTextField(
                        value = tempLotQtyText,
                        onValueChange = { tempLotQtyText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Quantity of Shares") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lot_dialog_qty_input")
                    )

                    OutlinedTextField(
                        value = tempLotDateText,
                        onValueChange = { tempLotDateText = it },
                        label = { Text("Purchase Date (Optional)") },
                        placeholder = { Text("e.g. 15 Mar 2026") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = tempLotChargesText,
                        onValueChange = { tempLotChargesText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Transaction Charges (₹)") },
                        placeholder = { Text("Auto-estimated if empty") },
                        leadingIcon = { Text("₹", color = TextMuted) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val price = tempLotPriceText.toDoubleOrNull() ?: 0.0
                        val qty = tempLotQtyText.toIntOrNull() ?: 0
                        val charges = tempLotChargesText.toDoubleOrNull()
                            ?: StockAverageCalculator.estimateIndianTransactionCharges(price, qty)

                        if (price > 0 && qty > 0) {
                            if (editingLot == null) {
                                val newLot = StockPurchaseLot(
                                    id = UUID.randomUUID().toString(),
                                    lotNumber = purchaseLots.size + 1,
                                    date = tempLotDateText.ifBlank { "Tranche #${purchaseLots.size + 1}" },
                                    pricePerShare = price,
                                    quantity = qty,
                                    transactionCharges = charges
                                )
                                purchaseLots = purchaseLots + newLot
                            } else {
                                purchaseLots = purchaseLots.map {
                                    if (it.id == editingLot!!.id) {
                                        it.copy(
                                            pricePerShare = price,
                                            quantity = qty,
                                            date = tempLotDateText,
                                            transactionCharges = charges
                                        )
                                    } else it
                                }
                            }
                            showLotDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    modifier = Modifier.testTag("save_lot_btn")
                ) {
                    Text("Save Tranche", color = Color(0xFF032219), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLotDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            containerColor = DarkSurfaceElevated
        )
    }
}
