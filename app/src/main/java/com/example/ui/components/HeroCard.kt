package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CalculatorType
import com.example.ui.theme.HeroCardNavyGradient
import com.example.ui.theme.HeroDeepNavy
import com.example.ui.theme.HeroElectricBlue
import com.example.ui.theme.HeroLimeAccent
import com.example.ui.theme.HeroRoyalBlue
import com.example.ui.theme.HeroSoftBlue
import com.example.ui.theme.LocalIsDarkTheme
import java.util.Calendar

object DailyFinancialInsights {
    val curatedInsights: List<String> = listOf(
        "Stepping up your monthly SIP by just 10% every year can nearly double your 15-year wealth corpus.",
        "Prepaying 1 extra home loan EMI per year can trim 3 to 4 years off a 20-year tenure.",
        "Keep 6 months of essential expenses in liquid funds before locking money into long-term assets.",
        "Comparing effective post-tax FD returns against equity SIPs prevents silent inflation erosion.",
        "Paying your full credit card statement before the due date protects a 36%+ APR hit and boosts credit health.",
        "Reviewing Old vs New tax regime slabs each April helps align 80C, NPS, and HRA declarations early.",
        "Targeting 25x–30x of annual expenses gives your FIRE corpus resilience across market cycles."
    )

    fun insightForDayOfYear(dayOfYear: Int = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)): String {
        val safeIndex = ((dayOfYear % curatedInsights.size) + curatedInsights.size) % curatedInsights.size
        return curatedInsights[safeIndex]
    }
}

/**
 * Centerpiece midnight-fintech hero card for the NexzyMoney Home dashboard.
 * Uses deep navy-blue gradients with restrained ambient blue glow, high-contrast
 * typography, an optional quick action pill, and a dedicated daily financial insight slot.
 */
@Composable
fun HeroCard(
    headline: String = "Make your money moves smarter",
    supportingText: String = "Instant clarity for SIPs, EMIs, taxes & FIRE milestones.",
    dailyInsight: String = remember { DailyFinancialInsights.insightForDayOfYear() },
    eyebrowText: String = "DAILY WEALTH BRIEF",
    toolCountText: String = "${CalculatorType.enabledCalculators.size} Calculators",
    primaryActionLabel: String = "Explore",
    onPrimaryActionClick: (() -> Unit)? = null,
    onInsightClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val outerGlowAlpha = if (isDark) 0.50f else 0.34f
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            HeroElectricBlue.copy(alpha = outerGlowAlpha),
            Color.White.copy(alpha = if (isDark) 0.16f else 0.24f)
        )
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = HeroDeepNavy,
        shadowElevation = if (isDark) 4.dp else 8.dp,
        border = BorderStroke(1.dp, borderBrush),
        modifier = modifier
            .widthIn(max = 720.dp)
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("home_hero_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(HeroCardNavyGradient)
                .drawBehind {
                    // Subtle top-right electric blue ambient glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                HeroElectricBlue.copy(alpha = 0.24f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.90f, size.height * 0.12f),
                            radius = size.maxDimension * 0.58f
                        ),
                        radius = size.maxDimension * 0.58f,
                        center = Offset(size.width * 0.90f, size.height * 0.12f)
                    )
                    // Subtle bottom-left royal blue depth highlight
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                HeroRoyalBlue.copy(alpha = 0.30f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.08f, size.height * 0.95f),
                            radius = size.maxDimension * 0.45f
                        ),
                        radius = size.maxDimension * 0.45f,
                        center = Offset(size.width * 0.08f, size.height * 0.95f)
                    )
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Eyebrow badge + right action or tool count badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFF0E2953))
                            .border(
                                width = 1.dp,
                                color = HeroElectricBlue.copy(alpha = 0.42f),
                                shape = RoundedCornerShape(999.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = HeroLimeAccent,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = eyebrowText,
                            color = HeroLimeAccent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.7.sp,
                            maxLines = 1
                        )
                    }

                    if (onPrimaryActionClick != null) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(
                                    role = Role.Button,
                                    onClick = onPrimaryActionClick
                                )
                                .semantics {
                                    role = Role.Button
                                    contentDescription = "$primaryActionLabel all $toolCountText"
                                }
                                .testTag("home_hero_cta"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(com.example.ui.theme.ElectricBlueButton)
                                    .border(
                                        width = 1.dp,
                                        color = Color.White.copy(alpha = 0.24f),
                                        shape = RoundedCornerShape(999.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = primaryActionLabel,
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
                    } else {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xFF13376B))
                                .border(
                                    width = 1.dp,
                                    color = HeroElectricBlue.copy(alpha = 0.42f),
                                    shape = RoundedCornerShape(999.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = toolCountText,
                                color = HeroSoftBlue,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Hero Headline & Supporting Copy
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = headline,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 21.sp,
                            lineHeight = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.3).sp
                        ),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("home_hero_headline")
                    )
                    Text(
                        text = supportingText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        color = HeroSoftBlue,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("home_hero_supporting_text")
                    )
                }

                // Daily Financial Insight Slot
                val insightModifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0A1A30).copy(alpha = 0.88f))
                    .border(
                        width = 1.dp,
                        color = HeroElectricBlue.copy(alpha = 0.34f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .then(
                        if (onInsightClick != null) {
                            Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(
                                    role = Role.Button,
                                    onClick = onInsightClick
                                )
                                .semantics {
                                    contentDescription = "Daily financial insight: $dailyInsight"
                                }
                        } else {
                            Modifier.semantics(mergeDescendants = true) {}
                        }
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("home_hero_insight_box")

                Row(
                    modifier = insightModifier,
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(HeroLimeAccent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = null,
                            tint = HeroLimeAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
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
                            lineHeight = 15.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("home_hero_insight_text")
                        )
                    }
                }
            }
        }
    }
}
