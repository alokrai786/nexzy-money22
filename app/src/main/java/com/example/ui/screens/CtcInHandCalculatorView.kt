package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AppDatabase
import com.example.data.repository.SavedCalculationPlanRepository
import com.example.domain.calculator.CtcInHandDomainCalculator
import com.example.domain.calculator.CtcInHandInputs
import com.example.domain.calculator.ProfessionalTaxState
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.CurrencyFormatter
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import com.example.model.SalaryHikeResult
import com.example.utils.FinancialCalculators
import kotlin.math.roundToInt
import java.math.BigDecimal
import java.math.RoundingMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CtcInHandCalculatorView(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val database = remember { AppDatabase.getInstance(context) }
    val planRepository = remember { SavedCalculationPlanRepository(database.savedCalculationPlanDao()) }

    // Input States
    var selectedFinancialYear by remember { mutableStateOf("FY 2025-26") }
    var ctcText by remember { mutableStateOf("1200000") } // ₹12 Lakhs default
    var basicPercentText by remember { mutableStateOf("40") }
    var variablePercentText by remember { mutableStateOf("10") }
    var isEmployerPfEnabled by remember { mutableStateOf(true) }
    var isPfWageCeilingEnabled by remember { mutableStateOf(false) }
    var isGratuityEnabled by remember { mutableStateOf(true) }
    var isNewRegime by remember { mutableStateOf(true) }
    var selectedPtState by remember { mutableStateOf(ProfessionalTaxState.MAHARASHTRA) }

    // Old Regime Specific Inputs
    var monthlyRentText by remember { mutableStateOf("20000") }
    var isMetroCity by remember { mutableStateOf(true) }
    var deduction80CText by remember { mutableStateOf("150000") }
    var deduction80DText by remember { mutableStateOf("25000") }

    // Dropdown state for PT
    var ptMenuExpanded by remember { mutableStateOf(false) }

    // Validation
    val ctcVal = ctcText.toBigDecimalOrNull()
    val basicPercentVal = basicPercentText.toBigDecimalOrNull()
    val variablePercentVal = variablePercentText.toBigDecimalOrNull()

    val ctcError = when {
        ctcText.isBlank() -> "CTC cannot be empty"
        ctcVal == null || ctcVal <= BigDecimal.ZERO -> "CTC must be greater than zero"
        ctcVal > BigDecimal("1000000000") -> "CTC exceeds realistic limit"
        else -> null
    }

    val basicError = when {
        basicPercentText.isBlank() -> "Basic % cannot be empty"
        basicPercentVal == null || basicPercentVal < BigDecimal("20") || basicPercentVal > BigDecimal("80") -> "Basic % must be between 20% and 80%"
        else -> null
    }

    val variableError = when {
        variablePercentText.isBlank() -> "Variable % cannot be empty"
        variablePercentVal == null || variablePercentVal < BigDecimal.ZERO || variablePercentVal > BigDecimal("50") -> "Variable pay cannot exceed 50%"
        else -> null
    }

    val isValid = ctcError == null && basicError == null && variableError == null

    val safeCtc = ctcVal ?: BigDecimal("1200000")
    val safeBasicPercent = basicPercentVal ?: BigDecimal("40.0")
    val safeVariablePercent = variablePercentVal ?: BigDecimal("10.0")
    val safeRent = monthlyRentText.toBigDecimalOrNull() ?: BigDecimal.ZERO
    val safe80C = deduction80CText.toBigDecimalOrNull() ?: BigDecimal.ZERO
    val safe80D = deduction80DText.toBigDecimalOrNull() ?: BigDecimal.ZERO

    val result = remember(
        safeCtc, safeBasicPercent, safeVariablePercent, isEmployerPfEnabled,
        isPfWageCeilingEnabled, isGratuityEnabled, isNewRegime, selectedPtState,
        safeRent, isMetroCity, safe80C, safe80D, isValid, selectedFinancialYear
    ) {
        CtcInHandDomainCalculator.calculate(
            CtcInHandInputs(
                annualCtc = if (isValid) safeCtc else BigDecimal("1200000"),
                basicSalaryPercent = safeBasicPercent,
                variablePayPercent = safeVariablePercent,
                isEmployerPfEnabled = isEmployerPfEnabled,
                isPfWageCeilingEnabled = isPfWageCeilingEnabled,
                isGratuityEnabled = isGratuityEnabled,
                isNewTaxRegime = isNewRegime,
                professionalTaxState = selectedPtState,
                monthlyRentPaid = safeRent,
                isMetroCity = isMetroCity,
                deduction80C = safe80C,
                deduction80D = safe80D,
                financialYear = selectedFinancialYear
            )
        )
    }

    var calculationMode by remember { mutableIntStateOf(0) } // 0: CTC to In-Hand, 1: Salary Hike
    var hikeCtc by remember { mutableStateOf(1_200_000.0) }
    var hikePercent by remember { mutableStateOf(15.0) }

    val hikeResult: SalaryHikeResult = remember(hikeCtc, hikePercent) {
        FinancialCalculators.calculateSalaryHike(hikeCtc, hikePercent)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("ctc_inhand_calculator_view"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Mode Selector: CTC to In-Hand vs Salary Hike
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0x1A10B981))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("CTC to In-Hand", "Salary Hike / Appraisal").forEachIndexed { index, title ->
                val isSelected = calculationMode == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) EmeraldPrimary else Color.Transparent)
                        .clickable { calculationMode = index }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        color = if (isSelected) Color.Black else TextSecondary,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 12.5.sp
                    )
                }
            }
        }

        if (calculationMode == 1) {
            // Salary Hike Mode
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 16.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Salary Appraisal & Increment Estimator",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )

                    CalculatorSliderField(
                        label = "Current Annual CTC",
                        valueText = CurrencyFormatter.formatInr(hikeCtc),
                        currentValue = hikeCtc.toFloat(),
                        valueRange = 300_000f..5_000_000f,
                        steps = 47,
                        onValueChange = { hikeCtc = it.toDouble() }
                    )

                    CalculatorSliderField(
                        label = "Appraisal / Hike Percentage",
                        valueText = "${hikePercent.roundToInt()}%",
                        currentValue = hikePercent.toFloat(),
                        valueRange = 1f..80f,
                        steps = 79,
                        onValueChange = { hikePercent = it.toDouble() }
                    )
                }
            }

            val hikeSlices = remember(hikeCtc, hikeResult.annualIncrement) {
                listOf(
                    ChartSlice("Base CTC", hikeCtc, Color(0xFF64748B)),
                    ChartSlice("Annual Hike", hikeResult.annualIncrement, EmeraldPrimary)
                )
            }

            val standardHikeData = StandardResultData(
                calculatorTitle = "Salary Hike & Increment Calculator",
                calculatorCategory = "Career & Income",
                description = "Calculate new annual CTC and revised monthly in-hand take-home after your salary appraisal.",
                primaryResultLabel = "New Annual CTC",
                primaryResultValue = CurrencyFormatter.formatInr(hikeResult.newCtc),
                donutSlices = hikeSlices,
                donutCenterTitle = "+${hikePercent.roundToInt()}%",
                donutCenterSubtitle = "Hike",
                breakdownItems = listOf(
                    ResultBreakdownItem("New Annual CTC", CurrencyFormatter.formatInr(hikeResult.newCtc), TextPrimary, isPrimaryHighlight = true),
                    ResultBreakdownItem("Annual Increment Bump", "+${CurrencyFormatter.formatInr(hikeResult.annualIncrement)}", EmeraldPrimary, isPrimaryHighlight = true),
                    ResultBreakdownItem("Revised Approx Monthly In-Hand", "${CurrencyFormatter.formatInr(hikeResult.approxNewMonthlyInHand)}/mo", LimeAccent, isPrimaryHighlight = true),
                    ResultBreakdownItem("Monthly Take-Home Increment", "+${CurrencyFormatter.formatInr(hikeResult.monthlyIncrement)}/mo", SageGreen),
                    ResultBreakdownItem("Current Monthly In-Hand", "${CurrencyFormatter.formatInr(hikeResult.approxCurrentMonthlyInHand)}/mo", TextMuted)
                ),
                metricChips = listOf(
                    ResultMetricChip("Hike %", "${hikePercent.roundToInt()}%", Icons.Default.TrendingUp),
                    ResultMetricChip("Annual Bump", "+${CurrencyFormatter.formatCompactInr(hikeResult.annualIncrement)}", Icons.Default.Payments),
                    ResultMetricChip("Monthly Bump", "+${CurrencyFormatter.formatCompactInr(hikeResult.monthlyIncrement)}/mo", Icons.Default.FlashOn),
                    ResultMetricChip("New In-Hand", "${CurrencyFormatter.formatCompactInr(hikeResult.approxNewMonthlyInHand)}/mo", Icons.Default.AccountBalance)
                ),
                goalStatement = "${hikePercent.roundToInt()}% hike increases CTC to ${CurrencyFormatter.formatInr(hikeResult.newCtc)} with +${CurrencyFormatter.formatInr(hikeResult.monthlyIncrement)}/mo more in-hand.",
                planSummaryText = "Current CTC: ${CurrencyFormatter.formatInr(hikeCtc)}, Hike: ${hikePercent.roundToInt()}%, New CTC: ${CurrencyFormatter.formatInr(hikeResult.newCtc)}, Annual Increment: ${CurrencyFormatter.formatInr(hikeResult.annualIncrement)}, New Monthly In-Hand: ${CurrencyFormatter.formatInr(hikeResult.approxNewMonthlyInHand)}/mo.",
                additionalNotes = listOf(
                    "Take-home is calculated assuming standard EPF deduction and applicable income tax slabs.",
                    "Bonus and variable pay payouts are usually disbursed quarterly or annually."
                )
            )

            StandardCalculatorResultCard(data = standardHikeData)
        } else {
            // Inputs Glass Card
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 16.dp
            ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "CTC & Salary Package Breakdown",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )

                // Input 1: Annual CTC
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Annual Cost to Company (CTC)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondary
                        )
                        Text(
                            text = CurrencyFormatter.formatInr(safeCtc),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldLight
                        )
                    }

                    OutlinedTextField(
                        value = ctcText,
                        onValueChange = { ctcText = it.filter { char -> char.isDigit() } },
                        prefix = { Text("₹ ", color = EmeraldPrimary, fontWeight = FontWeight.Bold) },
                        isError = ctcError != null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_ctc_amount"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    InWordsAmountHint(amount = safeCtc)

                    if (ctcError != null) {
                        Text(ctcError, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "₹6 Lakh" to "600000",
                            "₹10 Lakh" to "1000000",
                            "₹15 Lakh" to "1500000",
                            "₹25 Lakh" to "2500000",
                            "₹40 Lakh" to "4000000",
                            "₹60 Lakh" to "6000000"
                        ).forEach { (label, amt) ->
                            AssistChip(
                                onClick = { ctcText = amt },
                                label = { Text(label, fontSize = 11.sp) }
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Input 2: Basic Salary % and Variable Pay %
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Basic Salary (% of CTC)", fontSize = 12.sp, color = TextSecondary)
                        OutlinedTextField(
                            value = basicPercentText,
                            onValueChange = { basicPercentText = it },
                            suffix = { Text("%") },
                            isError = basicError != null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("input_basic_percent")
                        )
                        if (basicError != null) {
                            Text(basicError, color = MaterialTheme.colorScheme.error, fontSize = 10.sp)
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Variable Bonus (% of CTC)", fontSize = 12.sp, color = TextSecondary)
                        OutlinedTextField(
                            value = variablePercentText,
                            onValueChange = { variablePercentText = it },
                            suffix = { Text("%") },
                            isError = variableError != null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("input_variable_percent")
                        )
                        if (variableError != null) {
                            Text(variableError, color = MaterialTheme.colorScheme.error, fontSize = 10.sp)
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Toggles: Employer PF & Gratuity
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Employer PF Contribution (12% of Basic)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        Text("Part of standard CTC structure", fontSize = 11.sp, color = TextSecondary)
                    }
                    Switch(
                        checked = isEmployerPfEnabled,
                        onCheckedChange = { isEmployerPfEnabled = it },
                        modifier = Modifier.testTag("switch_employer_pf")
                    )
                }

                // Wage ceiling checkbox
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isPfWageCeilingEnabled,
                        onCheckedChange = { isPfWageCeilingEnabled = it },
                        modifier = Modifier.testTag("checkbox_pf_ceiling")
                    )
                    Text(
                        text = "Cap PF at statutory ₹15,000 wage ceiling (₹1,800/mo)",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Gratuity Component (4.81% of Basic)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        Text("Company reserve for eventual retirement payout", fontSize = 11.sp, color = TextSecondary)
                    }
                    Switch(
                        checked = isGratuityEnabled,
                        onCheckedChange = { isGratuityEnabled = it },
                        modifier = Modifier.testTag("switch_gratuity")
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Tax Year Selector (Notified Income-tax Act, 2025)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Tax Year", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedFinancialYear == "FY 2025-26",
                            onClick = { selectedFinancialYear = "FY 2025-26" },
                            label = { Text("Tax Year 2025-26 (FY 2025-26)", fontSize = 12.sp) },
                            leadingIcon = { if (selectedFinancialYear == "FY 2025-26") Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) },
                            modifier = Modifier.weight(1f).testTag("chip_fy_2025_26")
                        )
                        FilterChip(
                            selected = selectedFinancialYear == "FY 2026-27",
                            onClick = { selectedFinancialYear = "FY 2026-27" },
                            label = { Text("Tax Year 2026-27 (FY 2026-27)", fontSize = 12.sp) },
                            leadingIcon = { if (selectedFinancialYear == "FY 2026-27") Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) },
                            modifier = Modifier.weight(1f).testTag("chip_fy_2026_27")
                        )
                    }
                }

                // Tax Regime Selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Income Tax Regime", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = isNewRegime,
                            onClick = { isNewRegime = true },
                            label = { Text("New Regime ($selectedFinancialYear)", fontSize = 12.sp) },
                            leadingIcon = { if (isNewRegime) Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) },
                            modifier = Modifier.weight(1f).testTag("chip_new_regime")
                        )
                        FilterChip(
                            selected = !isNewRegime,
                            onClick = { isNewRegime = false },
                            label = { Text("Old Regime (HRA & 80C)", fontSize = 12.sp) },
                            leadingIcon = { if (!isNewRegime) Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) },
                            modifier = Modifier.weight(1f).testTag("chip_old_regime")
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isNewRegime)
                                "Note: Slabs 0-4L (0%), 4-8L (5%), 8-12L (10%), 12-16L (15%), 16-20L (20%), 20-24L (25%), >24L (30%) with ₹12L Sec 87A rebate and ₹75,000 standard deduction."
                            else
                                "Note: Old Tax Regime allows claiming HRA, Section 80C (up to ₹1.5L), and 80D with ₹50,000 standard deduction.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(10.dp),
                            lineHeight = 15.sp
                        )
                    }
                }

                // If Old Regime, show HRA & 80C fields
                AnimatedVisibility(visible = !isNewRegime) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Monthly Rent Paid (₹)", fontSize = 12.sp, color = TextSecondary)
                                OutlinedTextField(
                                    value = monthlyRentText,
                                    onValueChange = { monthlyRentText = it.filter { c -> c.isDigit() } },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("input_rent_paid")
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Sec 80C Investment (₹)", fontSize = 12.sp, color = TextSecondary)
                                OutlinedTextField(
                                    value = deduction80CText,
                                    onValueChange = { deduction80CText = it.filter { c -> c.isDigit() } },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("input_80c")
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isMetroCity,
                                onCheckedChange = { isMetroCity = it },
                                modifier = Modifier.testTag("checkbox_metro")
                            )
                            Text(
                                text = "Living in Metro City (Delhi, Mumbai, Kolkata, Chennai for 50% HRA cap)",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Professional Tax State Dropdown
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Professional Tax State", fontSize = 12.sp, color = TextSecondary)
                    ExposedDropdownMenuBox(
                        expanded = ptMenuExpanded,
                        onExpandedChange = { ptMenuExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = selectedPtState.displayName,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = ptMenuExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                                .testTag("dropdown_pt_state"),
                            shape = RoundedCornerShape(10.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = ptMenuExpanded,
                            onDismissRequest = { ptMenuExpanded = false }
                        ) {
                            ProfessionalTaxState.entries.forEach { state ->
                                DropdownMenuItem(
                                    text = { Text(state.displayName, fontSize = 13.sp) },
                                    onClick = {
                                        selectedPtState = state
                                        ptMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Results Presentation Card
        val mutedTextColor = TextMuted
        val standardData = remember(result, mutedTextColor) {
            val chartSlices = listOf(
                ChartSlice("Monthly In-Hand Take Home", result.monthlyInHand.toDouble() * 12, EmeraldPrimary),
                ChartSlice("Income Tax TDS", result.annualTds.toDouble(), Color(0xFFF43F5E)),
                ChartSlice("Employee PF Contribution", result.monthlyEmployeePf.toDouble() * 12, Color(0xFF38BDF8)),
                ChartSlice("Employer PF (in CTC)", result.monthlyEmployerPf.toDouble() * 12, BlueAccent),
                ChartSlice("Gratuity Reserve", result.monthlyGratuity.toDouble() * 12, Color(0xFFFBBF24)),
                ChartSlice("Variable Bonus", result.annualVariablePay.toDouble(), ElectricBlue)
            ).filter { it.value > 0 }

            val taxWithoutVariable = if (result.annualVariablePay > BigDecimal.ZERO) {
                val taxableBase = result.taxableIncome.subtract(result.annualVariablePay).max(BigDecimal.ZERO)
                CtcInHandDomainCalculator.computeTax(taxableBase, isNewRegime)
            } else result.annualTds
            val estimatedTdsOnVariable = result.annualTds.subtract(taxWithoutVariable).max(BigDecimal.ZERO)

            val breakdown = listOf(
                ResultBreakdownItem("Monthly Regular In-Hand", "${CurrencyFormatter.formatInr(result.monthlyInHand)} / mo", EmeraldPrimary, isPrimaryHighlight = true),
                ResultBreakdownItem("Annual Regular In-Hand (12 Months)", CurrencyFormatter.formatInr(result.annualInHand), EmeraldLight, isPrimaryHighlight = true),
                ResultBreakdownItem("Annual Variable Pay (Separate Payout)", CurrencyFormatter.formatInr(result.annualVariablePay), ElectricBlueLight, isPrimaryHighlight = true),
                ResultBreakdownItem("Estimated TDS on Variable Pay", "- ${CurrencyFormatter.formatInr(estimatedTdsOnVariable)}", Color(0xFFFB7185)),
                ResultBreakdownItem("Total Annual Take-Home (Fixed + Variable)", CurrencyFormatter.formatInr(result.totalAnnualTakeHome), BlueAccent, isPrimaryHighlight = true),
                ResultBreakdownItem("Gross Monthly Fixed Salary", CurrencyFormatter.formatInr(result.grossMonthlySalary), ElectricBlueLight),
                ResultBreakdownItem("Employee PF (Deducted Monthly)", "- ${CurrencyFormatter.formatInr(result.monthlyEmployeePf)}", Color(0xFF94A3B8)),
                ResultBreakdownItem("Monthly TDS (Income Tax / 12)", "- ${CurrencyFormatter.formatInr(result.monthlyTds)}", Color(0xFFF43F5E), isPrimaryHighlight = true),
                ResultBreakdownItem("Professional Tax", "- ${CurrencyFormatter.formatInr(result.monthlyProfessionalTax)}", mutedTextColor),
                ResultBreakdownItem("Employer PF (Part of CTC)", CurrencyFormatter.formatInr(result.monthlyEmployerPf) + " / mo", Color(0xFF64748B)),
                ResultBreakdownItem("Gratuity Provision (Part of CTC)", CurrencyFormatter.formatInr(result.monthlyGratuity) + " / mo", Color(0xFFFBBF24)),
                ResultBreakdownItem("Taxable Income (Gross - Deductions)", CurrencyFormatter.formatInr(result.taxableIncome), EmeraldLight)
            )

            val chips = listOf(
                ResultMetricChip("In-Hand", "${CurrencyFormatter.formatCompactInr(result.monthlyInHand)}/mo", Icons.Default.Payments),
                ResultMetricChip("Monthly TDS", CurrencyFormatter.formatCompactInr(result.monthlyTds), Icons.Default.ReceiptLong),
                ResultMetricChip("Annual Tax", CurrencyFormatter.formatCompactInr(result.annualTds), Icons.Default.AccountBalance),
                ResultMetricChip("Taxable", CurrencyFormatter.formatCompactInr(result.taxableIncome), Icons.Default.Calculate)
            )

            StandardResultData(
                calculatorTitle = "CTC to In-Hand Salary Calculator",
                category = "Career & Planning",
                badgeTitle = "SALARY STRUCTURE BREAKDOWN",
                badgeIcon = Icons.Default.Payments,
                highlightBadgeText = "${String.format(java.util.Locale.US, "%.1f", if (result.annualCtc > BigDecimal.ZERO) result.totalAnnualTakeHome.divide(result.annualCtc, 4, RoundingMode.HALF_UP).toDouble() * 100 else 0.0)}% In-Hand Ratio",
                primaryResultLabel = "Estimated Monthly In-Hand Salary",
                primaryResultValue = "${CurrencyFormatter.formatInr(result.monthlyInHand)} / mo",
                primaryResultSubValue = "Total Take-Home: ${CurrencyFormatter.formatInr(result.totalAnnualTakeHome)} (incl. ₹${CurrencyFormatter.formatCompactInr(result.annualVariablePay)} variable) | Taxable: ${CurrencyFormatter.formatInr(result.taxableIncome)}",
                breakdownItems = breakdown,
                chartSlices = chartSlices,
                chartCenterTitle = CurrencyFormatter.formatCompactInr(result.monthlyInHand),
                chartCenterSubtitle = "Monthly In-Hand",
                metricChips = chips,
                goalStatement = "Convert annual CTC of ${CurrencyFormatter.formatInr(result.annualCtc)} to regular monthly in-hand of ${CurrencyFormatter.formatInr(result.monthlyInHand)} plus annual variable payout of ${CurrencyFormatter.formatInr(result.annualVariablePay)}.",
                planSummaryText = "Annual CTC: ${CurrencyFormatter.formatInr(result.annualCtc)}, Monthly Take-Home: ${CurrencyFormatter.formatInr(result.monthlyInHand)}, Annual Variable: ${CurrencyFormatter.formatInr(result.annualVariablePay)}, Annual TDS: ${CurrencyFormatter.formatInr(result.annualTds)}.",
                additionalNotes = listOf(
                    "Income-tax Act, 2025: Calculated pursuant to notified provisions (salary standard deduction ₹75,000, revised tax slabs, chapter deductions, and statutory rebate).",
                    "Estimated TDS on Variable Pay: Variable bonus (${CurrencyFormatter.formatInr(result.annualVariablePay)}) is taxable (Estimated TDS: ${CurrencyFormatter.formatInr(estimatedTdsOnVariable)}) and shown as a separate annual payout in take-home summary.",
                    "Provident Fund: Employee & Employer contribute 12% of basic pay to EPFO."
                )
            )
        }

        StandardCalculatorResultCard(
            data = standardData,
            modifier = Modifier.testTag("ctc_inhand_result_card")
        )

        // Dynamic Tax Slab Breakdown Card
        val dynamicSlabs = remember(result.taxableIncome, isNewRegime) {
            CtcInHandDomainCalculator.computeTaxSlabBreakdown(result.taxableIncome, isNewRegime)
        }

        val slabCardScheme = MaterialTheme.colorScheme
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tax_slab_breakdown_card"),
            cornerRadius = 16.dp,
            border = BorderStroke(1.dp, slabCardScheme.outlineVariant)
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
                    Text(
                        text = "Statutory Tax Slabs ($selectedFinancialYear)",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = slabCardScheme.primary
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isNewRegime) EmeraldSecondaryLight.copy(alpha = 0.16f) else AmberAccent.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = if (isNewRegime) "NEW REGIME" else "OLD REGIME",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isNewRegime) TextGreen else TextGold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    text = "Taxable Income: ${CurrencyFormatter.formatInr(result.taxableIncome)}  |  Total Deductions: ${CurrencyFormatter.formatInr(result.totalDeductions)}",
                    fontSize = 11.sp,
                    color = TextSecondary
                )

                HorizontalDivider(color = slabCardScheme.outlineVariant)

                // Slab headers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Income Slab", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary, modifier = Modifier.weight(1.8f))
                    Text("Taxable", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary, modifier = Modifier.weight(1.2f))
                    Text("Rate", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary, modifier = Modifier.weight(0.8f))
                    Text("Tax (₹)", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary, modifier = Modifier.weight(1.2f))
                }

                dynamicSlabs.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(item.slabLabel, fontSize = 11.sp, color = TextPrimary, modifier = Modifier.weight(1.8f))
                        Text(CurrencyFormatter.formatCompactInr(item.slabTaxableAmount), fontSize = 11.sp, color = TextSecondary, style = FinancialFigureStyle, modifier = Modifier.weight(1.2f))
                        Text("${item.taxRatePercent}%", fontSize = 11.sp, color = if (item.taxRatePercent > BigDecimal.ZERO) SemanticError else TextMuted, modifier = Modifier.weight(0.8f))
                        Text(CurrencyFormatter.formatInr(item.taxCalculated), fontSize = 11.sp, fontWeight = FontWeight.Medium, color = TextPrimary, style = FinancialFigureStyle, modifier = Modifier.weight(1.2f))
                    }
                }

                HorizontalDivider(color = slabCardScheme.outlineVariant)

                if (isNewRegime && result.taxableIncome <= BigDecimal("1200000") && result.taxableIncome > BigDecimal.ZERO) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = EmeraldSecondaryLight.copy(alpha = 0.16f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "✓ Section 87A Full Rebate: ₹0 Tax Payable for Taxable Income up to ₹12,00,000 under $selectedFinancialYear.",
                            fontSize = 11.sp,
                            color = TextGreen,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Total Annual Tax Payable (incl. 4% cess):", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text(
                        text = CurrencyFormatter.formatInr(result.annualTds),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (result.annualTds > BigDecimal.ZERO) SemanticError else TextGreen,
                        style = FinancialFigureStyle
                    )
                }
            }
        }

        // Save Scenario Button
        Button(
            onClick = {
                coroutineScope.launch {
                    val summaryText = "CTC ${CurrencyFormatter.formatInr(result.annualCtc)} -> Monthly Take-Home: ${CurrencyFormatter.formatInr(result.monthlyInHand)}, Monthly TDS: ${CurrencyFormatter.formatInr(result.monthlyTds)}"
                    planRepository.saveGenericPlan(
                        planType = "CTC_INHAND",
                        title = "CTC Salary Plan (${CurrencyFormatter.formatCompactInr(result.annualCtc)})",
                        userNotes = "Monthly In-Hand: ${CurrencyFormatter.formatInr(result.monthlyInHand)}, Tax Regime: ${if (isNewRegime) "New" else "Old"}",
                        rawResultJson = summaryText
                    )
                    Toast.makeText(context, "Saved CTC calculation to History!", Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("btn_save_ctc_scenario"),
            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlueButton, contentColor = Color.White),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.BookmarkBorder, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Save Scenario to History", fontWeight = FontWeight.Bold)
        }

        // How This Is Calculated Card
        HowItIsCalculatedCard(
            formulaTitle = "CTC to Take-Home Conversion Formulas",
            formulaExpression = "Gross Monthly = (CTC - Variable - Employer PF - Gratuity) / 12\nMonthly In-Hand = Gross Monthly - Employee PF - PT - Monthly TDS",
            workedExampleTitle = "Worked Example (₹12 Lakh CTC)",
            workedExampleDetails = listOf(
                "Annual CTC = ₹12,00,000",
                "Basic Salary (40%) = ₹4,80,000/yr (₹40,000/mo)",
                "Variable Pay (10%) = ₹1,20,000/yr (held for annual/quarterly payout)",
                "Employer PF (12% of Basic) = ₹57,600/yr (₹4,800/mo)",
                "Gratuity (4.81% of Basic) = ₹23,088/yr (₹1,924/mo)",
                "Gross Annual = ₹12,00,000 - ₹1,20,000 - ₹57,600 - ₹23,088 = ₹9,99,312 (₹83,276/mo)",
                "Employee PF = ₹4,800/mo, Professional Tax = ₹200/mo",
                "Monthly TDS under New Regime (₹75k std deduction) ≈ ₹4,510/mo",
                "Monthly In-Hand = ₹83,276 - ₹4,800 - ₹200 - ₹4,510 ≈ ₹73,766 / month"
            )
        )

        // Standard Disclaimer
        EducationalDisclaimerCard()
        }
    }
}
