package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AffiliateRepository
import com.example.model.CalculatorType
import com.example.model.EmiLoanCategory
import com.example.ui.components.AffiliateContextualCard
import com.example.ui.components.ChartSlice
import com.example.ui.components.DonutChart
import com.example.ui.components.DownloadReportButton
import com.example.ui.components.DownloadReportDialog
import com.example.ui.components.FinancialHealthGauge
import com.example.ui.components.GlassCard
import com.example.ui.components.LoanAmortizationVisualization
import com.example.ui.components.SavingsGrowthVisualization
import com.example.ui.theme.*
import com.example.utils.CurrencyFormatter
import com.example.utils.EmiReminderManager
import com.example.utils.FinancialCalculators
import com.example.utils.PdfReportData
import com.example.utils.PdfReportItem
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorDetailSheet(
    calculatorType: CalculatorType,
    onDismiss: () -> Unit,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var showSheetDownloadDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = DarkSurfaceElevated,
        contentColor = TextPrimary,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = Color(0x44FFFFFF))
        },
        modifier = modifier.testTag("calculator_detail_sheet_${calculatorType.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x3310B981))
                            .border(1.dp, GlassBorderEmerald, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = calculatorType.icon,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = calculatorType.title,
                            color = TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = calculatorType.category.title,
                            color = SageGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showSheetDownloadDialog = true },
                        modifier = Modifier.testTag("sheet_download_report_icon_${calculatorType.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = "Download Report",
                            tint = LimeAccent
                        )
                    }

                    if (onToggleFavorite != null) {
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier.testTag("sheet_favorite_toggle_${calculatorType.id}")
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = if (isFavorite) "Bookmarked" else "Bookmark",
                                tint = if (isFavorite) Color(0xFFFBBF24) else TextMuted
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_calculator_sheet")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = TextSecondary
                        )
                    }
                }
            }

            Text(
                text = calculatorType.shortDesc,
                color = TextSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )

            HorizontalDivider(color = Color(0x1AFFFFFF), thickness = 1.dp)

            // Dynamic Calculator Body
            when (calculatorType) {
                CalculatorType.SIP -> SipCalculatorView()
                CalculatorType.CROREPATI_SIP -> CrorepatiSipCalculatorView()
                CalculatorType.SWP -> SwpCalculatorView()
                CalculatorType.STEP_UP_SIP -> StepUpSipCalculatorView()
                CalculatorType.INCOME_TAX -> IncomeTaxCalculatorView()
                CalculatorType.HRA -> HraCalculatorView()
                CalculatorType.CAPITAL_GAINS -> CapitalGainsCalculatorView()
                CalculatorType.CRYPTO_TAX -> CryptoTaxCalculatorView()
                CalculatorType.PERSONAL_LOAN -> PersonalLoanCalculatorView()
                CalculatorType.CAR_LOAN -> CarLoanCalculatorView()
                CalculatorType.HOME_LOAN_EMI -> HomeLoanEmiCalculatorView()
                CalculatorType.LOAN_PREPAYMENT -> LoanPrepaymentCalculatorView()
                CalculatorType.RENT_VS_BUY -> RentVsBuyCalculatorView()
                CalculatorType.RULE_OF_72_114 -> Rule72CalculatorView()
                CalculatorType.NPS -> NpsCalculatorView()
                CalculatorType.EPF -> EpfCalculatorView()
                CalculatorType.CAGR -> CagrCalculatorView()
                CalculatorType.FD -> FdCalculatorView()
                CalculatorType.PPF -> PpfCalculatorView()
                CalculatorType.RETIREMENT -> RetirementCalculatorView()
                CalculatorType.ONE_CRORE_GOAL -> OneCroreGoalCalculatorView()
                CalculatorType.SALARY_HIKE -> SalaryHikeCalculatorView()
                CalculatorType.JOB_OFFER_COMPARE -> JobOfferCompareCalculatorView()
                CalculatorType.HEALTH_SCORE -> FinancialHealthScoreAuditView()
                CalculatorType.SAVINGS_GOAL_TRACKER -> SavingsGoalTrackerView()
                CalculatorType.CURRENCY_CONVERTER -> CurrencyConverterView()
                CalculatorType.EMI_REMINDER -> EmiReminderView()
            }
        }
    }

    if (showSheetDownloadDialog) {
        DownloadReportDialog(
            calculatorTitle = calculatorType.title,
            category = calculatorType.category.title,
            onDismiss = { showSheetDownloadDialog = false },
            buildReportData = { email, mobile ->
                PdfReportData(
                    calculatorTitle = calculatorType.title,
                    category = calculatorType.category.title,
                    userEmail = email,
                    userMobile = mobile,
                    summaryMetrics = listOf(
                        PdfReportItem("Calculator", calculatorType.title),
                        PdfReportItem("Category", calculatorType.category.title),
                        PdfReportItem("Status", "Calculated Successfully", isHighlight = true),
                        PdfReportItem("Formula Model", "NexzyMoney Mathematical Core")
                    ),
                    additionalNotes = listOf(
                        "Summary prepared on-device using NexzyMoney quantitative financial engine.",
                        "All projections reflect compounding formulas and standard tax slabs."
                    )
                )
            }
        )
    }
}

// -------------------------------------------------------------
// 1. SIP CALCULATOR
// -------------------------------------------------------------
@Composable
fun SipCalculatorView() {
    var monthlySip by remember { mutableStateOf(10_000.0) }
    var expectedReturn by remember { mutableStateOf(12.0) }
    var tenureYears by remember { mutableStateOf(10) }

    val result = remember(monthlySip, expectedReturn, tenureYears) {
        FinancialCalculators.calculateSip(monthlySip, expectedReturn, tenureYears)
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        CalculatorSliderField(
            label = "Monthly Investment",
            valueText = CurrencyFormatter.formatInr(monthlySip),
            currentValue = monthlySip.toFloat(),
            valueRange = 500f..100_000f,
            steps = 199,
            onValueChange = { monthlySip = it.toDouble() }
        )

        CalculatorSliderField(
            label = "Expected Return Rate (p.a.)",
            valueText = "${expectedReturn.roundToInt()}%",
            currentValue = expectedReturn.toFloat(),
            valueRange = 5f..25f,
            steps = 20,
            onValueChange = { expectedReturn = it.toDouble() }
        )

        CalculatorSliderField(
            label = "Time Period",
            valueText = "$tenureYears Years",
            currentValue = tenureYears.toFloat(),
            valueRange = 1f..35f,
            steps = 34,
            onValueChange = { tenureYears = it.roundToInt() }
        )

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(text = "Wealth Projection", color = SageGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val slices = listOf(
                        ChartSlice("Invested", result.investedAmount, Color(0xFF64748B)),
                        ChartSlice("Gains", result.estReturns, EmeraldPrimary)
                    )
                    DonutChart(
                        slices = slices,
                        modifier = Modifier.size(110.dp),
                        strokeWidth = 16.dp,
                        centerTitle = CurrencyFormatter.formatCompactInr(result.totalValue)
                    )

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ResultMetricRow("Invested Amount", CurrencyFormatter.formatInr(result.investedAmount), TextSecondary)
                        ResultMetricRow("Estimated Returns", CurrencyFormatter.formatInr(result.estReturns), EmeraldPrimary)
                        HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 1.dp)
                        ResultMetricRow("Total Future Value", CurrencyFormatter.formatInr(result.totalValue), TextPrimary, isBold = true)
                    }
                }
            }
        }

        // Recharts-Style Growth Visualization
        val growthSchedule = remember(monthlySip, expectedReturn, tenureYears) {
            FinancialCalculators.generateSipGrowthSchedule(monthlySip, expectedReturn, tenureYears)
        }
        SavingsGrowthVisualization(points = growthSchedule)

        DownloadReportButton(
            calculatorTitle = "SIP Wealth Projection",
            category = "Investment",
            modifier = Modifier.fillMaxWidth()
        ) { email, mobile ->
            PdfReportData(
                calculatorTitle = "Systematic Investment Plan (SIP)",
                category = "Mutual Funds & Equities",
                userEmail = email,
                userMobile = mobile,
                summaryMetrics = listOf(
                    PdfReportItem("Monthly Investment", CurrencyFormatter.formatInr(monthlySip)),
                    PdfReportItem("Expected Return", "${expectedReturn.roundToInt()}% p.a."),
                    PdfReportItem("Tenure", "$tenureYears Years"),
                    PdfReportItem("Total Invested", CurrencyFormatter.formatInr(result.investedAmount)),
                    PdfReportItem("Estimated Returns", CurrencyFormatter.formatInr(result.estReturns)),
                    PdfReportItem("Future Corpus", CurrencyFormatter.formatInr(result.totalValue), isHighlight = true)
                ),
                tableHeaders = listOf("Year", "Invested", "Returns", "Total Corpus"),
                tableRows = growthSchedule.filter { it.year == 1 || it.year % 5 == 0 || it.year == tenureYears }.map {
                    listOf("${it.year} Yrs", CurrencyFormatter.formatCompactInr(it.investedAmount), CurrencyFormatter.formatCompactInr(it.returnsEarned), CurrencyFormatter.formatCompactInr(it.totalValue))
                },
                additionalNotes = listOf(
                    "Disciplined monthly contributions benefit exponentially from compounding.",
                    "Review asset allocation periodically based on market cycles."
                )
            )
        }
    }
}

