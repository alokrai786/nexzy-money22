package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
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
    modifier: Modifier = Modifier
) {
    var homeSearchQuery by remember { mutableStateOf("") }
    val isDark = LocalIsDarkTheme.current

    val brandPurple = if (isDark) Color(0xFFA78BFA) else Color(0xFF7C3AED)
    val brandGreen = if (isDark) Color(0xFF34D399) else Color(0xFF059669)

    val searchResults = remember(homeSearchQuery) {
        if (homeSearchQuery.isBlank()) emptyList()
        else {
            CalculatorType.enabledCalculators.filter {
                it.title.contains(homeSearchQuery, ignoreCase = true) ||
                    it.homeDisplayTitle().contains(homeSearchQuery, ignoreCase = true) ||
                    it.shortDesc.contains(homeSearchQuery, ignoreCase = true) ||
                    it.category.title.contains(homeSearchQuery, ignoreCase = true) ||
                    it.id.contains(homeSearchQuery, ignoreCase = true)
            }
        }
    }
    val visibleFavoriteCount = remember(favoriteIds) {
        CalculatorType.enabledCalculators.count { favoriteIds.contains(it.id) }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBg)
            .testTag("home_screen"),
        contentPadding = PaddingValues(top = 12.dp, bottom = 72.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // ==============================================================
        // 1. COMPACT NEXZYMONEY HEADER
        // ==============================================================
        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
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
                            .size(42.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, GlassBorderEmerald, CircleShape),
                        contentScale = ContentScale.Crop
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "NEXZY",
                                color = TextPrimary,
                                fontWeight = FontWeight.Black,
                                fontSize = 18.sp,
                                letterSpacing = 0.4.sp
                            )
                            Text(
                                text = "MONEY",
                                color = EmeraldPrimary,
                                fontWeight = FontWeight.Black,
                                fontSize = 18.sp,
                                letterSpacing = 0.4.sp
                            )
                        }
                        Text(
                            text = "Calculate smarter. Your money decisions, simplified.",
                            color = TextSecondary,
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onOpenCloudAccount,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_cloud_sync_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudSync,
                            contentDescription = "Cloud Sync & Account",
                            tint = EmeraldPrimary,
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
                            tint = brandPurple,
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
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(DarkSurfaceElevated)
                                .border(1.dp, DividerColor, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Profile & Settings",
                                tint = TextPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }

        // ==============================================================
        // 2. PROMINENT SEARCH BAR (ALL 45 CALCULATORS SEARCHABLE)
        // ==============================================================
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = homeSearchQuery,
                    onValueChange = { homeSearchQuery = it },
                    placeholder = {
                        Text(
                            text = "Search all ${CalculatorType.enabledCalculators.size} calculators (SIP, FIRE, Stocks, Gold...)",
                            color = TextMuted,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search calculators",
                            tint = brandGreen
                        )
                    },
                    trailingIcon = {
                        if (homeSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { homeSearchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear search",
                                    tint = TextSecondary
                                )
                            }
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = brandPurple,
                        unfocusedBorderColor = DividerColor,
                        focusedContainerColor = DarkSurfaceElevated,
                        unfocusedContainerColor = DarkSurfaceElevated,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_search_bar")
                )

                if (homeSearchQuery.isNotBlank()) {
                    if (searchResults.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${searchResults.size} matching calculator${if (searchResults.size == 1) "" else "s"}",
                                color = TextSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            TextButton(
                                onClick = { homeSearchQuery = "" },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Text("Clear", color = brandPurple, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        FourColumnCalculatorGrid(
                            calculators = searchResults,
                            accentColor = brandGreen,
                            favoriteIds = favoriteIds,
                            onCalculatorClick = { calc ->
                                homeSearchQuery = ""
                                onOpenCalculator(calc)
                            },
                            isDark = isDark
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = DarkSurfaceElevated,
                            border = BorderStroke(1.dp, DividerColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_search_empty_state")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "No calculator matching \"$homeSearchQuery\"",
                                    color = TextMuted,
                                    fontSize = 12.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { homeSearchQuery = "" }) {
                                    Text("Reset", color = brandPurple, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // ==============================================================
        // 3. QUICK ACCESS (4 FUNCTIONAL SHORTCUTS)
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
                    favoritesCount = visibleFavoriteCount
                )
            }
        }

        // ==============================================================
        // 4. FEATURED HOME SHORTCUTS (DIRECTLY BELOW QUICK ACCESS)
        // ==============================================================
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "FEATURED TOOLS",
                    color = TextSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp
                )

                FeaturedHomeShortcutCard(
                    tag = "FIRE NUMBER CALCULATOR",
                    title = "Plan Your Financial Freedom",
                    subtitle = "Find your FIRE number and track your journey to financial independence.",
                    icon = Icons.Default.Whatshot,
                    accentStart = if (isDark) Color(0xFF8B5CF6) else Color(0xFF7C3AED),
                    accentEnd = if (isDark) Color(0xFF10B981) else Color(0xFF059669),
                    isDark = isDark,
                    testTag = "featured_fire_shortcut_card",
                    onClick = { onOpenCalculator(CalculatorType.FIRE_ENGINE) }
                )

                FeaturedHomeShortcutCard(
                    tag = "DEBT SNOWBALL CALCULATOR",
                    title = "Become Debt-Free Faster",
                    subtitle = "Compare repayment strategies and plan your debt-free journey.",
                    icon = Icons.Default.PriceCheck,
                    accentStart = if (isDark) Color(0xFF10B981) else Color(0xFF059669),
                    accentEnd = if (isDark) Color(0xFF8B5CF6) else Color(0xFF7C3AED),
                    isDark = isDark,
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
                accentColor = brandGreen,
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
                accentColor = brandPurple,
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeaderRow(
                    title = "FIRE & FINANCIAL INDEPENDENCE",
                    subtitle = "Early retirement corpus, ₹1 Cr roadmap & goal tracking",
                    accentColor = brandPurple,
                    onViewAllClick = { onViewAllCategory(CalculatorCategory.CAREER_GOALS) },
                    viewAllTestTag = "view_all_fire_independence",
                    isDark = isDark
                )

                // Prominent FIRE discovery card inside the FIRE & Financial Independence section
                Surface(
                    onClick = { onOpenCalculator(CalculatorType.FIRE_ENGINE) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (isDark) Color(0xFF17142D) else Color(0xFFF5F3FF),
                    border = BorderStroke(1.dp, brandPurple.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("section_fire_featured_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF8B5CF6), Color(0xFF10B981))
                                    )
                                ),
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
                                color = brandPurple,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Calculate Early Retirement Target",
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Safe withdrawal rate & years to financial independence",
                                color = TextSecondary,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open FIRE Calculator",
                            tint = brandGreen,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                FourColumnCalculatorGrid(
                    calculators = HomeCalculatorGroups.visibleCalculators(HomeCalculatorGroups.fireAndIndependence),
                    accentColor = brandPurple,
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
                accentColor = brandGreen,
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
                    tint = EmeraldPrimary,
                    testTag = "home_guides_shortcut",
                    onClick = { onOpenGuides(null) },
                    modifier = Modifier.weight(1f)
                )
                HomeUtilityChip(
                    label = "Ask AI",
                    icon = Icons.Default.AutoAwesome,
                    tint = brandPurple,
                    testTag = "home_ai_advisor_shortcut",
                    onClick = onOpenAiAdvisor,
                    modifier = Modifier.weight(1f)
                )
                HomeUtilityChip(
                    label = "About",
                    icon = Icons.Default.Info,
                    tint = TextSecondary,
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
                    color = TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Client-side Privacy • Light & Dark Ready • India Tax & Wealth Suite",
                    color = TextMuted.copy(alpha = 0.75f),
                    fontSize = 10.sp
                )
            }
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
    accentStart: Color,
    accentEnd: Color,
    isDark: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = DarkSurfaceElevated,
        border = BorderStroke(
            1.2.dp,
            Brush.linearGradient(listOf(accentStart.copy(alpha = 0.75f), accentEnd.copy(alpha = 0.65f)))
        ),
        tonalElevation = if (isDark) 2.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 76.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            accentStart.copy(alpha = if (isDark) 0.16f else 0.08f),
                            accentEnd.copy(alpha = if (isDark) 0.08f else 0.04f)
                        )
                    )
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(accentStart, accentEnd))),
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
                Text(
                    text = tag,
                    color = accentStart,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.7.sp
                )
                Text(
                    text = title,
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = subtitle,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentEnd.copy(alpha = if (isDark) 0.22f else 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Open $title",
                    tint = accentEnd,
                    modifier = Modifier.size(16.dp)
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
                    val tileTint = if (isGold) {
                        if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
                    } else {
                        accentColor
                    }

                    Surface(
                        onClick = { onCalculatorClick(calc) },
                        shape = RoundedCornerShape(14.dp),
                        color = DarkSurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (isFav) Color(0x66FBBF24) else DividerColor
                        ),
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
