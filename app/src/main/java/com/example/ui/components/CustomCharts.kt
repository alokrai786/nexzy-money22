package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

data class ChartSlice(
    val label: String,
    val value: Double,
    val color: Color
)

@Composable
fun DonutChart(
    slices: List<ChartSlice>,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 22.dp,
    centerTitle: String? = null,
    centerSubtitle: String? = null
) {
    val total = slices.sumOf { it.value }.coerceAtLeast(1.0)

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val canvasSize = size.minDimension
            val radius = (canvasSize - strokePx) / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            var startAngle = -90f

            slices.forEach { slice ->
                val sweepAngle = ((slice.value / total) * 360f).toFloat()
                if (sweepAngle > 0.5f) {
                    drawArc(
                        color = slice.color,
                        startAngle = startAngle,
                        sweepAngle = sweepAngle - 2f, // Small gap between slices
                        useCenter = false,
                        topLeft = Offset(center.x - radius, center.y - radius),
                        size = Size(radius * 2, radius * 2),
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
                startAngle += sweepAngle
            }
        }

        if (centerTitle != null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = centerTitle,
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                if (centerSubtitle != null) {
                    Text(
                        text = centerSubtitle,
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
fun SmoothProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    brush: Brush = Brush.horizontalGradient(listOf(EmeraldPrimary, LimeAccent)),
    trackColor: Color = Color.Unspecified
) {
    val resolvedTrackColor = if (trackColor == Color.Unspecified) ChipUnselectedBg else trackColor
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 600),
        label = "progressBar"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(resolvedTrackColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(animatedProgress)
                .clip(RoundedCornerShape(height / 2))
                .background(brush)
        )
    }
}

@Composable
fun FinancialHealthGauge(
    score: Int,
    modifier: Modifier = Modifier,
    size: Dp = 140.dp
) {
    val progress = (score / 100f).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(700),
        label = "gauge"
    )

    val trackArcColor = ChipUnselectedBg

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 14.dp.toPx()
            val canvasSize = this.size.minDimension
            val radius = (canvasSize - strokePx) / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)

            // Track arc: 240 degrees (from 150 deg to 390 deg)
            drawArc(
                color = trackArcColor,
                startAngle = 150f,
                sweepAngle = 240f,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Score arc
            val sweep = 240f * animatedProgress
            val gaugeBrush = Brush.sweepGradient(
                listOf(RoseExpense, AmberAccent, SageGreen, EmeraldPrimary, LimeAccent)
            )

            drawArc(
                brush = Brush.horizontalGradient(listOf(EmeraldPrimary, LimeAccent)),
                startAngle = 150f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 10.dp)
        ) {
            Text(
                text = "$score",
                color = TextPrimary,
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "/ 100",
                color = TextSecondary,
                fontSize = 12.sp
            )
            Text(
                text = if (score >= 75) "EXCELLENT" else if (score >= 60) "GOOD" else "ACTION NEEDED",
                color = if (score >= 75) EmeraldPrimary else if (score >= 60) LimeAccent else AmberAccent,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
fun MiniTrendSparkline(
    modifier: Modifier = Modifier,
    color: Color = EmeraldPrimary
) {
    Canvas(modifier = modifier) {
        val path = Path()
        val w = size.width
        val h = size.height

        val points = listOf(
            Offset(0f, h * 0.8f),
            Offset(w * 0.2f, h * 0.7f),
            Offset(w * 0.4f, h * 0.85f),
            Offset(w * 0.6f, h * 0.4f),
            Offset(w * 0.8f, h * 0.5f),
            Offset(w, h * 0.15f)
        )

        path.moveTo(points[0].x, points[0].y)
        for (i in 1 until points.size) {
            val prev = points[i - 1]
            val curr = points[i]
            val cx = (prev.x + curr.x) / 2
            path.cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
        }

        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
        )

        // Glow gradient fill under line
        val fillPath = Path().apply {
            addPath(path)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(color.copy(alpha = 0.25f), Color.Transparent)
            )
        )
    }
}
