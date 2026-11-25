package com.example.ui.components

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.fragment.app.FragmentActivity
import com.example.security.BiometricAuthManager
import com.example.security.BiometricAuthResult
import com.example.security.BiometricHardwareStatus
import com.example.ui.theme.*

/**
 * Settings dialog for managing Biometric Lock, Backup PIN, and Security policies.
 */
@Composable
fun SecuritySettingsDialog(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    onLockNowRequested: () -> Unit
) {
    if (!isOpen) return

    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val activity = context as? FragmentActivity

    var isLockEnabled by remember { mutableStateOf(BiometricAuthManager.isBiometricLockEnabled(context)) }
    var isAutoLockEnabled by remember { mutableStateOf(BiometricAuthManager.isAutoLockOnBackgroundEnabled(context)) }
    val hardwareStatus = remember { BiometricAuthManager.checkBiometricStatus(context) }

    var isUsingDefaultPin by remember { mutableStateOf(BiometricAuthManager.isUsingDefaultPin(context)) }
    var isChangingPin by remember { mutableStateOf(false) }
    var newPinInput by remember { mutableStateOf("") }
    var pinFeedback by remember { mutableStateOf<String?>(null) }
    var testFeedback by remember { mutableStateOf<String?>(null) }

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
                .widthIn(max = 520.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, GlassBorderEmerald, RoundedCornerShape(20.dp))
                .testTag("security_settings_dialog"),
            colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(0x2210B981)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "App Security & Privacy",
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Biometric Financial Protection",
                                color = TextMuted,
                                fontSize = 11.sp
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp).testTag("close_security_dialog_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Hardware Status Badge Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x1810B981))
                        .border(1.dp, Color(0x3310B981), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = if (hardwareStatus == BiometricHardwareStatus.READY) Icons.Default.Fingerprint else Icons.Default.Info,
                            contentDescription = null,
                            tint = if (hardwareStatus == BiometricHardwareStatus.READY) EmeraldPrimary else if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Device Sensor: ${hardwareStatus.title}",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = hardwareStatus.description,
                                color = TextSecondary,
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Toggle: Enable Biometric Lock
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(DarkBg.copy(alpha = 0.5f))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Biometric Lock",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Require fingerprint or face ID to open NexzyMoney and access financial tools.",
                            color = TextMuted,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }

                    Switch(
                        checked = isLockEnabled,
                        onCheckedChange = { checked ->
                            isLockEnabled = checked
                            BiometricAuthManager.setBiometricLockEnabled(context, checked)
                            Toast.makeText(
                                context,
                                if (checked) "Biometric Lock enabled" else "Biometric Lock disabled",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = DarkBg,
                            checkedTrackColor = EmeraldPrimary,
                            uncheckedTrackColor = if (isDark) Color(0xFF334155) else ChipUnselectedBorder,
                            uncheckedThumbColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("toggle_biometric_lock")
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Toggle: Auto-Lock on Background
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(DarkBg.copy(alpha = 0.5f))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Auto-Lock on Minimize",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Re-lock app immediately when switched to background or phone sleeps.",
                            color = TextMuted,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }

                    Switch(
                        checked = isAutoLockEnabled,
                        onCheckedChange = { checked ->
                            isAutoLockEnabled = checked
                            BiometricAuthManager.setAutoLockOnBackgroundEnabled(context, checked)
                        },
                        enabled = isLockEnabled,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = DarkBg,
                            checkedTrackColor = EmeraldPrimary,
                            uncheckedTrackColor = if (isDark) Color(0xFF334155) else ChipUnselectedBorder,
                            uncheckedThumbColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("toggle_autolock_background")
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Backup PIN Configuration Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(DarkBg.copy(alpha = 0.5f))
                        .padding(12.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Backup PIN Fallback",
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isUsingDefaultPin) {
                                        "Default PIN active — please set a custom 4–6 digit PIN"
                                    } else {
                                        "Custom PIN configured (salted hash)"
                                    },
                                    color = TextMuted,
                                    fontSize = 11.sp
                                )
                            }

                            TextButton(
                                onClick = { isChangingPin = !isChangingPin },
                                modifier = Modifier.testTag("change_pin_button")
                            ) {
                                Text(
                                    text = if (isChangingPin) "Cancel" else "Change PIN",
                                    color = SageGreen,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        AnimatedVisibility(visible = isChangingPin) {
                            Column(modifier = Modifier.padding(top = 10.dp)) {
                                OutlinedTextField(
                                    value = newPinInput,
                                    onValueChange = {
                                        if (it.length <= 6 && it.all { c -> c.isDigit() }) {
                                            newPinInput = it
                                        }
                                    },
                                    label = { Text("New 4-Digit PIN", fontSize = 12.sp) },
                                    visualTransformation = PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.NumberPassword,
                                        imeAction = ImeAction.Done
                                    ),
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = EmeraldPrimary,
                                        unfocusedBorderColor = GlassBorderEmerald,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("new_pin_input")
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Button(
                                    onClick = {
                                        if (BiometricAuthManager.setBackupPin(context, newPinInput)) {
                                            isUsingDefaultPin = false
                                            isChangingPin = false
                                            newPinInput = ""
                                            pinFeedback = "PIN updated securely!"
                                        } else {
                                            pinFeedback = "PIN must be between 4 and 6 digits."
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("save_new_pin_button")
                                ) {
                                    Text("Save New PIN", color = DarkBg, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        pinFeedback?.let { msg ->
                            Text(
                                text = msg,
                                color = LimeAccent,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Actions: Test Biometric Sensor & Lock App Now
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (activity != null) {
                                testFeedback = null
                                BiometricAuthManager.authenticate(
                                    activity = activity,
                                    title = "Test Biometric Sensor",
                                    subtitle = "NexzyMoney Diagnostic",
                                    description = "Touch fingerprint sensor or scan face to test authentication response.",
                                    negativeButtonText = "Cancel",
                                    onResult = { res ->
                                        testFeedback = when (res) {
                                            is BiometricAuthResult.Success -> "Sensor test SUCCESS! Biometric recognized."
                                            is BiometricAuthResult.Failed -> "Biometric not recognized. Clean sensor."
                                            is BiometricAuthResult.UserCancelled -> "Test cancelled."
                                            is BiometricAuthResult.NegativeButtonClicked -> "Test cancelled."
                                            is BiometricAuthResult.Error -> "Error: ${res.errorMessage}"
                                        }
                                    }
                                )
                            } else {
                                testFeedback = "Activity context not available."
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("test_biometric_button"),
                        shape = RoundedCornerShape(10.dp),
                        border = ButtonDefaults.outlinedButtonBorder.copy(
                            brush = androidx.compose.ui.graphics.SolidColor(GlassBorderEmerald)
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = null,
                            tint = SageGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Test Sensor", color = TextPrimary, fontSize = 12.sp)
                    }

                    Button(
                        onClick = {
                            onDismiss()
                            onLockNowRequested()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).testTag("lock_app_now_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = DarkBg,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Lock Now", color = DarkBg, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                testFeedback?.let { feedback ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = feedback,
                        color = if (feedback.contains("SUCCESS")) LimeAccent else if (isDark) Color(0xFFFDA4AF) else RoseExpense,
                        fontSize = 11.sp
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Privacy Note
                Text(
                    text = "NexzyMoney never transmits biometric credentials or financial numbers over the network. All encryption keys and biometric comparisons are verified natively by the Android Biometric subsystem.",
                    color = TextMuted,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
        }
    }
}
