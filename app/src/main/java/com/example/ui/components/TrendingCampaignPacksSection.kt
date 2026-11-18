package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CampaignPack
import com.example.model.CalculatorType
import com.example.ui.theme.*

/**
 * Thematic Campaign Packs showcase section on the Home Dashboard.
 * Groups calculators into focused cultural campaigns:
 * - Gen-Z / Millennial Wealth (FIRE, Side Hustle, Crypto Tax)
 * - Major Life Decisions (Rent vs Buy, Child Education, Home Loan EMI)
 * - Debt Freedom (Debt Snowball vs Avalanche, Credit Card Payoff)
 */
@Composable
fun TrendingCampaignPacksSection(
    onOpenCalculator: (CalculatorType) -> Unit,
    onExploreCampaign: (CampaignPack) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCampaign by remember { mutableStateOf(CampaignPack.GEN_Z_WEALTH) }
    val isDark = LocalIsDarkTheme.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Section Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color(0x3310B981) else Color(0x22059669)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Campaign,
                            contentDescription = null,
                            tint = if (isDark) LimeAccent else EmeraldDark,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = "THEMATIC CAMPAIGNS",
                        color = if (isDark) LimeAccent else EmeraldDark,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Trending Financial Packs",
                    color = TextPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isDark) Color(0x1F10B981) else Color(0x18059669),
                border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderEmerald)
            ) {
                Text(
                    text = "4 Curated Packs",
                    color = if (isDark) EmeraldLight else EmeraldDark,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // Campaign Selector Chips Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CampaignPack.entries.forEach { pack ->
                val isSelected = pack == selectedCampaign
                val chipAccent = pack.accentColor

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = when {
                        isSelected -> if (isDark) chipAccent.copy(alpha = 0.22f) else chipAccent.copy(alpha = 0.14f)
                        else -> ChipUnselectedBg
                    },
                    border = androidx.compose.foundation.BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) chipAccent else ChipUnselectedBorder
                    ),
                    modifier = Modifier
                        .clickable { selectedCampaign = pack }
                        .testTag("campaign_tab_${pack.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = pack.icon,
                            contentDescription = null,
                            tint = if (isSelected) chipAccent else TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = pack.title,
                            color = if (isSelected) TextPrimary else TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Animated Active Campaign Showcase Card
        AnimatedContent(
            targetState = selectedCampaign,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "campaignContent"
        ) { pack ->
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("campaign_card_${pack.id}"),
                cornerRadius = 18.dp,
                borderBrush = Brush.linearGradient(
                    listOf(
                        pack.accentColor.copy(alpha = if (isDark) 0.6f else 0.45f),
                        pack.accentColor.copy(alpha = 0.15f),
                        GlassBorderSubtle
                    )
                )
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Campaign Pack Title and Count
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = pack.icon,
                                contentDescription = null,
                                tint = pack.accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = pack.title,
                                color = pack.accentColor,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = "${pack.activeCalculators.size} Calculators",
                            color = TextSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // Headline & Description
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = pack.headline,
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = pack.audienceTarget,
                            color = TextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }

                    HorizontalDivider(color = DividerColor, thickness = 1.dp)

                    // 3 Featured Flagship Calculator Launchers
                    Text(
                        text = "FLAGSHIP FOCUSED TOOLS",
                        color = TextSecondary,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        pack.activeFeaturedCalculators.forEach { calc ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isDark) DarkSurfaceElevated.copy(alpha = 0.6f) else Color(0xFFF8FAFC),
                                border = androidx.compose.foundation.BorderStroke(1.dp, DividerColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenCalculator(calc) }
                                    .testTag("featured_calc_${calc.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(pack.accentColor.copy(alpha = if (isDark) 0.2f else 0.15f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = calc.icon,
                                                contentDescription = null,
                                                tint = if (isDark) pack.accentColor else EmeraldDark,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                        Column {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = calc.title,
                                                    color = TextPrimary,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                calc.badge?.let { badgeText ->
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = pack.accentColor.copy(alpha = 0.15f)
                                                    ) {
                                                        Text(
                                                            text = badgeText,
                                                            color = if (isDark) pack.accentColor else EmeraldDark,
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = calc.shortDesc,
                                                color = TextSecondary,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = "Open",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Bottom Action: View all tools in this campaign
                    OutlinedButton(
                        onClick = { onExploreCampaign(pack) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (isDark) pack.accentColor else EmeraldDark
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isDark) pack.accentColor.copy(alpha = 0.6f) else EmeraldDark.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_explore_pack_${pack.id}")
                    ) {
                        Text(
                            text = "Explore All ${pack.activeCalculators.size} Tools in this Pack →",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
