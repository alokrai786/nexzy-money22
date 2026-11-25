package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.local.entity.ReminderStatus
import com.example.data.repository.HistoryRepository
import com.example.data.repository.ReminderRepository
import com.example.data.repository.SavedCalculationPlanRepository
import com.example.data.repository.SavingsGoalRepository
import com.example.model.CalculatorCategory
import com.example.model.CalculatorType
import com.example.model.CampaignPack
import com.example.model.FinancialDashboardState
import com.example.model.HomeCalculatorCategory
import com.example.model.HomeCategoryAccent
import com.example.security.GoogleAuthManager
import com.example.ui.components.DailyFinancialInsights
import com.example.ui.components.GroupCard
import com.example.ui.components.HomeGroupGridTile
import com.example.ui.components.QuickAccessCalculatorsSection
import com.example.ui.components.resolveCategoryAccentColors
import com.example.ui.theme.*
import com.example.utils.CurrencyFormatter
import com.google.firebase.auth.FirebaseAuth
import java.util.Calendar

/**
 * Visual Home-screen grouping of all 45 calculators without altering
 * underlying [CalculatorType.category] or [CalculatorType.isGridCalculator].
 */
object HomeCalculatorGroups {
    val investingStocksAndGold: List<CalculatorType> = listOf(
        CalculatorType.SIP,
        CalculatorType.SWP,
        CalculatorType.STEP_UP_SIP,
        CalculatorType.CROREPATI_SIP,
        CalculatorType.STOCK_AVERAGE,
        CalculatorType.STOCK_PROFIT_LOSS,
        CalculatorType.STOCK_BROKERAGE,
        CalculatorType.DIVIDEND_INCOME,
        CalculatorType.LUMPSUM,
        CalculatorType.FD,
        CalculatorType.RD,
        CalculatorType.PPF,
        CalculatorType.EPF,
        CalculatorType.NPS,
        CalculatorType.NPS_VATSALYA,
        CalculatorType.CAGR,
        CalculatorType.SSY,
        CalculatorType.CURRENCY_CONVERTER,
        CalculatorType.GOLD_JEWELLERY,
        CalculatorType.GOLD_LOAN,
        CalculatorType.RULE_OF_72_114
    )

    val loansAndTaxes: List<CalculatorType> = listOf(
        CalculatorType.HOME_LOAN_EMI,
        CalculatorType.PERSONAL_LOAN,
        CalculatorType.CAR_LOAN,
        CalculatorType.LOAN_PREPAYMENT,
        CalculatorType.LOAN_SWITCH,
        CalculatorType.EMI_REMINDER,
        CalculatorType.INCOME_TAX,
        CalculatorType.HRA,
        CalculatorType.CAPITAL_GAINS,
        CalculatorType.CRYPTO_TAX,
        CalculatorType.GST,
        CalculatorType.DEBT_AVALANCHE_SNOWBALL
    )

    val fireAndIndependence: List<CalculatorType> = listOf(
        CalculatorType.FIRE_ENGINE,
        CalculatorType.RETIREMENT,
        CalculatorType.ONE_CRORE_GOAL,
        CalculatorType.SAVINGS_GOAL_TRACKER
    )

    val careerAndPlanning: List<CalculatorType> = listOf(
        CalculatorType.SALARY_HIKE,
        CalculatorType.JOB_OFFER_COMPARE,
        CalculatorType.HEALTH_SCORE,
        CalculatorType.CTC_INHAND,
        CalculatorType.GRATUITY,
        CalculatorType.BONUS,
        CalculatorType.RENT_VS_BUY,
        CalculatorType.SAVED_PLANS
    )

    val allHomeGroupedCalculators: List<CalculatorType> =
        investingStocksAndGold + loansAndTaxes + fireAndIndependence + careerAndPlanning

    fun visibleCalculators(group: List<CalculatorType>): List<CalculatorType> =
        group.filter { it.isReleaseEnabled }

    val allVisibleHomeCalculators: List<CalculatorType>
        get() = visibleCalculators(allHomeGroupedCalculators)
}

