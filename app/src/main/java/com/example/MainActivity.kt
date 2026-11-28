package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.FindInPage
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
import androidx.compose.ui.text.style.TextAlign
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
import com.example.model.ExploreCategory
import com.example.model.FinancialDashboardState
import com.example.model.LoanTermsCalculatorPrefill
import com.example.security.BiometricAuthManager
import com.example.security.CacheCleanupManager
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
import com.example.ui.screens.MyMoneySection
import com.example.ui.screens.MyMoneyWorkspaceScreen
import com.example.ui.screens.ProfileTabScreen
import com.example.ui.screens.SavedTabScreen
import com.example.ui.screens.SipCalculatorScreen
import com.example.ui.screens.cardmatch.CardMatchScreen
import com.example.ui.theme.*
import com.example.utils.EmiReminderManager
import com.example.utils.FavoritesManager

class MainActivity : FragmentActivity() {
    private var initialCalculatorId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Prevent screenshots, screen recording, and Recents app-switcher thumbnails
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        // Purge any orphaned generated PDF reports or share cards from previous sessions
        CacheCleanupManager.purgeAllCachedReports(this)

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

            var currentNavTab by remember { mutableStateOf(AppNavTab.HOME) }
            SideEffect {
                val darkStatusBar = resolvedDarkTheme || currentNavTab == AppNavTab.HOME
                val statusBarStyle = if (darkStatusBar) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                }
                val navBarStyle = if (resolvedDarkTheme) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                }
                enableEdgeToEdge(
                    statusBarStyle = statusBarStyle,
                    navigationBarStyle = navBarStyle
                )
            }

            NexzyMoneyTheme(themeMode = themeMode, darkTheme = resolvedDarkTheme) {
                NexzyMoneyApp(
                    initialCalculatorId = initialCalculatorId,
                    themeMode = themeMode,
                    onThemeModeChange = { newMode ->
                        themeMode = newMode
                        com.example.utils.ThemeManager.setThemeMode(context, newMode)
                    },
                    onActiveTabChanged = { currentNavTab = it }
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

    override fun onDestroy() {
        if (isFinishing) {
            CacheCleanupManager.purgeAllCachedReports(this)
        }
        super.onDestroy()
    }
}

@Composable
fun NexzyMoneyApp(
    initialCalculatorId: String? = null,
    themeMode: com.example.utils.ThemeMode = com.example.utils.ThemeMode.LIGHT,
    onThemeModeChange: (com.example.utils.ThemeMode) -> Unit = {},
    initialTab: AppNavTab? = null,
    onActiveTabChanged: (AppNavTab) -> Unit = {}
) {
    val context = LocalContext.current
    var selectedTab by remember {
        mutableStateOf(
            when {
                initialTab != null -> initialTab
                initialCalculatorId == "reminders" || initialCalculatorId == "emi_reminder" -> AppNavTab.REMINDERS
                else -> AppNavTab.HOME
            }
        )
    }
    LaunchedEffect(selectedTab) {
        onActiveTabChanged(selectedTab)
    }
    var myMoneySection by remember { mutableStateOf(MyMoneySection.OVERVIEW) }
    var parentPrimaryTab by remember { mutableStateOf(AppNavTab.HOME) }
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
                CacheCleanupManager.purgeReportsOlderThan(context, maxAgeMs = 10 * 60_000L)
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
    var activeExploreCategory by remember { mutableStateOf<ExploreCategory?>(null) }

    val toggleFavorite: (String) -> Unit = { id ->
        favoriteIds = FavoritesManager.toggleFavorite(context, id)
    }

    // Auto-open launch calculator or reminders screen from notification/intent only if release-enabled
    LaunchedEffect(initialCalculatorId) {
        val activity = context as? android.app.Activity
        val openCalcId = initialCalculatorId ?: activity?.intent?.getStringExtra("OPEN_CALCULATOR_ID")
        when {
            openCalcId == "reminders" -> {
                activeCalculator = null
                selectedTab = AppNavTab.REMINDERS
            }
            openCalcId == "emi_reminder" -> {
                selectedTab = AppNavTab.REMINDERS
                activeCalculator = CalculatorType.EMI_REMINDER
            }
            !openCalcId.isNullOrBlank() -> {
                val resolvedLaunchCalc = CalculatorType.resolveEnabledById(openCalcId)
                if (resolvedLaunchCalc != null) {
                    activeCalculator = null
                    when (resolvedLaunchCalc) {
                        CalculatorType.SIP -> selectedTab = AppNavTab.SIP_CALC
                        CalculatorType.FIRE_ENGINE -> selectedTab = AppNavTab.FIRE_CALC
                        CalculatorType.HOME_LOAN_EMI -> selectedTab = AppNavTab.LOAN_EMI
                        else -> activeCalculator = resolvedLaunchCalc
                    }
                }
            }
        }
    }

    val primaryTabs = remember {
        setOf(AppNavTab.HOME, AppNavTab.CALCULATORS, AppNavTab.CARD_MATCH, AppNavTab.LOAN_CARD_EXPLAINER)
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
            if (selectedTab in primaryTabs) {
                parentPrimaryTab = selectedTab
            }
            when (calc) {
                CalculatorType.SIP -> selectedTab = AppNavTab.SIP_CALC
                CalculatorType.FIRE_ENGINE -> selectedTab = AppNavTab.FIRE_CALC
                CalculatorType.HOME_LOAN_EMI -> selectedTab = AppNavTab.LOAN_EMI
                else -> activeCalculator = calc
            }
        }
    }

    val openMyMoney: (MyMoneySection) -> Unit = { section ->
        activeCalculator = null
        myMoneySection = section
        if (selectedTab in primaryTabs) {
            parentPrimaryTab = selectedTab
        }
        selectedTab = AppNavTab.MY_MONEY
    }

    val navigateToTab: (AppNavTab) -> Unit = { tab ->
        activeCalculator = null
        when (tab) {
            AppNavTab.SAVED -> openMyMoney(MyMoneySection.SAVED_PLANS)
            AppNavTab.HISTORY -> openMyMoney(MyMoneySection.HISTORY)
            AppNavTab.PROFILE -> openMyMoney(MyMoneySection.SETTINGS)
            else -> {
                if (selectedTab in primaryTabs && tab !in primaryTabs) {
                    parentPrimaryTab = selectedTab
                } else if (tab in primaryTabs) {
                    parentPrimaryTab = AppNavTab.HOME
                }
                if (tab == AppNavTab.MY_MONEY) {
                    myMoneySection = MyMoneySection.OVERVIEW
                }
                selectedTab = tab
            }
        }
        if (tab != AppNavTab.AI_ADVISOR) {
            pendingAiPrompt = null
        }
        if (tab != AppNavTab.GUIDES) {
            selectedGuideId = null
        }
        if (tab != AppNavTab.CALCULATORS) {
            activeCampaign = null
            activeCategoryFilter = null
            activeExploreCategory = null
        }
        if (tab != AppNavTab.LOAN_EMI) {
            pendingLoanEmiPrefill = null
        }
    }

    // Custom back handler navigation: calculator sheet -> parent primary tab -> Home
    BackHandler(enabled = activeCalculator != null || selectedTab != AppNavTab.HOME) {
        if (activeCalculator != null) {
            activeCalculator = null
        } else if (selectedTab !in primaryTabs) {
            val fallback = if (parentPrimaryTab in primaryTabs) parentPrimaryTab else AppNavTab.HOME
            selectedTab = fallback
        } else if (selectedTab != AppNavTab.HOME) {
            navigateToTab(AppNavTab.HOME)
        }
    }

    val appColorScheme = MaterialTheme.colorScheme
    val isDarkApp = LocalIsDarkTheme.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(appColorScheme.background)
    ) {
        val useNavigationRail = maxWidth >= 840.dp

        val openCalculatorsTab = {
            activeCalculator = null
            activeCampaign = null
            activeCategoryFilter = null
            activeExploreCategory = null
            selectedTab = AppNavTab.CALCULATORS
        }

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavigationRail) {
                val railColors = NavigationRailItemDefaults.colors(
                    selectedIconColor = appColorScheme.primary,
                    selectedTextColor = appColorScheme.primary,
                    indicatorColor = appColorScheme.primary.copy(alpha = if (isDarkApp) 0.22f else 0.14f),
                    unselectedIconColor = appColorScheme.onSurfaceVariant,
                    unselectedTextColor = appColorScheme.onSurfaceVariant
                )
                NavigationRail(
                    containerColor = appColorScheme.surface,
                    contentColor = appColorScheme.onSurface,
                    modifier = Modifier
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start)
                        )
                        .testTag("side_nav_rail")
                ) {
                    Spacer(modifier = Modifier.height(16.dp))
                    NavigationRailItem(
                        selected = selectedTab == AppNavTab.HOME,
                        onClick = { navigateToTab(AppNavTab.HOME) },
                        icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                        label = { Text("Home", fontSize = 11.sp, maxLines = 1) },
                        colors = railColors,
                        modifier = Modifier.testTag("nav_item_home")
                    )
                    NavigationRailItem(
                        selected = selectedTab == AppNavTab.CALCULATORS,
                        onClick = openCalculatorsTab,
                        icon = {
                            BadgedBox(
                                badge = {
                                    Badge(
                                        containerColor = if (isDarkApp) LimeAccentBrand else ElectricBlueButton,
                                        contentColor = if (isDarkApp) MidnightNavy else Color.White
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
                        label = { Text("Calculators", fontSize = 11.sp, maxLines = 1) },
                        colors = railColors,
                        modifier = Modifier.testTag("nav_item_calculators")
                    )
                    NavigationRailItem(
                        selected = selectedTab == AppNavTab.CARD_MATCH,
                        onClick = { navigateToTab(AppNavTab.CARD_MATCH) },
                        icon = { Icon(Icons.Default.CreditCard, contentDescription = "Card Compare") },
                        label = { Text("Card Compare", fontSize = 11.sp, maxLines = 1) },
                        colors = railColors,
                        modifier = Modifier.testTag("nav_item_card_compare")
                    )
                    NavigationRailItem(
                        selected = selectedTab == AppNavTab.LOAN_CARD_EXPLAINER,
                        onClick = { navigateToTab(AppNavTab.LOAN_CARD_EXPLAINER) },
                        icon = { Icon(Icons.Default.FindInPage, contentDescription = "Loan Explainer") },
                        label = { Text("Loan Explainer", fontSize = 11.sp, maxLines = 1) },
                        colors = railColors,
                        modifier = Modifier.testTag("nav_item_loan_explainer")
                    )
                }
                VerticalDivider(color = appColorScheme.outlineVariant, thickness = 1.dp)
            }

            Scaffold(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(appColorScheme.background),
                containerColor = appColorScheme.background,
                contentWindowInsets = if (selectedTab == AppNavTab.HOME) {
                    WindowInsets(0, 0, 0, 0)
                } else {
                    ScaffoldDefaults.contentWindowInsets
                },
                topBar = {
                    val isDarkNow = LocalIsDarkTheme.current
                    if (selectedTab != AppNavTab.HOME) {
                        TopNavBar(
                            selectedTab = selectedTab,
                            onTabSelected = navigateToTab,
                            onExploreCalculatorsClick = openCalculatorsTab,
                            onOpenCalculator = openCalculatorRoute,
                            onOpenSecuritySettings = {
                                showSecurityDialog = true
                            },
                            onOpenCloudAccount = {
                                showCloudSyncDialog = true
                            },
                            onOpenProfile = {
                                openMyMoney(MyMoneySection.SETTINGS)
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
                    if (!useNavigationRail) {
                        val navColors = NavigationBarItemDefaults.colors(
                            selectedIconColor = appColorScheme.primary,
                            selectedTextColor = appColorScheme.primary,
                            indicatorColor = appColorScheme.primary.copy(alpha = if (isDarkApp) 0.22f else 0.14f),
                            unselectedIconColor = appColorScheme.onSurfaceVariant,
                            unselectedTextColor = appColorScheme.onSurfaceVariant
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(appColorScheme.surface)
                        ) {
                            HorizontalDivider(color = appColorScheme.outlineVariant, thickness = 1.dp)
                            NavigationBar(
                                containerColor = appColorScheme.surface,
                                contentColor = appColorScheme.onSurface,
                                tonalElevation = 0.dp,
                                modifier = Modifier
                                    .windowInsetsPadding(WindowInsets.navigationBars)
                                    .testTag("bottom_nav_bar")
                            ) {
                                NavigationBarItem(
                                    selected = selectedTab == AppNavTab.HOME,
                                    onClick = { navigateToTab(AppNavTab.HOME) },
                                    icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                                    label = {
                                        Text(
                                            text = "Home",
                                            fontSize = 10.sp,
                                            lineHeight = 12.sp,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = navColors,
                                    modifier = Modifier.testTag("nav_item_home")
                                )

                                NavigationBarItem(
                                    selected = selectedTab == AppNavTab.CALCULATORS,
                                    onClick = openCalculatorsTab,
                                    icon = {
                                        BadgedBox(
                                            badge = {
                                                Badge(
                                                    containerColor = if (isDarkApp) LimeAccentBrand else ElectricBlueButton,
                                                    contentColor = if (isDarkApp) MidnightNavy else Color.White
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
                                    label = {
                                        Text(
                                            text = "Calculators",
                                            fontSize = 10.sp,
                                            lineHeight = 12.sp,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = navColors,
                                    modifier = Modifier.testTag("nav_item_calculators")
                                )

                                NavigationBarItem(
                                    selected = selectedTab == AppNavTab.CARD_MATCH,
                                    onClick = { navigateToTab(AppNavTab.CARD_MATCH) },
                                    icon = { Icon(Icons.Default.CreditCard, contentDescription = "Card Compare") },
                                    label = {
                                        Text(
                                            text = "Card Compare",
                                            fontSize = 10.sp,
                                            lineHeight = 12.sp,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = navColors,
                                    modifier = Modifier.testTag("nav_item_card_compare")
                                )

                                NavigationBarItem(
                                    selected = selectedTab == AppNavTab.LOAN_CARD_EXPLAINER,
                                    onClick = { navigateToTab(AppNavTab.LOAN_CARD_EXPLAINER) },
                                    icon = { Icon(Icons.Default.FindInPage, contentDescription = "Loan Explainer") },
                                    label = {
                                        Text(
                                            text = "Loan Explainer",
                                            fontSize = 10.sp,
                                            lineHeight = 12.sp,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = navColors,
                                    modifier = Modifier.testTag("nav_item_loan_explainer")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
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
                            activeExploreCategory = null
                            selectedTab = AppNavTab.CALCULATORS
                        },
                        onViewAllCategory = { category ->
                            activeCampaign = null
                            activeCategoryFilter = category
                            activeExploreCategory = null
                            selectedTab = AppNavTab.CALCULATORS
                        },
                        onOpenCategory = { exploreCategory ->
                            activeCampaign = null
                            activeCategoryFilter = null
                            activeExploreCategory = exploreCategory
                            selectedTab = AppNavTab.CALCULATORS
                        },
                        onOpenGuides = { guideId ->
                            navigateToTab(AppNavTab.GUIDES)
                            selectedGuideId = guideId
                        },
                        favoriteIds = favoriteIds,
                        onToggleFavorite = toggleFavorite,
                        onExploreCampaign = { campaign ->
                            activeCampaign = campaign
                            activeCategoryFilter = null
                            activeExploreCategory = null
                            selectedTab = AppNavTab.CALCULATORS
                        },
                        onOpenFavorites = { navigateToTab(AppNavTab.FAVORITES) },
                        onOpenRecent = { openMyMoney(MyMoneySection.HISTORY) },
                        onOpenSaved = { openMyMoney(MyMoneySection.SAVED_PLANS) },
                        onOpenGoals = { openMyMoney(MyMoneySection.GOALS) },
                        onOpenReminders = { navigateToTab(AppNavTab.REMINDERS) },
                        onOpenProfile = { openMyMoney(MyMoneySection.SETTINGS) },
                        onOpenSecuritySettings = { showSecurityDialog = true },
                        onOpenCloudAccount = { showCloudSyncDialog = true },
                        onOpenAiAdvisor = { navigateToTab(AppNavTab.AI_ADVISOR) },
                        onOpenAbout = { navigateToTab(AppNavTab.ABOUT) },
                        onOpenLoanCardExplainer = { navigateToTab(AppNavTab.LOAN_CARD_EXPLAINER) },
                        onOpenCardMatch = { navigateToTab(AppNavTab.CARD_MATCH) }
                    )
                }
                AppNavTab.MY_MONEY -> {
                    MyMoneyWorkspaceScreen(
                        initialSection = myMoneySection,
                        favoriteIds = favoriteIds,
                        themeMode = themeMode,
                        onSelectThemeMode = onThemeModeChange,
                        onOpenCalculator = openCalculatorRoute,
                        onNavigateToTab = navigateToTab,
                        onOpenCloudAccount = { showCloudSyncDialog = true },
                        onOpenSecuritySettings = { showSecurityDialog = true }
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
                        onNavigateBack = { navigateToTab(parentPrimaryTab) }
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
                        onNavigateBack = { navigateToTab(parentPrimaryTab) },
                        onOpenCalculator = openCalculatorRoute,
                        isPrimaryDestination = false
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
                AppNavTab.CARD_MATCH -> {
                    CardMatchScreen(
                        onNavigateHome = { navigateToTab(AppNavTab.HOME) }
                    )
                }
                AppNavTab.CALCULATORS -> {
                    CalculatorsScreen(
                        onSelectCalculator = openCalculatorRoute,
                        favoriteIds = favoriteIds,
                        onToggleFavorite = toggleFavorite,
                        initialCampaign = activeCampaign,
                        initialCategory = activeCategoryFilter,
                        initialSixCategory = activeExploreCategory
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
