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
fun StockBrokerageCalculatorView(modifier: Modifier = Modifier) {
    var buy by remember { mutableStateOf("100000") }
    var sell by remember { mutableStateOf("100000") }
    var brokerageRate by remember { mutableStateOf("0.05") }
    var cap by remember { mutableStateOf("20") }
    var stt by remember { mutableStateOf("0.1") }
    var exchange by remember { mutableStateOf("0.003") }
    var gst by remember { mutableStateOf("18") }
    var stamp by remember { mutableStateOf("0.015") }
    var dp by remember { mutableStateOf("15") }
    var type by remember { mutableStateOf(StockTradeType.DELIVERY) }
    val result = runCatching {
        StockBrokerageCalculator.calculate(StockBrokerageInput(
            buy.toBigDecimal(), sell.toBigDecimal(), type, brokerageRate.toBigDecimal(),
            cap.toBigDecimal(), stt.toBigDecimal(), exchange.toBigDecimal(),
            gst.toBigDecimal(), stamp.toBigDecimal(), dp.toBigDecimal(),
            ruleVersionLabel = "User-configured estimate"
        ))
    }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Enter turnover and the rates shown by your broker. Values are editable estimates, not universal market rates.")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(type == StockTradeType.DELIVERY, { type = StockTradeType.DELIVERY }, label = { Text("Delivery") })
            FilterChip(type == StockTradeType.INTRADAY, { type = StockTradeType.INTRADAY }, label = { Text("Intraday") })
        }
        @Composable fun field(label: String, value: String, tag: String, change: (String) -> Unit) {
            OutlinedTextField(value, change, label = { Text(label) }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth().testTag(tag))
        }
        field("Buy turnover (₹)", buy, "stock_charges_buy") { buy = it.filter { c -> c.isDigit() || c == '.' } }
        field("Sell turnover (₹)", sell, "stock_charges_sell") { sell = it.filter { c -> c.isDigit() || c == '.' } }
        field("Brokerage rate (%)", brokerageRate, "stock_charges_brokerage") { brokerageRate = it.filter { c -> c.isDigit() || c == '.' } }
        field("Brokerage cap per order (₹)", cap, "stock_charges_cap") { cap = it.filter { c -> c.isDigit() || c == '.' } }
        field("STT rate (%)", stt, "stock_charges_stt") { stt = it.filter { c -> c.isDigit() || c == '.' } }
        field("Exchange charge rate (%)", exchange, "stock_charges_exchange") { exchange = it.filter { c -> c.isDigit() || c == '.' } }
        field("GST on brokerage + exchange (%)", gst, "stock_charges_gst") { gst = it.filter { c -> c.isDigit() || c == '.' } }
        field("Stamp duty on buy (%)", stamp, "stock_charges_stamp") { stamp = it.filter { c -> c.isDigit() || c == '.' } }
        field("DP charge per delivery sell (₹)", dp, "stock_charges_dp") { dp = it.filter { c -> c.isDigit() || c == '.' } }
        Card(shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Estimated Charges", style = MaterialTheme.typography.titleMedium)
                result.fold(
                    onSuccess = {
                        Text("Total charges: ₹${it.totalCharges}")
                        Text("Brokerage: ₹${it.brokerage}")
                        Text("STT: ₹${it.stt}")
                        Text("Exchange charges: ₹${it.exchangeCharges}")
                        Text("GST: ₹${it.gst}")
                        Text("Stamp duty: ₹${it.stampDuty}")
                        Text("DP charges: ₹${it.dpCharges}")
                    },
                    onFailure = { Text(it.message ?: "Enter valid values.", color = MaterialTheme.colorScheme.error) }
                )
            }
        }
        Text("Charge rates change by exchange, segment, broker and effective date. Verify current rates with your broker contract note; this tool does not fetch live statutory rates.", style = MaterialTheme.typography.bodySmall)
    }
}