// -------------------------------------------------------------
// 2. STEP UP SIP CALCULATOR
// -------------------------------------------------------------
@Composable
fun StepUpSipCalculatorView() {
    var initialMonthly by remember { mutableStateOf(10_000.0) }
    var annualStepUp by remember { mutableStateOf(10.0) }
    var expectedReturn by remember { mutableStateOf(12.0) }
    var tenureYears by remember { mutableStateOf(10) }

    val result = remember(initialMonthly, annualStepUp, expectedReturn, tenureYears) {
        FinancialCalculators.calculateStepUpSip(initialMonthly, annualStepUp, expectedReturn, tenureYears)
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        CalculatorSliderField(
            label = "Starting Monthly SIP",
            valueText = CurrencyFormatter.formatInr(initialMonthly),
            currentValue = initialMonthly.toFloat(),
            valueRange = 1000f..100_000f,
            steps = 99,
            onValueChange = { initialMonthly = it.toDouble() }
        )

        CalculatorSliderField(
            label = "Annual Step-Up (% every year)",
            valueText = "${annualStepUp.roundToInt()}%",
            currentValue = annualStepUp.toFloat(),
            valueRange = 5f..30f,
            steps = 25,
            onValueChange = { annualStepUp = it.toDouble() }
        )

        CalculatorSliderField(
            label = "Tenure",
            valueText = "$tenureYears Years",
            currentValue = tenureYears.toFloat(),
            valueRange = 1f..30f,
            steps = 29,
            onValueChange = { tenureYears = it.roundToInt() }
        )

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Step-Up Compounding Effect", color = LimeAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                ResultMetricRow("Total Amount Invested", CurrencyFormatter.formatInr(result.totalInvested), TextSecondary)
                ResultMetricRow("Wealth Generated (Returns)", CurrencyFormatter.formatInr(result.estReturns), EmeraldPrimary)
                ResultMetricRow("Final Year Monthly SIP", CurrencyFormatter.formatInr(result.finalMonthlySip), SageGreen)
                HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 1.dp)
                ResultMetricRow("Maturity Corpus", CurrencyFormatter.formatInr(result.maturityValue), TextPrimary, isBold = true)
            }
        }

        // Recharts-Style Growth Visualization
        val stepUpSchedule = remember(initialMonthly, annualStepUp, expectedReturn, tenureYears) {
            FinancialCalculators.generateStepUpSipGrowthSchedule(initialMonthly, annualStepUp, expectedReturn, tenureYears)
        }
        SavingsGrowthVisualization(points = stepUpSchedule, title = "Step-Up Wealth Timeline")

        DownloadReportButton(
            calculatorTitle = "Step-Up SIP Projection",
            category = "Investment",
            modifier = Modifier.fillMaxWidth()
        ) { email, mobile ->
            PdfReportData(
                calculatorTitle = "Step-Up SIP Calculator",
                category = "Mutual Funds & Equities",
                userEmail = email,
                userMobile = mobile,
                summaryMetrics = listOf(
                    PdfReportItem("Starting Monthly SIP", CurrencyFormatter.formatInr(initialMonthly)),
                    PdfReportItem("Annual Step-Up", "${annualStepUp.roundToInt()}%"),
                    PdfReportItem("Expected Return", "${expectedReturn.roundToInt()}% p.a."),
                    PdfReportItem("Total Invested", CurrencyFormatter.formatInr(result.totalInvested)),
                    PdfReportItem("Wealth Generated", CurrencyFormatter.formatInr(result.estReturns)),
                    PdfReportItem("Final Year SIP", CurrencyFormatter.formatInr(result.finalMonthlySip) + "/mo"),
                    PdfReportItem("Maturity Corpus", CurrencyFormatter.formatInr(result.maturityValue), isHighlight = true)
                ),
                tableHeaders = listOf("Year", "Invested", "Returns", "Total Value"),
                tableRows = stepUpSchedule.filter { it.year == 1 || it.year % 5 == 0 || it.year == tenureYears }.map {
                    listOf("${it.year} Yrs", CurrencyFormatter.formatCompactInr(it.investedAmount), CurrencyFormatter.formatCompactInr(it.returnsEarned), CurrencyFormatter.formatCompactInr(it.totalValue))
                },
                additionalNotes = listOf(
                    "Stepping up your monthly SIP with annual salary increments creates multi-crore wealth significantly earlier.",
                    "Even an incremental 10% annual bump can double your ultimate retirement corpus."
                )
            )
        }
    }
}

// -------------------------------------------------------------
// 3. INCOME TAX CALCULATOR
// -------------------------------------------------------------
@Composable
fun IncomeTaxCalculatorView() {
    var salary by remember { mutableStateOf(1_200_000.0) }
    var deductions80C by remember { mutableStateOf(150_000.0) }
    var health80D by remember { mutableStateOf(25_000.0) }
    var hra by remember { mutableStateOf(100_000.0) }

    val result = remember(salary, deductions80C, health80D, hra) {
        FinancialCalculators.calculateIncomeTax(
            grossSalary = salary,
            deduction80C = deductions80C,
            deduction80D = health80D,
            hraExemption = hra
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        CalculatorSliderField(
            label = "Gross Annual Salary (CTC)",
            valueText = CurrencyFormatter.formatInr(salary),
            currentValue = salary.toFloat(),
            valueRange = 300_000f..5_000_000f,
            steps = 94,
            onValueChange = { salary = it.toDouble() }
        )

        CalculatorSliderField(
            label = "Section 80C (PPF, EPF, ELSS - Max 1.5L)",
            valueText = CurrencyFormatter.formatInr(deductions80C),
            currentValue = deductions80C.toFloat(),
            valueRange = 0f..150_000f,
            steps = 15,
            onValueChange = { deductions80C = it.toDouble() }
        )

        CalculatorSliderField(
            label = "HRA Exemption / Rent Paid",
            valueText = CurrencyFormatter.formatInr(hra),
            currentValue = hra.toFloat(),
            valueRange = 0f..300_000f,
            steps = 30,
            onValueChange = { hra = it.toDouble() }
        )

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "FY 2024-25 / 2025-26 Tax Comparison",
                    color = LimeAccent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(text = "New Regime Tax", color = TextSecondary, fontSize = 11.sp)
                        Text(
                            text = CurrencyFormatter.formatInr(result.newRegimeTax),
                            color = if (result.newRegimeTax <= result.oldRegimeTax) EmeraldPrimary else TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(text = "Standard Ded: ₹75,000", color = TextMuted, fontSize = 10.sp)
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(text = "Old Regime Tax", color = TextSecondary, fontSize = 11.sp)
                        Text(
                            text = CurrencyFormatter.formatInr(result.oldRegimeTax),
                            color = if (result.oldRegimeTax < result.newRegimeTax) EmeraldPrimary else TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(text = "With 80C, 80D & HRA", color = TextMuted, fontSize = 10.sp)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0x3310B981))
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Recommendation: ${result.recommendation}",
                        color = LimeAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------
// 4. NEW: HRA EXEMPTION CALCULATOR
// -------------------------------------------------------------
@Composable
fun HraCalculatorView() {
    var basicSalary by remember { mutableStateOf(600_000.0) }
    var hraReceived by remember { mutableStateOf(240_000.0) }
    var rentPaid by remember { mutableStateOf(300_000.0) }
    var isMetro by remember { mutableStateOf(true) }

    val result = remember(basicSalary, hraReceived, rentPaid, isMetro) {
        FinancialCalculators.calculateHra(
            basicSalaryAnnual = basicSalary,
            hraReceivedAnnual = hraReceived,
            rentPaidAnnual = rentPaid,
            isMetro = isMetro
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        CalculatorSliderField(
            label = "Annual Basic Salary (+ DA)",
            valueText = CurrencyFormatter.formatInr(basicSalary),
            currentValue = basicSalary.toFloat(),
            valueRange = 100_000f..3_000_000f,
            steps = 58,
            onValueChange = { basicSalary = it.toDouble() }
        )

        CalculatorSliderField(
            label = "Annual HRA Received from Employer",
            valueText = CurrencyFormatter.formatInr(hraReceived),
            currentValue = hraReceived.toFloat(),
            valueRange = 50_000f..1_500_000f,
            steps = 29,
            onValueChange = { hraReceived = it.toDouble() }
        )

        CalculatorSliderField(
            label = "Total Annual Rent Paid",
            valueText = CurrencyFormatter.formatInr(rentPaid),
            currentValue = rentPaid.toFloat(),
            valueRange = 50_000f..1_800_000f,
            steps = 35,
            onValueChange = { rentPaid = it.toDouble() }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(text = "City Type", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = if (isMetro) "Metro (50% of Basic: Delhi/Mum/Kol/Chn)" else "Non-Metro (40% of Basic)",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
            Switch(
                checked = isMetro,
                onCheckedChange = { isMetro = it },
                colors = SwitchDefaults.colors(checkedThumbColor = EmeraldPrimary)
            )
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Section 10(13A) Exemption Result", color = LimeAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                ResultMetricRow("Tax-Exempt HRA", CurrencyFormatter.formatInr(result.exemptHra), EmeraldPrimary, isBold = true)
                ResultMetricRow("Taxable HRA Added to Income", CurrencyFormatter.formatInr(result.taxableHra), TextSecondary)
                HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 1.dp)
                ResultMetricRow("Approx. Tax Saved (at 30% slab)", CurrencyFormatter.formatInr(result.approxTaxSaved), LimeAccent, isBold = true)
                Text(text = "Basis: ${result.calculationCondition}", color = TextMuted, fontSize = 10.sp)
            }
        }
    }
}

// -------------------------------------------------------------
// 5. NEW: CAPITAL GAINS TAX CALCULATOR
// -------------------------------------------------------------
@Composable
fun CapitalGainsCalculatorView() {
    var selectedAsset by remember { mutableStateOf("Equity") }
    var buyPrice by remember { mutableStateOf(500_000.0) }
    var sellPrice by remember { mutableStateOf(850_000.0) }
    var holdingMonths by remember { mutableStateOf(18) }

    val result = remember(selectedAsset, buyPrice, sellPrice, holdingMonths) {
        FinancialCalculators.calculateCapitalGains(
            assetType = selectedAsset,
            buyPrice = buyPrice,
            sellPrice = sellPrice,
            holdingPeriodMonths = holdingMonths
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Asset Selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Equity", "Real Estate", "Debt").forEach { asset ->
                val isSelected = asset == selectedAsset
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) EmeraldPrimary else Color(0x18FFFFFF))
                        .clickable { selectedAsset = asset }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = asset,
                        color = if (isSelected) Color(0xFF022C22) else TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        CalculatorSliderField(
            label = "Purchase (Buy) Price",
            valueText = CurrencyFormatter.formatInr(buyPrice),
            currentValue = buyPrice.toFloat(),
            valueRange = 50_000f..5_000_000f,
            steps = 49,
            onValueChange = { buyPrice = it.toDouble() }
        )

        CalculatorSliderField(
            label = "Sale (Sell) Price",
            valueText = CurrencyFormatter.formatInr(sellPrice),
            currentValue = sellPrice.toFloat(),
            valueRange = 50_000f..10_000_000f,
            steps = 49,
            onValueChange = { sellPrice = it.toDouble() }
        )

        CalculatorSliderField(
            label = "Holding Period",
            valueText = "$holdingMonths Months",
            currentValue = holdingMonths.toFloat(),
            valueRange = 1f..60f,
            steps = 59,
            onValueChange = { holdingMonths = it.roundToInt() }
        )

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Budget 2024 Tax Computation", color = SageGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                ResultMetricRow("Gross Capital Gain", CurrencyFormatter.formatInr(result.totalGain), TextPrimary)
                ResultMetricRow("Tax Rate Applied", "${result.taxRatePercent}% (+4% cess)", LimeAccent)
                if (result.exemptionUsed > 0) {
                    ResultMetricRow("Exemption (Sec 112A up to ₹1.25L)", CurrencyFormatter.formatInr(result.exemptionUsed), EmeraldLight)
                }
                ResultMetricRow("Tax Payable", CurrencyFormatter.formatInr(result.taxPayable), Color(0xFFFDA4AF), isBold = true)
                HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 1.dp)
                ResultMetricRow("Net Post-Tax In-Hand", CurrencyFormatter.formatInr(result.netPostTaxInHand), EmeraldPrimary, isBold = true)
            }
        }
    }
}

