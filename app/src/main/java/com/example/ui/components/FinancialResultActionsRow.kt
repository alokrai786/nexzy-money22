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
    progressionRows: List<List<String>> = emptyList()
) {
    val context = LocalContext.current
    var showDownloadPdfDialog by remember { mutableStateOf(false) }
    var showShareCardDialog by remember { mutableStateOf(false) }
    var showGeminiAnalysisDialog by remember { mutableStateOf(false) }
    var showAddReminderDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Row 1: Primary PDF Download + WhatsApp Share + Milestone Card
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1. Download PDF Report Button (Feature A)
            Button(
                onClick = { showDownloadPdfDialog = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0x1F10B981),
                    contentColor = EmeraldPrimary
                ),
                border = BorderStroke(1.dp, GlassBorderEmerald),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1.1f)
                    .testTag("download_pdf_report_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.PictureAsPdf,
                    contentDescription = "PDF Report",
                    modifier = Modifier.size(16.dp),
                    tint = LimeAccent
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Download PDF",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }

            // 2. Share on WhatsApp Button (Feature B)
            Button(
                onClick = {
                    val primary = primaryResultText ?: metrics.firstOrNull()?.second ?: "Calculated successfully"
                    WhatsAppShareHelper.shareCalculationToWhatsApp(
                        context = context,
                        calculatorTitle = calculatorTitle,
                        primaryResultText = primary,
                        supportingMetrics = metrics.filterNot { it.second == primary }
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0x2225D366), // WhatsApp Green Accent
                    contentColor = Color(0xFF25D366)
                ),
                border = BorderStroke(1.dp, Color(0x6625D366)),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1.1f)
                    .testTag("share_whatsapp_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = "WhatsApp Share",
                    modifier = Modifier.size(16.dp),
                    tint = Color(0xFF25D366)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Share on WhatsApp",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }

            // 3. Milestone Card Button (Feature C)
            Button(
                onClick = { showShareCardDialog = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0x26EC4899),
                    contentColor = Color(0xFFEC4899)
                ),
                border = BorderStroke(1.dp, Color(0x66EC4899)),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(0.9f)
                    .testTag("milestone_card_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Image,
                    contentDescription = "Milestone Card",
                    modifier = Modifier.size(16.dp),
                    tint = Color(0xFFEC4899)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Card",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }

            // 4. Add as Reminder Button (Feature D)
            Button(
                onClick = { showAddReminderDialog = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0x2210B981),
                    contentColor = EmeraldPrimary
                ),
                border = BorderStroke(1.dp, GlassBorderEmerald),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1.0f)
                    .testTag("add_as_reminder_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.AddAlert,
                    contentDescription = "Add as Reminder",
                    modifier = Modifier.size(15.dp),
                    tint = LimeAccent
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Reminder",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
        }

        // Row 2: Optional Gemini Strategy Analysis CTA (Feature E)
        OutlinedButton(
            onClick = { showGeminiAnalysisDialog = true },
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Color(0x1F38BDF8),
                contentColor = Color(0xFF38BDF8)
            ),
            border = BorderStroke(1.dp, Color(0x6638BDF8)),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ask_gemini_analysis_btn")
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = Color(0xFF38BDF8),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Ask Gemini to analyze my investment strategy",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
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
