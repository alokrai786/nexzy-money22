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
import com.example.domain.calculator.*
import java.math.BigDecimal

@Composable
fun DividendIncomeCalculatorView(modifier: Modifier = Modifier) {
    var shares by remember { mutableStateOf("100") }
    var dividend by remember { mutableStateOf("5") }
    var buyPrice by remember { mutableStateOf("80") }
    var cmp by remember { mutableStateOf("100") }
    var frequency by remember { mutableStateOf("2") }
    val result = runCatching { DividendIncomeCalculator.calculate(DividendIncomeInput(
        shares.toInt(), dividend.toBigDecimal(), buyPrice.toBigDecimal(), cmp.toBigDecimal(), frequency.toInt()
    )) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Estimate dividend cash flow and compare current yield with your original purchase cost.")
        @Composable fun field(label: String, value: String, tag: String, change: (String) -> Unit) {
            OutlinedTextField(value, change, label = { Text(label) }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth().testTag(tag))
        }
        field("Shares held", shares, "dividend_shares") { shares = it.filter(Char::isDigit) }
        field("Dividend per share per payment (₹)", dividend, "dividend_per_share") { dividend = it.filter { c -> c.isDigit() || c == '.' } }
        field("Purchase price per share (₹)", buyPrice, "dividend_buy_price") { buyPrice = it.filter { c -> c.isDigit() || c == '.' } }
        field("Current market price per share (₹)", cmp, "dividend_cmp") { cmp = it.filter { c -> c.isDigit() || c == '.' } }
        field("Dividend payments per year (1–12)", frequency, "dividend_frequency") { frequency = it.filter(Char::isDigit) }
        Card(shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Dividend Projection", style = MaterialTheme.typography.titleMedium)
                result.fold(
                    onSuccess = {
                        Text("Annual dividend income: ₹${it.annualDividendIncome}")
                        Text("Monthly equivalent: ₹${it.annualIncomePerMonth}")
                        Text("Current dividend yield: ${it.dividendYieldPercent}%")
                        Text("Yield on cost: ${it.yieldOnCostPercent}%")
                        Text("Current holding value: ₹${it.currentHoldingValue}")
                    },
                    onFailure = { Text(it.message ?: "Enter valid values.", color = MaterialTheme.colorScheme.error) }
                )
            }
        }
        Text("Dividend amounts and frequency are assumptions, not guaranteed future payments. Tax is not included.", style = MaterialTheme.typography.bodySmall)
    }
}