// -------------------------------------------------------------
// 6. NEW: CRYPTO TAX CALCULATOR
// -------------------------------------------------------------
@Composable
fun CryptoTaxCalculatorView() {
    var buyCost by remember { mutableStateOf(100_000.0) }
    var sellValue by remember { mutableStateOf(250_000.0) }

    val result = remember(buyCost, sellValue) {
        FinancialCalculators.calculateCryptoTax(buyCost, sellValue)
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        CalculatorSliderField(
            label = "Crypto Acquisition Cost (Buy)",
            valueText = CurrencyFormatter.formatInr(buyCost),
            currentValue = buyCost.toFloat(),
            valueRange = 5_000f..2_000_000f,
            steps = 39,
            onValueChange = { buyCost = it.toDouble() }
        )

        CalculatorSliderField(
            label = "Crypto Sale Consideration (Sell)",
            valueText = CurrencyFormatter.formatInr(sellValue),
            currentValue = sellValue.toFloat(),
            valueRange = 5_000f..3_000_000f,
            steps = 59,
            onValueChange = { sellValue = it.toDouble() }
        )

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Section 115BBH Crypto Rules", color = Color(0xFFFBBF24), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                ResultMetricRow("Net Crypto Profit", CurrencyFormatter.formatInr(result.profit), TextPrimary)
                ResultMetricRow("Flat 30% Tax + 4% Cess (31.2%)", CurrencyFormatter.formatInr(result.totalTaxPayable), Color(0xFFFDA4AF), isBold = true)
                ResultMetricRow("1% TDS Deducted on Sell (Sec 194S)", CurrencyFormatter.formatInr(result.tds1Percent), TextSecondary)
                HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 1.dp)
                ResultMetricRow("Net In-Hand Realization", CurrencyFormatter.formatInr(result.netInHand), EmeraldPrimary, isBold = true)
                Text(text = "Note: No deductions for electricity/gadgets. No loss set-off against other crypto.", color = TextMuted, fontSize = 10.sp)
            }
        }
    }
}

// -------------------------------------------------------------
// 7. NEW: PERSONAL LOAN CALCULATOR
// -------------------------------------------------------------
@Composable
fun PersonalLoanCalculatorView() {
    var principal by remember { mutableStateOf(500_000.0) }
    var rate by remember { mutableStateOf(12.5) }
    var years by remember { mutableStateOf(3) }

    val result = remember(principal, rate, years) {
        FinancialCalculators.calculatePersonalLoan(principal, rate, years)
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        CalculatorSliderField(
            label = "Personal Loan Amount",
            valueText = CurrencyFormatter.formatInr(principal),
            currentValue = principal.toFloat(),
            valueRange = 50_000f..2_500_000f,
            steps = 49,
            onValueChange = { principal = it.toDouble() }
        )

        CalculatorSliderField(
            label = "Interest Rate (p.a.)",
            valueText = "${String.format(java.util.Locale.US, "%.1f", rate)}%",
            currentValue = rate.toFloat(),
            valueRange = 10f..24f,
            steps = 28,
            onValueChange = { rate = it.toDouble() }
        )

        CalculatorSliderField(
            label = "Tenure",
            valueText = "$years Years",
            currentValue = years.toFloat(),
            valueRange = 1f..5f,
            steps = 4,
            onValueChange = { years = it.roundToInt() }
        )

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Repayment Overview", color = SageGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                ResultMetricRow("Monthly EMI", CurrencyFormatter.formatInr(result.emi) + "/mo", EmeraldPrimary, isBold = true)
                ResultMetricRow("Total Interest Payable", CurrencyFormatter.formatInr(result.totalInterest), Color(0xFFFDA4AF))
                ResultMetricRow("Estimated Processing Fee (~1.5%)", CurrencyFormatter.formatInr(result.processingFeeApprox), TextMuted)
                HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 1.dp)
                ResultMetricRow("Total Payment (Principal + Interest)", CurrencyFormatter.formatInr(result.totalPayment), TextPrimary)
            }
        }

        // Recharts Amortization Schedule
        val amortizationSchedule = remember(principal, rate, years) {
            FinancialCalculators.generateAmortizationSchedule(principal, rate, years)
        }
        LoanAmortizationVisualization(
            points = amortizationSchedule,
            initialPrincipal = principal,
            title = "Personal Loan Repayment Schedule",
            subtitle = "Yearly Principal vs. Interest breakdown and debt reduction"
        )

        DownloadReportButton(
            calculatorTitle = "Personal Loan Amortization Plan",
            category = "Loans & Debt",
            modifier = Modifier.fillMaxWidth()
        ) { email, mobile ->
            PdfReportData(
                calculatorTitle = "Personal Loan EMI & Repayment",
                category = "Loans & Borrowing",
                userEmail = email,
                userMobile = mobile,
                summaryMetrics = listOf(
                    PdfReportItem("Loan Principal", CurrencyFormatter.formatInr(principal)),
                    PdfReportItem("Interest Rate", "${String.format(java.util.Locale.US, "%.1f", rate)}% p.a."),
                    PdfReportItem("Loan Tenure", "$years Years"),
                    PdfReportItem("Monthly EMI", CurrencyFormatter.formatInr(result.emi) + "/mo", isHighlight = true),
                    PdfReportItem("Total Interest", CurrencyFormatter.formatInr(result.totalInterest)),
                    PdfReportItem("Total Repayment", CurrencyFormatter.formatInr(result.totalPayment))
                ),
                tableHeaders = listOf("Year", "Principal Paid", "Interest Paid", "Balance"),
                tableRows = amortizationSchedule.map {
                    listOf("${it.year} Yr", CurrencyFormatter.formatCompactInr(it.principalPaidYear), CurrencyFormatter.formatCompactInr(it.interestPaidYear), CurrencyFormatter.formatCompactInr(it.remainingBalance))
                },
                additionalNotes = listOf(
                    "Personal loan interest is charged on a reducing balance basis.",
                    "Prepaying even 1 extra EMI every year can save substantial interest expenses."
                )
            )
        }
    }
}

// -------------------------------------------------------------
// 8. NEW: CAR LOAN CALCULATOR
// -------------------------------------------------------------
@Composable
fun CarLoanCalculatorView() {
    var onRoadPrice by remember { mutableStateOf(1_200_000.0) }
    var downPayment by remember { mutableStateOf(300_000.0) }
    var rate by remember { mutableStateOf(8.9) }
    var tenure by remember { mutableStateOf(5) }

    val result = remember(onRoadPrice, downPayment, rate, tenure) {
        FinancialCalculators.calculateCarLoan(onRoadPrice, downPayment, rate, tenure)
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        CalculatorSliderField(
            label = "Vehicle On-Road Price",
            valueText = CurrencyFormatter.formatInr(onRoadPrice),
            currentValue = onRoadPrice.toFloat(),
            valueRange = 300_000f..5_000_000f,
            steps = 47,
            onValueChange = { onRoadPrice = it.toDouble() }
        )

        CalculatorSliderField(
            label = "Down Payment Paid",
            valueText = CurrencyFormatter.formatInr(downPayment),
            currentValue = downPayment.toFloat(),
            valueRange = 0f..2_000_000f,
            steps = 40,
            onValueChange = { downPayment = it.toDouble() }
        )

        CalculatorSliderField(
            label = "Interest Rate (p.a.)",
            valueText = "${String.format(java.util.Locale.US, "%.1f", rate)}%",
            currentValue = rate.toFloat(),
            valueRange = 7.5f..14f,
            steps = 13,
            onValueChange = { rate = it.toDouble() }
        )

        CalculatorSliderField(
            label = "Loan Tenure",
            valueText = "$tenure Years",
            currentValue = tenure.toFloat(),
            valueRange = 1f..7f,
            steps = 6,
            onValueChange = { tenure = it.roundToInt() }
        )

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Car Financing Cost", color = LimeAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                ResultMetricRow("Loan Amount Financed", CurrencyFormatter.formatInr(result.loanAmount), TextSecondary)
                ResultMetricRow("Monthly Car EMI", CurrencyFormatter.formatInr(result.emi) + "/mo", EmeraldPrimary, isBold = true)
                ResultMetricRow("Total Financing Interest", CurrencyFormatter.formatInr(result.totalInterest), Color(0xFFFDA4AF))
                HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 1.dp)
                ResultMetricRow("Total Cost of Ownership", CurrencyFormatter.formatInr(result.totalCostOfCar), TextPrimary)
            }
        }

        // Recharts Amortization Schedule
        val carAmortization = remember(result.loanAmount, rate, tenure) {
            FinancialCalculators.generateAmortizationSchedule(result.loanAmount, rate, tenure)
        }
        LoanAmortizationVisualization(
            points = carAmortization,
            initialPrincipal = result.loanAmount,
            title = "Car Loan Amortization Schedule",
            subtitle = "Yearly Principal vs. Interest payoff breakdown"
        )

        DownloadReportButton(
            calculatorTitle = "Auto Loan Amortization Plan",
            category = "Vehicle Financing",
            modifier = Modifier.fillMaxWidth()
        ) { email, mobile ->
            PdfReportData(
                calculatorTitle = "Car Loan EMI & Financing Report",
                category = "Auto Financing",
                userEmail = email,
                userMobile = mobile,
                summaryMetrics = listOf(
                    PdfReportItem("Vehicle On-Road Price", CurrencyFormatter.formatInr(onRoadPrice)),
                    PdfReportItem("Down Payment", CurrencyFormatter.formatInr(downPayment)),
                    PdfReportItem("Loan Amount Financed", CurrencyFormatter.formatInr(result.loanAmount)),
                    PdfReportItem("Monthly EMI", CurrencyFormatter.formatInr(result.emi) + "/mo", isHighlight = true),
                    PdfReportItem("Total Interest", CurrencyFormatter.formatInr(result.totalInterest)),
                    PdfReportItem("Total Cost of Car", CurrencyFormatter.formatInr(result.totalCostOfCar))
                ),
                tableHeaders = listOf("Year", "Principal", "Interest", "Loan Balance"),
                tableRows = carAmortization.map {
                    listOf("${it.year} Yr", CurrencyFormatter.formatCompactInr(it.principalPaidYear), CurrencyFormatter.formatCompactInr(it.interestPaidYear), CurrencyFormatter.formatCompactInr(it.remainingBalance))
                },
                additionalNotes = listOf(
                    "Consider budgeting for insurance, road tax renewals, and maintenance costs.",
                    "Higher upfront down payments reduce interest burden and keep your loan-to-value ratio healthy."
                )
            )
        }
    }
}

