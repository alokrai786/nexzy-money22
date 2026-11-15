package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.utils.PdfReportData
import com.example.utils.PdfReportItem

/**
 * Itemized breakdown row with colored indicator dot, label, and formatted currency/percent value.
 */
data class ResultBreakdownItem(
    val label: String,
    val value: String,
    val color: Color,
    val valueColor: Color? = null,
    val isPrimaryHighlight: Boolean = false
)

/**
 * Compact metric chip for secondary parameters and key highlights.
 */
data class ResultMetricChip(
    val label: String,
    val value: String,
    val icon: ImageVector? = null,
    val accentColor: Color? = null
)

/**
 * Unified data contract for every NexzyMoney calculator's standardized results presentation.
 */
data class StandardResultData(
    val calculatorTitle: String,
    val category: String = "Calculators",
    val badgeTitle: String = "RESULT ANALYSIS",
    val badgeIcon: ImageVector = Icons.Default.Analytics,
    val highlightBadgeText: String? = null,
    val primaryResultLabel: String,
    val primaryResultValue: String,
    val primaryResultSubValue: String? = null,
    val breakdownItems: List<ResultBreakdownItem> = emptyList(),
    val chartSlices: List<ChartSlice> = emptyList(),
    val chartCenterTitle: String? = null,
    val chartCenterSubtitle: String? = null,
    val metricChips: List<ResultMetricChip> = emptyList(),
    val goalStatement: String = "",
    val planSummaryText: String = "",
    val additionalNotes: List<String> = emptyList(),
    val progressionHeaders: List<String> = emptyList(),
    val progressionRows: List<List<String>> = emptyList(),
    val calculatorCategory: String? = null,
    val description: String? = null,
    val donutSlices: List<ChartSlice>? = null,
    val donutCenterTitle: String? = null,
    val donutCenterSubtitle: String? = null,
    val customChart: (@Composable () -> Unit)? = null
)

/**
 * Standardized Calculator Header containing:
 * - Calculator title with icon
 * - Short description
 * - "Download Report" action button
 */
@Composable
fun StandardCalculatorHeader(
    title: String,
    description: String,
    icon: ImageVector,
    onDownloadClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x330891B2))
                        .border(1.dp, GlassBorderEmerald, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = FiroziElectric,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = title,
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp
                )
            }

            Button(
                onClick = onDownloadClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0x2410B981),
                    contentColor = EmeraldPrimary
                ),
                border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderEmerald),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.testTag("standard_download_report_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.PictureAsPdf,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = LimeAccent
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Download Report",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
        }

        Text(
            text = description,
            color = TextSecondary,
            fontSize = 13.sp,
            lineHeight = 18.sp
        )
    }
}

/**
 * Standardized Results Card matching the reference design:
 * - Premium dark background (#0D1822)
 * - Cyan/Teal border gradient with rounded corners (22.dp)
 * - Header pill with badge icon & title + highlight chip
 * - Large, bold primary financial result (32.sp)
 * - Interactive DonutChart with center title & color-coded breakdown
 * - Horizontal metric chips row
 * - Optional custom chart slot (e.g. compounding schedule, amortization curve)
 * - Standardized FinancialResultActionsRow (Download PDF, Share on WhatsApp, Share Card, Ask Gemini)
 */
