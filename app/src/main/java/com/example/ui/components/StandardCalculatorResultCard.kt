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
    val customChart: (@Composable () -> Unit)? = null,
    val showAskAiAction: Boolean = true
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
    val colorScheme = MaterialTheme.colorScheme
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
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colorScheme.primaryContainer)
                        .border(1.dp, colorScheme.primary.copy(alpha = 0.28f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = colorScheme.onBackground,
                    maxLines = 2
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            FilledTonalButton(
                onClick = onDownloadClick,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = colorScheme.primaryContainer,
                    contentColor = colorScheme.onPrimaryContainer
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 44.dp)
                    .testTag("standard_download_report_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.PictureAsPdf,
                    contentDescription = "Download PDF Report",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "PDF Report",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Standardized Results Card aligned with NexzyMoney Midnight Fintech Design System:
 * - Deep Navy (#0B1D35) in Dark mode, Pure White (#FFFFFF) in Light mode
 * - Subtle Electric Blue accent border + tabular financial figures
 * - Interactive DonutChart with itemized breakdown
 * - Horizontal metric chips row
 * - Optional custom chart slot (e.g. compounding schedule, amortization curve)
 * - Standardized FinancialResultActionsRow (Download PDF, Share on WhatsApp, Share Card, Add Reminder, Ask AI)
 */
@Composable
fun StandardCalculatorResultCard(
    data: StandardResultData,
    modifier: Modifier = Modifier,
    customChart: (@Composable () -> Unit)? = null
) {
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    var showQuickDownloadDialog by remember { mutableStateOf(false) }

    val effectiveCategory = data.calculatorCategory ?: data.category
    val effectiveSlices = if (data.chartSlices.isNotEmpty()) data.chartSlices else (data.donutSlices ?: emptyList())
    val effectiveCenterTitle = data.chartCenterTitle ?: data.donutCenterTitle ?: data.primaryResultValue.take(8)
    val effectiveCenterSubtitle = data.chartCenterSubtitle ?: data.donutCenterSubtitle
    val effectiveCustomChart = customChart ?: data.customChart
    val cardBorderColor = if (isDark) ElectricBlue.copy(alpha = 0.42f) else colorScheme.primary.copy(alpha = 0.24f)

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("standard_calculator_result_card"),
        cornerRadius = 20.dp,
        border = androidx.compose.foundation.BorderStroke(1.2.dp, cardBorderColor),
        backgroundColor = if (isDark) DeepNavy else Color.White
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
                        .clip(RoundedCornerShape(999.dp))
                        .background(colorScheme.primaryContainer)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = data.badgeIcon,
                        contentDescription = null,
                        tint = colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = data.badgeTitle,
                        color = colorScheme.onPrimaryContainer,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.7.sp
                    )
                }

                if (data.highlightBadgeText != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isDark) LimeAccentBrand.copy(alpha = 0.16f) else colorScheme.secondaryContainer)
                            .border(
                                1.dp,
                                if (isDark) LimeAccentBrand.copy(alpha = 0.35f) else colorScheme.secondary.copy(alpha = 0.25f),
                                RoundedCornerShape(10.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = data.highlightBadgeText,
                            color = TextLimeHighlight,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // B. Primary Calculated Result
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = data.primaryResultLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant
                )
                Text(
                    text = data.primaryResultValue,
                    style = FinancialFigureStyle.copy(fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.5).sp),
                    color = colorScheme.onSurface
                )
                if (data.primaryResultSubValue != null) {
                    Text(
                        text = data.primaryResultSubValue,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextLimeHighlight
                    )
                }
            }

            HorizontalDivider(color = colorScheme.outlineVariant, thickness = 1.dp)

            // C. Interactive Chart & Itemized Breakdown
            if (effectiveSlices.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DonutChart(
                        slices = effectiveSlices,
                        modifier = Modifier.size(108.dp),
                        strokeWidth = 15.dp,
                        centerTitle = effectiveCenterTitle,
                        centerSubtitle = effectiveCenterSubtitle
                    )

                    Spacer(modifier = Modifier.width(16.dp))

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
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = item.value,
                                    style = FinancialFigureStyle.copy(
                                        fontSize = if (item.isPrimaryHighlight) 16.sp else 14.sp,
                                        fontWeight = if (item.isPrimaryHighlight) FontWeight.ExtraBold else FontWeight.Bold
                                    ),
                                    color = item.valueColor ?: if (item.isPrimaryHighlight) TextLimeHighlight else colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            } else {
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(item.color)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = item.value,
                                style = FinancialFigureStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                color = item.valueColor ?: if (item.isPrimaryHighlight) TextLimeHighlight else colorScheme.onSurface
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
                            color = colorScheme.surfaceVariant,
                            border = androidx.compose.foundation.BorderStroke(1.dp, colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (chip.icon != null) {
                                    Icon(
                                        imageVector = chip.icon,
                                        contentDescription = null,
                                        tint = chip.accentColor ?: colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = chip.label,
                                        color = colorScheme.onSurfaceVariant,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = chip.value,
                                        style = FinancialFigureStyle.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Bold),
                                        color = chip.accentColor ?: colorScheme.onSurface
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

            // F. Standardized Action Buttons (Download PDF, Share on WhatsApp, Milestone Card, Reminder, Ask AI)
            FinancialResultActionsRow(
                calculatorTitle = data.calculatorTitle,
                category = effectiveCategory,
                goalStatement = data.goalStatement,
                metrics = data.breakdownItems.map { it.label to it.value },
                planSummaryText = data.planSummaryText,
                primaryResultText = data.primaryResultValue,
                additionalNotes = data.additionalNotes,
                progressionHeaders = data.progressionHeaders,
                progressionRows = data.progressionRows,
                showAskAiAction = data.showAskAiAction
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
