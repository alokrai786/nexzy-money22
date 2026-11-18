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
import com.example.ui.components.SaveLoanReminderSection
import com.example.ui.components.SavingsGrowthVisualization
import com.example.ui.components.StandardCalculatorResultCard
import com.example.ui.components.StandardResultData
import com.example.ui.components.ResultBreakdownItem
import com.example.ui.components.ResultMetricChip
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
            BottomSheetDefaults.DragHandle(color = DividerColor)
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
                    if (calculatorType.isReleaseEnabled) {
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

            // Defense-in-depth release containment guard
            if (!calculatorType.isReleaseEnabled) {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calculator_unavailable_notice_${calculatorType.id}"),
                    cornerRadius = 16.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Temporarily Unavailable",
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = CalculatorType.unavailableMessage(calculatorType),
                            color = TextSecondary,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("dismiss_unavailable_calculator_btn")
                        ) {
                            Text("Close", color = DarkBg, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
            // Dynamic Calculator Body
            when (calculatorType) {
                CalculatorType.SIP,
                CalculatorType.CROREPATI_SIP,
                CalculatorType.STEP_UP_SIP,
                CalculatorType.ONE_CRORE_GOAL -> SipCalculatorView()
                CalculatorType.SWP -> SwpCalculatorView()
                CalculatorType.INCOME_TAX -> IncomeTaxCalculatorView()
                CalculatorType.HRA -> HraCalculatorView()
                CalculatorType.CAPITAL_GAINS,
                CalculatorType.CRYPTO_TAX -> CapitalGainsCalculatorView()
                CalculatorType.PERSONAL_LOAN,
                CalculatorType.CAR_LOAN,
                CalculatorType.HOME_LOAN_EMI,
                CalculatorType.LOAN_PREPAYMENT -> HomeLoanEmiCalculatorView()
                CalculatorType.RENT_VS_BUY -> RentVsBuyCalculatorView()
                CalculatorType.RULE_OF_72_114,
                CalculatorType.LUMPSUM -> LumpsumCalculatorView()
                CalculatorType.NPS -> NpsCalculatorView()
                CalculatorType.EPF -> EpfCalculatorView()
                CalculatorType.CAGR -> CagrCalculatorView()
                CalculatorType.FD,
                CalculatorType.RD -> FdCalculatorView()
                CalculatorType.PPF -> PpfCalculatorView()
                CalculatorType.RETIREMENT,
                CalculatorType.FIRE_ENGINE -> RetirementCalculatorView()
                CalculatorType.SALARY_HIKE,
                CalculatorType.CTC_INHAND -> CtcInHandCalculatorView()
                CalculatorType.JOB_OFFER_COMPARE -> JobOfferCompareCalculatorView()
                CalculatorType.HEALTH_SCORE -> FinancialHealthScoreAuditView()
                CalculatorType.SAVINGS_GOAL_TRACKER -> SavingsGoalTrackerView()
                CalculatorType.CURRENCY_CONVERTER -> CurrencyConverterView()
                CalculatorType.EMI_REMINDER -> EmiReminderView()
                CalculatorType.LOAN_SWITCH -> LoanSwitchCalculatorView()
                CalculatorType.GST -> GstCalculatorView()
                CalculatorType.DEBT_AVALANCHE_SNOWBALL -> DebtPayoffCalculatorView()
                CalculatorType.SAVED_PLANS -> SavedPlansView()
                CalculatorType.GOLD_JEWELLERY -> GoldJewelleryCalculatorView()
                CalculatorType.STOCK_AVERAGE -> StockAverageCalculatorView()
                CalculatorType.GOLD_LOAN -> GoldLoanCalculatorView()
                CalculatorType.SSY -> SsyCalculatorView()
                CalculatorType.GRATUITY -> GratuityCalculatorView()
                CalculatorType.NPS_VATSALYA -> NpsVatsalyaCalculatorView()
                CalculatorType.BONUS -> BonusCalculatorView()
                CalculatorType.STOCK_PROFIT_LOSS -> StockProfitLossCalculatorView()
                CalculatorType.STOCK_BROKERAGE -> StockBrokerageCalculatorView()
                CalculatorType.DIVIDEND_INCOME -> DividendIncomeCalculatorView()
            }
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

        val growthSchedule = remember(monthlySip, expectedReturn, tenureYears) {
            FinancialCalculators.generateSipGrowthSchedule(monthlySip, expectedReturn, tenureYears)
        }

        val multiplier = if (result.investedAmount > 0) result.totalValue / result.investedAmount else 1.0

        val standardData = StandardResultData(
            calculatorTitle = "SIP Wealth Planner",
            category = "Investing & Wealth",
            badgeTitle = "PROJECTED WEALTH",
            badgeIcon = Icons.Default.TrendingUp,
            highlightBadgeText = "${String.format(java.util.Locale.US, "%.1f", multiplier)}x Growth",
            primaryResultLabel = "Estimated Total Maturity Corpus",
            primaryResultValue = CurrencyFormatter.formatInr(result.totalValue),
            primaryResultSubValue = "Wealth Gained: +${CurrencyFormatter.formatInr(result.estReturns)}",
            chartSlices = listOf(
                ChartSlice("Invested", result.investedAmount, Color(0xFF64748B)),
                ChartSlice("Returns", result.estReturns, EmeraldPrimary)
            ),
            chartCenterTitle = CurrencyFormatter.formatCompactInr(result.totalValue),
            breakdownItems = listOf(
                ResultBreakdownItem("Total Invested", CurrencyFormatter.formatInr(result.investedAmount), Color(0xFF64748B)),
                ResultBreakdownItem("Wealth Gain (Returns)", "+${CurrencyFormatter.formatInr(result.estReturns)}", EmeraldPrimary, isPrimaryHighlight = true),
                ResultBreakdownItem("Maturity Corpus", CurrencyFormatter.formatInr(result.totalValue), LimeAccent, isPrimaryHighlight = true)
            ),
            metricChips = listOf(
                ResultMetricChip("Monthly SIP", CurrencyFormatter.formatInr(monthlySip), Icons.Default.Payments),
                ResultMetricChip("Return Rate", "${expectedReturn.roundToInt()}% p.a.", Icons.Default.TrendingUp),
                ResultMetricChip("Time Horizon", "$tenureYears Years", Icons.Default.Schedule)
            ),
            goalStatement = "Goal: Accumulate ${CurrencyFormatter.formatInr(result.totalValue)} in $tenureYears years with regular monthly SIP.",
            planSummaryText = "Monthly SIP: ${CurrencyFormatter.formatInr(monthlySip)}, Return: ${expectedReturn}%, Tenure: $tenureYears years, Invested: ${CurrencyFormatter.formatInr(result.investedAmount)}, Wealth Gain: ${CurrencyFormatter.formatInr(result.estReturns)}, Total: ${CurrencyFormatter.formatInr(result.totalValue)}.",
            additionalNotes = listOf(
                "Disciplined monthly contributions benefit exponentially from compounding.",
                "Review asset allocation periodically based on market cycles."
            ),
            progressionHeaders = listOf("Year", "Invested", "Returns", "Total Corpus"),
            progressionRows = growthSchedule.filter { it.year == 1 || it.year % 5 == 0 || it.year == tenureYears }.map {
                listOf("${it.year} Yrs", CurrencyFormatter.formatCompactInr(it.investedAmount), CurrencyFormatter.formatCompactInr(it.returnsEarned), CurrencyFormatter.formatCompactInr(it.totalValue))
            }
        )

        StandardCalculatorResultCard(
            data = standardData,
            customChart = {
                SavingsGrowthVisualization(points = growthSchedule)
            }
        )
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

        val stepUpSchedule = remember(initialMonthly, annualStepUp, expectedReturn, tenureYears) {
            FinancialCalculators.generateStepUpSipGrowthSchedule(initialMonthly, annualStepUp, expectedReturn, tenureYears)
        }

        val multiplier = if (result.totalInvested > 0) result.maturityValue / result.totalInvested else 1.0

        val standardData = StandardResultData(
            calculatorTitle = "Step-Up SIP Calculator",
            category = "Investing & Wealth",
            badgeTitle = "STEP-UP WEALTH",
            badgeIcon = Icons.Default.Timeline,
            highlightBadgeText = "+${annualStepUp.roundToInt()}% Yearly Step-Up (${String.format(java.util.Locale.US, "%.1f", multiplier)}x)",
            primaryResultLabel = "Projected Maturity Corpus",
            primaryResultValue = CurrencyFormatter.formatInr(result.maturityValue),
            primaryResultSubValue = "Final Year SIP: ${CurrencyFormatter.formatInr(result.finalMonthlySip)}/mo",
            chartSlices = listOf(
                ChartSlice("Invested", result.totalInvested, Color(0xFF64748B)),
                ChartSlice("Wealth Gain", result.estReturns, EmeraldPrimary)
            ),
            chartCenterTitle = CurrencyFormatter.formatCompactInr(result.maturityValue),
            breakdownItems = listOf(
                ResultBreakdownItem("Total Amount Invested", CurrencyFormatter.formatInr(result.totalInvested), Color(0xFF64748B)),
                ResultBreakdownItem("Wealth Gain (Returns)", "+${CurrencyFormatter.formatInr(result.estReturns)}", EmeraldPrimary, isPrimaryHighlight = true),
                ResultBreakdownItem("Final Year Monthly SIP", "${CurrencyFormatter.formatInr(result.finalMonthlySip)}/mo", SageGreen),
                ResultBreakdownItem("Maturity Corpus", CurrencyFormatter.formatInr(result.maturityValue), LimeAccent, isPrimaryHighlight = true)
            ),
            metricChips = listOf(
                ResultMetricChip("Starting SIP", CurrencyFormatter.formatInr(initialMonthly), Icons.Default.Payments),
                ResultMetricChip("Annual Step-Up", "${annualStepUp.roundToInt()}%", Icons.Default.NorthEast),
                ResultMetricChip("Tenure", "$tenureYears Years", Icons.Default.Schedule)
            ),
            goalStatement = "Goal: Accumulate ${CurrencyFormatter.formatInr(result.maturityValue)} with Step-Up SIP.",
            planSummaryText = "Starting SIP: ${CurrencyFormatter.formatInr(initialMonthly)}, Step-Up: ${annualStepUp}%, Tenure: $tenureYears years, Invested: ${CurrencyFormatter.formatInr(result.totalInvested)}, Returns: ${CurrencyFormatter.formatInr(result.estReturns)}, Total: ${CurrencyFormatter.formatInr(result.maturityValue)}.",
            additionalNotes = listOf(
                "Stepping up your monthly SIP with annual salary increments creates multi-crore wealth significantly earlier.",
                "Even an incremental 10% annual bump can double your ultimate retirement corpus."
            ),
            progressionHeaders = listOf("Year", "Invested", "Returns", "Total Value"),
            progressionRows = stepUpSchedule.filter { it.year == 1 || it.year % 5 == 0 || it.year == tenureYears }.map {
                listOf("${it.year} Yrs", CurrencyFormatter.formatCompactInr(it.investedAmount), CurrencyFormatter.formatCompactInr(it.returnsEarned), CurrencyFormatter.formatCompactInr(it.totalValue))
            }
        )

        StandardCalculatorResultCard(
            data = standardData,
            customChart = {
                SavingsGrowthVisualization(points = stepUpSchedule, title = "Step-Up Compounding Schedule")
            }
        )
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

        val bestTax = kotlin.math.min(result.newRegimeTax, result.oldRegimeTax)
        val inHand = salary - bestTax

        val standardData = StandardResultData(
            calculatorTitle = "Income Tax Calculator",
            category = "Loans & Taxes",
            badgeTitle = "TAX OPTIMIZATION",
            badgeIcon = Icons.Default.ReceiptLong,
            highlightBadgeText = if (result.taxSaved > 0) "Save ${CurrencyFormatter.formatCompactInr(result.taxSaved)}" else "FY 2025-26 Slabs",
            primaryResultLabel = "Recommended Tax Payable (${if (result.newRegimeTax <= result.oldRegimeTax) "New Regime" else "Old Regime"})",
            primaryResultValue = CurrencyFormatter.formatInr(bestTax),
            primaryResultSubValue = "Net Take-Home Annual: ${CurrencyFormatter.formatInr(inHand)} (${CurrencyFormatter.formatInr(inHand / 12.0)}/mo)",
            chartSlices = listOf(
                ChartSlice("Net Take-Home", inHand, EmeraldPrimary),
                ChartSlice("Tax Payable", bestTax.coerceAtLeast(1.0), Color(0xFFF43F5E)),
                ChartSlice("Deductions/Exemptions", (deductions80C + health80D + hra).coerceAtLeast(1.0), Color(0xFF38BDF8))
            ),
            chartCenterTitle = CurrencyFormatter.formatCompactInr(bestTax),
            breakdownItems = listOf(
                ResultBreakdownItem("New Regime Tax (₹75k Standard Ded)", CurrencyFormatter.formatInr(result.newRegimeTax), if (result.newRegimeTax <= result.oldRegimeTax) EmeraldPrimary else TextSecondary, isPrimaryHighlight = result.newRegimeTax <= result.oldRegimeTax),
                ResultBreakdownItem("Old Regime Tax (With 80C, 80D, HRA)", CurrencyFormatter.formatInr(result.oldRegimeTax), if (result.oldRegimeTax < result.newRegimeTax) EmeraldPrimary else TextSecondary, isPrimaryHighlight = result.oldRegimeTax < result.newRegimeTax),
                ResultBreakdownItem("Tax Saved by Optimal Regime", CurrencyFormatter.formatInr(result.taxSaved), LimeAccent, isPrimaryHighlight = true),
                ResultBreakdownItem("Recommendation", result.recommendation, SageGreen)
            ),
            metricChips = listOf(
                ResultMetricChip("Gross CTC", CurrencyFormatter.formatInr(salary), Icons.Default.Payments),
                ResultMetricChip("Std Deduction", "₹75,000", Icons.Default.Shield),
                ResultMetricChip("80C Claimed", CurrencyFormatter.formatInr(deductions80C), Icons.Default.Savings),
                ResultMetricChip("HRA Claimed", CurrencyFormatter.formatInr(hra), Icons.Default.Home)
            ),
            goalStatement = "Income Tax: Recommended ${result.recommendation} with ${CurrencyFormatter.formatInr(bestTax)} tax payable.",
            planSummaryText = "CTC: ${CurrencyFormatter.formatInr(salary)}, New Regime Tax: ${CurrencyFormatter.formatInr(result.newRegimeTax)}, Old Regime Tax: ${CurrencyFormatter.formatInr(result.oldRegimeTax)}, Recommended: ${result.recommendation}, Tax Saved: ${CurrencyFormatter.formatInr(result.taxSaved)}.",
            additionalNotes = listOf(
                "New Regime offers standard deduction of ₹75,000 for salaried employees and zero tax up to ₹7.75 Lakhs under rebate.",
                "Old Regime is advantageous if you claim significant HRA, Section 80C, 80D, and home loan interest."
            ),
            progressionHeaders = listOf("Component", "Old Regime", "New Regime", "Delta"),
            progressionRows = listOf(
                listOf("Standard Deduction", "₹50,000", "₹75,000", "+₹25,000"),
                listOf("80C + 80D Deductions", CurrencyFormatter.formatCompactInr(deductions80C + health80D), "N/A", "Old Only"),
                listOf("Total Tax Payable", CurrencyFormatter.formatCompactInr(result.oldRegimeTax), CurrencyFormatter.formatCompactInr(result.newRegimeTax), CurrencyFormatter.formatCompactInr(result.taxSaved))
            )
        )

        StandardCalculatorResultCard(data = standardData)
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

        val standardData = StandardResultData(
            calculatorTitle = "HRA Exemption Calculator",
            category = "Loans & Taxes",
            badgeTitle = "HRA TAX EXEMPTION",
            badgeIcon = Icons.Default.Apartment,
            highlightBadgeText = if (isMetro) "Metro (50% Basic)" else "Non-Metro (40% Basic)",
            primaryResultLabel = "Section 10(13A) Tax-Exempt HRA",
            primaryResultValue = CurrencyFormatter.formatInr(result.exemptHra),
            primaryResultSubValue = "Estimated Tax Saved (~30% slab): ${CurrencyFormatter.formatInr(result.approxTaxSaved)}",
            chartSlices = listOf(
                ChartSlice("Tax-Exempt HRA", result.exemptHra, EmeraldPrimary),
                ChartSlice("Taxable HRA", result.taxableHra.coerceAtLeast(1.0), Color(0xFFF43F5E))
            ),
            chartCenterTitle = CurrencyFormatter.formatCompactInr(result.exemptHra),
            breakdownItems = listOf(
                ResultBreakdownItem("Tax-Exempt HRA", CurrencyFormatter.formatInr(result.exemptHra), EmeraldPrimary, isPrimaryHighlight = true),
                ResultBreakdownItem("Taxable HRA Added to Income", CurrencyFormatter.formatInr(result.taxableHra), Color(0xFFFDA4AF)),
                ResultBreakdownItem("Approx Tax Saved (30% slab)", CurrencyFormatter.formatInr(result.approxTaxSaved), LimeAccent, isPrimaryHighlight = true),
                ResultBreakdownItem("Limiting Rule", result.calculationCondition, TextMuted)
            ),
            metricChips = listOf(
                ResultMetricChip("Basic Salary", CurrencyFormatter.formatInr(basicSalary), Icons.Default.Payments),
                ResultMetricChip("HRA Received", CurrencyFormatter.formatInr(hraReceived), Icons.Default.AccountBalance),
                ResultMetricChip("Rent Paid", CurrencyFormatter.formatInr(rentPaid), Icons.Default.Home)
            ),
            goalStatement = "HRA Exemption: Save approx ${CurrencyFormatter.formatInr(result.approxTaxSaved)} in taxes with ${CurrencyFormatter.formatInr(result.exemptHra)} exemption.",
            planSummaryText = "Basic: ${CurrencyFormatter.formatInr(basicSalary)}, HRA: ${CurrencyFormatter.formatInr(hraReceived)}, Rent: ${CurrencyFormatter.formatInr(rentPaid)}, Metro: $isMetro, Exempt HRA: ${CurrencyFormatter.formatInr(result.exemptHra)}, Tax Saved: ${CurrencyFormatter.formatInr(result.approxTaxSaved)}.",
            additionalNotes = listOf(
                "Section 10(13A) exemption is lowest of: 1) Actual HRA, 2) 50% basic (metro) / 40% (non-metro), 3) Rent paid minus 10% basic salary.",
                "HRA exemption is only applicable under the Old Tax Regime."
            )
        )

        StandardCalculatorResultCard(data = standardData)
    }
}

// -------------------------------------------------------------
// 5. CAPITAL GAINS TAX CALCULATOR -> See CapitalGainsCalculatorView.kt
// -------------------------------------------------------------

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

        val cryptoSlices = remember(result) {
            listOf(
                ChartSlice("Net In-Hand", result.netInHand, EmeraldPrimary),
                ChartSlice("Tax (31.2%)", result.totalTaxPayable, Color(0xFFF43F5E)),
                ChartSlice("TDS 1%", result.tds1Percent, Color(0xFFFBBF24))
            )
        }

        val standardData = StandardResultData(
            calculatorTitle = "Crypto Tax (Section 115BBH)",
            calculatorCategory = "Taxation & Compliance",
            description = "Flat 30% tax on Virtual Digital Assets (VDAs) + 4% cess with 1% TDS under Section 194S.",
            primaryResultLabel = "Net Realization In-Hand",
            primaryResultValue = CurrencyFormatter.formatInr(result.netInHand),
            donutSlices = cryptoSlices,
            donutCenterTitle = CurrencyFormatter.formatCompactInr(result.netInHand),
            donutCenterSubtitle = "Net Proceeds",
            breakdownItems = listOf(
                ResultBreakdownItem("Net In-Hand Proceeds", CurrencyFormatter.formatInr(result.netInHand), EmeraldPrimary, isPrimaryHighlight = true),
                ResultBreakdownItem("Flat 30% Tax + 4% Cess (31.2%)", CurrencyFormatter.formatInr(result.totalTaxPayable), Color(0xFFFDA4AF), isPrimaryHighlight = true),
                ResultBreakdownItem("1% TDS Withheld (Sec 194S)", CurrencyFormatter.formatInr(result.tds1Percent), Color(0xFFFBBF24)),
                ResultBreakdownItem("Net Crypto Capital Profit", CurrencyFormatter.formatInr(result.profit), TextPrimary)
            ),
            metricChips = listOf(
                ResultMetricChip("Acquisition Cost", CurrencyFormatter.formatCompactInr(buyCost), Icons.Default.Payments),
                ResultMetricChip("Sale Value", CurrencyFormatter.formatCompactInr(sellValue), Icons.Default.TrendingUp),
                ResultMetricChip("Gross Profit", CurrencyFormatter.formatCompactInr(result.profit), Icons.Default.CurrencyBitcoin),
                ResultMetricChip("Tax Rate", "31.2% Flat", Icons.Default.Shield)
            ),
            goalStatement = "Net realization from crypto sale: ${CurrencyFormatter.formatInr(result.netInHand)} after paying ${CurrencyFormatter.formatInr(result.totalTaxPayable)} tax.",
            planSummaryText = "Buy: ${CurrencyFormatter.formatInr(buyCost)}, Sell: ${CurrencyFormatter.formatInr(sellValue)}, Profit: ${CurrencyFormatter.formatInr(result.profit)}, Tax: ${CurrencyFormatter.formatInr(result.totalTaxPayable)}, Net In-Hand: ${CurrencyFormatter.formatInr(result.netInHand)}.",
            additionalNotes = listOf(
                "Section 115BBH does not allow deduction of any expenses (such as internet, mining rigs, electricity) except acquisition cost.",
                "Losses in one crypto cannot be set off against gains in another crypto or any other income head.",
                "TDS under Section 194S can be claimed as a credit when filing your Annual ITR-2 / ITR-3."
            )
        )

        StandardCalculatorResultCard(data = standardData)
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

    val amortizationSchedule = remember(principal, rate, years) {
        FinancialCalculators.generateAmortizationSchedule(principal, rate, years)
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

        val loanSlices = remember(principal, result.totalInterest) {
            listOf(
                ChartSlice("Principal", principal, Color(0xFF38BDF8)),
                ChartSlice("Interest", result.totalInterest, Color(0xFFF43F5E))
            )
        }

        val standardData = StandardResultData(
            calculatorTitle = "Personal Loan EMI Calculator",
            calculatorCategory = "Loans & Borrowing",
            description = "Accurate monthly reducing balance EMI with total interest and amortization schedule.",
            primaryResultLabel = "Monthly EMI",
            primaryResultValue = CurrencyFormatter.formatInr(result.emi) + "/mo",
            donutSlices = loanSlices,
            donutCenterTitle = CurrencyFormatter.formatCompactInr(result.emi),
            donutCenterSubtitle = "EMI / mo",
            breakdownItems = listOf(
                ResultBreakdownItem("Monthly EMI", CurrencyFormatter.formatInr(result.emi) + "/mo", EmeraldPrimary, isPrimaryHighlight = true),
                ResultBreakdownItem("Total Interest Payable", CurrencyFormatter.formatInr(result.totalInterest), Color(0xFFFDA4AF)),
                ResultBreakdownItem("Total Repayment Amount", CurrencyFormatter.formatInr(result.totalPayment), TextPrimary, isPrimaryHighlight = true),
                ResultBreakdownItem("Approx Processing Fee (~1.5%)", CurrencyFormatter.formatInr(result.processingFeeApprox), TextMuted)
            ),
            metricChips = listOf(
                ResultMetricChip("Loan Principal", CurrencyFormatter.formatCompactInr(principal), Icons.Default.Payments),
                ResultMetricChip("Interest Rate", "${String.format(java.util.Locale.US, "%.1f", rate)}% p.a.", Icons.Default.TrendingUp),
                ResultMetricChip("Tenure", "$years Yrs", Icons.Default.Schedule),
                ResultMetricChip("Total Interest", CurrencyFormatter.formatCompactInr(result.totalInterest), Icons.Default.AccountBalance)
            ),
            goalStatement = "Repay ${CurrencyFormatter.formatInr(principal)} loan at ${CurrencyFormatter.formatInr(result.emi)}/mo with total interest of ${CurrencyFormatter.formatInr(result.totalInterest)}.",
            planSummaryText = "Principal: ${CurrencyFormatter.formatInr(principal)}, Interest Rate: $rate%, Tenure: $years yrs, Monthly EMI: ${CurrencyFormatter.formatInr(result.emi)}, Total Repayment: ${CurrencyFormatter.formatInr(result.totalPayment)}.",
            additionalNotes = listOf(
                "Personal loan interest is charged on a reducing balance basis.",
                "Prepaying even 1 extra EMI every year can save substantial interest expenses."
            ),
            progressionHeaders = listOf("Year", "Principal Paid", "Interest Paid", "Balance"),
            progressionRows = amortizationSchedule.map {
                listOf("${it.year} Yr", CurrencyFormatter.formatCompactInr(it.principalPaidYear), CurrencyFormatter.formatCompactInr(it.interestPaidYear), CurrencyFormatter.formatCompactInr(it.remainingBalance))
            },
            customChart = {
                LoanAmortizationVisualization(
                    points = amortizationSchedule,
                    initialPrincipal = principal,
                    title = "Personal Loan Repayment Schedule",
                    subtitle = "Yearly Principal vs. Interest breakdown and debt reduction"
                )
            }
        )

        StandardCalculatorResultCard(data = standardData)

        // Save Loan to EMI Payment Reminders
        SaveLoanReminderSection(
            defaultLoanTitle = "Personal Loan (${CurrencyFormatter.formatCompactInr(principal)})",
            monthlyEmi = result.emi,
            category = EmiLoanCategory.PERSONAL,
            tenureMonths = years * 12,
            defaultBank = "HDFC / ICICI"
        )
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

    val carAmortization = remember(result.loanAmount, rate, tenure) {
        FinancialCalculators.generateAmortizationSchedule(result.loanAmount, rate, tenure)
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

        val carSlices = remember(result.loanAmount, result.totalInterest) {
            listOf(
                ChartSlice("Loan Financed", result.loanAmount, Color(0xFF38BDF8)),
                ChartSlice("Interest Cost", result.totalInterest, Color(0xFFF43F5E))
            )
        }

        val standardData = StandardResultData(
            calculatorTitle = "Car Loan EMI & Financing",
            calculatorCategory = "Auto Financing",
            description = "Calculate vehicle monthly EMI, total interest, and total cost of ownership.",
            primaryResultLabel = "Monthly Car EMI",
            primaryResultValue = CurrencyFormatter.formatInr(result.emi) + "/mo",
            donutSlices = carSlices,
            donutCenterTitle = CurrencyFormatter.formatCompactInr(result.emi),
            donutCenterSubtitle = "EMI / mo",
            breakdownItems = listOf(
                ResultBreakdownItem("Monthly Car EMI", CurrencyFormatter.formatInr(result.emi) + "/mo", EmeraldPrimary, isPrimaryHighlight = true),
                ResultBreakdownItem("Loan Amount Financed", CurrencyFormatter.formatInr(result.loanAmount), TextSecondary),
                ResultBreakdownItem("Total Financing Interest", CurrencyFormatter.formatInr(result.totalInterest), Color(0xFFFDA4AF)),
                ResultBreakdownItem("Down Payment", CurrencyFormatter.formatInr(downPayment), Color(0xFF38BDF8)),
                ResultBreakdownItem("Total Cost of Ownership", CurrencyFormatter.formatInr(result.totalCostOfCar), TextPrimary, isPrimaryHighlight = true)
            ),
            metricChips = listOf(
                ResultMetricChip("On-Road Price", CurrencyFormatter.formatCompactInr(onRoadPrice), Icons.Default.DirectionsCar),
                ResultMetricChip("Down Payment", CurrencyFormatter.formatCompactInr(downPayment), Icons.Default.Payments),
                ResultMetricChip("Loan Financed", CurrencyFormatter.formatCompactInr(result.loanAmount), Icons.Default.AccountBalance),
                ResultMetricChip("Total Interest", CurrencyFormatter.formatCompactInr(result.totalInterest), Icons.Default.TrendingUp)
            ),
            goalStatement = "Own a ${CurrencyFormatter.formatInr(onRoadPrice)} car with EMI of ${CurrencyFormatter.formatInr(result.emi)}/mo across $tenure years.",
            planSummaryText = "Vehicle: ${CurrencyFormatter.formatInr(onRoadPrice)}, Down Payment: ${CurrencyFormatter.formatInr(downPayment)}, Loan: ${CurrencyFormatter.formatInr(result.loanAmount)}, Rate: $rate%, EMI: ${CurrencyFormatter.formatInr(result.emi)}/mo, Total Cost: ${CurrencyFormatter.formatInr(result.totalCostOfCar)}.",
            additionalNotes = listOf(
                "Consider budgeting for insurance renewals, maintenance, and fuel when planning vehicle affordability.",
                "Higher upfront down payment reduces the total interest paid and lowers negative equity risk."
            ),
            progressionHeaders = listOf("Year", "Principal Paid", "Interest Paid", "Balance"),
            progressionRows = carAmortization.map {
                listOf("${it.year} Yr", CurrencyFormatter.formatCompactInr(it.principalPaidYear), CurrencyFormatter.formatCompactInr(it.interestPaidYear), CurrencyFormatter.formatCompactInr(it.remainingBalance))
            },
            customChart = {
                LoanAmortizationVisualization(
                    points = carAmortization,
                    initialPrincipal = result.loanAmount,
                    title = "Car Loan Amortization Schedule",
                    subtitle = "Yearly Principal vs. Interest payoff breakdown"
                )
            }
        )

        StandardCalculatorResultCard(data = standardData)

        // Save Car Loan to EMI Payment Reminders
        SaveLoanReminderSection(
            defaultLoanTitle = "Car Loan (${CurrencyFormatter.formatCompactInr(result.loanAmount)})",
            monthlyEmi = result.emi,
            category = EmiLoanCategory.CAR,
            tenureMonths = tenure * 12,
            defaultBank = "SBI / HDFC Auto"
        )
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

        val rentVsBuySlices = remember(result.buyingWealth, result.rentingWealth) {
            listOf(
                ChartSlice("Buying Wealth", result.buyingWealth, if (result.betterOption.startsWith("Buy")) EmeraldPrimary else Color(0xFF64748B)),
                ChartSlice("Renting Wealth", result.rentingWealth, if (result.betterOption.startsWith("Rent")) EmeraldPrimary else Color(0xFF38BDF8))
            )
        }

        val standardData = StandardResultData(
            calculatorTitle = "Rent vs Buy Decision Engine",
            calculatorCategory = "Real Estate & Housing",
            description = "Comprehensive net wealth comparison between buying a home vs renting and investing the difference.",
            primaryResultLabel = "Better Financial Choice",
            primaryResultValue = "${result.betterOption} (+${CurrencyFormatter.formatCompactInr(result.wealthDifference)})",
            donutSlices = rentVsBuySlices,
            donutCenterTitle = CurrencyFormatter.formatCompactInr(result.wealthDifference),
            donutCenterSubtitle = "Net Advantage",
            breakdownItems = listOf(
                ResultBreakdownItem("Wealth from Buying (Asset - Loan)", CurrencyFormatter.formatInr(result.buyingWealth), if (result.betterOption.startsWith("Buy")) EmeraldPrimary else TextSecondary, isPrimaryHighlight = result.betterOption.startsWith("Buy")),
                ResultBreakdownItem("Wealth from Renting + SIP", CurrencyFormatter.formatInr(result.rentingWealth), if (result.betterOption.startsWith("Rent")) EmeraldPrimary else TextSecondary, isPrimaryHighlight = result.betterOption.startsWith("Rent")),
                ResultBreakdownItem("Monthly EMI if Bought", CurrencyFormatter.formatInr(result.monthlyEmi), Color(0xFFFDA4AF)),
                ResultBreakdownItem("Total Rent Paid Over $horizonYears Years", CurrencyFormatter.formatInr(result.totalRentPaid), TextMuted)
            ),
            metricChips = listOf(
                ResultMetricChip("Horizon", "$horizonYears Yrs", Icons.Default.Schedule),
                ResultMetricChip("Difference", "+${CurrencyFormatter.formatCompactInr(result.wealthDifference)}", Icons.Default.TrendingUp),
                ResultMetricChip("Home Price", CurrencyFormatter.formatCompactInr(propertyPrice), Icons.Default.Home),
                ResultMetricChip("Monthly Rent", CurrencyFormatter.formatCompactInr(monthlyRent), Icons.Default.Payments)
            ),
            goalStatement = "${result.betterOption} generates ₹${CurrencyFormatter.formatCompactInr(result.wealthDifference)} more net wealth over $horizonYears years.",
            planSummaryText = "Property: ${CurrencyFormatter.formatInr(propertyPrice)}, Rent: ${CurrencyFormatter.formatInr(monthlyRent)}/mo, Horizon: $horizonYears yrs, Recommendation: ${result.betterOption}, Buying Wealth: ${CurrencyFormatter.formatInr(result.buyingWealth)}, Renting Wealth: ${CurrencyFormatter.formatInr(result.rentingWealth)}.",
            additionalNotes = listOf(
                "Renting allows investing the upfront down payment and monthly EMI surplus into equity index funds.",
                "Buying builds forced real estate equity and protects against rental inflation.",
                "Assumes $propertyAppreciation% property appreciation and $equityReturn% equity market return."
            )
        )

        StandardCalculatorResultCard(data = standardData)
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

        val milestoneSlices = remember(result) {
            listOf(
                ChartSlice("Double (2X)", result.yearsToDouble, EmeraldPrimary),
                ChartSlice("Triple (3X)", result.yearsToTriple, LimeAccent),
                ChartSlice("Quadruple (4X)", result.yearsToQuadruple, Color(0xFF38BDF8))
            )
        }

        val standardData = StandardResultData(
            calculatorTitle = "Mental Compounding (Rule of 72 / 114 / 144)",
            calculatorCategory = "Investing Insights",
            description = "Determine how rapidly your investments double, triple, and quadruple at your current rate of return.",
            primaryResultLabel = "Years to Double (2X)",
            primaryResultValue = "${String.format(java.util.Locale.US, "%.1f", result.yearsToDouble)} Years",
            donutSlices = milestoneSlices,
            donutCenterTitle = "${String.format(java.util.Locale.US, "%.1f", result.yearsToDouble)}y",
            donutCenterSubtitle = "To Double",
            breakdownItems = listOf(
                ResultBreakdownItem("2X Money (Rule of 72)", "${String.format(java.util.Locale.US, "%.1f", result.yearsToDouble)} Years", EmeraldPrimary, isPrimaryHighlight = true),
                ResultBreakdownItem("3X Money (Rule of 114)", "${String.format(java.util.Locale.US, "%.1f", result.yearsToTriple)} Years", LimeAccent, isPrimaryHighlight = true),
                ResultBreakdownItem("4X Money (Rule of 144)", "${String.format(java.util.Locale.US, "%.1f", result.yearsToQuadruple)} Years", Color(0xFF38BDF8)),
                ResultBreakdownItem("Benchmark Asset Class", result.benchmarkInfo, TextSecondary)
            ),
            metricChips = listOf(
                ResultMetricChip("Return Rate", "${String.format(java.util.Locale.US, "%.1f", rate)}% p.a.", Icons.Default.TrendingUp),
                ResultMetricChip("Double In", "${String.format(java.util.Locale.US, "%.1f", result.yearsToDouble)} Yrs", Icons.Default.FlashOn),
                ResultMetricChip("Triple In", "${String.format(java.util.Locale.US, "%.1f", result.yearsToTriple)} Yrs", Icons.Default.Schedule),
                ResultMetricChip("Quadruple In", "${String.format(java.util.Locale.US, "%.1f", result.yearsToQuadruple)} Yrs", Icons.Default.Stars)
            ),
            goalStatement = "At ${String.format(java.util.Locale.US, "%.1f", rate)}% CAGR, your portfolio doubles every ${String.format(java.util.Locale.US, "%.1f", result.yearsToDouble)} years.",
            planSummaryText = "Rate: $rate%, Double (2X): ${String.format(java.util.Locale.US, "%.1f", result.yearsToDouble)} yrs, Triple (3X): ${String.format(java.util.Locale.US, "%.1f", result.yearsToTriple)} yrs, Quadruple (4X): ${String.format(java.util.Locale.US, "%.1f", result.yearsToQuadruple)} yrs.",
            additionalNotes = listOf(
                "Rule of 72: 72 divided by annual return rate gives the approximate years to double capital.",
                "Rule of 114 gives years to triple; Rule of 144 gives years to quadruple.",
                "Compounding accelerates exponentially after the second doubling cycle."
            )
        )

        StandardCalculatorResultCard(data = standardData)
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

    val npsSchedule = remember(monthlySip, age, retireAge, expectedReturn) {
        FinancialCalculators.generateNpsGrowthSchedule(monthlySip, age, retireAge, expectedReturn)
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

        val npsSlices = remember(result.lumpSumWithdrawal, result.annuityInvested) {
            listOf(
                ChartSlice("Tax-Free Lump Sum", result.lumpSumWithdrawal, EmeraldPrimary),
                ChartSlice("Annuity Corpus", result.annuityInvested, Color(0xFF38BDF8))
            )
        }

        val standardData = StandardResultData(
            calculatorTitle = "National Pension System (NPS)",
            calculatorCategory = "Retirement & Pensions",
            description = "Government-backed retirement scheme with dual Tier-I tax benefits and lifetime monthly annuity pension.",
            primaryResultLabel = "Total Corpus at Age 60",
            primaryResultValue = CurrencyFormatter.formatInr(result.totalCorpusAt60),
            donutSlices = npsSlices,
            donutCenterTitle = CurrencyFormatter.formatCompactInr(result.totalCorpusAt60),
            donutCenterSubtitle = "At 60 Yrs",
            breakdownItems = listOf(
                ResultBreakdownItem("Tax-Free Lump Sum (${(100 - annuityPercent).roundToInt()}%)", CurrencyFormatter.formatInr(result.lumpSumWithdrawal), EmeraldPrimary, isPrimaryHighlight = true),
                ResultBreakdownItem("Annuity Corpus (${annuityPercent.roundToInt()}%)", CurrencyFormatter.formatInr(result.annuityInvested), Color(0xFF38BDF8)),
                ResultBreakdownItem("Estimated Monthly Pension for Life", "${CurrencyFormatter.formatInr(result.expectedMonthlyPension)}/mo", LimeAccent, isPrimaryHighlight = true),
                ResultBreakdownItem("Total Contribution Over ${retireAge - age} Yrs", CurrencyFormatter.formatInr(monthlySip * (retireAge - age) * 12), TextSecondary)
            ),
            metricChips = listOf(
                ResultMetricChip("Monthly Pension", "${CurrencyFormatter.formatCompactInr(result.expectedMonthlyPension)}/mo", Icons.Default.Payments),
                ResultMetricChip("Lump Sum 60%", CurrencyFormatter.formatCompactInr(result.lumpSumWithdrawal), Icons.Default.AccountBalance),
                ResultMetricChip("Annuity 40%", CurrencyFormatter.formatCompactInr(result.annuityInvested), Icons.Default.Security),
                ResultMetricChip("Tenure", "${retireAge - age} Yrs", Icons.Default.Schedule)
            ),
            goalStatement = "NPS pension: Accumulate ${CurrencyFormatter.formatInr(result.totalCorpusAt60)} at 60 with ${CurrencyFormatter.formatInr(result.expectedMonthlyPension)}/mo pension.",
            planSummaryText = "Monthly Contribution: ${CurrencyFormatter.formatInr(monthlySip)}, Age: $age to 60, Corpus: ${CurrencyFormatter.formatInr(result.totalCorpusAt60)}, Tax-Free Lump Sum: ${CurrencyFormatter.formatInr(result.lumpSumWithdrawal)}, Monthly Pension: ${CurrencyFormatter.formatInr(result.expectedMonthlyPension)}/mo.",
            additionalNotes = listOf(
                "NPS offers exclusive ₹50,000 extra tax deduction under Section 80CCD(1B) beyond the ₹1.5L 80C limit.",
                "60% lump sum at age 60 is 100% tax-free under current Indian tax laws.",
                "The remaining 40% mandatory annuity provides a guaranteed monthly pension stream."
            ),
            progressionHeaders = listOf("Year", "Invested", "Gains", "Total Corpus"),
            progressionRows = npsSchedule.filter { it.year == 1 || it.year % 5 == 0 || it.year == npsSchedule.size }.map {
                listOf("${it.year} Yr", CurrencyFormatter.formatCompactInr(it.investedAmount), CurrencyFormatter.formatCompactInr(it.returnsEarned), CurrencyFormatter.formatCompactInr(it.totalValue))
            },
            customChart = {
                SavingsGrowthVisualization(points = npsSchedule, title = "NPS Pension Corpus Accumulation")
            }
        )

        StandardCalculatorResultCard(data = standardData)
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

    val epfSchedule = remember(basicSalary, age, currentBalance, annualHike) {
        FinancialCalculators.generateEpfGrowthSchedule(basicSalary, age, currentBalance, annualHike)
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

        val epfSlices = remember(result) {
            listOf(
                ChartSlice("Employee (12%)", result.employeeContribution, Color(0xFF38BDF8)),
                ChartSlice("Employer (3.67%)", result.employerContribution, Color(0xFF818CF8)),
                ChartSlice("Tax-Free Interest", result.totalInterestEarned, EmeraldPrimary)
            )
        }

        val standardData = StandardResultData(
            calculatorTitle = "Employees' Provident Fund (EPF)",
            calculatorCategory = "Retirement & Savings",
            description = "Statutory provident fund accumulation with employer matching and annual compound interest (8.25% p.a.).",
            primaryResultLabel = "Maturity Corpus at Age 58",
            primaryResultValue = CurrencyFormatter.formatInr(result.finalMaturityCorpus),
            donutSlices = epfSlices,
            donutCenterTitle = CurrencyFormatter.formatCompactInr(result.finalMaturityCorpus),
            donutCenterSubtitle = "At 58 Yrs",
            breakdownItems = listOf(
                ResultBreakdownItem("Final Maturity Corpus at Age 58", CurrencyFormatter.formatInr(result.finalMaturityCorpus), EmeraldPrimary, isPrimaryHighlight = true),
                ResultBreakdownItem("Total Tax-Free Interest Earned", CurrencyFormatter.formatInr(result.totalInterestEarned), LimeAccent, isPrimaryHighlight = true),
                ResultBreakdownItem("Total Employee Contribution (12%)", CurrencyFormatter.formatInr(result.employeeContribution), Color(0xFF38BDF8)),
                ResultBreakdownItem("Total Employer Contribution (3.67%)", CurrencyFormatter.formatInr(result.employerContribution), Color(0xFF818CF8))
            ),
            metricChips = listOf(
                ResultMetricChip("Maturity at 58", CurrencyFormatter.formatCompactInr(result.finalMaturityCorpus), Icons.Default.Savings),
                ResultMetricChip("Interest Earned", CurrencyFormatter.formatCompactInr(result.totalInterestEarned), Icons.Default.TrendingUp),
                ResultMetricChip("EPF Interest Rate", "8.25% p.a.", Icons.Default.AccountBalance),
                ResultMetricChip("Years to 58", "${58 - age} Yrs", Icons.Default.Schedule)
            ),
            goalStatement = "EPF retirement corpus: Accumulate ${CurrencyFormatter.formatInr(result.finalMaturityCorpus)} tax-free by age 58.",
            planSummaryText = "Basic: ${CurrencyFormatter.formatInr(basicSalary)}, Age: $age, EPF Balance: ${CurrencyFormatter.formatInr(currentBalance)}, Final Corpus: ${CurrencyFormatter.formatInr(result.finalMaturityCorpus)}, Total Interest: ${CurrencyFormatter.formatInr(result.totalInterestEarned)}.",
            additionalNotes = listOf(
                "EPF interest is credited annually based on the EPFO declared rate (currently 8.25% p.a.).",
                "Employee contributions qualify for Section 80C deductions up to ₹1.5 Lakh per financial year.",
                "Withdrawals after 5 years of continuous service are entirely tax-free."
            ),
            progressionHeaders = listOf("Year", "Invested", "Interest", "Balance"),
            progressionRows = epfSchedule.filter { it.year == 1 || it.year % 5 == 0 || it.year == epfSchedule.size }.map {
                listOf("${it.year} Yr", CurrencyFormatter.formatCompactInr(it.investedAmount), CurrencyFormatter.formatCompactInr(it.returnsEarned), CurrencyFormatter.formatCompactInr(it.totalValue))
            },
            customChart = {
                SavingsGrowthVisualization(points = epfSchedule, title = "EPF Retirement Accumulation Curve")
            }
        )

        StandardCalculatorResultCard(data = standardData)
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

        val cagrSlices = remember(initial, finalVal) {
            val gains = (finalVal - initial).coerceAtLeast(0.0)
            listOf(
                ChartSlice("Principal", initial, Color(0xFF64748B)),
                ChartSlice("Gains", gains, EmeraldPrimary)
            )
        }

        val standardData = StandardResultData(
            calculatorTitle = "CAGR (Compounded Annual Growth Rate)",
            calculatorCategory = "Investment Metrics",
            description = "Calculate the smoothed annual return rate of an investment over multiple years.",
            primaryResultLabel = "CAGR (% per annum)",
            primaryResultValue = "${String.format(java.util.Locale.US, "%.2f", result.cagrPercent)}%",
            donutSlices = cagrSlices,
            donutCenterTitle = "${String.format(java.util.Locale.US, "%.1f", result.cagrPercent)}%",
            donutCenterSubtitle = "CAGR",
            breakdownItems = listOf(
                ResultBreakdownItem("Compounded Annual Return (CAGR)", "${String.format(java.util.Locale.US, "%.2f", result.cagrPercent)}%", EmeraldPrimary, isPrimaryHighlight = true),
                ResultBreakdownItem("Absolute Return", "${String.format(java.util.Locale.US, "%.1f", result.absoluteReturnPercent)}%", LimeAccent),
                ResultBreakdownItem("Wealth Multiplier", "${String.format(java.util.Locale.US, "%.2f", result.wealthMultiplier)}x your investment", TextPrimary, isPrimaryHighlight = true),
                ResultBreakdownItem("Net Gains", CurrencyFormatter.formatInr((finalVal - initial).coerceAtLeast(0.0)), SageGreen)
            ),
            metricChips = listOf(
                ResultMetricChip("CAGR", "${String.format(java.util.Locale.US, "%.2f", result.cagrPercent)}% p.a.", Icons.Default.TrendingUp),
                ResultMetricChip("Multiplier", "${String.format(java.util.Locale.US, "%.2f", result.wealthMultiplier)}x", Icons.Default.FlashOn),
                ResultMetricChip("Absolute Return", "${String.format(java.util.Locale.US, "%.1f", result.absoluteReturnPercent)}%", Icons.Default.Percent),
                ResultMetricChip("Duration", "${String.format(java.util.Locale.US, "%.1f", years)} Yrs", Icons.Default.Schedule)
            ),
            goalStatement = "Investment grew from ${CurrencyFormatter.formatInr(initial)} to ${CurrencyFormatter.formatInr(finalVal)} at a CAGR of ${String.format(java.util.Locale.US, "%.2f", result.cagrPercent)}%.",
            planSummaryText = "Initial: ${CurrencyFormatter.formatInr(initial)}, Final: ${CurrencyFormatter.formatInr(finalVal)}, Duration: $years yrs, CAGR: ${String.format(java.util.Locale.US, "%.2f", result.cagrPercent)}%, Absolute Return: ${String.format(java.util.Locale.US, "%.1f", result.absoluteReturnPercent)}%, Multiplier: ${String.format(java.util.Locale.US, "%.2f", result.wealthMultiplier)}x.",
            additionalNotes = listOf(
                "CAGR is the gold standard for comparing mutual funds, real estate, and equity investments across unequal time periods.",
                "Unlike simple average returns, CAGR accounts for compounding and volatility smoothing."
            )
        )

        StandardCalculatorResultCard(data = standardData)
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

        val hikeSlices = remember(ctc, result.annualIncrement) {
            listOf(
                ChartSlice("Base CTC", ctc, Color(0xFF64748B)),
                ChartSlice("Annual Hike", result.annualIncrement, EmeraldPrimary)
            )
        }

        val standardData = StandardResultData(
            calculatorTitle = "Salary Hike & Increment Calculator",
            calculatorCategory = "Career & Income",
            description = "Calculate new annual CTC and revised monthly in-hand take-home after your salary appraisal.",
            primaryResultLabel = "New Annual CTC",
            primaryResultValue = CurrencyFormatter.formatInr(result.newCtc),
            donutSlices = hikeSlices,
            donutCenterTitle = "+${hikePercent.roundToInt()}%",
            donutCenterSubtitle = "Hike",
            breakdownItems = listOf(
                ResultBreakdownItem("New Annual CTC", CurrencyFormatter.formatInr(result.newCtc), TextPrimary, isPrimaryHighlight = true),
                ResultBreakdownItem("Annual Increment Bump", "+${CurrencyFormatter.formatInr(result.annualIncrement)}", EmeraldPrimary, isPrimaryHighlight = true),
                ResultBreakdownItem("Revised Approx Monthly In-Hand", "${CurrencyFormatter.formatInr(result.approxNewMonthlyInHand)}/mo", LimeAccent, isPrimaryHighlight = true),
                ResultBreakdownItem("Monthly Take-Home Increment", "+${CurrencyFormatter.formatInr(result.monthlyIncrement)}/mo", SageGreen),
                ResultBreakdownItem("Current Monthly In-Hand", "${CurrencyFormatter.formatInr(result.approxCurrentMonthlyInHand)}/mo", TextMuted)
            ),
            metricChips = listOf(
                ResultMetricChip("Hike %", "${hikePercent.roundToInt()}%", Icons.Default.TrendingUp),
                ResultMetricChip("Annual Bump", "+${CurrencyFormatter.formatCompactInr(result.annualIncrement)}", Icons.Default.Payments),
                ResultMetricChip("Monthly Bump", "+${CurrencyFormatter.formatCompactInr(result.monthlyIncrement)}/mo", Icons.Default.FlashOn),
                ResultMetricChip("New In-Hand", "${CurrencyFormatter.formatCompactInr(result.approxNewMonthlyInHand)}/mo", Icons.Default.AccountBalance)
            ),
            goalStatement = "${hikePercent.roundToInt()}% hike increases CTC to ${CurrencyFormatter.formatInr(result.newCtc)} with +${CurrencyFormatter.formatInr(result.monthlyIncrement)}/mo more in-hand.",
            planSummaryText = "Current CTC: ${CurrencyFormatter.formatInr(ctc)}, Hike: ${hikePercent.roundToInt()}%, New CTC: ${CurrencyFormatter.formatInr(result.newCtc)}, Annual Increment: ${CurrencyFormatter.formatInr(result.annualIncrement)}, New Monthly In-Hand: ${CurrencyFormatter.formatInr(result.approxNewMonthlyInHand)}/mo.",
            additionalNotes = listOf(
                "Take-home is calculated assuming standard EPF deduction and applicable income tax slabs.",
                "Bonus and variable pay payouts are usually disbursed quarterly or annually."
            )
        )

        StandardCalculatorResultCard(data = standardData)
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

    val amortizationSchedule = remember(loanAmount, interestRate, tenureYears) {
        FinancialCalculators.generateAmortizationSchedule(loanAmount, interestRate, tenureYears)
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

        val homeLoanSlices = remember(loanAmount, result.totalInterest) {
            listOf(
                ChartSlice("Principal", loanAmount, Color(0xFF38BDF8)),
                ChartSlice("Interest", result.totalInterest, Color(0xFFF43F5E))
            )
        }

        val standardData = StandardResultData(
            calculatorTitle = "Home Loan EMI & Amortization",
            calculatorCategory = "Housing & Mortgages",
            description = "Monthly reducing balance EMI, complete interest cost, and year-by-year principal payoff curve.",
            primaryResultLabel = "Monthly EMI",
            primaryResultValue = CurrencyFormatter.formatInr(result.monthlyEmi) + "/mo",
            donutSlices = homeLoanSlices,
            donutCenterTitle = CurrencyFormatter.formatCompactInr(result.monthlyEmi),
            donutCenterSubtitle = "EMI / mo",
            breakdownItems = listOf(
                ResultBreakdownItem("Monthly EMI", CurrencyFormatter.formatInr(result.monthlyEmi) + "/mo", EmeraldPrimary, isPrimaryHighlight = true),
                ResultBreakdownItem("Total Interest Payable", CurrencyFormatter.formatInr(result.totalInterest), Color(0xFFFDA4AF), isPrimaryHighlight = true),
                ResultBreakdownItem("Principal Borrowed", CurrencyFormatter.formatInr(loanAmount), Color(0xFF38BDF8)),
                ResultBreakdownItem("Total Repayment (P + I)", CurrencyFormatter.formatInr(result.totalPayment), TextPrimary, isPrimaryHighlight = true)
            ),
            metricChips = listOf(
                ResultMetricChip("Loan Amount", CurrencyFormatter.formatCompactInr(loanAmount), Icons.Default.Home),
                ResultMetricChip("Rate", "${String.format(java.util.Locale.US, "%.1f", interestRate)}% p.a.", Icons.Default.TrendingUp),
                ResultMetricChip("Tenure", "$tenureYears Yrs", Icons.Default.Schedule),
                ResultMetricChip("Total Interest", CurrencyFormatter.formatCompactInr(result.totalInterest), Icons.Default.AccountBalance)
            ),
            goalStatement = "Repay ${CurrencyFormatter.formatInr(loanAmount)} home loan at ${CurrencyFormatter.formatInr(result.monthlyEmi)}/mo over $tenureYears years.",
            planSummaryText = "Loan: ${CurrencyFormatter.formatInr(loanAmount)}, Interest Rate: $interestRate%, Tenure: $tenureYears yrs, EMI: ${CurrencyFormatter.formatInr(result.monthlyEmi)}/mo, Total Repayment: ${CurrencyFormatter.formatInr(result.totalPayment)}.",
            additionalNotes = listOf(
                "Home loans offer tax benefits on principal (Sec 80C) and interest (Sec 24b) under the Old Tax Regime.",
                "Prepaying 5% of your outstanding principal annually can cut your tenure down by nearly 40%."
            ),
            progressionHeaders = listOf("Year", "Principal Paid", "Interest Paid", "Outstanding"),
            progressionRows = amortizationSchedule.filter { it.year == 1 || it.year % 5 == 0 || it.year == tenureYears }.map {
                listOf("${it.year} Yr", CurrencyFormatter.formatCompactInr(it.principalPaidYear), CurrencyFormatter.formatCompactInr(it.interestPaidYear), CurrencyFormatter.formatCompactInr(it.remainingBalance))
            },
            customChart = {
                LoanAmortizationVisualization(
                    points = amortizationSchedule,
                    initialPrincipal = loanAmount,
                    title = "Home Loan Amortization Schedule",
                    subtitle = "Yearly Principal vs. Interest payoff breakdown & debt curve"
                )
            }
        )

        StandardCalculatorResultCard(data = standardData)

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

        val prepaymentSlices = remember(result) {
            listOf(
                ChartSlice("New Interest", result.newTotalInterest, Color(0xFF38BDF8)),
                ChartSlice("Interest Saved", result.totalInterestSaved, EmeraldPrimary)
            )
        }

        val standardData = StandardResultData(
            calculatorTitle = "Loan Prepayment & Interest Saver",
            calculatorCategory = "Loans & Debt Optimization",
            description = "Calculate how prepaying a small extra amount monthly slashes loan tenure and saves lakhs in interest.",
            primaryResultLabel = "Total Interest Saved",
            primaryResultValue = CurrencyFormatter.formatInr(result.totalInterestSaved),
            donutSlices = prepaymentSlices,
            donutCenterTitle = CurrencyFormatter.formatCompactInr(result.totalInterestSaved),
            donutCenterSubtitle = "Saved",
            breakdownItems = listOf(
                ResultBreakdownItem("Total Interest Saved", CurrencyFormatter.formatInr(result.totalInterestSaved), EmeraldPrimary, isPrimaryHighlight = true),
                ResultBreakdownItem("Tenure Shortened By", "${result.monthsSaved} Months (${(result.monthsSaved / 12.0).roundToInt()} Yrs early!)", LimeAccent, isPrimaryHighlight = true),
                ResultBreakdownItem("Revised Total Interest", CurrencyFormatter.formatInr(result.newTotalInterest), Color(0xFF38BDF8)),
                ResultBreakdownItem("Original Total Interest", CurrencyFormatter.formatInr(result.originalTotalInterest), TextMuted)
            ),
            metricChips = listOf(
                ResultMetricChip("Interest Saved", CurrencyFormatter.formatCompactInr(result.totalInterestSaved), Icons.Default.Savings),
                ResultMetricChip("Months Early", "${result.monthsSaved} Mo", Icons.Default.FastForward),
                ResultMetricChip("Extra / Mo", CurrencyFormatter.formatCompactInr(monthlyExtra), Icons.Default.Payments),
                ResultMetricChip("New Tenure", "${(result.newTenureMonths / 12.0).roundToInt()} Yrs", Icons.Default.Schedule)
            ),
            goalStatement = "Prepaying ${CurrencyFormatter.formatInr(monthlyExtra)}/mo saves ${CurrencyFormatter.formatInr(result.totalInterestSaved)} and closes loan ${result.monthsSaved} months early.",
            planSummaryText = "Loan: ${CurrencyFormatter.formatInr(loanAmount)}, Prepayment: ${CurrencyFormatter.formatInr(monthlyExtra)}/mo, Interest Saved: ${CurrencyFormatter.formatInr(result.totalInterestSaved)}, Months Saved: ${result.monthsSaved}, New Tenure: ${(result.newTenureMonths / 12.0).roundToInt()} yrs.",
            additionalNotes = listOf(
                "Even a 5% prepayment annually reduces compounding interest dramatically in the first 7 years of a loan.",
                "Check with your lender that prepayment proceeds are credited directly to principal reduction."
            )
        )

        StandardCalculatorResultCard(data = standardData)
    }
}

// -------------------------------------------------------------
// 17. FD CALCULATOR
// -------------------------------------------------------------
@Composable
fun FdCalculatorView(
    initialTab: Int = 0
) {
    var selectedDepositTab by remember { mutableIntStateOf(initialTab) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0x1A10B981))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("Fixed Deposit (FD)", "Recurring Deposit (RD)").forEachIndexed { index, title ->
                val isSelected = selectedDepositTab == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) EmeraldPrimary else Color.Transparent)
                        .clickable { selectedDepositTab = index }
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

        if (selectedDepositTab == 0) {
            var principal by remember { mutableStateOf(100_000.0) }
            var rate by remember { mutableStateOf(7.25) }
            var years by remember { mutableStateOf(3) }

            val result = remember(principal, rate, years) {
                FinancialCalculators.calculateFd(principal, rate, years)
            }

            val fdSchedule = remember(principal, rate, years) {
                FinancialCalculators.generateFdGrowthSchedule(principal, rate, years)
            }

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

            val fdSlices = remember(principal, result.interestEarned) {
                listOf(
                    ChartSlice("Principal", principal, Color(0xFF64748B)),
                    ChartSlice("Interest", result.interestEarned, EmeraldPrimary)
                )
            }

            val standardData = StandardResultData(
                calculatorTitle = "Fixed Deposit (FD) Calculator",
                calculatorCategory = "Savings & Deposits",
                description = "Guaranteed term deposit maturity calculation with standard quarterly compounding.",
                primaryResultLabel = "Maturity Amount",
                primaryResultValue = CurrencyFormatter.formatInr(result.maturityAmount),
                donutSlices = fdSlices,
                donutCenterTitle = CurrencyFormatter.formatCompactInr(result.maturityAmount),
                donutCenterSubtitle = "Maturity",
                breakdownItems = listOf(
                    ResultBreakdownItem("Final Maturity Amount", CurrencyFormatter.formatInr(result.maturityAmount), EmeraldPrimary, isPrimaryHighlight = true),
                    ResultBreakdownItem("Total Interest Earned", CurrencyFormatter.formatInr(result.interestEarned), LimeAccent, isPrimaryHighlight = true),
                    ResultBreakdownItem("Principal Deposited", CurrencyFormatter.formatInr(result.principal), Color(0xFF64748B)),
                    ResultBreakdownItem("Compounding Frequency", "Quarterly (4x per year)", TextSecondary)
                ),
                metricChips = listOf(
                    ResultMetricChip("Maturity", CurrencyFormatter.formatCompactInr(result.maturityAmount), Icons.Default.Savings),
                    ResultMetricChip("Interest", CurrencyFormatter.formatCompactInr(result.interestEarned), Icons.Default.TrendingUp),
                    ResultMetricChip("Rate", "${String.format(java.util.Locale.US, "%.2f", rate)}% p.a.", Icons.Default.AccountBalance),
                    ResultMetricChip("Tenure", "$years Yrs", Icons.Default.Schedule)
                ),
                goalStatement = "Depositing ${CurrencyFormatter.formatInr(principal)} yields ${CurrencyFormatter.formatInr(result.maturityAmount)} with ${CurrencyFormatter.formatInr(result.interestEarned)} interest in $years years.",
                planSummaryText = "Principal: ${CurrencyFormatter.formatInr(principal)}, Rate: $rate%, Duration: $years yrs, Interest Earned: ${CurrencyFormatter.formatInr(result.interestEarned)}, Maturity Value: ${CurrencyFormatter.formatInr(result.maturityAmount)}.",
                additionalNotes = listOf(
                    "FD interest is taxable according to your applicable income tax slab.",
                    "TDS applies if total bank FD interest exceeds ₹40,000 (₹50,000 for senior citizens) in a fiscal year."
                ),
                progressionHeaders = listOf("Year", "Principal", "Interest Earned", "Maturity Value"),
                progressionRows = fdSchedule.map {
                    listOf("${it.year} Yr", CurrencyFormatter.formatCompactInr(it.investedAmount), CurrencyFormatter.formatCompactInr(it.returnsEarned), CurrencyFormatter.formatCompactInr(it.totalValue))
                },
                customChart = {
                    SavingsGrowthVisualization(points = fdSchedule, title = "FD Compounding Growth")
                }
            )

            StandardCalculatorResultCard(data = standardData)
        } else {
            RdCalculatorView()
        }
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

    val ppfSchedule = remember(yearlyDeposit) {
        FinancialCalculators.generatePpfGrowthSchedule(yearlyDeposit, 15)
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

        val ppfSlices = remember(result) {
            listOf(
                ChartSlice("Deposited (15y)", result.totalDeposited, Color(0xFF64748B)),
                ChartSlice("Tax-Free Interest", result.totalInterest, EmeraldPrimary)
            )
        }

        val standardData = StandardResultData(
            calculatorTitle = "Public Provident Fund (PPF)",
            calculatorCategory = "Government Guaranteed Schemes",
            description = "Exempt-Exempt-Exempt (EEE) sovereign 15-year wealth builder backed by the Government of India (7.1% p.a.).",
            primaryResultLabel = "Final Maturity Value",
            primaryResultValue = CurrencyFormatter.formatInr(result.maturityAmount),
            donutSlices = ppfSlices,
            donutCenterTitle = CurrencyFormatter.formatCompactInr(result.maturityAmount),
            donutCenterSubtitle = "Tax-Free",
            breakdownItems = listOf(
                ResultBreakdownItem("Final Maturity Value (100% Tax-Free)", CurrencyFormatter.formatInr(result.maturityAmount), EmeraldPrimary, isPrimaryHighlight = true),
                ResultBreakdownItem("Total Tax-Free Interest Earned", CurrencyFormatter.formatInr(result.totalInterest), LimeAccent, isPrimaryHighlight = true),
                ResultBreakdownItem("Total Deposited Over 15 Years", CurrencyFormatter.formatInr(result.totalDeposited), Color(0xFF64748B)),
                ResultBreakdownItem("Tax Regime Status", "Exempt-Exempt-Exempt (EEE)", TextSecondary)
            ),
            metricChips = listOf(
                ResultMetricChip("Maturity", CurrencyFormatter.formatCompactInr(result.maturityAmount), Icons.Default.Savings),
                ResultMetricChip("Tax-Free Interest", CurrencyFormatter.formatCompactInr(result.totalInterest), Icons.Default.TrendingUp),
                ResultMetricChip("Govt Rate", "7.1% p.a.", Icons.Default.Shield),
                ResultMetricChip("Lock-in", "15 Years", Icons.Default.Lock)
            ),
            goalStatement = "PPF 15-year corpus: Accumulate ${CurrencyFormatter.formatInr(result.maturityAmount)} 100% tax-free with ${CurrencyFormatter.formatInr(yearlyDeposit)}/yr contribution.",
            planSummaryText = "Yearly Deposit: ${CurrencyFormatter.formatInr(yearlyDeposit)}, 15 Years, Total Deposited: ${CurrencyFormatter.formatInr(result.totalDeposited)}, Tax-Free Interest: ${CurrencyFormatter.formatInr(result.totalInterest)}, Final Maturity: ${CurrencyFormatter.formatInr(result.maturityAmount)}.",
            additionalNotes = listOf(
                "PPF is completely immune to market volatility and court attachment under Indian law.",
                "Deposit on or before the 5th of each month to maximize interest credited for that month.",
                "Can be extended indefinitely in blocks of 5 years with or without fresh contributions."
            ),
            progressionHeaders = listOf("Year", "Deposited", "Interest", "Balance"),
            progressionRows = ppfSchedule.filter { it.year == 1 || it.year % 5 == 0 || it.year == 15 }.map {
                listOf("${it.year} Yr", CurrencyFormatter.formatCompactInr(it.investedAmount), CurrencyFormatter.formatCompactInr(it.returnsEarned), CurrencyFormatter.formatCompactInr(it.totalValue))
            },
            customChart = {
                SavingsGrowthVisualization(points = ppfSchedule, title = "15-Year PPF Growth Timeline")
            }
        )

        StandardCalculatorResultCard(data = standardData)
    }
}

// -------------------------------------------------------------
// 19. RETIREMENT CALCULATOR
// -------------------------------------------------------------
@Composable
fun RetirementCalculatorView() {
    RetirementPlanningCalculatorView()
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

        val goalSlices = remember(result) {
            listOf(
                ChartSlice("Principal", result.totalInvested, Color(0xFF64748B)),
                ChartSlice("Compounding Gains", result.wealthGained, EmeraldPrimary)
            )
        }

        val standardData = StandardResultData(
            calculatorTitle = "₹1 Crore Wealth Goal Planner",
            calculatorCategory = "Wealth Milestones",
            description = "Exact monthly systematic investment needed to achieve your first ₹1 Crore milestone.",
            primaryResultLabel = "Required Monthly SIP",
            primaryResultValue = "${CurrencyFormatter.formatInr(result.requiredMonthlySip)}/mo",
            donutSlices = goalSlices,
            donutCenterTitle = "₹1 Cr",
            donutCenterSubtitle = "Target Goal",
            breakdownItems = listOf(
                ResultBreakdownItem("Required Monthly SIP", "${CurrencyFormatter.formatInr(result.requiredMonthlySip)}/mo", EmeraldPrimary, isPrimaryHighlight = true),
                ResultBreakdownItem("Wealth Created by Compounding", CurrencyFormatter.formatInr(result.wealthGained), LimeAccent, isPrimaryHighlight = true),
                ResultBreakdownItem("Your Total Principal Invested", CurrencyFormatter.formatInr(result.totalInvested), Color(0xFF64748B)),
                ResultBreakdownItem("Target Corpus Reached", "₹1,00,00,000", TextPrimary)
            ),
            metricChips = listOf(
                ResultMetricChip("Monthly SIP", "${CurrencyFormatter.formatCompactInr(result.requiredMonthlySip)}/mo", Icons.Default.Payments),
                ResultMetricChip("Gains", CurrencyFormatter.formatCompactInr(result.wealthGained), Icons.Default.TrendingUp),
                ResultMetricChip("Principal", CurrencyFormatter.formatCompactInr(result.totalInvested), Icons.Default.AccountBalance),
                ResultMetricChip("Horizon", "$years Yrs", Icons.Default.Schedule)
            ),
            goalStatement = "Reach ₹1 Crore in $years years with monthly SIP of ${CurrencyFormatter.formatInr(result.requiredMonthlySip)} at ${returnRate.roundToInt()}% p.a.",
            planSummaryText = "Target: ₹1 Crore, Horizon: $years yrs, Return: ${returnRate.roundToInt()}%, Required Monthly SIP: ${CurrencyFormatter.formatInr(result.requiredMonthlySip)}/mo, Total Invested: ${CurrencyFormatter.formatInr(result.totalInvested)}, Wealth Gain: ${CurrencyFormatter.formatInr(result.wealthGained)}.",
            additionalNotes = listOf(
                "A 10% annual step-up can reduce your initial monthly SIP burden by ~35%.",
                "Reaching ₹1 Crore is usually the hardest milestone; compounding doubles it to ₹2 Crore in nearly half the time."
            )
        )

        StandardCalculatorResultCard(data = standardData)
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
        FinancialCalculators.calculateJobOfferComparison("Offer A", ctcA, varA, "Offer B", ctcB, varB)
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

        val offerSlices = remember(result) {
            listOf(
                ChartSlice("Offer A Monthly", result.offerAFixedMonthly, Color(0xFF38BDF8)),
                ChartSlice("Offer B Monthly", result.offerBFixedMonthly, EmeraldPrimary)
            )
        }

        val standardData = StandardResultData(
            calculatorTitle = "Job Offer & Compensation Compare",
            calculatorCategory = "Career & Take-Home",
            description = "Cut through inflated CTC headlines to evaluate true guaranteed monthly in-hand take-home pay.",
            primaryResultLabel = "Take-Home Advantage",
            primaryResultValue = "+${CurrencyFormatter.formatInr(result.monthlyDiff)}/mo in ${result.betterOffer}",
            donutSlices = offerSlices,
            donutCenterTitle = "+${CurrencyFormatter.formatCompactInr(result.monthlyDiff)}",
            donutCenterSubtitle = "Monthly Diff",
            breakdownItems = listOf(
                ResultBreakdownItem("Higher Monthly In-Hand", result.betterOffer, EmeraldPrimary, isPrimaryHighlight = true),
                ResultBreakdownItem("Monthly Take-Home Advantage", "+${CurrencyFormatter.formatInr(result.monthlyDiff)}/mo", LimeAccent, isPrimaryHighlight = true),
                ResultBreakdownItem("Offer A Fixed Monthly Take-Home", "${CurrencyFormatter.formatInr(result.offerAFixedMonthly)}/mo", Color(0xFF38BDF8)),
                ResultBreakdownItem("Offer B Fixed Monthly Take-Home", "${CurrencyFormatter.formatInr(result.offerBFixedMonthly)}/mo", EmeraldLight)
            ),
            metricChips = listOf(
                ResultMetricChip("Winner", result.betterOffer, Icons.Default.Stars),
                ResultMetricChip("Difference", "+${CurrencyFormatter.formatCompactInr(result.monthlyDiff)}/mo", Icons.Default.TrendingUp),
                ResultMetricChip("Offer A Fixed", "${CurrencyFormatter.formatCompactInr(result.offerAFixedMonthly)}/mo", Icons.Default.Payments),
                ResultMetricChip("Offer B Fixed", "${CurrencyFormatter.formatCompactInr(result.offerBFixedMonthly)}/mo", Icons.Default.AccountBalance)
            ),
            goalStatement = "${result.betterOffer} yields +${CurrencyFormatter.formatInr(result.monthlyDiff)} more guaranteed monthly take-home.",
            planSummaryText = "Offer A CTC: ${CurrencyFormatter.formatInr(ctcA)} (${varA.roundToInt()}% var, ${CurrencyFormatter.formatInr(result.offerAFixedMonthly)}/mo in-hand), Offer B CTC: ${CurrencyFormatter.formatInr(ctcB)} (${varB.roundToInt()}% var, ${CurrencyFormatter.formatInr(result.offerBFixedMonthly)}/mo in-hand). Winner: ${result.betterOffer} by +${CurrencyFormatter.formatInr(result.monthlyDiff)}/mo.",
            additionalNotes = listOf(
                "High variable bonuses and ESOPs often look attractive on paper but carry performance and vesting cliffs.",
                "Fixed base salary directly determines EPF contribution, gratuity, and future job hike negotiations."
            )
        )

        StandardCalculatorResultCard(data = standardData)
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

        val healthSlices = remember(result.breakdowns) {
            listOf(
                ChartSlice("Emergency", result.breakdowns.getOrNull(0)?.score?.toDouble() ?: 20.0, Color(0xFF38BDF8)),
                ChartSlice("Debt-to-Income", result.breakdowns.getOrNull(1)?.score?.toDouble() ?: 20.0, EmeraldPrimary),
                ChartSlice("Savings Ratio", result.breakdowns.getOrNull(2)?.score?.toDouble() ?: 20.0, LimeAccent),
                ChartSlice("Insurance Cover", result.breakdowns.getOrNull(3)?.score?.toDouble() ?: 20.0, Color(0xFF818CF8))
            )
        }

        val standardData = StandardResultData(
            calculatorTitle = "Comprehensive Financial Health Audit",
            calculatorCategory = "Wealth Diagnostics",
            description = "360-degree quantitative diagnostic of liquidity, debt burden, investment allocation, and risk protection.",
            primaryResultLabel = "Overall Audit Score",
            primaryResultValue = "${result.overallScore} / 100 • ${result.rating}",
            donutSlices = healthSlices,
            donutCenterTitle = "${result.overallScore}",
            donutCenterSubtitle = "Score / 100",
            breakdownItems = result.breakdowns.map { b ->
                ResultBreakdownItem("${b.title} (${b.statusText})", "${b.score} / ${b.maxScore} pts", if (b.score >= 20) EmeraldPrimary else if (b.score >= 12) LimeAccent else Color(0xFFFDA4AF))
            },
            metricChips = listOf(
                ResultMetricChip("Score", "${result.overallScore}/100", Icons.Default.HealthAndSafety),
                ResultMetricChip("Rating", result.rating, Icons.Default.Stars),
                ResultMetricChip("Savings Rate", "${((investment / income) * 100).roundToInt()}%", Icons.Default.TrendingUp),
                ResultMetricChip("EMI Ratio", "${((emi / income) * 100).roundToInt()}%", Icons.Default.CreditScore)
            ),
            goalStatement = "Financial health diagnosis: Grade ${result.rating} with overall score ${result.overallScore}/100.",
            planSummaryText = "Income: ${CurrencyFormatter.formatInr(income)}, Expenses: ${CurrencyFormatter.formatInr(expenses)}, EMIs: ${CurrencyFormatter.formatInr(emi)}, Overall Score: ${result.overallScore}/100 (${result.rating}). Summary: ${result.summary}",
            additionalNotes = result.recommendations,
            customChart = {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    FinancialHealthGauge(score = result.overallScore, size = 130.dp)
                }
            }
        )

        StandardCalculatorResultCard(data = standardData)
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
    valueColor: Color = Color.Unspecified,
    isBold: Boolean = false
) {
    val resolvedColor = if (valueColor != Color.Unspecified) valueColor else TextPrimary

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
            color = resolvedColor,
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

        val crorepatiSlices = remember(result) {
            listOf(
                ChartSlice("Principal", result.totalInvested, Color(0xFF64748B)),
                ChartSlice("Gains", result.wealthGained, EmeraldPrimary)
            )
        }

        val standardData = StandardResultData(
            calculatorTitle = "Crorepati SIP Milestone Planner",
            calculatorCategory = "Investment Milestone",
            description = "Exact monthly systematic investment and time horizon roadmap to hit ${CurrencyFormatter.formatCompactInr(targetCorpus)} net worth.",
            primaryResultLabel = "Required Monthly SIP",
            primaryResultValue = "${CurrencyFormatter.formatInr(result.requiredMonthlySip)} /mo",
            donutSlices = crorepatiSlices,
            donutCenterTitle = CurrencyFormatter.formatCompactInr(result.targetCorpus),
            donutCenterSubtitle = "Goal Corpus",
            breakdownItems = listOf(
                ResultBreakdownItem("Required Monthly SIP", "${CurrencyFormatter.formatInr(result.requiredMonthlySip)} /mo", EmeraldPrimary, isPrimaryHighlight = true),
                ResultBreakdownItem("Target Milestone Corpus", CurrencyFormatter.formatInr(result.targetCorpus), LimeAccent, isPrimaryHighlight = true),
                ResultBreakdownItem("Compounding Wealth Gain", CurrencyFormatter.formatInr(result.wealthGained), EmeraldLight),
                ResultBreakdownItem("Your Total Principal Invested", CurrencyFormatter.formatInr(result.totalInvested), Color(0xFF64748B)),
                ResultBreakdownItem("Wealth Multiplier", "${String.format("%.1f", result.wealthMultiplier)}x your principal", TextPrimary)
            ),
            metricChips = listOf(
                ResultMetricChip("Target", CurrencyFormatter.formatCompactInr(targetCorpus), Icons.Default.Stars),
                ResultMetricChip("Monthly SIP", "${CurrencyFormatter.formatCompactInr(result.requiredMonthlySip)}/mo", Icons.Default.Payments),
                ResultMetricChip("Multiplier", "${String.format("%.1f", result.wealthMultiplier)}x", Icons.Default.FlashOn),
                ResultMetricChip("Horizon", "$targetYears Yrs", Icons.Default.Schedule)
            ),
            goalStatement = "Reach ${CurrencyFormatter.formatCompactInr(targetCorpus)} in $targetYears years with ${CurrencyFormatter.formatInr(result.requiredMonthlySip)}/mo SIP (${String.format("%.1f", result.wealthMultiplier)}x multiplier).",
            planSummaryText = "Target: ${CurrencyFormatter.formatInr(targetCorpus)}, Horizon: $targetYears yrs, Return: ${expectedReturn.roundToInt()}%, Required Monthly SIP: ${CurrencyFormatter.formatInr(result.requiredMonthlySip)}/mo, Total Invested: ${CurrencyFormatter.formatInr(result.totalInvested)}, Wealth Gain: ${CurrencyFormatter.formatInr(result.wealthGained)}, With 10% Step-Up: ${CurrencyFormatter.formatInr(result.requiredSipWith10PercentStepUp)}/mo.",
            additionalNotes = listOf(
                "Recommendation: Opt for Direct Plans of Nifty 50 or broad market index funds to avoid 1-1.5% regular plan distributor commissions.",
                "Starting with a 10% annual step-up allows early career investors to comfortably reach ₹1 Crore on modest starting income (${CurrencyFormatter.formatInr(result.requiredSipWith10PercentStepUp)}/mo initial).",
                "Review asset allocation every 3-5 years and rebalance into debt as the target milestone nears."
            ),
            progressionHeaders = listOf("Year", "Invested So Far", "Returns Earned", "Corpus Reached"),
            progressionRows = crorepatiSchedule.filter { it.year == 1 || it.year % 5 == 0 || it.year == targetYears }.map {
                listOf(
                    "${it.year} Yrs",
                    CurrencyFormatter.formatCompactInr(it.investedAmount),
                    CurrencyFormatter.formatCompactInr(it.returnsEarned),
                    CurrencyFormatter.formatCompactInr(it.totalValue)
                )
            },
            customChart = {
                SavingsGrowthVisualization(
                    points = crorepatiSchedule,
                    title = "\"Crorepati\" Wealth Trajectory",
                    subtitle = "Year-by-year curve showing principal invested vs compounding growth to ${CurrencyFormatter.formatCompactInr(targetCorpus)}"
                )
            }
        )

        StandardCalculatorResultCard(data = standardData)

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
                    text = "By increasing your SIP by just 10% each year as your salary hikes, your initial monthly burden is ~38% lower: start with ${CurrencyFormatter.formatInr(result.requiredSipWith10PercentStepUp)}/mo or reach ${CurrencyFormatter.formatCompactInr(targetCorpus)} ${String.format("%.1f", result.yearsSavedWithStepUp)} years faster!",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }
        }

        // Contextual Affiliate Placement
        AffiliateContextualCard(
            offer = AffiliateRepository.featuredOffers[0],
            customTitle = "🚀 Start This Crorepati SIP with 0% Commission Direct Funds"
        )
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

        val swpSlices = remember(result) {
            listOf(
                ChartSlice("Total Withdrawn", result.totalWithdrawn, Color(0xFF38BDF8)),
                ChartSlice("Remaining Corpus", result.finalRemainingCorpus, EmeraldPrimary)
            )
        }

        val standardData = StandardResultData(
            calculatorTitle = "SWP (Systematic Withdrawal Plan)",
            calculatorCategory = "Retirement & Monthly Cashflow",
            description = "Monthly pension cashflow and remaining capital portfolio longevity over $tenureYears years.",
            primaryResultLabel = "Final Remaining Corpus",
            primaryResultValue = CurrencyFormatter.formatInr(result.finalRemainingCorpus),
            donutSlices = swpSlices,
            donutCenterTitle = CurrencyFormatter.formatCompactInr(result.finalRemainingCorpus),
            donutCenterSubtitle = "Remaining",
            breakdownItems = listOf(
                ResultBreakdownItem("Final Remaining Corpus", CurrencyFormatter.formatInr(result.finalRemainingCorpus), EmeraldPrimary, isPrimaryHighlight = true),
                ResultBreakdownItem("Total Amount Withdrawn (${tenureYears * 12} mos)", CurrencyFormatter.formatInr(result.totalWithdrawn), Color(0xFF38BDF8), isPrimaryHighlight = true),
                ResultBreakdownItem("Total Value Created (Payout + Corpus)", CurrencyFormatter.formatInr(result.totalValueCreated), LimeAccent),
                ResultBreakdownItem("Initial Corpus Invested", CurrencyFormatter.formatInr(initialCorpus), TextSecondary),
                ResultBreakdownItem("Capital Status", if (result.isDepleted) "Depleted in Yr ${result.depletionYear}" else "Fully Sustainable", if (result.isDepleted) Color(0xFFFDA4AF) else SageGreen)
            ),
            metricChips = listOf(
                ResultMetricChip("Monthly Payout", "${CurrencyFormatter.formatCompactInr(monthlyWithdrawal)}/mo", Icons.Default.Payments),
                ResultMetricChip("Total Payout", CurrencyFormatter.formatCompactInr(result.totalWithdrawn), Icons.Default.TrendingDown),
                ResultMetricChip("Remaining", CurrencyFormatter.formatCompactInr(result.finalRemainingCorpus), Icons.Default.Savings),
                ResultMetricChip("Status", if (result.isDepleted) "Depleted" else "Sustainable", Icons.Default.Shield)
            ),
            goalStatement = "SWP provides ${CurrencyFormatter.formatInr(monthlyWithdrawal)}/mo for $tenureYears years with ${CurrencyFormatter.formatInr(result.finalRemainingCorpus)} remaining.",
            planSummaryText = "Corpus: ${CurrencyFormatter.formatInr(initialCorpus)}, Monthly Payout: ${CurrencyFormatter.formatInr(monthlyWithdrawal)}/mo, Return: ${String.format("%.1f", expectedReturn)}%, Tenure: $tenureYears yrs, Total Withdrawn: ${CurrencyFormatter.formatInr(result.totalWithdrawn)}, Remaining: ${CurrencyFormatter.formatInr(result.finalRemainingCorpus)}.",
            additionalNotes = listOf(
                "Tax Efficiency: SWP in Equity-oriented mutual funds is significantly more tax-efficient than FD interest (LTCG has ₹1.25 Lakh tax-free bracket).",
                "To ensure longevity, keep the withdrawal rate under the expected portfolio yield (typically 6-8% in conservative hybrid funds).",
                "A 3-year emergency buffer in liquid funds ensures market downturns do not force unit sales at distressed prices."
            ),
            progressionHeaders = listOf("Year", "Withdrawn So Far", "Interest Accrued", "Remaining Balance"),
            progressionRows = swpSchedule.filter { it.year == 1 || it.year % 5 == 0 || it.year == tenureYears }.map {
                listOf(
                    "${it.year} Yrs",
                    CurrencyFormatter.formatCompactInr(it.investedAmount),
                    CurrencyFormatter.formatCompactInr(it.returnsEarned),
                    CurrencyFormatter.formatCompactInr(it.totalValue)
                )
            },
            customChart = {
                SavingsGrowthVisualization(
                    points = swpSchedule,
                    title = "SWP Cashflow vs Remaining Corpus",
                    subtitle = "Track cumulative withdrawals against remaining investment corpus over $tenureYears years"
                )
            }
        )

        StandardCalculatorResultCard(data = standardData)

        // Contextual Affiliate Placement for SWP
        AffiliateContextualCard(
            offer = AffiliateRepository.featuredOffers[1],
            customTitle = "💰 Maximize Monthly SWP Cashflow: High-Yield Hybrid & Debt Funds"
        )
    }
}
