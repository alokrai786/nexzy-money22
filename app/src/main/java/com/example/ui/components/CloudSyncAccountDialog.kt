package com.example.ui.components

import android.widget.Toast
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.app.Activity
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.example.security.AccountDeletionManager
import com.example.security.AccountDeletionResult
import com.example.security.GoogleAuthManager
import com.example.ui.theme.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch

@Composable
fun CloudSyncAccountDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var currentUser by remember { mutableStateOf<FirebaseUser?>(GoogleAuthManager.currentUser) }
    var isSigningIn by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var isDeletingAccount by remember { mutableStateOf(false) }
    var deletionFeedbackMessage by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        GoogleAuthManager.auth.addAuthStateListener(listener)
        onDispose {
            GoogleAuthManager.auth.removeAuthStateListener(listener)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn),
        containerColor = DarkSurfaceElevated,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(0x3310B981)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudSync,
                        contentDescription = "Cloud Sync & Account",
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Cloud Sync & Firebase",
                        color = TextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Secure Firestore Database",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Cloud Status Card
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = Color(0x1A10B981),
                    border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.3f))
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Firebase Status",
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = EmeraldPrimary.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = if (currentUser != null) "● Active & Synced" else "● Cloud Ready",
                                    color = EmeraldPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Text(
                            text = "Connected to Firestore database (asia-south1) for backup, real-time calculations sync, and zero-loss wealth tracking.",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }

                // User Identity State
                if (currentUser != null) {
                    val user = currentUser!!
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        backgroundColor = ChipUnselectedBg
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(ElectricBlueButton),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = (user.displayName?.take(1) ?: user.email?.take(1) ?: "U").uppercase(),
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = user.displayName ?: "Google User",
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = user.email ?: "",
                                    color = TextMuted,
                                    fontSize = 11.sp
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "UID: ${user.uid.take(12)}...",
                                    color = TextGreen,
                                    fontSize = 9.sp
                                )
                            }
                        }
                    }

                    // Sign Out Button
                    OutlinedButton(
                        onClick = {
                            GoogleAuthManager.signOut(context, coroutineScope) {
                                Toast.makeText(context, "Signed out of Google", Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = !isDeletingAccount,
                        modifier = Modifier.fillMaxWidth().testTag("sign_out_google_btn"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseExpense),
                        border = androidx.compose.foundation.BorderStroke(1.dp, RoseExpense.copy(alpha = 0.5f))
                    ) {
                        Icon(imageVector = Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sign Out", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    // Delete Account & Cloud Data Button
                    TextButton(
                        onClick = {
                            deletionFeedbackMessage = null
                            showDeleteConfirm = true
                        },
                        enabled = !isDeletingAccount,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("delete_account_trigger_btn"),
                        colors = ButtonDefaults.textButtonColors(contentColor = RoseExpense)
                    ) {
                        if (isDeletingAccount) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = RoseExpense,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Deleting Account & Cloud Data...", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        } else {
                            Icon(imageVector = Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Delete Account & Cloud Data", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (deletionFeedbackMessage != null) {
                        Text(
                            text = deletionFeedbackMessage.orEmpty(),
                            color = RoseExpense,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            modifier = Modifier.testTag("delete_account_error_text")
                        )
                    }
                } else {
                    // Sign-in prompt
                    Text(
                        text = "Sign in with your Google account to link your NexzyMoney profile and enable cloud backup for supported features such as payment reminders. Guest mode keeps all data locally on this device.",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )

                    // Interactive Sign in with Google Button
                    Button(
                        onClick = {
                            isSigningIn = true
                            GoogleAuthManager.signInWithGoogle(
                                context = context,
                                onAuthSuccess = { user ->
                                    isSigningIn = false
                                    Toast.makeText(context, "Welcome, ${user.displayName ?: "User"}!", Toast.LENGTH_SHORT).show()
                                },
                                onAuthError = { err ->
                                    isSigningIn = false
                                    Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                },
                                scope = coroutineScope,
                                onAuthCancelled = {
                                    isSigningIn = false
                                }
                            )
                        },
                        enabled = !isSigningIn,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("google_sign_in_interactive_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricBlueButton,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isSigningIn) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Connecting...", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        } else {
                            Icon(imageVector = Icons.Default.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sign in with Google", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }

                // Offline Notice
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.WifiOff,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Offline-first: Room SQLite stores all data locally if internet is unavailable.",
                        color = TextMuted,
                        fontSize = 10.sp
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isDeletingAccount
            ) {
                Text("Close", color = EmeraldPrimary, fontWeight = FontWeight.Bold)
            }
        }
    )

    if (showDeleteConfirm && currentUser != null) {
        AlertDialog(
            onDismissRequest = { if (!isDeletingAccount) showDeleteConfirm = false },
            properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn),
            containerColor = DarkSurfaceElevated,
            title = {
                Text(
                    text = "Delete Account & Cloud Data?",
                    color = RoseExpense,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "This permanently deletes your Firebase Authentication account (${currentUser?.email ?: currentUser?.uid}) " +
                        "and removes all cloud-synced records (profile, savings goals, currency conversions, and synced reminders) from Firestore.\n\n" +
                        "Google may ask you to reauthenticate before deletion completes. Your offline on-device Room data will remain untouched.",
                    color = TextSecondary,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        isDeletingAccount = true
                        deletionFeedbackMessage = null
                        coroutineScope.launch {
                            val result = AccountDeletionManager.deleteAccountAndCloudData(
                                context = context,
                                activity = context as? Activity
                            )
                            isDeletingAccount = false
                            when (result) {
                                is AccountDeletionResult.Success -> {
                                    currentUser = GoogleAuthManager.currentUser
                                    Toast.makeText(
                                        context,
                                        "Account deleted (${result.deletedDocumentCount} cloud records removed).",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    onDismiss()
                                }
                                is AccountDeletionResult.ReauthenticationRequired -> {
                                    deletionFeedbackMessage = result.message
                                }
                                is AccountDeletionResult.Cancelled -> {
                                    deletionFeedbackMessage = result.message
                                }
                                is AccountDeletionResult.Failure -> {
                                    deletionFeedbackMessage = result.message
                                }
                            }
                        }
                    },
                    enabled = !isDeletingAccount,
                    colors = ButtonDefaults.buttonColors(containerColor = RoseExpense, contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_delete_account_btn")
                ) {
                    Text("Delete Permanently", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteConfirm = false },
                    enabled = !isDeletingAccount
                ) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}
