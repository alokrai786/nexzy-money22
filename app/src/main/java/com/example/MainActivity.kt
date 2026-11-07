package com.example

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.CalculatorType
import com.example.model.CampaignPack
import com.example.model.FinancialDashboardState
import com.example.security.BiometricAuthManager
import com.example.security.GoogleAuthManager
import com.example.ui.components.AppNavTab
import com.example.ui.components.BiometricLockScreen
import com.example.ui.components.CloudSyncAccountDialog
import com.example.ui.components.SecuritySettingsDialog
import com.example.ui.components.TopNavBar
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.CalculatorDetailSheet
import com.example.ui.screens.CalculatorsScreen
import com.example.ui.screens.FireCalculatorScreen
import com.example.ui.screens.FinancialGuidesScreen
import com.example.ui.screens.GeminiChatScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LoanEmiCalculatorScreen
import com.example.ui.screens.SipCalculatorScreen
import com.example.ui.theme.*
import com.example.utils.EmiReminderManager
import com.example.utils.FavoritesManager

class MainActivity : FragmentActivity() {
    private var initialCalculatorId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or Firebase operations
        com.example.security.FirebaseAppCheckManager.configureAppCheck(this, intent)

        // STEP 2: Initialize Firebase Remote Config for statutory rates and limits
        com.example.utils.NexzyRemoteConfig.initialize()

        initialCalculatorId = intent?.getStringExtra("OPEN_CALCULATOR_ID")
        enableEdgeToEdge()

        // Schedule daily background sync for verified financial rules and rates
        com.example.worker.FinancialDataSyncScheduler.scheduleDailySync(this)

        // Schedule primary daily reminders worker and notification channels
        com.example.utils.ReminderScheduler.scheduleDailyWorker(this)
        com.example.utils.UnifiedNotificationHelper.createNotificationChannels(this)

