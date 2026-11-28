package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AppDatabase
import com.example.data.repository.SavedCalculationPlanRepository
import com.example.domain.calculator.LumpsumDomainCalculator
import com.example.domain.calculator.LumpsumInputs
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.CurrencyFormatter
import com.example.utils.NexzyRemoteConfig
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.roundToInt

@Composable
fun LumpsumCalculatorView(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val database = remember { AppDatabase.getInstance(context) }
    val planRepository = remember { SavedCalculationPlanRepository(database.savedCalculationPlanDao()) }

    // Input States
    var amountText by remember { mutableStateOf("100000") }
    var returnRateText by remember { mutableStateOf("12.0") }
    var tenureYearsText by remember { mutableStateOf("10") }
    var isInflationAdjusted by remember { mutableStateOf(false) }
    var inflationRateText by remember { mutableStateOf("6.0") }
    var isLtcgEnabled by remember { mutableStateOf(false) }

    // Validation
    val amountVal = amountText.toBigDecimalOrNull()
    val returnRateVal = returnRateText.toBigDecimalOrNull()
    val tenureYearsVal = tenureYearsText.toIntOrNull()
    val inflationRateVal = inflationRateText.toBigDecimalOrNull() ?: BigDecimal("6.0")

    val amountError = when {
        amountText.isBlank() -> "Amount cannot be empty"
        amountVal == null || amountVal <= BigDecimal.ZERO -> "Amount must be greater than zero"
        amountVal > BigDecimal("1000000000") -> "Amount exceeds ₹100 Crore limit"
        else -> null
    }

    val rateError = when {
        returnRateText.isBlank() -> "Return rate cannot be empty"
        returnRateVal == null || returnRateVal < BigDecimal.ZERO -> "Return rate cannot be negative"
        returnRateVal > BigDecimal("50.0") -> "Return rate cannot exceed 50%"
        else -> null
    }

    val tenureError = when {
        tenureYearsText.isBlank() -> "Tenure cannot be empty"
        tenureYearsVal == null || tenureYearsVal <= 0 -> "Tenure must be at least 1 year"
        tenureYearsVal > 50 -> "Tenure cannot exceed 50 years"
        else -> null
    }

    val isValid = amountError == null && rateError == null && tenureError == null

    val safeAmount = amountVal ?: BigDecimal("100000")
    val safeRate = returnRateVal ?: BigDecimal("12.0")
    val safeTenure = tenureYearsVal ?: 10

    val result = remember(safeAmount, safeRate, safeTenure, isInflationAdjusted, inflationRateVal, isLtcgEnabled) {
        if (!isValid) {
            LumpsumDomainCalculator.calculate(
                LumpsumInputs(
                    investmentAmount = safeAmount,
                    expectedReturnRatePercent = safeRate,
                    tenureYears = safeTenure,
                    isInflationAdjusted = false
                )
            )
        } else {
            LumpsumDomainCalculator.calculate(
                LumpsumInputs(
                    investmentAmount = safeAmount,
                    expectedReturnRatePercent = safeRate,
                    tenureYears = safeTenure,
                    isInflationAdjusted = isInflationAdjusted,
                    inflationRatePercent = inflationRateVal,
                    isLtcgTaxEstimateEnabled = isLtcgEnabled,
                    ltcgRatePercent = NexzyRemoteConfig.ltcgEquityRate,
                    ltcgExemptionLimit = NexzyRemoteConfig.ltcgExemptionLimit,
                    cessRatePercent = NexzyRemoteConfig.cessRate
                )
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("lumpsum_calculator_view"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Inputs Card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 16.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Lumpsum Investment Inputs",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )

                // Input 1: Investment Amount
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Investment Amount",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondary
                        )
                        Text(
                            text = CurrencyFormatter.formatInr(safeAmount),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldLight
                        )
                    }

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { char -> char.isDigit() } },
                        prefix = { Text("₹ ", color = EmeraldPrimary, fontWeight = FontWeight.Bold) },
                        isError = amountError != null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_lumpsum_amount"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    InWordsAmountHint(amount = safeAmount)

                    if (amountError != null) {
                        Text(amountError, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
                    }

                    // Quick Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "₹25K" to "25000",
                            "₹50K" to "50000",
                            "₹1 Lakh" to "100000",
                            "₹5 Lakh" to "500000",
                            "₹10 Lakh" to "1000000",
                            "₹25 Lakh" to "2500000"
                        ).forEach { (label, amt) ->
                            AssistChip(
                                onClick = { amountText = amt },
                                label = { Text(label, fontSize = 11.sp) }
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color(0x1AFFFFFF))

                // Input 2: Expected Return Rate %
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Expected Annual Return (p.a.)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondary
                        )
                        Text(
                            text = "${safeRate}%",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF38BDF8)
                        )
                    }

                    OutlinedTextField(
                        value = returnRateText,
                        onValueChange = { returnRateText = it },
                        suffix = { Text("%", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold) },
                        isError = rateError != null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_lumpsum_rate"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    if (rateError != null) {
                        Text(rateError, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("8.0 (Conservative)" to "8.0", "10.0 (Balanced)" to "10.0", "12.0 (Equity Nifty)" to "12.0", "15.0 (Aggressive)" to "15.0").forEach { (label, r) ->
                            AssistChip(
                                onClick = { returnRateText = r },
                                label = { Text(label, fontSize = 11.sp) }
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color(0x1AFFFFFF))

                // Input 3: Tenure Years
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Investment Horizon",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondary
                        )
                        Text(
                            text = "$safeTenure Years",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFBBF24)
                        )
                    }

                    OutlinedTextField(
                        value = tenureYearsText,
                        onValueChange = { tenureYearsText = it.filter { char -> char.isDigit() } },
                        suffix = { Text("Years", color = Color(0xFFFBBF24), fontWeight = FontWeight.Bold) },
                        isError = tenureError != null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_lumpsum_tenure"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    if (tenureError != null) {
                        Text(tenureError, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(3, 5, 10, 15, 20, 25).forEach { yr ->
                            AssistChip(
                                onClick = { tenureYearsText = yr.toString() },
                                label = { Text("$yr Yrs", fontSize = 11.sp) }
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color(0x1AFFFFFF))

                // Optional Toggle 1: Inflation Adjustment
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Adjust for Inflation",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                        Text(
                            text = "Shows real purchasing power after ${inflationRateText}% inflation",
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = isInflationAdjusted,
                        onCheckedChange = { isInflationAdjusted = it },
                        modifier = Modifier.testTag("switch_inflation")
                    )
                }

                // Optional Toggle 2: Equity LTCG Tax Estimate
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Estimate Equity LTCG Tax",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                        Text(
                            text = "Current Rules: 12.5% tax on gains above ₹1.25 Lakh + 4% cess",
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = isLtcgEnabled,
                        onCheckedChange = { isLtcgEnabled = it },
                        modifier = Modifier.testTag("switch_ltcg")
                    )
                }
            }
        }

        // ==============================================================
        // DOUBLING TIME SECTION (Rule of 72 / 114 / 144)
        // ==============================================================
        val doublingInfo = remember(safeRate) {
            com.example.domain.calculator.FinanceEngine.calculateDoublingTime(safeRate.toDouble())
        }

        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("lumpsum_doubling_time_card")
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.FlashOn,
                            contentDescription = null,
                            tint = Color(0xFFFBBF24),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "MONEY MULTIPLIER TIMELINE (RULE 72 / 114 / 144)",
                            color = Color(0xFFFBBF24),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    }

                    Text(
                        text = "Exact: ${String.format(java.util.Locale.US, "%.1f", doublingInfo.exactDoublingYears)}y",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x2210B981))
                            .padding(10.dp)
                    ) {
                        Column {
                            Text("Double (2X)", color = EmeraldPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("${String.format(java.util.Locale.US, "%.1f", doublingInfo.rule72Years)} Years", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Black)
                            Text("Rule of 72", color = TextMuted, fontSize = 9.sp)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x2238BDF8))
                            .padding(10.dp)
                    ) {
                        Column {
                            Text("Triple (3X)", color = Color(0xFF38BDF8), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("${String.format(java.util.Locale.US, "%.1f", doublingInfo.rule114Years)} Years", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Black)
                            Text("Rule of 114", color = TextMuted, fontSize = 9.sp)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x22A855F7))
                            .padding(10.dp)
                    ) {
                        Column {
                            Text("Quadruple (4X)", color = Color(0xFFA855F7), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("${String.format(java.util.Locale.US, "%.1f", doublingInfo.rule144Years)} Years", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Black)
                            Text("Rule of 144", color = TextMuted, fontSize = 9.sp)
                        }
                    }
                }
            }
        }

        // Standard Results Card
        val standardData = remember(result, safeAmount, safeRate, safeTenure, isInflationAdjusted, isLtcgEnabled) {
            val slices = listOf(
                ChartSlice("Principal Invested", result.investedAmount.toDouble(), Color(0xFF64748B)),
                ChartSlice("Estimated Gains", result.totalGains.toDouble(), EmeraldPrimary)
            )

            val breakdown = mutableListOf(
                ResultBreakdownItem("Final Maturity Value", CurrencyFormatter.formatInr(result.finalMaturityValue), EmeraldPrimary, isPrimaryHighlight = true),
                ResultBreakdownItem("Total Wealth Gains", CurrencyFormatter.formatInr(result.totalGains), LimeAccent, isPrimaryHighlight = true),
                ResultBreakdownItem("Principal Invested", CurrencyFormatter.formatInr(result.investedAmount), Color(0xFF64748B))
            )

            if (isInflationAdjusted) {
                breakdown.add(
                    ResultBreakdownItem(
                        label = "Inflation-Adjusted Purchasing Power",
                        value = CurrencyFormatter.formatInr(result.realInflationAdjustedValue),
                        color = Color(0xFF38BDF8),
                        isPrimaryHighlight = true
                    )
                )
            }

            if (isLtcgEnabled) {
                breakdown.add(
                    ResultBreakdownItem(
                        label = "Estimated LTCG Tax (12.5% + 4% Cess)",
                        value = "- ${CurrencyFormatter.formatInr(result.estimatedLtcgTax)}",
                        color = Color(0xFFF43F5E)
                    )
                )
                breakdown.add(
                    ResultBreakdownItem(
                        label = "Post-Tax Take-Home Value",
                        value = CurrencyFormatter.formatInr(result.postTaxValue),
                        color = Color(0xFFFBBF24),
                        isPrimaryHighlight = true
                    )
                )
            }

            val chips = listOf(
                ResultMetricChip("Invested", CurrencyFormatter.formatCompactInr(result.investedAmount), Icons.Default.Payments),
                ResultMetricChip("Return", "$safeRate% p.a.", Icons.Default.TrendingUp),
                ResultMetricChip("Tenure", "$safeTenure Yrs", Icons.Default.Schedule),
                ResultMetricChip("Multiplier", "${String.format(java.util.Locale.US, "%.1f", if (result.investedAmount > BigDecimal.ZERO) result.finalMaturityValue.divide(result.investedAmount, 2, RoundingMode.HALF_UP).toDouble() else 1.0)}x", Icons.Default.ShowChart)
            )

            val progHeaders = listOf("Year", "Invested", "Future Value", "Gains")
            val progRows = result.yearlyBreakdown.filter { it.year == 1 || it.year % 5 == 0 || it.year == safeTenure }.map {
                listOf(
                    "${it.year} Yr",
                    CurrencyFormatter.formatCompactInr(it.investedAmount),
                    CurrencyFormatter.formatCompactInr(it.futureValue),
                    CurrencyFormatter.formatCompactInr(it.wealthGained)
                )
            }

            StandardResultData(
                calculatorTitle = "Lumpsum / Mutual Fund Returns Calculator",
                category = "Investing & Wealth",
                badgeTitle = "COMPOUNDING PROJECTION",
                badgeIcon = Icons.Default.TrendingUp,
                highlightBadgeText = "${String.format(java.util.Locale.US, "%.1f", if (result.investedAmount > BigDecimal.ZERO) result.finalMaturityValue.divide(result.investedAmount, 2, RoundingMode.HALF_UP).toDouble() else 1.0)}x Wealth Multiplier",
                primaryResultLabel = "Estimated Maturity Value",
                primaryResultValue = CurrencyFormatter.formatInr(result.finalMaturityValue),
                primaryResultSubValue = "Invested: ${CurrencyFormatter.formatInr(result.investedAmount)} | Gains: ${CurrencyFormatter.formatInr(result.totalGains)}",
                breakdownItems = breakdown,
                chartSlices = slices,
                chartCenterTitle = CurrencyFormatter.formatCompactInr(result.finalMaturityValue),
                chartCenterSubtitle = "Total Value",
                metricChips = chips,
                goalStatement = "Grow one-time investment of ${CurrencyFormatter.formatInr(result.investedAmount)} to ${CurrencyFormatter.formatInr(result.finalMaturityValue)} over $safeTenure years at $safeRate% p.a.",
                planSummaryText = "Lumpsum: ${CurrencyFormatter.formatInr(result.investedAmount)}, Return: $safeRate% p.a., Tenure: $safeTenure yrs. Maturity: ${CurrencyFormatter.formatInr(result.finalMaturityValue)}, Gains: ${CurrencyFormatter.formatInr(result.totalGains)}.",
                additionalNotes = listOf(
                    "Compounding Frequency: Annual compounding formula FV = P × (1 + r/100)^t.",
                    "LTCG Taxation: Under Finance Act 2024, equity mutual fund capital gains exceeding ₹1.25 Lakh per financial year are taxed at 12.5% plus 4% cess.",
                    "Inflation Impact: Over $safeTenure years, ₹${CurrencyFormatter.formatInr(result.finalMaturityValue)} has purchasing power equivalent to ₹${CurrencyFormatter.formatInr(result.realInflationAdjustedValue)} today."
                ),
                progressionHeaders = progHeaders,
                progressionRows = progRows
            )
        }

        StandardCalculatorResultCard(
            data = standardData,
            modifier = Modifier.testTag("lumpsum_result_card")
        )

        // Save to History / Scenarios Button
        Button(
            onClick = {
                coroutineScope.launch {
                    val summaryText = "Lumpsum ${CurrencyFormatter.formatInr(result.investedAmount)} @ $safeRate% for $safeTenure yrs -> Final Value: ${CurrencyFormatter.formatInr(result.finalMaturityValue)}"
                    planRepository.saveGenericPlan(
                        planType = "LUMPSUM",
                        title = "Lumpsum MF Plan (${CurrencyFormatter.formatCompactInr(result.investedAmount)} @ $safeRate%)",
                        userNotes = "Tenure: $safeTenure yrs, Gains: ${CurrencyFormatter.formatInr(result.totalGains)}",
                        rawResultJson = summaryText
                    )
                    Toast.makeText(context, "Saved Lumpsum calculation to History!", Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("btn_save_lumpsum_scenario"),
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color(0xFF032219)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.BookmarkBorder, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Save Scenario to History", fontWeight = FontWeight.Bold)
        }

        // How This Is Calculated
        HowItIsCalculatedCard(
            formulaTitle = "Lumpsum Compound Growth Formula",
            formulaExpression = "FV = P × (1 + r / 100)^t\nReal FV = FV / (1 + inflation / 100)^t",
            workedExampleTitle = "Worked Example",
            workedExampleDetails = listOf(
                "Principal (P) = ₹1,00,000",
                "Annual Return Rate (r) = 12% p.a., Tenure (t) = 10 Years",
                "Compound Factor = (1 + 0.12)^10 = (1.12)^10 ≈ 3.105848",
                "Final Maturity Value (FV) = 1,00,000 × 3.105848 = ₹3,10,584.82 (approx ₹3,10,584)",
                "Total Wealth Gained = ₹3,10,584.82 - ₹1,00,000 = ₹2,10,584.82"
            )
        )

        // Standard Disclaimer
        EducationalDisclaimerCard()
    }
}
