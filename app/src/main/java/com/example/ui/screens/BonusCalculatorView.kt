package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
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
import kotlin.math.roundToInt

@Composable
fun BonusCalculatorView(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val database = remember { AppDatabase.getInstance(context) }
    val planRepository = remember { SavedCalculationPlanRepository(database.savedCalculationPlanDao()) }

    var activeMode by remember { mutableStateOf(BonusCalculatorMode.STATUTORY_INDIA) }

    // -------------------------------------------------------------------------
    // MODE A: STATUTORY BONUS INPUT STATES
    // -------------------------------------------------------------------------
    var accountingYear by remember { mutableStateOf(BonusAccountingYear.FY_2026_27) }
    var wageInputMode by remember { mutableStateOf(BonusWageInputMode.COMPONENT_BREAKDOWN) }
    var basicPayText by remember { mutableStateOf("12000") }
    var daText by remember { mutableStateOf("0") }
    var retainingAllowanceText by remember { mutableStateOf("0") }
    var nonExcludedAllowancesText by remember { mutableStateOf("0") }
    var excludedAllowancesText by remember { mutableStateOf("6000") }
    var terminationBenefitsText by remember { mutableStateOf("0") }
    var remunerationInKindText by remember { mutableStateOf("0") }
    var directMonthlyWageText by remember { mutableStateOf("15000") }

    var showAdvancedSec2y by remember { mutableStateOf(false) }

    var centralMinWageSelection by remember { mutableStateOf(CentralMinWageSelection.USER_ENTERED) }
    var centralMinWageText by remember { mutableStateOf("10000") }

    var workedAllWorkingDays by remember { mutableStateOf(true) }
    var actualDaysWorkedText by remember { mutableStateOf("240") }
    var paidLeaveDaysText by remember { mutableStateOf("0") }
    var paidMaternityDaysText by remember { mutableStateOf("0") }
    var layOffDaysText by remember { mutableStateOf("0") }
    var tempDisablementDaysText by remember { mutableStateOf("0") }
    var unpaidAbsenceDaysText by remember { mutableStateOf("0") }
    var establishmentWorkingDaysText by remember { mutableStateOf("") }
    var activeServiceMonthsText by remember { mutableStateOf("") }
    var hasPartialJoiningOrExitMonth by remember { mutableStateOf(false) }
    var hasNonCalendarPayroll by remember { mutableStateOf(false) }
    var actualEarnedWagesText by remember { mutableStateOf("") }
    var verifiedCappedPayrollText by remember { mutableStateOf("") }

    var selectedRateFloat by remember { mutableFloatStateOf(8.33f) }

    var showEligibilityControls by remember { mutableStateOf(false) }
    var coverageStatus by remember { mutableStateOf(EstablishmentCoverageStatus.COVERED_20_OR_MORE) }
    var exemptionCategory by remember { mutableStateOf(EstablishmentExemptionCategory.NONE) }
    var newEstablishmentStatus by remember { mutableStateOf(NewEstablishmentProfitStatus.ESTABLISHED_OVER_5_YEARS) }
    var workerCategory by remember { mutableStateOf(BonusWorkerCategory.REGULAR_OR_CONTRACT_EMPLOYEE) }
    var disqualificationReason by remember { mutableStateOf(Section29DisqualificationReason.NONE) }
    var showProvisionalTransition by remember { mutableStateOf(false) }

    // -------------------------------------------------------------------------
    // MODE B: COMPANY / PERFORMANCE BONUS INPUT STATES
    // -------------------------------------------------------------------------
    var companyStructure by remember { mutableStateOf(CompanyBonusStructure.PERCENTAGE_ONLY) }
    var compBasicText by remember { mutableStateOf("50000") }
    var compDaText by remember { mutableStateOf("0") }
    var compBonusPercentText by remember { mutableStateOf("12") }
    var compFixedBonusText by remember { mutableStateOf("40000") }
    var compMultiplier by remember { mutableFloatStateOf(1.0f) }
    var compEligibleMonths by remember { mutableIntStateOf(12) }
    var compApplyMultiplierToFixed by remember { mutableStateOf(false) }
    var compFixedCtcText by remember { mutableStateOf("") }

    // -------------------------------------------------------------------------
    // VALIDATION & PARSING
    // -------------------------------------------------------------------------
    val basicPayVal = basicPayText.toBigDecimalOrNull()
    val daVal = daText.ifBlank { "0" }.toBigDecimalOrNull()
    val retainingVal = retainingAllowanceText.ifBlank { "0" }.toBigDecimalOrNull()
    val nonExcludedVal = nonExcludedAllowancesText.ifBlank { "0" }.toBigDecimalOrNull()
    val excludedVal = excludedAllowancesText.ifBlank { "0" }.toBigDecimalOrNull()
    val terminationVal = terminationBenefitsText.ifBlank { "0" }.toBigDecimalOrNull()
    val inKindVal = remunerationInKindText.ifBlank { "0" }.toBigDecimalOrNull()
    val directWageVal = directMonthlyWageText.toBigDecimalOrNull()
    val centralMinWageVal = centralMinWageText.toBigDecimalOrNull()

    val basicPayError = when {
        wageInputMode == BonusWageInputMode.COMPONENT_BREAKDOWN && basicPayText.isBlank() -> "Basic pay is required"
        wageInputMode == BonusWageInputMode.COMPONENT_BREAKDOWN && (basicPayVal == null || basicPayVal < BigDecimal.ZERO) -> "Enter a valid non-negative amount"
        else -> null
    }
    val directWageError = when {
        wageInputMode == BonusWageInputMode.DIRECT_MONTHLY_WAGE && directMonthlyWageText.isBlank() -> "Monthly statutory wage is required"
        wageInputMode == BonusWageInputMode.DIRECT_MONTHLY_WAGE && (directWageVal == null || directWageVal <= BigDecimal.ZERO) -> "Wage must be greater than ₹0"
        else -> null
    }
    val centralMinWageError = when {
        centralMinWageSelection == CentralMinWageSelection.USER_ENTERED && centralMinWageText.isBlank() -> "Enter Central Govt minimum wage or switch to Unknown"
        centralMinWageSelection == CentralMinWageSelection.USER_ENTERED && (centralMinWageVal == null || centralMinWageVal <= BigDecimal.ZERO) -> "Minimum wage must be greater than ₹0"
        else -> null
    }

    val actualDaysVal = actualDaysWorkedText.toIntOrNull()
    val estDaysVal = establishmentWorkingDaysText.toIntOrNull()
    val workingDaysError = when {
        !workedAllWorkingDays && (actualDaysVal == null || actualDaysVal < 0) -> "Enter valid actual days worked"
        !workedAllWorkingDays && establishmentWorkingDaysText.isNotBlank() && (estDaysVal == null || estDaysVal <= 0) -> "Establishment working days must be > 0"
        else -> null
    }

    val statutoryInputs = remember(
        accountingYear, wageInputMode, basicPayVal, daVal, retainingVal, nonExcludedVal,
        excludedVal, terminationVal, inKindVal, directWageVal, centralMinWageSelection,
        centralMinWageVal, workedAllWorkingDays, actualDaysVal, paidLeaveDaysText,
        paidMaternityDaysText, layOffDaysText, tempDisablementDaysText, unpaidAbsenceDaysText,
        estDaysVal, activeServiceMonthsText, hasPartialJoiningOrExitMonth, hasNonCalendarPayroll,
        actualEarnedWagesText, verifiedCappedPayrollText, selectedRateFloat, coverageStatus,
        exemptionCategory, newEstablishmentStatus, workerCategory, disqualificationReason,
        showProvisionalTransition
    ) {
        StatutoryBonusInputs(
            accountingYear = accountingYear,
            wageInputMode = wageInputMode,
            basicPayMonthly = basicPayVal ?: BigDecimal.ZERO,
            dearnessAllowanceMonthly = daVal ?: BigDecimal.ZERO,
            retainingAllowanceMonthly = retainingVal ?: BigDecimal.ZERO,
            nonExcludedAllowancesMonthly = nonExcludedVal ?: BigDecimal.ZERO,
            excludedAllowancesAtoIMonthly = excludedVal ?: BigDecimal.ZERO,
            terminationBenefitsJtoKMonthly = terminationVal ?: BigDecimal.ZERO,
            remunerationInKindMonthly = inKindVal ?: BigDecimal.ZERO,
            directMonthlyStatutoryWage = directWageVal ?: BigDecimal.ZERO,
            centralMinWageSelection = centralMinWageSelection,
            centralMinWageMonthly = centralMinWageVal ?: BigDecimal("7000"),
            workedAllWorkingDays = workedAllWorkingDays,
            actualDaysWorked = if (workedAllWorkingDays) 30 else (actualDaysVal ?: 0),
            paidLeaveDays = paidLeaveDaysText.toIntOrNull() ?: 0,
            paidMaternityLeaveDays = paidMaternityDaysText.toIntOrNull() ?: 0,
            layOffDays = layOffDaysText.toIntOrNull() ?: 0,
            tempDisablementDays = tempDisablementDaysText.toIntOrNull() ?: 0,
            unpaidAbsenceDays = unpaidAbsenceDaysText.toIntOrNull() ?: 0,
            establishmentTotalWorkingDays = estDaysVal,
            activeServiceMonths = activeServiceMonthsText.toIntOrNull(),
            hasPartialJoiningOrExitMonth = hasPartialJoiningOrExitMonth,
            hasNonCalendarPayrollPeriod = hasNonCalendarPayroll,
            actualAnnualStatutoryWagesEarned = actualEarnedWagesText.toBigDecimalOrNull(),
            verifiedPayrollSec26_2CappedWages = verifiedCappedPayrollText.toBigDecimalOrNull(),
            selectedBonusRatePercent = BigDecimal.valueOf(selectedRateFloat.toDouble()),
            coverageStatus = coverageStatus,
            exemptionCategory = exemptionCategory,
            newEstablishmentStatus = newEstablishmentStatus,
            workerCategory = workerCategory,
            disqualificationReason = disqualificationReason,
            showProvisionalTransitionIllustration = showProvisionalTransition
        )
    }

    val statutoryResult = remember(statutoryInputs) {
        BonusDomainCalculator.calculateStatutoryBonus(statutoryInputs)
    }

    val compBasicVal = compBasicText.toBigDecimalOrNull()
    val compDaVal = compDaText.ifBlank { "0" }.toBigDecimalOrNull()
    val compBonusPctVal = compBonusPercentText.ifBlank { "0" }.toBigDecimalOrNull()
    val compFixedVal = compFixedBonusText.ifBlank { "0" }.toBigDecimalOrNull()
    val compFixedCtcVal = compFixedCtcText.toBigDecimalOrNull()

    val companyInputs = remember(
        companyStructure, compBasicVal, compDaVal, compBonusPctVal,
        compFixedVal, compMultiplier, compEligibleMonths, compApplyMultiplierToFixed,
        compFixedCtcVal
    ) {
        CompanyBonusInputs(
            structure = companyStructure,
            monthlyBasic = compBasicVal ?: BigDecimal.ZERO,
            monthlyDa = compDaVal ?: BigDecimal.ZERO,
            bonusPercent = compBonusPctVal ?: BigDecimal.ZERO,
            annualFixedBonus = compFixedVal ?: BigDecimal.ZERO,
            performanceMultiplier = BigDecimal.valueOf(compMultiplier.toDouble()),
            eligibleMonths = compEligibleMonths,
            applyMultiplierToFixedBonus = compApplyMultiplierToFixed,
            optionalAnnualFixedCtcExclBonus = compFixedCtcVal
        )
    }

    val companyResult = remember(companyInputs) {
        BonusDomainCalculator.calculateCompanyBonus(companyInputs)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("bonus_calculator_view"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Mode Selector (Mode A vs Mode B)
        val bonusTabScheme = MaterialTheme.colorScheme
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(bonusTabScheme.surfaceVariant)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                BonusCalculatorMode.STATUTORY_INDIA to "Statutory Bonus (India)",
                BonusCalculatorMode.COMPANY_PERFORMANCE to "Company / Performance"
            ).forEach { (mode, title) ->
                val isSelected = activeMode == mode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) bonusTabScheme.primary else Color.Transparent)
                        .clickable { activeMode = mode }
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                        .testTag("bonus_mode_${mode.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        color = if (isSelected) bonusTabScheme.onPrimary else TextSecondary,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 12.5.sp
                    )
                }
            }
        }

        if (activeMode == BonusCalculatorMode.STATUTORY_INDIA) {
            // Regulatory Source Banner
            Surface(
                color = Color(0x1F10B981),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, GlassBorderEmerald),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = "Regulatory citation",
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = accountingYear.regimeSummary,
                            color = TextPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${accountingYear.sourceCitation} • ${accountingYear.effectiveDateNote}",
                            color = SageGreen,
                            fontSize = 10.5.sp,
                            lineHeight = 14.sp
                        )
                    }
                }
            }

            // Inputs Glass Card
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. Accounting / Financial Year
                    Text(
                        text = "ACCOUNTING / FINANCIAL YEAR",
                        color = EmeraldPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BonusAccountingYear.entries.forEach { fy ->
                            FilterChip(
                                selected = accountingYear == fy,
                                onClick = { accountingYear = fy },
                                label = { Text(fy.displayLabel, fontSize = 11.5.sp) },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("bonus_fy_${fy.name.lowercase()}")
                            )
                        }
                    }

                    if (accountingYear == BonusAccountingYear.FY_2025_26_TRANSITION) {
                        Surface(
                            color = Color(0x1AF59E0B),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0x4DF59E0B)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "FY 2025–26 Transition Limitation",
                                    color = Color(0xFFFBBF24),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Payment of Bonus Act, 1965 governed 1 Apr–20 Nov 2025; Code on Wages, 2019 & S.O. 4710(E)/4711(E) govern from 21 Nov 2025. Wage definition (Sec. 2(21) vs Sec. 2(y) 50% rule) and minimum wage benchmark differ mid-year.",
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Show non-binding Code on Wages illustration",
                                        color = TextPrimary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = showProvisionalTransition,
                                        onCheckedChange = { showProvisionalTransition = it },
                                        modifier = Modifier.testTag("bonus_transition_provisional_switch")
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = DividerColor)

                    // 2. Wage Input Mode
                    Text(
                        text = "MONTHLY STATUTORY WAGES (SEC. 2(y))",
                        color = EmeraldPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = wageInputMode == BonusWageInputMode.COMPONENT_BREAKDOWN,
                            onClick = { wageInputMode = BonusWageInputMode.COMPONENT_BREAKDOWN },
                            label = { Text("Pay Components (Sec. 2(y))", fontSize = 11.5.sp) },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("bonus_wage_mode_components")
                        )
                        FilterChip(
                            selected = wageInputMode == BonusWageInputMode.DIRECT_MONTHLY_WAGE,
                            onClick = { wageInputMode = BonusWageInputMode.DIRECT_MONTHLY_WAGE },
                            label = { Text("Direct Statutory Wage", fontSize = 11.5.sp) },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("bonus_wage_mode_direct")
                        )
                    }

                    if (wageInputMode == BonusWageInputMode.COMPONENT_BREAKDOWN) {
                        DecimalMoneyField(
                            value = basicPayText,
                            onValueChange = { basicPayText = it },
                            label = "Monthly Basic Pay",
                            error = basicPayError,
                            parsedValue = basicPayVal ?: BigDecimal.ZERO,
                            testTag = "bonus_basic_input"
                        )
                        DecimalMoneyField(
                            value = daText,
                            onValueChange = { daText = it },
                            label = "Monthly Dearness Allowance (DA)",
                            error = null,
                            parsedValue = daVal ?: BigDecimal.ZERO,
                            testTag = "bonus_da_input"
                        )
                        DecimalMoneyField(
                            value = excludedAllowancesText,
                            onValueChange = { excludedAllowancesText = it },
                            label = "Excluded Allowances (a)–(i): HRA, Conveyance, Employer PF, Commission",
                            error = null,
                            parsedValue = excludedVal ?: BigDecimal.ZERO,
                            testTag = "bonus_excluded_allowances_input"
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showAdvancedSec2y = !showAdvancedSec2y }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Retaining Allowance, Remuneration in Kind & Sec. 2(y) Extras",
                                color = LimeAccent,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (showAdvancedSec2y) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = if (showAdvancedSec2y) "Collapse extras" else "Expand extras",
                                tint = LimeAccent
                            )
                        }

                        AnimatedVisibility(visible = showAdvancedSec2y) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                DecimalMoneyField(
                                    value = retainingAllowanceText,
                                    onValueChange = { retainingAllowanceText = it },
                                    label = "Retaining Allowance (Monthly)",
                                    error = null,
                                    parsedValue = retainingVal ?: BigDecimal.ZERO,
                                    testTag = "bonus_retaining_input"
                                )
                                DecimalMoneyField(
                                    value = nonExcludedAllowancesText,
                                    onValueChange = { nonExcludedAllowancesText = it },
                                    label = "Other Non-Excluded Allowances (Monthly)",
                                    error = null,
                                    parsedValue = nonExcludedVal ?: BigDecimal.ZERO,
                                    testTag = "bonus_non_excluded_input"
                                )
                                DecimalMoneyField(
                                    value = terminationBenefitsText,
                                    onValueChange = { terminationBenefitsText = it },
                                    label = "Termination Gratuity / Retrenchment (j)–(k) [Excluded]",
                                    error = null,
                                    parsedValue = terminationVal ?: BigDecimal.ZERO,
                                    testTag = "bonus_termination_jk_input"
                                )
                                DecimalMoneyField(
                                    value = remunerationInKindText,
                                    onValueChange = { remunerationInKindText = it },
                                    label = "Remuneration in Kind in Lieu of Wages (3/17 Cap)",
                                    error = null,
                                    parsedValue = inKindVal ?: BigDecimal.ZERO,
                                    testTag = "bonus_in_kind_input"
                                )
                            }
                        }

                        // Derived Sec. 2(y) Summary Pill
                        val wb = statutoryResult.wageBreakdown
                        Surface(
                            color = Color(0x1410B981),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, GlassBorderEmerald),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Derived Statutory Wage: ${CurrencyFormatter.formatInr(wb.totalMonthlyStatutoryWagesExact, showDecimals = true)} / month",
                                    color = EmeraldLight,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (wb.excessAddBackMonthly > BigDecimal.ZERO) {
                                    Text(
                                        text = "50% Proviso Add-Back: +${CurrencyFormatter.formatInr(wb.excessAddBackMonthly, showDecimals = true)} (Excluded allowances exceeded 50% of all cash remuneration)",
                                        color = Color(0xFFFBBF24),
                                        fontSize = 11.sp
                                    )
                                }
                                if (wb.rawInKindMonthly > BigDecimal.ZERO) {
                                    Text(
                                        text = "Deemed In-Kind Included (3/17 cap): ${CurrencyFormatter.formatInr(wb.deemedInKindWagesMonthly, showDecimals = true)} (Disregarded: ${CurrencyFormatter.formatInr(wb.disregardedInKindExcessMonthly, showDecimals = true)})",
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    } else {
                        DecimalMoneyField(
                            value = directMonthlyWageText,
                            onValueChange = { directMonthlyWageText = it },
                            label = "Monthly Statutory Wages (Pre-Verified Sec. 2(y))",
                            error = directWageError,
                            parsedValue = directWageVal ?: BigDecimal.ZERO,
                            testTag = "bonus_direct_wage_input"
                        )
                    }

                    HorizontalDivider(color = DividerColor)

                    // 3. Central Government Minimum Wage (S.O. 4710(E))
                    val wagesExact = statutoryResult.wageBreakdown.totalMonthlyStatutoryWagesExact
                    if (wagesExact <= BonusDomainCalculator.STATUTORY_BASE_CALCULATION_FLOOR) {
                        Surface(
                            color = Color(0x1438BDF8),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Wages <= ₹7,000/month: S.O. 4710(E) calculation ceiling does not clip wages; actual statutory wages apply directly.",
                                color = Color(0xFF7DD3FC),
                                fontSize = 11.sp,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    } else {
                        Text(
                            text = if (accountingYear == BonusAccountingYear.FY_2024_25_OR_EARLIER) {
                                "APPROPRIATE GOVT MINIMUM WAGE (SEC. 12)"
                            } else {
                                "CENTRAL GOVT MINIMUM WAGE (S.O. 4710(E))"
                            },
                            color = EmeraldPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = centralMinWageSelection == CentralMinWageSelection.USER_ENTERED,
                                onClick = { centralMinWageSelection = CentralMinWageSelection.USER_ENTERED },
                                label = { Text("Enter Minimum Wage", fontSize = 11.5.sp) },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("bonus_min_wage_known")
                            )
                            FilterChip(
                                selected = centralMinWageSelection == CentralMinWageSelection.UNKNOWN,
                                onClick = { centralMinWageSelection = CentralMinWageSelection.UNKNOWN },
                                label = { Text("Unknown (Provisional Floor)", fontSize = 11.5.sp) },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("bonus_min_wage_unknown")
                            )
                        }

                        if (centralMinWageSelection == CentralMinWageSelection.USER_ENTERED) {
                            DecimalMoneyField(
                                value = centralMinWageText,
                                onValueChange = { centralMinWageText = it },
                                label = "Applicable Monthly Minimum Wage (Calculation Ceiling = max(₹7,000, Min Wage))",
                                error = centralMinWageError,
                                parsedValue = centralMinWageVal ?: BigDecimal.ZERO,
                                testTag = "bonus_min_wage_input"
                            )
                        }
                    }

                    HorizontalDivider(color = DividerColor)

                    // 4. Working Days & Partial-Year Section (Secs. 26(1), 26(2), 27, 28)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Worked All Working Days in Year",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Turn off for partial-year, leave, lay-off, or unpaid absence checks",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                        Switch(
                            checked = workedAllWorkingDays,
                            onCheckedChange = { workedAllWorkingDays = it },
                            modifier = Modifier.testTag("bonus_worked_all_days_switch")
                        )
                    }

                    AnimatedVisibility(visible = !workedAllWorkingDays) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IntField(
                                    value = actualDaysWorkedText,
                                    onValueChange = { actualDaysWorkedText = it },
                                    label = "Actual Days Worked",
                                    modifier = Modifier.weight(1f),
                                    testTag = "bonus_actual_days_input"
                                )
                                IntField(
                                    value = establishmentWorkingDaysText,
                                    onValueChange = { establishmentWorkingDaysText = it },
                                    label = "Total Est. Working Days",
                                    modifier = Modifier.weight(1f),
                                    testTag = "bonus_est_working_days_input"
                                )
                            }

                            if (workingDaysError != null) {
                                Text(workingDaysError, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
                            }

                            Text(
                                text = "Section 28 Deemed Days & Absences",
                                color = TextSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IntField(
                                    value = paidLeaveDaysText,
                                    onValueChange = { paidLeaveDaysText = it },
                                    label = "Paid Leave",
                                    modifier = Modifier.weight(1f),
                                    testTag = "bonus_paid_leave_input"
                                )
                                IntField(
                                    value = paidMaternityDaysText,
                                    onValueChange = { paidMaternityDaysText = it },
                                    label = "Maternity Leave",
                                    modifier = Modifier.weight(1f),
                                    testTag = "bonus_maternity_days_input"
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IntField(
                                    value = layOffDaysText,
                                    onValueChange = { layOffDaysText = it },
                                    label = "Lay-Off Days",
                                    modifier = Modifier.weight(1f),
                                    testTag = "bonus_layoff_days_input"
                                )
                                IntField(
                                    value = tempDisablementDaysText,
                                    onValueChange = { tempDisablementDaysText = it },
                                    label = "Temp Disablement",
                                    modifier = Modifier.weight(1f),
                                    testTag = "bonus_disablement_days_input"
                                )
                                IntField(
                                    value = unpaidAbsenceDaysText,
                                    onValueChange = { unpaidAbsenceDaysText = it },
                                    label = "Unpaid LOP",
                                    modifier = Modifier.weight(1f),
                                    testTag = "bonus_unpaid_lop_input"
                                )
                            }

                            IntField(
                                value = activeServiceMonthsText,
                                onValueChange = { activeServiceMonthsText = it },
                                label = "Active Whole Calendar Months (1–12, Optional)",
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "bonus_active_months_input"
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Partial joining/exit month or non-calendar payroll?", color = TextSecondary, fontSize = 11.5.sp, modifier = Modifier.weight(1f))
                                Switch(
                                    checked = hasPartialJoiningOrExitMonth || hasNonCalendarPayroll,
                                    onCheckedChange = { checked ->
                                        hasPartialJoiningOrExitMonth = checked
                                        hasNonCalendarPayroll = checked
                                    },
                                    modifier = Modifier.testTag("bonus_partial_month_switch")
                                )
                            }

                            DecimalMoneyField(
                                value = actualEarnedWagesText,
                                onValueChange = { actualEarnedWagesText = it },
                                label = "Actual Annual Statutory Wages Earned (Optional Payroll Input)",
                                error = null,
                                parsedValue = actualEarnedWagesText.toBigDecimalOrNull() ?: BigDecimal.ZERO,
                                testTag = "bonus_actual_earned_input"
                            )
                            DecimalMoneyField(
                                value = verifiedCappedPayrollText,
                                onValueChange = { verifiedCappedPayrollText = it },
                                label = "Verified Month-Wise Sec. 26(2)-Capped Payroll (Optional)",
                                error = null,
                                parsedValue = verifiedCappedPayrollText.toBigDecimalOrNull() ?: BigDecimal.ZERO,
                                testTag = "bonus_verified_capped_payroll_input"
                            )
                        }
                    }

                    HorizontalDivider(color = DividerColor)

                    // 5. Bonus Rate Selection (8.33% Min to 20% Statutory Max)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Illustrative Bonus Rate (8⅓% Min – 20% Max Cap)", color = TextSecondary, fontSize = 12.sp)
                            Text(
                                text = "${String.format(Locale.US, "%.2f", selectedRateFloat)}%",
                                color = LimeAccent,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = selectedRateFloat,
                            onValueChange = { selectedRateFloat = it },
                            valueRange = 8.33f..20.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = EmeraldPrimary,
                                activeTrackColor = EmeraldPrimary
                            ),
                            modifier = Modifier.testTag("bonus_rate_slider")
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "8.33% (Min)" to 8.33f,
                                "10%" to 10f,
                                "12%" to 12f,
                                "15%" to 15f,
                                "20% (Cap)" to 20f
                            ).forEach { (label, rate) ->
                                AssistChip(
                                    onClick = { selectedRateFloat = rate },
                                    label = { Text(label, fontSize = 11.sp) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                )
                            }
                        }
                        Text(
                            text = "Note: 20% is a statutory ceiling (Sec. 26(3)), NOT an automatic entitlement. Rates above 8⅓% depend on allocable surplus and set-on/set-off.",
                            color = TextMuted,
                            fontSize = 10.5.sp,
                            lineHeight = 14.sp
                        )
                    }

                    HorizontalDivider(color = DividerColor)

                    // 6. Establishment Coverage, Exemptions, Apprentice & Sec. 29 Expandable Section
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showEligibilityControls = !showEligibilityControls }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Coverage, Sec. 41 Exemptions, Apprentice & Sec. 29 Checks",
                            color = LimeAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (showEligibilityControls) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = if (showEligibilityControls) "Collapse coverage" else "Expand coverage",
                            tint = LimeAccent
                        )
                    }

                    AnimatedVisibility(visible = showEligibilityControls) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Establishment Headcount (Sec. 41(2))", color = TextSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    EstablishmentCoverageStatus.COVERED_20_OR_MORE to ">= 20 Employees",
                                    EstablishmentCoverageStatus.BELOW_20_EMPLOYEES to "< 20 Employees",
                                    EstablishmentCoverageStatus.UNKNOWN to "Unknown"
                                ).forEach { (status, lbl) ->
                                    FilterChip(
                                        selected = coverageStatus == status,
                                        onClick = { coverageStatus = status },
                                        label = { Text(lbl, fontSize = 11.sp) },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    )
                                }
                            }

                            Text("Section 41 Exemption Status", color = TextSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                EstablishmentExemptionCategory.entries.forEach { cat ->
                                    FilterChip(
                                        selected = exemptionCategory == cat,
                                        onClick = { exemptionCategory = cat },
                                        label = { Text(cat.label, fontSize = 10.5.sp) },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    )
                                }
                            }

                            Text("Establishment Age / Infancy Rule (Sec. 26(6))", color = TextSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                NewEstablishmentProfitStatus.entries.forEach { st ->
                                    FilterChip(
                                        selected = newEstablishmentStatus == st,
                                        onClick = { newEstablishmentStatus = st },
                                        label = { Text(st.label, fontSize = 10.5.sp) },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    )
                                }
                            }

                            Text("Worker Classification (Sec. 2(k))", color = TextSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                BonusWorkerCategory.entries.forEach { wc ->
                                    FilterChip(
                                        selected = workerCategory == wc,
                                        onClick = { workerCategory = wc },
                                        label = { Text(wc.label, fontSize = 10.5.sp) },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    )
                                }
                            }

                            Text("Section 29 Dismissal Disqualification", color = TextSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Section29DisqualificationReason.entries.forEach { reason ->
                                    FilterChip(
                                        selected = disqualificationReason == reason,
                                        onClick = { disqualificationReason = reason },
                                        label = { Text(reason.label, fontSize = 10.5.sp) },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Eligibility & Status Banner
            val bannerColor = when (statutoryResult.eligibilityStatus) {
                BonusEligibilityStatus.ELIGIBLE -> EmeraldLight
                BonusEligibilityStatus.INELIGIBLE -> Color(0xFFF43F5E)
                BonusEligibilityStatus.INDETERMINATE -> Color(0xFFFBBF24)
            }
            val bannerBg = when (statutoryResult.eligibilityStatus) {
                BonusEligibilityStatus.ELIGIBLE -> Color(0x1A10B981)
                BonusEligibilityStatus.INELIGIBLE -> Color(0x1AF43F5E)
                BonusEligibilityStatus.INDETERMINATE -> Color(0x1AF59E0B)
            }
            val bannerIcon = when (statutoryResult.eligibilityStatus) {
                BonusEligibilityStatus.ELIGIBLE -> Icons.Default.CheckCircle
                BonusEligibilityStatus.INELIGIBLE -> Icons.Default.Cancel
                BonusEligibilityStatus.INDETERMINATE -> Icons.Default.Warning
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = bannerBg,
                border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bonus_eligibility_banner")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = bannerIcon,
                            contentDescription = statutoryResult.eligibilityStatus.name,
                            tint = bannerColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = statutoryResult.statusHeadline,
                            color = bannerColor,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = statutoryResult.statusExplanation,
                        color = TextSecondary,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )
                    statutoryResult.conditionalLegalReadings.forEach { reading ->
                        Text(
                            text = "• $reading",
                            color = Color(0xFFFDE68A),
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                    statutoryResult.verifiedSec27ReducedFloorOnly?.let { sec27Floor ->
                        Text(
                            text = "Verified Section 27 Reduced Flat Minimum (₹100 × ${statutoryResult.effectiveWorkingDaysSec27}/${estDaysVal ?: "?"}): ${CurrencyFormatter.formatInr(sec27Floor, showDecimals = true)}",
                            color = LimeAccent,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (statutoryResult.provisionalIllustrationLabel != null && statutoryResult.provisionalMinimumBonusFloor != null) {
                        Surface(
                            color = Color(0x33000000),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(
                                    text = statutoryResult.provisionalIllustrationLabel!!,
                                    color = Color(0xFFFBBF24),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Provisional Lower-Bound Floor (1/12): ${CurrencyFormatter.formatInr(statutoryResult.provisionalMinimumBonusFloor!!, showDecimals = true)} | 20% Provisional Cap: ${CurrencyFormatter.formatInr(statutoryResult.provisionalMax20PctFloor ?: BigDecimal.ZERO, showDecimals = true)}",
                                    color = TextPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // StandardCalculatorResultCard (Statutory Mode)
            val statutoryStandardData = remember(statutoryResult, selectedRateFloat) {
                val wb = statutoryResult.wageBreakdown
                val minVal = statutoryResult.confirmedMinimumBonus
                val selVal = statutoryResult.confirmedSelectedRateIllustration
                val maxVal = statutoryResult.confirmedStatutoryMax20PctIllustration
                val provVal = statutoryResult.provisionalMinimumBonusFloor

                val primaryLabel = when {
                    minVal != null -> "Statutory Minimum Bonus (Exact 1/12 / Sec. 26(1) Floor)"
                    provVal != null -> "Provisional Lower-Bound Floor Illustration (NOT Final Statutory Bonus)"
                    else -> "Statutory Bonus Status"
                }

                val primaryValue = when {
                    minVal != null -> CurrencyFormatter.formatInr(minVal, showDecimals = true)
                    provVal != null -> CurrencyFormatter.formatInr(provVal, showDecimals = true)
                    statutoryResult.eligibilityStatus == BonusEligibilityStatus.INELIGIBLE -> "Not Eligible (₹0)"
                    else -> "Indeterminate"
                }

                val primarySub = when {
                    selVal != null && maxVal != null ->
                        "Selected (${String.format(Locale.US, "%.2f", selectedRateFloat)}%) Illustration: ${CurrencyFormatter.formatInr(selVal, showDecimals = true)}  |  20% Max Cap: ${CurrencyFormatter.formatInr(maxVal, showDecimals = true)}"
                    statutoryResult.verifiedSec27ReducedFloorOnly != null ->
                        "Verified Sec. 27 Reduced ₹100 Floor: ${CurrencyFormatter.formatInr(statutoryResult.verifiedSec27ReducedFloorOnly!!, showDecimals = true)}"
                    else -> statutoryResult.statusHeadline
                }

                val slices = if (minVal != null && maxVal != null && maxVal > BigDecimal.ZERO) {
                    val aboveMin = (maxVal - minVal).max(BigDecimal.ZERO)
                    listOf(
                        ChartSlice("Mandatory Min (1/12)", minVal.toDouble(), EmeraldPrimary),
                        ChartSlice("Allocable Surplus Band (up to 20%)", aboveMin.toDouble(), Color(0xFF38BDF8))
                    ).filter { it.value > 0 }
                } else emptyList()

                val breakdown = buildList {
                    add(
                        ResultBreakdownItem(
                            "Monthly Statutory Wages (Sec. 2(y))",
                            CurrencyFormatter.formatInr(wb.totalMonthlyStatutoryWagesExact, showDecimals = true),
                            Color(0xFF38BDF8)
                        )
                    )
                    if (wb.excessAddBackMonthly > BigDecimal.ZERO) {
                        add(
                            ResultBreakdownItem(
                                "Sec. 2(y) 50% Rule Add-Back",
                                "+${CurrencyFormatter.formatInr(wb.excessAddBackMonthly, showDecimals = true)}/mo",
                                Color(0xFFFBBF24)
                            )
                        )
                    }
                    statutoryResult.effectiveCalculationCeilingExact?.let { ceil ->
                        add(
                            ResultBreakdownItem(
                                "Effective Calculation Ceiling (S.O. 4710(E))",
                                "${CurrencyFormatter.formatInr(ceil, showDecimals = true)}/mo",
                                SageGreen
                            )
                        )
                    }
                    statutoryResult.annualEligibleWagesCappedExact?.let { ann ->
                        add(
                            ResultBreakdownItem(
                                "Annual Eligible Wages Base",
                                CurrencyFormatter.formatInr(ann, showDecimals = true),
                                Color(0xFFA78BFA)
                            )
                        )
                    }
                    if (minVal != null) {
                        add(
                            ResultBreakdownItem(
                                "Mandatory Statutory Minimum (Exact 1/12)",
                                CurrencyFormatter.formatInr(minVal, showDecimals = true),
                                EmeraldPrimary,
                                isPrimaryHighlight = true
                            )
                        )
                    }
                    statutoryResult.confirmedReducedFlatFloorSec27?.let { red ->
                        add(
                            ResultBreakdownItem(
                                "Section 27 Reduced ₹100 Floor",
                                CurrencyFormatter.formatInr(red, showDecimals = true),
                                Color(0xFFFBBF24)
                            )
                        )
                    }
                    if (selVal != null) {
                        add(
                            ResultBreakdownItem(
                                "Hypothetical ${String.format(Locale.US, "%.2f", selectedRateFloat)}% (Subject to Surplus)",
                                CurrencyFormatter.formatInr(selVal, showDecimals = true),
                                LimeAccent,
                                isPrimaryHighlight = true
                            )
                        )
                    }
                    if (maxVal != null) {
                        add(
                            ResultBreakdownItem(
                                "Statutory 20% Max Ceiling Illustration",
                                CurrencyFormatter.formatInr(maxVal, showDecimals = true),
                                Color(0xFF64748B)
                            )
                        )
                    }
                    if (minVal == null && provVal != null) {
                        add(
                            ResultBreakdownItem(
                                "Provisional Lower-Bound Floor (₹7,000 Cap)",
                                CurrencyFormatter.formatInr(provVal, showDecimals = true),
                                Color(0xFFFBBF24),
                                isPrimaryHighlight = true
                            )
                        )
                    }
                }

                val chips = listOf(
                    ResultMetricChip("Status", statutoryResult.eligibilityStatus.name, Icons.Default.VerifiedUser),
                    ResultMetricChip("FY", statutoryResult.accountingYear.displayLabel, Icons.Default.CalendarToday),
                    ResultMetricChip("Sec. 2(y) Wage", CurrencyFormatter.formatCompactInr(wb.totalMonthlyStatutoryWagesExact), Icons.Default.Payments),
                    ResultMetricChip("Sec. 28 Days", "${statutoryResult.effectiveWorkingDaysSec27}", Icons.Default.Work)
                )

                StandardResultData(
                    calculatorTitle = "India Statutory Bonus Estimator",
                    category = "Career & Planning",
                    badgeTitle = if (statutoryResult.eligibilityStatus == BonusEligibilityStatus.ELIGIBLE) "STATUTORY BONUS" else "COMPLIANCE REVIEW",
                    badgeIcon = Icons.Default.AccountBalance,
                    highlightBadgeText = statutoryResult.accountingYear.displayLabel,
                    primaryResultLabel = primaryLabel,
                    primaryResultValue = primaryValue,
                    primaryResultSubValue = primarySub,
                    chartSlices = slices,
                    chartCenterTitle = minVal?.let { CurrencyFormatter.formatCompactInr(it) } ?: statutoryResult.eligibilityStatus.name,
                    chartCenterSubtitle = if (minVal != null) "Min (1/12)" else "Status",
                    breakdownItems = breakdown,
                    metricChips = chips,
                    goalStatement = "Statutory Bonus Estimate (${statutoryResult.accountingYear.displayLabel}): $primaryValue (${statutoryResult.statusHeadline}).",
                    planSummaryText = "FY: ${statutoryResult.accountingYear.displayLabel}, Status: ${statutoryResult.eligibilityStatus.name}, Monthly Sec. 2(y) Wage: ${CurrencyFormatter.formatInr(wb.totalMonthlyStatutoryWagesExact, showDecimals = true)}, Result: $primaryValue.",
                    additionalNotes = listOf(
                        statutoryResult.accountingYear.sourceCitation,
                        statutoryResult.statusExplanation,
                        BonusDomainCalculator.IN_KIND_STATUTORY_LIMITATION_NOTE
                    )
                )
            }

            StandardCalculatorResultCard(
                data = statutoryStandardData,
                modifier = Modifier.testTag("bonus_statutory_result_card")
            )

            // Save Scenario Button (Statutory)
            Button(
                onClick = {
                    coroutineScope.launch {
                        val summary = "Statutory Bonus (${statutoryResult.accountingYear.displayLabel}) | Status: ${statutoryResult.eligibilityStatus.name} | Wage: ${CurrencyFormatter.formatInr(statutoryResult.wageBreakdown.totalMonthlyStatutoryWagesExact, showDecimals = true)}/mo | Confirmed Min (1/12): ${statutoryResult.confirmedMinimumBonus?.let { CurrencyFormatter.formatInr(it, showDecimals = true) } ?: "Not Confirmed"}"
                        planRepository.saveGenericPlan(
                            planType = "BONUS",
                            title = "Statutory Bonus (${statutoryResult.accountingYear.displayLabel})",
                            userNotes = statutoryResult.statusHeadline,
                            rawResultJson = summary
                        )
                        Toast.makeText(context, "Saved Bonus scenario to History!", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btn_save_statutory_bonus_scenario"),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlueButton, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.BookmarkBorder, contentDescription = "Save scenario", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save Scenario to History", fontWeight = FontWeight.Bold)
            }

            HowItIsCalculatedCard(
                formulaTitle = "Code on Wages, 2019 Statutory Bonus Formulas",
                formulaExpression = "1. Sec. 2(y) Wage = (Basic+DA+RA) + NonExcl + max(0, Excl(a-i) - 50%×AllCash) + min(Kind, 3/17×CashWage)\n2. Eligibility: Monthly Sec. 2(y) Wage <= ₹21,000 [S.O. 4711(E)] & >= 30 Days Work [Sec. 26(1)]\n3. Calculation Ceiling: max(₹7,000, Central Govt Min Wage) [S.O. 4710(E)]\n4. Exact Statutory Minimum = max(Annual_Eligible_Wages ÷ 12, Applicable ₹100 Floor)",
                workedExampleTitle = "Worked Example (₹12,000 Basic+DA, ₹10,000 Min Wage, Full Year)",
                workedExampleDetails = listOf(
                    "Monthly Statutory Wage = ₹12,000 (<= ₹21,000 → Wage-Eligible)",
                    "Calculation Ceiling = max(₹7,000, ₹10,000) = ₹10,000/month",
                    "Annual Eligible Wages = ₹10,000 × 12 = ₹1,20,000",
                    "Mandatory Minimum Bonus = ₹1,20,000 ÷ 12 (exact 8⅓%) = ₹10,000.00",
                    "20% Statutory Max Cap Illustration (if allocable surplus exists) = ₹24,000.00"
                )
            )
        } else {
            // -----------------------------------------------------------------
            // MODE B: COMPANY / PERFORMANCE BONUS ESTIMATOR
            // -----------------------------------------------------------------
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "COMPANY BONUS STRUCTURE",
                        color = EmeraldPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CompanyBonusStructure.entries.forEach { st ->
                            FilterChip(
                                selected = companyStructure == st,
                                onClick = { companyStructure = st },
                                label = { Text(st.label, fontSize = 11.5.sp) },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("bonus_company_struct_${st.name.lowercase()}")
                            )
                        }
                    }

                    DecimalMoneyField(
                        value = compBasicText,
                        onValueChange = { compBasicText = it },
                        label = "Monthly Basic Salary (Wage Basis)",
                        error = if (compBasicVal == null || compBasicVal < BigDecimal.ZERO) "Enter valid monthly basic" else null,
                        parsedValue = compBasicVal ?: BigDecimal.ZERO,
                        testTag = "bonus_company_basic_input"
                    )

                    DecimalMoneyField(
                        value = compDaText,
                        onValueChange = { compDaText = it },
                        label = "Optional Monthly DA (0 if Bonus on Basic Only)",
                        error = null,
                        parsedValue = compDaVal ?: BigDecimal.ZERO,
                        testTag = "bonus_company_da_input"
                    )

                    if (companyStructure != CompanyBonusStructure.FIXED_ONLY) {
                        DecimalMoneyField(
                            value = compBonusPercentText,
                            onValueChange = { compBonusPercentText = it },
                            label = "Target Bonus % (of Annual Basic + DA)",
                            isCurrency = false,
                            suffix = "%",
                            error = if (compBonusPctVal == null || compBonusPctVal < BigDecimal.ZERO) "Enter valid %" else null,
                            parsedValue = BigDecimal.ZERO,
                            testTag = "bonus_company_percent_input"
                        )
                    }

                    if (companyStructure != CompanyBonusStructure.PERCENTAGE_ONLY) {
                        DecimalMoneyField(
                            value = compFixedBonusText,
                            onValueChange = { compFixedBonusText = it },
                            label = "Annual Fixed Bonus Amount (Not Included in % Base)",
                            error = if (compFixedVal == null || compFixedVal < BigDecimal.ZERO) "Enter valid amount" else null,
                            parsedValue = compFixedVal ?: BigDecimal.ZERO,
                            testTag = "bonus_company_fixed_input"
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Apply performance multiplier to fixed bonus",
                                color = TextSecondary,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = compApplyMultiplierToFixed,
                                onCheckedChange = { compApplyMultiplierToFixed = it },
                                modifier = Modifier.testTag("bonus_company_fixed_mult_switch")
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Performance Rating Multiplier", color = TextSecondary, fontSize = 12.sp)
                            Text(
                                text = "${String.format(Locale.US, "%.2f", compMultiplier)}x (${(compMultiplier * 100).roundToInt()}%)",
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                style = FinancialFigureStyle
                            )
                        }
                        Slider(
                            value = compMultiplier,
                            onValueChange = { compMultiplier = it },
                            valueRange = 0f..2.0f,
                            modifier = Modifier.testTag("bonus_company_multiplier_slider")
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Eligible Months Served", color = TextSecondary, fontSize = 12.sp)
                            Text(
                                text = "$compEligibleMonths / 12 Months (${companyResult.serviceFactorPercent}%)",
                                color = EmeraldLight,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = compEligibleMonths.toFloat(),
                            onValueChange = { compEligibleMonths = it.roundToInt().coerceIn(1, 12) },
                            valueRange = 1f..12f,
                            steps = 10,
                            modifier = Modifier.testTag("bonus_company_months_slider")
                        )
                    }

                    DecimalMoneyField(
                        value = compFixedCtcText,
                        onValueChange = { compFixedCtcText = it },
                        label = "Optional: Annual Fixed CTC (Excluding This Bonus)",
                        error = null,
                        parsedValue = compFixedCtcVal ?: BigDecimal.ZERO,
                        testTag = "bonus_company_ctc_input"
                    )
                }
            }

            val mutedTextColor = TextMuted
            val companyStandardData = remember(companyResult, companyStructure, compEligibleMonths, compMultiplier, mutedTextColor) {
                val slices = listOf(
                    ChartSlice("Fixed Bonus", companyResult.fixedBonusComponent.toDouble(), Color(0xFF38BDF8)),
                    ChartSlice("Variable Bonus", companyResult.variableBonusComponent.toDouble(), EmeraldPrimary)
                ).filter { it.value > 0 }

                val breakdown = buildList {
                    add(
                        ResultBreakdownItem(
                            "Prorated Annual Wage Base ($compEligibleMonths/12)",
                            CurrencyFormatter.formatInr(companyResult.proratedAnnualWageBase, showDecimals = true),
                            Color(0xFF64748B)
                        )
                    )
                    if (companyResult.fixedBonusComponent > BigDecimal.ZERO) {
                        add(
                            ResultBreakdownItem(
                                "Fixed Bonus Component",
                                CurrencyFormatter.formatInr(companyResult.fixedBonusComponent, showDecimals = true),
                                Color(0xFF38BDF8)
                            )
                        )
                    }
                    if (companyResult.variableBonusComponent > BigDecimal.ZERO) {
                        add(
                            ResultBreakdownItem(
                                "Variable Bonus Component",
                                CurrencyFormatter.formatInr(companyResult.variableBonusComponent, showDecimals = true),
                                EmeraldPrimary
                            )
                        )
                    }
                    add(
                        ResultBreakdownItem(
                            "Estimated Total Bonus Payout",
                            CurrencyFormatter.formatInr(companyResult.estimatedTotalBonus, showDecimals = true),
                            LimeAccent,
                            isPrimaryHighlight = true
                        )
                    )
                    add(
                        ResultBreakdownItem(
                            "Monthly Equivalent (Annualized ÷ 12)",
                            "${CurrencyFormatter.formatInr(companyResult.monthlyEquivalentAnnualized, showDecimals = true)}/mo",
                            SageGreen
                        )
                    )
                    if (companyResult.totalAnnualCompensation != null) {
                        add(
                            ResultBreakdownItem(
                                "Total Annual Compensation (Fixed CTC + Bonus)",
                                CurrencyFormatter.formatInr(companyResult.totalAnnualCompensation!!, showDecimals = true),
                                EmeraldLight,
                                isPrimaryHighlight = true
                            )
                        )
                    } else {
                        add(
                            ResultBreakdownItem(
                                "Basic+DA + Bonus Subtotal (Full Fixed CTC Omitted)",
                                CurrencyFormatter.formatInr(companyResult.basicPlusDaAndBonusSubtotal, showDecimals = true),
                                mutedTextColor
                            )
                        )
                    }
                }

                StandardResultData(
                    calculatorTitle = "Company & Performance Bonus",
                    category = "Career & Planning",
                    badgeTitle = "COMPANY BONUS ESTIMATE",
                    badgeIcon = Icons.Default.CardGiftcard,
                    highlightBadgeText = "$compEligibleMonths/12 Mos • ${String.format(Locale.US, "%.2f", compMultiplier)}x",
                    primaryResultLabel = "Estimated Total Bonus Payout",
                    primaryResultValue = CurrencyFormatter.formatInr(companyResult.estimatedTotalBonus, showDecimals = true),
                    primaryResultSubValue = "Monthly Eq: ${CurrencyFormatter.formatInr(companyResult.monthlyEquivalentAnnualized, showDecimals = true)}/mo (${CurrencyFormatter.formatInr(companyResult.monthlyEquivalentPerServedMonth, showDecimals = true)}/served mo)",
                    chartSlices = slices,
                    chartCenterTitle = CurrencyFormatter.formatCompactInr(companyResult.estimatedTotalBonus),
                    chartCenterSubtitle = "Bonus",
                    breakdownItems = breakdown,
                    metricChips = listOf(
                        ResultMetricChip("Structure", companyStructure.name, Icons.Default.Tune),
                        ResultMetricChip("Service", "$compEligibleMonths/12 Mos", Icons.Default.Schedule),
                        ResultMetricChip("Multiplier", "${String.format(Locale.US, "%.2f", compMultiplier)}x", Icons.Default.TrendingUp)
                    ),
                    goalStatement = "Estimated Company Bonus (${companyStructure.label}): ${CurrencyFormatter.formatInr(companyResult.estimatedTotalBonus, showDecimals = true)}.",
                    planSummaryText = "Structure: ${companyStructure.label}, Bonus: ${CurrencyFormatter.formatInr(companyResult.estimatedTotalBonus, showDecimals = true)}, Monthly Equivalent: ${CurrencyFormatter.formatInr(companyResult.monthlyEquivalentAnnualized, showDecimals = true)}/mo.",
                    additionalNotes = listOf(
                        companyResult.antiDoubleCountNote,
                        "Anti-double-counting rule: Annual Fixed CTC (if entered) is excluded from the percentage wage base."
                    )
                )
            }

            StandardCalculatorResultCard(
                data = companyStandardData,
                modifier = Modifier.testTag("bonus_company_result_card")
            )

            // Save Scenario Button (Company Mode)
            Button(
                onClick = {
                    coroutineScope.launch {
                        val summary = "Company Bonus (${companyStructure.label}) | Bonus: ${CurrencyFormatter.formatInr(companyResult.estimatedTotalBonus, showDecimals = true)} | Monthly Eq: ${CurrencyFormatter.formatInr(companyResult.monthlyEquivalentAnnualized, showDecimals = true)}/mo | Eligible Months: $compEligibleMonths"
                        planRepository.saveGenericPlan(
                            planType = "BONUS",
                            title = "Company Bonus (${companyStructure.label})",
                            userNotes = "Multiplier: ${String.format(Locale.US, "%.2f", compMultiplier)}x",
                            rawResultJson = summary
                        )
                        Toast.makeText(context, "Saved Bonus scenario to History!", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btn_save_company_bonus_scenario"),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlueButton, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.BookmarkBorder, contentDescription = "Save scenario", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save Scenario to History", fontWeight = FontWeight.Bold)
            }

            HowItIsCalculatedCard(
                formulaTitle = "Company & Performance Bonus Formulas",
                formulaExpression = "Service Factor = Eligible_Months ÷ 12\nVariable Bonus = [(Basic+DA)×12×Service Factor] × Bonus% × Multiplier\nFixed Bonus = Fixed_Bonus_Amount × Service Factor\nMonthly Equivalent = Total Bonus ÷ 12",
                workedExampleTitle = "Fixed + Variable Example (₹50,000 Basic, 12% + ₹40,000 Fixed, 1.10x, 9 Mos)",
                workedExampleDetails = listOf(
                    "Service Factor = 9 / 12 = 0.75 (75%)",
                    "Fixed Component = ₹40,000 × 0.75 = ₹30,000.00",
                    "Variable Component = (₹50,000 × 12 × 0.75) × 12% × 1.10 = ₹59,400.00",
                    "Total Estimated Bonus = ₹30,000 + ₹59,400 = ₹89,400.00",
                    "Monthly Equivalent = ₹89,400 ÷ 12 = ₹7,450.00/mo"
                )
            )
        }

        // Legal & Statutory Disclaimer Card
        Surface(
            color = Color(0x0DFFFFFF),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "STATUTORY & INTERPRETATION DISCLAIMER",
                    color = TextMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
                Text(
                    text = "Statutory calculations reference Code on Wages, 2019 (Chapter IV, Secs. 2(y), 2(k), 26–41), Gazette S.O. 4710(E) & S.O. 4711(E) (effective 21 Nov 2025), and Payment of Bonus Act, 1965. Figures above 8⅓% up to 20% depend on allocable surplus and set-on/set-off. Verify employer-specific payroll and Central/Appropriate Government notifications with a qualified labour-law professional.",
                    color = TextMuted,
                    fontSize = 10.5.sp,
                    lineHeight = 14.5.sp
                )
            }
        }

        EducationalDisclaimerCard()
    }
}

@Composable
private fun DecimalMoneyField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    error: String?,
    parsedValue: BigDecimal,
    testTag: String,
    isCurrency: Boolean = true,
    suffix: String? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        OutlinedTextField(
            value = value,
            onValueChange = { raw ->
                val filtered = buildString {
                    var seenDot = false
                    raw.forEach { ch ->
                        if (ch.isDigit()) append(ch)
                        else if (ch == '.' && !seenDot) {
                            seenDot = true
                            append(ch)
                        }
                    }
                }
                onValueChange(filtered)
            },
            label = { Text(label, fontSize = 12.sp) },
            prefix = if (isCurrency) {
                { Text("₹ ", color = EmeraldPrimary, fontWeight = FontWeight.Bold) }
            } else null,
            suffix = if (suffix != null) {
                { Text(suffix, color = TextSecondary, fontSize = 12.sp) }
            } else null,
            isError = error != null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
        if (isCurrency && parsedValue > BigDecimal.ZERO) {
            InWordsAmountHint(amount = parsedValue)
        }
        if (error != null) {
            Text(error, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
        }
    }
}

@Composable
private fun IntField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    testTag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw -> onValueChange(raw.filter { it.isDigit() }) },
        label = { Text(label, fontSize = 11.sp) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.testTag(testTag)
    )
}
