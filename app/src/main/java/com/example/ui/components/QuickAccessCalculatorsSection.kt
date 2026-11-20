package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CalculatorCategory
import com.example.model.CalculatorType
import com.example.ui.theme.*

private data class QuickAccessShortcutItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val testTag: String,
    val badgeText: String? = null,
    val isHighlighted: Boolean = false,
    val onClick: () -> Unit
)

@Composable
fun QuickAccessCalculatorsSection(
    onOpenFavorites: () -> Unit,
    onOpenRecent: () -> Unit,
    onOpenSaved: () -> Unit,
    onOpenReminders: () -> Unit,
    onViewAllClick: () -> Unit,
    favoritesCount: Int = 0,
    onOpenExplainTerms: () -> Unit = onOpenSaved,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val goldAccent = TextGold
    val emeraldText = TextGreen

    val shortcuts = listOf(
        QuickAccessShortcutItem(
            id = "favorites",
            title = "Favorites",
            subtitle = if (favoritesCount > 0) "$favoritesCount pinned" else "Pinned",
            icon = Icons.Default.Star,
            tint = goldAccent,
            testTag = "quick_access_favorites",
            onClick = onOpenFavorites
        ),
        QuickAccessShortcutItem(
            id = "recent",
            title = "Recent",
            subtitle = "History",
            icon = Icons.Default.History,
            tint = emeraldText,
            testTag = "quick_access_recent",
            onClick = onOpenRecent
        ),
        QuickAccessShortcutItem(
            id = "explain_terms",
            title = "Explain Terms",
            subtitle = "Loan & card",
            icon = Icons.Default.FindInPage,
            tint = colorScheme.primary,
            testTag = "quick_access_explain_terms",
            badgeText = "NEW",
            isHighlighted = true,
            onClick = onOpenExplainTerms
        ),
        QuickAccessShortcutItem(
            id = "reminders",
            title = "Reminders",
            subtitle = "Due alerts",
            icon = Icons.Default.Notifications,
            tint = colorScheme.primary,
            testTag = "quick_access_reminders",
            onClick = onOpenReminders
        )
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "QUICK ACCESS",
                    color = colorScheme.onBackground,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp
                )
            }

            TextButton(
                onClick = onViewAllClick,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("view_all_calculators_link")
            ) {
                Text(
                    text = "View All (${CalculatorType.enabledCalculators.size})",
                    color = emeraldText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(3.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "View all calculators",
                    tint = emeraldText,
                    modifier = Modifier.size(13.dp)
                )
            }
        }

        // 4-column functional Quick Access shortcuts
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            shortcuts.forEach { item ->
                val cardBorder = if (item.isHighlighted) {
                    BorderStroke(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(
                            listOf(colorScheme.primary, colorScheme.secondary)
                        )
                    )
                } else {
                    BorderStroke(1.dp, colorScheme.outlineVariant)
                }

                Surface(
                    onClick = item.onClick,
                    shape = RoundedCornerShape(16.dp),
                    color = if (item.isHighlighted) {
                        if (isDark) colorScheme.surfaceVariant else colorScheme.surface
                    } else {
                        DarkSurfaceElevated
                    },
                    border = cardBorder,
                    shadowElevation = if (item.isHighlighted) 5.dp else 1.dp,
                    tonalElevation = if (item.isHighlighted) 4.dp else 1.dp,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 92.dp)
                        .semantics {
                            contentDescription = if (item.badgeText != null) {
                                "${item.title}, ${item.subtitle}, ${item.badgeText}"
                            } else {
                                "${item.title}, ${item.subtitle}"
                            }
                        }
                        .testTag(item.testTag)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .then(
                                        if (item.isHighlighted) {
                                            Modifier.background(
                                                Brush.linearGradient(
                                                    listOf(colorScheme.primary, colorScheme.secondary)
                                                )
                                            )
                                        } else {
                                            Modifier.background(
                                                item.tint.copy(alpha = if (isDark) 0.18f else 0.12f)
                                            )
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = if (item.isHighlighted) Color.White else item.tint,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Text(
                                text = item.title,
                                color = colorScheme.onSurface,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = item.subtitle,
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }

                        if (item.badgeText != null) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = colorScheme.tertiary,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 5.dp, end = 5.dp)
                                    .testTag("${item.testTag}_badge")
                            ) {
                                Text(
                                    text = item.badgeText,
                                    color = colorScheme.onTertiary,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.3.sp,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CalculatorCardItem(
    calculator: CalculatorType,
    onClick: () -> Unit,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    isCompactGrid: Boolean = false,
    isCompactWidth: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    if (isCompactGrid) {
        val categoryAccent = when (calculator.category) {
            CalculatorCategory.GOLD -> TextGold
            CalculatorCategory.LOANS_TAX -> colorScheme.primary
            CalculatorCategory.CAREER_GOALS -> colorScheme.primary
            else -> TextGreen
        }
        val starTint = if (isFavorite) TextGold else colorScheme.onSurfaceVariant
        val iconContainerSize = if (isCompactWidth) 26.dp else 30.dp
        val iconSize = if (isCompactWidth) 15.dp else 16.dp
        val starButtonSize = if (isCompactWidth) 26.dp else 28.dp

        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(14.dp),
            color = DarkSurfaceElevated,
            border = BorderStroke(
                width = 1.dp,
                color = if (isFavorite) {
                    starTint.copy(alpha = 0.65f)
                } else {
                    DividerColor
                }
            ),
            tonalElevation = if (isDark) 2.dp else 1.dp,
            modifier = modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = if (isCompactWidth) 88.dp else 94.dp)
                .semantics {
                    contentDescription = "Open ${calculator.title} calculator"
                }
                .testTag("calc_card_${calculator.id}")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (isCompactWidth) 6.dp else 8.dp,
                        vertical = if (isCompactWidth) 8.dp else 10.dp
                    ),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(iconContainerSize)
                            .clip(RoundedCornerShape(8.dp))
                            .background(categoryAccent.copy(alpha = if (isDark) 0.16f else 0.12f))
                            .border(
                                width = 1.dp,
                                color = categoryAccent.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(8.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = calculator.icon,
                            contentDescription = null,
                            tint = categoryAccent,
                            modifier = Modifier.size(iconSize)
                        )
                    }

                    if (onToggleFavorite != null) {
                        Box(
                            modifier = Modifier
                                .size(starButtonSize)
                                .clip(CircleShape)
                                .clickable(onClick = onToggleFavorite)
                                .semantics {
                                    role = Role.Button
                                    contentDescription = if (isFavorite) {
                                        "Remove ${calculator.title} from favorites"
                                    } else {
                                        "Bookmark ${calculator.title}"
                                    }
                                }
                                .testTag("favorite_toggle_${calculator.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = null,
                                tint = starTint,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = calculator.title,
                    color = TextPrimary,
                    fontSize = if (isCompactWidth) 10.sp else 11.sp,
                    lineHeight = if (isCompactWidth) 12.5.sp else 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        return
    }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("calc_card_${calculator.id}"),
        cornerRadius = 16.dp,
        backgroundColor = GlassCardBg
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon container
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colorScheme.secondary.copy(alpha = 0.14f))
                    .border(1.dp, GlassBorderEmerald, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = calculator.icon,
                    contentDescription = calculator.title,
                    tint = TextGreen,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Title & Description
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = calculator.title,
                        color = colorScheme.onSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )

                    if (calculator.badge != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(colorScheme.tertiaryContainer)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = calculator.badge,
                                color = colorScheme.onTertiaryContainer,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Text(
                    text = calculator.shortDesc,
                    color = colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }

            // Star Bookmark Icon Button
            if (onToggleFavorite != null) {
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("favorite_toggle_${calculator.id}")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = if (isFavorite) "Bookmarked" else "Bookmark this tool",
                        tint = if (isFavorite) TextGold else colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Open ${calculator.title}",
                        tint = colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