@Composable
fun StandardCalculatorResultCard(
    data: StandardResultData,
    modifier: Modifier = Modifier,
    customChart: (@Composable () -> Unit)? = null
) {
    val isDark = LocalIsDarkTheme.current
    var showQuickDownloadDialog by remember { mutableStateOf(false) }

    val effectiveCategory = data.calculatorCategory ?: data.category
    val effectiveSlices = if (data.chartSlices.isNotEmpty()) data.chartSlices else (data.donutSlices ?: emptyList())
    val effectiveCenterTitle = data.chartCenterTitle ?: data.donutCenterTitle ?: data.primaryResultValue.take(8)
    val effectiveCenterSubtitle = data.chartCenterSubtitle ?: data.donutCenterSubtitle
    val effectiveCustomChart = customChart ?: data.customChart

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("standard_calculator_result_card"),
        cornerRadius = 22.dp,
        borderBrush = Brush.linearGradient(
            colors = listOf(
                FiroziElectric,
                FiroziElectric.copy(alpha = 0.5f),
                Color(0x2210B981)
            )
        ),
        borderWidth = 1.5.dp,
        backgroundColor = if (isDark) Color(0xF00D1822) else DarkSurfaceElevated
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // A. Header Pill & Highlight Tag Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brush.horizontalGradient(listOf(FiroziElectric, EmeraldDark)))
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = data.badgeIcon,
                        contentDescription = null,
                        tint = Color(0xFF022C22),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = data.badgeTitle,
                        color = Color(0xFF022C22),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp
                    )
                }

                if (data.highlightBadgeText != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x3310B981))
                            .border(1.dp, GlassBorderEmerald, RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = data.highlightBadgeText,
                            color = LimeAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // B. Primary Calculated Result
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = data.primaryResultLabel,
                    color = TextSecondary,
                    fontSize = 12.sp
                )
                Text(
                    text = data.primaryResultValue,
                    color = TextPrimary,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.5).sp
                )
                if (data.primaryResultSubValue != null) {
                    Text(
                        text = data.primaryResultSubValue,
                        color = FiroziElectric,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            HorizontalDivider(color = if (isDark) Color(0x2610B981) else DividerColor, thickness = 1.dp)

            // C. Interactive Chart & Itemized Breakdown
            if (effectiveSlices.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DonutChart(
                        slices = effectiveSlices,
                        modifier = Modifier.size(110.dp),
                        strokeWidth = 16.dp,
                        centerTitle = effectiveCenterTitle,
                        centerSubtitle = effectiveCenterSubtitle
                    )

                    Spacer(modifier = Modifier.width(18.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        data.breakdownItems.forEach { item ->
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(item.color)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = item.label,
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                                Text(
                                    text = item.value,
                                    color = item.valueColor ?: if (item.isPrimaryHighlight) LimeAccent else TextPrimary,
                                    fontSize = if (item.isPrimaryHighlight) 16.sp else 14.sp,
                                    fontWeight = if (item.isPrimaryHighlight) FontWeight.ExtraBold else FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            } else {
                // If no donut slices, display breakdown items in structured rows
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    data.breakdownItems.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(item.color)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = item.label, color = TextSecondary, fontSize = 12.sp)
                            }
                            Text(
                                text = item.value,
                                color = item.valueColor ?: if (item.isPrimaryHighlight) LimeAccent else TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // D. Metric Chips (Optional Secondary Parameters)
            if (data.metricChips.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    data.metricChips.forEach { chip ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isDark) Color(0x1AFFFFFF) else ChipUnselectedBg,
                            border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderEmerald)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (chip.icon != null) {
                                    Icon(
                                        imageVector = chip.icon,
                                        contentDescription = null,
                                        tint = chip.accentColor ?: FiroziElectric,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = chip.label,
                                        color = TextMuted,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = chip.value,
                                        color = chip.accentColor ?: TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // E. Optional Interactive Custom Chart Slot
            if (effectiveCustomChart != null) {
                effectiveCustomChart()
            }

            // F. Standardized Action Buttons (Download PDF, Share on WhatsApp, Milestone Card, Ask Gemini)
            FinancialResultActionsRow(
                calculatorTitle = data.calculatorTitle,
                category = effectiveCategory,
                goalStatement = data.goalStatement,
                metrics = data.breakdownItems.map { it.label to it.value },
                planSummaryText = data.planSummaryText,
                primaryResultText = data.primaryResultValue,
                additionalNotes = data.additionalNotes,
                progressionHeaders = data.progressionHeaders,
                progressionRows = data.progressionRows
            )
        }
    }

    if (showQuickDownloadDialog) {
        DownloadReportDialog(
            calculatorTitle = data.calculatorTitle,
            category = effectiveCategory,
            onDismiss = { showQuickDownloadDialog = false },
            buildReportData = { email, mobile ->
                PdfReportData(
                    calculatorTitle = data.calculatorTitle,
                    category = effectiveCategory,
                    userEmail = email,
                    userMobile = mobile,
                    summaryMetrics = data.breakdownItems.map {
                        PdfReportItem(it.label, it.value, it.isPrimaryHighlight)
                    },
                    additionalNotes = data.additionalNotes,
                    tableHeaders = data.progressionHeaders,
                    tableRows = data.progressionRows
                )
            }
        )
    }
}