// -------------------------------------------------------------
// 9. NEW: RENT VS BUY CALCULATOR
// -------------------------------------------------------------
@Composable
fun RentVsBuyCalculatorView() {
    var propertyPrice by remember { mutableStateOf(7_500_000.0) }
    var monthlyRent by remember { mutableStateOf(25_000.0) }
    var horizonYears by remember { mutableStateOf(15) }
    var equityReturn by remember { mutableStateOf(12.0) }
    var propertyAppreciation by remember { mutableStateOf(5.0) }

    val result = remember(propertyPrice, monthlyRent, horizonYears, equityReturn, propertyAppreciation) {
        FinancialCalculators.calculateRentVsBuy(
            propertyPrice = propertyPrice,
            monthlyRent = monthlyRent,
            comparisonYears = horizonYears,
            investmentReturnRate = equityReturn,
            propertyAppreciationRate = propertyAppreciation
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        CalculatorSliderField(
            label = "Property Purchase Price",
            valueText = CurrencyFormatter.formatInr(propertyPrice),
            currentValue = propertyPrice.toFloat(),
            valueRange = 2_500_000f..20_000_000f,
            steps = 35,
            onValueChange = { propertyPrice = it.toDouble() }
        )

        CalculatorSliderField(
            label = "Current Monthly Rent for Equivalent Home",
            valueText = CurrencyFormatter.formatInr(monthlyRent),
            currentValue = monthlyRent.toFloat(),
            valueRange = 10_000f..100_000f,
            steps = 18,
            onValueChange = { monthlyRent = it.toDouble() }
        )

        CalculatorSliderField(
            label = "Comparison Time Horizon",
            valueText = "$horizonYears Years",
            currentValue = horizonYears.toFloat(),
            valueRange = 5f..25f,
            steps = 20,
            onValueChange = { horizonYears = it.roundToInt() }
        )

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0x3310B981))
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Result: ${result.betterOption} creates ₹${CurrencyFormatter.formatCompactInr(result.wealthDifference)} more net wealth over $horizonYears years!",
                        color = LimeAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                ResultMetricRow("Wealth from Buying (Property value - loan)", CurrencyFormatter.formatInr(result.buyingWealth), if (result.betterOption.startsWith("Buy")) EmeraldPrimary else TextSecondary)
                ResultMetricRow("Wealth from Renting (Downpayment + EMI savings SIP)", CurrencyFormatter.formatInr(result.rentingWealth), if (result.betterOption.startsWith("Rent")) EmeraldPrimary else TextSecondary)
                HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 1.dp)
                ResultMetricRow("Monthly Home EMI if Bought", CurrencyFormatter.formatInr(result.monthlyEmi), Color(0xFFFDA4AF))
                ResultMetricRow("Total Rent Paid over $horizonYears Years", CurrencyFormatter.formatInr(result.totalRentPaid), TextMuted)
            }
        }
    }
}

// -------------------------------------------------------------
// 10. NEW: RULE OF 72 / 114 / 144
// -------------------------------------------------------------
@Composable
fun Rule72CalculatorView() {
    var rate by remember { mutableStateOf(12.0) }

    val result = remember(rate) {
        FinancialCalculators.calculateRule72(rate)
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        CalculatorSliderField(
            label = "Annual Return Rate (% p.a.)",
            valueText = "${String.format(java.util.Locale.US, "%.1f", rate)}%",
            currentValue = rate.toFloat(),
            valueRange = 3f..30f,
            steps = 27,
            onValueChange = { rate = it.toDouble() }
        )

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text = "Mental Math Compounding Milestones", color = LimeAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "2X (Double)", color = TextSecondary, fontSize = 11.sp)
                        Text(text = "${String.format(java.util.Locale.US, "%.1f", result.yearsToDouble)} Yrs", color = EmeraldPrimary, fontSize = 18.sp, fontWeight = FontWeight.Black)
                        Text(text = "Rule of 72", color = TextMuted, fontSize = 10.sp)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "3X (Triple)", color = TextSecondary, fontSize = 11.sp)
                        Text(text = "${String.format(java.util.Locale.US, "%.1f", result.yearsToTriple)} Yrs", color = LimeAccent, fontSize = 18.sp, fontWeight = FontWeight.Black)
                        Text(text = "Rule of 114", color = TextMuted, fontSize = 10.sp)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "4X (Quadruple)", color = TextSecondary, fontSize = 11.sp)
                        Text(text = "${String.format(java.util.Locale.US, "%.1f", result.yearsToQuadruple)} Yrs", color = SageGreen, fontSize = 18.sp, fontWeight = FontWeight.Black)
                        Text(text = "Rule of 144", color = TextMuted, fontSize = 10.sp)
                    }
                }

                HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 1.dp)
                Text(text = "Asset Class Benchmark: ${result.benchmarkInfo}", color = TextSecondary, fontSize = 11.sp)
            }
        }
    }
}

// -------------------------------------------------------------
// 11. NEW: NPS (National Pension System)
// -------------------------------------------------------------
@Composable
fun NpsCalculatorView() {
    var monthlySip by remember { mutableStateOf(10_000.0) }
    var age by remember { mutableStateOf(28) }
    var retireAge by remember { mutableStateOf(60) }
    var expectedReturn by remember { mutableStateOf(10.0) }
    var annuityPercent by remember { mutableStateOf(40.0) }

    val result = remember(monthlySip, age, retireAge, expectedReturn, annuityPercent) {
        FinancialCalculators.calculateNps(
            monthlyContribution = monthlySip,
            currentAge = age,
            retirementAge = retireAge,
            expectedReturnRate = expectedReturn,
            annuityPercent = annuityPercent
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        CalculatorSliderField(
            label = "Monthly NPS Contribution",
            valueText = CurrencyFormatter.formatInr(monthlySip),
            currentValue = monthlySip.toFloat(),
            valueRange = 1_000f..50_000f,
            steps = 49,
            onValueChange = { monthlySip = it.toDouble() }
        )

        CalculatorSliderField(
            label = "Current Age",
            valueText = "$age Years",
            currentValue = age.toFloat(),
            valueRange = 18f..55f,
            steps = 37,
            onValueChange = { age = it.roundToInt() }
        )

        CalculatorSliderField(
            label = "Annuity Reinvestment (Min 40%)",
            valueText = "${annuityPercent.roundToInt()}%",
            currentValue = annuityPercent.toFloat(),
            valueRange = 40f..100f,
            steps = 12,
            onValueChange = { annuityPercent = it.toDouble() }
        )

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "NPS Corpus & Pension Forecast", color = SageGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                ResultMetricRow("Total Corpus at Age 60", CurrencyFormatter.formatInr(result.totalCorpusAt60), EmeraldPrimary, isBold = true)
                ResultMetricRow("Tax-Free Lump Sum (up to 60%)", CurrencyFormatter.formatInr(result.lumpSumWithdrawal), LimeAccent)
                ResultMetricRow("Annuity Corpus (${annuityPercent.roundToInt()}%)", CurrencyFormatter.formatInr(result.annuityInvested), TextSecondary)
                HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 1.dp)
                ResultMetricRow("Estimated Monthly Pension for Life", "${CurrencyFormatter.formatInr(result.expectedMonthlyPension)}/mo", EmeraldLight, isBold = true)
            }
        }

        // Recharts NPS Growth Schedule
        val npsSchedule = remember(monthlySip, age, retireAge, expectedReturn) {
            FinancialCalculators.generateNpsGrowthSchedule(monthlySip, age, retireAge, expectedReturn)
        }
        SavingsGrowthVisualization(points = npsSchedule, title = "NPS Pension Corpus Accumulation")
    }
}

// -------------------------------------------------------------
// 12. NEW: EPF CALCULATOR
// -------------------------------------------------------------
@Composable
fun EpfCalculatorView() {
    var basicSalary by remember { mutableStateOf(50_000.0) }
    var age by remember { mutableStateOf(26) }
    var currentBalance by remember { mutableStateOf(200_000.0) }
    var annualHike by remember { mutableStateOf(8.0) }

    val result = remember(basicSalary, age, currentBalance, annualHike) {
        FinancialCalculators.calculateEpf(
            monthlyBasicAndDa = basicSalary,
            currentAge = age,
            currentBalance = currentBalance,
            annualHikePercent = annualHike
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        CalculatorSliderField(
            label = "Monthly Basic + Dearness Allowance (DA)",
            valueText = CurrencyFormatter.formatInr(basicSalary),
            currentValue = basicSalary.toFloat(),
            valueRange = 15_000f..250_000f,
            steps = 47,
            onValueChange = { basicSalary = it.toDouble() }
        )

        CalculatorSliderField(
            label = "Current Age (Retires at 58)",
            valueText = "$age Years",
            currentValue = age.toFloat(),
            valueRange = 20f..55f,
            steps = 35,
            onValueChange = { age = it.roundToInt() }
        )

        CalculatorSliderField(
            label = "Current EPF Balance",
            valueText = CurrencyFormatter.formatInr(currentBalance),
            currentValue = currentBalance.toFloat(),
            valueRange = 0f..2_000_000f,
            steps = 40,
            onValueChange = { currentBalance = it.toDouble() }
        )

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "EPF Retirement Accumulation (8.25% p.a.)", color = LimeAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                ResultMetricRow("Total Employee Contribution (12%)", CurrencyFormatter.formatInr(result.employeeContribution), TextSecondary)
                ResultMetricRow("Total Employer Contribution (3.67% to EPF)", CurrencyFormatter.formatInr(result.employerContribution), TextSecondary)
                ResultMetricRow("Total Tax-Free Interest Earned", CurrencyFormatter.formatInr(result.totalInterestEarned), EmeraldLight)
                HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 1.dp)
                ResultMetricRow("Final Maturity Corpus at Age 58", CurrencyFormatter.formatInr(result.finalMaturityCorpus), EmeraldPrimary, isBold = true)
            }
        }

        // Recharts EPF Growth Schedule
        val epfSchedule = remember(basicSalary, age, currentBalance, annualHike) {
            FinancialCalculators.generateEpfGrowthSchedule(basicSalary, age, currentBalance, annualHike)
        }
        SavingsGrowthVisualization(points = epfSchedule, title = "EPF Retirement Accumulation Curve")
    }
}

