package com.example

import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.CalculatorCategory
import com.example.model.CalculatorType
import com.example.model.CampaignPack
import com.example.model.FinancialDashboardState
import com.example.model.LoanTermsCalculatorPrefill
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
import com.example.ui.screens.FavoritesTabScreen
import com.example.ui.screens.FireCalculatorScreen
import com.example.ui.screens.FinancialGuidesScreen
import com.example.ui.screens.GeminiChatScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LoanCardTermsExplainerScreen
import com.example.ui.screens.LoanEmiCalculatorScreen
import com.example.ui.screens.ProfileTabScreen
import com.example.ui.screens.SavedTabScreen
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
            val systemDark = isSystemInDarkTheme()
            val resolvedDarkTheme = when (themeMode) {
                com.example.utils.ThemeMode.DARK -> true
                com.example.utils.ThemeMode.LIGHT -> false
                com.example.utils.ThemeMode.SYSTEM -> systemDark
            }

            SideEffect {
                val barStyle = if (resolvedDarkTheme) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
            }

            NexzyMoneyTheme(themeMode = themeMode, darkTheme = resolvedDarkTheme) {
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
    themeMode: com.example.utils.ThemeMode = com.example.utils.ThemeMode.LIGHT,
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
    var pendingLoanEmiPrefill by remember { mutableStateOf<LoanTermsCalculatorPrefill?>(null) }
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
    var activeCategoryFilter by remember { mutableStateOf<CalculatorCategory?>(null) }

    val toggleFavorite: (String) -> Unit = { id ->
        favoriteIds = FavoritesManager.toggleFavorite(context, id)
    }

    // Auto-open launch calculator or reminders screen from notification/intent only if release-enabled
    LaunchedEffect(initialCalculatorId) {
        val activity = context as? android.app.Activity
        val openCalcId = initialCalculatorId ?: activity?.intent?.getStringExtra("OPEN_CALCULATOR_ID")
        if (openCalcId == "reminders") {
            activeCalculator = null
            selectedTab = AppNavTab.REMINDERS
        } else {
            val resolvedLaunchCalc = CalculatorType.resolveEnabledById(openCalcId)
            if (resolvedLaunchCalc == CalculatorType.EMI_REMINDER) {
                activeCalculator = CalculatorType.EMI_REMINDER
            }
        }
    }

    val openCalculatorRoute: (CalculatorType) -> Unit = { calc ->
        if (!calc.isReleaseEnabled) {
            activeCalculator = null
            android.widget.Toast.makeText(
                context,
                CalculatorType.unavailableMessage(calc),
                android.widget.Toast.LENGTH_LONG
            ).show()
        } else {
            activeCalculator = null
            when (calc) {
                CalculatorType.SIP -> selectedTab = AppNavTab.SIP_CALC
                CalculatorType.FIRE_ENGINE -> selectedTab = AppNavTab.FIRE_CALC
                CalculatorType.HOME_LOAN_EMI -> selectedTab = AppNavTab.LOAN_EMI
                else -> activeCalculator = calc
            }
        }
    }

    val navigateToTab: (AppNavTab) -> Unit = { tab ->
        activeCalculator = null
        selectedTab = tab
        if (tab != AppNavTab.AI_ADVISOR) {
            pendingAiPrompt = null
        }
        if (tab != AppNavTab.GUIDES) {
            selectedGuideId = null
        }
        if (tab != AppNavTab.CALCULATORS) {
            activeCampaign = null
            activeCategoryFilter = null
        }
        if (tab != AppNavTab.LOAN_EMI) {
            pendingLoanEmiPrefill = null
        }
    }

    // Custom back handler navigation
    BackHandler(enabled = activeCalculator != null || selectedTab != AppNavTab.HOME) {
        if (activeCalculator != null) {
            activeCalculator = null
        } else if (selectedTab != AppNavTab.HOME) {
            navigateToTab(AppNavTab.HOME)
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBg),
        containerColor = DarkBg,
        topBar = {
            val isDarkNow = LocalIsDarkTheme.current
            if (selectedTab != AppNavTab.HOME) {
                TopNavBar(
                    selectedTab = selectedTab,
                    onTabSelected = navigateToTab,
                    onExploreCalculatorsClick = {
                        activeCampaign = null
                        activeCategoryFilter = null
                        activeCalculator = null
                        selectedTab = AppNavTab.CALCULATORS
                    },
                    onOpenCalculator = openCalculatorRoute,
                    onOpenSecuritySettings = {
                        showSecurityDialog = true
                    },
                    onOpenCloudAccount = {
                        showCloudSyncDialog = true
                    },
                    themeMode = themeMode,
                    onThemeToggle = {
                        val nextMode = themeMode.next(isDarkNow)
                        onThemeModeChange(nextMode)
                    },
                    onSelectThemeMode = { newMode ->
                        onThemeModeChange(newMode)
                    }
                )
            }
        },
        bottomBar = {
            val isDark = LocalIsDarkTheme.current
            val colorScheme = MaterialTheme.colorScheme
            val navColors = NavigationBarItemDefaults.colors(
                selectedIconColor = colorScheme.primary,
                selectedTextColor = colorScheme.primary,
                indicatorColor = colorScheme.primary.copy(alpha = if (isDark) 0.22f else 0.12f),
                unselectedIconColor = colorScheme.onSurfaceVariant,
                unselectedTextColor = colorScheme.onSurfaceVariant
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NavContainerBg)
            ) {
                HorizontalDivider(color = DividerColor, thickness = 1.dp)
                NavigationBar(
                    containerColor = NavContainerBg,
                    contentColor = TextPrimary,
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .testTag("bottom_nav_bar")
                ) {
                    NavigationBarItem(
                        selected = selectedTab == AppNavTab.HOME,
                        onClick = { navigateToTab(AppNavTab.HOME) },
                        icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                        label = { Text("Home", fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        colors = navColors,
                        modifier = Modifier.testTag("nav_item_home")
                    )

                    NavigationBarItem(
                        selected = selectedTab == AppNavTab.CALCULATORS,
                        onClick = {
                            activeCalculator = null
                            activeCampaign = null
                            activeCategoryFilter = null
                            selectedTab = AppNavTab.CALCULATORS
                        },
                        icon = {
                            BadgedBox(
                                badge = {
                                    Badge(
                                        containerColor = colorScheme.secondary,
                                        contentColor = colorScheme.onSecondary
                                    ) {
                                        Text(
                                            text = "${CalculatorType.enabledCalculators.size}",
                                            fontSize = 9.sp,
                                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                                        )
                                    }
                                }
                            ) {
                                Icon(Icons.Default.Calculate, contentDescription = "Calculators")
                            }
                        },
                    label = { Text("Calculators", fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    colors = navColors,
                    modifier = Modifier.testTag("nav_item_calculators")
                )

                NavigationBarItem(
                    selected = selectedTab == AppNavTab.HISTORY,
                    onClick = { navigateToTab(AppNavTab.HISTORY) },
                    icon = { Icon(Icons.Default.History, contentDescription = "History") },
                    label = { Text("History", fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    colors = navColors,
                    modifier = Modifier.testTag("nav_item_history")
                )

                NavigationBarItem(
                    selected = selectedTab == AppNavTab.SAVED,
                    onClick = { navigateToTab(AppNavTab.SAVED) },
                    icon = { Icon(Icons.Default.Bookmark, contentDescription = "Saved") },
                    label = { Text("Saved", fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    colors = navColors,
                    modifier = Modifier.testTag("nav_item_saved")
                )

                    NavigationBarItem(
                        selected = selectedTab == AppNavTab.PROFILE,
                        onClick = { navigateToTab(AppNavTab.PROFILE) },
                        icon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
                        label = { Text("Profile", fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        colors = navColors,
                        modifier = Modifier.testTag("nav_item_profile")
                    )
                }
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
                        onOpenCalculator = openCalculatorRoute,
                        onViewAllCalculators = {
                            activeCampaign = null
                            activeCategoryFilter = null
                            selectedTab = AppNavTab.CALCULATORS
                        },
                        onViewAllCategory = { category ->
                            activeCampaign = null
                            activeCategoryFilter = category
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
                            activeCategoryFilter = null
                            selectedTab = AppNavTab.CALCULATORS
                        },
                        onOpenFavorites = { navigateToTab(AppNavTab.FAVORITES) },
                        onOpenRecent = { navigateToTab(AppNavTab.HISTORY) },
                        onOpenSaved = { navigateToTab(AppNavTab.SAVED) },
                        onOpenReminders = { navigateToTab(AppNavTab.REMINDERS) },
                        onOpenProfile = { navigateToTab(AppNavTab.PROFILE) },
                        onOpenSecuritySettings = { showSecurityDialog = true },
                        onOpenCloudAccount = { showCloudSyncDialog = true },
                        onOpenAiAdvisor = { navigateToTab(AppNavTab.AI_ADVISOR) },
                        onOpenAbout = { navigateToTab(AppNavTab.ABOUT) },
                        onOpenLoanCardExplainer = { navigateToTab(AppNavTab.LOAN_CARD_EXPLAINER) }
                    )
                }
                AppNavTab.FAVORITES -> {
                    FavoritesTabScreen(
                        favoriteIds = favoriteIds,
                        onOpenCalculator = openCalculatorRoute,
                        onToggleFavorite = toggleFavorite,
                        onBrowseAllCalculators = {
                            activeCampaign = null
                            activeCategoryFilter = null
                            selectedTab = AppNavTab.CALCULATORS
                        },
                        onNavigateBack = { navigateToTab(AppNavTab.HOME) }
                    )
                }
                AppNavTab.SAVED -> {
                    SavedTabScreen(
                        onOpenCalculator = openCalculatorRoute,
                        onNavigateHome = { navigateToTab(AppNavTab.HOME) }
                    )
                }
                AppNavTab.PROFILE -> {
                    ProfileTabScreen(
                        themeMode = themeMode,
                        onSelectThemeMode = onThemeModeChange,
                        onOpenCloudAccount = { showCloudSyncDialog = true },
                        onOpenSecuritySettings = { showSecurityDialog = true },
                        onNavigateToTab = navigateToTab
                    )
                }
                AppNavTab.REMINDERS -> {
                    com.example.ui.screens.RemindersScreen()
                }
                AppNavTab.HISTORY -> {
                    com.example.ui.screens.HistoryScreen(
                        onNavigateBack = { navigateToTab(AppNavTab.HOME) },
                        onOpenCalculator = openCalculatorRoute,
                        isPrimaryDestination = true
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
                        },
                        prefill = pendingLoanEmiPrefill,
                        onClearPrefill = { pendingLoanEmiPrefill = null }
                    )
                }
                AppNavTab.LOAN_CARD_EXPLAINER -> {
                    LoanCardTermsExplainerScreen(
                        onCheckInEmiCalculator = { prefill ->
                            pendingLoanEmiPrefill = prefill
                            activeCalculator = null
                            selectedTab = AppNavTab.LOAN_EMI
                        },
                        onNavigateHome = {
                            pendingLoanEmiPrefill = null
                            navigateToTab(AppNavTab.HOME)
                        }
                    )
                }
                AppNavTab.CALCULATORS -> {
                    CalculatorsScreen(
                        onSelectCalculator = openCalculatorRoute,
                        favoriteIds = favoriteIds,
                        onToggleFavorite = toggleFavorite,
                        initialCampaign = activeCampaign,
                        initialCategory = activeCategoryFilter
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