private fun CalculatorType.homeDisplayTitle(): String = when (this) {
    CalculatorType.ONE_CRORE_GOAL -> "₹1 Cr Goal"
    CalculatorType.SAVINGS_GOAL_TRACKER -> "Goal Tracker"
    CalculatorType.HOME_LOAN_EMI -> "Home EMI"
    CalculatorType.DEBT_AVALANCHE_SNOWBALL -> "Debt Snowball"
    else -> title
}

@Composable
fun HomeScreen(
    dashboardState: FinancialDashboardState,
    onDashboardStateChange: (FinancialDashboardState) -> Unit,
    onOpenCalculator: (CalculatorType) -> Unit,
    onViewAllCalculators: () -> Unit,
    onOpenGuides: (String?) -> Unit,
    favoriteIds: Set<String> = emptySet(),
    onToggleFavorite: (String) -> Unit = {},
    onExploreCampaign: (CampaignPack) -> Unit = {},
    onViewAllCategory: (CalculatorCategory?) -> Unit = { onViewAllCalculators() },
    onOpenFavorites: () -> Unit = {},
    onOpenRecent: () -> Unit = {},
    onOpenSaved: () -> Unit = {},
    onOpenGoals: () -> Unit = onOpenSaved,
    onOpenReminders: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onOpenSecuritySettings: () -> Unit = {},
    onOpenCloudAccount: () -> Unit = {},
    onOpenAiAdvisor: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onOpenLoanCardExplainer: () -> Unit = {},
    onOpenCardMatch: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var isSearchExpanded by remember { mutableStateOf(false) }
    var homeSearchQuery by remember { mutableStateOf("") }
    var recentSearches by remember { mutableStateOf<List<String>>(emptyList()) }
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val primaryAccent = colorScheme.primary
    val emeraldAccent = TextGreen

    // Real persisted data observers (strictly actual Room / Firebase Auth state — zero fabricated stats)
    val database = remember(context) { runCatching { AppDatabase.getInstance(context) }.getOrNull() }
    val historyRepo = remember(context) { runCatching { HistoryRepository.getInstance(context) }.getOrNull() }
    val plansRepo = remember(database) {
        database?.let { SavedCalculationPlanRepository(it.savedCalculationPlanDao(), it.historyDao()) }
    }
    val goalsRepo = remember(database) {
        database?.let { SavingsGoalRepository(it.savingsGoalDao(), it.goalContributionDao()) }
    }
    val reminderRepo = remember(context) { runCatching { ReminderRepository(context) }.getOrNull() }

    val historyEntries by (historyRepo?.allHistory?.collectAsState(initial = emptyList())
        ?: remember { mutableStateOf(emptyList()) })
    val savedPlans by (plansRepo?.allPlans?.collectAsState(initial = emptyList())
        ?: remember { mutableStateOf(emptyList()) })
    val goals by (goalsRepo?.allGoals?.collectAsState(initial = emptyList())
        ?: remember { mutableStateOf(emptyList()) })
    val totalSavedAmount by (goalsRepo?.totalSavedAmount?.collectAsState(initial = 0.0)
        ?: remember { mutableStateOf(0.0) })
    val totalTargetAmount by (goalsRepo?.totalTargetAmount?.collectAsState(initial = 0.0)
        ?: remember { mutableStateOf(0.0) })
    val allReminders by (reminderRepo?.allRemindersFlow?.collectAsState(initial = emptyList())
        ?: remember { mutableStateOf(emptyList()) })

    var currentUser by remember { mutableStateOf(runCatching { GoogleAuthManager.currentUser }.getOrNull()) }
    DisposableEffect(Unit) {
        val auth = runCatching { GoogleAuthManager.auth }.getOrNull()
        if (auth == null) {
            onDispose {}
        } else {
            val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                currentUser = firebaseAuth.currentUser
            }
            auth.addAuthStateListener(listener)
            onDispose { auth.removeAuthStateListener(listener) }
        }
    }

    val greetingSalutation = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
    }
    val firstName = remember(currentUser) {
        currentUser?.displayName
            ?.trim()
            ?.split(" ")
            ?.firstOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: "Money Explorer"
    }

    val recentUsedCalculators = remember(historyEntries) {
        historyEntries
            .mapNotNull { CalculatorType.resolveEnabledById(it.calculatorId) }
            .distinct()
            .take(4)
    }
    val activeRemindersCount = remember(allReminders) {
        allReminders.count { it.status != ReminderStatus.PAID }
    }

    val popularCalculators = remember {
        listOf(
            CalculatorType.SIP,
            CalculatorType.HOME_LOAN_EMI,
            CalculatorType.FIRE_ENGINE,
            CalculatorType.PPF,
            CalculatorType.STEP_UP_SIP,
            CalculatorType.CTC_INHAND
        ).filter { it.isReleaseEnabled }.take(5)
    }

    val searchResults = remember(homeSearchQuery) {
        val q = homeSearchQuery.trim()
        if (q.isEmpty()) emptyList()
        else {
            CalculatorType.enabledCalculators.filter { calc ->
                calc.title.contains(q, ignoreCase = true) ||
                    calc.homeDisplayTitle().contains(q, ignoreCase = true) ||
                    calc.shortDesc.contains(q, ignoreCase = true) ||
                    calc.category.title.contains(q, ignoreCase = true) ||
                    calc.toolsGroup.title.contains(q, ignoreCase = true) ||
                    calc.id.contains(q, ignoreCase = true)
            }
        }
    }
    val visibleFavoriteCount = remember(favoriteIds) {
        CalculatorType.enabledCalculators.count { favoriteIds.contains(it.id) }
    }
    val homeCategoryGroups = remember {
        CalculatorType.groupedForHome(includeDisabled = false)
    }
    val expandedCategories = remember {
        mutableStateMapOf<HomeCalculatorCategory, Boolean>()
    }

    fun collapseSearch() {
        isSearchExpanded = false
        homeSearchQuery = ""
        keyboardController?.hide()
        focusManager.clearFocus()
    }

    fun recordAndOpenCalculator(calc: CalculatorType) {
        val trimmed = homeSearchQuery.trim()
        if (trimmed.isNotEmpty()) {
            recentSearches = (listOf(trimmed) + recentSearches.filterNot { it.equals(trimmed, ignoreCase = true) }).take(5)
        }
        collapseSearch()
        onOpenCalculator(calc)
    }

    LaunchedEffect(isSearchExpanded) {
        if (isSearchExpanded) {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    BackHandler(enabled = isSearchExpanded) {
        collapseSearch()
    }

    val lazyListState = rememberLazyListState()
    val dailyInsight = remember { DailyFinancialInsights.insightForDayOfYear() }
    val showPinnedDivider by remember {
        derivedStateOf {
            lazyListState.firstVisibleItemIndex > 0 || lazyListState.firstVisibleItemScrollOffset > 8
        }
    }
    val topHeaderInsets = WindowInsets.statusBars
        .union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .testTag("home_screen")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ==============================================================
            // 1. COMPACT BRANDED HEADER WITH SAFE INSETS & ANIMATED SEARCH
            // ==============================================================
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(HeroMidnightNavy, HeroDeepNavy)
                        )
                    )
                    .windowInsetsPadding(topHeaderInsets),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .animateContentSize(animationSpec = tween(durationMillis = 250))
                ) {
                    val isCompactHeader = maxWidth < 380.dp
                    AnimatedContent(
                        targetState = isSearchExpanded,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(250)) togetherWith fadeOut(animationSpec = tween(200))
                        },
                        label = "home_header_search_transition"
                    ) { expanded ->
                        if (!expanded) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("home_compact_header"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.nexzy_logo),
                                        contentDescription = "NexzyMoney Logo",
                                        modifier = Modifier
                                            .size(if (isCompactHeader) 32.dp else 36.dp)
                                            .clip(CircleShape)
                                            .border(
                                                width = 1.5.dp,
                                                color = HeroElectricBlue.copy(alpha = 0.55f),
                                                shape = CircleShape
                                            ),
                                        contentScale = ContentScale.Crop
                                    )

                                    Spacer(modifier = Modifier.width(if (isCompactHeader) 8.dp else 10.dp))

                                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "NEXZY",
                                                color = Color.White,
                                                fontWeight = FontWeight.Black,
                                                fontSize = if (isCompactHeader) 14.5.sp else 16.sp,
                                                letterSpacing = 0.4.sp,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = "MONEY",
                                                color = HeroLimeAccent,
                                                fontWeight = FontWeight.Black,
                                                fontSize = if (isCompactHeader) 14.5.sp else 16.sp,
                                                letterSpacing = 0.4.sp,
                                                maxLines = 1
                                            )
                                        }
                                        Text(
                                            text = "$greetingSalutation, $firstName",
                                            color = HeroSoftBlue,
                                            fontSize = if (isCompactHeader) 10.5.sp else 11.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            lineHeight = 14.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.testTag("home_personalized_greeting")
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(0.dp)
                                ) {
                                    // Compact circular Search Icon Button (48dp touch target)
                                    IconButton(
                                        onClick = { isSearchExpanded = true },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("home_search_icon_button")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(NavyElevated)
                                                .border(1.dp, HeroElectricBlue.copy(alpha = 0.38f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Search,
                                                contentDescription = "Search calculators",
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = onOpenCloudAccount,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("home_cloud_sync_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CloudSync,
                                            contentDescription = "Cloud Sync & Account",
                                            tint = HeroLimeAccent,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = onOpenSecuritySettings,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("home_security_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Security,
                                            contentDescription = "Security Settings",
                                            tint = ElectricBlueLight,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = onOpenProfile,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("home_profile_button")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(NavyElevated)
                                                .border(1.dp, HeroElectricBlue.copy(alpha = 0.35f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Settings,
                                                contentDescription = "Profile & Settings",
                                                tint = Color.White,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            // Expanded full-width search bar overlaying the header row
                            OutlinedTextField(
                                value = homeSearchQuery,
                                onValueChange = { homeSearchQuery = it },
                                placeholder = {
                                    Text(
                                        text = "Search all ${CalculatorType.enabledCalculators.size} calculators (SIP, EMI, FIRE...)",
                                        color = HeroSoftBlue.copy(alpha = 0.78f),
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = {
                                    IconButton(
                                        onClick = { collapseSearch() },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("home_search_close_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Close search",
                                            tint = Color.White
                                        )
                                    }
                                },
                                trailingIcon = {
                                    if (homeSearchQuery.isNotEmpty()) {
                                        IconButton(
                                            onClick = { homeSearchQuery = "" },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("home_search_clear_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Clear,
                                                contentDescription = "Clear search",
                                                tint = HeroSoftBlue
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = HeroElectricBlue,
                                    unfocusedBorderColor = HeroElectricBlue.copy(alpha = 0.45f),
                                    focusedContainerColor = NavyElevated,
                                    unfocusedContainerColor = NavyElevated,
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    cursorColor = HeroLimeAccent
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester)
                                    .testTag("home_search_bar")
                            )
                        }
                    }
                }

                if (showPinnedDivider || isSearchExpanded) {
                    HorizontalDivider(
                        color = HeroElectricBlue.copy(alpha = 0.30f),
                        thickness = 1.dp
                    )
                }
            }

            // Main scrollable Home content
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("home_main_lazy_column"),
                    contentPadding = PaddingValues(top = 0.dp, bottom = 72.dp + navBottomPadding),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // ==============================================================
                    // 1.5 SEAMLESS COMPACT MIDNIGHT NAVY HERO HEADER
                    // ==============================================================
                    item(key = "home_hero_card") {
                        HomeCompactHeroBanner(
                            headline = "Make smarter money moves.",
                            brandTagline = "Calculate. Compare. Optimize. Grow.",
                            dailyInsight = dailyInsight,
                            toolCount = CalculatorType.enabledCalculators.size,
                            onExploreToolsClick = onViewAllCalculators,
                            onInsightClick = { onOpenGuides(null) },
                            isDark = isDark
                        )
                    }

                    // ==============================================================
                    // 2. QUICK ACCESS (FAVORITES, RECENT, EXPLAIN TERMS, REMINDERS)
                    // ==============================================================
                    item(key = "home_quick_access") {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                        ) {
                            QuickAccessCalculatorsSection(
                                onOpenFavorites = onOpenFavorites,
                                onOpenRecent = onOpenRecent,
                                onOpenSaved = onOpenSaved,
                                onOpenReminders = onOpenReminders,
                                onViewAllClick = { onViewAllCategory(null) },
                                favoritesCount = visibleFavoriteCount,
                                onOpenExplainTerms = onOpenLoanCardExplainer
                            )
                        }
                    }

                    // ==============================================================
                    // 3. FIRST GROUP CARD — FEATURED TOOLS (INCLUDES CARDMATCH SHORTCUT)
                    // ==============================================================
                    item(key = "home_group_featured_tools") {
                        FeaturedToolsGroupCard(
                            favoriteIds = favoriteIds,
                            onOpenLoanCardExplainer = onOpenLoanCardExplainer,
                            onOpenCardMatch = onOpenCardMatch,
                            onOpenCalculator = onOpenCalculator,
                            onToggleFavorite = onToggleFavorite,
                            isDark = isDark
                        )
                    }

                    // ==============================================================
                    // 3.6 RECENTLY USED CALCULATORS & GOALS/PLANS SNAPSHOT (REAL DATA)
                    // ==============================================================
                    item(key = "home_recent_calculators_section") {
                        HomeRecentAndPopularStrip(
                            recentCalculators = recentUsedCalculators,
                            popularCalculators = popularCalculators,
                            onOpenCalculator = onOpenCalculator,
                            onOpenHistory = onOpenRecent
                        )
                    }

                    item(key = "home_goals_plans_snapshot") {
                        HomeGoalsAndPlansSnapshotCard(
                            savedPlansCount = savedPlans.size,
                            goalsCount = goals.size,
                            totalSavedAmount = totalSavedAmount,
                            totalTargetAmount = totalTargetAmount,
                            activeRemindersCount = activeRemindersCount,
                            onOpenMyMoney = onOpenGoals,
                            onOpenSavedPlans = onOpenSaved
                        )
                    }

                    // ==============================================================
                    // 4. REGISTRY-DRIVEN CALCULATOR CATEGORY GROUP CARDS
                    // ==============================================================
                    items(
                        items = homeCategoryGroups,
                        key = { (category, _) -> "home_group_${category.name}" }
                    ) { (category, calculators) ->
                        val isExpanded = expandedCategories[category] == true
                        GroupCard(
                            title = category.title,
                            calculators = calculators,
                            subtitle = category.subtitle,
                            accent = category.accent,
                            isExpanded = isExpanded,
                            onToggleExpand = {
                                expandedCategories[category] = !isExpanded
                            },
                            favoriteIds = favoriteIds,
                            onCalculatorClick = onOpenCalculator,
                            onToggleFavorite = onToggleFavorite,
                            cardTestTag = "home_group_card_${category.name}",
                            expandTestTag = "home_group_expand_${category.name}",
                            isDark = isDark
                        )
                    }

                    // ==============================================================
                    // 5. COMPACT RESOURCES & MINIMAL FOOTER (GUIDES, AI ADVISOR, ABOUT)
                    // ==============================================================
                    item(key = "home_utility_chips") {
                        Row(
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HomeUtilityChip(
                                label = "Guides",
                                icon = Icons.AutoMirrored.Filled.MenuBook,
                                tint = emeraldAccent,
                                testTag = "home_guides_shortcut",
                                onClick = { onOpenGuides(null) },
                                modifier = Modifier.weight(1f)
                            )
                            HomeUtilityChip(
                                label = "Ask AI",
                                icon = Icons.Default.AutoAwesome,
                                tint = primaryAccent,
                                testTag = "home_ai_advisor_shortcut",
                                onClick = onOpenAiAdvisor,
                                modifier = Modifier.weight(1f)
                            )
                            HomeUtilityChip(
                                label = "About",
                                icon = Icons.Default.Info,
                                tint = colorScheme.onSurfaceVariant,
                                testTag = "home_about_shortcut",
                                onClick = onOpenAbout,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item(key = "home_footer") {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "NexzyMoney • Your Personal Money Intelligence Companion",
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Calculate. Compare. Optimize. Grow • ${CalculatorType.enabledCalculators.size} Tools",
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 10.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // Floating Search Dropdown Overlay + Tap-Outside Scrim (no blur, lightweight for low-end phones)
                if (isSearchExpanded) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(colorScheme.scrim.copy(alpha = 0.42f))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { collapseSearch() }
                                )
                                .semantics { contentDescription = "Dismiss search" }
                                .testTag("home_search_outside_scrim")
                        )

                        Surface(
                            shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
                            color = colorScheme.surface,
                            shadowElevation = 8.dp,
                            tonalElevation = 4.dp,
                            border = BorderStroke(1.dp, colorScheme.outlineVariant),
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .heightIn(max = 420.dp)
                                .animateContentSize(animationSpec = tween(250))
                                .pointerInput(Unit) { detectTapGestures {} }
                                .testTag("home_search_results_panel")
                        ) {
                            HomeSearchResultsPanel(
                                query = homeSearchQuery,
                                searchResults = searchResults,
                                recentSearches = recentSearches,
                                popularCalculators = popularCalculators,
                                onSelectCalculator = { recordAndOpenCalculator(it) },
                                onSelectRecentOrHint = { homeSearchQuery = it }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeSearchResultsPanel(
    query: String,
    searchResults: List<CalculatorType>,
    recentSearches: List<String>,
    popularCalculators: List<CalculatorType>,
    onSelectCalculator: (CalculatorType) -> Unit,
    onSelectRecentOrHint: (String) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val trimmed = query.trim()

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (trimmed.isEmpty()) {
            if (recentSearches.isNotEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                            .testTag("home_search_recent_section"),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "RECENT SEARCHES",
                            color = colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(recentSearches) { recent ->
                                AssistChip(
                                    onClick = { onSelectRecentOrHint(recent) },
                                    label = {
                                        Text(
                                            text = recent,
                                            color = colorScheme.onSurface,
                                            fontSize = 12.sp
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.History,
                                            contentDescription = null,
                                            tint = colorScheme.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    },
                                    modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "POPULAR CALCULATORS",
                    color = colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    modifier = Modifier
                        .padding(top = 2.dp, bottom = 2.dp)
                        .testTag("home_search_popular_section")
                )
            }

            items(popularCalculators, key = { "pop_${it.id}" }) { calc ->
                SearchCalculatorListRow(
                    calculator = calc,
                    onClick = { onSelectCalculator(calc) }
                )
            }
        } else if (searchResults.isNotEmpty()) {
            item {
                Text(
                    text = "${searchResults.size} MATCHING CALCULATOR${if (searchResults.size == 1) "" else "S"}",
                    color = colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }

            items(searchResults, key = { "res_${it.id}" }) { calc ->
                SearchCalculatorListRow(
                    calculator = calc,
                    onClick = { onSelectCalculator(calc) }
                )
            }
        } else {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp, horizontal = 8.dp)
                        .testTag("home_search_empty_state"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SearchOff,
                        contentDescription = null,
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = "No calculator found",
                        color = colorScheme.onSurface,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Try searching for \"EMI\", \"SIP\" or \"tax\"",
                        color = colorScheme.onSurfaceVariant,
                        fontSize = 12.5.sp,
                        textAlign = TextAlign.Center
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        listOf("EMI", "SIP", "tax").forEach { hint ->
                            AssistChip(
                                onClick = { onSelectRecentOrHint(hint) },
                                label = { Text(hint, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                                modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchCalculatorListRow(
    calculator: CalculatorType,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .semantics {
                contentDescription = "${calculator.title}, ${calculator.category.title}"
            }
            .testTag("home_search_result_${calculator.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = calculator.icon,
                    contentDescription = null,
                    tint = colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = calculator.title,
                    color = colorScheme.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = calculator.category.title,
                    color = colorScheme.onSurfaceVariant,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun HomeUtilityChip(
    label: String,
    icon: ImageVector,
    tint: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = colorScheme.surface,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
        shadowElevation = 1.dp,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                color = colorScheme.onSurface,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class FeaturedToolTileSpec(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val accent: HomeCategoryAccent,
    val badgeText: String? = null,
    val isFavorite: Boolean = false,
    val testTag: String,
    val onClick: () -> Unit,
    val onLongClick: (() -> Unit)? = null
)

@Composable
private fun FeaturedToolsGroupCard(
    favoriteIds: Set<String>,
    onOpenLoanCardExplainer: () -> Unit,
    onOpenCardMatch: () -> Unit,
    onOpenCalculator: (CalculatorType) -> Unit,
    onToggleFavorite: (String) -> Unit,
    isDark: Boolean
) {
    val colorScheme = MaterialTheme.colorScheme
    val featuredTiles = listOf(
        FeaturedToolTileSpec(
            id = "explain_loan_card_terms",
            label = "Explain Loan / Card Terms",
            icon = Icons.Default.FindInPage,
            accent = HomeCategoryAccent.PRIMARY,
            badgeText = "NEW",
            testTag = "home_featured_tile_explain_terms",
            onClick = onOpenLoanCardExplainer
        ),
        FeaturedToolTileSpec(
            id = "nexzy_card_match",
            label = "CardMatch",
            icon = Icons.Default.CreditCard,
            accent = HomeCategoryAccent.PRIMARY,
            badgeText = "NEW",
            testTag = "home_featured_tile_card_match",
            onClick = onOpenCardMatch
        ),
        FeaturedToolTileSpec(
            id = CalculatorType.FIRE_ENGINE.id,
            label = "FIRE Number",
            icon = CalculatorType.FIRE_ENGINE.icon,
            accent = HomeCategoryAccent.SECONDARY,
            isFavorite = favoriteIds.contains(CalculatorType.FIRE_ENGINE.id),
            testTag = "home_featured_tile_fire_engine",
            onClick = { onOpenCalculator(CalculatorType.FIRE_ENGINE) },
            onLongClick = { onToggleFavorite(CalculatorType.FIRE_ENGINE.id) }
        ),
        FeaturedToolTileSpec(
            id = CalculatorType.DEBT_AVALANCHE_SNOWBALL.id,
            label = "Debt Snowball",
            icon = CalculatorType.DEBT_AVALANCHE_SNOWBALL.icon,
            accent = HomeCategoryAccent.TERTIARY,
            isFavorite = favoriteIds.contains(CalculatorType.DEBT_AVALANCHE_SNOWBALL.id),
            testTag = "home_featured_tile_debt_snowball",
            onClick = { onOpenCalculator(CalculatorType.DEBT_AVALANCHE_SNOWBALL) },
            onLongClick = { onToggleFavorite(CalculatorType.DEBT_AVALANCHE_SNOWBALL.id) }
        )
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.surface,
        shadowElevation = 2.dp,
        tonalElevation = if (isDark) 1.dp else 0.dp,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("home_group_card_featured_tools")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Featured Tools",
                    color = colorScheme.onSurface,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Credit card finder, terms explainer & planning shortcuts",
                    color = colorScheme.onSurfaceVariant,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                featuredTiles.forEach { tile ->
                    val (iconTint, containerBg) = resolveCategoryAccentColors(tile.accent, isDark)
                    HomeGroupGridTile(
                        label = tile.label,
                        icon = tile.icon,
                        iconTint = iconTint,
                        containerBg = containerBg,
                        badgeText = tile.badgeText,
                        isFavorite = tile.isFavorite,
                        testTag = tile.testTag,
                        onClick = tile.onClick,
                        onLongClick = tile.onLongClick,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeRecentAndPopularStrip(
    recentCalculators: List<CalculatorType>,
    popularCalculators: List<CalculatorType>,
    onOpenCalculator: (CalculatorType) -> Unit,
    onOpenHistory: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val hasHistory = recentCalculators.isNotEmpty()
    val itemsToShow = if (hasHistory) recentCalculators else popularCalculators

    Column(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("home_recent_calculators_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (hasHistory) "RECENTLY USED" else "POPULAR CALCULATORS",
                color = colorScheme.onSurfaceVariant,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.7.sp
            )
            TextButton(
                onClick = onOpenHistory,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier.defaultMinSize(minHeight = 44.dp)
            ) {
                Text(
                    text = if (hasHistory) "Full History" else "My History",
                    color = colorScheme.primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(itemsToShow, key = { "recent_strip_${it.id}" }) { calc ->
                Surface(
                    onClick = { onOpenCalculator(calc) },
                    shape = RoundedCornerShape(14.dp),
                    color = colorScheme.surface,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("home_recent_chip_${calc.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = calc.icon,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = calc.shortName,
                            color = colorScheme.onSurface,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeGoalsAndPlansSnapshotCard(
    savedPlansCount: Int,
    goalsCount: Int,
    totalSavedAmount: Double,
    totalTargetAmount: Double,
    activeRemindersCount: Int,
    onOpenMyMoney: () -> Unit,
    onOpenSavedPlans: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colorScheme.surface,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
        shadowElevation = if (isDark) 2.dp else 1.dp,
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("home_goals_plans_snapshot")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBalanceWallet,
                            contentDescription = null,
                            tint = colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Saved Goals & Plans",
                            color = colorScheme.onSurface,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "$goalsCount goals • $savedPlansCount saved plans • $activeRemindersCount reminders",
                            color = colorScheme.onSurfaceVariant,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                TextButton(
                    onClick = onOpenMyMoney,
                    modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                ) {
                    Text(
                        text = "My Money",
                        color = colorScheme.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (goalsCount > 0 && totalTargetAmount > 0.0) {
                val progress = (totalSavedAmount / totalTargetAmount).toFloat().coerceIn(0f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Total Goal Progress",
                            color = colorScheme.onSurfaceVariant,
                            fontSize = 11.5.sp
                        )
                        Text(
                            text = "${CurrencyFormatter.formatInr(totalSavedAmount)} / ${CurrencyFormatter.formatInr(totalTargetAmount)}",
                            style = FinancialFigureStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                            color = TextLimeHighlight
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        color = if (isDark) LimeAccentBrand else colorScheme.primary,
                        trackColor = colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (savedPlansCount > 0) {
                            "Review or compare your $savedPlansCount saved financial plans offline."
                        } else {
                            "Save a calculation scenario or track a savings goal to view live progress here."
                        },
                        color = colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    OutlinedButton(
                        onClick = onOpenSavedPlans,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                    ) {
                        Text("Plans", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeCompactHeroBanner(
    headline: String,
    brandTagline: String,
    dailyInsight: String,
    toolCount: Int,
    onExploreToolsClick: () -> Unit,
    onInsightClick: () -> Unit,
    isDark: Boolean
) {
    val heroShape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)

    Surface(
        shape = heroShape,
        color = HeroDeepNavy,
        shadowElevation = if (isDark) 0.dp else 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isDark) {
                    Modifier.border(
                        width = 1.dp,
                        color = HeroElectricBlue.copy(alpha = 0.24f),
                        shape = heroShape
                    )
                } else {
                    Modifier
                }
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(HeroDeepNavy, HeroRoyalBlue)
                    )
                )
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                HeroElectricBlue.copy(alpha = 0.26f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.90f, size.height * 0.16f),
                            radius = size.maxDimension * 0.50f
                        ),
                        radius = size.maxDimension * 0.50f,
                        center = Offset(size.width * 0.90f, size.height * 0.16f)
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 14.dp)
                    .testTag("home_hero_card"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Hero Headline + Tagline + Primary Tools CTA
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = headline,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 20.sp,
                                lineHeight = 25.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.3).sp
                            ),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("home_hero_headline")
                        )
                        Text(
                            text = brandTagline,
                            color = HeroSoftBlue,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("home_hero_supporting_text")
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(
                                role = Role.Button,
                                onClick = onExploreToolsClick
                            )
                            .semantics {
                                role = Role.Button
                                contentDescription = "Open all $toolCount calculators"
                            }
                            .testTag("home_hero_cta"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(ElectricBlueButton)
                                .border(
                                    width = 1.dp,
                                    color = Color.White.copy(alpha = 0.24f),
                                    shape = RoundedCornerShape(999.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "Open Tools",
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = HeroLimeAccent,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                // Compact Daily Financial Insight capsule
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(HeroMidnightNavy.copy(alpha = 0.72f))
                        .border(
                            width = 1.dp,
                            color = HeroElectricBlue.copy(alpha = 0.36f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable(
                            role = Role.Button,
                            onClick = onInsightClick
                        )
                        .semantics {
                            contentDescription = "Daily financial insight: $dailyInsight"
                        }
                        .padding(horizontal = 11.dp, vertical = 8.dp)
                        .testTag("home_hero_insight_box"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(HeroLimeAccent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = null,
                            tint = HeroLimeAccent,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = "DAILY FINANCIAL INSIGHT",
                            color = HeroLimeAccent,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp,
                            maxLines = 1
                        )
                        Text(
                            text = dailyInsight,
                            color = Color.White,
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("home_hero_insight_text")
                        )
                    }

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = HeroSoftBlue,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

