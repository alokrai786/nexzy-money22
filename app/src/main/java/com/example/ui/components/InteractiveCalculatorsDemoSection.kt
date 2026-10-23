package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CalculatorType
import com.example.ui.theme.*
import com.example.utils.CurrencyFormatter
import com.example.utils.FinancialCalculators
import java.util.Locale
import kotlin.math.roundToInt

enum class InteractiveDemoType(
    val title: String,
    val subtitle: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val accentColor: Color,
    val targetCalculator: CalculatorType
) {
    SIP(
        title = "SIP Wealth 🚀",
        subtitle = "Monthly Investment & Compounding",
        icon = Icons.Default.TrendingUp,
        accentColor = Color(0xFF0891B2), // Firozi
        targetCalculator = CalculatorType.SIP
    ),
    HOME_LOAN(
        title = "Home Loan EMI 🏡",
        subtitle = "Monthly EMI & Interest Breakdown",
        icon = Icons.Default.Home,
        accentColor = Color(0xFF0284C7), // Sky Firozi
        targetCalculator = CalculatorType.HOME_LOAN_EMI
    ),
    HEALTH_SCORE(
        title = "Health Score 💅",
        subtitle = "Savings, Debt & Emergency Readiness",
        icon = Icons.Default.Speed,
        accentColor = Color(0xFFEC4899), // Gen-Z Pink
        targetCalculator = CalculatorType.HEALTH_SCORE
    )
}

/**
 * Interactive Demo Versions of the top 3 most popular calculators on the Homepage:
 * 1. SIP Calculator
 * 2. Home Loan EMI Calculator
 * 3. Financial Health Score
 *
 * Allows users to adjust sample sliders, pick presets, and see immediate real-time calculations
 * without having to navigate away from the home screen.
 */
@Composable
fun InteractiveCalculatorsDemoSection(
    onOpenCalculator: (CalculatorType) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedDemo by remember { mutableStateOf(InteractiveDemoType.SIP) }
    val isDark = LocalIsDarkTheme.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("interactive_demo_section"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color(0x3310B981) else Color(0x22059669)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = if (isDark) LimeAccent else EmeraldDark,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = "LIVE INTERACTIVE PREVIEWS",
                        color = if (isDark) LimeAccent else EmeraldDark,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Try Top Calculators Instantly",
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isDark) Color(0x1F10B981) else Color(0x18059669),
                border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderEmerald)
            ) {
                Text(
                    text = "Live Results",
                    color = if (isDark) EmeraldLight else EmeraldDark,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // Subtitle explanation
        Text(
            text = "Experiment with real sample numbers below to preview outcomes instantly before launching full comprehensive plans.",
            color = TextSecondary,
            fontSize = 12.5.sp,
            lineHeight = 17.sp
        )

        // Segmented Control Switcher Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            InteractiveDemoType.entries.forEach { demo ->
                val isSelected = demo == selectedDemo
                val tabAccent = demo.accentColor

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = when {
                        isSelected -> if (isDark) tabAccent.copy(alpha = 0.22f) else tabAccent.copy(alpha = 0.15f)
                        else -> ChipUnselectedBg
                    },
                    border = androidx.compose.foundation.BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) tabAccent else ChipUnselectedBorder
                    ),
                    modifier = Modifier
                        .clickable { selectedDemo = demo }
                        .testTag("demo_tab_${demo.name.lowercase(Locale.ROOT)}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            imageVector = demo.icon,
                            contentDescription = null,
                            tint = if (isSelected) tabAccent else TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = demo.title,
                            color = if (isSelected) TextPrimary else TextSecondary,
                            fontSize = 12.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Interactive Card Container with Crossfade
        AnimatedContent(
            targetState = selectedDemo,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "demoContentTransition"
        ) { demo ->
            when (demo) {
                InteractiveDemoType.SIP -> SipInteractiveDemoCard(
                    onOpenFull = { onOpenCalculator(CalculatorType.SIP) }
                )
                InteractiveDemoType.HOME_LOAN -> HomeLoanInteractiveDemoCard(
                    onOpenFull = { onOpenCalculator(CalculatorType.HOME_LOAN_EMI) }
                )
                InteractiveDemoType.HEALTH_SCORE -> FinancialHealthInteractiveDemoCard(
                    onOpenFull = { onOpenCalculator(CalculatorType.HEALTH_SCORE) }
                )
            }
        }
    }
}

