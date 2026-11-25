package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.YearlyAmortizationPoint
import com.example.model.YearlyGrowthPoint
import com.example.ui.theme.*
import com.example.utils.CurrencyFormatter
import kotlin.math.max
import kotlin.math.roundToInt

// -------------------------------------------------------------
// RECHARTS-STYLE LINE & AREA CHART
// -------------------------------------------------------------

@Composable
fun RechartsAreaLineChart(
    points: List<YearlyGrowthPoint>,
    modifier: Modifier = Modifier,
    height: Int = 220,
    primaryColor: Color = EmeraldPrimary,
    secondaryColor: Color = Color(0xFF64748B),
    onPointSelected: ((YearlyGrowthPoint?) -> Unit)? = null
) {
    if (points.isEmpty()) return

    val textMeasurer = rememberTextMeasurer()
    var selectedIndex by remember { mutableStateOf<Int?>(null) }

    val maxValue = remember(points) {
        val peak = points.maxOfOrNull { max(it.totalValue, it.investedAmount) } ?: 1.0
        peak * 1.15 // 15% headroom for aesthetic spacing
    }
    val isDark = LocalIsDarkTheme.current
    val axisLabelColor = TextSecondary
    val mutedTextColor = TextMuted
    val centerDotColor = DarkSurfaceElevated
    val gridLineColor = if (isDark) Color(0x1FFFFFFF) else Color(0x1F0F172A)
    val cursorLineColor = if (isDark) Color(0x80FFFFFF) else Color(0x800F172A)
    val activeDotCenterColor = if (isDark) Color.White else DarkSurface

    Box(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height.dp)
                .pointerInput(points) {
                    detectTapGestures(
                        onTap = { offset ->
                            val paddingLeft = 45.dp.toPx()
                            val paddingRight = 16.dp.toPx()
                            val chartWidth = size.width - paddingLeft - paddingRight
                            val clampedX = (offset.x - paddingLeft).coerceIn(0f, chartWidth)
                            val step = chartWidth / (points.size - 1).coerceAtLeast(1)
                            val index = (clampedX / step).roundToInt().coerceIn(0, points.size - 1)
                            selectedIndex = index
                            onPointSelected?.invoke(points[index])
                        }
                    )
                }
                .pointerInput(points) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            val paddingLeft = 45.dp.toPx()
                            val paddingRight = 16.dp.toPx()
                            val chartWidth = size.width - paddingLeft - paddingRight
                            val clampedX = (offset.x - paddingLeft).coerceIn(0f, chartWidth)
                            val step = chartWidth / (points.size - 1).coerceAtLeast(1)
                            val index = (clampedX / step).roundToInt().coerceIn(0, points.size - 1)
                            selectedIndex = index
                            onPointSelected?.invoke(points[index])
                        },
                        onDrag = { change, _ ->
                            val paddingLeft = 45.dp.toPx()
                            val paddingRight = 16.dp.toPx()
                            val chartWidth = size.width - paddingLeft - paddingRight
                            val clampedX = (change.position.x - paddingLeft).coerceIn(0f, chartWidth)
                            val step = chartWidth / (points.size - 1).coerceAtLeast(1)
                            val index = (clampedX / step).roundToInt().coerceIn(0, points.size - 1)
                            selectedIndex = index
                            onPointSelected?.invoke(points[index])
                        }
                    )
                }
        ) {
            val paddingLeft = 45.dp.toPx()
            val paddingRight = 16.dp.toPx()
            val paddingTop = 20.dp.toPx()
            val paddingBottom = 30.dp.toPx()

            val chartWidth = size.width - paddingLeft - paddingRight
            val chartHeight = size.height - paddingTop - paddingBottom

            // 1. Recharts-style Horizontal Grid Lines (Cartesian Grid)
            val gridLines = 4
            val dashedEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

            for (i in 0..gridLines) {
                val y = paddingTop + (chartHeight * (i.toFloat() / gridLines))
                val gridVal = maxValue * (1f - (i.toFloat() / gridLines))

                drawLine(
                    color = gridLineColor,
                    start = Offset(paddingLeft, y),
                    end = Offset(size.width - paddingRight, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dashedEffect
                )

                // Y-axis compact currency labels
                val label = CurrencyFormatter.formatCompactInr(gridVal)
                drawText(
                    textMeasurer = textMeasurer,
                    text = label,
                    style = TextStyle(
                        color = mutedTextColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    topLeft = Offset(2.dp.toPx(), y - 7.dp.toPx())
                )
            }

            // 2. Compute Canvas Points for Lines
            val xStep = chartWidth / (points.size - 1).coerceAtLeast(1)

            val totalValuePoints = points.mapIndexed { idx, pt ->
                val x = paddingLeft + (idx * xStep)
                val y = paddingTop + chartHeight * (1f - (pt.totalValue / maxValue).toFloat().coerceIn(0f, 1f))
                Offset(x, y)
            }

            val investedPoints = points.mapIndexed { idx, pt ->
                val x = paddingLeft + (idx * xStep)
                val y = paddingTop + chartHeight * (1f - (pt.investedAmount / maxValue).toFloat().coerceIn(0f, 1f))
                Offset(x, y)
            }

            // 3. Build Smooth Catmull-Rom / Monotone Bezier Paths
            fun buildSmoothPath(pts: List<Offset>): Path {
                val path = Path()
                if (pts.isEmpty()) return path
                path.moveTo(pts[0].x, pts[0].y)
                for (i in 1 until pts.size) {
                    val prev = pts[i - 1]
                    val curr = pts[i]
                    val cx = (prev.x + curr.x) / 2f
                    path.cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
                }
                return path
            }

            val totalValuePath = buildSmoothPath(totalValuePoints)
            val investedPath = buildSmoothPath(investedPoints)

            // 4. Draw Gradient Area Fill for Total Value (Emerald Glow)
            val areaFillPath = Path().apply {
                addPath(totalValuePath)
                lineTo(totalValuePoints.last().x, paddingTop + chartHeight)
                lineTo(totalValuePoints.first().x, paddingTop + chartHeight)
                close()
            }

            drawPath(
                path = areaFillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.35f),
                        primaryColor.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    startY = paddingTop,
                    endY = paddingTop + chartHeight
                )
            )

            // 5. Draw Secondary Line (Invested Capital - Dashed or Thin)
            drawPath(
                path = investedPath,
                color = secondaryColor,
                style = Stroke(
                    width = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
                )
            )

            // 6. Draw Primary Line (Total Projected Wealth - Solid Emerald Glow)
            drawPath(
                path = totalValuePath,
                color = primaryColor,
                style = Stroke(
                    width = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
            )

            // 7. X-Axis Tick Labels (Year Milestones)
            val stepDivisor = if (points.size > 15) 5 else if (points.size > 8) 2 else 1
            points.forEachIndexed { idx, pt ->
                if (idx == 0 || idx == points.size - 1 || (pt.year % stepDivisor == 0)) {
                    val x = paddingLeft + (idx * xStep)
                    drawText(
                        textMeasurer = textMeasurer,
                        text = "Y${pt.year}",
                        style = TextStyle(
                            color = axisLabelColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        topLeft = Offset(x - 8.dp.toPx(), paddingTop + chartHeight + 8.dp.toPx())
                    )
                }
            }

            // 8. Recharts-style Interactive Tooltip Indicator (Vertical Cursor + Active Dots)
            selectedIndex?.let { index ->
                if (index in points.indices) {
                    val activePt = points[index]
                    val activeOffsetTotal = totalValuePoints[index]
                    val activeOffsetInvested = investedPoints[index]

                    // Vertical Recharts cursor line
                    drawLine(
                        color = cursorLineColor,
                        start = Offset(activeOffsetTotal.x, paddingTop),
                        end = Offset(activeOffsetTotal.x, paddingTop + chartHeight),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    )

                    // Secondary Active Dot (Invested)
                    drawCircle(
                        color = secondaryColor,
                        radius = 4.dp.toPx(),
                        center = activeOffsetInvested
                    )
                    drawCircle(
                        color = centerDotColor,
                        radius = 2.dp.toPx(),
                        center = activeOffsetInvested
                    )

                    // Primary Active Dot (Total Wealth)
                    drawCircle(
                        color = primaryColor.copy(alpha = 0.4f),
                        radius = 9.dp.toPx(),
                        center = activeOffsetTotal
                    )
                    drawCircle(
                        color = primaryColor,
                        radius = 5.5.dp.toPx(),
                        center = activeOffsetTotal
                    )
                    drawCircle(
                        color = activeDotCenterColor,
                        radius = 2.5.dp.toPx(),
                        center = activeOffsetTotal
                    )
                }
            }
        }

        // 9. Floating Recharts Glassmorphism Tooltip
        selectedIndex?.let { idx ->
            if (idx in points.indices) {
                val pt = points[idx]
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 4.dp, end = 8.dp)
                ) {
                    RechartsTooltipCard(
                        header = "Year ${pt.year} Projection",
                        items = listOf(
                            TooltipItem("Total Wealth", CurrencyFormatter.formatInr(pt.totalValue), primaryColor),
                            TooltipItem("Invested", CurrencyFormatter.formatInr(pt.investedAmount), secondaryColor),
                            TooltipItem("Wealth Gain", "+${CurrencyFormatter.formatInr(pt.returnsEarned)}", LimeAccent)
                        ),
                        onDismiss = { selectedIndex = null }
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------
// RECHARTS-STYLE BAR CHART (Stacked or Grouped Bars)
// -------------------------------------------------------------

@Composable
fun RechartsBarChart(
    points: List<YearlyAmortizationPoint>,
    modifier: Modifier = Modifier,
    height: Int = 220,
    principalColor: Color = EmeraldPrimary,
    interestColor: Color = RoseExpense,
    onPointSelected: ((YearlyAmortizationPoint?) -> Unit)? = null
) {
    if (points.isEmpty()) return

    val textMeasurer = rememberTextMeasurer()
    var selectedIndex by remember { mutableStateOf<Int?>(null) }

    // Each bar shows Principal + Interest paid in that year
    val maxAnnualPayment = remember(points) {
        val peak = points.maxOfOrNull { it.principalPaidYear + it.interestPaidYear } ?: 1.0
        peak * 1.15
    }
    val isDark = LocalIsDarkTheme.current
    val axisLabelColor = TextSecondary
    val mutedTextColor = TextMuted
    val gridLineColor = if (isDark) Color(0x1FFFFFFF) else Color(0x1F0F172A)
    val selectionStrokeColor = if (isDark) Color.White else Color(0xFF0F172A)

    Box(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height.dp)
                .pointerInput(points) {
                    detectTapGestures(
                        onTap = { offset ->
                            val paddingLeft = 45.dp.toPx()
                            val paddingRight = 16.dp.toPx()
                            val chartWidth = size.width - paddingLeft - paddingRight
                            val barSlotWidth = chartWidth / points.size
                            val clampedX = (offset.x - paddingLeft).coerceIn(0f, chartWidth)
                            val index = (clampedX / barSlotWidth).toInt().coerceIn(0, points.size - 1)
                            selectedIndex = index
                            onPointSelected?.invoke(points[index])
                        }
                    )
                }
                .pointerInput(points) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            val paddingLeft = 45.dp.toPx()
                            val paddingRight = 16.dp.toPx()
                            val chartWidth = size.width - paddingLeft - paddingRight
                            val barSlotWidth = chartWidth / points.size
                            val clampedX = (offset.x - paddingLeft).coerceIn(0f, chartWidth)
                            val index = (clampedX / barSlotWidth).toInt().coerceIn(0, points.size - 1)
                            selectedIndex = index
                            onPointSelected?.invoke(points[index])
                        },
                        onDrag = { change, _ ->
                            val paddingLeft = 45.dp.toPx()
                            val paddingRight = 16.dp.toPx()
                            val chartWidth = size.width - paddingLeft - paddingRight
                            val barSlotWidth = chartWidth / points.size
                            val clampedX = (change.position.x - paddingLeft).coerceIn(0f, chartWidth)
                            val index = (clampedX / barSlotWidth).toInt().coerceIn(0, points.size - 1)
                            selectedIndex = index
                            onPointSelected?.invoke(points[index])
                        }
                    )
                }
        ) {
            val paddingLeft = 45.dp.toPx()
            val paddingRight = 16.dp.toPx()
            val paddingTop = 20.dp.toPx()
            val paddingBottom = 30.dp.toPx()

            val chartWidth = size.width - paddingLeft - paddingRight
            val chartHeight = size.height - paddingTop - paddingBottom

            // 1. Recharts Cartesian Grid Lines
            val gridLines = 4
            val dashedEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

            for (i in 0..gridLines) {
                val y = paddingTop + (chartHeight * (i.toFloat() / gridLines))
                val gridVal = maxAnnualPayment * (1f - (i.toFloat() / gridLines))

                drawLine(
                    color = gridLineColor,
                    start = Offset(paddingLeft, y),
                    end = Offset(size.width - paddingRight, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dashedEffect
                )

                val label = CurrencyFormatter.formatCompactInr(gridVal)
                drawText(
                    textMeasurer = textMeasurer,
                    text = label,
                    style = TextStyle(
                        color = mutedTextColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    topLeft = Offset(2.dp.toPx(), y - 7.dp.toPx())
                )
            }

            // 2. Draw Stacked Bars (Principal on bottom, Interest on top)
            val barSlotWidth = chartWidth / points.size
            val barWidth = (barSlotWidth * 0.65f).coerceIn(6f, 32.dp.toPx())

            points.forEachIndexed { idx, pt ->
                val slotCenterX = paddingLeft + (idx * barSlotWidth) + (barSlotWidth / 2f)
                val barLeft = slotCenterX - (barWidth / 2f)

                val principalFraction = (pt.principalPaidYear / maxAnnualPayment).toFloat().coerceIn(0f, 1f)
                val interestFraction = (pt.interestPaidYear / maxAnnualPayment).toFloat().coerceIn(0f, 1f)

                val principalHeight = chartHeight * principalFraction
                val interestHeight = chartHeight * interestFraction

                val isSelected = selectedIndex == idx

                // Dim unselected bars slightly when one is focused
                val alphaMult = if (selectedIndex == null || isSelected) 1f else 0.45f

                // Principal Bar (Bottom portion)
                val principalTopY = paddingTop + chartHeight - principalHeight
                drawRect(
                    color = principalColor.copy(alpha = alphaMult),
                    topLeft = Offset(barLeft, principalTopY),
                    size = Size(barWidth, principalHeight)
                )

                // Interest Bar (Top portion with rounded corners)
                val interestTopY = principalTopY - interestHeight
                val path = Path().apply {
                    addRoundRect(
                        RoundRect(
                            rect = Rect(
                                offset = Offset(barLeft, interestTopY),
                                size = Size(barWidth, interestHeight)
                            ),
                            topLeft = CornerRadius(4.dp.toPx()),
                            topRight = CornerRadius(4.dp.toPx())
                        )
                    )
                }
                drawPath(path = path, color = interestColor.copy(alpha = alphaMult))

                // Highlight border if selected
                if (isSelected) {
                    val totalHeight = principalHeight + interestHeight
                    drawRoundRect(
                        color = selectionStrokeColor,
                        topLeft = Offset(barLeft - 2f, interestTopY - 2f),
                        size = Size(barWidth + 4f, totalHeight + 4f),
                        cornerRadius = CornerRadius(5.dp.toPx()),
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }

                // X-axis label
                val stepDivisor = if (points.size > 15) 5 else if (points.size > 8) 2 else 1
                if (idx == 0 || idx == points.size - 1 || (pt.year % stepDivisor == 0)) {
                    drawText(
                        textMeasurer = textMeasurer,
                        text = "Y${pt.year}",
                        style = TextStyle(
                            color = if (isSelected) LimeAccent else axisLabelColor,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        topLeft = Offset(slotCenterX - 7.dp.toPx(), paddingTop + chartHeight + 8.dp.toPx())
                    )
                }
            }
        }

        // 3. Floating Tooltip for Selected Bar
        selectedIndex?.let { idx ->
            if (idx in points.indices) {
                val pt = points[idx]
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 4.dp, end = 8.dp)
                ) {
                    RechartsTooltipCard(
                        header = "Year ${pt.year} Amortization",
                        items = listOf(
                            TooltipItem("Principal Paid", CurrencyFormatter.formatInr(pt.principalPaidYear), principalColor),
                            TooltipItem("Interest Paid", CurrencyFormatter.formatInr(pt.interestPaidYear), interestColor),
                            TooltipItem("Remaining Debt", CurrencyFormatter.formatInr(pt.remainingBalance), AmberAccent)
                        ),
                        onDismiss = { selectedIndex = null }
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------
// RECHARTS-STYLE LOAN BALANCE DECAY LINE CHART
// -------------------------------------------------------------

@Composable
fun RechartsLoanBalanceLineChart(
    points: List<YearlyAmortizationPoint>,
    initialPrincipal: Double,
    modifier: Modifier = Modifier,
    height: Int = 220,
    balanceColor: Color = AmberAccent,
    principalPaidColor: Color = EmeraldPrimary
) {
    if (points.isEmpty()) return

    val textMeasurer = rememberTextMeasurer()
    var selectedIndex by remember { mutableStateOf<Int?>(null) }
    val maxLoan = initialPrincipal.coerceAtLeast(1.0) * 1.1
    val isDark = LocalIsDarkTheme.current
    val axisLabelColor = TextSecondary
    val mutedTextColor = TextMuted
    val gridLineColor = if (isDark) Color(0x1FFFFFFF) else Color(0x1F0F172A)
    val cursorLineColor = if (isDark) Color(0x80FFFFFF) else Color(0x800F172A)
    val activeDotCenterColor = if (isDark) Color.White else DarkSurface

    Box(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height.dp)
                .pointerInput(points) {
                    detectTapGestures(
                        onTap = { offset ->
                            val paddingLeft = 45.dp.toPx()
                            val paddingRight = 16.dp.toPx()
                            val chartWidth = size.width - paddingLeft - paddingRight
                            val clampedX = (offset.x - paddingLeft).coerceIn(0f, chartWidth)
                            val step = chartWidth / (points.size - 1).coerceAtLeast(1)
                            val index = (clampedX / step).roundToInt().coerceIn(0, points.size - 1)
                            selectedIndex = index
                        }
                    )
                }
                .pointerInput(points) {
                    detectDragGestures { change, _ ->
                        val paddingLeft = 45.dp.toPx()
                        val paddingRight = 16.dp.toPx()
                        val chartWidth = size.width - paddingLeft - paddingRight
                        val clampedX = (change.position.x - paddingLeft).coerceIn(0f, chartWidth)
                        val step = chartWidth / (points.size - 1).coerceAtLeast(1)
                        val index = (clampedX / step).roundToInt().coerceIn(0, points.size - 1)
                        selectedIndex = index
                    }
                }
        ) {
            val paddingLeft = 45.dp.toPx()
            val paddingRight = 16.dp.toPx()
            val paddingTop = 20.dp.toPx()
            val paddingBottom = 30.dp.toPx()

            val chartWidth = size.width - paddingLeft - paddingRight
            val chartHeight = size.height - paddingTop - paddingBottom

            val dashedEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

            // Grid Lines
            for (i in 0..4) {
                val y = paddingTop + (chartHeight * (i.toFloat() / 4))
                val gridVal = maxLoan * (1f - (i.toFloat() / 4))

                drawLine(
                    color = gridLineColor,
                    start = Offset(paddingLeft, y),
                    end = Offset(size.width - paddingRight, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dashedEffect
                )

                val label = CurrencyFormatter.formatCompactInr(gridVal)
                drawText(
                    textMeasurer = textMeasurer,
                    text = label,
                    style = TextStyle(color = mutedTextColor, fontSize = 9.sp, fontWeight = FontWeight.Medium),
                    topLeft = Offset(2.dp.toPx(), y - 7.dp.toPx())
                )
            }

            val xStep = chartWidth / (points.size - 1).coerceAtLeast(1)

            // Remaining Balance points
            val balanceOffsets = points.mapIndexed { idx, pt ->
                val x = paddingLeft + (idx * xStep)
                val y = paddingTop + chartHeight * (1f - (pt.remainingBalance / maxLoan).toFloat().coerceIn(0f, 1f))
                Offset(x, y)
            }

            // Cumulative Principal paid points
            val cumulativeOffsets = points.mapIndexed { idx, pt ->
                val x = paddingLeft + (idx * xStep)
                val y = paddingTop + chartHeight * (1f - (pt.totalPrincipalPaidSoFar / maxLoan).toFloat().coerceIn(0f, 1f))
                Offset(x, y)
            }

            fun buildSmooth(pts: List<Offset>): Path {
                val p = Path()
                if (pts.isEmpty()) return p
                p.moveTo(pts[0].x, pts[0].y)
                for (i in 1 until pts.size) {
                    val prev = pts[i - 1]
                    val curr = pts[i]
                    val cx = (prev.x + curr.x) / 2f
                    p.cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
                }
                return p
            }

            val balancePath = buildSmooth(balanceOffsets)
            val cumulativePath = buildSmooth(cumulativeOffsets)

            // Area under balance path
            val balanceArea = Path().apply {
                addPath(balancePath)
                lineTo(balanceOffsets.last().x, paddingTop + chartHeight)
                lineTo(balanceOffsets.first().x, paddingTop + chartHeight)
                close()
            }

            drawPath(
                path = balanceArea,
                brush = Brush.verticalGradient(
                    colors = listOf(balanceColor.copy(alpha = 0.25f), Color.Transparent),
                    startY = paddingTop,
                    endY = paddingTop + chartHeight
                )
            )

            // Cumulative Principal Line
            drawPath(
                path = cumulativePath,
                color = principalPaidColor,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, pathEffect = dashedEffect)
            )

            // Remaining Balance Line
            drawPath(
                path = balancePath,
                color = balanceColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            // X-axis ticks
            val stepDivisor = if (points.size > 15) 5 else if (points.size > 8) 2 else 1
            points.forEachIndexed { idx, pt ->
                if (idx == 0 || idx == points.size - 1 || (pt.year % stepDivisor == 0)) {
                    val x = paddingLeft + (idx * xStep)
                    drawText(
                        textMeasurer = textMeasurer,
                        text = "Y${pt.year}",
                        style = TextStyle(color = axisLabelColor, fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                        topLeft = Offset(x - 8.dp.toPx(), paddingTop + chartHeight + 8.dp.toPx())
                    )
                }
            }

            // Active Cursor
            selectedIndex?.let { index ->
                if (index in points.indices) {
                    val activePt = points[index]
                    val offset = balanceOffsets[index]

                    drawLine(
                        color = cursorLineColor,
                        start = Offset(offset.x, paddingTop),
                        end = Offset(offset.x, paddingTop + chartHeight),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = dashedEffect
                    )

                    drawCircle(color = balanceColor, radius = 5.dp.toPx(), center = offset)
                    drawCircle(color = activeDotCenterColor, radius = 2.dp.toPx(), center = offset)
                }
            }
        }

        selectedIndex?.let { idx ->
            if (idx in points.indices) {
                val pt = points[idx]
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 4.dp, end = 8.dp)
                ) {
                    RechartsTooltipCard(
                        header = "Year ${pt.year} Debt Status",
                        items = listOf(
                            TooltipItem("Remaining Balance", CurrencyFormatter.formatInr(pt.remainingBalance), balanceColor),
                            TooltipItem("Principal Paid So Far", CurrencyFormatter.formatInr(pt.totalPrincipalPaidSoFar), principalPaidColor),
                            TooltipItem("Interest Paid So Far", CurrencyFormatter.formatInr(pt.totalInterestPaidSoFar), RoseExpense)
                        ),
                        onDismiss = { selectedIndex = null }
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------
// RECHARTS GLASSMORPHISM TOOLTIP COMPONENT
// -------------------------------------------------------------

data class TooltipItem(
    val label: String,
    val value: String,
    val color: Color
)

@Composable
fun RechartsTooltipCard(
    header: String,
    items: List<TooltipItem>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(DarkSurfaceElevated.copy(alpha = 0.96f))
            .border(1.dp, if (isDark) Color(0x33FFFFFF) else GlassBorderSubtle, RoundedCornerShape(12.dp))
            .clickable { onDismiss() }
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = header,
                color = TextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            items.forEach { item ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(item.color)
                    )
                    Text(
                        text = "${item.label}:",
                        color = TextMuted,
                        fontSize = 10.sp
                    )
                    Text(
                        text = item.value,
                        color = item.color,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------
// COMPLETE SAVINGS GROWTH RECHARTS VISUALIZATION CARD
// -------------------------------------------------------------

enum class GrowthChartMode {
    AREA_CURVE,
    YEARLY_BARS
}

@Composable
fun SavingsGrowthVisualization(
    points: List<YearlyGrowthPoint>,
    title: String = "Wealth Accumulation Timeline",
    subtitle: String = "Interactive Recharts growth curve & compounding milestones",
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return

    val isDark = LocalIsDarkTheme.current
    var chartMode by remember { mutableStateOf(GrowthChartMode.AREA_CURVE) }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("savings_growth_recharts_card"),
        cornerRadius = 20.dp,
        borderBrush = Brush.linearGradient(
            listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), GlassBorderSubtle)
        ),
        backgroundColor = DarkSurfaceElevated
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header with View Switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "GROWTH VISUALIZER",
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = title,
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = subtitle,
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }

                // Switcher Pills [ Area Curve ] [ Bars ]
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(ChipUnselectedBg)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (chartMode == GrowthChartMode.AREA_CURVE) ElectricBlueButton else Color.Transparent)
                            .clickable { chartMode = GrowthChartMode.AREA_CURVE }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("chart_mode_curve")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShowChart,
                            contentDescription = "Area Line",
                            tint = if (chartMode == GrowthChartMode.AREA_CURVE) Color.White else TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (chartMode == GrowthChartMode.YEARLY_BARS) ElectricBlueButton else Color.Transparent)
                            .clickable { chartMode = GrowthChartMode.YEARLY_BARS }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("chart_mode_bars")
                    ) {
                        Icon(
                            imageVector = Icons.Default.BarChart,
                            contentDescription = "Yearly Bars",
                            tint = if (chartMode == GrowthChartMode.YEARLY_BARS) Color.White else TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(EmeraldPrimary)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Total Wealth (Gains + Invested)",
                        color = TextGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF64748B))
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Capital Invested",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            // Chart Render
            when (chartMode) {
                GrowthChartMode.AREA_CURVE -> {
                    RechartsAreaLineChart(
                        points = points,
                        primaryColor = EmeraldPrimary,
                        secondaryColor = Color(0xFF64748B)
                    )
                }
                GrowthChartMode.YEARLY_BARS -> {
                    // Convert growth points to stacked bars: Invested (bottom) + Returns (top)
                    val amortizationPoints = points.map { pt ->
                        YearlyAmortizationPoint(
                            year = pt.year,
                            yearLabel = pt.yearLabel,
                            principalPaidYear = pt.investedAmount,
                            interestPaidYear = pt.returnsEarned,
                            totalPrincipalPaidSoFar = pt.investedAmount,
                            totalInterestPaidSoFar = pt.returnsEarned,
                            remainingBalance = pt.totalValue
                        )
                    }
                    RechartsBarChart(
                        points = amortizationPoints,
                        principalColor = Color(0xFF64748B),
                        interestColor = EmeraldPrimary
                    )
                }
            }

            // Interactive instruction footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tip: Tap or drag across any year to inspect milestone details",
                    color = TextMuted,
                    fontSize = 10.sp
                )

                // Crossover milestone
                val crossoverYear = points.firstOrNull { it.returnsEarned >= it.investedAmount }?.year
                if (crossoverYear != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isDark) Color(0xFF133326) else Color(0xFFE7F7EF))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "Wealth Crossover: Year $crossoverYear",
                            color = TextLimeHighlight,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// COMPLETE LOAN AMORTIZATION RECHARTS VISUALIZATION CARD
// -------------------------------------------------------------

enum class AmortizationChartMode {
    STACKED_BARS,
    BALANCE_DECAY
}

@Composable
fun LoanAmortizationVisualization(
    points: List<YearlyAmortizationPoint>,
    initialPrincipal: Double,
    title: String = "Amortization & Payoff Schedule",
    subtitle: String = "Yearly Principal vs. Interest breakdown and debt reduction curve",
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return

    val isDark = LocalIsDarkTheme.current
    var chartMode by remember { mutableStateOf(AmortizationChartMode.STACKED_BARS) }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("loan_amortization_recharts_card"),
        cornerRadius = 20.dp,
        borderBrush = Brush.linearGradient(
            listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), GlassBorderSubtle)
        ),
        backgroundColor = DarkSurfaceElevated
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header with Switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "AMORTIZATION SCHEDULE",
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = title,
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = subtitle,
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }

                // Switcher Pills [ Bars ] [ Curve ]
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(ChipUnselectedBg)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (chartMode == AmortizationChartMode.STACKED_BARS) ElectricBlueButton else Color.Transparent)
                            .clickable { chartMode = AmortizationChartMode.STACKED_BARS }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("amortization_mode_bars")
                    ) {
                        Icon(
                            imageVector = Icons.Default.BarChart,
                            contentDescription = "Yearly Payment Bars",
                            tint = if (chartMode == AmortizationChartMode.STACKED_BARS) Color.White else TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (chartMode == AmortizationChartMode.BALANCE_DECAY) ElectricBlueButton else Color.Transparent)
                            .clickable { chartMode = AmortizationChartMode.BALANCE_DECAY }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("amortization_mode_decay")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShowChart,
                            contentDescription = "Balance Decay Curve",
                            tint = if (chartMode == AmortizationChartMode.BALANCE_DECAY) Color.White else TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (chartMode == AmortizationChartMode.STACKED_BARS) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(EmeraldPrimary))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(text = "Principal Paid", color = if (isDark) EmeraldLight else EmeraldDark, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(RoseExpense))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(text = "Interest Paid", color = RoseExpense, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(AmberAccent))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(text = "Outstanding Debt", color = AmberAccent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(EmeraldPrimary))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(text = "Principal Paid", color = if (isDark) EmeraldLight else EmeraldDark, fontSize = 11.sp)
                    }
                }
            }

            // Chart
            when (chartMode) {
                AmortizationChartMode.STACKED_BARS -> {
                    RechartsBarChart(
                        points = points,
                        principalColor = EmeraldPrimary,
                        interestColor = RoseExpense
                    )
                }
                AmortizationChartMode.BALANCE_DECAY -> {
                    RechartsLoanBalanceLineChart(
                        points = points,
                        initialPrincipal = initialPrincipal,
                        balanceColor = AmberAccent,
                        principalPaidColor = EmeraldPrimary
                    )
                }
            }

            // Footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tip: Touch any bar to inspect yearly principal & interest",
                    color = TextMuted,
                    fontSize = 10.sp
                )

                // 50% payoff milestone
                val halfPaidYear = points.firstOrNull { it.totalPrincipalPaidSoFar >= initialPrincipal / 2.0 }?.year
                if (halfPaidYear != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x3310B981))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "50% Debt Cleared: Year $halfPaidYear",
                            color = EmeraldLight,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
