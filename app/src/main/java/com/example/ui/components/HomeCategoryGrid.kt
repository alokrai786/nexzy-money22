package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CalculatorType
import com.example.model.ExploreCategory
import com.example.ui.theme.*

@Composable
fun HomeExploreCalculatorsSection(
    categoryGroups: List<Pair<ExploreCategory, List<CalculatorType>>>,
    onCategoryClick: (ExploreCategory) -> Unit,
    onViewAllToolsClick: () -> Unit,
    isDark: Boolean = LocalIsDarkTheme.current,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val totalEnabledTools = categoryGroups.sumOf { it.second.size }

    BoxWithConstraints(
        modifier = modifier
            .widthIn(max = 720.dp)
            .fillMaxWidth()
            .testTag("home_explore_calculators_section")
    ) {
        val isCompactWidth = maxWidth < 380.dp
        val horizontalPadding = if (isCompactWidth) 12.dp else 16.dp
        val columnSpacing = if (isCompactWidth) 10.dp else 12.dp

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                        text = "Explore Calculators",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.2).sp
                        ),
                        color = colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .semantics { heading() }
                            .testTag("home_explore_calculators_heading")
                    )
                    Text(
                        text = "Choose a category across all $totalEnabledTools tools",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                TextButton(
                    onClick = onViewAllToolsClick,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("home_explore_all_tools_button")
                ) {
                    Text(
                        text = "View All ($totalEnabledTools)",
                        color = colorScheme.primary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "View all $totalEnabledTools calculators",
                        tint = colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_category_grid"),
                verticalArrangement = Arrangement.spacedBy(columnSpacing)
            ) {
                categoryGroups.chunked(2).forEach { rowPairs ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(columnSpacing)
                    ) {
                        rowPairs.forEach { (category, calculators) ->
                            HomeExploreCategoryCard(
                                category = category,
                                calculatorCount = calculators.size,
                                onClick = { onCategoryClick(category) },
                                isDark = isDark,
                                isCompactWidth = isCompactWidth,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                        if (rowPairs.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HomeExploreCategoryCard(
    category: ExploreCategory,
    calculatorCount: Int,
    onClick: () -> Unit,
    isDark: Boolean = LocalIsDarkTheme.current,
    isCompactWidth: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val (accentIconColor, accentContainerBg) = resolveCategoryAccentColors(category.accent, isDark)
    val cardColor = if (isDark) DeepNavy else colorScheme.surface
    val cardBorder = if (isDark) {
        BorderStroke(1.dp, HeroElectricBlue.copy(alpha = 0.24f))
    } else {
        BorderStroke(1.dp, colorScheme.outlineVariant)
    }
    val pillBg = if (isDark) {
        HeroMidnightNavy.copy(alpha = 0.85f)
    } else {
        colorScheme.primaryContainer.copy(alpha = 0.72f)
    }
    val pillTextColor = if (isDark) HeroLimeAccent else colorScheme.onPrimaryContainer

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = cardColor,
        border = cardBorder,
        shadowElevation = if (isDark) 0.dp else 2.dp,
        tonalElevation = if (isDark) 2.dp else 0.dp,
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 118.dp)
            .semantics {
                contentDescription = "${category.title}, $calculatorCount tools. ${category.subtitle}"
            }
            .testTag("home_category_card_${category.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (isCompactWidth) 12.dp else 14.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isCompactWidth) 36.dp else 40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accentContainerBg)
                        .border(
                            width = 1.dp,
                            color = accentIconColor.copy(alpha = if (isDark) 0.34f else 0.20f),
                            shape = RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = category.icon,
                        contentDescription = null,
                        tint = accentIconColor,
                        modifier = Modifier.size(if (isCompactWidth) 19.dp else 21.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = pillBg
                ) {
                    Text(
                        text = "$calculatorCount",
                        style = FinancialFigureStyle.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = pillTextColor,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = category.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = if (isCompactWidth) 13.5.sp else 14.5.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = category.subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.sp,
                            lineHeight = 14.sp
                        ),
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}
