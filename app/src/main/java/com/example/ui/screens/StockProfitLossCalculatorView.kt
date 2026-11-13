package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.calculator.StockProfitLossCalculator
import com.example.domain.calculator.StockProfitLossInput
import java.math.BigDecimal

@Composable
fun StockProfitLossCalculatorView(modifier: Modifier = Modifier) {
    var buy by remember { mutableStateOf("100") }
    var sell by remember { mutableStateOf("120") }
    var qty by remember { mutableStateOf("10") }
    var buyFees by remember { mutableStateOf("0") }
    var sellFees by remember { mutableStateOf("0") }
    val result = runCatching {
        StockProfitLossCalculator.calculate(StockProfitLossInput(
            buy.toBigDecimal(), sell.toBigDecimal(), qty.toInt(),
            buyFees.toBigDecimal(), sellFees.toBigDecimal()
        ))
    }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Calculate realized or unrealized stock profit/loss after transaction charges.")
        @Composable fun field(label: String, value: String, tag: String, change: (String) -> Unit) {
            OutlinedTextField(value, change, label = { Text(label) }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth().testTag(tag))
        }
        field("Buy price per share (₹)", buy, "stock_pl_buy") { buy = it.filter { c -> c.isDigit() || c == '.' } }
        field("Sell / current price per share (₹)", sell, "stock_pl_sell") { sell = it.filter { c -> c.isDigit() || c == '.' } }
        field("Quantity", qty, "stock_pl_qty") { qty = it.filter(Char::isDigit) }
        field("Buy charges (₹)", buyFees, "stock_pl_buy_fees") { buyFees = it.filter { c -> c.isDigit() || c == '.' } }
        field("Sell charges (₹)", sellFees, "stock_pl_sell_fees") { sellFees = it.filter { c -> c.isDigit() || c == '.' } }
        Card(shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Profit / Loss Result", style = MaterialTheme.typography.titleMedium)
                result.fold(
                    onSuccess = {
                        Text("Net P&L: ₹${it.netProfitLoss}")
                        Text("Gross P&L: ₹${it.grossProfitLoss}")
                        Text("Return: ${it.returnPercent}%")
                        Text("Break-even sell price: ₹${it.breakEvenSellPrice} per share")
                        Text("Total buy cost: ₹${it.totalBuyCost}")
                        Text("Net sell value: ₹${it.netSellValue}")
                    },
                    onFailure = { Text(it.message ?: "Enter valid positive values.", color = MaterialTheme.colorScheme.error) }
                )
            }
        }
        Text("Estimate only. Actual taxes and exchange/broker charges may differ.", style = MaterialTheme.typography.bodySmall)
    }
}
