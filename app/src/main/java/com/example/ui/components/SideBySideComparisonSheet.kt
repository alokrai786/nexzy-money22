package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.screens.CalculatorSliderField
import com.example.ui.screens.ResultMetricRow
import com.example.ui.theme.*
import com.example.utils.CurrencyFormatter
import com.example.utils.FinancialCalculators
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SideBySideComparisonSheet(
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var compareMode by remember { mutableStateOf(0) } // 0: Loans, 1: Investments

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DarkSurfaceElevated,
        dragHandle = {
            Surface(
                modifier = Modifier.padding(vertical = 10.dp),
                color = Color(0x33FFFFFF),
                shape = RoundedCornerShape(2.dp)
            ) {
                Box(modifier = Modifier.size(width = 36.dp, height = 4.dp))
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0x3310B981)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CompareArrows,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Side-by-Side Product Comparison",
                            color = TextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Compare interest rates, returns & total costs",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }

                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                }
            }

            // Mode Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x33000000))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    onClick = { compareMode = 0 },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = if (compareMode == 0) EmeraldPrimary else Color.Transparent
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CreditCard,
                            contentDescription = null,
                            tint = if (compareMode == 0) Color(0xFF032219) else TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Compare Loans (EMI)",
                            color = if (compareMode == 0) Color(0xFF032219) else TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (compareMode == 0) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }

                Surface(
                    onClick = { compareMode = 1 },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = if (compareMode == 1) EmeraldPrimary else Color.Transparent
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.TrendingUp,
                            contentDescription = null,
                            tint = if (compareMode == 1) Color(0xFF032219) else TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Compare Investments",
                            color = if (compareMode == 1) Color(0xFF032219) else TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (compareMode == 1) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            if (compareMode == 0) {
                // ---------------------------------------------------------
                // LOAN COMPARISON (Option A vs Option B)
                // ---------------------------------------------------------
                var loanAmount by remember { mutableStateOf(5_000_000.0) }
                var rateA by remember { mutableStateOf(8.5) }
                var tenureA by remember { mutableStateOf(20) }
                var rateB by remember { mutableStateOf(9.0) }
                var tenureB by remember { mutableStateOf(20) }

                val emiA = remember(loanAmount, rateA, tenureA) {
                    FinancialCalculators.calculateHomeLoanEmi(loanAmount, rateA, tenureA)
                }
                val emiB = remember(loanAmount, rateB, tenureB) {
                    FinancialCalculators.calculateHomeLoanEmi(loanAmount, rateB, tenureB)
                }

                val interestDiff = abs(emiA.totalInterest - emiB.totalInterest)
                val emiDiff = abs(emiA.monthlyEmi - emiB.monthlyEmi)
                val cheaperOption = if (emiA.totalInterest < emiB.totalInterest) "Option A" else "Option B"

                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    CalculatorSliderField(
                        label = "Borrowing Amount (Principal)",
                        valueText = CurrencyFormatter.formatInr(loanAmount),
                        currentValue = (loanAmount / 100_000.0).toFloat(),
                        valueRange = 5f..200f,
                        steps = 39,
                        onValueChange = { loanAmount = it.toDouble() * 100_000.0 }
                    )

                    // Side by side input cards
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Product Option A
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0x1F10B981))
                                .border(1.dp, Color(0x3310B981), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Option A (e.g. Bank 1)", color = EmeraldLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                CalculatorSliderField(
                                    label = "Interest Rate",
                                    valueText = "${String.format("%.1f", rateA)}%",
                                    currentValue = rateA.toFloat(),
                                    valueRange = 6f..16f,
                                    steps = 20,
                                    onValueChange = { rateA = it.toDouble() }
                                )
                                CalculatorSliderField(
                                    label = "Tenure",
                                    valueText = "$tenureA Yrs",
                                    currentValue = tenureA.toFloat(),
                                    valueRange = 1f..30f,
                                    steps = 29,
                                    onValueChange = { tenureA = it.roundToInt() }
                                )
                                HorizontalDivider(color = Color(0x22FFFFFF))
                                Text("EMI: ${CurrencyFormatter.formatInr(emiA.monthlyEmi)}/mo", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text("Interest: ${CurrencyFormatter.formatCompactInr(emiA.totalInterest)}", color = TextSecondary, fontSize = 11.sp)
                            }
                        }

                        // Product Option B
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0x1F38BDF8))
                                .border(1.dp, Color(0x3338BDF8), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Option B (e.g. Bank 2)", color = Color(0xFF38BDF8), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                CalculatorSliderField(
                                    label = "Interest Rate",
                                    valueText = "${String.format("%.1f", rateB)}%",
                                    currentValue = rateB.toFloat(),
                                    valueRange = 6f..16f,
                                    steps = 20,
                                    onValueChange = { rateB = it.toDouble() }
                                )
                                CalculatorSliderField(
                                    label = "Tenure",
                                    valueText = "$tenureB Yrs",
                                    currentValue = tenureB.toFloat(),
                                    valueRange = 1f..30f,
                                    steps = 29,
                                    onValueChange = { tenureB = it.roundToInt() }
                                )
                                HorizontalDivider(color = Color(0x22FFFFFF))
                                Text("EMI: ${CurrencyFormatter.formatInr(emiB.monthlyEmi)}/mo", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text("Interest: ${CurrencyFormatter.formatCompactInr(emiB.totalInterest)}", color = TextSecondary, fontSize = 11.sp)
                            }
                        }
                    }

                    // Comparison Verdict Card
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.Savings, contentDescription = null, tint = LimeAccent, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "$cheaperOption saves ${CurrencyFormatter.formatInr(interestDiff)} in total interest!",
                                    color = LimeAccent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            ResultMetricRow("Monthly EMI Difference", "${CurrencyFormatter.formatInr(emiDiff)} /month", EmeraldPrimary, isBold = true)
                            ResultMetricRow("Total Lifetime Savings", CurrencyFormatter.formatInr(interestDiff), LimeAccent, isBold = true)
                        }
                    }
                }
            } else {
                // ---------------------------------------------------------
                // INVESTMENT COMPARISON (Product A vs Product B)
                // ---------------------------------------------------------
                var monthlySip by remember { mutableStateOf(15_000.0) }
                var tenureYears by remember { mutableStateOf(15) }
                var returnRateA by remember { mutableStateOf(13.0) } // e.g. Equity Index MF
                var returnRateB by remember { mutableStateOf(7.5) }  // e.g. Debt/Fixed Deposit

                val invA = remember(monthlySip, returnRateA, tenureYears) {
                    FinancialCalculators.calculateSip(monthlySip, returnRateA, tenureYears)
                }
                val invB = remember(monthlySip, returnRateB, tenureYears) {
                    FinancialCalculators.calculateSip(monthlySip, returnRateB, tenureYears)
                }

                val wealthDiff = abs(invA.totalValue - invB.totalValue)

                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    CalculatorSliderField(
                        label = "Monthly Investment Amount",
                        valueText = "${CurrencyFormatter.formatInr(monthlySip)}/mo",
                        currentValue = (monthlySip / 1_000.0).toFloat(),
                        valueRange = 1f..100f,
                        steps = 99,
                        onValueChange = { monthlySip = it.toDouble() * 1_000.0 }
                    )

                    CalculatorSliderField(
                        label = "Investment Duration",
                        valueText = "$tenureYears Years",
                        currentValue = tenureYears.toFloat(),
                        valueRange = 1f..30f,
                        steps = 29,
                        onValueChange = { tenureYears = it.roundToInt() }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Product A
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0x1F10B981))
                                .border(1.dp, Color(0x3310B981), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Product A (e.g. Index Fund)", color = EmeraldLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                CalculatorSliderField(
                                    label = "Expected Return",
                                    valueText = "${returnRateA.roundToInt()}% p.a.",
                                    currentValue = returnRateA.toFloat(),
                                    valueRange = 4f..20f,
                                    steps = 16,
                                    onValueChange = { returnRateA = it.toDouble() }
                                )
                                HorizontalDivider(color = Color(0x22FFFFFF))
                                Text("Invested: ${CurrencyFormatter.formatCompactInr(invA.investedAmount)}", color = TextSecondary, fontSize = 11.sp)
                                Text("Corpus: ${CurrencyFormatter.formatCompactInr(invA.totalValue)}", color = EmeraldPrimary, fontSize = 13.sp, fontWeight = FontWeight.Black)
                            }
                        }

                        // Product B
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0x1FFBBF24))
                                .border(1.dp, Color(0x33FBBF24), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Product B (e.g. FD / Debt)", color = Color(0xFFFBBF24), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                CalculatorSliderField(
                                    label = "Expected Return",
                                    valueText = "${returnRateB.roundToInt()}% p.a.",
                                    currentValue = returnRateB.toFloat(),
                                    valueRange = 4f..20f,
                                    steps = 16,
                                    onValueChange = { returnRateB = it.toDouble() }
                                )
                                HorizontalDivider(color = Color(0x22FFFFFF))
                                Text("Invested: ${CurrencyFormatter.formatCompactInr(invB.investedAmount)}", color = TextSecondary, fontSize = 11.sp)
                                Text("Corpus: ${CurrencyFormatter.formatCompactInr(invB.totalValue)}", color = Color(0xFFFBBF24), fontSize = 13.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }

                    // Investment Verdict Card
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, tint = LimeAccent, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Product A creates ${CurrencyFormatter.formatCompactInr(wealthDiff)} extra wealth!",
                                    color = LimeAccent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            ResultMetricRow("Total Invested by You", CurrencyFormatter.formatInr(invA.investedAmount), TextSecondary)
                            ResultMetricRow("Product A Wealth Gain", CurrencyFormatter.formatInr(invA.estReturns), EmeraldPrimary, isBold = true)
                            ResultMetricRow("Product B Wealth Gain", CurrencyFormatter.formatInr(invB.estReturns), Color(0xFFFBBF24))
                            ResultMetricRow("Extra Compounding Edge", "+${CurrencyFormatter.formatInr(wealthDiff)}", LimeAccent, isBold = true)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
