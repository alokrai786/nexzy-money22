package com.example.ui.components

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.example.ui.theme.*
import com.example.utils.ShareCardData
import com.example.utils.ShareCardGenerator
import com.example.utils.WhatsAppShareHelper

/**
 * Preview and sharing dialog for Financial Milestone and AI Wealth Analysis share cards (Feature C).
 * Features a prominent pink "Share on WhatsApp Status" CTA, preview, and save image options.
 */
@Composable
fun ShareCardPreviewDialog(
    cardData: ShareCardData,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bitmap: Bitmap = remember(cardData) {
        ShareCardGenerator.generateCardBitmap(cardData)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            securePolicy = SecureFlagPolicy.SecureOn
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.88f)
                .padding(vertical = 16.dp)
                .testTag("share_card_preview_dialog"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
            border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderEmerald)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top header bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (cardData.isAiGenerated) "AI Wealth Analysis Card" else "Milestone Share Card",
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Formatted for WhatsApp Status & Stories",
                            color = SageGreen,
                            fontSize = 11.sp
                        )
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

                // Scrollable card preview
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, GlassBorderEmerald, RoundedCornerShape(16.dp))
                        .background(Color(0xFF080C11)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Milestone Share Card Preview",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }

                // Action CTA Buttons
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. Prominent Pink CTA: "Share on WhatsApp Status"
                    Button(
                        onClick = {
                            val fileResult = ShareCardGenerator.saveCardToFile(context, bitmap, cardData.title)
                            fileResult.onSuccess { file ->
                                val caption = if (cardData.isAiGenerated) {
                                    "Check out my AI Wealth Plan calculated on NexzyMoney!\nCalculated using NexzyMoney. Download now to plan your finances."
                                } else {
                                    "My Financial Milestone: \"${cardData.goalStatement}\"\nCalculated using NexzyMoney. Download now to plan your finances."
                                }
                                WhatsAppShareHelper.shareImage(context, file, caption, targetWhatsApp = true)
                            }.onFailure { err ->
                                Toast.makeText(context, "Could not save card: ${err.message}", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFEC4899), // Pink CTA specified in prompt
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("share_whatsapp_status_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Share on WhatsApp Status",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // 2. Secondary row: Save Image & Share via Sharesheet
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val fileResult = ShareCardGenerator.saveCardToFile(context, bitmap, cardData.title)
                                fileResult.onSuccess { file ->
                                    Toast.makeText(context, "Card saved: ${file.name}", Toast.LENGTH_LONG).show()
                                }.onFailure { err ->
                                    Toast.makeText(context, "Failed to save: ${err.message}", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_card_image_btn"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = LimeAccent),
                            border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderEmerald)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save Image", fontSize = 12.sp)
                        }

                        Button(
                            onClick = {
                                val fileResult = ShareCardGenerator.saveCardToFile(context, bitmap, cardData.title)
                                fileResult.onSuccess { file ->
                                    val caption = "Calculated using NexzyMoney. Download now to plan your finances."
                                    WhatsAppShareHelper.shareImage(context, file, caption, targetWhatsApp = false)
                                }.onFailure { err ->
                                    Toast.makeText(context, "Error: ${err.message}", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("share_other_apps_btn"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0x1F10B981),
                                contentColor = EmeraldPrimary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share...", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}
