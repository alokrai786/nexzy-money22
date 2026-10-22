package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.utils.IndianVoiceAssistantManager
import com.example.utils.VoicePlaybackState

/**
 * Voice Assistant playback controller with natural Indian female presenter controls,
 * speed toggles, language switcher, and "Hear Disclaimer Aloud" button (Features H & G).
 */
@Composable
fun VoiceAssistantPlayerBar(
    voiceManager: IndianVoiceAssistantManager,
    textToSpeak: String,
    modifier: Modifier = Modifier
) {
    val playbackState by voiceManager.playbackState.collectAsState()
    val currentLang by voiceManager.currentLanguage.collectAsState()
    val speechRate by voiceManager.speechRate.collectAsState()

    var showControls by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("voice_assistant_player_bar"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0x2210B981)),
        border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderEmerald)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(Color(0x3310B981), CircleShape)
                            .border(1.dp, LimeAccent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (playbackState == VoicePlaybackState.PLAYING) Icons.Default.GraphicEq else Icons.Default.VolumeUp,
                            contentDescription = "Voice Assistant",
                            tint = LimeAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column {
                        Text(
                            text = "Indian Voice Presenter",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (playbackState == VoicePlaybackState.PLAYING) "Speaking analysis..." else "Tap to listen to summary",
                            color = SageGreen,
                            fontSize = 11.sp
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Play / Stop button
                    Button(
                        onClick = {
                            if (playbackState == VoicePlaybackState.PLAYING) {
                                voiceManager.stop()
                            } else {
                                voiceManager.speak(textToSpeak)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (playbackState == VoicePlaybackState.PLAYING) Color(0xFFEF4444) else EmeraldPrimary,
                            contentColor = DarkSurface
                        ),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("voice_play_stop_btn")
                    ) {
                        Icon(
                            imageVector = if (playbackState == VoicePlaybackState.PLAYING) Icons.Default.Stop else Icons.Default.PlayArrow,
                            contentDescription = if (playbackState == VoicePlaybackState.PLAYING) "Stop" else "Listen",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (playbackState == VoicePlaybackState.PLAYING) "Stop" else "Listen",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Toggle controls settings button
                    IconButton(
                        onClick = { showControls = !showControls },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = if (showControls) Icons.Default.ExpandLess else Icons.Default.Tune,
                            contentDescription = "Voice settings",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Expandable settings: Speed & Language & Disclaimer button
            AnimatedVisibility(visible = showControls) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = Color(0x1AFFFFFF), thickness = 1.dp)

                    // Language Selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Language", color = TextSecondary, fontSize = 12.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = currentLang == "en-IN",
                                onClick = { voiceManager.setLanguage("en-IN") },
                                label = { Text("English (India)", fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldPrimary,
                                    selectedLabelColor = DarkSurface
                                )
                            )
                            FilterChip(
                                selected = currentLang == "hi-IN",
                                onClick = { voiceManager.setLanguage("hi-IN") },
                                label = { Text("Hindi (हिंदी)", fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldPrimary,
                                    selectedLabelColor = DarkSurface
                                )
                            )
                        }
                    }

                    // Speed controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Speed: ${String.format("%.2f", speechRate)}x", color = TextSecondary, fontSize = 12.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0.85f, 1.0f, 1.25f).forEach { rate ->
                                val isSelected = kotlin.math.abs(speechRate - rate) < 0.05f
                                Button(
                                    onClick = { voiceManager.setSpeechRate(rate) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isSelected) EmeraldPrimary else Color(0x1FFFFFFF),
                                        contentColor = if (isSelected) DarkSurface else TextPrimary
                                    ),
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.height(28.dp)
                                ) {
                                    Text("${rate}x", fontSize = 11.sp)
                                }
                            }
                        }
                    }

                    // Hear Disclaimer Aloud button
                    OutlinedButton(
                        onClick = { voiceManager.speakDisclaimerAloud() },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = LimeAccent),
                        border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderEmerald),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hear_disclaimer_aloud_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Campaign,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = LimeAccent
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Hear Full AI Disclaimer Aloud",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
