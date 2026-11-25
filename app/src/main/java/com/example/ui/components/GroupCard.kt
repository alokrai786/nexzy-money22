package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CalculatorType
import com.example.model.HomeCategoryAccent
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.TextGold
import com.example.ui.theme.TextGreen

private const val COLLAPSED_GROUP_TILE_LIMIT = 8

@Composable
internal fun resolveCategoryAccentColors(
    accent: HomeCategoryAccent,
    isDark: Boolean
): Pair<Color, Color> {
    val colorScheme = MaterialTheme.colorScheme
    return when (accent) {
        HomeCategoryAccent.PRIMARY -> {
            colorScheme.primary to colorScheme.primary.copy(alpha = if (isDark) 0.18f else 0.11f)
        }
        HomeCategoryAccent.SECONDARY -> {
            TextGreen to colorScheme.secondary.copy(alpha = if (isDark) 0.18f else 0.12f)
        }
        HomeCategoryAccent.TERTIARY -> {
            TextGold to colorScheme.tertiary.copy(alpha = if (isDark) 0.20f else 0.16f)
        }
    }
}

@Composable
fun GroupCard(
    title: String,
    calculators: List<CalculatorType>,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    accent: HomeCategoryAccent = HomeCategoryAccent.PRIMARY,
    favoriteIds: Set<String> = emptySet(),
    isExpanded: Boolean? = null,
    onToggleExpand: (() -> Unit)? = null,
    onCalculatorClick: (CalculatorType) -> Unit = {},
    onToggleFavorite: (String) -> Unit = {},
    cardTestTag: String? = null,
    expandTestTag: String? = null,
    isDark: Boolean = LocalIsDarkTheme.current
) {
    val colorScheme = MaterialTheme.colorScheme
    val (accentIconColor, accentContainerBg) = resolveCategoryAccentColors(accent, isDark)
    var internalExpanded by remember { mutableStateOf(false) }
    val expanded = isExpanded ?: internalExpanded
    val handleToggleExpand = onToggleExpand ?: { internalExpanded = !internalExpanded }
    val hasOverflow = calculators.size > COLLAPSED_GROUP_TILE_LIMIT
    val visibleCalculators = remember(calculators, expanded) {
        if (expanded || !hasOverflow) calculators else calculators.take(COLLAPSED_GROUP_TILE_LIMIT)
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.surface,
        shadowElevation = 2.dp,
        tonalElevation = if (isDark) 1.dp else 0.dp,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier
            .widthIn(max = 720.dp)
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .animateContentSize(animationSpec = tween(durationMillis = 250))
            .then(if (cardTestTag != null) Modifier.testTag(cardTestTag) else Modifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        color = colorScheme.onSurface,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            color = colorScheme.onSurfaceVariant,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (hasOverflow) {
                    TextButton(
                        onClick = handleToggleExpand,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .defaultMinSize(minHeight = 48.dp)
                            .then(if (expandTestTag != null) Modifier.testTag(expandTestTag) else Modifier)
                    ) {
                        Text(
                            text = if (expanded) "Show less" else "View all (${calculators.size})",
                            color = accentIconColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Responsive 4-column tile grid (falls back to 2 columns only on ultra-narrow split windows)
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val columnCount = if (maxWidth < 220.dp) 2 else 4
                val gridSpacing = when {
                    maxWidth < 290.dp -> 6.dp
                    maxWidth >= 520.dp -> 12.dp
                    else -> 8.dp
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    visibleCalculators.chunked(columnCount).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(gridSpacing)
                        ) {
                            rowItems.forEach { calc ->
                                HomeGroupGridTile(
                                    label = calc.shortName,
                                    icon = calc.icon,
                                    iconTint = accentIconColor,
                                    containerBg = accentContainerBg,
                                    isFavorite = favoriteIds.contains(calc.id),
                                    testTag = "home_grid_tile_${calc.id}",
                                    onClick = { onCalculatorClick(calc) },
                                    onLongClick = { onToggleFavorite(calc.id) },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            repeat(columnCount - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun HomeGroupGridTile(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    containerBg: Color,
    badgeText: String? = null,
    isFavorite: Boolean = false,
    testTag: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val tileDescription = buildString {
        append(label)
        if (badgeText != null) append(", $badgeText")
        if (isFavorite) append(", pinned to favorites")
        if (onLongClick != null) append(". Long press to toggle favorite")
    }

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .defaultMinSize(minWidth = 48.dp, minHeight = 82.dp)
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 2.dp, vertical = 6.dp)
            .semantics { contentDescription = tileDescription }
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier.size(48.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(containerBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }

            if (badgeText != null) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = colorScheme.tertiary,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("${testTag}_badge")
                ) {
                    Text(
                        text = badgeText,
                        color = colorScheme.onTertiary,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.2.sp,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            } else if (isFavorite) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(colorScheme.surface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Pinned to favorites",
                        tint = TextGold,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }

        Text(
            text = label,
            color = colorScheme.onSurface,
            fontSize = 11.5.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            softWrap = true,
            overflow = TextOverflow.Clip
        )
    }
}