// -------------------------------------------------------------
// 13. NEW: CAGR CALCULATOR
// -------------------------------------------------------------
@Composable
fun CagrCalculatorView() {
    var initial by remember { mutableStateOf(100_000.0) }
    var finalVal by remember { mutableStateOf(350_000.0) }
    var years by remember { mutableStateOf(5.0) }

    val result = remember(initial, finalVal, years) {
        FinancialCalculators.calculateCagr(initial, finalVal, years)
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        CalculatorSliderField(
            label = "Initial Investment Amount",
            valueText = CurrencyFormatter.formatInr(initial),
            currentValue = initial.toFloat(),
            valueRange = 5_000f..2_000_000f,
            steps = 39,
            onValueChange = { initial = it.toDouble() }
        )

        CalculatorSliderField(
            label = "Final Value of Investment",
            valueText = CurrencyFormatter.formatInr(finalVal),
            currentValue = finalVal.toFloat(),
            valueRange = 5_000f..5_000_000f,
            steps = 49,
            onValueChange = { finalVal = it.toDouble() }
        )

        CalculatorSliderField(
            label = "Duration (Years)",
            valueText = "${String.format(java.util.Locale.US, "%.1f", years)} Years",
            currentValue = years.toFloat(),
            valueRange = 0.5f..25f,
            steps = 49,
            onValueChange = { years = it.toDouble() }
        )

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Compounded Annual Growth Rate", color = LimeAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                ResultMetricRow("CAGR (% per annum)", "${String.format(java.util.Locale.US, "%.2f", result.cagrPercent)}%", EmeraldPrimary, isBold = true)
                ResultMetricRow("Absolute Return", "${String.format(java.util.Locale.US, "%.1f", result.absoluteReturnPercent)}%", SageGreen)
                HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 1.dp)
                ResultMetricRow("Wealth Multiplier", "${String.format(java.util.Locale.US, "%.2f", result.wealthMultiplier)}x your investment", TextPrimary)
            }
        }
    }
}

// -------------------------------------------------------------
// 14. SALARY HIKE CALCULATOR
// -------------------------------------------------------------
@Composable
fun SalaryHikeCalculatorView() {
    var ctc by remember { mutableStateOf(1_200_000.0) }
    var hikePercent by remember { mutableStateOf(15.0) }

    val result = remember(ctc, hikePercent) {
        FinancialCalculators.calculateSalaryHike(ctc, hikePercent)
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        CalculatorSliderField(
            label = "Current Annual CTC",
            valueText = CurrencyFormatter.formatInr(ctc),
            currentValue = ctc.toFloat(),
            valueRange = 300_000f..5_000_000f,
            steps = 47,
            onValueChange = { ctc = it.toDouble() }
        )

        CalculatorSliderField(
            label = "Appraisal / Hike Percentage",
            valueText = "${hikePercent.roundToInt()}%",
            currentValue = hikePercent.toFloat(),
            valueRange = 1f..80f,
            steps = 79,
            onValueChange = { hikePercent = it.toDouble() }
        )

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Revised Compensation Breakdown", color = SageGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                ResultMetricRow("New Annual CTC", CurrencyFormatter.formatInr(result.newCtc), TextPrimary, isBold = true)
                ResultMetricRow("Annual Increment", "+${CurrencyFormatter.formatInr(result.annualIncrement)}", EmeraldPrimary)
                HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 1.dp)
                ResultMetricRow("Current Approx In-Hand", CurrencyFormatter.formatInr(result.approxCurrentMonthlyInHand) + "/mo", TextSecondary)
                ResultMetricRow("New Approx In-Hand", CurrencyFormatter.formatInr(result.approxNewMonthlyInHand) + "/mo", LimeAccent, isBold = true)
                ResultMetricRow("Monthly Take-Home Bump", "+${CurrencyFormatter.formatInr(result.monthlyIncrement)}/mo", EmeraldPrimary)
            }
        }
    }
}

// -------------------------------------------------------------
// 15. HOME LOAN EMI CALCULATOR
// -------------------------------------------------------------
@Composable
fun HomeLoanEmiCalculatorView() {
    var loanAmount by remember { mutableStateOf(4_500_000.0) }
    var interestRate by remember { mutableStateOf(8.5) }
    var tenureYears by remember { mutableStateOf(20) }

    val result = remember(loanAmount, interestRate, tenureYears) {
        FinancialCalculators.calculateHomeLoanEmi(loanAmount, interestRate, tenureYears)
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        CalculatorSliderField(
            label = "Loan Amount",
            valueText = CurrencyFormatter.formatInr(loanAmount),
            currentValue = loanAmount.toFloat(),
            valueRange = 500_000f..20_000_000f,
            steps = 39,
            onValueChange = { loanAmount = it.toDouble() }
        )

        CalculatorSliderField(
            label = "Interest Rate (p.a.)",
            valueText = "${String.format(java.util.Locale.US, "%.1f", interestRate)}%",
            currentValue = interestRate.toFloat(),
            valueRange = 6f..14f,
            steps = 16,
            onValueChange = { interestRate = it.toDouble() }
        )

        CalculatorSliderField(
            label = "Tenure",
            valueText = "$tenureYears Years",
            currentValue = tenureYears.toFloat(),
            valueRange = 1f..30f,
            steps = 29,
            onValueChange = { tenureYears = it.roundToInt() }
        )

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text = "Repayment Overview", color = LimeAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = "Monthly EMI", color = TextSecondary, fontSize = 11.sp)
                        Text(
                            text = CurrencyFormatter.formatInr(result.monthlyEmi),
                            color = EmeraldPrimary,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    val slices = listOf(
                        ChartSlice("Principal", loanAmount, Color(0xFF38BDF8)),
                        ChartSlice("Interest", result.totalInterest, Color(0xFFF43F5E))
                    )
                    DonutChart(slices = slices, modifier = Modifier.size(80.dp), strokeWidth = 12.dp)
                }

                HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 1.dp)
                ResultMetricRow("Total Interest Payable", CurrencyFormatter.formatInr(result.totalInterest), Color(0xFFFDA4AF))
                ResultMetricRow("Total Repayment (Principal + Interest)", CurrencyFormatter.formatInr(result.totalPayment), TextPrimary)
            }
        }

        // Set EMI Reminder Action
        var showReminderDialog by remember { mutableStateOf(false) }
        val context = LocalContext.current
        OutlinedButton(
            onClick = { showReminderDialog = true },
            modifier = Modifier.fillMaxWidth().testTag("btn_set_emi_reminder_from_loan_calc"),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF38BDF8)),
            border = ButtonDefaults.outlinedButtonBorder.copy(
                brush = androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(Color(0xFF38BDF8), Color(0xFF818CF8)))
            )
        ) {
            Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Schedule Automated EMI Reminder (${CurrencyFormatter.formatInr(result.monthlyEmi)}/mo)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }

        if (showReminderDialog) {
            AddEditEmiDialog(
                existingItem = null,
                preFillCategory = EmiLoanCategory.HOME,
                preFillEmi = result.monthlyEmi,
                preFillTenure = tenureYears * 12,
                onDismiss = { showReminderDialog = false },
                onSave = { reminder ->
                    EmiReminderManager.saveReminder(context, reminder)
                    showReminderDialog = false
                    android.widget.Toast.makeText(context, "Added reminder for ${reminder.loanName} with automated alerts!", android.widget.Toast.LENGTH_LONG).show()
                }
            )
        }

        // Recharts Amortization Schedule
        val amortizationSchedule = remember(loanAmount, interestRate, tenureYears) {
            FinancialCalculators.generateAmortizationSchedule(loanAmount, interestRate, tenureYears)
        }
        LoanAmortizationVisualization(
            points = amortizationSchedule,
            initialPrincipal = loanAmount,
            title = "Home Loan Amortization Schedule",
            subtitle = "Yearly Principal vs. Interest payoff breakdown & debt curve"
        )

        DownloadReportButton(
            calculatorTitle = "Home Loan Amortization Schedule",
            category = "Real Estate & Housing",
            modifier = Modifier.fillMaxWidth()
        ) { email, mobile ->
            PdfReportData(
                calculatorTitle = "Home Loan EMI & Amortization Report",
                category = "Housing & Mortgages",
                userEmail = email,
                userMobile = mobile,
                summaryMetrics = listOf(
                    PdfReportItem("Loan Amount", CurrencyFormatter.formatInr(loanAmount)),
                    PdfReportItem("Interest Rate", "${String.format(java.util.Locale.US, "%.1f", interestRate)}% p.a."),
                    PdfReportItem("Tenure", "$tenureYears Years"),
                    PdfReportItem("Monthly EMI", CurrencyFormatter.formatInr(result.monthlyEmi) + "/mo", isHighlight = true),
                    PdfReportItem("Total Interest Payable", CurrencyFormatter.formatInr(result.totalInterest)),
                    PdfReportItem("Total Payment", CurrencyFormatter.formatInr(result.totalPayment))
                ),
                tableHeaders = listOf("Year", "Principal Paid", "Interest Paid", "Outstanding"),
                tableRows = amortizationSchedule.filter { it.year == 1 || it.year % 5 == 0 || it.year == tenureYears }.map {
                    listOf("${it.year} Yr", CurrencyFormatter.formatCompactInr(it.principalPaidYear), CurrencyFormatter.formatCompactInr(it.interestPaidYear), CurrencyFormatter.formatCompactInr(it.remainingBalance))
                },
                additionalNotes = listOf(
                    "Home loans offer tax benefits on principal (Sec 80C) and interest (Sec 24b) under the Old Tax Regime.",
                    "Prepaying 5% of your outstanding principal annually can cut your tenure down by nearly 40%."
                )
            )
        }
    }
}

