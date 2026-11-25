package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.calculator.AgeBracket
import com.example.domain.calculator.EmploymentType
import com.example.domain.calculator.IncomeTaxCalculationReport
import com.example.domain.calculator.IncomeTaxEngine
import com.example.domain.calculator.IncomeTaxInput
import com.example.domain.calculator.RegimeTaxBreakdown
import com.example.domain.calculator.ResidentialStatus
import com.example.domain.calculator.TaxRegimeChoice
import com.example.domain.calculator.TaxpayerCategory
import com.example.ui.components.ChartSlice
import com.example.ui.components.GlassCard
import com.example.ui.components.ResultBreakdownItem
import com.example.ui.components.ResultMetricChip
import com.example.ui.components.StandardCalculatorResultCard
import com.example.ui.components.StandardResultData
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.ElectricBlueButton
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.FinancialFigureStyle
import com.example.ui.theme.LimeAccent
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SemanticError
import com.example.ui.theme.SemanticErrorLightInk
import com.example.ui.theme.TextGreen
import com.example.ui.theme.TextLimeHighlight
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.utils.CurrencyFormatter
import com.example.utils.PdfGenerator
import com.example.utils.PdfReportData
import java.math.BigDecimal
import java.math.RoundingMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IncomeTaxCalculatorView(
    onPdfReportDataReady: ((PdfReportData) -> Unit)? = null
) {
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme

    // Taxpayer Profile State
    var taxpayerCategory by remember { mutableStateOf(TaxpayerCategory.INDIVIDUAL) }
    var residentialStatus by remember { mutableStateOf(ResidentialStatus.RESIDENT) }
    var ageBracket by remember { mutableStateOf(AgeBracket.BELOW_60) }
    var employmentType by remember { mutableStateOf(EmploymentType.SALARIED) }
    var isGovernmentEmployee by remember { mutableStateOf(false) }

    // Income State (Editable String fields for exact arbitrary rupee entry + preset chips)
    var grossSalaryText by remember { mutableStateOf("1500000") }
    var otherIncomeText by remember { mutableStateOf("0") }
    var savingsInterestText by remember { mutableStateOf("0") }

    // House Property & Capital Gains State
    var showHpAndCgSection by remember { mutableStateOf(false) }
    var homeLoan24bText by remember { mutableStateOf("0") }
    var letOutHpText by remember { mutableStateOf("0") }
    var equityStcgText by remember { mutableStateOf("0") }
    var equityLtcgText by remember { mutableStateOf("0") }

    // Deductions State
    var showDeductionsSection by remember { mutableStateOf(true) }
    var hraText by remember { mutableStateOf("100000") }
    var ded80CText by remember { mutableStateOf("150000") }
    var ded80DSelfText by remember { mutableStateOf("25000") }
    var ded80DParentsText by remember { mutableStateOf("0") }
    var areParentsSenior by remember { mutableStateOf(false) }
    var ded80CCD1BText by remember { mutableStateOf("0") }
    var employerNps80CCD2Text by remember { mutableStateOf("0") }

    // Expandable Breakdowns & Tax-Saving Ideas Reveal State
    var showDetailedSlabs by remember { mutableStateOf(false) }
    var showTaxSavingIdeas by remember { mutableStateOf(false) }

    fun parseInputField(raw: String, fieldName: String, allowNegative: Boolean = false): Pair<BigDecimal?, String?> {
        val trimmed = raw.trim().replace(",", "")
        if (trimmed.isEmpty()) return BigDecimal.ZERO to null
        val bd = trimmed.toBigDecimalOrNull() ?: return null to "$fieldName must be a valid number."
        if (!allowNegative && bd < BigDecimal.ZERO) return null to "$fieldName cannot be negative."
        return bd to null
    }

    val isSalariedIndividual =
        taxpayerCategory == TaxpayerCategory.INDIVIDUAL && employmentType == EmploymentType.SALARIED
    val isResidentIndividual =
        taxpayerCategory == TaxpayerCategory.INDIVIDUAL && residentialStatus == ResidentialStatus.RESIDENT

    val parsedFields = remember(
        grossSalaryText,
        otherIncomeText,
        savingsInterestText,
        homeLoan24bText,
        letOutHpText,
        equityStcgText,
        equityLtcgText,
        hraText,
        ded80CText,
        ded80DSelfText,
        ded80DParentsText,
        ded80CCD1BText,
        employerNps80CCD2Text,
        taxpayerCategory,
        residentialStatus,
        ageBracket,
        employmentType,
        isGovernmentEmployee,
        areParentsSenior
    ) {
        val errors = mutableListOf<String>()
        val grossSalary = parseInputField(grossSalaryText, "Gross Salary").also { it.second?.let(errors::add) }.first
        val otherIncome = parseInputField(otherIncomeText, "Other / Business Income").also { it.second?.let(errors::add) }.first
        val savingsInt = parseInputField(savingsInterestText, "Savings / Deposit Interest").also { it.second?.let(errors::add) }.first
        val hp24b = parseInputField(homeLoan24bText, "Section 24(b) Interest").also { it.second?.let(errors::add) }.first
        val letOutHp = parseInputField(letOutHpText, "Let-Out House Property Income", allowNegative = true).also { it.second?.let(errors::add) }.first
        val stcg = parseInputField(equityStcgText, "Equity STCG").also { it.second?.let(errors::add) }.first
        val ltcg = parseInputField(equityLtcgText, "Equity LTCG").also { it.second?.let(errors::add) }.first
        val hra = parseInputField(hraText, "HRA Exemption").also { it.second?.let(errors::add) }.first
        val d80c = parseInputField(ded80CText, "Section 80C").also { it.second?.let(errors::add) }.first
        val d80dSelf = parseInputField(ded80DSelfText, "Section 80D (Self)").also { it.second?.let(errors::add) }.first
        val d80dParents = parseInputField(ded80DParentsText, "Section 80D (Parents)").also { it.second?.let(errors::add) }.first
        val d80ccd1b = parseInputField(ded80CCD1BText, "Section 80CCD(1B)").also { it.second?.let(errors::add) }.first
        val d80ccd2 = parseInputField(employerNps80CCD2Text, "Employer NPS 80CCD(2)").also { it.second?.let(errors::add) }.first

        val input = IncomeTaxInput(
            taxpayerCategory = taxpayerCategory,
            residentialStatus = residentialStatus,
            ageBracket = ageBracket,
            employmentType = employmentType,
            isGovernmentEmployee = isGovernmentEmployee,
            grossSalary = if (isSalariedIndividual) (grossSalary ?: BigDecimal.ZERO) else BigDecimal.ZERO,
            otherIncome = (otherIncome ?: BigDecimal.ZERO) + if (!isSalariedIndividual) (grossSalary ?: BigDecimal.ZERO) else BigDecimal.ZERO,
            savingsOrDepositInterest = savingsInt ?: BigDecimal.ZERO,
            netLetOutHousePropertyIncome = letOutHp ?: BigDecimal.ZERO,
            selfOccupiedHomeLoanInterest24b = hp24b ?: BigDecimal.ZERO,
            equityStcg = stcg ?: BigDecimal.ZERO,
            equityLtcg = ltcg ?: BigDecimal.ZERO,
            hraExemption = if (isSalariedIndividual) (hra ?: BigDecimal.ZERO) else BigDecimal.ZERO,
            deduction80C = d80c ?: BigDecimal.ZERO,
            deduction80DSelf = d80dSelf ?: BigDecimal.ZERO,
            deduction80DParents = if (taxpayerCategory == TaxpayerCategory.INDIVIDUAL) (d80dParents ?: BigDecimal.ZERO) else BigDecimal.ZERO,
            areParentsSenior = areParentsSenior,
            deduction80CCD1B = if (taxpayerCategory == TaxpayerCategory.INDIVIDUAL) (d80ccd1b ?: BigDecimal.ZERO) else BigDecimal.ZERO,
            employerNps80CCD2 = if (isSalariedIndividual) (d80ccd2 ?: BigDecimal.ZERO) else BigDecimal.ZERO
        )
        errors to input
    }

    val parseErrors = parsedFields.first
    val currentInput = parsedFields.second

    val report: IncomeTaxCalculationReport = remember(parseErrors, currentInput) {
        IncomeTaxEngine.calculate(currentInput)
    }

    val advisoryResult = remember(report, showTaxSavingIdeas) {
        if (showTaxSavingIdeas && report.isValid && parseErrors.isEmpty()) {
            IncomeTaxEngine.generateDeterministicTaxSavingIdeas(report)
        } else {
            null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("income_tax_calculator_view"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Active Tax Year Authority Banner (FY 2026-27 / AY 2027-28 Only)
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tax_year_authority_banner"),
            cornerRadius = 14.dp,
            backgroundColor = colorScheme.primaryContainer.copy(alpha = if (isDark) 0.35f else 0.55f),
            border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.28f))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = report.config.taxYearLabel,
                        color = colorScheme.primary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = if (report.isFallbackConfigUsed) "Statutory Rules" else "Verified Remote",
                            color = colorScheme.onSecondaryContainer,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = "Income-tax Act, 2025 & Finance Act, 2026 • Default New Regime (₹12L 87A Rebate + Marginal Relief)",
                    color = TextSecondary,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp
                )
            }
        }

        // 2. Taxpayer Profile Selection
        Text(
            text = "Taxpayer Profile",
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() }
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TaxpayerCategory.entries.forEach { cat ->
                FilterChip(
                    selected = taxpayerCategory == cat,
                    onClick = { taxpayerCategory = cat },
                    label = { Text(cat.label, fontSize = 12.sp) },
                    modifier = Modifier.testTag("tax_category_${cat.name.lowercase()}")
                )
            }
            ResidentialStatus.entries.forEach { res ->
                FilterChip(
                    selected = residentialStatus == res,
                    onClick = { residentialStatus = res },
                    label = { Text(res.label, fontSize = 12.sp) },
                    modifier = Modifier.testTag("tax_residency_${res.name.lowercase()}")
                )
            }
        }

        if (taxpayerCategory == TaxpayerCategory.INDIVIDUAL) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EmploymentType.entries.forEach { emp ->
                    FilterChip(
                        selected = employmentType == emp,
                        onClick = { employmentType = emp },
                        label = { Text(emp.label, fontSize = 12.sp) },
                        modifier = Modifier.testTag("tax_employment_${emp.name.lowercase()}")
                    )
                }
            }
        }

        if (isResidentIndividual) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AgeBracket.entries.forEach { age ->
                    FilterChip(
                        selected = ageBracket == age,
                        onClick = { ageBracket = age },
                        label = { Text(age.label, fontSize = 11.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colorScheme.secondaryContainer,
                            selectedLabelColor = colorScheme.onSecondaryContainer
                        ),
                        modifier = Modifier.testTag("tax_age_${age.name.lowercase()}")
                    )
                }
            }
        }

        // 3. Income Inputs
        Text(
            text = "Annual Income (₹)",
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() }
        )

        TaxCurrencyInputField(
            label = if (isSalariedIndividual) "Gross Annual Salary / Pension" else "Gross Business / Professional Income",
            value = grossSalaryText,
            onValueChange = { grossSalaryText = it },
            testTag = "tax_input_gross_salary"
        )

        // Quick Income Preset Chips for fast mobile ergonomics
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "7.5L" to "750000",
                "12L" to "1200000",
                "15L" to "1500000",
                "24L" to "2400000",
                "55L" to "5500000"
            ).forEach { (label, raw) ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { grossSalaryText = raw }
                        .testTag("tax_preset_$label")
                ) {
                    Text(
                        text = "₹$label",
                        color = colorScheme.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        if (isSalariedIndividual) {
            TaxCurrencyInputField(
                label = "Other Income (FD Interest / Freelance / Bonus)",
                value = otherIncomeText,
                onValueChange = { otherIncomeText = it },
                testTag = "tax_input_other_income"
            )
        }

        TaxCurrencyInputField(
            label = if (isResidentIndividual && ageBracket != AgeBracket.BELOW_60) {
                "Bank Savings & FD/RD Interest (Sec 80TTB eligible)"
            } else {
                "Bank Savings Account Interest (Sec 80TTA eligible)"
            },
            value = savingsInterestText,
            onValueChange = { savingsInterestText = it },
            testTag = "tax_input_savings_interest"
        )

        // 4. Collapsible Deductions Section
        CollapsibleTaxSectionHeader(
            title = "Deductions & Exemptions (Old Regime + 80CCD(2))",
            isExpanded = showDeductionsSection,
            onToggle = { showDeductionsSection = !showDeductionsSection },
            testTag = "toggle_deductions_section"
        )

        AnimatedVisibility(visible = showDeductionsSection) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (isSalariedIndividual) {
                    TaxCurrencyInputField(
                        label = "HRA Exemption Claimed (Sec 10(13A) — Old Regime)",
                        value = hraText,
                        onValueChange = { hraText = it },
                        testTag = "tax_input_hra"
                    )
                }
                TaxCurrencyInputField(
                    label = "Section 80C (PPF, EPF, ELSS, LIC — Max ₹1,50,000)",
                    value = ded80CText,
                    onValueChange = { ded80CText = it },
                    testTag = "tax_input_80c"
                )
                TaxCurrencyInputField(
                    label = if (isResidentIndividual && ageBracket != AgeBracket.BELOW_60) {
                        "Section 80D Health Insurance Self (Max ₹50,000)"
                    } else {
                        "Section 80D Health Insurance Self (Max ₹25,000)"
                    },
                    value = ded80DSelfText,
                    onValueChange = { ded80DSelfText = it },
                    testTag = "tax_input_80d_self"
                )
                if (taxpayerCategory == TaxpayerCategory.INDIVIDUAL) {
                    TaxCurrencyInputField(
                        label = if (areParentsSenior) {
                            "Section 80D Parents Health Insurance (Max ₹50,000)"
                        } else {
                            "Section 80D Parents Health Insurance (Max ₹25,000)"
                        },
                        value = ded80DParentsText,
                        onValueChange = { ded80DParentsText = it },
                        testTag = "tax_input_80d_parents"
                    )
                    TaxToggleRow(
                        label = "Parents are Senior Citizens (60+ years)",
                        checked = areParentsSenior,
                        onCheckedChange = { areParentsSenior = it },
                        testTag = "tax_switch_parents_senior"
                    )
                    TaxCurrencyInputField(
                        label = "Section 80CCD(1B) Voluntary NPS (Max ₹50,000)",
                        value = ded80CCD1BText,
                        onValueChange = { ded80CCD1BText = it },
                        testTag = "tax_input_80ccd1b"
                    )
                }
                if (isSalariedIndividual) {
                    TaxCurrencyInputField(
                        label = "Employer NPS Sec 80CCD(2) (New 14% / Old ${if (isGovernmentEmployee) "14%" else "10%"})",
                        value = employerNps80CCD2Text,
                        onValueChange = { employerNps80CCD2Text = it },
                        testTag = "tax_input_80ccd2"
                    )
                    TaxToggleRow(
                        label = "Central / State Government Employee (14% Old 80CCD(2))",
                        checked = isGovernmentEmployee,
                        onCheckedChange = { isGovernmentEmployee = it },
                        testTag = "tax_switch_govt_employee"
                    )
                }
            }
        }

        // 5. Collapsible House Property & Equity Capital Gains Section
        CollapsibleTaxSectionHeader(
            title = "House Property & Equity Capital Gains (Optional)",
            isExpanded = showHpAndCgSection,
            onToggle = { showHpAndCgSection = !showHpAndCgSection },
            testTag = "toggle_hp_cg_section"
        )

        AnimatedVisibility(visible = showHpAndCgSection) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TaxCurrencyInputField(
                    label = "Self-Occupied Home Loan Interest u/s 24(b) (Old max ₹2L)",
                    value = homeLoan24bText,
                    onValueChange = { homeLoan24bText = it },
                    testTag = "tax_input_24b"
                )
                TaxCurrencyInputField(
                    label = "Net Let-Out House Property Income / Loss (negative allowed)",
                    value = letOutHpText,
                    onValueChange = { letOutHpText = it },
                    allowSigned = true,
                    testTag = "tax_input_let_out_hp"
                )
                TaxCurrencyInputField(
                    label = "Listed Equity STCG u/s 111A (20% flat)",
                    value = equityStcgText,
                    onValueChange = { equityStcgText = it },
                    testTag = "tax_input_equity_stcg"
                )
                TaxCurrencyInputField(
                    label = "Listed Equity LTCG u/s 112A (12.5% above ₹1.25L)",
                    value = equityLtcgText,
                    onValueChange = { equityLtcgText = it },
                    testTag = "tax_input_equity_ltcg"
                )
            }
        }

        // 6. Validation Errors Banner (if invalid)
        val combinedErrors = parseErrors + report.validationErrors.map { it.message }
        if (combinedErrors.isNotEmpty() || report.newRegime == null || report.oldRegime == null) {
            val errorBg = if (isDark) SemanticError.copy(alpha = 0.16f) else Color(0xFFFEF2F2)
            val errorTint = if (isDark) SemanticError else SemanticErrorLightInk
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("income_tax_validation_error"),
                cornerRadius = 14.dp,
                backgroundColor = errorBg,
                border = BorderStroke(1.dp, errorTint.copy(alpha = 0.45f))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Warning, contentDescription = "Validation error", tint = errorTint)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Invalid Input Detected",
                            color = errorTint,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        combinedErrors.distinct().forEach { msg ->
                            Text(text = msg, color = TextPrimary, fontSize = 12.sp)
                        }
                    }
                }
            }
        } else {
            val newRes = report.newRegime
            val oldRes = report.oldRegime
            val bestRes = if (report.recommendedRegime == TaxRegimeChoice.NEW) newRes else oldRes
            val bestTaxDouble = bestRes.totalTaxPayable.toDouble()
            val grossPositive = report.grossTotalIncomeDeclared.max(BigDecimal.ZERO).toDouble()
            val netTakeHome = (grossPositive - bestTaxDouble).coerceAtLeast(0.0)

            val standardData = StandardResultData(
                calculatorTitle = "Income Tax Calculator (${report.config.financialYear})",
                category = "Loans & Taxes",
                badgeTitle = report.config.taxYearLabel.uppercase(),
                badgeIcon = Icons.Default.ReceiptLong,
                highlightBadgeText = if (report.taxSavedByRecommended > BigDecimal.ZERO) {
                    "Save ${CurrencyFormatter.formatCompactInr(report.taxSavedByRecommended.toDouble())}"
                } else {
                    "Equal Tax"
                },
                primaryResultLabel = "Recommended Tax Payable (${report.recommendedRegime.label})",
                primaryResultValue = CurrencyFormatter.formatInr(bestRes.totalTaxPayable),
                primaryResultSubValue = "Post-Tax Annual Income: ${CurrencyFormatter.formatInr(netTakeHome)} • Effective Rate: ${CurrencyFormatter.formatPercent(bestRes.effectiveTaxRatePercent)}",
                chartSlices = listOf(
                    ChartSlice("Net Post-Tax Income", netTakeHome.coerceAtLeast(1.0), EmeraldPrimary),
                    ChartSlice("Tax Payable", bestTaxDouble.coerceAtLeast(1.0), Color(0xFFF43F5E)),
                    ChartSlice("Deductions Claimed", bestRes.totalDeductionsApplied.toDouble().coerceAtLeast(1.0), Color(0xFF38BDF8))
                ),
                chartCenterTitle = CurrencyFormatter.formatCompactInr(bestTaxDouble),
                chartCenterSubtitle = report.recommendedRegime.label,
                breakdownItems = listOf(
                    ResultBreakdownItem(
                        label = "New Regime Tax (Default)",
                        value = CurrencyFormatter.formatInr(newRes.totalTaxPayable),
                        color = if (report.recommendedRegime == TaxRegimeChoice.NEW) EmeraldPrimary else TextSecondary,
                        isPrimaryHighlight = report.recommendedRegime == TaxRegimeChoice.NEW
                    ),
                    ResultBreakdownItem(
                        label = "Old Regime Tax (With Deductions)",
                        value = CurrencyFormatter.formatInr(oldRes.totalTaxPayable),
                        color = if (report.recommendedRegime == TaxRegimeChoice.OLD) EmeraldPrimary else TextSecondary,
                        isPrimaryHighlight = report.recommendedRegime == TaxRegimeChoice.OLD
                    ),
                    ResultBreakdownItem(
                        label = "Tax Saved by ${report.recommendedRegime.label}",
                        value = CurrencyFormatter.formatInr(report.taxSavedByRecommended),
                        color = LimeAccent,
                        isPrimaryHighlight = true
                    ),
                    ResultBreakdownItem(
                        label = "Recommended Taxable Income",
                        value = CurrencyFormatter.formatInr(bestRes.totalTaxableIncome),
                        color = SageGreen
                    )
                ),
                metricChips = listOf(
                    ResultMetricChip("Gross Income", CurrencyFormatter.formatCompactInr(grossPositive), Icons.Default.Payments),
                    ResultMetricChip("Std Ded (New)", CurrencyFormatter.formatInr(newRes.standardDeductionApplied), Icons.Default.Shield),
                    ResultMetricChip("Old Deductions", CurrencyFormatter.formatCompactInr(oldRes.totalDeductionsApplied.toDouble()), Icons.Default.Savings),
                    ResultMetricChip("4% Cess", CurrencyFormatter.formatInr(bestRes.cessAmount), Icons.Default.AccountBalance)
                ),
                goalStatement = report.recommendationHeadline,
                planSummaryText = "${report.config.taxYearLabel}: Gross ${CurrencyFormatter.formatInr(grossPositive)}, New Regime ${CurrencyFormatter.formatInr(newRes.totalTaxPayable)}, Old Regime ${CurrencyFormatter.formatInr(oldRes.totalTaxPayable)}, ${report.recommendationHeadline}.",
                additionalNotes = report.notes,
                progressionHeaders = listOf("Tax Component", "Old Regime", "New Regime", "Difference"),
                progressionRows = buildComparisonTableRows(oldRes, newRes),
                showAskAiAction = false
            )

            LaunchedEffect(standardData) {
                onPdfReportDataReady?.invoke(PdfGenerator.mapCalculatorDataToReport(standardData))
            }

            StandardCalculatorResultCard(data = standardData)

            // 7. Recommendation & Break-Even Analysis Card
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("regime_breakeven_card"),
                cornerRadius = 16.dp
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Balance,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Regime Recommendation & Break-Even",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = report.recommendationExplanation,
                        color = TextSecondary,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp
                    )
                }
            }

            // 8. Expandable Detailed Tax Component & Slab Breakdown
            CollapsibleTaxSectionHeader(
                title = "Detailed Slab, 87A, Surcharge & Cess Breakdown",
                isExpanded = showDetailedSlabs,
                onToggle = { showDetailedSlabs = !showDetailedSlabs },
                testTag = "toggle_detailed_slabs"
            )

            AnimatedVisibility(visible = showDetailedSlabs) {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detailed_slab_breakdown_card"),
                    cornerRadius = 16.dp
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        RegimeBreakdownSection("New Regime (${report.config.financialYear})", newRes)
                        HorizontalDivider(color = colorScheme.outlineVariant)
                        RegimeBreakdownSection("Old Regime (${report.config.financialYear})", oldRes)
                    }
                }
            }

            // 9. Tax-Saving Ideas Entry Prompt & Deterministic Layer A Panel
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tax_saving_ideas_card"),
                cornerRadius = 18.dp,
                border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.35f))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = null,
                            tint = TextLimeHighlight,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Want tax-saving ideas according to your income?",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Button(
                        onClick = { showTaxSavingIdeas = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricBlueButton,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("show_tax_saving_ideas_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.TrendingUp,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Show My Tax-Saving Ideas",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (advisoryResult != null) {
                        HorizontalDivider(color = colorScheme.outlineVariant)

                        Text(
                            text = advisoryResult.headline,
                            color = TextLimeHighlight,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.testTag("tax_saving_ideas_headline")
                        )

                        advisoryResult.ideas.forEach { idea ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tax_idea_item_${idea.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = idea.sectionCode,
                                                color = colorScheme.onPrimaryContainer,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        if (idea.estimatedTaxSavingOldRegime > BigDecimal.ZERO || idea.estimatedTaxSavingRecommendedRegime > BigDecimal.ZERO) {
                                            val delta = idea.estimatedTaxSavingRecommendedRegime.max(idea.estimatedTaxSavingOldRegime)
                                            Text(
                                                text = "Up to ${CurrencyFormatter.formatInr(delta)} tax impact",
                                                color = TextGreen,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                style = FinancialFigureStyle
                                            )
                                        }
                                    }
                                    Text(
                                        text = idea.title,
                                        color = TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = idea.eligibilityReason,
                                        color = TextSecondary,
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp
                                    )
                                    if (idea.remainingHeadroom > BigDecimal.ZERO) {
                                        Text(
                                            text = "Available Headroom: ${CurrencyFormatter.formatInr(idea.remainingHeadroom)} • ${idea.applicableRegimeNote}",
                                            color = colorScheme.primary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            lineHeight = 15.sp
                                        )
                                    } else {
                                        Text(
                                            text = idea.applicableRegimeNote,
                                            color = colorScheme.primary,
                                            fontSize = 11.5.sp,
                                            lineHeight = 15.sp
                                        )
                                    }
                                }
                            }
                        }

                        // Layer B Safely Disabled Status Box
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colorScheme.surfaceVariant.copy(alpha = 0.38f),
                            border = BorderStroke(1.dp, colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tax_saving_layer_b_notice")
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "AI explanation disabled",
                                    tint = AmberAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = advisoryResult.layerBStatusNotice,
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                            }
                        }

                        // Statutory & CA Disclaimer
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tax_educational_disclaimer"),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier
                                    .size(14.dp)
                                    .padding(top = 2.dp)
                            )
                            Text(
                                text = advisoryResult.disclaimer,
                                color = TextSecondary,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TaxCurrencyInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    allowSigned: Boolean = false,
    testTag: String
) {
    val colorScheme = MaterialTheme.colorScheme
    OutlinedTextField(
        value = value,
        onValueChange = { incoming ->
            val filtered = incoming.filter { ch ->
                ch.isDigit() || ch == '.' || (allowSigned && ch == '-')
            }
            onValueChange(filtered)
        },
        label = { Text(label, fontSize = 12.sp) },
        prefix = { Text("₹ ", fontWeight = FontWeight.Bold, color = colorScheme.primary) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (allowSigned) KeyboardType.Number else KeyboardType.Decimal
        ),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colorScheme.primary,
            unfocusedBorderColor = colorScheme.outlineVariant
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
private fun CollapsibleTaxSectionHeader(
    title: String,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    testTag: String
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = TextPrimary,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
            contentDescription = if (isExpanded) "Collapse section" else "Expand section",
            tint = colorScheme.primary
        )
    }
}