        setContent {
            val context = LocalContext.current
            var themeMode by remember { mutableStateOf(com.example.utils.ThemeManager.getThemeMode(context)) }

            NexzyMoneyTheme(themeMode = themeMode) {
                NexzyMoneyApp(
                    initialCalculatorId = initialCalculatorId,
                    themeMode = themeMode,
                    onThemeModeChange = { newMode ->
                        themeMode = newMode
                        com.example.utils.ThemeManager.setThemeMode(context, newMode)
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        com.example.security.FirebaseAppCheckManager.configureAppCheck(this, intent)
        val calcId = intent.getStringExtra("OPEN_CALCULATOR_ID")
        if (calcId != null) {
            initialCalculatorId = calcId
        }
    }
}

@Composable
fun NexzyMoneyApp(
    initialCalculatorId: String? = null,
    themeMode: com.example.utils.ThemeMode = com.example.utils.ThemeMode.DARK,
    onThemeModeChange: (com.example.utils.ThemeMode) -> Unit = {}
) {
    val context = LocalContext.current
    var selectedTab by remember {
        mutableStateOf(
            if (initialCalculatorId == "reminders" || initialCalculatorId == "emi_reminder") AppNavTab.REMINDERS
            else AppNavTab.HOME
        )
    }
    var dashboardState by remember { mutableStateOf(FinancialDashboardState()) }
    var activeCalculator by remember { mutableStateOf<CalculatorType?>(null) }
    var pendingAiPrompt by remember { mutableStateOf<String?>(null) }
    var favoriteIds by remember { mutableStateOf(FavoritesManager.getFavorites(context)) }

    // Check approaching reminders and fire alerts on app start
    LaunchedEffect(Unit) {
        EmiReminderManager.checkAndTriggerApproachingNotifications(context)
    }

    // Biometric Security Lock State
    var isAppUnlocked by remember {
        mutableStateOf(!BiometricAuthManager.isBiometricLockEnabled(context))
    }
    var showSecurityDialog by remember { mutableStateOf(false) }
    var showCloudSyncDialog by remember { mutableStateOf(false) }

    // Silent background auto-sign-in on app startup
    val coroutineScope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        GoogleAuthManager.attemptAutoSignIn(
            context = context,
            onAuthSuccess = { /* user auto authenticated */ },
            onUnauthenticated = { /* user unauthenticated, guest mode active */ },
            scope = coroutineScope
        )
    }

    // Auto-lock when app moves to background if auto-lock setting is enabled
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                if (BiometricAuthManager.isBiometricLockEnabled(context) &&
                    BiometricAuthManager.isAutoLockOnBackgroundEnabled(context)
                ) {
                    isAppUnlocked = false
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Gate entire app behind Biometric Authentication when locked
    if (!isAppUnlocked) {
        BiometricLockScreen(
            onUnlockSuccess = { isAppUnlocked = true }
        )
        return
    }

    var selectedGuideId by remember { mutableStateOf<String?>(null) }
    var activeCampaign by remember { mutableStateOf<CampaignPack?>(null) }

    val toggleFavorite: (String) -> Unit = { id ->
        favoriteIds = FavoritesManager.toggleFavorite(context, id)
    }

    // Auto-open EMI reminder if opened from notification
    LaunchedEffect(Unit) {
        val activity = context as? android.app.Activity
        val openCalcId = activity?.intent?.getStringExtra("OPEN_CALCULATOR_ID")
        if (openCalcId == "emi_reminder") {
            activeCalculator = CalculatorType.EMI_REMINDER
        }
    }

    // Custom back handler navigation
    BackHandler(enabled = activeCalculator != null || selectedTab != AppNavTab.HOME) {
        if (activeCalculator != null) {
            activeCalculator = null
        } else if (selectedTab != AppNavTab.HOME) {
            selectedTab = AppNavTab.HOME
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBg),
        containerColor = DarkBg,
        topBar = {
            TopNavBar(
                selectedTab = selectedTab,
                onTabSelected = { tab ->
                    selectedTab = tab
                    if (tab != AppNavTab.AI_ADVISOR) {
                        pendingAiPrompt = null
                    }
                    if (tab != AppNavTab.GUIDES) {
                        selectedGuideId = null
                    }
                    if (tab != AppNavTab.CALCULATORS) {
                        activeCampaign = null
                    }
                },
                onExploreCalculatorsClick = {
                    activeCampaign = null
                    selectedTab = AppNavTab.CALCULATORS
                },
                onOpenCalculator = { calc ->
                    if (calc == CalculatorType.SIP) {
                        selectedTab = AppNavTab.SIP_CALC
                    } else if (calc == CalculatorType.FIRE_ENGINE) {
                        selectedTab = AppNavTab.FIRE_CALC
                    } else if (calc == CalculatorType.HOME_LOAN_EMI) {
                        selectedTab = AppNavTab.LOAN_EMI
                    } else {
                        activeCalculator = calc
                    }
                },
                onOpenSecuritySettings = {
                    showSecurityDialog = true
                },
                onOpenCloudAccount = {
                    showCloudSyncDialog = true
                },
                themeMode = themeMode,
                onThemeToggle = {
                    val nextMode = themeMode.next()
                    onThemeModeChange(nextMode)
                },
                onSelectThemeMode = { newMode ->
                    onThemeModeChange(newMode)
                }
            )
        },
        bottomBar = {
            val isDark = LocalIsDarkTheme.current
            NavigationBar(
                containerColor = NavContainerBg,
                contentColor = TextPrimary,
                tonalElevation = 6.dp,
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .testTag("bottom_nav_bar")
            ) {
                NavigationBarItem(
                    selected = selectedTab == AppNavTab.HOME,
                    onClick = { selectedTab = AppNavTab.HOME },
                    icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                    label = { Text("Home", fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = EmeraldPrimary,
                        selectedTextColor = if (isDark) EmeraldLight else EmeraldDark,
                        indicatorColor = EmeraldPrimary.copy(alpha = 0.2f),
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary
                    ),
                    modifier = Modifier.testTag("nav_item_home")
                )

                NavigationBarItem(
                    selected = selectedTab == AppNavTab.SIP_CALC,
                    onClick = { selectedTab = AppNavTab.SIP_CALC },
                    icon = { Icon(Icons.Default.TrendingUp, contentDescription = "SIP Calc") },
                    label = { Text("SIP Calc", fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = EmeraldPrimary,
                        selectedTextColor = if (isDark) EmeraldLight else EmeraldDark,
                        indicatorColor = EmeraldPrimary.copy(alpha = 0.2f),
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary
                    ),
                    modifier = Modifier.testTag("nav_item_sip_calc")
                )

                NavigationBarItem(
                    selected = selectedTab == AppNavTab.FIRE_CALC,
                    onClick = {
                        selectedTab = AppNavTab.FIRE_CALC
                        activeCalculator = null
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Whatshot,
                            contentDescription = "FIRE Calc",
                            tint = if (selectedTab == AppNavTab.FIRE_CALC) {
                                if (isDark) Color(0xFFFF2E93) else GenZPink
                            } else {
                                if (isDark) Color(0xFFFF2E93).copy(alpha = 0.8f) else GenZPink.copy(alpha = 0.8f)
                            }
                        )
                    },
                    label = {
                        Text(
                            text = "FIRE Calc",
                            fontSize = 10.sp,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                            color = if (selectedTab == AppNavTab.FIRE_CALC) {
                                if (isDark) Color(0xFFFF2E93) else GenZPink
                            } else {
                                TextSecondary
                            }
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = GenZPink,
                        selectedTextColor = GenZPink,
                        indicatorColor = GenZPink.copy(alpha = 0.2f),
                        unselectedIconColor = if (isDark) Color(0xFFFF2E93) else GenZPink,
                        unselectedTextColor = TextSecondary
                    ),
                    modifier = Modifier.testTag("nav_item_fire_calc")
                )

                NavigationBarItem(
                    selected = selectedTab == AppNavTab.CALCULATORS,
                    onClick = {
                        activeCampaign = null
                        selectedTab = AppNavTab.CALCULATORS
                    },
                    icon = {
                        BadgedBox(
                            badge = {
                                Badge(
                                    containerColor = if (isDark) Color(0xFFFF2E93) else GenZPink,
                                    contentColor = Color.White
                                ) {
                                    Text(
                                        text = "${CalculatorType.entries.size}",
                                        fontSize = 9.sp,
                                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                                    )
                                }
                            }
                        ) {
                            Icon(Icons.Default.Calculate, contentDescription = "Calculators")
                        }
                    },
                    label = { Text("All Tools", fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = EmeraldPrimary,
                        selectedTextColor = if (isDark) EmeraldLight else EmeraldDark,
                        indicatorColor = EmeraldPrimary.copy(alpha = 0.2f),
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary
                    ),
                    modifier = Modifier.testTag("nav_item_calculators")
                )

                NavigationBarItem(
                    selected = selectedTab == AppNavTab.LOAN_EMI,
                    onClick = { selectedTab = AppNavTab.LOAN_EMI },
                    icon = { Icon(Icons.Default.AccountBalance, contentDescription = "Loan EMI") },
                    label = { Text("Loan EMI", fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = EmeraldPrimary,
                        selectedTextColor = if (isDark) EmeraldLight else EmeraldDark,
                        indicatorColor = EmeraldPrimary.copy(alpha = 0.2f),
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary
                    ),
                    modifier = Modifier.testTag("nav_item_loan_emi")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                AppNavTab.HOME -> {
                    HomeScreen(
                        dashboardState = dashboardState,
                        onDashboardStateChange = { dashboardState = it },
                        onOpenCalculator = { calc ->
                            if (calc == CalculatorType.SIP) {
                                selectedTab = AppNavTab.SIP_CALC
                            } else if (calc == CalculatorType.FIRE_ENGINE) {
                                selectedTab = AppNavTab.FIRE_CALC
                            } else if (calc == CalculatorType.HOME_LOAN_EMI) {
                                selectedTab = AppNavTab.LOAN_EMI
                            } else {
                                activeCalculator = calc
                            }
                        },
                        onViewAllCalculators = {
                            activeCampaign = null
                            selectedTab = AppNavTab.CALCULATORS
                        },
                        onOpenGuides = { guideId ->
                            selectedGuideId = guideId
                            selectedTab = AppNavTab.GUIDES
                        },
                        favoriteIds = favoriteIds,
                        onToggleFavorite = toggleFavorite,
                        onExploreCampaign = { campaign ->
                            activeCampaign = campaign
                            selectedTab = AppNavTab.CALCULATORS
                        }
                    )
                }
                AppNavTab.REMINDERS -> {
                    com.example.ui.screens.RemindersScreen()
                }
                AppNavTab.HISTORY -> {
                    com.example.ui.screens.HistoryScreen(
                        onNavigateBack = {
                            selectedTab = AppNavTab.HOME
                        },
                        onOpenCalculator = { calc ->
                            if (calc == CalculatorType.SIP) {
                                selectedTab = AppNavTab.SIP_CALC
                            } else if (calc == CalculatorType.FIRE_ENGINE) {
                                selectedTab = AppNavTab.FIRE_CALC
                            } else if (calc == CalculatorType.HOME_LOAN_EMI) {
                                selectedTab = AppNavTab.LOAN_EMI
                            } else {
                                activeCalculator = calc
                            }
                        }
                    )
                }
                AppNavTab.SIP_CALC -> {
                    SipCalculatorScreen(
                        onConsultAi = { prompt ->
                            pendingAiPrompt = prompt
                            selectedTab = AppNavTab.AI_ADVISOR
                        }
                    )
                }
                AppNavTab.FIRE_CALC -> {
                    FireCalculatorScreen(
                        onConsultAi = { prompt ->
                            pendingAiPrompt = prompt
                            selectedTab = AppNavTab.AI_ADVISOR
                        }
                    )
                }
                AppNavTab.LOAN_EMI -> {
                    LoanEmiCalculatorScreen(
                        onOpenEmiCalendar = {
                            activeCalculator = CalculatorType.EMI_REMINDER
                        },
                        onConsultAi = { prompt ->
                            pendingAiPrompt = prompt
                            selectedTab = AppNavTab.AI_ADVISOR
                        }
                    )
                }
                AppNavTab.CALCULATORS -> {
                    CalculatorsScreen(
                        onSelectCalculator = { calc ->
                            if (calc == CalculatorType.SIP) {
                                selectedTab = AppNavTab.SIP_CALC
                            } else if (calc == CalculatorType.FIRE_ENGINE) {
                                selectedTab = AppNavTab.FIRE_CALC
                            } else if (calc == CalculatorType.HOME_LOAN_EMI) {
                                selectedTab = AppNavTab.LOAN_EMI
                            } else {
                                activeCalculator = calc
                            }
                        },
                        favoriteIds = favoriteIds,
                        onToggleFavorite = toggleFavorite,
                        initialCampaign = activeCampaign
                    )
                }
                AppNavTab.AI_ADVISOR -> {
                    GeminiChatScreen(
                        initialPrompt = pendingAiPrompt
                    )
                }
                AppNavTab.GUIDES -> {
                    FinancialGuidesScreen(
                        initialExpandedGuideId = selectedGuideId
                    )
                }
                AppNavTab.ABOUT -> {
                    AboutScreen(
                        onOpenSecuritySettings = { showSecurityDialog = true }
                    )
                }
            }
        }

        // Active Calculator Sheet
        activeCalculator?.let { calc ->
            CalculatorDetailSheet(
                calculatorType = calc,
                onDismiss = { activeCalculator = null },
                isFavorite = favoriteIds.contains(calc.id),
                onToggleFavorite = { toggleFavorite(calc.id) }
            )
        }

        // Security Settings Dialog
        SecuritySettingsDialog(
            isOpen = showSecurityDialog,
            onDismiss = { showSecurityDialog = false },
            onLockNowRequested = {
                isAppUnlocked = false
            }
        )

        // Cloud Sync & Firebase Account Dialog
        if (showCloudSyncDialog) {
            CloudSyncAccountDialog(
                onDismiss = { showCloudSyncDialog = false }
            )
        }
    }
}
