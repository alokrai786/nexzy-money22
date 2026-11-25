package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.utils.PdfReportData
import com.example.utils.PdfReportGenerator
import com.example.utils.PdfReportItem
import com.example.utils.ShareCardData
import com.example.utils.WhatsAppShareHelper

import com.example.data.local.entity.ReminderType

/**
 * Standardized, prominent action row for calculator result screens integrating:
 * - Feature A: Download PDF Report
 * - Feature B: Share on WhatsApp
 * - Feature C: Financial Milestone Share Card (with pink WhatsApp Status CTA)
 * - Feature D: Add as Reminder (prefills title, type, and amount)
 * - Feature E: Optional "Ask Gemini to analyze my investment strategy"
 */
@Composable
fun FinancialResultActionsRow(
    calculatorTitle: String,
    category: String,
    goalStatement: String,
    metrics: List<Pair<String, String>>,
    planSummaryText: String,
    modifier: Modifier = Modifier,
    primaryResultText: String? = null,
    additionalNotes: List<String> = emptyList(),
    progressionHeaders: List<String> = emptyList(),
    progressionRows: List<List<String>> = emptyList(),
    showAskAiAction: Boolean = true
) {
    val context = LocalContext.current
    var showDownloadPdfDialog by remember { mutableStateOf(false) }
    var showShareCardDialog by remember { mutableStateOf(false) }
    var showGeminiAnalysisDialog by remember { mutableStateOf(false) }
    var showAddReminderDialog by remember { mutableStateOf(false) }

    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Row 1: Primary PDF Download + WhatsApp Share (clean 2-column grid for 360dp+ readability)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { showDownloadPdfDialog = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricBlueButton,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("download_pdf_report_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.PictureAsPdf,
                    contentDescription = "PDF Report",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Download PDF",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }

            OutlinedButton(
                onClick = {
                    val primary = primaryResultText ?: metrics.firstOrNull()?.second ?: "Calculated successfully"
                    WhatsAppShareHelper.shareCalculationToWhatsApp(
                        context = context,
                        calculatorTitle = calculatorTitle,
                        primaryResultText = primary,
                        supportingMetrics = metrics.filterNot { it.second == primary }
                    )
                },
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = colorScheme.secondary.copy(alpha = if (isDark) 0.14f else 0.08f),
                    contentColor = TextGreen
                ),
                border = BorderStroke(1.dp, TextGreen.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("share_whatsapp_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = "WhatsApp Share",
                    modifier = Modifier.size(16.dp),
                    tint = TextGreen
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "WhatsApp",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface,
                    maxLines = 1
                )
            }
        }

        // Row 2: Email Share + Share Card
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    val primary = primaryResultText ?: metrics.firstOrNull()?.second ?: "Calculated successfully"
                    WhatsAppShareHelper.shareCalculationToEmail(
                        context = context,
                        calculatorTitle = calculatorTitle,
                        primaryResultText = primary,
                        supportingMetrics = metrics.filterNot { it.second == primary }
                    )
                },
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    contentColor = colorScheme.onSurface
                ),
                border = BorderStroke(1.dp, colorScheme.outlineVariant),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("share_email_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Email,
                    contentDescription = "Email Share",
                    modifier = Modifier.size(16.dp),
                    tint = colorScheme.primary
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Share Email",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }

            OutlinedButton(
                onClick = { showShareCardDialog = true },
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    contentColor = colorScheme.onSurface
                ),
                border = BorderStroke(1.dp, colorScheme.outlineVariant),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("milestone_card_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Image,
                    contentDescription = "Milestone Card",
                    modifier = Modifier.size(16.dp),
                    tint = colorScheme.primary
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Share Card",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }

        // Row 3: Add Reminder + Optional Gemini Strategy Analysis CTA
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { showAddReminderDialog = true },
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    contentColor = colorScheme.onSurface
                ),
                border = BorderStroke(1.dp, colorScheme.outlineVariant),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("add_as_reminder_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.AddAlert,
                    contentDescription = "Add as Reminder",
                    modifier = Modifier.size(16.dp),
                    tint = TextLimeHighlight
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Add Reminder",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }

            if (showAskAiAction) {
                FilledTonalButton(
                    onClick = { showGeminiAnalysisDialog = true },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("ask_gemini_analysis_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Ask AI",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }

    // PDF Download Dialog
    if (showDownloadPdfDialog) {
        DownloadReportDialog(
            calculatorTitle = calculatorTitle,
            category = category,
            onDismiss = { showDownloadPdfDialog = false },
            buildReportData = { email, mobile ->
                PdfReportData(
                    calculatorTitle = calculatorTitle,
                    category = category,
                    userEmail = email,
                    userMobile = mobile,
                    summaryMetrics = metrics.map { (label, value) ->
                        PdfReportItem(
                            label = label,
                            value = value,
                            isHighlight = (label.contains("Maturity", ignoreCase = true) ||
                                           label.contains("Corpus", ignoreCase = true) ||
                                           label.contains("EMI", ignoreCase = true) ||
                                           label.contains("FIRE", ignoreCase = true) ||
                                           label.contains("Tax Saved", ignoreCase = true) ||
                                           label.contains("Total", ignoreCase = true) ||
                                           value == primaryResultText)
                        )
                    },
                    additionalNotes = if (additionalNotes.isNotEmpty()) additionalNotes else listOf(
                        "Summary prepared on-device using NexzyMoney quantitative financial engine.",
                        "All projections reflect compounding formulas and standard tax slabs."
                    ),
                    tableHeaders = progressionHeaders,
                    tableRows = progressionRows
                )
            }
        )
    }

    // Milestone Share Card Dialog
    if (showShareCardDialog) {
        val cardData = ShareCardData(
            title = "MY FINANCIAL MILESTONE",
            goalStatement = goalStatement,
            metrics = metrics,
            isAiGenerated = false
        )
        ShareCardPreviewDialog(
            cardData = cardData,
            onDismiss = { showShareCardDialog = false }
        )
    }

    // Gemini Wealth Analysis Dialog
    if (showGeminiAnalysisDialog) {
        AskGeminiAnalysisDialog(
            calculatorTitle = calculatorTitle,
            planSummaryText = planSummaryText,
            metrics = metrics,
            onDismiss = { showGeminiAnalysisDialog = false }
        )
    }

    // Add Reminder Dialog
    if (showAddReminderDialog) {
        val cleanAmt = primaryResultText?.filter { it.isDigit() }?.toDoubleOrNull() ?: 10000.0
        val reminderType = when {
            calculatorTitle.contains("EMI", ignoreCase = true) || calculatorTitle.contains("Loan", ignoreCase = true) -> ReminderType.EMI
            calculatorTitle.contains("SIP", ignoreCase = true) -> ReminderType.SIP
            calculatorTitle.contains("Fixed Deposit", ignoreCase = true) || calculatorTitle.contains("FD", ignoreCase = true) -> ReminderType.FD_MATURITY
            calculatorTitle.contains("PPF", ignoreCase = true) -> ReminderType.PPF
            calculatorTitle.contains("Insurance", ignoreCase = true) -> ReminderType.INSURANCE
            calculatorTitle.contains("Tax", ignoreCase = true) -> ReminderType.TAX
            else -> ReminderType.CUSTOM
        }

        AddReminderFromCalculatorDialog(
            calculatorTitle = calculatorTitle,
            defaultAmount = cleanAmt,
            defaultType = reminderType,
            onDismiss = { showAddReminderDialog = false }
        )
    }
}
