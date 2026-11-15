package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.*

val LIKE_REASONS = listOf(
    "Accurate and useful",
    "Clear and easy to understand",
    "Helpful financial insights",
    "Practical recommendations",
    "Good explanation with examples",
    "Relevant to my question",
    "Other"
)

val DISLIKE_REASONS = listOf(
    "Factually incorrect",
    "Calculation or numerical error",
    "Misleading or overconfident",
    "Outdated financial information",
    "Did not answer my question",
    "Too generic or irrelevant",
    "Difficult to understand",
    "Missing risks or important assumptions",
    "Poor language quality",
    "Voice sounded robotic or unnatural",
    "Other"
)

/**
 * Feedback Dialog for AI responses meeting Feature I & J specifications.
 */
@Composable
fun AIFeedbackDialog(
    initialRating: String, // "LIKE" or "DISLIKE"
    onDismiss: () -> Unit,
    onSubmit: (rating: String, selectedReasons: List<String>, comment: String?) -> Unit
) {
    var rating by remember { mutableStateOf(initialRating) }
    val selectedReasons = remember { mutableStateListOf<String>() }
    var comment by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }

    val reasonsList = if (rating == "LIKE") LIKE_REASONS else DISLIKE_REASONS

    Dialog(onDismissRequest = { if (!isSubmitting) onDismiss() }) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("ai_feedback_dialog"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
            border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderEmerald)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header: Rating selector toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Response Feedback",
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(
                            onClick = {
                                rating = "LIKE"
                                selectedReasons.clear()
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .background(
                                    if (rating == "LIKE") EmeraldPrimary.copy(alpha = 0.25f) else Color.Transparent,
                                    RoundedCornerShape(8.dp)
                                )
                                .border(
                                    1.dp,
                                    if (rating == "LIKE") EmeraldPrimary else ChipUnselectedBorder,
                                    RoundedCornerShape(8.dp)
                                )
                                .testTag("feedback_dialog_like_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ThumbUp,
                                contentDescription = "Like",
                                tint = if (rating == "LIKE") LimeAccent else TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                rating = "DISLIKE"
                                selectedReasons.clear()
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .background(
                                    if (rating == "DISLIKE") Color(0x33EF4444) else Color.Transparent,
                                    RoundedCornerShape(8.dp)
                                )
                                .border(
                                    1.dp,
                                    if (rating == "DISLIKE") Color(0xFFEF4444) else ChipUnselectedBorder,
                                    RoundedCornerShape(8.dp)
                                )
                                .testTag("feedback_dialog_dislike_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ThumbDown,
                                contentDescription = "Dislike",
                                tint = if (rating == "DISLIKE") Color(0xFFF87171) else TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Question Header based on Rating
                Text(
                    text = if (rating == "LIKE") {
                        "What did you like about this AI response?"
                    } else {
                        "What was wrong or missing in this AI response?"
                    },
                    color = SageGreen,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )

                // Multi-select reasons
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    reasonsList.forEach { reason ->
                        val isSelected = selectedReasons.contains(reason)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isSelected) Color(0x2210B981) else ChipUnselectedBg,
                                    RoundedCornerShape(10.dp)
                                )
                                .border(
                                    1.dp,
                                    if (isSelected) EmeraldPrimary else ChipUnselectedBorder,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    if (isSelected) {
                                        selectedReasons.remove(reason)
                                    } else {
                                        selectedReasons.add(reason)
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .background(
                                        if (isSelected) EmeraldPrimary else Color.Transparent,
                                        RoundedCornerShape(4.dp)
                                    )
                                    .border(
                                        1.dp,
                                        if (isSelected) EmeraldPrimary else ChipUnselectedBorder,
                                        RoundedCornerShape(4.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = DarkSurface,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Text(
                                text = reason,
                                color = TextPrimary,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                // Optional comment field
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Tell us more (optional)",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        placeholder = {
                            Text(
                                "Help us understand how we can improve this response…",
                                color = TextMuted,
                                fontSize = 12.sp
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 80.dp)
                            .testTag("feedback_comment_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldPrimary,
                            unfocusedBorderColor = GlassBorderEmerald,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedContainerColor = DarkSurface,
                            unfocusedContainerColor = DarkSurface
                        ),
                        shape = RoundedCornerShape(10.dp),
                        maxLines = 4
                    )
                }

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("feedback_cancel_btn"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                        border = androidx.compose.foundation.BorderStroke(1.dp, ChipUnselectedBorder)
                    ) {
                        Text("Cancel", fontSize = 13.sp)
                    }

                    Button(
                        onClick = {
                            isSubmitting = true
                            onSubmit(rating, selectedReasons.toList(), comment.ifBlank { null })
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("feedback_submit_btn"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = DarkSurface
                        )
                    ) {
                        Text("Submit Feedback", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
