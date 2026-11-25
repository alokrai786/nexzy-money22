package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GoldLoanCalculationInput
import com.example.model.GoldLoanRepaymentType
import com.example.model.GoldPurity
import com.example.ui.components.ChartSlice
import com.example.ui.components.GlassCard
import com.example.ui.components.ResultBreakdownItem
import com.example.ui.components.ResultMetricChip
import com.example.ui.components.StandardCalculatorResultCard
import com.example.ui.components.StandardResultData
import com.example.ui.theme.*
import com.example.utils.CurrencyFormatter
import com.example.utils.GoldLoanCalculator
import com.example.utils.GoldRateAndJewelleryCalculator
import com.example.utils.NexzyRemoteConfig
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoldLoanCalculatorView(
    modifier: Modifier = Modifier
) {
    // 1. Collateral Purity & Weights
    var selectedPurity by remember { mutableStateOf(GoldPurity.K22) }
    var grossWeightText by remember { mutableStateOf("50") } // 50 grams
    var stoneDeductionText by remember { mutableStateOf("3") } // 3 grams of stones/enamel
    val grossWeight = grossWeightText.toDoubleOrNull() ?: 50.0
    val stoneDeduction = stoneDeductionText.toDoubleOrNull() ?: 3.0

    // Reference Rate (IBJA 30-day average)
    var referenceRateText by remember { mutableStateOf("7225") }
    val referenceRate = referenceRateText.toDoubleOrNull() ?: 7225.0

    // 2. LTV & Loan Selection
    var selectedLtvPercent by remember { mutableStateOf(75.0) } // Max RBI 75%
    var desiredLoanText by remember { mutableStateOf("250000") } // ₹2.5 Lakhs
    val desiredLoan = desiredLoanText.toDoubleOrNull() ?: 250000.0

    // 3. Interest Rate & Tenure
    var interestRateText by remember { mutableStateOf("9.5") } // 9.5% p.a.
    val interestRate = interestRateText.toDoubleOrNull() ?: 9.5

    var selectedTenureMonths by remember { mutableStateOf(12) } // 12 months
    var selectedRepaymentType by remember { mutableStateOf(GoldLoanRepaymentType.REGULAR_EMI) }
    var processingFeePctText by remember { mutableStateOf("0.5") }
    val processingFeePct = processingFeePctText.toDoubleOrNull() ?: 0.5

    // 4. Lender Comparison Mode
    var enableLenderComparison by remember { mutableStateOf(false) }
    var lenderBName by remember { mutableStateOf("NBFC Lender") }
    var lenderBRateText by remember { mutableStateOf("11.5") }
    var lenderBLtvText by remember { mutableStateOf("75") }

    // Calculation Engine
    val calculationInput = remember(
        selectedPurity, grossWeight, stoneDeduction, referenceRate, selectedLtvPercent,
        desiredLoan, interestRate, selectedTenureMonths, selectedRepaymentType, processingFeePct
    ) {
        GoldLoanCalculationInput(
            purity = selectedPurity,
            grossWeightGrams = grossWeight,
            stoneDeductionGrams = stoneDeduction,
            referenceGoldRatePerGram = referenceRate,
            ltvPercent = selectedLtvPercent,
            desiredLoanAmount = desiredLoan,
            annualInterestRatePercent = interestRate,
            tenureMonths = selectedTenureMonths,
            repaymentType = selectedRepaymentType,
            processingFeePercent = processingFeePct
        )
    }

    val result = remember(calculationInput) {
        GoldLoanCalculator.calculateGoldLoan(calculationInput)
    }

    val lenderComparison = remember(
        enableLenderComparison, calculationInput, lenderBName, lenderBRateText, lenderBLtvText
    ) {
        if (!enableLenderComparison) null
        else {
            val inputB = calculationInput.copy(
                annualInterestRatePercent = lenderBRateText.toDoubleOrNull() ?: 11.5,
                ltvPercent = (lenderBLtvText.toDoubleOrNull() ?: 75.0).coerceAtMost(75.0)
            )
            GoldLoanCalculator.compareLenderScenarios(
                lenderAName = "PSU Bank Scheme",
                inputA = calculationInput,
                lenderBName = lenderBName,
                inputB = inputB
            )
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // A. Gold Collateral Assessment Card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFBBF24).copy(alpha = 0.4f))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0x33FBBF24)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Diamond,
                                contentDescription = null,
                                tint = Color(0xFFFBBF24),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Collateral Purity & Valuation",
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Net Gold Weight Basis (Excl. Stones)",
                                color = TextMuted,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x3310B981))
                            .border(1.dp, GlassBorderEmerald, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Net: ${"%.1f".format(result.netGoldWeightGrams)}g Gold",
                            color = LimeAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Purity Chips
                Text(text = "Ornament Purity:", color = TextMuted, fontSize = 11.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(GoldPurity.K22, GoldPurity.K24, GoldPurity.K18).forEach { purity ->
                        val isSelected = purity == selectedPurity
                        Surface(
                            onClick = { selectedPurity = purity },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) Color(0xFFFBBF24) else Color(0x14FFFFFF),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isSelected) Color(0xFFF59E0B) else Color(0x22FFFFFF)
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = purity.displayName.take(12),
                                modifier = Modifier.padding(vertical = 8.dp),
                                color = if (isSelected) Color(0xFF1E1B4B) else TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }

                // Weight Inputs Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = grossWeightText,
                        onValueChange = { grossWeightText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Gross Weight (g)") },
                        trailingIcon = { Text("grams", color = TextMuted, fontSize = 10.sp) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("gold_loan_gross_weight"),
                        shape = RoundedCornerShape(10.dp)
                    )

                    OutlinedTextField(
                        value = stoneDeductionText,
                        onValueChange = { stoneDeductionText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Stone Deduction (g)") },
                        trailingIcon = { Text("stones", color = TextMuted, fontSize = 10.sp) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    )
                }

                // Reference Rate per gram
                OutlinedTextField(
                    value = referenceRateText,
                    onValueChange = { referenceRateText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Benchmark 22K Gold Rate (₹/gram)") },
                    leadingIcon = { Text("₹", color = Color(0xFFFBBF24), fontWeight = FontWeight.Bold) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )

                // Collateral Valuation Hero Strip
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0x1FFBBF24),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x44FBBF24)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Collateral Market Valuation", color = TextMuted, fontSize = 11.sp)
                            Text(
                                text = CurrencyFormatter.formatInr(result.collateralValuation),
                                color = Color(0xFFFBBF24),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("RBI Max 75% Eligible Loan", color = TextMuted, fontSize = 11.sp)
                            Text(
                                text = CurrencyFormatter.formatInr(result.maxEligibleLoanAmount),
                                color = LimeAccent,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }
        }

        // B. Loan Terms, RBI LTV & Repayment Scheme Card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Loan Structure & RBI LTV Ceiling",
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )

                // LTV Selector Chips (up to 75% RBI cap)
                Text(
                    text = "LTV (Loan to Value): ${selectedLtvPercent.toInt()}% (RBI Max Cap: 75%)",
                    color = LimeAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(50.0, 60.0, 65.0, 70.0, 75.0).forEach { ltv ->
                        val isSelected = ltv == selectedLtvPercent
                        Surface(
                            onClick = { selectedLtvPercent = ltv },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) EmeraldPrimary else Color(0x14FFFFFF),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isSelected) LimeAccent else Color(0x22FFFFFF)
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "${ltv.toInt()}%",
                                modifier = Modifier.padding(vertical = 6.dp),
                                color = if (isSelected) Color(0xFF032219) else TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }

                // Desired Loan Amount
                OutlinedTextField(
                    value = desiredLoanText,
                    onValueChange = { desiredLoanText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Desired Loan Amount (Up to Max Eligible)") },
                    leadingIcon = { Text("₹", color = LimeAccent, fontWeight = FontWeight.Bold) },
                    trailingIcon = {
                        TextButton(onClick = { desiredLoanText = result.maxEligibleLoanAmount.toInt().toString() }) {
                            Text("MAX", color = LimeAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("desired_gold_loan_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                // Repayment Method Tabs
                Text(text = "Repayment Scheme:", color = TextMuted, fontSize = 11.sp)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    GoldLoanRepaymentType.entries.forEach { scheme ->
                        val isSelected = scheme == selectedRepaymentType
                        Surface(
                            onClick = { selectedRepaymentType = scheme },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) Color(0x2210B981) else Color(0x14FFFFFF),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isSelected) GlassBorderEmerald else Color(0x22FFFFFF)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { selectedRepaymentType = scheme },
                                    colors = RadioButtonDefaults.colors(selectedColor = LimeAccent)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text(scheme.label, color = if (isSelected) LimeAccent else TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text(scheme.description, color = TextMuted, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }

                LaunchedEffect(selectedRepaymentType) {
                    if (selectedRepaymentType == GoldLoanRepaymentType.BULLET_REPAYMENT && selectedTenureMonths > 12) {
                        selectedTenureMonths = 12
                    }
                }

                // Bullet Repayment RBI Regulatory Banner
                if (selectedRepaymentType == GoldLoanRepaymentType.BULLET_REPAYMENT) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0x22FBBF24),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x66FBBF24)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = Color(0xFFFBBF24),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "RBI Directive (DOR.CRE.REC.40/07.10.002/2023-24): Bullet repayment is strictly capped at a 12-month tenure ceiling and ₹4 Lakhs limit. Tenures beyond 12 months require Regular Monthly EMI.",
                                color = Color(0xFFFDE68A),
                                fontSize = 10.5.sp,
                                lineHeight = 14.sp
                            )
                        }
                    }
                }

                // Interest Rate & Tenure
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = interestRateText,
                        onValueChange = { interestRateText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Interest Rate (% p.a.)") },
                        trailingIcon = { Text("%", color = TextMuted) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    )

                    OutlinedTextField(
                        value = processingFeePctText,
                        onValueChange = { processingFeePctText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Processing Fee (%)") },
                        trailingIcon = { Text("%", color = TextMuted) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    )
                }

                // Tenure Chips (Constrained to <= 12M for bullet repayment)
                val availableTenures = if (selectedRepaymentType == GoldLoanRepaymentType.BULLET_REPAYMENT) {
                    listOf(3, 6, 12)
                } else {
                    listOf(3, 6, 12, 24, 36)
                }
                Text(
                    text = if (selectedRepaymentType == GoldLoanRepaymentType.BULLET_REPAYMENT) {
                        "Loan Tenure (RBI Bullet Ceiling: Max 12 Months):"
                    } else {
                        "Loan Tenure (Months):"
                    },
                    color = TextMuted,
                    fontSize = 11.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    availableTenures.forEach { months ->
                        val isSelected = months == selectedTenureMonths
                        Surface(
                            onClick = { selectedTenureMonths = months },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) EmeraldPrimary else Color(0x14FFFFFF),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isSelected) LimeAccent else Color(0x22FFFFFF)
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "${months}M",
                                modifier = Modifier.padding(vertical = 6.dp),
                                color = if (isSelected) Color(0xFF032219) else TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }

                // Lender Comparison Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Compare Bank vs NBFC Gold Loan",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    Switch(
                        checked = enableLenderComparison,
                        onCheckedChange = { enableLenderComparison = it }
                    )
                }

                AnimatedVisibility(visible = enableLenderComparison) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x1F38BDF8))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "Lender B Terms (e.g. NBFC / Muthoot / Manappuram)",
                            color = FiroziElectric,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )

                        OutlinedTextField(
                            value = lenderBName,
                            onValueChange = { lenderBName = it },
                            label = { Text("Lender Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = lenderBRateText,
                                onValueChange = { lenderBRateText = it },
                                label = { Text("Interest Rate (%)") },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            OutlinedTextField(
                                value = lenderBLtvText,
                                onValueChange = { lenderBLtvText = it },
                                label = { Text("LTV % (Max 75)") },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                    }
                }
            }
        }

        // C. Standardized Result Card with Chart & Breakdown
        val mutedTextColor = TextMuted
        val resultData = remember(result, calculationInput, mutedTextColor) {
            val chartSlices = listOf(
                ChartSlice("Loan Principal", result.approvedLoanAmount, LimeAccent),
                ChartSlice("Collateral Cushion", result.collateralSafetyMargin, Color(0xFFFBBF24)),
                ChartSlice("Total Interest Payable", result.totalInterestPayable, Color(0xFF38BDF8))
            )

            val primaryLabel = when (calculationInput.repaymentType) {
                GoldLoanRepaymentType.REGULAR_EMI -> "Estimated Monthly EMI"
                GoldLoanRepaymentType.BULLET_REPAYMENT -> "Lump Sum at Maturity (Principal + Int)"
                GoldLoanRepaymentType.MONTHLY_INTEREST_ONLY -> "Monthly Interest Installment"
            }

            val primaryValue = when (calculationInput.repaymentType) {
                GoldLoanRepaymentType.REGULAR_EMI -> "${CurrencyFormatter.formatInr(result.monthlyInstallmentOrInterest)} /mo"
                GoldLoanRepaymentType.BULLET_REPAYMENT -> CurrencyFormatter.formatInr(result.totalRepaymentAmount)
                GoldLoanRepaymentType.MONTHLY_INTEREST_ONLY -> "${CurrencyFormatter.formatInr(result.monthlyInstallmentOrInterest)} /mo"
            }

            val breakdownItems = listOf(
                ResultBreakdownItem("Gold Collateral Market Value", CurrencyFormatter.formatInr(result.collateralValuation), Color(0xFFFBBF24)),
                ResultBreakdownItem("RBI Max Permissible Loan (75% LTV)", CurrencyFormatter.formatInr(result.maxEligibleLoanAmount), Color(0xFF38BDF8)),
                ResultBreakdownItem("Approved Loan Principal", CurrencyFormatter.formatInr(result.approvedLoanAmount), LimeAccent, isPrimaryHighlight = true),
                ResultBreakdownItem("Collateral Safety Cushion", CurrencyFormatter.formatInr(result.collateralSafetyMargin), Color(0xFFFBBF24)),
                ResultBreakdownItem("Total Interest Payable (${calculationInput.tenureMonths} Months)", CurrencyFormatter.formatInr(result.totalInterestPayable), FiroziElectric),
                ResultBreakdownItem("Loan Processing Fee", CurrencyFormatter.formatInr(result.processingFeeAmount), mutedTextColor),
                ResultBreakdownItem("GST on Processing Fee (${NexzyRemoteConfig.gstRateServices.toInt()}%)", CurrencyFormatter.formatInr(result.processingFeeGstAmount), Color(0xFF10B981)),
                ResultBreakdownItem("Total Borrowing Cost (Interest + Fee + GST)", CurrencyFormatter.formatInr(result.totalBorrowingCost), Color(0xFFF87171)),
                ResultBreakdownItem("Total Repayment Amount", CurrencyFormatter.formatInr(result.totalRepaymentAmount), LimeAccent, isPrimaryHighlight = true)
            )

            val metricChips = listOf(
                ResultMetricChip("Max Loan", CurrencyFormatter.formatCompactInr(result.maxEligibleLoanAmount), Icons.Default.AccountBalance, LimeAccent),
                ResultMetricChip("Collateral", CurrencyFormatter.formatCompactInr(result.collateralValuation), Icons.Default.Diamond, Color(0xFFFBBF24)),
                ResultMetricChip("LTV Capped", "${result.effectiveLtvPercent.toInt()}%", Icons.Default.Percent, EmeraldPrimary),
                ResultMetricChip("Tenure", "${calculationInput.tenureMonths} Mo", Icons.Default.CalendarMonth, FiroziElectric)
            )

            val notes = listOf(
                "Regulatory Compliance: Capped strictly at 75% LTV as per RBI Master Direction on Gold Loans.",
                "Valuation basis: 30-day moving average of 22K gold quoted by IBJA (excluding precious stones).",
                "Actual loan approval and interest rates are subject to physical purity verification and lender terms."
            )

            val headers = listOf("Month", "Principal (₹)", "Interest (₹)", "Payment (₹)", "Balance (₹)")
            val rows = result.repaymentSchedule.take(12).map { item ->
                listOf(
                    "M${item.month}",
                    CurrencyFormatter.formatInr(item.principalPaid),
                    CurrencyFormatter.formatInr(item.interestPaid),
                    CurrencyFormatter.formatInr(item.totalMonthlyPayment),
                    CurrencyFormatter.formatInr(item.remainingBalance)
                )
            }

            StandardResultData(
                calculatorTitle = "Gold Loan Eligibility & EMI Calculator",
                category = "Loans & Taxes",
                badgeTitle = "COLLATERAL & EMI ANALYSIS",
                badgeIcon = Icons.Default.AccountBalance,
                highlightBadgeText = "RBI 75% LTV COMPLIANT",
                primaryResultLabel = primaryLabel,
                primaryResultValue = primaryValue,
                primaryResultSubValue = "Collateral: ${CurrencyFormatter.formatInr(result.collateralValuation)}  •  Max Loan: ${CurrencyFormatter.formatInr(result.maxEligibleLoanAmount)}",
                breakdownItems = breakdownItems,
                chartSlices = chartSlices,
                chartCenterTitle = "₹${(result.approvedLoanAmount / 1000).toInt()}k",
                chartCenterSubtitle = "Loan Amount",
                metricChips = metricChips,
                goalStatement = "Assess gold jewelry borrowing capacity, RBI 75% LTV ceiling, and EMI vs bullet repayment schedules",
                planSummaryText = "Pledged ${"%.1f".format(result.netGoldWeightGrams)}g net gold collateral to secure ${CurrencyFormatter.formatInr(result.approvedLoanAmount)} credit.",
                additionalNotes = notes,
                progressionHeaders = headers,
                progressionRows = rows
            )
        }

        StandardCalculatorResultCard(
            data = resultData,
            customChart = if (lenderComparison != null) {
                {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0x2210B981))
                            .border(1.dp, GlassBorderEmerald, RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "LENDER COMPARISON SUMMARY",
                            color = LimeAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(lenderComparison.lenderAName, color = TextMuted, fontSize = 11.sp)
                                Text(
                                    CurrencyFormatter.formatInr(lenderComparison.lenderATotalCost),
                                    color = TextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text("Total Borrowing Cost", color = TextSecondary, fontSize = 10.sp)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(lenderComparison.lenderBName, color = TextMuted, fontSize = 11.sp)
                                Text(
                                    CurrencyFormatter.formatInr(lenderComparison.lenderBTotalCost),
                                    color = TextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text("Total Borrowing Cost", color = TextSecondary, fontSize = 10.sp)
                            }
                        }

                        HorizontalDivider(color = Color(0x2610B981))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Lower Cost Option: ${lenderComparison.recommendedLender}",
                                color = EmeraldPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Save ${CurrencyFormatter.formatInr(lenderComparison.netDifference)}",
                                color = LimeAccent,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else null
        )
    }
}
