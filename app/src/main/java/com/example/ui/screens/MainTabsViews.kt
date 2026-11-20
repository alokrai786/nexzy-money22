package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.entity.ReminderStatus
import com.example.data.repository.ReminderRepository
import com.example.model.CalculatorType
import com.example.security.BiometricAuthManager
import com.example.security.GoogleAuthManager
import com.example.ui.components.AppNavTab
import com.example.ui.components.FavoriteCalculatorsSection
import com.example.ui.components.OpenSourceLicensesDialog
import com.example.ui.components.VerifiedRulesDialog
import com.example.ui.theme.*
import com.example.utils.OemBatteryOptimizationHelper
import com.example.utils.ThemeMode
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

@Composable
fun FavoritesTabScreen(
    favoriteIds: Set<String>,
    onOpenCalculator: (CalculatorType) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onBrowseAllCalculators: () -> Unit,
    onNavigateBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBg)
            .testTag("favorites_tab_screen"),
        contentPadding = PaddingValues(top = 12.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (onNavigateBack != null) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("favorites_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Home",
                            tint = TextPrimary
                        )
                    }
                    Text(
                        text = "Back to Home",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { onNavigateBack() }
                    )
                }
            }
        }
        item {
            FavoriteCalculatorsSection(
                favoriteIds = favoriteIds,
                onCalculatorClick = onOpenCalculator,
                onToggleFavorite = onToggleFavorite,
                onViewAllClick = onBrowseAllCalculators
            )
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                OutlinedButton(
                    onClick = onBrowseAllCalculators,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, GlassBorderEmerald),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("favorites_browse_all_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Calculate,
                        contentDescription = null,
                        tint = if (isDark) EmeraldLight else EmeraldDark,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Browse All ${CalculatorType.enabledCalculators.size} Calculators",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = if (isDark) EmeraldLight else EmeraldDark,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SavedTabScreen(
    onOpenCalculator: (CalculatorType) -> Unit = {},
    onNavigateHome: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBg)
            .testTag("saved_tab_screen")
    ) {
        SavedPlansView(
            onOpenCalculator = onOpenCalculator,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun ProfileTabScreen(
    themeMode: ThemeMode,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onOpenCloudAccount: () -> Unit,
    onOpenSecuritySettings: () -> Unit,
    onNavigateToTab: (AppNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val isDark = LocalIsDarkTheme.current
    val brandPurple = if (isDark) Color(0xFFA78BFA) else Color(0xFF7C3AED)

    // Live Firebase Google Authentication State (supports Guest Mode + Signed-In User)
    var currentUser by remember { mutableStateOf(GoogleAuthManager.currentUser) }
    DisposableEffect(Unit) {
        val authListener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        GoogleAuthManager.auth.addAuthStateListener(authListener)
        onDispose {
            GoogleAuthManager.auth.removeAuthStateListener(authListener)
        }
    }

    // Existing Reminders & Notification Permission Status
    val reminderRepository = remember(context) { ReminderRepository(context) }
    val allReminders by reminderRepository.allRemindersFlow.collectAsState(initial = emptyList())
    val activeRemindersCount = remember(allReminders) {
        allReminders.count { it.status != ReminderStatus.PAID }
    }
    val oemBrand = remember { OemBatteryOptimizationHelper.detectOem() }

    var areSystemNotificationsEnabled by remember {
        mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled())
    }
    var hasPostNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }
    var biometricEnabled by remember {
        mutableStateOf(BiometricAuthManager.isBiometricLockEnabled(context))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                areSystemNotificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
                hasPostNotificationPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                } else {
                    true
                }
                biometricEnabled = BiometricAuthManager.isBiometricLockEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPostNotificationPermission = granted
        areSystemNotificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        Toast.makeText(
            context,
            if (granted) "Notification alerts enabled" else "Permission denied — open Notification Settings to allow alerts",
            Toast.LENGTH_SHORT
        ).show()
    }

    val notificationsAllowed = areSystemNotificationsEnabled && hasPostNotificationPermission
    var showDisclaimerDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showRulesDialog by remember { mutableStateOf(false) }
    var showLicensesDialog by remember { mutableStateOf(false) }
    var showDeleteMyDataDialog by remember { mutableStateOf(false) }
    var isDeletingMyData by remember { mutableStateOf(false) }

    val openSystemNotificationSettings: () -> Unit = {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
            context.startActivity(fallback)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBg)
            .testTag("profile_tab_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Profile & Settings",
                    color = TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "Account, appearance, reminders, security & legal info",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
        }

        // 1. ACCOUNT & CLOUD SYNC SECTION
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProfileSectionLabel(title = "ACCOUNT & CLOUD SYNC")

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = DarkSurfaceElevated,
                    border = BorderStroke(1.dp, brandPurple.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenCloudAccount() }
                                .testTag("profile_account_card"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (currentUser != null) {
                                            EmeraldPrimary.copy(alpha = if (isDark) 0.22f else 0.14f)
                                        } else {
                                            brandPurple.copy(alpha = if (isDark) 0.22f else 0.14f)
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (currentUser != null) {
                                    Text(
                                        text = (currentUser?.displayName?.take(1) ?: currentUser?.email?.take(1) ?: "U").uppercase(),
                                        color = EmeraldPrimary,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = "Guest Profile",
                                        tint = brandPurple,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = currentUser?.displayName ?: "Guest User",
                                        color = TextPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (currentUser != null) {
                                            EmeraldPrimary.copy(alpha = 0.18f)
                                        } else {
                                            brandPurple.copy(alpha = 0.16f)
                                        }
                                    ) {
                                        Text(
                                            text = if (currentUser != null) "Google Synced" else "Local Mode",
                                            color = if (currentUser != null) EmeraldPrimary else brandPurple,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = currentUser?.email ?: "No sign-in required • Data stays private on device",
                                    color = TextSecondary,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Icon(
                                imageVector = Icons.Default.CloudSync,
                                contentDescription = "Manage Cloud Sync",
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        HorizontalDivider(color = DividerColor)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenCloudAccount,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, DividerColor),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("profile_cloud_sync_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudSync,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (currentUser != null) "Cloud Sync" else "Google Sign-In",
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (currentUser != null) {
                                OutlinedButton(
                                    onClick = {
                                        GoogleAuthManager.signOut(context, coroutineScope) {
                                            currentUser = GoogleAuthManager.currentUser
                                            Toast.makeText(context, "Signed out — Guest mode active", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, RoseExpense.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("profile_sign_out_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Logout,
                                        contentDescription = "Sign Out",
                                        tint = RoseExpense,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Sign Out",
                                        color = RoseExpense,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        if (currentUser != null) {
                            TextButton(
                                onClick = onOpenCloudAccount,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("profile_delete_account_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteForever,
                                    contentDescription = "Delete Account & Cloud Data",
                                    tint = RoseExpense,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Delete Account & Cloud Data",
                                    color = RoseExpense,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. APPEARANCE SECTION (Light | Dark | System)
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProfileSectionLabel(title = "APPEARANCE")

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = DarkSurfaceElevated,
                    border = BorderStroke(1.dp, DividerColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "App Theme",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = themeMode.subtitle,
                            color = TextSecondary,
                            fontSize = 11.5.sp
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val orderedModes = listOf(ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.SYSTEM)
                            orderedModes.forEach { mode ->
                                val isSelected = themeMode == mode
                                val label = when (mode) {
                                    ThemeMode.LIGHT -> "Light"
                                    ThemeMode.DARK -> "Dark"
                                    ThemeMode.SYSTEM -> "System"
                                }
                                Surface(
                                    onClick = { onSelectThemeMode(mode) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) {
                                        EmeraldPrimary.copy(alpha = if (isDark) 0.22f else 0.14f)
                                    } else ChipUnselectedBg,
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) EmeraldPrimary else ChipUnselectedBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("profile_theme_${mode.name.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = when (mode) {
                                                ThemeMode.LIGHT -> Icons.Default.LightMode
                                                ThemeMode.DARK -> Icons.Default.DarkMode
                                                ThemeMode.SYSTEM -> Icons.Default.SettingsBrightness
                                            },
                                            contentDescription = label,
                                            tint = if (isSelected) EmeraldPrimary else TextSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = label,
                                            color = if (isSelected) TextPrimary else TextSecondary,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. REMINDERS & NOTIFICATIONS SECTION
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProfileSectionLabel(title = "REMINDERS & NOTIFICATIONS")

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = DarkSurfaceElevated,
                    border = BorderStroke(1.dp, DividerColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        ProfileSettingsRow(
                            icon = Icons.Default.Notifications,
                            iconTint = EmeraldPrimary,
                            title = "Payment Reminders",
                            subtitle = if (allReminders.isEmpty()) {
                                "Manage automated EMI, SIP, PPF & tax due alerts"
                            } else {
                                "$activeRemindersCount upcoming (${allReminders.size} total saved)"
                            },
                            badgeText = if (activeRemindersCount > 0) "$activeRemindersCount" else null,
                            testTag = "profile_reminders_row",
                            onClick = { onNavigateToTab(AppNavTab.REMINDERS) }
                        )

                        HorizontalDivider(color = DividerColor)

                        ProfileSettingsRow(
                            icon = if (notificationsAllowed) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                            iconTint = if (notificationsAllowed) EmeraldPrimary else AmberAccent,
                            title = "Reminder Notification Settings",
                            subtitle = if (notificationsAllowed) {
                                "Permission granted • System alerts enabled"
                            } else {
                                "Alerts disabled or permission needed • Tap to configure"
                            },
                            badgeText = if (notificationsAllowed) "On" else "Off",
                            badgeColor = if (notificationsAllowed) EmeraldPrimary else AmberAccent,
                            testTag = "profile_reminder_settings_row",
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPostNotificationPermission) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    openSystemNotificationSettings()
                                }
                            }
                        )

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPostNotificationPermission) {
                            HorizontalDivider(color = DividerColor)
                            ProfileSettingsRow(
                                icon = Icons.Default.Settings,
                                iconTint = TextSecondary,
                                title = "System App Notification Settings",
                                subtitle = "Open Android notification channels for NexzyMoney",
                                testTag = "profile_system_notification_settings_row",
                                onClick = openSystemNotificationSettings
                            )
                        }

                        if (oemBrand != OemBatteryOptimizationHelper.OemBrand.OTHER) {
                            HorizontalDivider(color = DividerColor)
                            ProfileSettingsRow(
                                icon = Icons.Default.BatterySaver,
                                iconTint = brandPurple,
                                title = "Background Delivery Settings (${oemBrand.displayName})",
                                subtitle = "Allow auto-start & battery exemption so reminders fire on time",
                                testTag = "profile_oem_battery_row",
                                onClick = { OemBatteryOptimizationHelper.openOemSettings(context) }
                            )
                        }
                    }
                }
            }
        }

        // 4. SECURITY & PRIVACY SECTION
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProfileSectionLabel(title = "SECURITY & PRIVACY")

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = DarkSurfaceElevated,
                    border = BorderStroke(1.dp, DividerColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        ProfileSettingsRow(
                            icon = Icons.Default.Security,
                            iconTint = brandPurple,
                            title = "App Security & Biometric Lock",
                            subtitle = if (biometricEnabled) {
                                "Fingerprint/PIN lock active • Tap to configure"
                            } else {
                                "Configure biometric lock, auto-lock & backup PIN"
                            },
                            badgeText = if (biometricEnabled) "Locked" else "Off",
                            badgeColor = if (biometricEnabled) EmeraldPrimary else TextMuted,
                            testTag = "profile_security_row",
                            onClick = onOpenSecuritySettings
                        )

                        HorizontalDivider(color = DividerColor)

                        ProfileSettingsRow(
                            icon = Icons.Default.DeleteForever,
                            iconTint = RoseExpense,
                            title = "Delete My Data",
                            subtitle = if (currentUser != null) {
                                "Erase all local device data, Firestore records & cloud account"
                            } else {
                                "Erase all local history, saved plans, goals, reminders & preferences"
                            },
                            testTag = "profile_delete_my_data_row",
                            onClick = { showDeleteMyDataDialog = true }
                        )
                    }
                }
            }
        }

        // 5. RESOURCES, ABOUT & DISCLOSURES SECTION
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProfileSectionLabel(title = "ABOUT & DISCLOSURES")

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = DarkSurfaceElevated,
                    border = BorderStroke(1.dp, DividerColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        ProfileSettingsRow(
                            icon = Icons.Default.Info,
                            iconTint = EmeraldPrimary,
                            title = "About NexzyMoney",
                            subtitle = "Mission, privacy principles & daily tax/RBI data refresh",
                            testTag = "profile_about_row",
                            onClick = { onNavigateToTab(AppNavTab.ABOUT) }
                        )

                        HorizontalDivider(color = DividerColor)

                        ProfileSettingsRow(
                            icon = Icons.Default.VerifiedUser,
                            iconTint = EmeraldPrimary,
                            title = "Verified Rules Registry",
                            subtitle = "Inspect statutory tax slabs, PPF, EPF & RBI rules",
                            testTag = "profile_verified_rules_row",
                            onClick = { showRulesDialog = true }
                        )

                        HorizontalDivider(color = DividerColor)

                        ProfileSettingsRow(
                            icon = Icons.Default.Gavel,
                            iconTint = AmberAccent,
                            title = "Terms of Use & Disclaimer",
                            subtitle = "Educational estimates notice, non-lending & SEBI guidance",
                            testTag = "profile_disclaimer_row",
                            onClick = { showDisclaimerDialog = true }
                        )

                        HorizontalDivider(color = DividerColor)

                        ProfileSettingsRow(
                            icon = Icons.Default.PrivacyTip,
                            iconTint = EmeraldPrimary,
                            title = "Privacy Policy",
                            subtitle = "On-device storage, optional Google Sign-In & deletion rights",
                            testTag = "profile_privacy_policy_row",
                            onClick = { showPrivacyDialog = true }
                        )

                        HorizontalDivider(color = DividerColor)

                        ProfileSettingsRow(
                            icon = Icons.Default.Description,
                            iconTint = TextSecondary,
                            title = "Open Source Licenses",
                            subtitle = "Apache 2.0, MIT & SIL Open Font notices",
                            testTag = "profile_licenses_row",
                            onClick = { showLicensesDialog = true }
                        )

                        HorizontalDivider(color = DividerColor)

                        ProfileSettingsRow(
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            iconTint = EmeraldPrimary,
                            title = "Financial Guides",
                            subtitle = "Indian tax, SIP, EMI & retirement guides",
                            testTag = "profile_guides_row",
                            onClick = { onNavigateToTab(AppNavTab.GUIDES) }
                        )

                        HorizontalDivider(color = DividerColor)

                        ProfileSettingsRow(
                            icon = Icons.Default.AutoAwesome,
                            iconTint = brandPurple,
                            title = "AI Financial Advisor",
                            subtitle = "Ask Gemini about wealth planning & tax strategies",
                            testTag = "profile_ai_advisor_row",
                            onClick = { onNavigateToTab(AppNavTab.AI_ADVISOR) }
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showDisclaimerDialog) {
        AlertDialog(
            onDismissRequest = { showDisclaimerDialog = false },
            containerColor = DarkSurfaceElevated,
            title = {
                Text(
                    text = "Terms of Use & Financial Disclaimer",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Educational Estimates Only: NexzyMoney is a personal finance calculator, educational guide, and payment reminder utility. All calculations, tax projections, and AI responses are educational estimates only and do not constitute financial, tax, legal, or investment advice.\n\n" +
                        "Not a Lender or Adviser: NexzyMoney is not a bank, NBFC, lender, broker, or SEBI-registered investment adviser, and does not facilitate real-money transactions or loans. Mutual fund and equity investments are subject to market risks. Please verify final figures with a qualified Chartered Accountant or SEBI-registered financial planner.",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDisclaimerDialog = false
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://nexzy.online/terms"))
                        runCatching { context.startActivity(intent) }.onFailure {
                            Toast.makeText(context, "Unable to open https://nexzy.online/terms", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("Open Full Terms", color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDisclaimerDialog = false }
                ) {
                    Text("Close", color = TextSecondary)
                }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = DarkSurfaceElevated,
            title = {
                Text(
                    text = "Privacy Policy",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "NexzyMoney stores your calculations, saved plans, savings goals, reminders, and preferences locally on your device by default. NexzyMoney does not include third-party advertising SDKs, Firebase Analytics, or Crashlytics tracking.\n\n" +
                        "If you optionally sign in with Google, Firebase Authentication manages your account session and synced records under /users/{uid} are accessible only to you. You can permanently erase all local data and any cloud account/Firestore records anytime via Profile > Delete My Data.",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPrivacyDialog = false
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://nexzy.online/privacy-policy"))
                        runCatching { context.startActivity(intent) }.onFailure {
                            Toast.makeText(context, "Unable to open https://nexzy.online/privacy-policy", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("Open Full Policy", color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text("Close", color = TextSecondary)
                }
            }
        )
    }

    if (showDeleteMyDataDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!isDeletingMyData) showDeleteMyDataDialog = false
            },
            containerColor = DarkSurfaceElevated,
            title = {
                Text(
                    text = "Delete All My Data?",
                    color = RoseExpense,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (currentUser != null) {
                        "This will permanently delete:\n" +
                            "• Your Firebase account and all Firestore documents (savings goals, reminders, currency logs)\n" +
                            "• All local calculation history, saved plans, reminders, goals, favorites, and preferences\n" +
                            "• Cached PDF and image share exports\n\n" +
                            "This action cannot be undone."
                    } else {
                        "This will permanently erase all local data stored on this device:\n" +
                            "• Calculation history & saved plans\n" +
                            "• Payment reminders & scheduled alerts\n" +
                            "• Savings goals, contributions & currency history\n" +
                            "• Favorites, security settings & cached share exports\n\n" +
                            "This action cannot be undone."
                    },
                    color = TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !isDeletingMyData,
                    onClick = {
                        isDeletingMyData = true
                        coroutineScope.launch {
                            val activity = context as? android.app.Activity
                            val result = com.example.security.AccountDeletionManager.deleteAllLocalAndCloudData(
                                context = context,
                                activity = activity
                            )
                            isDeletingMyData = false
                            when (result) {
                                is com.example.security.CompleteDataDeletionResult.Success -> {
                                    currentUser = GoogleAuthManager.currentUser
                                    biometricEnabled = BiometricAuthManager.isBiometricLockEnabled(context)
                                    showDeleteMyDataDialog = false
                                    val summary = if (result.cloudAccountDeleted) {
                                        "Deleted cloud account (${result.cloudDeletedDocumentCount} docs) and all local data."
                                    } else {
                                        "All local data erased (${result.localReport.clearedRoomTables} tables, ${result.localReport.clearedPreferencesCount} preference stores)."
                                    }
                                    Toast.makeText(context, summary, Toast.LENGTH_LONG).show()
                                }
                                is com.example.security.CompleteDataDeletionResult.CloudActionRequired -> {
                                    val msg = when (val reason = result.reason) {
                                        is com.example.security.AccountDeletionResult.ReauthenticationRequired -> reason.message
                                        is com.example.security.AccountDeletionResult.Cancelled -> reason.message
                                        is com.example.security.AccountDeletionResult.Failure -> reason.message
                                        is com.example.security.AccountDeletionResult.Success -> "Account deleted."
                                    }
                                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    },
                    modifier = Modifier.testTag("confirm_delete_my_data_button")
                ) {
                    Text(
                        text = if (isDeletingMyData) "Deleting..." else "Delete Permanently",
                        color = RoseExpense,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isDeletingMyData,
                    onClick = { showDeleteMyDataDialog = false }
                ) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    if (showRulesDialog) {
        VerifiedRulesDialog(
            onDismissRequest = { showRulesDialog = false }
        )
    }

    if (showLicensesDialog) {
        OpenSourceLicensesDialog(
            onDismissRequest = { showLicensesDialog = false }
        )
    }
}

@Composable
private fun ProfileSectionLabel(title: String) {
    Text(
        text = title,
        color = TextSecondary,
        fontSize = 11.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun ProfileSettingsRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    badgeText: String? = null,
    badgeColor: Color = EmeraldPrimary,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 60.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = TextSecondary,
                fontSize = 11.5.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (badgeText != null) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = badgeColor.copy(alpha = 0.16f)
            ) {
                Text(
                    text = badgeText,
                    color = badgeColor,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = TextMuted,
            modifier = Modifier.size(16.dp)
        )
    }
}
