package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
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
import com.example.data.local.AppDatabase
import com.example.data.local.entity.ReminderStatus
import com.example.data.repository.HistoryRepository
import com.example.data.repository.ReminderRepository
import com.example.data.repository.SavedCalculationPlanRepository
import com.example.data.repository.SavingsGoalRepository
import com.example.model.CalculatorType
import com.example.security.GoogleAuthManager
import com.example.ui.components.AppNavTab
import com.example.ui.components.NexzyStatusBanner
import com.example.ui.components.NexzyStatusTone
import com.example.ui.theme.*
import com.example.utils.CurrencyFormatter
import com.example.utils.ThemeMode
import com.google.firebase.auth.FirebaseAuth

enum class MyMoneySection(val label: String) {
    OVERVIEW("Overview"),
    SAVED_PLANS("Saved Plans"),
    GOALS("Goals"),
    HISTORY("History"),
    SETTINGS("Settings")
}

@Composable
fun MyMoneyWorkspaceScreen(
    initialSection: MyMoneySection = MyMoneySection.OVERVIEW,
    favoriteIds: Set<String> = emptySet(),
    themeMode: ThemeMode = ThemeMode.LIGHT,
    onSelectThemeMode: (ThemeMode) -> Unit = {},
    onOpenCalculator: (CalculatorType) -> Unit = {},
    onNavigateToTab: (AppNavTab) -> Unit = {},
    onOpenCloudAccount: () -> Unit = {},
    onOpenSecuritySettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedSection by remember(initialSection) { mutableStateOf(initialSection) }

    BackHandler(enabled = selectedSection != MyMoneySection.OVERVIEW) {
        selectedSection = MyMoneySection.OVERVIEW
    }

    val database = remember(context) { runCatching { AppDatabase.getInstance(context) }.getOrNull() }
    val historyRepository = remember(context) { runCatching { HistoryRepository.getInstance(context) }.getOrNull() }
    val savedPlanRepo = remember(database) {
        database?.let { SavedCalculationPlanRepository(it.savedCalculationPlanDao(), it.historyDao()) }
    }
    val savingsGoalRepo = remember(database) {
        database?.let { SavingsGoalRepository(it.savingsGoalDao(), it.goalContributionDao()) }
    }
    val reminderRepo = remember(context) { runCatching { ReminderRepository(context) }.getOrNull() }

    val historyEntries by (historyRepository?.allHistory?.collectAsState(initial = emptyList())
        ?: remember { mutableStateOf(emptyList()) })
    val savedPlans by (savedPlanRepo?.allPlans?.collectAsState(initial = emptyList())
        ?: remember { mutableStateOf(emptyList()) })
    val goals by (savingsGoalRepo?.allGoals?.collectAsState(initial = emptyList())
        ?: remember { mutableStateOf(emptyList()) })
    val totalSavedAmount by (savingsGoalRepo?.totalSavedAmount?.collectAsState(initial = 0.0)
        ?: remember { mutableStateOf(0.0) })
    val totalTargetAmount by (savingsGoalRepo?.totalTargetAmount?.collectAsState(initial = 0.0)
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

    val activeRemindersCount = remember(allReminders) {
        allReminders.count { it.status != ReminderStatus.PAID }
    }
    val enabledFavCount = remember(favoriteIds) {
        CalculatorType.enabledCalculators.count { favoriteIds.contains(it.id) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBg)
            .testTag("my_money_screen")
    ) {
        // Workspace Header + Sub-Section Selector
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(NavContainerBg)
                .padding(top = 12.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxWidth()
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MY MONEY WORKSPACE",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp
                    )
                    Text(
                        text = "Plans, Goals, History & Profile",
                        color = TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = { onNavigateToTab(AppNavTab.REMINDERS) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("my_money_reminders_icon")
                ) {
                    BadgedBox(
                        badge = {
                            if (activeRemindersCount > 0) {
                                Badge(
                                    containerColor = MaterialTheme.colorScheme.tertiary,
                                    contentColor = MaterialTheme.colorScheme.onTertiary
                                ) {
                                    Text("$activeRemindersCount", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Payment Reminders",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxWidth()
                    .align(Alignment.CenterHorizontally)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MyMoneySection.entries.forEach { section ->
                    val isSelected = selectedSection == section
                    val badgeCount = when (section) {
                        MyMoneySection.SAVED_PLANS -> savedPlans.size
                        MyMoneySection.GOALS -> goals.size
                        MyMoneySection.HISTORY -> historyEntries.size
                        else -> 0
                    }
                    Surface(
                        onClick = { selectedSection = section },
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else ChipUnselectedBg,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else ChipUnselectedBorder
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("my_money_subtab_${section.name.lowercase()}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = if (badgeCount > 0) "${section.label} ($badgeCount)" else section.label,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = DividerColor, thickness = 1.dp)
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (selectedSection) {
                MyMoneySection.OVERVIEW -> MyMoneyOverviewContent(
                    displayName = currentUser?.displayName ?: "Guest User",
                    isSignedIn = currentUser != null,
                    savedPlansCount = savedPlans.size,
                    goalsCount = goals.size,
                    totalSavedAmount = totalSavedAmount,
                    totalTargetAmount = totalTargetAmount,
                    historyCount = historyEntries.size,
                    favoritesCount = enabledFavCount,
                    activeRemindersCount = activeRemindersCount,
                    onSelectSection = { selectedSection = it },
                    onOpenCalculator = onOpenCalculator,
                    onNavigateToTab = onNavigateToTab
                )

                MyMoneySection.SAVED_PLANS -> SavedPlansView(
                    onOpenCalculator = onOpenCalculator,
                    modifier = Modifier.fillMaxSize()
                )

                MyMoneySection.GOALS -> MyMoneyGoalsTabContent(
                    goals = goals,
                    totalSavedAmount = totalSavedAmount,
                    totalTargetAmount = totalTargetAmount,
                    onOpenGoalTracker = { onOpenCalculator(CalculatorType.SAVINGS_GOAL_TRACKER) }
                )

                MyMoneySection.HISTORY -> HistoryScreen(
                    onNavigateBack = { selectedSection = MyMoneySection.OVERVIEW },
                    onOpenCalculator = onOpenCalculator,
                    isPrimaryDestination = false,
                    modifier = Modifier.fillMaxSize()
                )

                MyMoneySection.SETTINGS -> ProfileTabScreen(
                    themeMode = themeMode,
                    onSelectThemeMode = onSelectThemeMode,
                    onOpenCloudAccount = onOpenCloudAccount,
                    onOpenSecuritySettings = onOpenSecuritySettings,
                    onNavigateToTab = onNavigateToTab,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun MyMoneyOverviewContent(
    displayName: String,
    isSignedIn: Boolean,
    savedPlansCount: Int,
    goalsCount: Int,
    totalSavedAmount: Double,
    totalTargetAmount: Double,
    historyCount: Int,
    favoritesCount: Int,
    activeRemindersCount: Int,
    onSelectSection: (MyMoneySection) -> Unit,
    onOpenCalculator: (CalculatorType) -> Unit,
    onNavigateToTab: (AppNavTab) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("my_money_overview"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Live Persisted Progress Card (strictly real Room/Auth data — zero fabricated figures)
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = HeroMidnightNavy,
                border = BorderStroke(1.dp, HeroElectricBlue.copy(alpha = 0.42f)),
                shadowElevation = if (isDark) 0.dp else 4.dp,
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxWidth()
                    .testTag("my_money_summary_card")
            ) {
                Column(
                    modifier = Modifier
                        .background(HeroCardNavyGradient)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayName,
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isSignedIn) "Google Account synced • Encrypted local DB" else "Offline local workspace • Sign in optional",
                                color = HeroSoftBlue,
                                fontSize = 11.5.sp
                            )
                        }
                        AssistChip(
                            onClick = { onSelectSection(MyMoneySection.SETTINGS) },
                            label = { Text("Account", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.ManageAccounts,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = Color.White.copy(alpha = 0.12f),
                                labelColor = Color.White,
                                leadingIconContentColor = LimeAccentBrand
                            ),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MyMoneyMetricTile(
                            label = "Saved Plans",
                            value = "$savedPlansCount",
                            accent = LimeAccentBrand,
                            onClick = { onSelectSection(MyMoneySection.SAVED_PLANS) },
                            modifier = Modifier.weight(1f)
                        )
                        MyMoneyMetricTile(
                            label = "Goals",
                            value = "$goalsCount",
                            accent = ElectricBlueLight,
                            onClick = { onSelectSection(MyMoneySection.GOALS) },
                            modifier = Modifier.weight(1f)
                        )
                        MyMoneyMetricTile(
                            label = "History",
                            value = "$historyCount",
                            accent = GoldTertiaryDark,
                            onClick = { onSelectSection(MyMoneySection.HISTORY) },
                            modifier = Modifier.weight(1f)
                        )
                        MyMoneyMetricTile(
                            label = "Reminders",
                            value = "$activeRemindersCount",
                            accent = EmeraldSecondaryDark,
                            onClick = { onNavigateToTab(AppNavTab.REMINDERS) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (goalsCount > 0 && totalTargetAmount > 0.0) {
                        val progress = (totalSavedAmount / totalTargetAmount).toFloat().coerceIn(0f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Tracked Savings Goals Progress",
                                    color = HeroSoftBlue,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${CurrencyFormatter.formatInr(totalSavedAmount)} / ${CurrencyFormatter.formatInr(totalTargetAmount)}",
                                    style = FinancialFigureStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                    color = LimeAccentBrand
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                color = LimeAccentBrand,
                                trackColor = Color.White.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                    } else {
                        Text(
                            text = "No goals saved yet. Open Goal Tracker to set real ₹ targets and monitor milestones.",
                            color = HeroSoftBlue,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }
        }

        // 2. Planning & Financial Health Suite (launches real existing calculators)
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "PLANNING & WEALTH HEALTH",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                val planners = listOf(
                    CalculatorType.SAVINGS_GOAL_TRACKER to "Track real savings milestones",
                    CalculatorType.HEALTH_SCORE to "Evaluate your 5-pillar score",
                    CalculatorType.FIRE_ENGINE to "Lean, Standard & Fat FIRE",
                    CalculatorType.RETIREMENT to "Retirement corpus projection",
                    CalculatorType.LOAN_SWITCH to "Balance transfer optimizer",
                    CalculatorType.LOAN_PREPAYMENT to "Cut tenure & interest load"
                )
                planners.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { (calc, subtitle) ->
                            Surface(
                                onClick = { onOpenCalculator(calc) },
                                shape = RoundedCornerShape(14.dp),
                                color = DarkSurfaceElevated,
                                border = BorderStroke(1.dp, DividerColor),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 68.dp)
                                    .testTag("my_money_planner_${calc.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = calc.icon,
                                            contentDescription = null,
                                            tint = colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = calc.shortName,
                                            color = TextPrimary,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = subtitle,
                                            color = TextSecondary,
                                            fontSize = 10.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Workspace Tools & Resources (Reminders, Favorites, Guides, Explain Terms, AI Advisor, About)
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "TOOLS, ALERTS & GUIDANCE",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = DarkSurfaceElevated,
                    border = BorderStroke(1.dp, DividerColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        WorkspaceLinkRow(
                            icon = Icons.Default.Star,
                            tint = TextGold,
                            title = "Pinned Favorites ($favoritesCount)",
                            subtitle = "Quick access to your starred calculators",
                            testTag = "my_money_link_favorites",
                            onClick = { onNavigateToTab(AppNavTab.FAVORITES) }
                        )
                        HorizontalDivider(color = DividerColor)
                        WorkspaceLinkRow(
                            icon = Icons.Default.Notifications,
                            tint = EmeraldPrimary,
                            title = "EMI & SIP Reminders ($activeRemindersCount active)",
                            subtitle = "Automated payment schedules & alerts",
                            testTag = "my_money_link_reminders",
                            onClick = { onNavigateToTab(AppNavTab.REMINDERS) }
                        )
                        HorizontalDivider(color = DividerColor)
                        WorkspaceLinkRow(
                            icon = Icons.Default.FindInPage,
                            tint = colorScheme.primary,
                            title = "Explain Loan & Card Terms",
                            subtitle = "Check fees, GST, APR & hidden clauses before signing",
                            testTag = "my_money_link_explain_terms",
                            onClick = { onNavigateToTab(AppNavTab.LOAN_CARD_EXPLAINER) }
                        )
                        HorizontalDivider(color = DividerColor)
                        WorkspaceLinkRow(
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            tint = EmeraldPrimary,
                            title = "Financial Guides",
                            subtitle = "Curated Indian tax, SIP, EMI & FIRE playbooks",
                            testTag = "my_money_link_guides",
                            onClick = { onNavigateToTab(AppNavTab.GUIDES) }
                        )
                        HorizontalDivider(color = DividerColor)
                        WorkspaceLinkRow(
                            icon = Icons.Default.AutoAwesome,
                            tint = colorScheme.primary,
                            title = "AI Financial Advisor",
                            subtitle = "Ask Gemini about wealth planning & tax strategies",
                            testTag = "my_money_link_ai_advisor",
                            onClick = { onNavigateToTab(AppNavTab.AI_ADVISOR) }
                        )
                        HorizontalDivider(color = DividerColor)
                        WorkspaceLinkRow(
                            icon = Icons.Default.Info,
                            tint = TextSecondary,
                            title = "About NexzyMoney & Disclosures",
                            subtitle = "Privacy principles, statutory sources & licenses",
                            testTag = "my_money_link_about",
                            onClick = { onNavigateToTab(AppNavTab.ABOUT) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MyMoneyGoalsTabContent(
    goals: List<com.example.model.SavingsGoal>,
    totalSavedAmount: Double,
    totalTargetAmount: Double,
    onOpenGoalTracker: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("my_money_goals_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = DarkSurfaceElevated,
                border = BorderStroke(1.dp, GlassBorderEmerald),
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Savings Goals (${goals.size})",
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (goals.isEmpty()) {
                                "Create your first goal in the interactive Goal Tracker"
                            } else {
                                "${CurrencyFormatter.formatInr(totalSavedAmount)} saved of ${CurrencyFormatter.formatInr(totalTargetAmount)}"
                            },
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Button(
                        onClick = onOpenGoalTracker,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricBlueButton,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("my_money_open_goal_tracker")
                    ) {
                        Icon(Icons.Default.TrackChanges, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Manage Goals", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (goals.isEmpty()) {
            item {
                NexzyStatusBanner(
                    tone = NexzyStatusTone.EMPTY,
                    title = "No Savings Goals Yet",
                    message = "Set emergency fund, travel, home down payment, or wealth milestones and record real contributions offline.",
                    icon = Icons.Default.TrackChanges,
                    actionLabel = "Open Goal Tracker",
                    onActionClick = onOpenGoalTracker,
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .testTag("my_money_goals_empty_state")
                )
            }
        } else {
            items(goals, key = { it.id }) { goal ->
                val progress = if (goal.targetAmount > 0.0) {
                    (goal.currentSaved / goal.targetAmount).toFloat().coerceIn(0f, 1f)
                } else 0f
                Surface(
                    onClick = onOpenGoalTracker,
                    shape = RoundedCornerShape(14.dp),
                    color = DarkSurfaceElevated,
                    border = BorderStroke(1.dp, DividerColor),
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = goal.name,
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${(progress * 100).toInt()}%",
                                style = FinancialFigureStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.ExtraBold),
                                color = TextGreen
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                        Text(
                            text = "${CurrencyFormatter.formatInr(goal.currentSaved)} saved • Target ${CurrencyFormatter.formatInr(goal.targetAmount)}",
                            color = TextSecondary,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MyMoneyMetricTile(
    label: String,
    value: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        modifier = modifier.defaultMinSize(minHeight = 64.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = FinancialFigureStyle.copy(fontSize = 17.sp, fontWeight = FontWeight.ExtraBold),
                color = accent,
                maxLines = 1
            )
            Text(
                text = label,
                color = HeroSoftBlue,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WorkspaceLinkRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 58.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = TextSecondary,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = TextMuted,
            modifier = Modifier.size(16.dp)
        )
    }
}
