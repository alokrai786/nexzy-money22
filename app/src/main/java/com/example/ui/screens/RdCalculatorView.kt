package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AppDatabase
import com.example.data.repository.SavedCalculationPlanRepository
import com.example.domain.calculator.RdDomainCalculator
import com.example.domain.calculator.RdInputs
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.CurrencyFormatter
import com.example.utils.NexzyRemoteConfig
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.roundToInt

@Composable
fun RdCalculatorView(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val database = remember { AppDatabase.getInstance(context) }
    val planRepository = remember { SavedCalculationPlanRepository(database.savedCalculationPlanDao()) }

    // Input States
    var monthlyDepositText by remember { mutableStateOf("1000") }
    var annualRateText by remember { mutableStateOf("6.0") }
    var tenureText by remember { mutableStateOf("12") }
    var isTenureInYears by remember { mutableStateOf(false) }
    var isSeniorCitizen by remember { mutableStateOf(false) }

    // Validation
    val depositVal = monthlyDepositText.toBigDecimalOrNull()
    val rateVal = annualRateText.toBigDecimalOrNull()
    val tenureVal = tenureText.toIntOrNull()

    val depositError = when {
        monthlyDepositText.isBlank() -> "Deposit amount cannot be empty"
        depositVal == null || depositVal <= BigDecimal.ZERO -> "Deposit must be greater than zero"
        depositVal > BigDecimal("10000000") -> "Monthly deposit exceeds ₹1 Crore limit"
        else -> null
    }

    val rateError = when {
        annualRateText.isBlank() -> "Interest rate cannot be empty"
        rateVal == null || rateVal < BigDecimal.ZERO -> "Interest rate cannot be negative"
        rateVal > BigDecimal("50.0") -> "Interest rate cannot exceed 50%"
        else -> null
    }

    val tenureError = when {
        tenureText.isBlank() -> "Tenure cannot be empty"
        tenureVal == null || tenureVal <= 0 -> "Tenure must be at least 1 month"
        !isTenureInYears && tenureVal > 120 -> "Tenure cannot exceed 120 months (10 years)"
        isTenureInYears && tenureVal > 10 -> "Tenure cannot exceed 10 years"
        else -> null
    }

    val isValid = depositError == null && rateError == null && tenureError == null

    val safeDeposit = depositVal ?: BigDecimal("1000")
    val safeRate = rateVal ?: BigDecimal("6.0")
    val safeMonths = if (isTenureInYears) (tenureVal ?: 1) * 12 else (tenureVal ?: 12)

    val result = remember(safeDeposit, safeRate, safeMonths, isSeniorCitizen, isValid) {
        if (!isValid) {
            RdDomainCalculator.calculate(
                RdInputs(
                    monthlyDeposit = safeDeposit,
                    annualRatePercent = safeRate,
                    tenureMonths = safeMonths,
                    isSeniorCitizen = false
                )
            )
        } else {
            RdDomainCalculator.calculate(
                RdInputs(
                    monthlyDeposit = safeDeposit,
                    annualRatePercent = safeRate,
                    tenureMonths = safeMonths,
                    isSeniorCitizen = isSeniorCitizen,
                    seniorCitizenBonusPercent = NexzyRemoteConfig.seniorCitizenRdBonus
                )
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("rd_calculator_view"),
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
                    text = "Recurring Deposit (RD) Parameters",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )

                // Input 1: Monthly Deposit Amount
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Monthly Installment",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondary
                        )
                        Text(
                            text = "${CurrencyFormatter.formatInr(safeDeposit)} / mo",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldLight
                        )
                    }

                    OutlinedTextField(
                        value = monthlyDepositText,
                        onValueChange = { monthlyDepositText = it.filter { char -> char.isDigit() } },
                        prefix = { Text("₹ ", color = EmeraldPrimary, fontWeight = FontWeight.Bold) },
                        isError = depositError != null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_rd_deposit"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    InWordsAmountHint(amount = safeDeposit)

                    if (depositError != null) {
                        Text(depositError, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "₹500" to "500",
                            "₹1,000" to "1000",
                            "₹2,500" to "2500",
                            "₹5,000" to "5000",
                            "₹10,000" to "10000",
                            "₹25,000" to "25000"
                        ).forEach { (label, amt) ->
                            AssistChip(
                                onClick = { monthlyDepositText = amt },
                                label = { Text(label, fontSize = 11.sp) }
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Input 2: Interest Rate %
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Annual Interest Rate",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondary
                        )
                        Text(
                            text = "${result.effectiveRatePercent}% p.a.",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            style = FinancialFigureStyle
                        )
                    }

                    OutlinedTextField(
                        value = annualRateText,
                        onValueChange = { annualRateText = it },
                        suffix = { Text("% p.a.", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) },
                        isError = rateError != null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_rd_rate"),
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
                        listOf("5.5% (Post Office)" to "5.5", "6.0% (PSU Banks)" to "6.0", "7.0% (Private)" to "7.0", "7.5% (High Yield)" to "7.5").forEach { (label, r) ->
                            AssistChip(
                                onClick = { annualRateText = r },
                                label = { Text(label, fontSize = 11.sp) }
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Input 3: Tenure (Months / Years Toggle)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Deposit Tenure",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondary
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            FilterChip(
                                selected = !isTenureInYears,
                                onClick = {
                                    if (isTenureInYears) {
                                        val yrs = tenureText.toIntOrNull() ?: 1
                                        tenureText = (yrs * 12).toString()
                                        isTenureInYears = false
                                    }
                                },
                                label = { Text("Months", fontSize = 11.sp) }
                            )
                            FilterChip(
                                selected = isTenureInYears,
                                onClick = {
                                    if (!isTenureInYears) {
                                        val mos = tenureText.toIntOrNull() ?: 12
                                        tenureText = (mos / 12).coerceAtLeast(1).toString()
                                        isTenureInYears = true
                                    }
                                },
                                label = { Text("Years", fontSize = 11.sp) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = tenureText,
                        onValueChange = { tenureText = it.filter { char -> char.isDigit() } },
                        suffix = { Text(if (isTenureInYears) "Years" else "Months", color = Color(0xFFFBBF24), fontWeight = FontWeight.Bold) },
                        isError = tenureError != null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_rd_tenure"),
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
                        if (!isTenureInYears) {
                            listOf(6, 12, 24, 36, 60, 120).forEach { m ->
                                AssistChip(
                                    onClick = { tenureText = m.toString() },
                                    label = { Text("$m Mos", fontSize = 11.sp) }
                                )
                            }
                        } else {
                            listOf(1, 2, 3, 5, 7, 10).forEach { y ->
                                AssistChip(
                                    onClick = { tenureText = y.toString() },
                                    label = { Text("$y Yrs", fontSize = 11.sp) }
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Senior Citizen Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Senior Citizen Rate Bonus (+0.50% p.a.)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                        Text(
                            text = "Higher interest rate & ₹50,000 TDS exemption threshold",
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = isSeniorCitizen,
                        onCheckedChange = { isSeniorCitizen = it },
                        modifier = Modifier.testTag("switch_rd_senior_citizen")
                    )
                }
            }
        }

        // Standard Results Card
        val standardData = remember(result, safeDeposit, safeRate, safeMonths, isSeniorCitizen) {
            val chartSlices = listOf(
                ChartSlice("Total Deposited", result.totalDeposited.toDouble(), Color(0xFF64748B)),
                ChartSlice("Interest Earned", result.interestEarned.toDouble(), EmeraldPrimary)
            )

            val breakdown = listOf(
                ResultBreakdownItem("Final Maturity Value", CurrencyFormatter.formatInr(result.maturityValue), EmeraldPrimary, isPrimaryHighlight = true),
                ResultBreakdownItem("Total Interest Earned", CurrencyFormatter.formatInr(result.interestEarned), LimeAccent, isPrimaryHighlight = true),
                ResultBreakdownItem("Total Amount Deposited", CurrencyFormatter.formatInr(result.totalDeposited), Color(0xFF64748B)),
                ResultBreakdownItem("Effective Interest Rate", "${result.effectiveRatePercent}% p.a. (Quarterly Compounded)", Color(0xFF38BDF8)),
                ResultBreakdownItem("Section 194A TDS Status", if (result.isTdsApplicable) "TDS Applies (Exceeds ₹${CurrencyFormatter.formatInr(result.tdsThreshold)})" else "Tax-Free at Bank (Below ₹${CurrencyFormatter.formatInr(result.tdsThreshold)} limit)", if (result.isTdsApplicable) Color(0xFFF43F5E) else EmeraldLight)
            )

            val chips = listOf(
                ResultMetricChip("Maturity", CurrencyFormatter.formatCompactInr(result.maturityValue), Icons.Default.Savings),
                ResultMetricChip("Interest", CurrencyFormatter.formatCompactInr(result.interestEarned), Icons.Default.TrendingUp),
                ResultMetricChip("Tenure", "$safeMonths Months", Icons.Default.Schedule),
                ResultMetricChip("Rate", "${result.effectiveRatePercent}%", Icons.Default.Percent)
            )

            val notes = mutableListOf(
                "Compounding Frequency: Indian banks calculate RD interest quarterly as per IBA formula.",
                "TDS Threshold: Under Section 194A, TDS @ 10% is deducted by banks if total interest exceeds ₹${CurrencyFormatter.formatInr(result.tdsThreshold)} in a financial year across branches."
            )
            if (isSeniorCitizen) {
                notes.add("Senior Citizen Advantage: Higher TDS exemption ceiling of ₹50,000 under Section 80TTB.")
            }

            StandardResultData(
                calculatorTitle = "Recurring Deposit (RD) Calculator",
                category = "Investing & Wealth",
                badgeTitle = "GUARANTEED SAVINGS",
                badgeIcon = Icons.Default.Savings,
                highlightBadgeText = "Quarterly Compounding",
                primaryResultLabel = "Estimated Maturity Value",
                primaryResultValue = CurrencyFormatter.formatInr(result.maturityValue),
                primaryResultSubValue = "Deposited: ${CurrencyFormatter.formatInr(result.totalDeposited)}  |  Interest: ${CurrencyFormatter.formatInr(result.interestEarned)}",
                breakdownItems = breakdown,
                chartSlices = chartSlices,
                chartCenterTitle = CurrencyFormatter.formatCompactInr(result.maturityValue),
                chartCenterSubtitle = "Maturity",
                metricChips = chips,
                goalStatement = "Deposit ${CurrencyFormatter.formatInr(safeDeposit)} every month for $safeMonths months to accumulate ${CurrencyFormatter.formatInr(result.maturityValue)}.",
                planSummaryText = "Monthly RD: ${CurrencyFormatter.formatInr(safeDeposit)}, Rate: ${result.effectiveRatePercent}%, Tenure: $safeMonths Mos. Maturity: ${CurrencyFormatter.formatInr(result.maturityValue)}, Interest: ${CurrencyFormatter.formatInr(result.interestEarned)}.",
                additionalNotes = notes
            )
        }

        StandardCalculatorResultCard(
            data = standardData,
            modifier = Modifier.testTag("rd_result_card")
        )

        // Save Scenario Button
        Button(
            onClick = {
                coroutineScope.launch {
                    val summaryText = "RD ${CurrencyFormatter.formatInr(result.totalDeposited)} @ ${result.effectiveRatePercent}% for $safeMonths mos -> Maturity: ${CurrencyFormatter.formatInr(result.maturityValue)}, Interest: ${CurrencyFormatter.formatInr(result.interestEarned)}"
                    planRepository.saveGenericPlan(
                        planType = "RD",
                        title = "RD Plan (${CurrencyFormatter.formatInr(safeDeposit)}/mo @ ${result.effectiveRatePercent}%)",
                        userNotes = "Tenure: $safeMonths mos, Maturity: ${CurrencyFormatter.formatInr(result.maturityValue)}",
                        rawResultJson = summaryText
                    )
                    Toast.makeText(context, "Saved RD calculation to History!", Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("btn_save_rd_scenario"),
            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlueButton, contentColor = Color.White),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.BookmarkBorder, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Save Scenario to History", fontWeight = FontWeight.Bold)
        }

        // How This Is Calculated Card
        HowItIsCalculatedCard(
            formulaTitle = "Quarterly Compounded RD Formula",
            formulaExpression = "M = R × [ (1 + i)^n - 1 ] / [ 1 - (1 + i)^(-1/3) ]\nwhere i = rate / 400, n = months / 3",
            workedExampleTitle = "Golden Test Example (₹1,000/mo, 6% annual, 12 months)",
            workedExampleDetails = listOf(
                "Monthly Deposit (R) = ₹1,000, Annual Rate = 6.0% p.a., Months = 12",
                "Quarterly Rate (i) = 6.0 / 400 = 0.015",
                "Quarter Count (n) = 12 / 3 = 4 quarters",
                "Numerator = (1.015)^4 - 1 = 1.06136355 - 1 = 0.06136355",
                "Denominator = 1 - (1.015)^(-1/3) = 1 - 0.99504938 = 0.00495062",
                "Maturity Value (M) = 1,000 × (0.06136355 / 0.00495062) ≈ ₹12,394.19 (approx ₹12,394)",
                "Total Deposited = ₹12,000, Total Interest Earned = ₹394.19"
            )
        )

        // Standard Disclaimer
        EducationalDisclaimerCard()
    }
}
