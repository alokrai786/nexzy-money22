package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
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
import com.example.domain.calculator.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.CurrencyFormatter
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.util.Locale

@Composable
fun DividendIncomeCalculatorView(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val database = remember { AppDatabase.getInstance(context) }
    val planRepository = remember {
        SavedCalculationPlanRepository(database.savedCalculationPlanDao(), database.historyDao())
    }

    var sharesText by remember { mutableStateOf("200") }
    var dividendPerShareText by remember { mutableStateOf("12.50") }
    var paymentsPerYearText by remember { mutableStateOf("2") }
    var purchasePriceText by remember { mutableStateOf("400") }
    var currentPriceText by remember { mutableStateOf("500") }
    var showMultiYearScenario by remember { mutableStateOf(true) }
    var growthRateFloat by remember { mutableFloatStateOf(0f) }

    val sharesVal = sharesText.toLongOrNull()
    val dividendVal = dividendPerShareText.toBigDecimalOrNull()
    val paymentsVal = paymentsPerYearText.toIntOrNull()
    val purchasePriceVal = purchasePriceText.toBigDecimalOrNull()
    val currentPriceVal = currentPriceText.toBigDecimalOrNull()

    val sharesError = when {
        sharesText.isBlank() -> "Number of shares is required"
        sharesVal == null || sharesVal <= 0L -> "Shares held must be greater than 0"
        else -> null
    }
    val dividendError = when {
        dividendPerShareText.isBlank() -> "Dividend per share is required"
        dividendVal == null || dividendVal < BigDecimal.ZERO -> "Dividend per share cannot be negative"
        else -> null
    }
    val paymentsError = when {
        paymentsPerYearText.isBlank() -> "Payments per year is required"
        paymentsVal == null || paymentsVal <= 0 || paymentsVal > 365 -> "Payments/year must be between 1 and 365"
        else -> null
    }
    val purchasePriceError = when {
        purchasePriceText.isBlank() -> "Original buy price is required"
        purchasePriceVal == null || purchasePriceVal <= BigDecimal.ZERO -> "Original buy price must be > ₹0"
        else -> null
    }
    val currentPriceError = when {
        currentPriceText.isBlank() -> "Current market price is required"
        currentPriceVal == null || currentPriceVal <= BigDecimal.ZERO -> "Current market price must be > ₹0"
        else -> null
    }

    val inputsValid = sharesError == null &&
        dividendError == null &&
        paymentsError == null &&
        purchasePriceError == null &&
        currentPriceError == null

    val evaluation = remember(
        sharesVal, dividendVal, paymentsVal, purchasePriceVal, currentPriceVal, growthRateFloat, inputsValid
    ) {
        if (!inputsValid) null
        else DividendIncomeCalculator.calculateValidated(
            DividendIncomeInputs(
                sharesHeld = sharesVal!!,
                dividendPerSharePerPayment = dividendVal!!,
                paymentsPerYear = paymentsVal!!,
                originalPurchasePricePerShare = purchasePriceVal!!,
                currentMarketPricePerShare = currentPriceVal!!,
                optionalAnnualDividendGrowthPercent = BigDecimal.valueOf(growthRateFloat.toDouble())
            )
        )
    }

    val validResult = (evaluation as? DividendIncomeValidationResult.Valid)?.result

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dividend_income_calculator_view"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Non-Guarantee & Pre-Tax Disclosure Banner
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
                Icon(Icons.Default.Info, contentDescription = "Dividend disclosure", tint = AmberAccent, modifier = Modifier.size(20.dp))
                Text(
                    text = "Pre-tax estimate only (dividend tax & Section 194 TDS excluded). Future dividends are not guaranteed and may change or stop.",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
        }

        // Inputs Card
        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "HOLDING & DIVIDEND DETAILS",
                    color = EmeraldPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )

                OutlinedTextField(
                    value = sharesText,
                    onValueChange = { raw -> sharesText = raw.filter { it.isDigit() } },
                    label = { Text("Number of Shares Held", fontSize = 12.sp) },
                    isError = sharesError != null,
                    supportingText = sharesError?.let { err -> { Text(err) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dividend_shares_input")
                )

                StockDecimalField(
                    value = dividendPerShareText,
                    onValueChange = { dividendPerShareText = it },
                    label = "Dividend per Share per Payment (₹)",
                    error = dividendError,
                    parsedAmount = dividendVal,
                    testTag = "dividend_per_share_input"
                )

                Text(
                    text = "Payments per Year",
                    color = TextSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DividendFrequencyPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = paymentsVal == preset.paymentsPerYear,
                            onClick = { paymentsPerYearText = preset.paymentsPerYear.toString() },
                            label = { Text(preset.label, fontSize = 11.sp) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("dividend_freq_${preset.name.lowercase()}")
                        )
                    }
                }

                OutlinedTextField(
                    value = paymentsPerYearText,
                    onValueChange = { raw -> paymentsPerYearText = raw.filter { it.isDigit() } },
                    label = { Text("Custom Payments per Year", fontSize = 12.sp) },
                    isError = paymentsError != null,
                    supportingText = paymentsError?.let { err -> { Text(err) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dividend_payments_per_year_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        StockDecimalField(
                            value = purchasePriceText,
                            onValueChange = { purchasePriceText = it },
                            label = "Original Buy Price (₹)",
                            error = purchasePriceError,
                            parsedAmount = purchasePriceVal,
                            testTag = "dividend_purchase_price_input"
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        StockDecimalField(
                            value = currentPriceText,
                            onValueChange = { currentPriceText = it },
                            label = "Current CMP (₹)",
                            error = currentPriceError,
                            parsedAmount = currentPriceVal,
                            testTag = "dividend_current_price_input"
                        )
                    }
                }

                HorizontalDivider(color = DividerColor)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Include 1, 3 & 5-Year Scenario Projection",
                        color = TextPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = showMultiYearScenario,
                        onCheckedChange = { showMultiYearScenario = it },
                        modifier = Modifier.testTag("dividend_projection_switch")
                    )
                }

                if (showMultiYearScenario) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Optional Annual Dividend Growth Scenario", color = TextSecondary, fontSize = 11.5.sp)
                            Text(
                                text = "${String.format(Locale.US, "%.1f", growthRateFloat)}% p.a.",
                                color = LimeAccent,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = growthRateFloat,
                            onValueChange = { growthRateFloat = it },
                            valueRange = 0f..15f,
                            steps = 29,
                            modifier = Modifier.testTag("dividend_growth_slider")
                        )
                    }
                }
            }
        }

        if (validResult != null) {
            val secondaryColor = TextSecondary
            val standardData = remember(validResult, showMultiYearScenario, secondaryColor) {
                val slices = listOf(
                    ChartSlice("Original Cost", validResult.originalInvestmentCost.toDouble(), FiroziElectric),
                    ChartSlice("Annual Dividend", validResult.annualDividendIncome.toDouble(), Color(0xFF10B981))
                ).filter { it.value > 0 }

                val breakdown = buildList {
                    add(
                        ResultBreakdownItem(
                            "Dividend Income per Payment",
                            CurrencyFormatter.formatInr(validResult.dividendIncomePerPayment, showDecimals = true),
                            FiroziElectric
                        )
                    )
                    add(
                        ResultBreakdownItem(
                            "Annual Dividend Income (Pre-Tax)",
                            CurrencyFormatter.formatInr(validResult.annualDividendIncome, showDecimals = true),
                            Color(0xFF10B981),
                            isPrimaryHighlight = true
                        )
                    )
                    add(
                        ResultBreakdownItem(
                            "Monthly Equivalent Dividend",
                            "${CurrencyFormatter.formatInr(validResult.monthlyEquivalentDividendIncome, showDecimals = true)}/mo",
                            SageGreen
                        )
                    )
                    add(
                        ResultBreakdownItem(
                            "Current Holding Value",
                            CurrencyFormatter.formatInr(validResult.currentHoldingValue, showDecimals = true),
                            Color(0xFFA78BFA)
                        )
                    )
                    add(
                        ResultBreakdownItem(
                            "Current Dividend Yield",
                            "${validResult.currentDividendYieldPercent}%",
                            AmberAccent,
                            isPrimaryHighlight = true
                        )
                    )
                    add(
                        ResultBreakdownItem(
                            "Yield on Original Cost",
                            "${validResult.yieldOnCostPercent}%",
                            LimeAccent,
                            isPrimaryHighlight = true
                        )
                    )
                    if (showMultiYearScenario) {
                        add(
                            ResultBreakdownItem(
                                "1-Year Projected Cumulative (Illustrative)",
                                CurrencyFormatter.formatInr(validResult.projected1YearIncome, showDecimals = true),
                                secondaryColor
                            )
                        )
                        add(
                            ResultBreakdownItem(
                                "3-Year Projected Cumulative (Illustrative)",
                                CurrencyFormatter.formatInr(validResult.projected3YearCumulativeIncome, showDecimals = true),
                                secondaryColor
                            )
                        )
                        add(
                            ResultBreakdownItem(
                                "5-Year Projected Cumulative (Illustrative)",
                                CurrencyFormatter.formatInr(validResult.projected5YearCumulativeIncome, showDecimals = true),
                                secondaryColor
                            )
                        )
                    }
                }

                val chips = listOf(
                    ResultMetricChip("Current Yield", "${validResult.currentDividendYieldPercent}%", Icons.Default.Percent),
                    ResultMetricChip("Yield on Cost", "${validResult.yieldOnCostPercent}%", Icons.AutoMirrored.Filled.TrendingUp),
                    ResultMetricChip("Monthly Eq.", CurrencyFormatter.formatInr(validResult.monthlyEquivalentDividendIncome, true), Icons.Default.CalendarMonth),
                    ResultMetricChip("Payouts/Yr", "${validResult.paymentsPerYear}", Icons.Default.Repeat)
                )

                val progHeaders = if (showMultiYearScenario) listOf("Horizon", "Annual Payout", "Cumulative (Pre-Tax)") else emptyList()
                val progRows = if (showMultiYearScenario) {
                    validResult.projections.map { pt ->
                        listOf(
                            "${pt.years} Year${if (pt.years > 1) "s" else ""}",
                            CurrencyFormatter.formatInr(pt.projectedAnnualDividend, showDecimals = true),
                            CurrencyFormatter.formatInr(pt.cumulativeDividendIncome, showDecimals = true)
                        )
                    }
                } else emptyList()

                StandardResultData(
                    calculatorTitle = "Dividend Income & Yield",
                    category = "Investing & Wealth",
                    badgeTitle = "DIVIDEND YIELD (PRE-TAX)",
                    badgeIcon = Icons.Default.Payments,
                    highlightBadgeText = "${validResult.currentDividendYieldPercent}% Yield",
                    primaryResultLabel = "Estimated Annual Dividend Income (Pre-Tax)",
                    primaryResultValue = CurrencyFormatter.formatInr(validResult.annualDividendIncome, showDecimals = true),
                    primaryResultSubValue = "Monthly Eq: ${CurrencyFormatter.formatInr(validResult.monthlyEquivalentDividendIncome, true)}/mo  •  Yield on Cost: ${validResult.yieldOnCostPercent}%",
                    chartSlices = slices,
                    chartCenterTitle = "${validResult.currentDividendYieldPercent}%",
                    chartCenterSubtitle = "Curr Yield",
                    breakdownItems = breakdown,
                    metricChips = chips,
                    goalStatement = "Estimated Annual Dividend Income: ${CurrencyFormatter.formatInr(validResult.annualDividendIncome, true)} (${validResult.currentDividendYieldPercent}% current yield, ${validResult.yieldOnCostPercent}% yield on cost).",
                    planSummaryText = "Shares: ${validResult.sharesHeld}, DPS: ${CurrencyFormatter.formatInr(validResult.dividendPerSharePerPayment, true)} x ${validResult.paymentsPerYear}/yr, Annual Dividend: ${CurrencyFormatter.formatInr(validResult.annualDividendIncome, true)}, Current Yield: ${validResult.currentDividendYieldPercent}%, YoC: ${validResult.yieldOnCostPercent}%.",
                    additionalNotes = listOf(
                        "Future dividend payouts are NOT guaranteed; boards may revise, suspend, or discontinue dividends.",
                        "Tax excluded: Dividend income is taxable at your slab rate in India and subject to 10% TDS u/s 194 beyond statutory thresholds."
                    ),
                    progressionHeaders = progHeaders,
                    progressionRows = progRows
                )
            }

            StandardCalculatorResultCard(
                data = standardData,
                modifier = Modifier.testTag("dividend_income_result_card")
            )

            Button(
                onClick = {
                    coroutineScope.launch {
                        val summary = "Dividend (${validResult.sharesHeld} sh) | Annual: ${CurrencyFormatter.formatInr(validResult.annualDividendIncome, true)} | Curr Yield: ${validResult.currentDividendYieldPercent}% | YoC: ${validResult.yieldOnCostPercent}%"
                        planRepository.saveGenericPlan(
                            planType = "DIVIDEND_INCOME",
                            title = "Dividend Income (${validResult.sharesHeld} shares • ${validResult.currentDividendYieldPercent}%)",
                            userNotes = "Pre-tax • ${validResult.paymentsPerYear} payouts/year",
                            rawResultJson = summary
                        )
                        Toast.makeText(context, "Saved Dividend plan to History!", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btn_save_dividend_scenario"),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.BookmarkBorder, contentDescription = "Save scenario", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save Scenario to History", fontWeight = FontWeight.Bold)
            }
        }

        HowItIsCalculatedCard(
            formulaTitle = "Dividend Income & Yield Formulas",
            formulaExpression = "Income / Payment = Shares × Dividend per Share\n" +
                "Annual Dividend = Shares × DPS × Payments per Year\n" +
                "Monthly Equivalent = Annual Dividend ÷ 12\n" +
                "Current Yield (%) = (Annual Dividend ÷ Current Holding Value) × 100\n" +
                "Yield on Cost (%) = (Annual Dividend ÷ Original Cost) × 100",
            workedExampleTitle = "Worked Example (200 shares, ₹12.50 DPS, 2/yr, Buy ₹400, CMP ₹500)",
            workedExampleDetails = listOf(
                "Income per Payment = 200 × ₹12.50 = ₹2,500.00",
                "Annual Dividend = 200 × ₹12.50 × 2 = ₹5,000.00 (Pre-tax)",
                "Monthly Equivalent = ₹5,000 ÷ 12 = ₹416.67/month",
                "Current Holding Value = 200 × ₹500 = ₹1,00,000.00 → Yield = 5.00%",
                "Original Investment Cost = 200 × ₹400 = ₹80,000.00 → Yield on Cost = 6.25%"
            )
        )

        EducationalDisclaimerCard()
    }
}
