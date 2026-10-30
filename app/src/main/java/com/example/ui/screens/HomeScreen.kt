package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CalculatorType
import com.example.model.FinancialDashboardState
import com.example.ui.components.AffiliatePartnerShowcaseSection
import com.example.ui.components.ApproachingEmiBanner
import com.example.ui.components.DashboardPreviewSection
import com.example.ui.components.FavoriteCalculatorsSection
import com.example.ui.components.FinancialInsightsSection
import com.example.ui.components.GlassCard
import com.example.ui.components.HeroSection
import com.example.model.CampaignPack
import com.example.ui.components.InteractiveCalculatorsDemoSection
import com.example.ui.components.QuickAccessCalculatorsSection
import com.example.ui.components.TrendingCampaignPacksSection
import com.example.ui.theme.*

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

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
    modifier: Modifier = Modifier
) {
    var homeSearchQuery by remember { mutableStateOf("") }
    val isDark = LocalIsDarkTheme.current

    val searchResults = remember(homeSearchQuery) {
        if (homeSearchQuery.isBlank()) emptyList()
        else {
            CalculatorType.activeGridCalculators.filter {
                it.title.contains(homeSearchQuery, ignoreCase = true) ||
                it.shortDesc.contains(homeSearchQuery, ignoreCase = true)
            }
        }
    }

    val popularCalculators = remember {
        listOf(
            CalculatorType.SIP,
            CalculatorType.HOME_LOAN_EMI,
            CalculatorType.CTC_INHAND,
            CalculatorType.CAPITAL_GAINS,
            CalculatorType.SSY,
            CalculatorType.GOLD_LOAN
        )
    }

    val displayFavorites = remember(favoriteIds) {
        val userFavs = CalculatorType.activeGridCalculators.filter { favoriteIds.contains(it.id) }
        if (userFavs.isNotEmpty()) userFavs
        else listOf(CalculatorType.SIP, CalculatorType.HOME_LOAN_EMI, CalculatorType.INCOME_TAX, CalculatorType.CTC_INHAND)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 64.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // ==============================================================
        // 1. TOP SEARCH BAR
        // ==============================================================
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = homeSearchQuery,
                    onValueChange = { homeSearchQuery = it },
                    placeholder = {
                        Text(
                            "Search 20+ calculators (SIP, EMI, Tax, Gold...)",
                            color = TextMuted,
                            fontSize = 13.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = EmeraldPrimary
                        )
                    },
                    trailingIcon = {
                        if (homeSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { homeSearchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear",
                                    tint = TextSecondary
                                )
                            }
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = DividerColor,
                        focusedContainerColor = DarkSurfaceElevated,
                        unfocusedContainerColor = DarkSurfaceElevated,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_search_bar")
                )

                // Instant Search Results Dropdown/Row
                if (searchResults.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        searchResults.forEach { calc ->
                            SuggestionChip(
                                onClick = {
                                    homeSearchQuery = ""
                                    onOpenCalculator(calc)
                                },
                                label = { Text(calc.title, fontWeight = FontWeight.Bold) },
                                icon = {
                                    Icon(
                                        imageVector = calc.icon,
                                        contentDescription = null,
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = SuggestionChipDefaults.suggestionChipColors(
                                    containerColor = DarkSurfaceElevated,
                                    labelColor = TextPrimary
                                ),
                                border = SuggestionChipDefaults.suggestionChipBorder(
                                    enabled = true,
                                    borderColor = EmeraldPrimary.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.testTag("search_suggestion_${calc.id}")
                            )
                        }
                    }
                }
            }
        }

        // ==============================================================
        // 2. FAVORITES ROW (Top Horizontal Carousel)
        // ==============================================================
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = Color(0xFFFBBF24),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "FAVOURITES",
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        )
                    }
                    Text(
                        text = if (favoriteIds.isEmpty()) "Tap star to pin" else "${favoriteIds.size} saved",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    displayFavorites.forEach { calc ->
                        val isFav = favoriteIds.contains(calc.id)
                        Box(
                            modifier = Modifier
                                .width(140.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(DarkSurfaceElevated)
                                .border(1.dp, if (isFav) Color(0x66FBBF24) else GlassBorderEmerald, RoundedCornerShape(14.dp))
                                .clickable { onOpenCalculator(calc) }
                                .padding(12.dp)
                                .testTag("fav_tile_${calc.id}")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = calc.icon,
                                        contentDescription = null,
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    IconButton(
                                        onClick = { onToggleFavorite(calc.id) },
                                        modifier = Modifier.size(22.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isFav) Icons.Default.Star else Icons.Default.StarBorder,
                                            contentDescription = "Favorite",
                                            tint = if (isFav) Color(0xFFFBBF24) else TextMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = calc.title,
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Text(
                                    text = calc.shortDesc,
                                    color = TextSecondary,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    lineHeight = 13.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // ==============================================================
        // 3. "POPULAR" SECTION AT THE TOP
        // ==============================================================
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0x33EF4444)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Whatshot,
                                contentDescription = null,
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "POPULAR CALCULATORS",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp
                        )
                    }

                    Text(
                        text = "View All",
                        color = EmeraldPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable { onViewAllCalculators() }
                            .testTag("popular_view_all_button")
                    )
                }

                // 2x3 Grid for Popular Calculators
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    popularCalculators.chunked(2).forEach { rowCalcs ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowCalcs.forEach { calc ->
                                val isFav = favoriteIds.contains(calc.id)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(DarkSurfaceElevated)
                                        .border(1.dp, GlassBorderEmerald, RoundedCornerShape(16.dp))
                                        .clickable { onOpenCalculator(calc) }
                                        .padding(14.dp)
                                        .testTag("popular_card_${calc.id}")
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Color(0x2210B981)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = calc.icon,
                                                    contentDescription = null,
                                                    tint = EmeraldPrimary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }

                                            if (calc.badge != null) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(Color(0x2210B981))
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = calc.badge,
                                                        color = LimeAccent,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }

                                        Text(
                                            text = calc.title,
                                            color = TextPrimary,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )

                                        Text(
                                            text = calc.shortDesc,
                                            color = TextSecondary,
                                            fontSize = 11.sp,
                                            maxLines = 2,
                                            lineHeight = 15.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Hero Section
        item {
            HeroSection(
                onExploreCalculatorsClick = onViewAllCalculators,
                onPlanFutureClick = { onOpenCalculator(CalculatorType.HEALTH_SCORE) }
            )
        }

        // Live Interactive Previews of Top 3 Most Popular Calculators (SIP, Home Loan EMI, Financial Health Score)
        item {
            InteractiveCalculatorsDemoSection(
                onOpenCalculator = onOpenCalculator
            )
        }

        // Thematic Cultural Campaigns Showcase Section
        item {
            TrendingCampaignPacksSection(
                onOpenCalculator = onOpenCalculator,
                onExploreCampaign = onExploreCampaign
            )
        }

        // Visual Notification Banner for Approaching EMI Payments
        item {
            ApproachingEmiBanner(
                onOpenEmiReminder = { onOpenCalculator(CalculatorType.EMI_REMINDER) }
            )
        }

        // Financial Dashboard Preview Section (6 Cards)
        item {
            DashboardPreviewSection(
                dashboardState = dashboardState,
                onStateChange = onDashboardStateChange,
                onOpenCalculator = onOpenCalculator
            )
        }

        // ==============================================================
        // BOOKMARKED FAVORITE CALCULATORS SECTION
        // ==============================================================
        item {
            FavoriteCalculatorsSection(
                favoriteIds = favoriteIds,
                onCalculatorClick = onOpenCalculator,
                onToggleFavorite = onToggleFavorite,
                onViewAllClick = onViewAllCalculators
            )
        }

        // Quick-Access Calculators Cards (All with favorite toggles)
        item {
            QuickAccessCalculatorsSection(
                onCalculatorClick = onOpenCalculator,
                onViewAllClick = onViewAllCalculators,
                favoriteIds = favoriteIds,
                onToggleFavorite = onToggleFavorite
            )
        }

        // ==============================================================
        // FINANCIAL INSIGHTS • LEARN & GROW SECTION
        // ==============================================================
        item {
            FinancialInsightsSection(
                onOpenGuide = { guideId -> onOpenGuides(guideId) },
                onViewAllGuides = { onOpenGuides(null) },
                onOpenCalculator = onOpenCalculator
            )
        }

        // Strategic Affiliate Partner Showcase Section
        item {
            AffiliatePartnerShowcaseSection()
        }

        // Educational Guides Banner
        item {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenGuides(null) }
                        .testTag("home_guides_banner"),
                    cornerRadius = 16.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0x3310B981)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MenuBook,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Explore Financial Guides",
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "50:30:20 rule, Tax regimes & loan prepayment strategies",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.Default.ArrowForward,
                            contentDescription = null,
                            tint = SageGreen,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Clean Footer
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "NexzyMoney • Built for Smart Wealth Building",
                    color = TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "100% Free • Client-side Privacy • No Bank Login Required",
                    color = TextMuted.copy(alpha = 0.7f),
                    fontSize = 10.sp
                )
            }
        }
    }
}
