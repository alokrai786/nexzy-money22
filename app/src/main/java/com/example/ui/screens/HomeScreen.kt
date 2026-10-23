package com.example.ui.screens

import androidx.compose.foundation.background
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
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 64.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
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