// -------------------------------------------------------------
// 16. LOAN PREPAYMENT CALCULATOR
// -------------------------------------------------------------
@Composable
fun LoanPrepaymentCalculatorView() {
    var loanAmount by remember { mutableStateOf(4_000_000.0) }
    var interestRate by remember { mutableStateOf(8.75) }
    var tenureYears by remember { mutableStateOf(20) }
    var monthlyExtra by remember { mutableStateOf(5_000.0) }

    val result = remember(loanAmount, interestRate, tenureYears, monthlyExtra) {
        FinancialCalculators.calculatePrepayment(loanAmount, interestRate, tenureYears, monthlyExtra)
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        CalculatorSliderField(
            label = "Loan Amount",
            valueText = CurrencyFormatter.formatInr(loanAmount),
            currentValue = loanAmount.toFloat(),
            valueRange = 500_000f..15_000_000f,
            steps = 29,
            onValueChange = { loanAmount = it.toDouble() }
        )

        CalculatorSliderField(
            label = "Extra Monthly Prepayment",
            valueText = CurrencyFormatter.formatInr(monthlyExtra),
            currentValue = monthlyExtra.toFloat(),
            valueRange = 1000f..50_000f,
            steps = 49,
            onValueChange = { monthlyExtra = it.toDouble() }
        )

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Prepayment Impact", color = LimeAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                ResultMetricRow("Total Interest Saved", CurrencyFormatter.formatInr(result.totalInterestSaved), EmeraldPrimary, isBold = true)
                ResultMetricRow("Loan Closes In", "${(result.newTenureMonths / 12.0).roundToInt()} Years (${result.monthsSaved} months early!)", SageGreen)
                ResultMetricRow("Original Interest", CurrencyFormatter.formatInr(result.originalTotalInterest), TextMuted)
                ResultMetricRow("New Total Interest", CurrencyFormatter.formatInr(result.newTotalInterest), TextPrimary)
            }
        }
    }
}

// -------------------------------------------------------------
// 17. FD CALCULATOR
// -------------------------------------------------------------
@Composable
fun FdCalculatorView() {
    var principal by remember { mutableStateOf(100_000.0) }
    var rate by remember { mutableStateOf(7.25) }
    var years by remember { mutableStateOf(3) }

    val result = remember(principal, rate, years) {
        FinancialCalculators.calculateFd(principal, rate, years)
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        CalculatorSliderField(
            label = "Deposit Amount",
            valueText = CurrencyFormatter.formatInr(principal),
            currentValue = principal.toFloat(),
            valueRange = 10_000f..2_000_000f,
            steps = 39,
            onValueChange = { principal = it.toDouble() }
        )

        CalculatorSliderField(
            label = "Interest Rate (Quarterly Compounded)",
            valueText = "${String.format(java.util.Locale.US, "%.2f", rate)}%",
            currentValue = rate.toFloat(),
            valueRange = 4f..10f,
            steps = 24,
            onValueChange = { rate = it.toDouble() }
        )

        CalculatorSliderField(
            label = "Duration",
            valueText = "$years Years",
            currentValue = years.toFloat(),
            valueRange = 1f..10f,
            steps = 9,
            onValueChange = { years = it.roundToInt() }
        )

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Fixed Deposit Maturity", color = SageGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                ResultMetricRow("Principal Deposited", CurrencyFormatter.formatInr(result.principal), TextSecondary)
                ResultMetricRow("Interest Earned", CurrencyFormatter.formatInr(result.interestEarned), EmeraldPrimary)
                HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 1.dp)
                ResultMetricRow("Maturity Amount", CurrencyFormatter.formatInr(result.maturityAmount), TextPrimary, isBold = true)
            }
        }

        // Recharts-Style Growth Visualization
        val fdSchedule = remember(principal, rate, years) {
            FinancialCalculators.generateFdGrowthSchedule(principal, rate, years)
        }
        SavingsGrowthVisualization(points = fdSchedule, title = "FD Compounding Growth")
    }
}

// -------------------------------------------------------------
// 18. PPF CALCULATOR
// -------------------------------------------------------------
@Composable
fun PpfCalculatorView() {
    var yearlyDeposit by remember { mutableStateOf(150_000.0) }
    val result = remember(yearlyDeposit) {
        FinancialCalculators.calculatePpf(yearlyDeposit, 15, 7.1)
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        CalculatorSliderField(
            label = "Yearly Contribution (Max ₹1.5L / year)",
            valueText = CurrencyFormatter.formatInr(yearlyDeposit),
            currentValue = yearlyDeposit.toFloat(),
            valueRange = 500f..150_000f,
            steps = 29,
            onValueChange = { yearlyDeposit = it.toDouble() }
        )

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "15-Year Tax-Free PPF (7.1% p.a.)", color = LimeAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                ResultMetricRow("Total Deposited (15 yrs)", CurrencyFormatter.formatInr(result.totalDeposited), TextSecondary)
                ResultMetricRow("Total Tax-Free Interest", CurrencyFormatter.formatInr(result.totalInterest), EmeraldPrimary)
                HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 1.dp)
                ResultMetricRow("Final Maturity Value", CurrencyFormatter.formatInr(result.maturityAmount), TextPrimary, isBold = true)
            }
        }

        // Recharts-Style Growth Visualization
        val ppfSchedule = remember(yearlyDeposit) {
            FinancialCalculators.generatePpfGrowthSchedule(yearlyDeposit, 15)
        }
        SavingsGrowthVisualization(points = ppfSchedule, title = "15-Year PPF Growth Timeline")
    }
}

// -------------------------------------------------------------
// 19. RETIREMENT CALCULATOR
// -------------------------------------------------------------
@Composable
fun RetirementCalculatorView() {
    var age by remember { mutableStateOf(30) }
    var retireAge by remember { mutableStateOf(58) }
    var monthlyExpense by remember { mutableStateOf(50_000.0) }
    var inflation by remember { mutableStateOf(6.0) }

    val result = remember(age, retireAge, monthlyExpense, inflation) {
        FinancialCalculators.calculateRetirement(age, retireAge, monthlyExpense, inflation)
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        CalculatorSliderField(
            label = "Current Age",
            valueText = "$age Years",
            currentValue = age.toFloat(),
            valueRange = 20f..55f,
            steps = 35,
            onValueChange = { age = it.roundToInt() }
        )

        CalculatorSliderField(
            label = "Desired Retirement Age",
            valueText = "$retireAge Years",
            currentValue = retireAge.toFloat(),
            valueRange = 45f..70f,
            steps = 25,
            onValueChange = { retireAge = it.roundToInt() }
        )

        CalculatorSliderField(
            label = "Current Monthly Living Expense",
            valueText = CurrencyFormatter.formatInr(monthlyExpense),
            currentValue = monthlyExpense.toFloat(),
            valueRange = 20_000f..300_000f,
            steps = 28,
            onValueChange = { monthlyExpense = it.toDouble() }
        )

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Retirement Target Corpus", color = LimeAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                ResultMetricRow("Years Left to Retire", "${result.yearsToRetire} Years", TextSecondary)
                ResultMetricRow("Future Monthly Expense (Inflation 6%)", CurrencyFormatter.formatInr(result.futureMonthlyExpense) + "/mo", Color(0xFFFDA4AF))
                HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 1.dp)
                ResultMetricRow("Required Retirement Corpus", CurrencyFormatter.formatInr(result.requiredCorpus), EmeraldLight, isBold = true)
                ResultMetricRow("Suggested Monthly SIP to Achieve", CurrencyFormatter.formatInr(result.suggestedMonthlySavings) + "/mo", LimeAccent)
            }
        }
    }
}

// -------------------------------------------------------------
// 20. ₹1 CRORE GOAL CALCULATOR
// -------------------------------------------------------------
@Composable
fun OneCroreGoalCalculatorView() {
    var years by remember { mutableStateOf(15) }
    var returnRate by remember { mutableStateOf(12.0) }

    val result = remember(years, returnRate) {
        FinancialCalculators.calculateOneCroreGoal(years, returnRate)
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        CalculatorSliderField(
            label = "Time Horizon to Reach ₹1 Crore",
            valueText = "$years Years",
            currentValue = years.toFloat(),
            valueRange = 3f..25f,
            steps = 22,
            onValueChange = { years = it.roundToInt() }
        )

        CalculatorSliderField(
            label = "Expected Return Rate",
            valueText = "${returnRate.roundToInt()}% p.a.",
            currentValue = returnRate.toFloat(),
            valueRange = 8f..18f,
            steps = 10,
            onValueChange = { returnRate = it.toDouble() }
        )

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Roadmap to ₹1,00,00,000", color = LimeAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                ResultMetricRow("Required Monthly SIP", CurrencyFormatter.formatInr(result.requiredMonthlySip) + "/month", EmeraldPrimary, isBold = true)
                ResultMetricRow("Your Total Principal Invested", CurrencyFormatter.formatInr(result.totalInvested), TextSecondary)
                ResultMetricRow("Wealth Created by Compounding", CurrencyFormatter.formatInr(result.wealthGained), SageGreen)
            }
        }
    }
}

// -------------------------------------------------------------
// 21. JOB OFFER COMPARISON
// -------------------------------------------------------------
@Composable
fun JobOfferCompareCalculatorView() {
    var ctcA by remember { mutableStateOf(1_800_000.0) }
    var varA by remember { mutableStateOf(10.0) }
    var ctcB by remember { mutableStateOf(2_200_000.0) }
    var varB by remember { mutableStateOf(25.0) }

    val result = remember(ctcA, varA, ctcB, varB) {
        FinancialCalculators.calculateJobOfferComparison("Company A", ctcA, varA, "Company B", ctcB, varB)
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        CalculatorSliderField(
            label = "Offer A CTC",
            valueText = CurrencyFormatter.formatInr(ctcA),
            currentValue = ctcA.toFloat(),
            valueRange = 500_000f..5_000_000f,
            steps = 45,
            onValueChange = { ctcA = it.toDouble() }
        )

        CalculatorSliderField(
            label = "Offer A Variable / Performance Bonus %",
            valueText = "${varA.roundToInt()}%",
            currentValue = varA.toFloat(),
            valueRange = 0f..40f,
            steps = 8,
            onValueChange = { varA = it.toDouble() }
        )

        HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 1.dp)

        CalculatorSliderField(
            label = "Offer B CTC",
            valueText = CurrencyFormatter.formatInr(ctcB),
            currentValue = ctcB.toFloat(),
            valueRange = 500_000f..5_000_000f,
            steps = 45,
            onValueChange = { ctcB = it.toDouble() }
        )

        CalculatorSliderField(
            label = "Offer B Variable / Performance Bonus %",
            valueText = "${varB.roundToInt()}%",
            currentValue = varB.toFloat(),
            valueRange = 0f..40f,
            steps = 8,
            onValueChange = { varB = it.toDouble() }
        )

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Take-Home Realities", color = LimeAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                ResultMetricRow("Offer A Guaranteed Take-Home", "${CurrencyFormatter.formatInr(result.offerAFixedMonthly)}/mo", TextSecondary)
                ResultMetricRow("Offer B Guaranteed Take-Home", "${CurrencyFormatter.formatInr(result.offerBFixedMonthly)}/mo", TextSecondary)
                HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 1.dp)
                ResultMetricRow("Monthly Difference", "+${CurrencyFormatter.formatInr(result.monthlyDiff)} in ${result.betterOffer}", EmeraldPrimary, isBold = true)
            }
        }
    }
}