@Composable
private fun TaxToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = TextSecondary,
            fontSize = 12.5.sp,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = colorScheme.primary
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun RegimeBreakdownSection(
    title: String,
    breakdown: RegimeTaxBreakdown
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = title,
            color = MaterialTheme.colorScheme.primary,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold
        )
        ResultMetricRow("Normal Taxable Income", CurrencyFormatter.formatInr(breakdown.normalTaxableIncome))
        breakdown.slabLines.forEach { line ->
            if (line.taxableAmount > BigDecimal.ZERO) {
                ResultMetricRow("  ${line.slabLabel}", CurrencyFormatter.formatInr(line.taxAmount))
            }
        }
        if (breakdown.rebate87A > BigDecimal.ZERO) {
            ResultMetricRow("Less: Sec 87A Rebate", "-${CurrencyFormatter.formatInr(breakdown.rebate87A)}", TextGreen)
        }
        if (breakdown.rebateMarginalRelief87A > BigDecimal.ZERO) {
            ResultMetricRow("Less: Sec 87A Marginal Relief", "-${CurrencyFormatter.formatInr(breakdown.rebateMarginalRelief87A)}", TextGreen)
        }
        if (breakdown.equityStcgTax > BigDecimal.ZERO) {
            ResultMetricRow("Equity STCG Tax (20% u/s 111A)", CurrencyFormatter.formatInr(breakdown.equityStcgTax))
        }
        if (breakdown.equityLtcgTax > BigDecimal.ZERO) {
            ResultMetricRow("Equity LTCG Tax (12.5% u/s 112A)", CurrencyFormatter.formatInr(breakdown.equityLtcgTax))
        }
        if (breakdown.surchargeAfterRelief > BigDecimal.ZERO) {
            ResultMetricRow("Surcharge (after marginal relief)", CurrencyFormatter.formatInr(breakdown.surchargeAfterRelief))
        }
        ResultMetricRow("Health & Education Cess (4%)", CurrencyFormatter.formatInr(breakdown.cessAmount))
        ResultMetricRow(
            title = "Total Tax Payable",
            value = CurrencyFormatter.formatInr(breakdown.totalTaxPayable),
            valueColor = TextLimeHighlight,
            isBold = true
        )
    }
}

