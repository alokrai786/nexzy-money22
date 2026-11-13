package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.calculator.NpsVatsalyaDomainCalculator
import com.example.domain.calculator.NpsVatsalyaInputs
import com.example.domain.calculator.VatsalyaContributionFrequency
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.CurrencyFormatter
import kotlin.math.roundToInt

@Composable
fun NpsVatsalyaCalculatorView(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // State Variables
    var childAgeText by remember { mutableStateOf("3") }
    var initialDepositText by remember { mutableStateOf("10000") }
    var contributionText by remember { mutableStateOf("2500") }
    var frequency by remember { mutableStateOf(VatsalyaContributionFrequency.MONTHLY) }
    var expectedReturn by remember { mutableStateOf(10.0) }
    var isStepUpEnabled by remember { mutableStateOf(true) }
    var stepUpPercent by remember { mutableStateOf(5.0) }

    // Selected Scenario Tab: 0 -> User Assumed, 1 -> Conservative (8%), 2 -> Moderate (10%), 3 -> Optimistic (12%)
    var selectedScenarioTab by remember { mutableStateOf(0) }

    // Validation under PFRDA NPS Vatsalya Guidelines 2025
    val childAgeVal = childAgeText.toIntOrNull()
    val initialDepositVal = initialDepositText.toDoubleOrNull()
    val contributionVal = contributionText.toDoubleOrNull()

    val ageError = when {
        childAgeText.isBlank() -> "Age cannot be empty"
        childAgeVal == null || childAgeVal < 0 || childAgeVal > 17 -> "Child age must be between 0 and 17 years"
        else -> null
    }

    val contribError = when {
        contributionText.isBlank() -> "Contribution cannot be empty"
        contributionVal == null -> "Please enter a valid amount"
        else -> NpsVatsalyaDomainCalculator.validateContribution(contributionVal, frequency)
    }

    val initialDepositError = when {
        initialDepositText.isBlank() -> "Initial deposit cannot be empty"
        initialDepositVal == null || initialDepositVal < NpsVatsalyaDomainCalculator.MIN_INITIAL_DEPOSIT -> "PFRDA minimum initial contribution is ₹250"
        else -> null
    }

    val isValid = ageError == null && contribError == null && initialDepositError == null

    val safeAge = childAgeVal ?: 3
    val safeInitial = initialDepositVal ?: 10000.0
    val safeContrib = contributionVal ?: 2500.0

    val currentInputs = remember(safeAge, safeInitial, safeContrib, frequency, expectedReturn, isStepUpEnabled, stepUpPercent, isValid) {
        NpsVatsalyaInputs(
            childAge = if (isValid) safeAge else 3,
            initialDeposit = if (isValid) safeInitial else 10000.0,
            regularContribution = if (isValid) safeContrib else 2500.0,
            frequency = frequency,
            expectedReturnPercent = expectedReturn,
            isStepUpEnabled = isStepUpEnabled,
            annualStepUpPercent = stepUpPercent
        )
    }

    val result = remember(currentInputs) {
        NpsVatsalyaDomainCalculator.calculate(currentInputs)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("nps_vatsalya_calculator_view"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Regulatory Badge & Overview (PFRDA Guidelines 2025, Effective 23 Feb 2026)
        Surface(
            color = Color(0x1F10B981),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, GlassBorderEmerald),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "PFRDA NPS Vatsalya Scheme (Govt. of India)",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Rules: ${result.rulesVersion} | ${result.statutorySourceDate}",
                        color = SageGreen,
                        fontSize = 11.sp
                    )
                }
            }
        }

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
                    text = "CHILD & CONTRIBUTION DETAILS",
                    color = EmeraldPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )

                // Child Current Age
                OutlinedTextField(
                    value = childAgeText,
                    onValueChange = { childAgeText = it },
                    label = { Text("Child's Current Age (0 - 17 Years)") },
                    trailingIcon = { Text("Years", color = TextSecondary, fontSize = 12.sp, modifier = Modifier.padding(end = 12.dp)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = ageError != null,
                    supportingText = { if (ageError != null) Text(ageError, color = Color(0xFFEF4444)) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = DividerColor,
                        focusedLabelColor = EmeraldPrimary,
                        unfocusedLabelColor = TextSecondary,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vatsalya_child_age_input")
                )

                // Initial Account Opening Deposit (Min ₹250)
                OutlinedTextField(
                    value = initialDepositText,
                    onValueChange = { initialDepositText = it },
                    label = { Text("Initial Contribution (Min ₹250)") },
                    leadingIcon = { Text("₹", color = EmeraldPrimary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 12.dp)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = initialDepositError != null,
                    supportingText = { if (initialDepositError != null) Text(initialDepositError, color = Color(0xFFEF4444)) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = DividerColor,
                        focusedLabelColor = EmeraldPrimary,
                        unfocusedLabelColor = TextSecondary,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vatsalya_initial_deposit_input")
                )

                // Contribution Frequency Selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Contribution Frequency",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (frequency == VatsalyaContributionFrequency.MONTHLY) EmeraldPrimary.copy(alpha = 0.2f) else DarkSurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (frequency == VatsalyaContributionFrequency.MONTHLY) EmeraldPrimary else DividerColor
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { frequency = VatsalyaContributionFrequency.MONTHLY }
                                .testTag("vatsalya_freq_monthly")
                        ) {
                            Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Monthly Contribution",
                                    fontSize = 12.5.sp,
                                    fontWeight = if (frequency == VatsalyaContributionFrequency.MONTHLY) FontWeight.Bold else FontWeight.Normal,
                                    color = if (frequency == VatsalyaContributionFrequency.MONTHLY) EmeraldPrimary else TextPrimary
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (frequency == VatsalyaContributionFrequency.ANNUAL) EmeraldPrimary.copy(alpha = 0.2f) else DarkSurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (frequency == VatsalyaContributionFrequency.ANNUAL) EmeraldPrimary else DividerColor
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { frequency = VatsalyaContributionFrequency.ANNUAL }
                                .testTag("vatsalya_freq_annual")
                        ) {
                            Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Annual Contribution",
                                    fontSize = 12.5.sp,
                                    fontWeight = if (frequency == VatsalyaContributionFrequency.ANNUAL) FontWeight.Bold else FontWeight.Normal,
                                    color = if (frequency == VatsalyaContributionFrequency.ANNUAL) EmeraldPrimary else TextPrimary
                                )
                            }
                        }
                    }
                }

                // Regular Contribution Amount (Min ₹10, Min ₹250/FY)
                OutlinedTextField(
                    value = contributionText,
                    onValueChange = { contributionText = it },
                    label = { Text(if (frequency == VatsalyaContributionFrequency.MONTHLY) "Monthly Contribution (Min ₹10, ₹250/FY)" else "Annual Contribution (Min ₹250/FY)") },
                    leadingIcon = { Text("₹", color = EmeraldPrimary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 12.dp)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = contribError != null,
                    supportingText = { if (contribError != null) Text(contribError, color = Color(0xFFEF4444)) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = DividerColor,
                        focusedLabelColor = EmeraldPrimary,
                        unfocusedLabelColor = TextSecondary,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vatsalya_contribution_input")
                )

                // Annual Return Assumption Slider (Illustrative, non-guaranteed)
                CalculatorSliderField(
                    label = "Expected Annual Return (Illustrative)",
                    valueText = "${expectedReturn.roundToInt()}% p.a.",
                    currentValue = expectedReturn.toFloat(),
                    valueRange = 5f..15f,
                    steps = 20,
                    onValueChange = { expectedReturn = it.toDouble() }
                )

                // Annual Step-up Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Annual Contribution Step-Up",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Increase contribution with salary increments",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = isStepUpEnabled,
                        onCheckedChange = { isStepUpEnabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = EmeraldPrimary,
                            checkedTrackColor = EmeraldPrimary.copy(alpha = 0.3f),
                            uncheckedThumbColor = TextMuted,
                            uncheckedTrackColor = DarkSurfaceElevated
                        ),
                        modifier = Modifier.testTag("vatsalya_step_up_switch")
                    )
                }

                if (isStepUpEnabled) {
                    CalculatorSliderField(
                        label = "Yearly Step-Up Rate",
                        valueText = "${stepUpPercent.roundToInt()}% / Year",
                        currentValue = stepUpPercent.toFloat(),
                        valueRange = 2f..20f,
                        steps = 18,
                        onValueChange = { stepUpPercent = it.toDouble() }
                    )
                }
            }
        }

        // Scenario Tabs: User Assumed vs Conservative (8%) vs Moderate (10%) vs Optimistic (12%)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "ILLUSTRATIVE SCENARIO ANALYSIS",
                color = TextSecondary,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val tabLabels = listOf("Assumed (${expectedReturn.roundToInt()}%)", "Cons (8%)", "Mod (10%)", "Opt (12%)")
                tabLabels.forEachIndexed { index, label ->
                    val isSelected = selectedScenarioTab == index
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) EmeraldPrimary.copy(alpha = 0.25f) else DarkSurfaceElevated,
                        border = BorderStroke(1.dp, if (isSelected) EmeraldPrimary else DividerColor),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedScenarioTab = index }
                            .testTag("vatsalya_tab_$index")
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) EmeraldPrimary else TextPrimary
                            )
                        }
                    }
                }
            }
        }

        // Active Scenario Values
        val activeCorpus = when (selectedScenarioTab) {
            1 -> result.conservativeScenario.totalCorpusAt18
            2 -> result.moderateScenario.totalCorpusAt18
            3 -> result.optimisticScenario.totalCorpusAt18
            else -> result.totalCorpusAt18
        }

        val activeGains = (activeCorpus - result.totalInvested).coerceAtLeast(0.0)

        // Donut Chart slices for Standard Result Card
        val slices = remember(result.totalInvested, activeGains) {
            listOf(
                ChartSlice("Guardian Invested", result.totalInvested, Color(0xFF64748B)),
                ChartSlice("Compound Wealth Growth", activeGains, EmeraldPrimary)
            )
        }

        // Standard Results Card
        val standardData = StandardResultData(
            calculatorTitle = "NPS Vatsalya Planner",
            calculatorCategory = "Child Wealth & Minor Pension",
            badgeTitle = "PROJECTED CORPUS AT AGE 18",
            primaryResultLabel = "Total Wealth at Age 18",
            primaryResultValue = CurrencyFormatter.formatInr(activeCorpus),
            primaryResultSubValue = "Accumulated over ${result.yearsTo18} compounding years",
            donutSlices = slices,
            donutCenterTitle = CurrencyFormatter.formatCompactInr(activeCorpus),
            donutCenterSubtitle = "At 18 Yrs",
            breakdownItems = listOf(
                ResultBreakdownItem("Total Guardian Contribution", CurrencyFormatter.formatInr(result.totalInvested), Color(0xFF64748B)),
                ResultBreakdownItem("Estimated Wealth Gain", CurrencyFormatter.formatInr(activeGains), EmeraldPrimary, isPrimaryHighlight = true),
                ResultBreakdownItem("Initial Opening Deposit", CurrencyFormatter.formatInr(safeInitial), TextSecondary),
                ResultBreakdownItem("Years to Milestone (Age 18)", "${result.yearsTo18} Years", TextSecondary)
            ),
            metricChips = listOf(
                ResultMetricChip("Current Age", "${result.childAge} Yrs", Icons.Default.ChildCare),
                ResultMetricChip("Horizon", "${result.yearsTo18} Yrs", Icons.Default.Schedule),
                ResultMetricChip("Growth", "${if (result.totalInvested > 0) ((activeGains / result.totalInvested) * 100).roundToInt() else 0}%", Icons.Default.TrendingUp),
                ResultMetricChip("Final Contrib", CurrencyFormatter.formatCompactInr(result.finalAnnualContribution) + "/yr", Icons.Default.Payments)
            )
        )

        StandardCalculatorResultCard(
            data = standardData,
            modifier = Modifier.fillMaxWidth()
        )

        // Year-by-Year Growth Chart
        if (result.yearlyGrowthSchedule.isNotEmpty()) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 16.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "YEAR-BY-YEAR ACCUMULATION TRAJECTORY",
                        color = EmeraldPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = "Tap or drag along the curve to view corpus milestones by child's age.",
                        color = TextSecondary,
                        fontSize = 11.5.sp
                    )

                    RechartsAreaLineChart(
                        points = result.yearlyGrowthSchedule,
                        height = 200,
                        primaryColor = EmeraldPrimary,
                        secondaryColor = Color(0xFF64748B)
                    )
                }
            }
        }

        // Age 18 Transition, Exit & Annuity Rules Card (PFRDA Guidelines 2025, Effective 23 Feb 2026)
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 16.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountBalance,
                        contentDescription = null,
                        tint = LimeAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "WHAT HAPPENS WHEN THE CHILD TURNS 18?",
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = result.transitionInfo.continuationNotice,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )

                HorizontalDivider(color = DividerColor, thickness = 1.dp)

                Text(
                    text = "Exit Options at Age 18 (PFRDA Guidelines 2025):",
                    color = EmeraldPrimary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )

                // Corpus Threshold Rule: Below ₹8 Lakh vs ₹8 Lakh & Above
                if (activeCorpus < NpsVatsalyaDomainCalculator.PFRDA_EXIT_THRESHOLD_LUMPSUM_8L) {
                    Surface(
                        color = DarkSurfaceElevated,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "100% Full Lump-Sum Withdrawal Permitted",
                                color = EmeraldPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Text(
                                text = "Because the projected corpus (${CurrencyFormatter.formatInr(activeCorpus)}) is below ₹8.00 Lakh, PFRDA guidelines permit a full 100% lump-sum withdrawal upon exit at age 18 with no mandatory annuity requirement.",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = DarkSurfaceElevated,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "Max Lump Sum (Up to 80%)",
                                    color = EmeraldPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp
                                )
                                Text(
                                    text = CurrencyFormatter.formatInr(activeCorpus * 0.80),
                                    color = TextPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = "Withdrawn in cash at exit.",
                                    color = TextMuted,
                                    fontSize = 10.sp
                                )
                            }
                        }

                        Surface(
                            color = DarkSurfaceElevated,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "Annuity (At least 20%)",
                                    color = Color(0xFF38BDF8),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp
                                )
                                Text(
                                    text = CurrencyFormatter.formatInr(activeCorpus * 0.20),
                                    color = TextPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = "Mandatory annuity purchase.",
                                    color = TextMuted,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }

                // Age 21 Default Rule (Multiple Schemes Framework)
                Surface(
                    color = Color(0x14F59E0B),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color(0x33F59E0B)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Age 21 Multiple Schemes Framework Default",
                            color = Color(0xFFF59E0B),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                        Text(
                            text = result.transitionInfo.age21DefaultNotice,
                            color = TextSecondary,
                            fontSize = 10.5.sp,
                            lineHeight = 15.sp
                        )
                    }
                }

                // Partial Withdrawal Rule (2 before 18 + 2 between 18-21)
                Surface(
                    color = Color(0x0DFFFFFF),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Partial Withdrawal Guidelines (Lock-in & Limits)",
                            color = SageGreen,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                        Text(
                            text = result.transitionInfo.partialWithdrawalRule,
                            color = TextSecondary,
                            fontSize = 10.5.sp,
                            lineHeight = 15.sp
                        )
                    }
                }
            }
        }

        // Mandatory Regulatory Disclaimer
        Surface(
            color = Color(0x0DFFFFFF),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "REGULATORY DISCLAIMER",
                    color = TextMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "NPS Vatsalya is governed by PFRDA NPS Vatsalya Scheme Guidelines 2025 (effective 23 February 2026). Calculations are illustrative non-guaranteed simulations based on user assumptions (8%, 10%, 12%) and do not represent official PFRDA forecasts, guaranteed NAV balances, or guaranteed pension annuity payouts.",
                    color = TextMuted,
                    fontSize = 10.5.sp,
                    lineHeight = 14.5.sp
                )
            }
        }

        // Standard Actions Row: Download PDF, WhatsApp, Share Card, Reminders, Ask Gemini
        val pdfMetrics = listOf(
            Pair("Projected Corpus at Age 18", CurrencyFormatter.formatInr(activeCorpus)),
            Pair("Guardian Total Investment", CurrencyFormatter.formatInr(result.totalInvested)),
            Pair("Estimated Compound Growth", CurrencyFormatter.formatInr(activeGains)),
            Pair("Child Age / Horizon", "${result.childAge} Years / ${result.yearsTo18} Years"),
            Pair("Assumed Return", "${expectedReturn.roundToInt()}% p.a. (Illustrative)"),
            Pair("Exit Rule at 18", if (activeCorpus < NpsVatsalyaDomainCalculator.PFRDA_EXIT_THRESHOLD_LUMPSUM_8L) "Full 100% Lump Sum Permitted (< ₹8L)" else "Up to 80% Lump Sum / At least 20% Annuity (>= ₹8L)")
        )

        val selectedScenarioLabel = when (selectedScenarioTab) {
            1 -> result.conservativeScenario.title
            2 -> result.moderateScenario.title
            3 -> result.optimisticScenario.title
            else -> "Assumed (${expectedReturn.roundToInt()}%)"
        }

        val csvExportLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("text/csv")
        ) { uri ->
            if (uri != null) {
                try {
                    val csvContent = NpsVatsalyaDomainCalculator.buildSummaryCsv(
                        inputs = currentInputs,
                        result = result,
                        selectedScenarioLabel = selectedScenarioLabel,
                        activeCorpus = activeCorpus,
                        activeGains = activeGains
                    )
                    val wroteFile = context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                        outputStream.write(csvContent.toByteArray(Charsets.UTF_8))
                        outputStream.flush()
                        true
                    } ?: false
                    if (wroteFile) {
                        Toast.makeText(context, "Summary CSV exported to device storage", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Unable to open destination file for CSV export", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    Toast.makeText(context, "CSV export failed: ${e.localizedMessage ?: "Unknown error"}", Toast.LENGTH_SHORT).show()
                }
            }
        }

        OutlinedButton(
            onClick = {
                csvExportLauncher.launch("nps_vatsalya_summary_age_${result.childAge}.csv")
            },
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Color(0x1F10B981),
                contentColor = EmeraldPrimary
            ),
            border = BorderStroke(1.dp, GlassBorderEmerald),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("vatsalya_export_csv_btn")
        ) {
            Icon(
                imageVector = Icons.Default.Download,
                contentDescription = "Export Summary CSV",
                tint = LimeAccent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Export Summary CSV",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }

        FinancialResultActionsRow(
            calculatorTitle = "NPS Vatsalya Pension Planner",
            category = "Child Wealth & Retirement",
            goalStatement = "Building a ₹${CurrencyFormatter.formatCompactInr(activeCorpus)} nest-egg for child by age 18 under PFRDA NPS Vatsalya Guidelines 2025.",
            metrics = pdfMetrics,
            planSummaryText = "By contributing ${CurrencyFormatter.formatInr(safeContrib)} ${frequency.name.lowercase()} with ${if (isStepUpEnabled) "${stepUpPercent.roundToInt()}% annual step-up" else "no step-up"} starting at age ${result.childAge}, your child accumulates a projected corpus of ${CurrencyFormatter.formatInr(activeCorpus)} at age 18.",
            primaryResultText = "NPS Vatsalya Corpus: ${CurrencyFormatter.formatInr(activeCorpus)} at Age 18",
            progressionHeaders = listOf("Age", "Invested (₹)", "Corpus Value (₹)", "Returns (₹)"),
            progressionRows = result.yearlyGrowthSchedule.map { pt ->
                listOf(pt.yearLabel, CurrencyFormatter.formatInr(pt.investedAmount), CurrencyFormatter.formatInr(pt.totalValue), CurrencyFormatter.formatInr(pt.returnsEarned))
            },
            additionalNotes = listOf(
                "Fresh KYC and nominee details required upon turning age 18.",
                "Subscriber may continue in NPS Vatsalya up to age 21, shift to All Citizen Model, or exit.",
                "If corpus below ₹8 Lakh: full lump-sum withdrawal permitted upon exit.",
                "If corpus ₹8 Lakh or above: up to 80% lump sum and at least 20% annuity.",
                "If no option is exercised by age 21, account automatically shifts to a higher-equity scheme under Multiple Schemes Framework.",
                "Partial withdrawals: up to 25% of own contributions (excluding returns) after 3 years lock-in for education, illness, or disability exceeding 75% (max 2 before age 18 + 2 between ages 18-21)."
            )
        )
    }
}
