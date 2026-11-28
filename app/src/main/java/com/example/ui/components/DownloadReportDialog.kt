package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.example.ui.theme.*
import com.example.utils.PdfReportData
import com.example.utils.PdfReportGenerator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DownloadReportDialog(
    calculatorTitle: String,
    category: String,
    onDismiss: () -> Unit,
    buildReportData: (userEmail: String, userMobile: String) -> PdfReportData
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var email by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var emailError by remember { mutableStateOf<String?>(null) }
    var mobileError by remember { mutableStateOf<String?>(null) }
    var isGenerating by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = { if (!isGenerating) onDismiss() },
        properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("download_report_dialog"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
            border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderEmerald)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header with PDF Icon
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(10.dp))
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = "PDF Report",
                            tint = TextLimeHighlight,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column {
                        Text(
                            text = "Download PDF Report",
                            color = TextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = calculatorTitle,
                            color = TextGreen,
                            fontSize = 12.sp
                        )
                    }
                }

                Text(
                    text = "Please enter your email and mobile number to receive your dark-themed financial executive summary PDF.",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )

                // Email Input Field
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedTextField(
                        value = email,
                        onValueChange = {
                            email = it
                            if (emailError != null) emailError = null
                        },
                        label = { Text("Email Address") },
                        placeholder = { Text("e.g. alex@example.com", color = TextMuted) },
                        leadingIcon = {
                            Icon(Icons.Default.Email, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = DividerColor,
                            focusedLabelColor = MaterialTheme.colorScheme.primary,
                            unfocusedLabelColor = TextSecondary,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            errorBorderColor = SemanticError
                        ),
                        isError = emailError != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("report_email_input")
                    )
                    if (emailError != null) {
                        Text(text = emailError ?: "", color = SemanticError, fontSize = 11.sp)
                    }
                }

                // Mobile Number Input Field
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedTextField(
                        value = mobile,
                        onValueChange = {
                            if (it.length <= 15) {
                                mobile = it
                                if (mobileError != null) mobileError = null
                            }
                        },
                        label = { Text("Mobile Number") },
                        placeholder = { Text("e.g. +91 9876543210", color = TextMuted) },
                        leadingIcon = {
                            Icon(Icons.Default.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = DividerColor,
                            focusedLabelColor = MaterialTheme.colorScheme.primary,
                            unfocusedLabelColor = TextSecondary,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            errorBorderColor = SemanticError
                        ),
                        isError = mobileError != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("report_mobile_input")
                    )
                    if (mobileError != null) {
                        Text(text = mobileError ?: "", color = Color(0xFFEF4444), fontSize = 11.sp)
                    }
                }

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isGenerating,
                        modifier = Modifier.testTag("report_cancel_button")
                    ) {
                        Text("Cancel", color = TextSecondary)
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = {
                            // Validation
                            var isValid = true
                            if (email.isBlank() || !email.contains("@") || !email.contains(".")) {
                                emailError = "Please enter a valid email address"
                                isValid = false
                            }
                            val digitsOnly = mobile.filter { it.isDigit() }
                            if (mobile.isBlank() || digitsOnly.length < 8) {
                                mobileError = "Please enter a valid mobile number (min 8 digits)"
                                isValid = false
                            }

                            if (isValid && !isGenerating) {
                                isGenerating = true
                                val reportData = buildReportData(email.trim(), mobile.trim())
                                coroutineScope.launch {
                                    try {
                                        val result = PdfReportGenerator.generateAndShareReportAsync(context, reportData)
                                        result.onSuccess {
                                            // Record to history on explicit PDF export action
                                            withContext(Dispatchers.IO) {
                                                try {
                                                    val historyRepo = com.example.data.repository.HistoryRepository.getInstance(context)
                                                    val summaryJson = org.json.JSONObject().apply {
                                                        reportData.summaryMetrics.forEach { metric ->
                                                            put(metric.label, metric.value)
                                                        }
                                                    }.toString()
                                                    historyRepo.recordCalculation(
                                                        calculatorId = calculatorTitle.lowercase().replace(" ", "_"),
                                                        mode = "PDF_EXPORT",
                                                        title = calculatorTitle,
                                                        inputsJson = summaryJson,
                                                        resultSummaryJson = summaryJson,
                                                        isSaved = false
                                                    )
                                                } catch (_: Exception) {
                                                    // Non-blocking
                                                }
                                            }
                                            Toast.makeText(context, "Dark Theme PDF Report generated successfully!", Toast.LENGTH_SHORT).show()
                                            onDismiss()
                                        }.onFailure { err ->
                                            Toast.makeText(context, "Failed to create PDF: ${err.localizedMessage}", Toast.LENGTH_LONG).show()
                                        }
                                    } catch (e: CancellationException) {
                                        throw e
                                    } finally {
                                        isGenerating = false
                                    }
                                }
                            }
                        },
                        enabled = !isGenerating,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricBlueButton,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("report_confirm_download_button")
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Generating...")
                        } else {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Download PDF", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