private fun buildComparisonTableRows(
    oldRes: RegimeTaxBreakdown,
    newRes: RegimeTaxBreakdown
): List<List<String>> {
    fun fmt(bd: BigDecimal): String = CurrencyFormatter.formatInr(bd)
    val rows = mutableListOf(
        listOf("Standard Deduction", fmt(oldRes.standardDeductionApplied), fmt(newRes.standardDeductionApplied), fmt(newRes.standardDeductionApplied - oldRes.standardDeductionApplied)),
        listOf("Chapter VI-A & HRA", fmt(oldRes.totalDeductionsApplied - oldRes.standardDeductionApplied), fmt(newRes.totalDeductionsApplied - newRes.standardDeductionApplied), "Old Advantages"),
        listOf("Normal Taxable Income", fmt(oldRes.normalTaxableIncome), fmt(newRes.normalTaxableIncome), fmt(newRes.normalTaxableIncome - oldRes.normalTaxableIncome)),
        listOf("Slab Tax (Pre-Rebate)", fmt(oldRes.normalTaxBeforeRebate), fmt(newRes.normalTaxBeforeRebate), fmt(newRes.normalTaxBeforeRebate - oldRes.normalTaxBeforeRebate)),
        listOf("87A Rebate & Relief", fmt(oldRes.rebate87A + oldRes.rebateMarginalRelief87A), fmt(newRes.rebate87A + newRes.rebateMarginalRelief87A), "Normal Inc."),
        listOf("Equity CG (111A/112A)", fmt(oldRes.equityStcgTax + oldRes.equityLtcgTax), fmt(newRes.equityStcgTax + newRes.equityLtcgTax), "Same Rate"),
        listOf("Surcharge", fmt(oldRes.surchargeAfterRelief), fmt(newRes.surchargeAfterRelief), fmt(newRes.surchargeAfterRelief - oldRes.surchargeAfterRelief)),
        listOf("4% Health & Ed. Cess", fmt(oldRes.cessAmount), fmt(newRes.cessAmount), fmt(newRes.cessAmount - oldRes.cessAmount)),
        listOf("Total Tax Payable", fmt(oldRes.totalTaxPayable), fmt(newRes.totalTaxPayable), fmt((oldRes.totalTaxPayable - newRes.totalTaxPayable).abs()))
    )
    return rows
}
