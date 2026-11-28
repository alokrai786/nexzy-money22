package com.example.ui.components

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.example.data.local.AppDatabase
import com.example.data.repository.AIFeedbackRepository
import com.example.service.ChatMessage
import com.example.service.ChatSender
import com.example.service.GeminiChatService
import com.example.ui.theme.*
import com.example.utils.*
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Dialog providing Optional Gemini Financial Strategy Analysis (Feature E),
 * Token Quota enforcement & Zero-token unlock (Feature F), Mandatory AI Disclaimer (Feature G),
 * Indian Voice Assistant playback (Feature H), and Like/Dislike Feedback (Features I & J).
 */
@Composable
fun AskGeminiAnalysisDialog(
    calculatorTitle: String,
    planSummaryText: String,
    metrics: List<Pair<String, String>>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val coroutineScope = rememberCoroutineScope()
    val db = remember { AppDatabase.getInstance(context) }
    val feedbackRepository = remember { AIFeedbackRepository(db.aiFeedbackDao()) }
    val voiceManager = remember { IndianVoiceAssistantManager(context) }

    DisposableEffect(Unit) {
        onDispose {
            voiceManager.shutdown()
        }
    }

    var remainingTokens by remember { mutableStateOf(AITokenManager.getRemainingTokens(context)) }
    var quotaStatusText by remember { mutableStateOf(AITokenManager.getQuotaStatusText(context)) }

    // Flow steps: 0 = Privacy Disclosure & Token Check, 1 = Loading, 2 = Result Analysis
    var currentStep by remember { mutableStateOf(0) }
    var analysisResult by remember { mutableStateOf<String?>(null) }
    var analysisError by remember { mutableStateOf<String?>(null) }
    val responseId = remember { UUID.randomUUID().toString() }

    // Feedback dialog state
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var pendingRating by remember { mutableStateOf("LIKE") }
    var feedbackSubmitted by remember { mutableStateOf(false) }

    // Share Card & PDF export state
    var showShareCardDialog by remember { mutableStateOf(false) }
    var isGeneratingPdf by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            securePolicy = SecureFlagPolicy.SecureOn
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.92f)
                .padding(vertical = 12.dp)
                .testTag("gemini_analysis_dialog"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
            border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderEmerald)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(Color(0x3310B981), RoundedCornerShape(10.dp))
                                .border(1.dp, GlassBorderEmerald, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "Gemini AI",
                                tint = LimeAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Gemini Wealth Analysis",
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = quotaStatusText,
                                color = SageGreen,
                                fontSize = 11.sp
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = TextSecondary
                        )
                    }
                }

                HorizontalDivider(color = DividerColor, thickness = 1.dp)

                // Body content based on step
                when (currentStep) {
                    0 -> {
                        // Step 0: Privacy Disclosure and Confirmation
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0x1F10B981)),
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderEmerald)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "🔒 Privacy & Data Disclosure",
                                        color = LimeAccent,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "NexzyMoney will analyze your strategy using Gemini AI. Only the following numerical calculation inputs and results will be sent:\n" +
                                                "• Calculator: $calculatorTitle\n" +
                                                metrics.joinToString(separator = "\n") { "• ${it.first}: ${it.second}" } +
                                                "\n\nNo personal identity, bank login credentials, account numbers, or unrelated files are ever transmitted.",
                                        color = TextSecondary,
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp
                                    )
                                }
                            }

                            // Zero-token experience (Feature F)
                            if (remainingTokens <= 0) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = Color(0x22F59E0B)),
                                    shape = RoundedCornerShape(14.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x66F59E0B))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "Daily AI Token Limit Reached",
                                            color = if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Want another AI analysis? Share this app with 1 friend on WhatsApp to unlock 3 more daily tokens instantly!",
                                            color = TextPrimary,
                                            fontSize = 13.sp,
                                            lineHeight = 17.sp
                                        )

                                        Button(
                                            onClick = {
                                                val shareText = "Plan your SIPs, loans, and wealth with NexzyMoney! Download now: https://nexzy.online"
                                                WhatsAppShareHelper.shareText(context, shareText, targetWhatsApp = true)
                                                val unlocked = AITokenManager.unlockShareBonus(context)
                                                if (unlocked) {
                                                    remainingTokens = AITokenManager.getRemainingTokens(context)
                                                    quotaStatusText = AITokenManager.getQuotaStatusText(context)
                                                    Toast.makeText(context, "🎉 Unlocked 3 bonus AI tokens!", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFF10B981),
                                                contentColor = DarkSurface
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth().testTag("unlock_tokens_whatsapp_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Share,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                "Share on WhatsApp & Unlock 3 Tokens",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.weight(1f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, ChipUnselectedBorder)
                                ) {
                                    Text("Cancel")
                                }

                                Button(
                                    onClick = {
                                        if (remainingTokens > 0) {
                                            AITokenManager.consumeToken(context)
                                            remainingTokens = AITokenManager.getRemainingTokens(context)
                                            quotaStatusText = AITokenManager.getQuotaStatusText(context)
                                            currentStep = 1

                                            coroutineScope.launch {
                                                analysisError = null
                                                analysisResult = null
                                                val prompt = "Please analyze my financial plan for $calculatorTitle. " +
                                                        "Plan details:\n$planSummaryText\n\n" +
                                                        "Provide: 1. Strategic wealth evaluation. 2. Critical risks & inflation assumptions. " +
                                                        "3. Practical alternatives to optimize returns or reduce interest."
                                                val res = GeminiChatService.sendMessage(
                                                    history = emptyList(),
                                                    userMessage = prompt,
                                                    modelName = GeminiChatService.DEFAULT_MODEL_ID
                                                )
                                                res.fold(
                                                    onSuccess = { reply ->
                                                        analysisResult = reply
                                                        analysisError = null
                                                    },
                                                    onFailure = { error ->
                                                        analysisResult = null
                                                        analysisError = error.message
                                                            ?: "Unable to complete AI analysis at this moment. Please check your connectivity and try again."
                                                    }
                                                )
                                                currentStep = 2
                                            }
                                        } else {
                                            Toast.makeText(context, "No AI tokens remaining today. Share to unlock 3 more!", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    enabled = remainingTokens > 0,
                                    modifier = Modifier.weight(1f).testTag("proceed_analyze_btn"),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldPrimary,
                                        contentColor = DarkSurface
                                    )
                                ) {
                                    Text("Analyze Now", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    1 -> {
                        // Step 1: Loading
                        Box(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                CircularProgressIndicator(color = LimeAccent)
                                Text(
                                    text = "Analyzing your $calculatorTitle strategy...",
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Reviewing compounding, taxes, and risks",
                                    color = TextMuted,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    2 -> {
                        // Step 2: Result Analysis or Honest Error View
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (analysisError != null) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = Color(0x22EF4444)),
                                    shape = RoundedCornerShape(14.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, RoseExpense.copy(alpha = 0.5f)),
                                    modifier = Modifier.testTag("ai_analysis_error_card")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ErrorOutline,
                                                contentDescription = "AI Error",
                                                tint = RoseExpense,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = "AI Service Unavailable",
                                                color = RoseExpense,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            text = analysisError.orEmpty(),
                                            color = TextPrimary,
                                            fontSize = 13.sp,
                                            lineHeight = 18.sp
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                analysisError = null
                                                currentStep = 0
                                            },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, DividerColor),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text("Back", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            } else {
                            // Indian Voice Assistant Player Bar (Feature H)
                            analysisResult?.let { text ->
                                VoiceAssistantPlayerBar(
                                    voiceManager = voiceManager,
                                    textToSpeak = text
                                )
                            }

                            // AI Analysis Body Text
                            Card(
                                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                                shape = RoundedCornerShape(14.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderEmerald)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Wealth Strategy Insights",
                                        color = LimeAccent,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = analysisResult ?: "",
                                        color = TextPrimary,
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp
                                    )
                                }
                            }

                            // Mandatory AI Legal Disclaimer (Feature G)
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0x22F59E0B)),
                                shape = RoundedCornerShape(10.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x4DF59E0B))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = "AI Disclaimer",
                                        tint = Color(0xFFFBBF24),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "AI Disclaimer: This content is generated by Artificial Intelligence (AI) for informational and educational purposes only. Actual results may differ from estimates and projections. This is not financial, investment, tax, or legal advice. Please consult a qualified financial adviser before making financial decisions.",
                                        color = TextSecondary,
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp
                                    )
                                }
                            }

                            // Like / Dislike Feedback Buttons (Feature I & J)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(ChipUnselectedBg, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (feedbackSubmitted) "Feedback submitted ✓" else "Was this response helpful?",
                                    color = if (feedbackSubmitted) LimeAccent else TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    IconButton(
                                        onClick = {
                                            pendingRating = "LIKE"
                                            showFeedbackDialog = true
                                        },
                                        modifier = Modifier.size(48.dp).testTag("ai_like_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ThumbUp,
                                            contentDescription = "Like response",
                                            tint = TextLimeHighlight,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            pendingRating = "DISLIKE"
                                            showFeedbackDialog = true
                                        },
                                        modifier = Modifier.size(48.dp).testTag("ai_dislike_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ThumbDown,
                                            contentDescription = "Dislike response",
                                            tint = SemanticError,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            // Export buttons: Share Card & PDF Report
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { showShareCardDialog = true },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ElectricBlueButton,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("ai_create_share_card_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Milestone Card", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }

                                OutlinedButton(
                                    onClick = {
                                        if (isGeneratingPdf) return@OutlinedButton
                                        isGeneratingPdf = true
                                        val signedInEmail = runCatching {
                                            FirebaseAuth.getInstance().currentUser?.email.orEmpty()
                                        }.getOrDefault("")
                                        val reportData = PdfReportData(
                                            calculatorTitle = "$calculatorTitle AI Strategy",
                                            category = "AI Wealth Analysis",
                                            userEmail = signedInEmail,
                                            userMobile = "",
                                            summaryMetrics = metrics.map {
                                                PdfReportItem(it.first, it.second)
                                            },
                                            additionalNotes = listOf(
                                                "AI WEALTH ANALYSIS:",
                                                analysisResult?.take(400) ?: "",
                                                "MANDATORY AI DISCLAIMER: Generated for informational purposes only. Not financial advice."
                                            )
                                        )
                                        coroutineScope.launch {
                                            try {
                                                val result = PdfReportGenerator.generateAndShareReportAsync(context, reportData)
                                                result.onFailure { err ->
                                                    Toast.makeText(
                                                        context,
                                                        "Failed to create PDF: ${err.localizedMessage ?: "Please try again"}",
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                }
                                            } catch (e: CancellationException) {
                                                throw e
                                            } finally {
                                                isGeneratingPdf = false
                                            }
                                        }
                                    },
                                    enabled = !isGeneratingPdf,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("ai_download_pdf_btn")
                                ) {
                                    if (isGeneratingPdf) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Generating...", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.PictureAsPdf,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Download PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            }
                        }
                    }
                }
            }
        }
    }

    // Feedback Dialog popup
    if (showFeedbackDialog) {
        AIFeedbackDialog(
            initialRating = pendingRating,
            onDismiss = { showFeedbackDialog = false },
            onSubmit = { rating, reasons, comment ->
                coroutineScope.launch {
                    feedbackRepository.submitFeedback(
                        aiResponseId = responseId,
                        rating = rating,
                        selectedReasons = reasons,
                        comment = comment,
                        category = calculatorTitle
                    )
                    feedbackSubmitted = true
                    showFeedbackDialog = false
                    Toast.makeText(context, "Thank you! Your feedback helps improve NexzyMoney.", Toast.LENGTH_LONG).show()
                }
            }
        )
    }

    // Share Card Dialog popup
    if (showShareCardDialog) {
        val shareData = ShareCardData(
            title = "My AI Wealth Analysis",
            goalStatement = "Plan generated by NexzyMoney.",
            metrics = metrics,
            isAiGenerated = true,
            summaryNote = analysisResult?.take(90)
        )
        ShareCardPreviewDialog(
            cardData = shareData,
            onDismiss = { showShareCardDialog = false }
        )
    }
}
