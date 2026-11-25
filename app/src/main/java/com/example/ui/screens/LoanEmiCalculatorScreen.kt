package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.calculator.UnifiedEmiEngine
import com.example.model.EmiLoanCategory
import com.example.model.EmiReminderItem
import com.example.model.LoanTermsCalculatorPrefill
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.CurrencyFormatter
import com.example.utils.EmiReminderManager
import com.example.utils.FinancialCalculators
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private data class LoanPreset(
    val title: String,
    val category: EmiLoanCategory,
    val defaultPrincipal: Double,
    val defaultRate: Double,
    val defaultTenureYears: Int,
    val lender: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoanEmiCalculatorScreen(
    onOpenEmiCalendar: () -> Unit = {},
    onConsultAi: (String) -> Unit = {},
    prefill: LoanTermsCalculatorPrefill? = null,
    onClearPrefill: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current

    val loanPresets = remember {
        listOf(
            LoanPreset("Home Loan", EmiLoanCategory.HOME, 4_500_000.0, 8.50, 20, "HDFC Bank"),
            LoanPreset("Car Loan", EmiLoanCategory.CAR, 1_200_000.0, 9.15, 5, "State Bank of India"),
            LoanPreset("Personal Loan", EmiLoanCategory.PERSONAL, 500_000.0, 11.50, 3, "ICICI Bank"),
            LoanPreset("Education Loan", EmiLoanCategory.EDUCATION, 2_000_000.0, 9.75, 7, "Bank of Baroda"),
            LoanPreset("Two-Wheeler", EmiLoanCategory.TWO_WHEELER, 150_000.0, 12.50, 3, "Bajaj Finance"),
            LoanPreset("Business Loan", EmiLoanCategory.BUSINESS, 2_500_000.0, 12.00, 5, "Kotak Mahindra Bank")
        )
    }

    var selectedPresetIndex by remember { mutableIntStateOf(0) }
    var selectedCategory by remember { mutableStateOf(loanPresets[0].category) }
    var activeModeIndex by remember { mutableIntStateOf(0) } // 0: Standard EMI, 1: Prepay Saver

    // Input States (when prefill is supplied, missing fields are intentionally left blank — never guessed)
    var principalText by remember {
        mutableStateOf(
            if (prefill != null) prefill.principal?.roundToLong()?.toString().orEmpty() else "4500000"
        )
    }
    var interestRateText by remember {
        mutableStateOf(
            if (prefill != null) prefill.annualRatePercent?.let {
                if (it % 1.0 == 0.0) it.toInt().toString() else String.format(java.util.Locale.US, "%.2f", it)
            }.orEmpty() else "8.5"
        )
    }
    var tenureYearsText by remember {
        mutableStateOf(
            if (prefill != null) prefill.tenureMonths?.toString().orEmpty() else "20"
        )
    }
    var isTenureInMonths by remember { mutableStateOf(prefill != null) }
    var processingFeeText by remember {
        mutableStateOf(prefill?.processingFeeAmount?.roundToLong()?.toString().orEmpty())
    }
    var otherUpfrontChargesText by remember {
        mutableStateOf(prefill?.otherUpfrontCharges?.roundToLong()?.toString().orEmpty())
    }
    var isFromDocumentPrefill by remember { mutableStateOf(prefill != null) }
    var isOldTaxRegimeSelected by remember { mutableStateOf(false) }

    LaunchedEffect(prefill) {
        if (prefill != null) {
            isFromDocumentPrefill = true
            isTenureInMonths = true
            principalText = prefill.principal?.roundToLong()?.toString().orEmpty()
            interestRateText = prefill.annualRatePercent?.let {
                if (it % 1.0 == 0.0) it.toInt().toString() else String.format(java.util.Locale.US, "%.2f", it)
            }.orEmpty()
            tenureYearsText = prefill.tenureMonths?.toString().orEmpty()
            processingFeeText = prefill.processingFeeAmount?.roundToLong()?.toString().orEmpty()
            otherUpfrontChargesText = prefill.otherUpfrontCharges?.roundToLong()?.toString().orEmpty()
        }
    }

    // Recurring Reminder Inline States
    var reminderLoanTitle by remember { mutableStateOf("Home Loan EMI") }
    var reminderLenderName by remember { mutableStateOf(prefill?.lenderName ?: "HDFC Bank") }
    var reminderDueDay by remember { mutableIntStateOf(5) }
    var reminderIsAutoDebit by remember { mutableStateOf(true) }
    var reminderAdvanceDays by remember { mutableIntStateOf(2) }
    var reminderNotificationEnabled by remember { mutableStateOf(true) }
    var reminderSavedConfirmation by remember { mutableStateOf<String?>(null) }
    var savedRemindersCount by remember {
        mutableIntStateOf(EmiReminderManager.getAllReminders(context).size)
    }

    // Track missing required fields when prefilled from a document (never guess!)
    val missingPrefillFields = remember(isFromDocumentPrefill, principalText, interestRateText, tenureYearsText) {
        if (!isFromDocumentPrefill) {
            emptyList()
        } else {
            buildList {
                if ((principalText.toDoubleOrNull() ?: 0.0) <= 0.0) add("Loan Amount")
                if ((interestRateText.toDoubleOrNull() ?: -1.0) < 0.0 || interestRateText.isBlank()) add("Interest Rate")
                if ((tenureYearsText.toIntOrNull() ?: 0) <= 0) add("Tenure")
            }
        }
    }
    val hasCompleteInputs = missingPrefillFields.isEmpty()

    // Parsed input values with fallback limits
    val principal = if (isFromDocumentPrefill) {
        (principalText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100_000_000.0)
    } else {
        (principalText.toDoubleOrNull() ?: 4_500_000.0).coerceIn(10_000.0, 100_000_000.0)
    }
    val interestRate = if (isFromDocumentPrefill) {
        (interestRateText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 48.0)
    } else {
        (interestRateText.toDoubleOrNull() ?: 8.5).coerceIn(1.0, 35.0)
    }
    val tenureTotalMonths = if (isTenureInMonths) {
        (tenureYearsText.toIntOrNull() ?: if (isFromDocumentPrefill) 0 else 240).coerceIn(1, 480)
    } else {
        val yrs = (tenureYearsText.toIntOrNull() ?: if (isFromDocumentPrefill) 0 else 20).coerceIn(1, 40)
        yrs * 12
    }
    val tenureYears = max(1, (tenureTotalMonths / 12.0).roundToInt())

    val processingFeeAmount = (processingFeeText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val otherUpfrontCharges = (otherUpfrontChargesText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val totalUpfrontFees = processingFeeAmount + otherUpfrontCharges

    // Accurate calculation reusing existing UnifiedEmiEngine (exact months) and FinancialCalculators (years)
    val emiResult = remember(principal, interestRate, tenureTotalMonths, tenureYears, isTenureInMonths, hasCompleteInputs) {
        if (!hasCompleteInputs || principal <= 0.0) {
            com.example.model.EmiResult(0.0, 0.0, 0.0, 0.5f, 0.5f)
        } else if (isTenureInMonths) {
            val unified = UnifiedEmiEngine.calculateEmiMonths(
                principal = principal,
                annualRatePercent = interestRate,
                months = tenureTotalMonths
            )
            val pRatio = if (unified.totalPayment > 0.0) (principal / unified.totalPayment).toFloat() else 0.5f
            val iRatio = if (unified.totalPayment > 0.0) (unified.totalInterest / unified.totalPayment).toFloat() else 0.5f
            com.example.model.EmiResult(
                monthlyEmi = unified.monthlyEmi,
                totalInterest = unified.totalInterest,
                totalPayment = unified.totalPayment,
                principalRatio = pRatio,
                interestRatio = iRatio
            )
        } else {
            FinancialCalculators.calculateHomeLoanEmi(
                principal = principal,
                annualRate = interestRate,
                tenureYears = tenureYears
            )
        }
    }
    val totalRealCostWithFees = emiResult.totalPayment + totalUpfrontFees

    // Amortization Schedule
    val amortizationSchedule = remember(principal, interestRate, tenureYears) {
        FinancialCalculators.generateAmortizationSchedule(
            principal = principal,
            annualRate = interestRate,
            tenureYears = tenureYears
        )
    }

    // Prepayment simulation (Prepaying 1 extra EMI per year)
    val prepaymentSavings = remember(principal, interestRate, tenureYears, emiResult.monthlyEmi) {
        FinancialCalculators.calculatePrepayment(
            loanAmount = principal,
            annualRate = interestRate,
            tenureYears = tenureYears,
            extraMonthlyPrepayment = emiResult.monthlyEmi / 12.0
        )
    }

    // Donut Slices
    val principalSliceColor = MaterialTheme.colorScheme.primary
    val interestSliceColor = TextGold
    val chartSlices = remember(principal, emiResult.totalInterest, principalSliceColor, interestSliceColor) {
        listOf(
            ChartSlice("Principal Borrowed", principal, principalSliceColor),
            ChartSlice("Total Interest Payable", emiResult.totalInterest, interestSliceColor)
        )
    }

    // Standard Result Data contract
    val standardData = remember(
        principal,
        interestRate,
        tenureYears,
        tenureTotalMonths,
        emiResult,
        totalUpfrontFees,
        totalRealCostWithFees,
        amortizationSchedule
    ) {
        val interestRatioPercent = if (emiResult.totalPayment > 0) {
            (emiResult.totalInterest / emiResult.totalPayment * 100.0)
        } else 0.0

        val baseBreakdown = buildList {
            add(
                ResultBreakdownItem(
                    label = "Monthly EMI",
                    value = "${CurrencyFormatter.formatInr(emiResult.monthlyEmi)} / mo",
                    color = EmeraldPrimary,
                    isPrimaryHighlight = true
                )
            )
            add(
                ResultBreakdownItem(
                    label = "Principal Loan Amount",
                    value = CurrencyFormatter.formatInr(principal),
                    color = Color(0xFF38BDF8),
                    isPrimaryHighlight = true
                )
            )
            add(
                ResultBreakdownItem(
                    label = "Total Interest Payable",
                    value = CurrencyFormatter.formatInr(emiResult.totalInterest),
                    color = Color(0xFFF43F5E),
                    isPrimaryHighlight = true
                )
            )
            if (totalUpfrontFees > 0.0) {
                add(
                    ResultBreakdownItem(
                        label = "Total Upfront Fees (Processing + Other)",
                        value = CurrencyFormatter.formatInr(totalUpfrontFees),
                        color = AmberAccent,
                        isPrimaryHighlight = true
                    )
                )
            }
            add(
                ResultBreakdownItem(
                    label = if (totalUpfrontFees > 0.0) {
                        "Total Amount Payable (Principal + Interest + Fees)"
                    } else {
                        "Total Amount Payable (Principal + Interest)"
                    },
                    value = CurrencyFormatter.formatInr(totalRealCostWithFees),
                    color = Color(0xFFFBBF24),
                    isPrimaryHighlight = true
                )
            )
            add(
                ResultBreakdownItem(
                    label = "Interest-to-Principal Multiplier",
                    value = "${String.format(java.util.Locale.US, "%.2f", if (principal > 0) emiResult.totalInterest / principal else 0.0)}x of Principal",
                    color = Color(0xFFA78BFA)
                )
            )
        }

        StandardResultData(
            calculatorTitle = "Loan EMI & Amortization Calculator",
            category = "Loans & Credit Management",
            badgeTitle = "LOAN PAYMENT ANALYSIS",
            badgeIcon = Icons.Default.AccountBalance,
            highlightBadgeText = "${String.format(java.util.Locale.US, "%.1f", interestRatioPercent)}% Interest Ratio",
            primaryResultLabel = "Equated Monthly Installment (EMI)",
            primaryResultValue = "${CurrencyFormatter.formatInr(emiResult.monthlyEmi)} / mo",
            primaryResultSubValue = if (totalUpfrontFees > 0.0) {
                "Interest: ${CurrencyFormatter.formatCompactInr(emiResult.totalInterest)} • Fees: ${CurrencyFormatter.formatCompactInr(totalUpfrontFees)} • Total: ${CurrencyFormatter.formatCompactInr(totalRealCostWithFees)}"
            } else {
                "Total Interest: ${CurrencyFormatter.formatCompactInr(emiResult.totalInterest)} | Total Repayment: ${CurrencyFormatter.formatCompactInr(emiResult.totalPayment)}"
            },
            chartSlices = chartSlices,
            chartCenterTitle = CurrencyFormatter.formatCompactInr(emiResult.monthlyEmi),
            chartCenterSubtitle = "EMI / mo",
            breakdownItems = baseBreakdown,
            metricChips = listOf(
                ResultMetricChip("Loan Amount", CurrencyFormatter.formatCompactInr(principal), Icons.Default.Home),
                ResultMetricChip("Interest Rate", "${String.format(java.util.Locale.US, "%.2f", interestRate)}% p.a.", Icons.Default.TrendingUp),
                ResultMetricChip("Tenure", "$tenureYears Yrs ($tenureTotalMonths Mos)", Icons.Default.Schedule),
                ResultMetricChip("Total Interest", CurrencyFormatter.formatCompactInr(emiResult.totalInterest), Icons.Default.AccountBalance)
            ),
            goalStatement = "Repay loan of ${CurrencyFormatter.formatInr(principal)} at ${String.format(java.util.Locale.US, "%.2f", interestRate)}% p.a. with an EMI of ${CurrencyFormatter.formatInr(emiResult.monthlyEmi)}/mo.",
            planSummaryText = "Loan Amount: ${CurrencyFormatter.formatInr(principal)}, Interest Rate: ${interestRate}%, Tenure: $tenureYears Yrs ($tenureTotalMonths Mos). Monthly EMI: ${CurrencyFormatter.formatInr(emiResult.monthlyEmi)}, Total Interest: ${CurrencyFormatter.formatInr(emiResult.totalInterest)}, Total Repayment: ${CurrencyFormatter.formatInr(emiResult.totalPayment)}.",
            additionalNotes = listOf(
                "Home Loan Tax Benefits: Under Old Regime, claim deduction up to ₹2,00,000 for interest (Sec 24b) and up to ₹1,50,000 for principal (Sec 80C).",
                "Prepayment Impact: Paying 1 extra EMI every year can save up to ${CurrencyFormatter.formatCompactInr(prepaymentSavings.totalInterestSaved)} in interest and reduce tenure by ${prepaymentSavings.monthsSaved / 12} years!",
                "No Prepayment Penalty: As per RBI guidelines, individual borrowers with floating-rate loans incur zero foreclosure or prepayment penalties."
            ),
            progressionHeaders = listOf("Year", "Principal Paid", "Interest Paid", "Outstanding Balance"),
            progressionRows = amortizationSchedule.filter { it.year == 1 || it.year % 5 == 0 || it.year == tenureYears }.map {
                listOf(
                    "${it.year} Yr",
                    CurrencyFormatter.formatCompactInr(it.principalPaidYear),
                    CurrencyFormatter.formatCompactInr(it.interestPaidYear),
                    CurrencyFormatter.formatCompactInr(it.remainingBalance)
                )
            },
            customChart = {
                LoanAmortizationVisualization(
                    points = amortizationSchedule,
                    initialPrincipal = principal,
                    title = "Loan Amortization & Debt Reduction Schedule",
                    subtitle = "Interactive payoff curve showing yearly principal vs. interest components"
                )
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_loan_emi_calculator"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Header & Title Banner
        item {
            val colorScheme = MaterialTheme.colorScheme
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountBalance,
                                contentDescription = null,
                                tint = colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Loan EMI Calculator",
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onBackground
                            )
                            Text(
                                text = "Equated monthly payments, interest load & dashboard reminders",
                                fontSize = 11.sp,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Dashboard Sync indicator chip
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colorScheme.secondaryContainer,
                        border = androidx.compose.foundation.BorderStroke(1.dp, colorScheme.outlineVariant),
                        modifier = Modifier.clickable { onOpenEmiCalendar() }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "$savedRemindersCount Tracked",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }

        // 1B. Prefill Banner when opened from "Explain My Loan / Card Terms"
        if (isFromDocumentPrefill) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isDark) Color(0x2210B981) else Color(0xFFECFDF5),
                    border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("loan_emi_prefill_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.FindInPage,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "Numbers pre-filled from your loan document",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = if (missingPrefillFields.isNotEmpty()) {
                                    "Missing from document: ${missingPrefillFields.joinToString(", ")}. Please enter those fields below to see your real cost."
                                } else {
                                    "Verify the extracted loan amount, rate, tenure, and upfront fees below to see your real cost."
                                },
                                fontSize = 12.sp,
                                color = TextSecondary,
                                lineHeight = 17.sp
                            )
                        }
                        IconButton(
                            onClick = {
                                isFromDocumentPrefill = false
                                onClearPrefill()
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss document prefill banner",
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Mode Selector: Standard EMI vs Prepay Saver
        item {
            val colorScheme = MaterialTheme.colorScheme
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colorScheme.surface)
                    .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Standard EMI", "Prepay Saver").forEachIndexed { index, title ->
                    val isSelected = activeModeIndex == index
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) colorScheme.primary else Color.Transparent)
                            .clickable { activeModeIndex = index }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = title,
                            color = if (isSelected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 12.5.sp
                        )
                    }
                }
            }
        }

        // 2. Quick Loan Type Presets Row
        item {
            val colorScheme = MaterialTheme.colorScheme
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "SELECT LOAN TYPE PRESET",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurfaceVariant,
                    letterSpacing = 0.8.sp
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    loanPresets.forEachIndexed { index, preset ->
                        val isSelected = index == selectedPresetIndex
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedPresetIndex = index
                                selectedCategory = preset.category
                                principalText = preset.defaultPrincipal.toLong().toString()
                                interestRateText = preset.defaultRate.toString()
                                tenureYearsText = preset.defaultTenureYears.toString()
                                isTenureInMonths = false
                                reminderLoanTitle = "${preset.title} EMI"
                                reminderLenderName = preset.lender
                            },
                            label = {
                                Text(
                                    text = preset.title,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = preset.category.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = if (isSelected) colorScheme.primary else colorScheme.onSurfaceVariant
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colorScheme.primaryContainer,
                                selectedLabelColor = colorScheme.onPrimaryContainer,
                                containerColor = colorScheme.surface,
                                labelColor = colorScheme.onSurfaceVariant
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = colorScheme.outlineVariant,
                                selectedBorderColor = colorScheme.primary
                            ),
                            modifier = Modifier.testTag("preset_loan_${preset.category.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // 3. Calculator Inputs Card
        item {
            val colorScheme = MaterialTheme.colorScheme
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("loan_emi_inputs_card"),
                cornerRadius = 16.dp,
                backgroundColor = colorScheme.surface,
                borderBrush = Brush.linearGradient(
                    listOf(colorScheme.primary.copy(alpha = 0.45f), colorScheme.outlineVariant)
                )
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Loan Parameters",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface
                    )

                    // Input 1: Principal Amount
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Loan Principal Amount",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = CurrencyFormatter.formatInr(principal),
                                style = FinancialFigureStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                color = colorScheme.primary
                            )
                        }

                        OutlinedTextField(
                            value = principalText,
                            onValueChange = { principalText = it.filter { char -> char.isDigit() } },
                            prefix = { Text("₹ ", fontWeight = FontWeight.Bold, color = colorScheme.primary) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_loan_principal"),
                            shape = RoundedCornerShape(12.dp)
                        )

                        Slider(
                            value = principal.toFloat().coerceIn(50_000f, 20_000_000f),
                            onValueChange = { principalText = it.toLong().toString() },
                            valueRange = 50_000f..20_000_000f,
                            steps = 39,
                            colors = SliderDefaults.colors(
                                thumbColor = colorScheme.primary,
                                activeTrackColor = colorScheme.primary,
                                inactiveTrackColor = colorScheme.outlineVariant
                            ),
                            modifier = Modifier.testTag("slider_loan_principal")
                        )

                        // Quick Principal chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "₹5 Lakh" to 500_000.0,
                                "₹15 Lakh" to 1_500_000.0,
                                "₹30 Lakh" to 3_000_000.0,
                                "₹50 Lakh" to 5_000_000.0,
                                "₹75 Lakh" to 7_500_000.0,
                                "₹1 Crore" to 10_000_000.0
                            ).forEach { (label, amt) ->
                                AssistChip(
                                    onClick = { principalText = amt.toLong().toString() },
                                    label = { Text(label, fontSize = 11.sp) },
                                    modifier = Modifier.height(28.dp)
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = Color(0x1AFFFFFF))

                    // Input 2: Interest Rate
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Interest Rate (p.a.)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextSecondary
                            )
                            Text(
                                text = "${String.format(java.util.Locale.US, "%.2f", interestRate)}%",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFBBF24)
                            )
                        }

                        OutlinedTextField(
                            value = interestRateText,
                            onValueChange = { interestRateText = it },
                            suffix = { Text("%", fontWeight = FontWeight.Bold, color = Color(0xFFFBBF24)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_loan_rate"),
                            shape = RoundedCornerShape(12.dp)
                        )

                        Slider(
                            value = interestRate.toFloat().coerceIn(5.0f, 24.0f),
                            onValueChange = {
                                interestRateText = String.format(java.util.Locale.US, "%.2f", it)
                            },
                            valueRange = 5.0f..24.0f,
                            steps = 38,
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFFFBBF24),
                                activeTrackColor = Color(0xFFFBBF24),
                                inactiveTrackColor = Color(0x33FBBF24)
                            ),
                            modifier = Modifier.testTag("slider_loan_rate")
                        )

                        // Quick benchmark rate chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "8.40% (Home)" to "8.40",
                                "8.75% (Prime)" to "8.75",
                                "9.15% (Auto)" to "9.15",
                                "10.50% (Edu)" to "10.50",
                                "11.50% (Personal)" to "11.50",
                                "14.00% (NBFC)" to "14.00"
                            ).forEach { (label, rateStr) ->
                                AssistChip(
                                    onClick = { interestRateText = rateStr },
                                    label = { Text(label, fontSize = 11.sp) },
                                    modifier = Modifier.height(28.dp)
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = Color(0x1AFFFFFF))

                    // Input 3: Loan Tenure (Years / Months Toggle)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Loan Tenure",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextSecondary
                            )

                            // Toggle Years / Months
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isDark) Color(0x221E293B) else Color(0xFFF1F5F9),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x33FFFFFF))
                            ) {
                                Row {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (!isTenureInMonths) EmeraldPrimary else Color.Transparent)
                                            .clickable {
                                                if (isTenureInMonths) {
                                                    val mos = tenureYearsText.toIntOrNull() ?: 240
                                                    tenureYearsText = max(1, (mos / 12.0).roundToInt()).toString()
                                                    isTenureInMonths = false
                                                }
                                            }
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "Years",
                                            fontSize = 11.sp,
                                            fontWeight = if (!isTenureInMonths) FontWeight.Bold else FontWeight.Normal,
                                            color = if (!isTenureInMonths) Color.Black else TextSecondary
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isTenureInMonths) EmeraldPrimary else Color.Transparent)
                                            .clickable {
                                                if (!isTenureInMonths) {
                                                    val yrs = tenureYearsText.toIntOrNull() ?: 20
                                                    tenureYearsText = (yrs * 12).toString()
                                                    isTenureInMonths = true
                                                }
                                            }
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "Months",
                                            fontSize = 11.sp,
                                            fontWeight = if (isTenureInMonths) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isTenureInMonths) Color.Black else TextSecondary
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = tenureYearsText,
                            onValueChange = { tenureYearsText = it.filter { char -> char.isDigit() } },
                            suffix = {
                                Text(
                                    if (isTenureInMonths) "Months" else "Years",
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldPrimary
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_loan_tenure"),
                            shape = RoundedCornerShape(12.dp)
                        )

                        if (!isTenureInMonths) {
                            Slider(
                                value = tenureYears.toFloat().coerceIn(1f, 35f),
                                onValueChange = { tenureYearsText = it.roundToInt().toString() },
                                valueRange = 1f..35f,
                                steps = 33,
                                colors = SliderDefaults.colors(
                                    thumbColor = colorScheme.primary,
                                    activeTrackColor = colorScheme.primary,
                                    inactiveTrackColor = colorScheme.primary.copy(alpha = 0.22f)
                                ),
                                modifier = Modifier.testTag("slider_loan_tenure")
                            )

                            // Quick Tenure Years chips
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(1, 3, 5, 7, 10, 15, 20, 25, 30).forEach { yrs ->
                                    AssistChip(
                                        onClick = { tenureYearsText = yrs.toString() },
                                        label = { Text("$yrs Yrs", fontSize = 11.sp) },
                                        modifier = Modifier.height(28.dp)
                                    )
                                }
                            }
                        } else {
                            val monthsVal = tenureYearsText.toFloatOrNull() ?: 240f
                            Slider(
                                value = monthsVal.coerceIn(6f, 360f),
                                onValueChange = { tenureYearsText = it.roundToInt().toString() },
                                valueRange = 6f..360f,
                                steps = 58,
                                colors = SliderDefaults.colors(
                                    thumbColor = colorScheme.primary,
                                    activeTrackColor = colorScheme.primary,
                                    inactiveTrackColor = colorScheme.primary.copy(alpha = 0.22f)
                                )
                            )
                        }
                    }

                    // Input 4: Optional Upfront Fees (Processing Fee & Other Charges — shown when prefilled or entered)
                    if (isFromDocumentPrefill || totalUpfrontFees > 0.0) {
                        HorizontalDivider(color = colorScheme.outlineVariant)

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Upfront Fees & Charges (Optional)",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextSecondary
                                )
                                Text(
                                    text = CurrencyFormatter.formatInr(totalUpfrontFees),
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AmberAccent
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = processingFeeText,
                                    onValueChange = { processingFeeText = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Processing Fee", fontSize = 12.sp) },
                                    prefix = { Text("₹ ", fontWeight = FontWeight.Bold, color = AmberAccent) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("input_loan_processing_fee"),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                OutlinedTextField(
                                    value = otherUpfrontChargesText,
                                    onValueChange = { otherUpfrontChargesText = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Other Upfront", fontSize = 12.sp) },
                                    prefix = { Text("₹ ", fontWeight = FontWeight.Bold, color = AmberAccent) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("input_loan_other_upfront_charges"),
                                    shape = RoundedCornerShape(12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Standardized Fintech Results Card (or prompt if prefilled fields are missing)
        item {
            if (!hasCompleteInputs) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isDark) Color(0x26F59E0B) else Color(0xFFFFFBEB),
                    border = androidx.compose.foundation.BorderStroke(1.dp, AmberAccent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("loan_emi_missing_inputs_prompt")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.EditNote,
                            contentDescription = null,
                            tint = AmberAccent,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "Please fill in ${missingPrefillFields.joinToString(", ")} above to calculate your EMI, total interest, fees, and total amount payable.",
                            fontSize = 13.5.sp,
                            color = TextPrimary,
                            lineHeight = 20.sp
                        )
                    }
                }
            } else {
                StandardCalculatorResultCard(
                    data = standardData,
                    modifier = Modifier.testTag("standard_result_loan_emi")
                )
            }
        }

        // 4B. Home Loan Tax Benefits (Section 24b & 80C) - Only for Home chip
        if (selectedCategory == EmiLoanCategory.HOME) {
            item {
                val firstYear = amortizationSchedule.firstOrNull()
                val firstYearInterest = firstYear?.interestPaidYear ?: (emiResult.totalInterest / tenureYears)
                val firstYearPrincipal = firstYear?.principalPaidYear ?: (principal / tenureYears)
                val taxDeductionInterest = minOf(200_000.0, firstYearInterest)
                val taxDeductionPrincipal = minOf(150_000.0, firstYearPrincipal)
                val totalTaxDeduction = taxDeductionInterest + taxDeductionPrincipal
                val estimatedTaxSavings30 = totalTaxDeduction * 0.312

                val taxCardScheme = MaterialTheme.colorScheme
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_loan_tax_benefits_card"),
                    cornerRadius = 16.dp,
                    backgroundColor = taxCardScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, taxCardScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = null,
                                    tint = taxCardScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Home Loan Tax Benefits",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = taxCardScheme.onSurface
                                )
                            }
                        }

                        // Tax Regime Toggle Chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(taxCardScheme.surfaceVariant)
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (!isOldTaxRegimeSelected) taxCardScheme.primary else Color.Transparent)
                                    .clickable { isOldTaxRegimeSelected = false }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "New Regime (Default)",
                                    fontSize = 11.sp,
                                    fontWeight = if (!isOldTaxRegimeSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (!isOldTaxRegimeSelected) taxCardScheme.onPrimary else TextSecondary
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isOldTaxRegimeSelected) taxCardScheme.primary else Color.Transparent)
                                    .clickable { isOldTaxRegimeSelected = true }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Old Regime (Deductions)",
                                    fontSize = 11.sp,
                                    fontWeight = if (isOldTaxRegimeSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isOldTaxRegimeSelected) taxCardScheme.onPrimary else TextSecondary
                                )
                            }
                        }

                        if (isOldTaxRegimeSelected) {
                            // Old Regime: Section 24(b) (self-occupied up to 2L) and Section 80C
                            Text(
                                text = "Section 24(b) and 80C tax benefits apply strictly under the Old Tax Regime. Section 24(b) interest deduction is restricted to self-occupied property up to ₹2,00,000 per financial year.",
                                fontSize = 11.sp,
                                color = TextSecondary,
                                lineHeight = 15.sp
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isDark) EmeraldSecondaryLight.copy(alpha = 0.16f) else Color(0xFFE7F7EF))
                                        .padding(10.dp)
                                ) {
                                    Column {
                                        Text("Sec 24(b) Self-Occupied", color = TextGreen, fontSize = 10.sp)
                                        Text("Max ₹2,00,000", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, style = FinancialFigureStyle)
                                        Text("Eligible: ${CurrencyFormatter.formatCompactInr(taxDeductionInterest)}", color = TextGreen, fontSize = 10.sp)
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(taxCardScheme.primaryContainer.copy(alpha = if (isDark) 0.35f else 0.7f))
                                        .padding(10.dp)
                                ) {
                                    Column {
                                        Text("Sec 80C Principal", color = taxCardScheme.primary, fontSize = 10.sp)
                                        Text("Max ₹1,50,000", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, style = FinancialFigureStyle)
                                        Text("Eligible: ${CurrencyFormatter.formatCompactInr(taxDeductionPrincipal)}", color = taxCardScheme.primary, fontSize = 10.sp)
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isDark) EmeraldSecondaryLight.copy(alpha = 0.18f) else Color(0xFFE7F7EF),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Estimated Tax Saved (@ 30% slab + 4% cess)", color = TextPrimary, fontSize = 11.sp, modifier = Modifier.weight(1f))
                                    Text(
                                        text = CurrencyFormatter.formatInr(estimatedTaxSavings30) + "/yr",
                                        color = TextGreen,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        style = FinancialFigureStyle
                                    )
                                }
                            }
                        } else {
                            // New Regime Active Message
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isDark) AmberAccent.copy(alpha = 0.14f) else Color(0xFFFFFBEB),
                                border = androidx.compose.foundation.BorderStroke(1.dp, AmberAccent.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "Section 24(b) and 80C Deductions Not Allowed Under New Regime",
                                        color = TextGold,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Under Section 115BAC (New Tax Regime), deductions under Section 24(b) for self-occupied property (up to ₹2L) and Section 80C principal repayments are disallowed. Switch to 'Old Regime' above to calculate your deductions under the old regime.",
                                        color = TextSecondary,
                                        fontSize = 10.5.sp,
                                        lineHeight = 15.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. CORE FEATURE: SAVE AS RECURRING DASHBOARD EMI REMINDER CARD
        item {
            val colorScheme = MaterialTheme.colorScheme
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card_save_emi_reminder_section"),
                cornerRadius = 18.dp,
                backgroundColor = colorScheme.surface,
                borderBrush = Brush.linearGradient(
                    listOf(colorScheme.primary.copy(alpha = 0.55f), colorScheme.outlineVariant)
                )
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header with Pulse Badge
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AlarmOn,
                                    contentDescription = null,
                                    tint = colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Save as Recurring Dashboard Reminder",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onSurface
                                )
                                Text(
                                    text = "Keep EMI on track with automated alarms & balance warnings",
                                    fontSize = 11.sp,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "DASHBOARD SYNC",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    // Value Highlight Banner
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Monthly EMI to Schedule",
                                    fontSize = 11.sp,
                                    color = colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${CurrencyFormatter.formatInr(emiResult.monthlyEmi)} / month",
                                    style = FinancialFigureStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.ExtraBold),
                                    color = TextLimeHighlight
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "Due Day: ${reminderDueDay}th",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // Field 1: Loan Title & Lender Bank
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = reminderLoanTitle,
                            onValueChange = { reminderLoanTitle = it },
                            label = { Text("Loan Title", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("input_reminder_loan_title"),
                            shape = RoundedCornerShape(10.dp)
                        )

                        OutlinedTextField(
                            value = reminderLenderName,
                            onValueChange = { reminderLenderName = it },
                            label = { Text("Bank / Lender", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("input_reminder_lender_name"),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }

                    // Field 2: Due Day of Month Slider
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Monthly Payment Due Date",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${reminderDueDay}th of every month",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.primary
                            )
                        }

                        Slider(
                            value = reminderDueDay.toFloat(),
                            onValueChange = { reminderDueDay = it.roundToInt() },
                            valueRange = 1f..31f,
                            steps = 29,
                            colors = SliderDefaults.colors(
                                thumbColor = colorScheme.primary,
                                activeTrackColor = colorScheme.primary,
                                inactiveTrackColor = colorScheme.outlineVariant
                            ),
                            modifier = Modifier.testTag("slider_reminder_due_day")
                        )
                    }

                    // Field 3: Auto Debit & Advance Notice Days
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Auto-Debit / NACH e-Mandate",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = "Alerts to keep sufficient balance 2 days prior",
                                fontSize = 10.sp,
                                color = colorScheme.onSurfaceVariant
                            )
                        }

                        Switch(
                            checked = reminderIsAutoDebit,
                            onCheckedChange = { reminderIsAutoDebit = it },
                            modifier = Modifier.testTag("switch_reminder_auto_debit")
                        )
                    }

                    // Advance Notification selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Notify Me In Advance:",
                            fontSize = 12.sp,
                            color = colorScheme.onSurfaceVariant
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(1, 2, 3, 5).forEach { days ->
                                val isSelected = reminderAdvanceDays == days
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (isSelected) colorScheme.primaryContainer else colorScheme.surfaceVariant
                                        )
                                        .border(
                                            1.dp,
                                            if (isSelected) colorScheme.primary else colorScheme.outlineVariant,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable { reminderAdvanceDays = days }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "$days ${if (days == 1) "Day" else "Days"}",
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Save Action Button
                    Button(
                        onClick = {
                            val newReminder = EmiReminderItem(
                                id = "loan_emi_${UUID.randomUUID().toString().take(8)}",
                                loanName = reminderLoanTitle.ifBlank { "${selectedCategory.title} EMI" },
                                lenderBank = reminderLenderName.ifBlank { "Bank Loan" },
                                monthlyEmi = emiResult.monthlyEmi,
                                dueDayOfMonth = reminderDueDay,
                                category = selectedCategory,
                                totalTenureMonths = tenureTotalMonths,
                                paidTenureMonths = 0,
                                isAutoDebit = reminderIsAutoDebit,
                                reminderAdvanceDays = reminderAdvanceDays,
                                reminderTimeHour = 9,
                                reminderTimeMinute = 0,
                                isNotificationEnabled = reminderNotificationEnabled,
                                lastPaidMonthKey = null,
                                accountNumberLast4 = "",
                                notes = "Calculated via NexzyMoney Loan EMI Calculator (${String.format(java.util.Locale.US, "%.1f", interestRate)}% p.a., $tenureYears Yrs)"
                            )

                            EmiReminderManager.saveReminder(context, newReminder)
                            savedRemindersCount = EmiReminderManager.getAllReminders(context).size
                            reminderSavedConfirmation = "Added '${newReminder.loanName}' (${CurrencyFormatter.formatInr(newReminder.monthlyEmi)}/mo) to Dashboard EMI Reminders & scheduled alarms!"
                            Toast.makeText(context, "EMI Reminder Saved to Dashboard!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("btn_save_recurring_emi_reminder"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colorScheme.primary,
                            contentColor = colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Save Reminder to Dashboard",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }

                    // Success Feedback & Calendar Navigation
                    AnimatedVisibility(
                        visible = reminderSavedConfirmation != null,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        reminderSavedConfirmation?.let { msg ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colorScheme.secondaryContainer,
                                border = androidx.compose.foundation.BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = msg,
                                            fontSize = 11.sp,
                                            color = colorScheme.onSecondaryContainer,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = { onOpenEmiCalendar() },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(40.dp),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text("Open Dashboard EMI Calendar 📅", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Prepayment Optimization Insight Card
        item {
            val colorScheme = MaterialTheme.colorScheme
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("loan_prepayment_insight_card"),
                cornerRadius = 16.dp,
                backgroundColor = colorScheme.surface,
                borderBrush = Brush.linearGradient(
                    listOf(colorScheme.primary.copy(alpha = 0.45f), colorScheme.outlineVariant)
                )
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Smart Loan Prepayment Optimization",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface
                        )
                    }

                    Text(
                        text = "Prepaying just 1 extra EMI every year (an additional ${CurrencyFormatter.formatInr(emiResult.monthlyEmi / 12.0)}/mo) cuts this loan by ${prepaymentSavings.monthsSaved / 12} Years and saves ${CurrencyFormatter.formatInr(prepaymentSavings.totalInterestSaved)} in interest!",
                        fontSize = 12.sp,
                        color = colorScheme.onSurfaceVariant,
                        lineHeight = 17.sp
                    )

                    FilledTonalButton(
                        onClick = {
                            val prompt = "I have a loan of ${CurrencyFormatter.formatInr(principal)} at ${interestRate}% for $tenureYears years. My monthly EMI is ${CurrencyFormatter.formatInr(emiResult.monthlyEmi)}. How much interest and tenure can I save if I make partial prepayments every year?"
                            onConsultAi(prompt)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ask Gemini AI: Analyze My Prepayment Strategy", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
