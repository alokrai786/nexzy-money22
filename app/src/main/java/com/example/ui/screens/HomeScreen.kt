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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CalculatorCategory
import com.example.model.CalculatorType
import com.example.model.CampaignPack
import com.example.model.FinancialDashboardState
import com.example.ui.components.QuickAccessCalculatorsSection
import com.example.ui.theme.*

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
    onOpenReminders: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onOpenSecuritySettings: () -> Unit = {},
    onOpenCloudAccount: () -> Unit = {},
    onOpenAiAdvisor: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onOpenLoanCardExplainer: () -> Unit = {},
    modifier: Modifier = Modifier
) {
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

    val popularCalculators = remember {
        listOf(
            CalculatorType.SIP,
            CalculatorType.HOME_LOAN_EMI,
            CalculatorType.INCOME_TAX,
            CalculatorType.FIRE_ENGINE,
            CalculatorType.PPF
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
                    calc.id.contains(q, ignoreCase = true)
            }
        }
    }
    val visibleFavoriteCount = remember(favoriteIds) {
        CalculatorType.enabledCalculators.count { favoriteIds.contains(it.id) }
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
            // 1. COMPACT NEXZYMONEY HEADER WITH COLLAPSIBLE ANIMATED SEARCH
            // ==============================================================
            Box(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .animateContentSize(animationSpec = tween(durationMillis = 250))
            ) {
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
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, GlassBorderEmerald, CircleShape),
                                    contentScale = ContentScale.Crop
                                )

                                Spacer(modifier = Modifier.width(8.dp))

                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "NEXZY",
                                            color = colorScheme.onBackground,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 17.sp,
                                            letterSpacing = 0.4.sp,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "MONEY",
                                            color = emeraldAccent,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 17.sp,
                                            letterSpacing = 0.4.sp,
                                            maxLines = 1
                                        )
                                    }
                                    Text(
                                        text = "Your money decisions, simplified.",
                                        color = colorScheme.onSurfaceVariant,
                                        fontSize = 11.sp,
                                        lineHeight = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(0.dp)
                            ) {
                                // Compact circular Search Icon Button (48dp touch target, before existing icons)
                                IconButton(
                                    onClick = { isSearchExpanded = true },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("home_search_icon_button")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(colorScheme.surfaceVariant)
                                            .border(1.dp, colorScheme.outlineVariant, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = "Search calculators",
                                            tint = colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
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
                                        tint = emeraldAccent,
                                        modifier = Modifier.size(20.dp)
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
                                        tint = primaryAccent,
                                        modifier = Modifier.size(20.dp)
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
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(colorScheme.surfaceVariant)
                                            .border(1.dp, colorScheme.outlineVariant, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Settings,
                                            contentDescription = "Profile & Settings",
                                            tint = colorScheme.onSurface,
                                            modifier = Modifier.size(18.dp)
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
                                    color = colorScheme.onSurfaceVariant,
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
                                        tint = colorScheme.onSurface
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
                                            tint = colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colorScheme.primary,
                                unfocusedBorderColor = colorScheme.outlineVariant,
                                focusedContainerColor = colorScheme.surface,
                                unfocusedContainerColor = colorScheme.surface,
                                focusedTextColor = colorScheme.onSurface,
                                unfocusedTextColor = colorScheme.onSurface,
                                cursorColor = colorScheme.primary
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

            // Main scrollable Home content (reclaimed vertical space brings Quick Access & Featured Tools above the fold)
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 72.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // ==============================================================
                    // 2. QUICK ACCESS (FAVORITES, RECENT, EXPLAIN TERMS, REMINDERS)
                    // ==============================================================
                    item {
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
                    // 3. FEATURED TOOLS (INDIGO-VIOLET GRADIENT CARDS + EMERALD CTA)
                    // ==============================================================
                    item {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "FEATURED TOOLS",
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp
                            )

                            FeaturedHomeShortcutCard(
                                tag = "AI TERMS EXPLAINER",
                                badgeText = "NEW",
                                title = "Explain My Loan / Card Terms",
                                subtitle = "Upload a loan agreement or credit card MITC in English, Hindi, Bengali or Marathi to spot fees & red flags.",
                                icon = Icons.Default.FindInPage,
                                testTag = "home_explain_loan_card_terms_card",
                                onClick = onOpenLoanCardExplainer
                            )

                            FeaturedHomeShortcutCard(
                                tag = "FIRE NUMBER CALCULATOR",
                                title = "Plan Your Financial Freedom",
                                subtitle = "Find your FIRE number and track your journey to financial independence.",
                                icon = Icons.Default.Whatshot,
                                testTag = "featured_fire_shortcut_card",
                                onClick = { onOpenCalculator(CalculatorType.FIRE_ENGINE) }
                            )

                            FeaturedHomeShortcutCard(
                                tag = "DEBT SNOWBALL CALCULATOR",
                                title = "Become Debt-Free Faster",
                                subtitle = "Compare repayment strategies and plan your debt-free journey.",
                                icon = Icons.Default.PriceCheck,
                                testTag = "featured_debt_snowball_shortcut_card",
                                onClick = { onOpenCalculator(CalculatorType.DEBT_AVALANCHE_SNOWBALL) }
                            )
                        }
                    }

                    // ==============================================================
                    // 4. SECTION 1 — INVESTING, STOCKS & GOLD (4-COLUMN GRID)
                    // ==============================================================
                    item {
                        HomeCategoryGridSection(
                            title = "INVESTING, STOCKS & GOLD",
                            subtitle = "Wealth, equity, P&L, brokerage, dividends & gold",
                            calculators = HomeCalculatorGroups.visibleCalculators(HomeCalculatorGroups.investingStocksAndGold),
                            accentColor = emeraldAccent,
                            favoriteIds = favoriteIds,
                            onCalculatorClick = onOpenCalculator,
                            onViewAllClick = { onViewAllCategory(CalculatorCategory.INVESTING) },
                            sectionTestTag = "home_section_investing_gold",
                            viewAllTestTag = "view_all_investing_gold",
                            isDark = isDark
                        )
                    }

                    // ==============================================================
                    // 5. SECTION 2 — LOANS & TAXES (4-COLUMN GRID)
                    // ==============================================================
                    item {
                        HomeCategoryGridSection(
                            title = "LOANS & TAXES",
                            subtitle = "EMI, prepay, balance transfer, tax & debt payoff",
                            calculators = HomeCalculatorGroups.visibleCalculators(HomeCalculatorGroups.loansAndTaxes),
                            accentColor = primaryAccent,
                            favoriteIds = favoriteIds,
                            onCalculatorClick = onOpenCalculator,
                            onViewAllClick = { onViewAllCategory(CalculatorCategory.LOANS_TAX) },
                            sectionTestTag = "home_section_loans_taxes",
                            viewAllTestTag = "view_all_loans_taxes",
                            isDark = isDark
                        )
                    }

                    // ==============================================================
                    // 6. SECTION 3 — FIRE & FINANCIAL INDEPENDENCE (FEATURED + GRID)
                    // ==============================================================
                    item {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .testTag("home_section_fire_independence"),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SectionHeaderRow(
                                title = "FIRE & FINANCIAL INDEPENDENCE",
                                subtitle = "Early retirement corpus, ₹1 Cr roadmap & goal tracking",
                                accentColor = primaryAccent,
                                onViewAllClick = { onViewAllCategory(CalculatorCategory.CAREER_GOALS) },
                                viewAllTestTag = "view_all_fire_independence",
                                isDark = isDark
                            )

                            // Prominent FIRE discovery card inside the FIRE & Financial Independence section
                            Surface(
                                onClick = { onOpenCalculator(CalculatorType.FIRE_ENGINE) },
                                shape = RoundedCornerShape(16.dp),
                                color = colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("section_fire_featured_card")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(FeaturedCardGradient),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Whatshot,
                                            contentDescription = "FIRE Calculator",
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "FIRE Calculator • Lean, Standard & Fat FIRE",
                                            color = colorScheme.onPrimaryContainer,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Calculate Early Retirement Target",
                                            color = colorScheme.onPrimaryContainer,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = "Safe withdrawal rate & years to financial independence",
                                            color = colorScheme.onSurfaceVariant,
                                            fontSize = 11.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "Open FIRE Calculator",
                                        tint = emeraldAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            FourColumnCalculatorGrid(
                                calculators = HomeCalculatorGroups.visibleCalculators(HomeCalculatorGroups.fireAndIndependence),
                                accentColor = primaryAccent,
                                favoriteIds = favoriteIds,
                                onCalculatorClick = onOpenCalculator,
                                isDark = isDark
                            )
                        }
                    }

                    // ==============================================================
                    // 7. SECTION 4 — CAREER & PLANNING (4-COLUMN GRID)
                    // ==============================================================
                    item {
                        HomeCategoryGridSection(
                            title = "CAREER & PLANNING",
                            subtitle = "Salary, hikes, offers, gratuity, bonus, rent & saved plans",
                            calculators = HomeCalculatorGroups.visibleCalculators(HomeCalculatorGroups.careerAndPlanning),
                            accentColor = emeraldAccent,
                            favoriteIds = favoriteIds,
                            onCalculatorClick = onOpenCalculator,
                            onViewAllClick = { onViewAllCategory(CalculatorCategory.CAREER_GOALS) },
                            sectionTestTag = "home_section_career_planning",
                            viewAllTestTag = "view_all_career_planning",
                            isDark = isDark
                        )
                    }

                    // ==============================================================
                    // 8. COMPACT RESOURCES & MINIMAL FOOTER (GUIDES, AI ADVISOR, ABOUT)
                    // ==============================================================
                    item {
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

                    item {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "NexzyMoney • ${CalculatorType.enabledCalculators.size} Financial Calculators",
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Client-side Privacy • Light & Dark Ready • India Tax & Wealth Suite",
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 10.sp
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
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = DarkSurfaceElevated,
        border = BorderStroke(1.dp, DividerColor),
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
                color = TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FeaturedHomeShortcutCard(
    tag: String,
    title: String,
    subtitle: String,
    icon: ImageVector,
    testTag: String,
    badgeText: String? = null,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 80.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(FeaturedCardGradient)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.16f))
                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = tag,
                        color = GoldTertiaryDark,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.7.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (badgeText != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = colorScheme.tertiary
                        ) {
                            Text(
                                text = badgeText,
                                color = colorScheme.onTertiary,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Primary emerald-gradient CTA pill
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(PrimaryCtaEmeraldGradient),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Open $title",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun HomeCategoryGridSection(
    title: String,
    subtitle: String,
    calculators: List<CalculatorType>,
    accentColor: Color,
    favoriteIds: Set<String>,
    onCalculatorClick: (CalculatorType) -> Unit,
    onViewAllClick: () -> Unit,
    sectionTestTag: String,
    viewAllTestTag: String,
    isDark: Boolean
) {
    Column(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag(sectionTestTag),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SectionHeaderRow(
            title = title,
            subtitle = subtitle,
            accentColor = accentColor,
            onViewAllClick = onViewAllClick,
            viewAllTestTag = viewAllTestTag,
            isDark = isDark
        )

        FourColumnCalculatorGrid(
            calculators = calculators,
            accentColor = accentColor,
            favoriteIds = favoriteIds,
            onCalculatorClick = onCalculatorClick,
            isDark = isDark
        )
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    subtitle: String,
    accentColor: Color,
    onViewAllClick: () -> Unit,
    viewAllTestTag: String,
    isDark: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.6.sp
            )
            Text(
                text = subtitle,
                color = TextSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        TextButton(
            onClick = onViewAllClick,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
            modifier = Modifier.testTag(viewAllTestTag)
        ) {
            Text(
                text = "View All",
                color = accentColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(3.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "View all $title",
                tint = accentColor,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
private fun FourColumnCalculatorGrid(
    calculators: List<CalculatorType>,
    accentColor: Color,
    favoriteIds: Set<String>,
    onCalculatorClick: (CalculatorType) -> Unit,
    isDark: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        calculators.chunked(4).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { calc ->
                    val isFav = favoriteIds.contains(calc.id)
                    val isGold = calc.category == CalculatorCategory.GOLD
                    val tileTint = if (isGold) TextGold else accentColor

                    Surface(
                        onClick = { onCalculatorClick(calc) },
                        shape = RoundedCornerShape(16.dp),
                        color = DarkSurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (isFav) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f) else DividerColor
                        ),
                        shadowElevation = 1.dp,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 84.dp)
                            .testTag("home_grid_tile_${calc.id}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 5.dp, vertical = 9.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(tileTint.copy(alpha = if (isDark) 0.16f else 0.11f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = calc.icon,
                                    contentDescription = calc.homeDisplayTitle(),
                                    tint = tileTint,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Text(
                                text = calc.homeDisplayTitle(),
                                color = TextPrimary,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                lineHeight = 13.sp,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Pad incomplete last row to maintain strict 4-column proportions
                repeat(4 - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
