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
import com.example.domain.calculator.SsyDomainCalculator
import com.example.domain.calculator.SsyInputs
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.CurrencyFormatter
import com.example.utils.NexzyRemoteConfig
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Calendar

@Composable
fun SsyCalculatorView(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val database = remember { AppDatabase.getInstance(context) }
    val planRepository = remember { SavedCalculationPlanRepository(database.savedCalculationPlanDao()) }

    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }

    // Input States
    var girlAgeText by remember { mutableStateOf("3") }
    var yearlyDepositText by remember { mutableStateOf("150000") } // Max ₹1.5L default
    var startYearText by remember { mutableStateOf(currentYear.toString()) }

    // Government Notified Rate from Remote Config
    val ssyRate = NexzyRemoteConfig.ssyInterestRate // e.g. 8.2%
    val minDeposit = NexzyRemoteConfig.ssyMinDeposit // ₹250
    val maxDeposit = NexzyRemoteConfig.ssyMaxDeposit // ₹1,50,000

    // Validation
    val ageVal = girlAgeText.toIntOrNull()
    val depositVal = yearlyDepositText.toBigDecimalOrNull()
    val startYearVal = startYearText.toIntOrNull()

    val ageError = when {
        girlAgeText.isBlank() -> "Girl age cannot be empty"
        ageVal == null || ageVal < 0 || ageVal > 10 -> "Girl's current age must be between 0 and 10 years"
        else -> null
    }

    val depositError = when {
        yearlyDepositText.isBlank() -> "Deposit cannot be empty"
        depositVal == null || depositVal < minDeposit -> "Minimum deposit is ${CurrencyFormatter.formatInr(minDeposit)} per year"
        depositVal > maxDeposit -> "Maximum deposit is ${CurrencyFormatter.formatInr(maxDeposit)} per year (Sec 80C)"
        else -> null
    }

    val yearError = when {
        startYearText.isBlank() -> "Start year cannot be empty"
        startYearVal == null || startYearVal < 2015 || startYearVal > 2040 -> "Start year must be between 2015 and 2040"
        else -> null
    }

    val isValid = ageError == null && depositError == null && yearError == null

    val safeAge = ageVal ?: 3
    val safeDeposit = depositVal ?: BigDecimal("150000")
    val safeStartYear = startYearVal ?: currentYear

    val result = remember(safeAge, safeDeposit, safeStartYear, ssyRate, isValid) {
        SsyDomainCalculator.calculate(
            SsyInputs(
                girlCurrentAge = if (isValid) safeAge else 3,
                yearlyDeposit = if (isValid) safeDeposit else BigDecimal("150000"),
                startYear = if (isValid) safeStartYear else currentYear,
                interestRatePercent = ssyRate
            )
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("ssy_calculator_view"),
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
                            text = "Sukanya Samriddhi Yojana (SSY)",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "Government notified rate: ${ssyRate}% p.a. (Tax-free under EEE)",
                            fontSize = 11.sp,
                            color = EmeraldLight
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0x33F43F5E)
                    ) {
                        Text(
                            text = "GIRL CHILD SCHEME",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF43F5E),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                // Input 1: Girl's Current Age
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Girl Child's Current Age (0 to 10 Yrs)", fontSize = 13.sp, color = TextSecondary)
                        Text("$safeAge Years Old", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF43F5E))
                    }

                    OutlinedTextField(
                        value = girlAgeText,
                        onValueChange = { girlAgeText = it.filter { c -> c.isDigit() } },
                        suffix = { Text("Years", color = Color(0xFFF43F5E), fontWeight = FontWeight.Bold) },
                        isError = ageError != null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_ssy_age"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    if (ageError != null) {
                        Text(ageError, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (0..10).forEach { a ->
                            AssistChip(
                                onClick = { girlAgeText = a.toString() },
                                label = { Text(if (a == 0) "Newborn (0)" else "$a Yrs", fontSize = 11.sp) }
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color(0x1AFFFFFF))

                // Input 2: Yearly Deposit Amount
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Annual Deposit Amount", fontSize = 13.sp, color = TextSecondary)
                        Text(
                            text = "${CurrencyFormatter.formatInr(safeDeposit)} / yr",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldLight
                        )
                    }

                    OutlinedTextField(
                        value = yearlyDepositText,
                        onValueChange = { yearlyDepositText = it.filter { c -> c.isDigit() } },
                        prefix = { Text("₹ ", color = EmeraldPrimary, fontWeight = FontWeight.Bold) },
                        isError = depositError != null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_ssy_deposit"),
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
                            "₹1,000" to "1000",
                            "₹10,000" to "10000",
                            "₹25,000" to "25000",
                            "₹50,000" to "50000",
                            "₹1 Lakh" to "100000",
                            "₹1.5 Lakh (Max 80C)" to "150000"
                        ).forEach { (label, amt) ->
                            AssistChip(
                                onClick = { yearlyDepositText = amt },
                                label = { Text(label, fontSize = 11.sp) }
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color(0x1AFFFFFF))

                // Input 3: Account Opening Year
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Account Opening Year", fontSize = 13.sp, color = TextSecondary)
                        Text("Matures in ${safeStartYear + 21}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFBBF24))
                    }

                    OutlinedTextField(
                        value = startYearText,
                        onValueChange = { startYearText = it.filter { c -> c.isDigit() } },
                        isError = yearError != null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_ssy_start_year"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    if (yearError != null) {
                        Text(yearError, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
                    }
                }

                // Statutory Timing Note Banner
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0x1A00F2FE),
                    border = BorderStroke(1.dp, Color(0x3300F2FE)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.AccessTime, contentDescription = null, tint = Color(0xFF00F2FE), modifier = Modifier.size(15.dp))
                            Text("Statutory 5th of the Month Rule", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF00F2FE))
                        }
                        Text(
                            text = "Interest is calculated on the lowest balance between the close of the 5th day and the end of the month. Depositing before the 5th of April earns full compound interest for the financial year. This calculator assumes deposits made at the start of each FY.",
                            fontSize = 11.sp,
                            color = TextSecondary,
                            lineHeight = 15.sp
                        )
                    }
                }
            }
        }

        // Standard Results Card
        val standardData = remember(result, safeDeposit, ssyRate, safeStartYear) {
            val chartSlices = listOf(
                ChartSlice("Total Deposited (15 Years)", result.totalDeposited.toDouble(), Color(0xFF64748B)),
                ChartSlice("Interest Accrued (21 Years)", result.totalInterestEarned.toDouble(), EmeraldPrimary)
            )

            val breakdown = listOf(
                ResultBreakdownItem("Final Maturity Corpus", CurrencyFormatter.formatInr(result.maturityAmount), EmeraldPrimary, isPrimaryHighlight = true),
                ResultBreakdownItem("Total Amount Deposited (15 Yrs)", CurrencyFormatter.formatInr(result.totalDeposited), Color(0xFF64748B)),
                ResultBreakdownItem("Total Tax-Free Interest Earned", CurrencyFormatter.formatInr(result.totalInterestEarned), LimeAccent, isPrimaryHighlight = true),
                ResultBreakdownItem("Account Maturity Year", "${result.maturityYear} (When girl turns ${safeAge + 21})", Color(0xFF38BDF8)),
                ResultBreakdownItem("50% Higher Education Withdrawal Limit", CurrencyFormatter.formatInr(result.maxPartialWithdrawalAt18), Color(0xFFFBBF24)),
                ResultBreakdownItem("Tax Exemption Status", "Exempt-Exempt-Exempt (EEE) under Sec 80C & Sec 10", EmeraldLight)
            )

            val chips = listOf(
                ResultMetricChip("Maturity", CurrencyFormatter.formatCompactInr(result.maturityAmount), Icons.Default.ChildCare),
                ResultMetricChip("Interest", CurrencyFormatter.formatCompactInr(result.totalInterestEarned), Icons.Default.TrendingUp),
                ResultMetricChip("Rate", "${ssyRate}% Tax-Free", Icons.Default.Percent),
                ResultMetricChip("Matures", "${result.maturityYear}", Icons.Default.Event)
            )

            val progHeaders = listOf("Yr", "Age", "Opening", "Deposit", "Interest", "Closing")
            val progRows = result.yearlySchedule.filter { it.policyYear == 1 || it.policyYear == 5 || it.policyYear == 10 || it.policyYear == 15 || it.policyYear == 18 || it.policyYear == 21 }.map {
                listOf(
                    "${it.policyYear}",
                    "${it.girlAge}",
                    CurrencyFormatter.formatCompactInr(it.openingBalance),
                    if (it.depositMade > BigDecimal.ZERO) CurrencyFormatter.formatCompactInr(it.depositMade) else "₹0",
                    CurrencyFormatter.formatCompactInr(it.interestEarned),
                    CurrencyFormatter.formatCompactInr(it.closingBalance)
                )
            }

            StandardResultData(
                calculatorTitle = "Sukanya Samriddhi Yojana (SSY) Calculator",
                category = "Investing & Wealth",
                badgeTitle = "GIRL CHILD WEALTH SCHEME",
                badgeIcon = Icons.Default.ChildCare,
                highlightBadgeText = "8.2% Tax-Free Compound",
                primaryResultLabel = "Total Maturity Amount at 21 Years",
                primaryResultValue = CurrencyFormatter.formatInr(result.maturityAmount),
                primaryResultSubValue = "Deposited: ${CurrencyFormatter.formatInr(result.totalDeposited)}  |  Total Interest: ${CurrencyFormatter.formatInr(result.totalInterestEarned)}",
                breakdownItems = breakdown,
                chartSlices = chartSlices,
                chartCenterTitle = CurrencyFormatter.formatCompactInr(result.maturityAmount),
                chartCenterSubtitle = "Maturity",
                metricChips = chips,
                goalStatement = "Deposit ${CurrencyFormatter.formatInr(safeDeposit)} annually for 15 years to secure a guaranteed tax-free fund of ${CurrencyFormatter.formatInr(result.maturityAmount)} for your daughter.",
                planSummaryText = "SSY Account opened in $safeStartYear at girl's age $safeAge. Annual deposit: ${CurrencyFormatter.formatInr(safeDeposit)} for 15 yrs @ $ssyRate%. Matures in ${result.maturityYear} with ${CurrencyFormatter.formatInr(result.maturityAmount)}.",
                additionalNotes = listOf(
                    "Deposit Timing Convention: Assumes deposit is made on or before April 5th (beginning of financial year). In accordance with Government of India SSY rules, interest is calculated on the lowest balance between the 5th and month-end and compounded annually at FY close. Depositing by April 5th earns full interest for all 12 months.",
                    "Tax Exemption (EEE Status): Under Section 80C, deposits qualify for tax deduction up to ₹1.5 Lakh ONLY under the Old Tax Regime. The annual accrued interest and final maturity payout are 100% tax-free under Section 10(11A) in both regimes.",
                    "Deposit Window: Deposits are required for only the first 15 years from account opening.",
                    "No Deposits (Years 16 to 21): The accumulated corpus continues to compound at the government-notified rate (8.2%) until full 21-year maturity.",
                    "Partial Withdrawal: Up to 50% of the balance at the end of the preceding FY can be withdrawn for higher education once the girl turns 18 or clears 10th standard."
                ),
                progressionHeaders = progHeaders,
                progressionRows = progRows
            )
        }

        StandardCalculatorResultCard(
            data = standardData,
            modifier = Modifier.testTag("ssy_result_card")
        )

        // Save Scenario Button
        Button(
            onClick = {
                coroutineScope.launch {
                    val summaryText = "SSY Account (${safeAge}yo) -> Deposited: ${CurrencyFormatter.formatInr(result.totalDeposited)}, Maturity: ${CurrencyFormatter.formatInr(result.maturityAmount)} in ${result.maturityYear} @ $ssyRate% Tax-Free"
                    planRepository.saveGenericPlan(
                        planType = "SSY",
                        title = "SSY Plan (${CurrencyFormatter.formatInr(safeDeposit)}/yr @ $ssyRate%)",
                        userNotes = "Daughter Age: $safeAge, Matures: ${result.maturityYear}, Corpus: ${CurrencyFormatter.formatInr(result.maturityAmount)}",
                        rawResultJson = summaryText
                    )
                    Toast.makeText(context, "Saved SSY calculation to History!", Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("btn_save_ssy_scenario"),
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color(0xFF032219)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.BookmarkBorder, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Save Scenario to History", fontWeight = FontWeight.Bold)
        }

        // How This Is Calculated Card
        HowItIsCalculatedCard(
            formulaTitle = "SSY 15-Year Deposit + 21-Year Accrual Rules",
            formulaExpression = "Years 1 to 15: Closing = (Opening + Deposit) × (1 + r / 100)\nYears 16 to 21: Closing = Opening × (1 + r / 100)",
            workedExampleTitle = "Worked Example (₹1.5 Lakh/yr @ 8.2% p.a.)",
            workedExampleDetails = listOf(
                "Deposit Timing: Made on or before April 5th, maximizing eligible balance for all 12 months under GoI 5th-of-the-month rule.",
                "Tax Treatment: Section 80C deduction applies ONLY in Old Tax Regime. Interest & maturity are 100% tax-exempt (EEE status).",
                "Deposit Period = Exactly 15 financial years (Total Invested: 15 × ₹1,50,000 = ₹22,50,000)",
                "Annual Interest Rate = 8.2% p.a. compounded annually at financial year-end",
                "Non-Deposit Growth Period = Years 16 to 21 (6 years of zero deposit compounding)",
                "At Year 15: Accumulated balance reaches ₹44,80,698.81",
                "At Year 21: Final maturity value grows to ₹71,82,118.80",
                "Total Tax-Free Interest Earned = ₹71,82,118.80 - ₹22,50,000 = ₹49,32,118.80"
            )
        )

        // Standard Disclaimer
        EducationalDisclaimerCard()
    }
}
