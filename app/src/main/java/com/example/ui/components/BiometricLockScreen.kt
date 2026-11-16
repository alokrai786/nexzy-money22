package com.example.ui.components

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.example.R
import com.example.security.BiometricAuthManager
import com.example.security.BiometricAuthResult
import com.example.security.BiometricHardwareStatus
import com.example.security.PinVerificationResult
import com.example.ui.theme.*
import kotlinx.coroutines.delay

/**
 * Full-screen biometric authentication gate protecting NexzyMoney financial data.
 */
@Composable
fun BiometricLockScreen(
    onUnlockSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val activity = context as? FragmentActivity

    val hardwareStatus = remember { BiometricAuthManager.checkBiometricStatus(context) }
    var authFeedbackMessage by remember { mutableStateOf<String?>(null) }
    var isPinFallbackActive by remember { mutableStateOf(hardwareStatus != BiometricHardwareStatus.READY) }
    var enteredPin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }
    var lockoutRemainingSeconds by remember {
        mutableStateOf(BiometricAuthManager.getRemainingLockoutSeconds(context))
    }

    LaunchedEffect(lockoutRemainingSeconds) {
        if (lockoutRemainingSeconds > 0L) {
            delay(1_000L)
            lockoutRemainingSeconds = BiometricAuthManager.getRemainingLockoutSeconds(context)
            if (lockoutRemainingSeconds == 0L) {
                authFeedbackMessage = null
            }
        }
    }

    fun submitBackupPin() {
        if (lockoutRemainingSeconds > 0L) {
            pinError = true
            authFeedbackMessage = "Too many failed attempts. Try again in ${lockoutRemainingSeconds}s."
            return
        }
        when (val result = BiometricAuthManager.verifyBackupPinWithStatus(context, enteredPin)) {
            is PinVerificationResult.Success -> {
                enteredPin = ""
                pinError = false
                authFeedbackMessage = null
                onUnlockSuccess()
            }
            is PinVerificationResult.InvalidPin -> {
                pinError = true
                enteredPin = ""
                authFeedbackMessage = "Incorrect PIN. ${result.remainingAttempts} attempt(s) remaining before cooldown."
            }
            is PinVerificationResult.RateLimited -> {
                pinError = true
                enteredPin = ""
                lockoutRemainingSeconds = result.remainingSeconds
                authFeedbackMessage = "Too many failed attempts. Please wait ${result.remainingSeconds}s" +
                    if (hardwareStatus == BiometricHardwareStatus.READY) " or unlock with biometrics." else "."
            }
            is PinVerificationResult.InvalidFormat -> {
                pinError = true
                authFeedbackMessage = "Please enter your 4–6 digit backup PIN."
            }
        }
    }

    fun triggerBiometricPrompt() {
        if (activity == null) {
            authFeedbackMessage = "Unable to launch biometrics (Activity context unavailable)."
            isPinFallbackActive = true
            return
        }

        authFeedbackMessage = null
        BiometricAuthManager.authenticate(
            activity = activity,
            title = "NexzyMoney Secure Access",
            subtitle = "Financial Data & Portfolio Protection",
            description = "Authenticate with your fingerprint or face to access financial records, calculators, and savings goals.",
            negativeButtonText = "Use Backup PIN",
            onResult = { result ->
                when (result) {
                    is BiometricAuthResult.Success -> {
                        authFeedbackMessage = null
                        onUnlockSuccess()
                    }
                    is BiometricAuthResult.Failed -> {
                        authFeedbackMessage = "Biometric not recognized. Please try again."
                    }
                    is BiometricAuthResult.NegativeButtonClicked -> {
                        isPinFallbackActive = true
                        authFeedbackMessage = "Please enter your backup PIN."
                    }
                    is BiometricAuthResult.UserCancelled -> {
                        authFeedbackMessage = "Authentication cancelled. Tap below to retry."
                    }
                    is BiometricAuthResult.Error -> {
                        authFeedbackMessage = result.errorMessage
                        isPinFallbackActive = true
                    }
                }
            }
        )
    }

    // Automatically prompt for biometrics on screen entrance if hardware is ready
    LaunchedEffect(Unit) {
        if (hardwareStatus == BiometricHardwareStatus.READY) {
            triggerBiometricPrompt()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBg)
            .windowInsetsPadding(WindowInsets.systemBars)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Glowing Emblem / Shield with Fingerprint
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                EmeraldPrimary.copy(alpha = 0.35f),
                                Color.Transparent
                            )
                        )
                    )
                    .border(2.dp, EmeraldPrimary.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(DarkSurfaceElevated)
                        .border(1.dp, GlassBorderEmerald, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Fingerprint,
                        contentDescription = "Biometric Fingerprint",
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // App Brand Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.nexzy_logo),
                    contentDescription = "Nexzy Logo",
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "NEXZY",
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "MONEY",
                    color = EmeraldPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Secure App Access",
                color = TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Your portfolio, EMI reminders, and financial records are protected by on-device biometric security.",
                color = TextSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )

            // Hardware Status Pill
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        if (hardwareStatus == BiometricHardwareStatus.READY) Color(0x1F10B981)
                        else Color(0x1FEAB308)
                    )
                    .border(
                        1.dp,
                        if (hardwareStatus == BiometricHardwareStatus.READY) EmeraldPrimary.copy(alpha = 0.4f)
                        else Color(0x40EAB308),
                        RoundedCornerShape(20.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (hardwareStatus == BiometricHardwareStatus.READY) Icons.Default.Shield else Icons.Default.Warning,
                        contentDescription = null,
                        tint = if (hardwareStatus == BiometricHardwareStatus.READY) SageGreen else if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = hardwareStatus.title,
                        color = if (hardwareStatus == BiometricHardwareStatus.READY) SageGreen else if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Error or feedback banner
            authFeedbackMessage?.let { feedback ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x2EF43F5E))
                        .border(1.dp, Color(0x50F43F5E), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = feedback,
                        color = if (isDark) Color(0xFFFDA4AF) else RoseExpense,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Primary Unlock Actions
            if (hardwareStatus == BiometricHardwareStatus.READY && !isPinFallbackActive) {
                Button(
                    onClick = { triggerBiometricPrompt() },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("unlock_biometric_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Fingerprint,
                        contentDescription = "Fingerprint",
                        tint = DarkBg,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Unlock with Biometrics",
                        color = DarkBg,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = {
                        isPinFallbackActive = true
                        authFeedbackMessage = null
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = ButtonDefaults.outlinedButtonBorder.copy(brush = Brush.horizontalGradient(listOf(GlassBorderEmerald, GlassBorderEmerald))),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("use_backup_pin_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "PIN",
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Use Backup PIN",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else {
                // PIN Fallback Card
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("backup_pin_card")
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Enter Backup PIN",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (lockoutRemainingSeconds > 0L) {
                                "Cooldown active: wait ${lockoutRemainingSeconds}s or use biometrics"
                            } else {
                                "Enter your 4–6 digit PIN configured in Security Settings"
                            },
                            color = TextMuted,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
                        )

                        OutlinedTextField(
                            value = enteredPin,
                            onValueChange = {
                                if (it.length <= 6 && it.all { char -> char.isDigit() }) {
                                    enteredPin = it
                                    pinError = false
                                }
                            },
                            enabled = lockoutRemainingSeconds == 0L,
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.NumberPassword,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { submitBackupPin() }
                            ),
                            isError = pinError,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EmeraldPrimary,
                                unfocusedBorderColor = GlassBorderEmerald,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                cursorColor = EmeraldPrimary
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .width(180.dp)
                                .testTag("pin_input_field")
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = { submitBackupPin() },
                            enabled = lockoutRemainingSeconds == 0L,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("verify_pin_button")
                        ) {
                            Text(
                                text = if (lockoutRemainingSeconds > 0L) {
                                    "Locked (${lockoutRemainingSeconds}s)"
                                } else {
                                    "Verify PIN & Unlock"
                                },
                                color = DarkBg,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (hardwareStatus == BiometricHardwareStatus.READY) {
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(
                                onClick = {
                                    isPinFallbackActive = false
                                    triggerBiometricPrompt()
                                },
                                modifier = Modifier.testTag("switch_to_biometric_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Fingerprint,
                                    contentDescription = null,
                                    tint = SageGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Switch back to Fingerprint / Face",
                                    color = SageGreen,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Zero Cloud Transmission • Verified Locally on Device",
                    color = TextMuted,
                    fontSize = 11.sp
                )
            }
        }
    }
}