// -------------------------------------------------------------
// 22. FINANCIAL HEALTH SCORE AUDIT
// -------------------------------------------------------------
@Composable
fun FinancialHealthScoreAuditView() {
    var income by remember { mutableStateOf(120_000.0) }
    var expenses by remember { mutableStateOf(50_000.0) }
    var emi by remember { mutableStateOf(20_000.0) }
    var emergencyFund by remember { mutableStateOf(350_000.0) }
    var investment by remember { mutableStateOf(35_000.0) }
    var hasHealthInsurance by remember { mutableStateOf(true) }
    var hasTermInsurance by remember { mutableStateOf(true) }

    val result = remember(income, expenses, emi, emergencyFund, investment, hasHealthInsurance, hasTermInsurance) {
        FinancialCalculators.calculateFinancialHealthScore(
            monthlyIncome = income,
            monthlyExpenses = expenses,
            monthlyEmi = emi,
            emergencyFund = emergencyFund,
            monthlyInvestment = investment,
            hasHealthInsurance = hasHealthInsurance,
            hasTermInsurance = hasTermInsurance
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        CalculatorSliderField(
            label = "Monthly Income",
            valueText = CurrencyFormatter.formatInr(income),
            currentValue = income.toFloat(),
            valueRange = 25_000f..500_000f,
            steps = 19,
            onValueChange = { income = it.toDouble() }
        )

        CalculatorSliderField(
            label = "Monthly Living Expenses",
            valueText = CurrencyFormatter.formatInr(expenses),
            currentValue = expenses.toFloat(),
            valueRange = 10_000f..300_000f,
            steps = 29,
            onValueChange = { expenses = it.toDouble() }
        )

        CalculatorSliderField(
            label = "Monthly EMIs",
            valueText = CurrencyFormatter.formatInr(emi),
            currentValue = emi.toFloat(),
            valueRange = 0f..200_000f,
            steps = 20,
            onValueChange = { emi = it.toDouble() }
        )

        // Insurance Toggles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "Comprehensive Health Insurance", color = TextSecondary, fontSize = 13.sp)
            Switch(
                checked = hasHealthInsurance,
                onCheckedChange = { hasHealthInsurance = it },
                colors = SwitchDefaults.colors(checkedThumbColor = EmeraldPrimary)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "Pure Term Life Cover (>=15x income)", color = TextSecondary, fontSize = 13.sp)
            Switch(
                checked = hasTermInsurance,
                onCheckedChange = { hasTermInsurance = it },
                colors = SwitchDefaults.colors(checkedThumbColor = EmeraldPrimary)
            )
        }

        // Health Score Result
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FinancialHealthGauge(score = result.overallScore, size = 110.dp)
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(text = "Audit Grade", color = TextSecondary, fontSize = 11.sp)
                        Text(text = result.rating, color = LimeAccent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(text = result.summary, color = TextMuted, fontSize = 11.sp)
                    }
                }

                HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 1.dp)

                Text(text = "Score Breakdown (25 pts per pillar):", color = SageGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                result.breakdowns.forEach { b ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "${b.title} (${b.statusText})", color = TextSecondary, fontSize = 11.sp)
                        Text(text = "${b.score} / ${b.maxScore}", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 1.dp)

                Text(text = "Personalized Recommendations:", color = LimeAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                result.recommendations.forEach { rec ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(text = "•", color = EmeraldPrimary, fontSize = 14.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = rec, color = TextSecondary, fontSize = 11.sp, lineHeight = 16.sp)
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// REUSABLE HELPER VIEWS
// -------------------------------------------------------------
@Composable
fun CalculatorSliderField(
    label: String,
    valueText: String,
    currentValue: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, color = TextSecondary, fontSize = 13.sp)
            Text(text = valueText, color = LimeAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = currentValue,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = EmeraldPrimary,
                activeTrackColor = EmeraldPrimary,
                inactiveTrackColor = Color(0x22FFFFFF)
            )
        )
    }
}

@Composable
fun ResultMetricRow(
    title: String,
    value: String,
    valueColor: Color = TextPrimary,
    isBold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = TextSecondary,
            fontSize = 12.sp
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = if (isBold) 14.sp else 12.sp,
            fontWeight = if (isBold) FontWeight.ExtraBold else FontWeight.SemiBold
        )
    }
}

// -------------------------------------------------------------
// 23. "CROREPATI" SIP CALCULATOR VIEW
// -------------------------------------------------------------
@Composable
fun CrorepatiSipCalculatorView() {
    var targetCorpus by remember { mutableStateOf(10_000_000.0) } // Default ₹1 Crore
    var targetYears by remember { mutableStateOf(15) }
    var expectedReturn by remember { mutableStateOf(12.0) }
    var existingSavings by remember { mutableStateOf(0.0) }

    val result = remember(targetCorpus, targetYears, expectedReturn, existingSavings) {
        FinancialCalculators.calculateCrorepatiSip(
            targetCorpus = targetCorpus,
            targetYears = targetYears,
            expectedReturnRate = expectedReturn,
            existingSavings = existingSavings
        )
    }

    val crorepatiSchedule = remember(targetCorpus, result.requiredMonthlySip, expectedReturn, targetYears) {
        FinancialCalculators.generateCrorepatiSchedule(
            targetCorpus = targetCorpus,
            monthlySip = result.requiredMonthlySip,
            annualReturnRate = expectedReturn,
            tenureYears = targetYears
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Milestone Target Selector Pills
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Select Your Target Wealth Goal",
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val presets = listOf(
                    10_000_000.0 to "₹1 Crore 👑",
                    20_000_000.0 to "₹2 Crore 🌟",
                    50_000_000.0 to "₹5 Crore 🚀",
                    100_000_000.0 to "₹10 Crore 💎"
                )
                presets.forEach { (amount, label) ->
                    val isSelected = targetCorpus == amount
                    Surface(
                        onClick = { targetCorpus = amount },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) EmeraldPrimary else DarkSurface,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isSelected) LimeAccent else GlassBorderEmerald
                        )
                    ) {
                        Text(
                            text = label,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            color = if (isSelected) Color(0xFF032219) else TextSecondary,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // Sliders
        CalculatorSliderField(
            label = "Time Horizon to Become a Crorepati",
            valueText = "$targetYears Years",
            currentValue = targetYears.toFloat(),
            valueRange = 3f..30f,
            steps = 26,
            onValueChange = { targetYears = it.roundToInt() }
        )

        CalculatorSliderField(
            label = "Expected Annual Return (p.a.)",
            valueText = "${expectedReturn.roundToInt()}% p.a.",
            currentValue = expectedReturn.toFloat(),
            valueRange = 8f..18f,
            steps = 10,
            onValueChange = { expectedReturn = it.toDouble() }
        )

        CalculatorSliderField(
            label = "Existing Savings / Lumpsum Portfolio",
            valueText = CurrencyFormatter.formatInr(existingSavings),
            currentValue = (existingSavings / 100_000.0).toFloat(),
            valueRange = 0f..50f,
            steps = 49,
            onValueChange = { existingSavings = it.toDouble() * 100_000.0 }
        )

        // Primary Results Glass Card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            border = androidx.compose.foundation.BorderStroke(1.dp, LimeAccent.copy(alpha = 0.4f))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Crorepati Milestone Blueprint",
                        color = LimeAccent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0x33A3E635))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "${String.format("%.1f", result.wealthMultiplier)}x Multiplier",
                            color = LimeAccent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val slices = listOf(
                        ChartSlice("Principal", result.totalInvested, Color(0xFF64748B)),
                        ChartSlice("Gains", result.wealthGained, EmeraldPrimary)
                    )
                    DonutChart(
                        slices = slices,
                        modifier = Modifier.size(110.dp),
                        strokeWidth = 16.dp,
                        centerTitle = CurrencyFormatter.formatCompactInr(result.targetCorpus),
                        centerSubtitle = "Corpus"
                    )

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ResultMetricRow(
                            title = "Required Monthly SIP",
                            value = "${CurrencyFormatter.formatInr(result.requiredMonthlySip)} /mo",
                            valueColor = EmeraldPrimary,
                            isBold = true
                        )
                        ResultMetricRow(
                            title = "Your Total Invested",
                            value = CurrencyFormatter.formatInr(result.totalInvested),
                            valueColor = TextSecondary
                        )
                        ResultMetricRow(
                            title = "Compounding Wealth Gain",
                            value = CurrencyFormatter.formatInr(result.wealthGained),
                            valueColor = SageGreen,
                            isBold = true
                        )
                    }
                }
            }
        }

        // Step-Up Accelerator Card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x3338BDF8))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.FlashOn,
                        contentDescription = null,
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "10% Annual Step-Up Accelerator",
                        color = Color(0xFF38BDF8),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "By increasing your SIP by just 10% each year as your salary hikes, your initial monthly burden is ~38% lower: start with ${CurrencyFormatter.formatInr(result.requiredSipWith10PercentStepUp)}/mo or reach ₹1 Crore ${String.format("%.1f", result.yearsSavedWithStepUp)} years faster!",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }
        }

        // Recharts-Style Growth Visualization
        SavingsGrowthVisualization(
            points = crorepatiSchedule,
            title = "\"Crorepati\" Wealth Trajectory",
            subtitle = "Year-by-year curve showing principal invested vs compounding growth to ${CurrencyFormatter.formatCompactInr(targetCorpus)}"
        )

        // Contextual Affiliate Placement
        AffiliateContextualCard(
            offer = AffiliateRepository.featuredOffers[0],
            customTitle = "🚀 Start This Crorepati SIP with 0% Commission Direct Funds"
        )

        // Download Report Button
        DownloadReportButton(
            calculatorTitle = "\"Crorepati\" SIP Roadmap",
            category = "Investment Milestone",
            modifier = Modifier.fillMaxWidth()
        ) { email, mobile ->
            PdfReportData(
                calculatorTitle = "\"Crorepati\" Wealth Blueprint (${CurrencyFormatter.formatCompactInr(targetCorpus)})",
                category = "Investment Milestone & Compounding",
                userEmail = email,
                userMobile = mobile,
                summaryMetrics = listOf(
                    PdfReportItem("Target Milestone Corpus", CurrencyFormatter.formatInr(targetCorpus), isHighlight = true),
                    PdfReportItem("Required Monthly SIP", "${CurrencyFormatter.formatInr(result.requiredMonthlySip)} /mo", isHighlight = true),
                    PdfReportItem("Time Horizon", "$targetYears Years"),
                    PdfReportItem("Expected Return Rate", "${expectedReturn.roundToInt()}% p.a."),
                    PdfReportItem("Total Principal Invested", CurrencyFormatter.formatInr(result.totalInvested)),
                    PdfReportItem("Wealth Created by Compounding", CurrencyFormatter.formatInr(result.wealthGained), isHighlight = true),
                    PdfReportItem("Starting SIP with 10% Step-Up", "${CurrencyFormatter.formatInr(result.requiredSipWith10PercentStepUp)} /mo"),
                    PdfReportItem("Wealth Multiplier", "${String.format("%.1f", result.wealthMultiplier)}x your principal")
                ),
                additionalNotes = listOf(
                    "Recommendation: Opt for Direct Plans of Nifty 50 or broad market index funds to avoid 1-1.5% regular plan distributor commissions.",
                    "Starting with a 10% annual step-up allows early career investors to comfortably reach ₹1 Crore on modest starting income.",
                    "Review asset allocation every 3-5 years and rebalance into debt as the target milestone nears."
                ),
                tableHeaders = listOf("Year", "Invested So Far", "Returns Earned", "Corpus Reached"),
                tableRows = crorepatiSchedule.filter { it.year == 1 || it.year % 5 == 0 || it.year == targetYears }.map {
                    listOf(
                        "${it.year} Yrs",
                        CurrencyFormatter.formatCompactInr(it.investedAmount),
                        CurrencyFormatter.formatCompactInr(it.returnsEarned),
                        CurrencyFormatter.formatCompactInr(it.totalValue)
                    )
                }
            )
        }
    }
}

