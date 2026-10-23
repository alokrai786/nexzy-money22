package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CalculatorType
import com.example.model.FinancialDashboardState
import com.example.ui.theme.*
import com.example.utils.CurrencyFormatter
import kotlin.math.max
import kotlin.math.roundToInt

enum class SnapshotTimeframe(val label: String, val pointCount: Int) {
    ONE_MONTH("1M", 4),
    SIX_MONTHS("6M", 6),
    ONE_YEAR("1Y", 12),
    THREE_YEARS("3Y", 6),
    ALL("All", 8)
}

data class AssetAllocationItem(
    val name: String,
    val shortName: String,
    val percent: Float,
    val amount: Double,
    val color: Color,
    val iconName: String,
    val benchmarkInfo: String
)

data class TrendPoint(
    val label: String,
    val value: Double,
    val gainFromStart: Double
)

/**
 * Top-level Portfolio Snapshot card displaying Total Net Worth,
 * multi-asset class distribution, and recent growth trends on the NexzyMoney dashboard.
 */
@Composable
fun PortfolioSnapshotCard(
    dashboardState: FinancialDashboardState,
    onOpenCalculator: (CalculatorType) -> Unit,
    onAdjustValuesRequested: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTimeframe by remember { mutableStateOf(SnapshotTimeframe.ONE_YEAR) }
    var selectedAssetIndex by remember { mutableStateOf<Int?>(null) }
    var selectedTrendPointIndex by remember { mutableStateOf<Int?>(null) }

    val totalAssets = dashboardState.totalAssets
    val totalLiabilities = dashboardState.totalLiabilities
    val netWorth = dashboardState.totalNetWorth

    // 5 Key Indian Asset Classes
    val assetAllocations = remember(dashboardState) {
        listOf(
            AssetAllocationItem(
                name = "Equity & Mutual Funds",
                shortName = "Equity",
                percent = dashboardState.equityAllocation,
                amount = totalAssets * dashboardState.equityAllocation,
                color = EmeraldPrimary,
                iconName = "trending_up",
                benchmarkInfo = "Target: 50–65% • Nifty 50, Flexi-cap, Mid-cap funds for long-term compounding."
            ),
            AssetAllocationItem(
                name = "Fixed Income & Debt",
                shortName = "Debt/EPF",
                percent = dashboardState.debtAllocation,
                amount = totalAssets * dashboardState.debtAllocation,
                color = CyanAccent,
                iconName = "account_balance",
                benchmarkInfo = "Target: 20–30% • EPF (8.25%), PPF (7.1%), high-grade corporate bonds for capital preservation."
            ),
            AssetAllocationItem(
                name = "Real Estate Equity",
                shortName = "Property",
                percent = dashboardState.realEstateAllocation,
                amount = totalAssets * dashboardState.realEstateAllocation,
                color = IndigoAccent,
                iconName = "home",
                benchmarkInfo = "Target: 10–20% • Primary residence or plot equity net of mortgage liability."
            ),
            AssetAllocationItem(
                name = "Sovereign & Physical Gold",
                shortName = "Gold",
                percent = dashboardState.goldAllocation,
                amount = totalAssets * dashboardState.goldAllocation,
                color = AmberAccent,
                iconName = "monetization_on",
                benchmarkInfo = "Target: 5–10% • Sovereign Gold Bonds (2.5% p.a. + capital gains tax-free) and Gold ETFs."
            ),
            AssetAllocationItem(
                name = "Liquid Cash & Emergency",
                shortName = "Cash",
                percent = dashboardState.liquidCashAllocation,
                amount = totalAssets * dashboardState.liquidCashAllocation,
                color = SageGreen,
                iconName = "savings",
                benchmarkInfo = "Target: 3–6 mos expenses • Sweep-in fixed deposits and liquid mutual funds for instant access."
            )
        )
    }

    // Historical trend progression generator based on timeframe
    val trendPoints = remember(selectedTimeframe, netWorth) {
        when (selectedTimeframe) {
            SnapshotTimeframe.ONE_MONTH -> {
                val startVal = netWorth * 0.988
                listOf(
                    TrendPoint("W1", startVal, 0.0),
                    TrendPoint("W2", netWorth * 0.992, netWorth * 0.004),
                    TrendPoint("W3", netWorth * 0.997, netWorth * 0.009),
                    TrendPoint("W4", netWorth, netWorth - startVal)
                )
            }
            SnapshotTimeframe.SIX_MONTHS -> {
                val startVal = netWorth * 0.925
                listOf(
                    TrendPoint("May", startVal, 0.0),
                    TrendPoint("Jun", netWorth * 0.938, netWorth * 0.013),
                    TrendPoint("Jul", netWorth * 0.952, netWorth * 0.027),
                    TrendPoint("Aug", netWorth * 0.965, netWorth * 0.040),
                    TrendPoint("Sep", netWorth * 0.982, netWorth * 0.057),
                    TrendPoint("Oct", netWorth, netWorth - startVal)
                )
            }
            SnapshotTimeframe.ONE_YEAR -> {
                val startVal = netWorth * 0.852
                listOf(
                    TrendPoint("Nov", startVal, 0.0),
                    TrendPoint("Dec", netWorth * 0.865, netWorth * 0.013),
                    TrendPoint("Jan", netWorth * 0.878, netWorth * 0.026),
                    TrendPoint("Feb", netWorth * 0.890, netWorth * 0.038),
                    TrendPoint("Mar", netWorth * 0.902, netWorth * 0.050),
                    TrendPoint("Apr", netWorth * 0.916, netWorth * 0.064),
                    TrendPoint("May", netWorth * 0.930, netWorth * 0.078),
                    TrendPoint("Jun", netWorth * 0.942, netWorth * 0.090),
                    TrendPoint("Jul", netWorth * 0.956, netWorth * 0.104),
                    TrendPoint("Aug", netWorth * 0.970, netWorth * 0.118),
                    TrendPoint("Sep", netWorth * 0.985, netWorth * 0.133),
                    TrendPoint("Oct", netWorth, netWorth - startVal)
                )
            }
            SnapshotTimeframe.THREE_YEARS -> {
                val startVal = netWorth * 0.610
                listOf(
                    TrendPoint("2023 H1", startVal, 0.0),
                    TrendPoint("2023 H2", netWorth * 0.685, netWorth * 0.075),
                    TrendPoint("2024 H1", netWorth * 0.760, netWorth * 0.150),
                    TrendPoint("2024 H2", netWorth * 0.840, netWorth * 0.230),
                    TrendPoint("2025 H1", netWorth * 0.920, netWorth * 0.310),
                    TrendPoint("Present", netWorth, netWorth - startVal)
                )
            }
            SnapshotTimeframe.ALL -> {
                val startVal = netWorth * 0.360
                listOf(
                    TrendPoint("Y-4", startVal, 0.0),
                    TrendPoint("Y-3", netWorth * 0.450, netWorth * 0.090),
                    TrendPoint("Y-2", netWorth * 0.580, netWorth * 0.220),
                    TrendPoint("Y-1", netWorth * 0.740, netWorth * 0.380),
                    TrendPoint("Now", netWorth, netWorth - startVal)
                )
            }
        }
    }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("portfolio_snapshot_card"),
        cornerRadius = 20.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ==============================================================
            // 1. TOP HEADER & TOTAL NET WORTH
            // ==============================================================
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(LimeAccent)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "PORTFOLIO SNAPSHOT",
                            color = LimeAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Total Net Worth",
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Adjust / Quick Edit Button
                IconButton(
                    onClick = onAdjustValuesRequested,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0x1F10B981))
                        .border(1.dp, GlassBorderEmerald, RoundedCornerShape(8.dp))
                        .testTag("adjust_snapshot_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = "Adjust Portfolio Values",
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Big Net Worth Number + Growth Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = CurrencyFormatter.formatInr(netWorth),
                        color = TextPrimary,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-0.5).sp,
                        modifier = Modifier.testTag("portfolio_net_worth_amount")
                    )
                    Text(
                        text = "Assets minus Liabilities (RBI Banking Standard)",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }

                // Annualized Growth Pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x2410B981))
                        .border(1.dp, EmeraldPrimary.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.TrendingUp,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "+${dashboardState.annualizedGrowthRate}% p.a.",
                                color = EmeraldPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "1-Yr Trajectory",
                                color = TextMuted,
                                fontSize = 9.sp
                            )
                        }
                    }
                }
            }

            // Assets vs Liabilities Split Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Total Assets Pill
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(DarkBg.copy(alpha = 0.6f))
                        .border(1.dp, GlassBorderEmerald, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldPrimary)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Gross Assets",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Text(
                            text = CurrencyFormatter.formatInr(totalAssets),
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "5 Asset Classes",
                            color = SageGreen,
                            fontSize = 10.sp
                        )
                    }
                }

                // Total Liabilities Pill
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(DarkBg.copy(alpha = 0.6f))
                        .border(1.dp, Color(0x33F59E0B), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(AmberAccent)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Total Liabilities",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Text(
                            text = CurrencyFormatter.formatInr(totalLiabilities),
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Debt Ratio: ${dashboardState.debtToAssetRatioPercent.roundToInt()}% (Healthy)",
                            color = AmberAccent,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 1.dp)

            // ==============================================================
            // 2. ASSET DISTRIBUTION (HORIZONTAL SEGMENTED BAR & CHIPS)
            // ==============================================================
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Asset Distribution",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tap category to inspect",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }

                // Segmented Multi-Color Distribution Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(ChipUnselectedBg)
                        .testTag("asset_distribution_bar")
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        assetAllocations.forEachIndexed { idx, asset ->
                            val isSelected = selectedAssetIndex == idx
                            Box(
                                modifier = Modifier
                                    .weight(asset.percent)
                                    .fillMaxHeight()
                                    .padding(horizontal = 0.75.dp)
                                    .clip(RoundedCornerShape(if (idx == 0) 7.dp else 0.dp, if (idx == assetAllocations.size - 1) 7.dp else 0.dp, if (idx == assetAllocations.size - 1) 7.dp else 0.dp, if (idx == 0) 7.dp else 0.dp))
                                    .background(
                                        if (selectedAssetIndex == null || isSelected) asset.color
                                        else asset.color.copy(alpha = 0.35f)
                                    )
                                    .clickable {
                                        selectedAssetIndex = if (isSelected) null else idx
                                    }
                            )
                        }
                    }
                }

                // Category Chips Legend Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    assetAllocations.forEachIndexed { idx, asset ->
                        val isSelected = selectedAssetIndex == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isSelected) asset.color.copy(alpha = 0.25f)
                                    else DarkBg.copy(alpha = 0.5f)
                                )
                                .border(
                                    1.dp,
                                    if (isSelected) asset.color else Color(0x1AFFFFFF),
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    selectedAssetIndex = if (isSelected) null else idx
                                }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(asset.color)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${(asset.percent * 100).roundToInt()}%",
                                        color = TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = asset.shortName,
                                    color = TextMuted,
                                    fontSize = 9.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Expandable inspection details for selected asset
                selectedAssetIndex?.let { idx ->
                    val asset = assetAllocations[idx]
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(asset.color.copy(alpha = 0.12f))
                            .border(1.dp, asset.color.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = asset.name,
                                    color = asset.color,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = CurrencyFormatter.formatInr(asset.amount),
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = asset.benchmarkInfo,
                                color = TextSecondary,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 1.dp)

            // ==============================================================
            // 3. RECENT GROWTH TRENDS & INTERACTIVE TRAJECTORY
            // ==============================================================
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Net Worth Growth Trend",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Trajectory over historical horizons",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }

                    // Timeframe Pill Selector
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(DarkBg.copy(alpha = 0.7f))
                            .border(1.dp, GlassBorderEmerald, RoundedCornerShape(8.dp))
                            .padding(2.dp)
                    ) {
                        SnapshotTimeframe.entries.forEach { tf ->
                            val isSelected = selectedTimeframe == tf
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSelected) EmeraldPrimary else Color.Transparent)
                                    .clickable {
                                        selectedTimeframe = tf
                                        selectedTrendPointIndex = null
                                    }
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = tf.label,
                                    color = if (isSelected) DarkBg else TextSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // Interactive Growth Curve Canvas Chart
                val points = trendPoints
                val isChartDark = LocalIsDarkTheme.current
                val chartGridColor = DividerColor
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isChartDark) Color(0xFF090E17) else Color(0xFFF1F5F9))
                        .border(1.dp, DividerColor, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("growth_trend_chart")
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(points) {
                                detectTapGestures { tapOffset ->
                                    val pointSpacing = size.width / (points.size - 1).coerceAtLeast(1)
                                    val tappedIndex = ((tapOffset.x + (pointSpacing / 2)) / pointSpacing).toInt()
                                    if (tappedIndex in points.indices) {
                                        selectedTrendPointIndex = tappedIndex
                                    }
                                }
                            }
                    ) {
                        val width = size.width
                        val height = size.height
                        val minVal = points.minOf { it.value } * 0.96
                        val maxVal = points.maxOf { it.value } * 1.02
                        val valRange = (maxVal - minVal).coerceAtLeast(1.0)

                        val path = Path()
                        val fillPath = Path()
                        val pointCoords = mutableListOf<Offset>()

                        points.forEachIndexed { i, pt ->
                            val x = if (points.size > 1) (i.toFloat() / (points.size - 1)) * width else width / 2
                            val y = height - (((pt.value - minVal) / valRange) * height).toFloat()
                            val coord = Offset(x, y)
                            pointCoords.add(coord)

                            if (i == 0) {
                                path.moveTo(x, y)
                                fillPath.moveTo(x, height)
                                fillPath.lineTo(x, y)
                            } else {
                                path.lineTo(x, y)
                                fillPath.lineTo(x, y)
                            }
                        }

                        // Close fill path
                        fillPath.lineTo(width, height)
                        fillPath.close()

                        // Draw subtle grid lines
                        drawLine(
                            color = chartGridColor,
                            start = Offset(0f, height * 0.25f),
                            end = Offset(width, height * 0.25f),
                            strokeWidth = 1f
                        )
                        drawLine(
                            color = chartGridColor,
                            start = Offset(0f, height * 0.75f),
                            end = Offset(width, height * 0.75f),
                            strokeWidth = 1f
                        )

                        // Draw glowing gradient fill under curve
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    EmeraldPrimary.copy(alpha = 0.35f),
                                    CyanAccent.copy(alpha = 0.05f),
                                    Color.Transparent
                                )
                            )
                        )

                        // Draw main line path
                        drawPath(
                            path = path,
                            brush = Brush.horizontalGradient(
                                colors = listOf(CyanAccent, EmeraldPrimary, LimeAccent)
                            ),
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )

                        // Draw point dots
                        pointCoords.forEachIndexed { idx, offset ->
                            val isSelected = selectedTrendPointIndex == idx || (selectedTrendPointIndex == null && idx == pointCoords.size - 1)
                            if (isSelected) {
                                drawCircle(
                                    color = EmeraldPrimary.copy(alpha = 0.4f),
                                    radius = 8.dp.toPx(),
                                    center = offset
                                )
                            }
                            drawCircle(
                                color = if (isSelected) LimeAccent else EmeraldPrimary,
                                radius = if (isSelected) 4.5.dp.toPx() else 3.dp.toPx(),
                                center = offset
                            )
                        }
                    }

                    // Floating info readout for selected/active point
                    val activeIndex = selectedTrendPointIndex ?: (points.size - 1)
                    val activePoint = points[activeIndex]
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isChartDark) Color(0xCC000000) else Color(0xEEFFFFFF))
                            .border(1.dp, DividerColor, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${activePoint.label}: ",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                        Text(
                            text = CurrencyFormatter.formatInr(activePoint.value),
                            color = if (isChartDark) LimeAccent else EmeraldDark,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (activePoint.gainFromStart > 0) {
                            Text(
                                text = " (+${CurrencyFormatter.formatCompactInr(activePoint.gainFromStart)})",
                                color = EmeraldLight,
                                fontSize = 10.sp
                            )
                        }
                    }
                }

                // Growth Metrics Summary Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TrendMetricItem(
                        label = "Capital Appreciation",
                        value = "+₹4.90L",
                        subtext = "11.6% portfolio gain",
                        color = EmeraldPrimary
                    )
                    TrendMetricItem(
                        label = "New Capital Added",
                        value = "+₹1.85L",
                        subtext = "SIPs & savings",
                        color = CyanAccent
                    )
                    TrendMetricItem(
                        label = "Portfolio CAGR",
                        value = "${dashboardState.annualizedGrowthRate}%",
                        subtext = "Annualized yield",
                        color = LimeAccent
                    )
                }
            }

            // ==============================================================
            // 4. ACTION AFFORDANCES
            // ==============================================================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onOpenCalculator(CalculatorType.HEALTH_SCORE) },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("audit_net_worth_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = null,
                        tint = DarkBg,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Audit Health",
                        color = DarkBg,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = { onOpenCalculator(CalculatorType.CROREPATI_SIP) },
                    shape = RoundedCornerShape(10.dp),
                    border = ButtonDefaults.outlinedButtonBorder.copy(
                        brush = Brush.horizontalGradient(listOf(GlassBorderEmerald, GlassBorderEmerald))
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("plan_crorepati_snapshot_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = AmberAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Crore Target 👑",
                        color = SageGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun TrendMetricItem(
    label: String,
    value: String,
    subtext: String,
    color: Color
) {
    Column {
        Text(
            text = label,
            color = TextMuted,
            fontSize = 10.sp
        )
        Text(
            text = value,
            color = color,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = subtext,
            color = TextSecondary,
            fontSize = 9.sp
        )
    }
}