// =====================================================================
// 1. SIP CALCULATOR INTERACTIVE DEMO
// =====================================================================
@Composable
private fun SipInteractiveDemoCard(onOpenFull: () -> Unit) {
    val isDark = LocalIsDarkTheme.current
    var monthlySip by remember { mutableStateOf(10000.0) }
    var returnRate by remember { mutableStateOf(12.0) }
    var tenureYears by remember { mutableStateOf(10) }

    val sipResult = remember(monthlySip, returnRate, tenureYears) {
        FinancialCalculators.calculateSip(
            monthlyInvestment = monthlySip,
            annualReturnRate = returnRate,
            tenureYears = tenureYears
        )
    }

    val wealthMultiplier = if (sipResult.investedAmount > 0) {
        sipResult.totalValue / sipResult.investedAmount
    } else 1.0

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        borderBrush = Brush.linearGradient(
            listOf(
                Color(0xFF10B981).copy(alpha = if (isDark) 0.5f else 0.4f),
                Color(0xFF10B981).copy(alpha = 0.15f),
                GlassBorderSubtle
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header with badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.TrendingUp,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "SIP WEALTH ACCUMULATION",
                        color = EmeraldPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0x2210B981),
                    border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderEmerald)
                ) {
                    Text(
                        text = String.format(Locale.US, "%.1fx Multiplier", wealthMultiplier),
                        color = if (isDark) LimeAccent else EmeraldDark,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            // Quick Preset Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    Triple("Starter (₹5K/mo, 10y)", 5000.0, 10),
                    Triple("Balanced (₹10K/mo, 15y)", 10000.0, 15),
                    Triple("Aggressive (₹25K/mo, 15y)", 25000.0, 15),
                    Triple("Crorepati (₹50K/mo, 20y)", 50000.0, 20)
                ).forEach { (label, amt, yrs) ->
                    val isSelected = monthlySip == amt && tenureYears == yrs
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) EmeraldPrimary.copy(alpha = 0.2f) else ChipUnselectedBg,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isSelected) EmeraldPrimary else ChipUnselectedBorder
                        ),
                        modifier = Modifier.clickable {
                            monthlySip = amt
                            tenureYears = yrs
                        }
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) TextPrimary else TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Slider 1: Monthly Investment
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Monthly Investment", color = TextSecondary, fontSize = 12.sp)
                    Text(
                        CurrencyFormatter.formatInr(monthlySip),
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = monthlySip.toFloat(),
                    onValueChange = { monthlySip = (it / 1000).roundToInt() * 1000.0 },
                    valueRange = 1000f..100000f,
                    steps = 98,
                    colors = SliderDefaults.colors(
                        thumbColor = EmeraldPrimary,
                        activeTrackColor = EmeraldPrimary,
                        inactiveTrackColor = DividerColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("demo_sip_slider")
                )
            }

            // Slider 2: Expected Return Rate
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Expected Return (p.a.)", color = TextSecondary, fontSize = 12.sp)
                    Text(
                        String.format(Locale.US, "%.1f%%", returnRate),
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = returnRate.toFloat(),
                    onValueChange = { returnRate = (it * 2).roundToInt() / 2.0 },
                    valueRange = 6f..24f,
                    steps = 35,
                    colors = SliderDefaults.colors(
                        thumbColor = EmeraldPrimary,
                        activeTrackColor = EmeraldPrimary,
                        inactiveTrackColor = DividerColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Slider 3: Time Horizon (Years)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Investment Tenure", color = TextSecondary, fontSize = 12.sp)
                    Text(
                        "$tenureYears Years",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = tenureYears.toFloat(),
                    onValueChange = { tenureYears = it.roundToInt() },
                    valueRange = 1f..30f,
                    steps = 28,
                    colors = SliderDefaults.colors(
                        thumbColor = EmeraldPrimary,
                        activeTrackColor = EmeraldPrimary,
                        inactiveTrackColor = DividerColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Live Output Result Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = DarkSurfaceElevated,
                border = androidx.compose.foundation.BorderStroke(1.dp, DividerColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = "Expected Maturity Corpus",
                                color = TextSecondary,
                                fontSize = 11.5.sp
                            )
                            Text(
                                text = CurrencyFormatter.formatInr(sipResult.totalValue),
                                color = if (isDark) LimeAccent else EmeraldDark,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Black
                            )
                        }

                        Text(
                            text = CurrencyFormatter.formatCompactInr(sipResult.totalValue),
                            color = TextMuted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Ratio Bar (Invested vs Gains)
                    val investedFraction = if (sipResult.totalValue > 0) {
                        (sipResult.investedAmount / sipResult.totalValue).toFloat().coerceIn(0.05f, 0.95f)
                    } else 0.5f

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(DividerColor)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .weight(investedFraction)
                                    .background(EmeraldPrimary)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .weight(1f - investedFraction)
                                    .background(Color(0xFF38BDF8))
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldPrimary)
                                )
                                Text(
                                    text = "Invested: ${CurrencyFormatter.formatCompactInr(sipResult.investedAmount)}",
                                    color = TextSecondary,
                                    fontSize = 10.5.sp
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF38BDF8))
                                )
                                Text(
                                    text = "Gains: +${CurrencyFormatter.formatCompactInr(sipResult.estReturns)}",
                                    color = TextSecondary,
                                    fontSize = 10.5.sp
                                )
                            }
                        }
                    }
                }
            }

            // Launch Full Calculator Button
            Button(
                onClick = onOpenFull,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("demo_open_full_sip_cta"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = if (isDark) Color(0xFF022C22) else Color.White
                )
            ) {
                Text(
                    text = "Open Comprehensive SIP & Schedule",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Default.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

// =====================================================================
// 2. HOME LOAN EMI INTERACTIVE DEMO
// =====================================================================
@Composable
private fun HomeLoanInteractiveDemoCard(onOpenFull: () -> Unit) {
    val isDark = LocalIsDarkTheme.current
    var loanAmount by remember { mutableStateOf(5000000.0) } // ₹50 Lakhs
    var interestRate by remember { mutableStateOf(8.5) }
    var tenureYears by remember { mutableStateOf(20) }

    val emiResult = remember(loanAmount, interestRate, tenureYears) {
        FinancialCalculators.calculateHomeLoanEmi(
            principal = loanAmount,
            annualRate = interestRate,
            tenureYears = tenureYears
        )
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        borderBrush = Brush.linearGradient(
            listOf(
                Color(0xFF38BDF8).copy(alpha = if (isDark) 0.5f else 0.4f),
                Color(0xFF38BDF8).copy(alpha = 0.15f),
                GlassBorderSubtle
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Home,
                        contentDescription = null,
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "HOME LOAN EMI AUDIT",
                        color = Color(0xFF38BDF8),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0x2238BDF8),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x4438BDF8))
                ) {
                    Text(
                        text = "Amortised",
                        color = Color(0xFF38BDF8),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            // Quick Preset Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    Triple("Starter (₹30L, 20y)", 3000000.0, 20),
                    Triple("2BHK Metro (₹60L, 20y)", 6000000.0, 20),
                    Triple("3BHK Prime (₹90L, 25y)", 9000000.0, 25),
                    Triple("Luxury Villa (₹1.5Cr, 20y)", 15000000.0, 20)
                ).forEach { (label, amt, yrs) ->
                    val isSelected = loanAmount == amt && tenureYears == yrs
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) Color(0x3338BDF8) else ChipUnselectedBg,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isSelected) Color(0xFF38BDF8) else ChipUnselectedBorder
                        ),
                        modifier = Modifier.clickable {
                            loanAmount = amt
                            tenureYears = yrs
                        }
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) TextPrimary else TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Slider 1: Loan Principal Amount
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Loan Amount", color = TextSecondary, fontSize = 12.sp)
                    Text(
                        CurrencyFormatter.formatCompactInr(loanAmount),
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = loanAmount.toFloat(),
                    onValueChange = { loanAmount = (it / 100000).roundToInt() * 100000.0 },
                    valueRange = 500000f..20000000f,
                    steps = 194,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFF38BDF8),
                        activeTrackColor = Color(0xFF38BDF8),
                        inactiveTrackColor = DividerColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Slider 2: Interest Rate
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Interest Rate (p.a.)", color = TextSecondary, fontSize = 12.sp)
                    Text(
                        String.format(Locale.US, "%.2f%%", interestRate),
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = interestRate.toFloat(),
                    onValueChange = { interestRate = (it * 10).roundToInt() / 10.0 },
                    valueRange = 6.5f..14.0f,
                    steps = 74,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFF38BDF8),
                        activeTrackColor = Color(0xFF38BDF8),
                        inactiveTrackColor = DividerColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Slider 3: Loan Tenure
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Loan Tenure", color = TextSecondary, fontSize = 12.sp)
                    Text(
                        "$tenureYears Years",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = tenureYears.toFloat(),
                    onValueChange = { tenureYears = it.roundToInt() },
                    valueRange = 5f..30f,
                    steps = 24,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFF38BDF8),
                        activeTrackColor = Color(0xFF38BDF8),
                        inactiveTrackColor = DividerColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Live Output Result Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = DarkSurfaceElevated,
                border = androidx.compose.foundation.BorderStroke(1.dp, DividerColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = "Monthly Installment (EMI)",
                                color = TextSecondary,
                                fontSize = 11.5.sp
                            )
                            Text(
                                text = "${CurrencyFormatter.formatInr(emiResult.monthlyEmi)} / mo",
                                color = Color(0xFF38BDF8),
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Black
                            )
                        }

                        Text(
                            text = "Total ${CurrencyFormatter.formatCompactInr(emiResult.totalPayment)}",
                            color = TextMuted,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // Ratio Bar (Principal vs Interest)
                    val pRatio = emiResult.principalRatio.coerceIn(0.05f, 0.95f)

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(DividerColor)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .weight(pRatio)
                                    .background(Color(0xFF38BDF8))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .weight(1f - pRatio)
                                    .background(Color(0xFFF59E0B))
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF38BDF8))
                                )
                                Text(
                                    text = "Principal: ${CurrencyFormatter.formatCompactInr(loanAmount)} (${(pRatio * 100).roundToInt()}%)",
                                    color = TextSecondary,
                                    fontSize = 10.5.sp
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFF59E0B))
                                )
                                Text(
                                    text = "Interest: ${CurrencyFormatter.formatCompactInr(emiResult.totalInterest)} (${((1f - pRatio) * 100).roundToInt()}%)",
                                    color = TextSecondary,
                                    fontSize = 10.5.sp
                                )
                            }
                        }
                    }
                }
            }

            // Launch Full Calculator Button
            Button(
                onClick = onOpenFull,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("demo_open_full_loan_cta"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF38BDF8),
                    contentColor = if (isDark) Color(0xFF032238) else Color.White
                )
            ) {
                Text(
                    text = "Open Full Loan Calculator & Amortisation",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Default.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

// =====================================================================
// 3. FINANCIAL HEALTH SCORE INTERACTIVE DEMO
// =====================================================================
@Composable
private fun FinancialHealthInteractiveDemoCard(onOpenFull: () -> Unit) {
    val isDark = LocalIsDarkTheme.current
    var monthlyIncome by remember { mutableStateOf(80000.0) }
    var monthlyExpenses by remember { mutableStateOf(35000.0) }
    var monthlyEmi by remember { mutableStateOf(18000.0) }
    var emergencyFund by remember { mutableStateOf(200000.0) }
    var monthlyInvestment by remember { mutableStateOf(20000.0) }

    val healthResult = remember(
        monthlyIncome,
        monthlyExpenses,
        monthlyEmi,
        emergencyFund,
        monthlyInvestment
    ) {
        FinancialCalculators.calculateFinancialHealthScore(
            monthlyIncome = monthlyIncome,
            monthlyExpenses = monthlyExpenses,
            monthlyEmi = monthlyEmi,
            emergencyFund = emergencyFund,
            monthlyInvestment = monthlyInvestment,
            hasHealthInsurance = true,
            hasTermInsurance = true
        )
    }

    val score = healthResult.overallScore
    val scoreColor = when {
        score >= 80 -> Color(0xFF10B981)
        score >= 65 -> Color(0xFFA3E635)
        score >= 50 -> Color(0xFFF59E0B)
        else -> Color(0xFFEF4444)
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        borderBrush = Brush.linearGradient(
            listOf(
                scoreColor.copy(alpha = if (isDark) 0.5f else 0.4f),
                scoreColor.copy(alpha = 0.15f),
                GlassBorderSubtle
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Speed,
                        contentDescription = null,
                        tint = scoreColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "360° FINANCIAL AUDIT",
                        color = scoreColor,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = scoreColor.copy(alpha = 0.2f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, scoreColor.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "100-Point Model",
                        color = scoreColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            // Quick Persona Presets
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    Pair("Fresh Pro (₹45K)", 45000.0 to 10000.0),
                    Pair("Balanced (₹80K)", 80000.0 to 20000.0),
                    Pair("Senior (₹1.5L)", 150000.0 to 45000.0),
                    Pair("Debt Free (₹1.2L)", 120000.0 to 40000.0)
                ).forEach { (label, pair) ->
                    val isSelected = monthlyIncome == pair.first
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) scoreColor.copy(alpha = 0.2f) else ChipUnselectedBg,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isSelected) scoreColor else ChipUnselectedBorder
                        ),
                        modifier = Modifier.clickable {
                            monthlyIncome = pair.first
                            monthlyInvestment = pair.second
                            monthlyExpenses = pair.first * 0.45
                            monthlyEmi = if (label.contains("Debt Free")) 0.0 else pair.first * 0.20
                            emergencyFund = (monthlyExpenses + monthlyEmi) * 5.0
                        }
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) TextPrimary else TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Slider 1: Monthly Income
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Monthly In-Hand Income", color = TextSecondary, fontSize = 12.sp)
                    Text(
                        CurrencyFormatter.formatInr(monthlyIncome),
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = monthlyIncome.toFloat(),
                    onValueChange = { monthlyIncome = (it / 5000).roundToInt() * 5000.0 },
                    valueRange = 25000f..300000f,
                    steps = 54,
                    colors = SliderDefaults.colors(
                        thumbColor = scoreColor,
                        activeTrackColor = scoreColor,
                        inactiveTrackColor = DividerColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Slider 2: Monthly EMIs / Debts
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Monthly EMIs & Debt", color = TextSecondary, fontSize = 12.sp)
                    Text(
                        CurrencyFormatter.formatInr(monthlyEmi),
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = monthlyEmi.toFloat(),
                    onValueChange = { monthlyEmi = (it / 2000).roundToInt() * 2000.0 },
                    valueRange = 0f..100000f,
                    steps = 49,
                    colors = SliderDefaults.colors(
                        thumbColor = scoreColor,
                        activeTrackColor = scoreColor,
                        inactiveTrackColor = DividerColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Slider 3: Monthly Investments / SIP
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Monthly Investments & Savings", color = TextSecondary, fontSize = 12.sp)
                    Text(
                        CurrencyFormatter.formatInr(monthlyInvestment),
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = monthlyInvestment.toFloat(),
                    onValueChange = { monthlyInvestment = (it / 2000).roundToInt() * 2000.0 },
                    valueRange = 0f..100000f,
                    steps = 49,
                    colors = SliderDefaults.colors(
                        thumbColor = scoreColor,
                        activeTrackColor = scoreColor,
                        inactiveTrackColor = DividerColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Live Score Gauge Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = DarkSurfaceElevated,
                border = androidx.compose.foundation.BorderStroke(1.dp, DividerColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Composite Health Index",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = healthResult.rating,
                            color = TextPrimary,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        val savingsRate = if (monthlyIncome > 0) ((monthlyInvestment / monthlyIncome) * 100).roundToInt() else 0
                        val dti = if (monthlyIncome > 0) ((monthlyEmi / monthlyIncome) * 100).roundToInt() else 0
                        Text(
                            text = "Savings: $savingsRate% • DTI: $dti%",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }

                    // Score Circle
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(scoreColor.copy(alpha = 0.18f))
                            .border(2.dp, scoreColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$score",
                                color = scoreColor,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "/100",
                                color = scoreColor.copy(alpha = 0.8f),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Launch Full Calculator Button
            Button(
                onClick = onOpenFull,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("demo_open_full_health_cta"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = scoreColor,
                    contentColor = if (isDark) Color(0xFF142407) else Color.White
                )
            ) {
                Text(
                    text = "Open Full 360° Diagnostic & Action Plan",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Default.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
