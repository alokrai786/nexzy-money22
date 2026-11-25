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
import com.example.domain.calculator.GratuityDomainCalculator
import com.example.domain.calculator.GratuityInputs
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.CurrencyFormatter
import com.example.utils.NexzyRemoteConfig
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode

@Composable
fun GratuityCalculatorView(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val database = remember { AppDatabase.getInstance(context) }
    val planRepository = remember { SavedCalculationPlanRepository(database.savedCalculationPlanDao()) }

    // Input States
    var basicPlusDaText by remember { mutableStateOf("50000") }
    var serviceYearsText by remember { mutableStateOf("10") }
    var serviceMonthsText by remember { mutableStateOf("0") }
    var isCoveredUnderAct by remember { mutableStateOf(true) }

    // Statutory Ceiling from Remote Config
    val statutoryCeiling = NexzyRemoteConfig.gratuityTaxExemptCeiling // ₹20 Lakhs

    // Validation
    val basicVal = basicPlusDaText.toBigDecimalOrNull()
    val yearsVal = serviceYearsText.toIntOrNull()
    val monthsVal = serviceMonthsText.toIntOrNull() ?: 0

    val basicError = when {
        basicPlusDaText.isBlank() -> "Basic + DA cannot be empty"
        basicVal == null || basicVal <= BigDecimal.ZERO -> "Basic + DA must be greater than zero"
        basicVal > BigDecimal("10000000") -> "Basic + DA exceeds ₹1 Crore limit"
        else -> null
    }

    val yearsError = when {
        serviceYearsText.isBlank() -> "Service years cannot be empty"
        yearsVal == null || yearsVal < 0 -> "Service years cannot be negative"
        yearsVal > 60 -> "Service years exceeds realistic career length"
        else -> null
    }

    val monthsError = when {
        monthsVal < 0 || monthsVal > 11 -> "Additional months must be between 0 and 11"
        else -> null
    }

    val isValid = basicError == null && yearsError == null && monthsError == null

    val safeBasic = basicVal ?: BigDecimal("50000")
    val safeYears = yearsVal ?: 10
    val safeMonths = monthsVal

    val result = remember(safeBasic, safeYears, safeMonths, isCoveredUnderAct, statutoryCeiling, isValid) {
        GratuityDomainCalculator.calculate(
            GratuityInputs(
                monthlyBasicPlusDa = if (isValid) safeBasic else BigDecimal("50000"),
                completedYears = if (isValid) safeYears else 10,
                additionalMonths = safeMonths,
                isCoveredUnderAct = isCoveredUnderAct,
                statutoryCeiling = statutoryCeiling
            )
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("gratuity_calculator_view"),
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Gratuity Payout Parameters",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "Payment of Gratuity Act, 1972 (Tax exemption up to ₹20 Lakh)",
                            fontSize = 11.sp,
                            color = EmeraldLight
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0x33FBBF24)
                    ) {
                        Text(
                            text = "SEC 10(10) TAX EXEMPT",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFBBF24),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                // Input 1: Last Drawn Monthly Basic + DA
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Last Drawn Monthly Basic + DA", fontSize = 13.sp, color = TextSecondary)
                        Text(
                            text = CurrencyFormatter.formatInr(safeBasic),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldLight
                        )
                    }

                    OutlinedTextField(
                        value = basicPlusDaText,
                        onValueChange = { basicPlusDaText = it.filter { c -> c.isDigit() } },
                        prefix = { Text("₹ ", color = EmeraldPrimary, fontWeight = FontWeight.Bold) },
                        isError = basicError != null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_gratuity_basic"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    InWordsAmountHint(amount = safeBasic)

                    if (basicError != null) {
                        Text(basicError, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "₹25,000" to "25000",
                            "₹50,000" to "50000",
                            "₹75,000" to "75000",
                            "₹1 Lakh" to "100000",
                            "₹1.5 Lakh" to "150000"
                        ).forEach { (label, amt) ->
                            AssistChip(
                                onClick = { basicPlusDaText = amt },
                                label = { Text(label, fontSize = 11.sp) }
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color(0x1AFFFFFF))

                // Input 2: Completed Years & Additional Months
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Completed Years", fontSize = 12.sp, color = TextSecondary)
                        OutlinedTextField(
                            value = serviceYearsText,
                            onValueChange = { serviceYearsText = it.filter { c -> c.isDigit() } },
                            suffix = { Text("Yrs") },
                            isError = yearsError != null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("input_gratuity_years")
                        )
                        if (yearsError != null) {
                            Text(yearsError, color = MaterialTheme.colorScheme.error, fontSize = 10.sp)
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Additional Months (0-11)", fontSize = 12.sp, color = TextSecondary)
                        OutlinedTextField(
                            value = serviceMonthsText,
                            onValueChange = { serviceMonthsText = it.filter { c -> c.isDigit() } },
                            suffix = { Text("Mos") },
                            isError = monthsError != null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("input_gratuity_months")
                        )
                        if (monthsError != null) {
                            Text(monthsError, color = MaterialTheme.colorScheme.error, fontSize = 10.sp)
                        }
                    }
                }

                // 6 Months Rounding Notice for Covered Employees
                if (isCoveredUnderAct && safeMonths >= 6) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0x1A10B981),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "✓ Section 4(2) Rounding: $safeYears years and $safeMonths months rounds up to ${result.roundedYearsOfService} completed years.",
                            fontSize = 11.sp,
                            color = EmeraldLight,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }

                HorizontalDivider(color = Color(0x1AFFFFFF))

                // Input 3: Employer Coverage Category
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Employer Gratuity Act Coverage", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = isCoveredUnderAct,
                            onClick = { isCoveredUnderAct = true },
                            label = { Text("Covered under Act (15/26 days)", fontSize = 11.sp) },
                            leadingIcon = { if (isCoveredUnderAct) Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) },
                            modifier = Modifier.weight(1f).testTag("chip_gratuity_covered")
                        )
                        FilterChip(
                            selected = !isCoveredUnderAct,
                            onClick = { isCoveredUnderAct = false },
                            label = { Text("Not Covered (15/30 days)", fontSize = 11.sp) },
                            leadingIcon = { if (!isCoveredUnderAct) Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) },
                            modifier = Modifier.weight(1f).testTag("chip_gratuity_not_covered")
                        )
                    }
                }

                // Eligibility Status Banner
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (result.isEligible) Color(0x1A10B981) else Color(0x1AF59E0B),
                    border = BorderStroke(1.dp, if (result.isEligible) Color(0x3310B981) else Color(0x33F59E0B)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (result.isEligible) Icons.Default.CheckCircle else Icons.Default.Warning,
                            contentDescription = null,
                            tint = if (result.isEligible) EmeraldLight else Color(0xFFF59E0B),
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = if (result.isEligible) "Eligible for Gratuity (${result.roundedYearsOfService} Years of Service)" else "Service Less than 5 Years (${result.roundedYearsOfService} Years)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (result.isEligible) EmeraldLight else Color(0xFFF59E0B)
                            )
                            Text(
                                text = result.eligibilityExplanation,
                                fontSize = 10.sp,
                                color = TextSecondary,
                                lineHeight = 14.sp
                            )
                        }
                    }
                }
            }
        }

        // Standard Results Card
        val mutedTextColor = TextMuted
        val standardData = remember(result, safeBasic, safeYears, safeMonths, isCoveredUnderAct, mutedTextColor) {
            val chartSlices = listOf(
                ChartSlice("Tax-Exempt Gratuity", result.taxExemptGratuity.toDouble(), EmeraldPrimary),
                ChartSlice("Taxable Amount (Above ₹20L)", result.taxableGratuity.toDouble(), Color(0xFFF43F5E))
            ).filter { it.value > 0 }

            val breakdown = listOf(
                ResultBreakdownItem("Total Gratuity Amount", CurrencyFormatter.formatInr(result.calculatedGratuity, showDecimals = true), EmeraldPrimary, isPrimaryHighlight = true),
                ResultBreakdownItem("Tax-Exempt Gratuity (Sec 10(10))", CurrencyFormatter.formatInr(result.taxExemptGratuity, showDecimals = true), LimeAccent, isPrimaryHighlight = true),
                ResultBreakdownItem("Taxable Gratuity Portion", CurrencyFormatter.formatInr(result.taxableGratuity, showDecimals = true), if (result.taxableGratuity > BigDecimal.ZERO) Color(0xFFF43F5E) else mutedTextColor),
                ResultBreakdownItem("Statutory Exemption Ceiling", CurrencyFormatter.formatInr(statutoryCeiling), Color(0xFF38BDF8)),
                ResultBreakdownItem("Effective Service Considered", "${result.roundedYearsOfService} Years (Working Days: ${if (isCoveredUnderAct) "26" else "30"})", Color(0xFFA78BFA)),
                ResultBreakdownItem("Monthly Basic + DA Salary", CurrencyFormatter.formatInr(safeBasic), Color(0xFF64748B))
            )

            val chips = listOf(
                ResultMetricChip("Gratuity", CurrencyFormatter.formatCompactInr(result.calculatedGratuity), Icons.Default.AccountBalance),
                ResultMetricChip("Tax-Free", CurrencyFormatter.formatCompactInr(result.taxExemptGratuity), Icons.Default.Shield),
                ResultMetricChip("Service", "${result.roundedYearsOfService} Yrs", Icons.Default.Work),
                ResultMetricChip("Formula", if (isCoveredUnderAct) "15/26 Days" else "15/30 Days", Icons.Default.Calculate)
            )

            val notes = listOf(
                "Statutory Formula: ${if (isCoveredUnderAct) "(15 × Last Basic × Years) / 26" else "(15 × Last Basic × Years) / 30"}.",
                "Tax Exemption Ceiling: Under Section 10(10) of the Income Tax Act, gratuity up to ₹20,00,000 is 100% tax-exempt.",
                "Service Rounding: Under Section 4(2) of the Act, an additional service period rounds up to the next full year ONLY if it is strictly in excess of six months (> 6 months). Exactly 6 months does not round up."
            )

            StandardResultData(
                calculatorTitle = "Gratuity Calculator",
                category = "Career & Planning",
                badgeTitle = "STATUTORY GRATUITY PAYOUT",
                badgeIcon = Icons.Default.AccountBalance,
                highlightBadgeText = "₹20L Tax-Free Limit",
                primaryResultLabel = "Total Estimated Gratuity Payout",
                primaryResultValue = CurrencyFormatter.formatInr(result.calculatedGratuity, showDecimals = true),
                primaryResultSubValue = "Tax-Free: ${CurrencyFormatter.formatInr(result.taxExemptGratuity, showDecimals = true)}  |  Taxable: ${CurrencyFormatter.formatInr(result.taxableGratuity, showDecimals = true)}",
                breakdownItems = breakdown,
                chartSlices = chartSlices,
                chartCenterTitle = CurrencyFormatter.formatCompactInr(result.calculatedGratuity),
                chartCenterSubtitle = "Gratuity",
                metricChips = chips,
                goalStatement = "Compute statutory gratuity of ${CurrencyFormatter.formatInr(result.calculatedGratuity, showDecimals = true)} for ${result.roundedYearsOfService} years of dedicated service.",
                planSummaryText = "Basic + DA: ${CurrencyFormatter.formatInr(safeBasic)}, Service: ${result.roundedYearsOfService} yrs (${if (isCoveredUnderAct) "Covered" else "Not Covered"}). Gratuity: ${CurrencyFormatter.formatInr(result.calculatedGratuity, showDecimals = true)}.",
                additionalNotes = notes
            )
        }

        StandardCalculatorResultCard(
            data = standardData,
            modifier = Modifier.testTag("gratuity_result_card")
        )

        // Save Scenario Button
        Button(
            onClick = {
                coroutineScope.launch {
                    val summaryText = "Gratuity for ${result.roundedYearsOfService} yrs service @ ${CurrencyFormatter.formatInr(safeBasic)} basic -> Gratuity: ${CurrencyFormatter.formatInr(result.calculatedGratuity, showDecimals = true)} (${if (isCoveredUnderAct) "Covered" else "Not Covered"})"
                    planRepository.saveGenericPlan(
                        planType = "GRATUITY",
                        title = "Gratuity Plan (${result.roundedYearsOfService} Yrs @ ${CurrencyFormatter.formatInr(safeBasic)})",
                        userNotes = "Tax-Free: ${CurrencyFormatter.formatInr(result.taxExemptGratuity)}, Taxable: ${CurrencyFormatter.formatInr(result.taxableGratuity)}",
                        rawResultJson = summaryText
                    )
                    Toast.makeText(context, "Saved Gratuity calculation to History!", Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("btn_save_gratuity_scenario"),
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color(0xFF032219)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.BookmarkBorder, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Save Scenario to History", fontWeight = FontWeight.Bold)
        }

        // How This Is Calculated Card
        HowItIsCalculatedCard(
            formulaTitle = "Payment of Gratuity Act Statutory Formula",
            formulaExpression = "Covered under Act: Gratuity = Basic × (15 / 26) × Years\nNot Covered: Gratuity = Basic × (15 / 30) × Years",
            workedExampleTitle = "Golden Test Example (₹50,000 Basic, 10 Years Service)",
            workedExampleDetails = listOf(
                "Last Drawn Monthly Basic + DA = ₹50,000",
                "Completed Years of Service = 10 Years",
                "Working Days in Month = 26 days (as per Section 4(2))",
                "Gratuity = 50,000 × (15 / 26) × 10",
                "Gratuity = (50,000 × 150) / 26 = 75,00,000 / 26 = ₹2,88,461.54",
                "Tax Exemption Ceiling = ₹20,00,000 under Section 10(10)",
                "Taxable Portion = ₹0 (Entire ₹2,88,461.54 is 100% tax-free)"
            )
        )

        // Standard Disclaimer
        EducationalDisclaimerCard()
    }
}