// -------------------------------------------------------------
// 24. SWP (SYSTEMATIC WITHDRAWAL PLAN) CALCULATOR VIEW
// -------------------------------------------------------------
@Composable
fun SwpCalculatorView() {
    var initialCorpus by remember { mutableStateOf(5_000_000.0) } // Default ₹50 Lakh
    var monthlyWithdrawal by remember { mutableStateOf(35_000.0) } // Default ₹35,000/mo
    var expectedReturn by remember { mutableStateOf(8.5) }         // Default 8.5% p.a.
    var tenureYears by remember { mutableStateOf(15) }             // Default 15 Years

    val result = remember(initialCorpus, monthlyWithdrawal, expectedReturn, tenureYears) {
        FinancialCalculators.calculateSwp(
            initialCorpus = initialCorpus,
            monthlyWithdrawal = monthlyWithdrawal,
            annualReturnRate = expectedReturn,
            tenureYears = tenureYears
        )
    }

    val swpSchedule = remember(initialCorpus, monthlyWithdrawal, expectedReturn, tenureYears) {
        FinancialCalculators.generateSwpSchedule(
            initialCorpus = initialCorpus,
            monthlyWithdrawal = monthlyWithdrawal,
            annualReturnRate = expectedReturn,
            tenureYears = tenureYears
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Quick Corpus Presets
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Retirement / Investment Corpus",
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val presets = listOf(
                    2_500_000.0 to "₹25 Lakh",
                    5_000_000.0 to "₹50 Lakh 🌿",
                    10_000_000.0 to "₹1 Crore 👑",
                    20_000_000.0 to "₹2 Crore 💎"
                )
                presets.forEach { (amount, label) ->
                    val isSelected = initialCorpus == amount
                    Surface(
                        onClick = { initialCorpus = amount },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) EmeraldPrimary else DarkSurface,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isSelected) LimeAccent else GlassBorderEmerald
                        )
                    ) {
                        Text(
                            text = label,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            color = if (isSelected) Color(0xFF032219) else TextSecondary,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // Sliders
        CalculatorSliderField(
            label = "Total Starting Investment (Corpus)",
            valueText = CurrencyFormatter.formatInr(initialCorpus),
            currentValue = (initialCorpus / 100_000.0).toFloat(),
            valueRange = 5f..300f,
            steps = 58,
            onValueChange = { initialCorpus = it.toDouble() * 100_000.0 }
        )

        CalculatorSliderField(
            label = "Monthly Withdrawal Amount",
            valueText = "${CurrencyFormatter.formatInr(monthlyWithdrawal)} /mo",
            currentValue = (monthlyWithdrawal / 1_000.0).toFloat(),
            valueRange = 5f..200f,
            steps = 38,
            onValueChange = { monthlyWithdrawal = it.toDouble() * 1_000.0 }
        )

        CalculatorSliderField(
            label = "Expected Annual Return (p.a.)",
            valueText = "${String.format("%.1f", expectedReturn)}% p.a.",
            currentValue = expectedReturn.toFloat(),
            valueRange = 5f..15f,
            steps = 19,
            onValueChange = { expectedReturn = it.toDouble() }
        )

        CalculatorSliderField(
            label = "Withdrawal Period (Tenure)",
            valueText = "$tenureYears Years",
            currentValue = tenureYears.toFloat(),
            valueRange = 1f..30f,
            steps = 29,
            onValueChange = { tenureYears = it.roundToInt() }
        )

        // Sustainability Alert Banner
        val bannerBg = if (result.isDepleted) Color(0x33EF4444) else Color(0x2210B981)
        val bannerBorder = if (result.isDepleted) Color(0x66EF4444) else Color(0x4410B981)
        val bannerIcon = if (result.isDepleted) Icons.Default.Warning else Icons.Default.CheckCircle
        val bannerTint = if (result.isDepleted) Color(0xFFF87171) else SageGreen

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(bannerBg)
                .border(1.dp, bannerBorder, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = bannerIcon,
                contentDescription = null,
                tint = bannerTint,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = if (result.isDepleted) "Corpus Depletion Warning" else "Capital Sustainability Status",
                    color = bannerTint,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = result.statusSummary,
                    color = TextPrimary,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
        }

        // SWP Metrics Card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Cashflow & Final Corpus Summary",
                    color = SageGreen,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val slices = listOf(
                        ChartSlice("Total Withdrawn", result.totalWithdrawn, Color(0xFF38BDF8)),
                        ChartSlice("Remaining Corpus", result.finalRemainingCorpus, EmeraldPrimary)
                    )
                    DonutChart(
                        slices = slices,
                        modifier = Modifier.size(110.dp),
                        strokeWidth = 16.dp,
                        centerTitle = CurrencyFormatter.formatCompactInr(result.totalValueCreated),
                        centerSubtitle = "Total Value"
                    )

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ResultMetricRow(
                            title = "Total Withdrawn",
                            value = CurrencyFormatter.formatInr(result.totalWithdrawn),
                            valueColor = Color(0xFF38BDF8),
                            isBold = true
                        )
                        ResultMetricRow(
                            title = "Remaining Corpus",
                            value = CurrencyFormatter.formatInr(result.finalRemainingCorpus),
                            valueColor = EmeraldPrimary,
                            isBold = true
                        )
                        HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 1.dp)
                        ResultMetricRow(
                            title = "Total Wealth Value",
                            value = CurrencyFormatter.formatInr(result.totalValueCreated),
                            valueColor = TextPrimary
                        )
                    }
                }
            }
        }

        // Recharts-Style SWP Visualization
        SavingsGrowthVisualization(
            points = swpSchedule,
            title = "SWP Cashflow vs Remaining Corpus",
            subtitle = "Track cumulative withdrawals against remaining investment corpus over $tenureYears years"
        )

        // Contextual Affiliate Placement for SWP
        AffiliateContextualCard(
            offer = AffiliateRepository.featuredOffers[1],
            customTitle = "💰 Maximize Monthly SWP Cashflow: High-Yield Hybrid & Debt Funds"
        )

        // Download Report Button
        DownloadReportButton(
            calculatorTitle = "SWP Cashflow & Retirement Report",
            category = "Systematic Withdrawal Plan",
            modifier = Modifier.fillMaxWidth()
        ) { email, mobile ->
            PdfReportData(
                calculatorTitle = "SWP (Systematic Withdrawal Plan) Analysis",
                category = "Retirement & Monthly Cashflow",
                userEmail = email,
                userMobile = mobile,
                summaryMetrics = listOf(
                    PdfReportItem("Initial Corpus Invested", CurrencyFormatter.formatInr(initialCorpus)),
                    PdfReportItem("Monthly Withdrawal Payout", "${CurrencyFormatter.formatInr(monthlyWithdrawal)} /mo", isHighlight = true),
                    PdfReportItem("Tenure Duration", "$tenureYears Years"),
                    PdfReportItem("Expected Return Rate", "${String.format("%.1f", expectedReturn)}% p.a."),
                    PdfReportItem("Total Amount Withdrawn", CurrencyFormatter.formatInr(result.totalWithdrawn), isHighlight = true),
                    PdfReportItem("Final Remaining Corpus", CurrencyFormatter.formatInr(result.finalRemainingCorpus), isHighlight = true),
                    PdfReportItem("Total Value Created (Payout + Corpus)", CurrencyFormatter.formatInr(result.totalValueCreated)),
                    PdfReportItem("Capital Status", if (result.isDepleted) "Depleted in Year ${result.depletionYear}" else "Fully Sustainable")
                ),
                additionalNotes = listOf(
                    "Tax Efficiency: SWP in Equity-oriented mutual funds is significantly more tax-efficient than FD interest (LTCG has ₹1.25 Lakh tax-free bracket).",
                    "To ensure longevity, keep the withdrawal rate under the expected portfolio yield (typically 6-8% in conservative hybrid funds).",
                    "A 3-year emergency buffer in liquid funds ensures market downturns do not force unit sales at distressed prices."
                ),
                tableHeaders = listOf("Year", "Withdrawn So Far", "Interest Accrued", "Remaining Balance"),
                tableRows = swpSchedule.filter { it.year == 1 || it.year % 5 == 0 || it.year == tenureYears }.map {
                    listOf(
                        "${it.year} Yrs",
                        CurrencyFormatter.formatCompactInr(it.investedAmount),
                        CurrencyFormatter.formatCompactInr(it.returnsEarned),
                        CurrencyFormatter.formatCompactInr(it.totalValue)
                    )
                }
            )
        }
    }
}
