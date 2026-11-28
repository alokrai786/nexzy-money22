package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.HistoryRepository
import com.example.model.CalculatorCategory
import com.example.model.CalculatorType
import com.example.model.CampaignPack
import com.example.model.ExploreCategory
import com.example.model.ToolsGroupCategory
import com.example.ui.components.CalculatorCardItem
import com.example.ui.components.CalculatorsFaqSection
import com.example.ui.components.GlassCard
import com.example.ui.components.NexzyStatusBanner
import com.example.ui.components.NexzyStatusTone
import com.example.ui.components.SideBySideComparisonSheet
import com.example.ui.theme.*

@Composable
fun CalculatorsScreen(
    onSelectCalculator: (CalculatorType) -> Unit,
    favoriteIds: Set<String> = emptySet(),
    onToggleFavorite: (String) -> Unit = {},
    initialCampaign: CampaignPack? = null,
    initialCategory: CalculatorCategory? = null,
    initialToolsGroup: ToolsGroupCategory? = null,
    initialSixCategory: ExploreCategory? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember(initialCategory) { mutableStateOf<CalculatorCategory?>(initialCategory) }
    var selectedToolsGroup by remember(initialToolsGroup) { mutableStateOf<ToolsGroupCategory?>(initialToolsGroup) }
    var selectedSixCategory by remember(initialSixCategory) { mutableStateOf<ExploreCategory?>(initialSixCategory) }
    var selectedCampaign by remember(initialCampaign) { mutableStateOf(initialCampaign) }
    var showComparisonSheet by remember { mutableStateOf(false) }
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme

    val historyRepo = remember(context) { runCatching { HistoryRepository.getInstance(context) }.getOrNull() }
    val historyEntries by (historyRepo?.allHistory?.collectAsState(initial = emptyList())
        ?: remember { mutableStateOf(emptyList()) })
    val recentCalculators = remember(historyEntries) {
        historyEntries
            .mapNotNull { CalculatorType.resolveEnabledById(it.calculatorId) }
            .distinct()
            .take(4)
    }
    val sixCategoryGroups = remember { CalculatorType.groupedForSixCategories(includeDisabled = false) }

    val filteredList = remember(
        searchQuery,
        selectedCategory,
        selectedToolsGroup,
        selectedSixCategory,
        selectedCampaign,
        favoriteIds
    ) {
        val baseList = if (selectedSixCategory != null &&
            selectedCampaign == null &&
            selectedToolsGroup == null &&
            selectedCategory == null
        ) {
            CalculatorType.orderedForExploreCategory(selectedSixCategory!!, includeDisabled = false)
        } else {
            CalculatorType.enabledCalculators
        }
        baseList.filter { calc ->
            val matchesCampaign = selectedCampaign == null || selectedCampaign!!.activeCalculators.contains(calc)
            val matchesToolsGroup = selectedToolsGroup == null || calc.toolsGroup == selectedToolsGroup
            val matchesSixCategory = selectedSixCategory == null || calc.exploreCategory == selectedSixCategory
            val matchesCategory = when {
                selectedCategory == null -> true
                selectedCategory == CalculatorCategory.ALL -> true
                selectedCategory == CalculatorCategory.FAVORITES -> favoriteIds.contains(calc.id)
                else -> calc.category == selectedCategory
            }
            val matchesSearch = searchQuery.isBlank() ||
                calc.title.contains(searchQuery, ignoreCase = true) ||
                calc.shortName.contains(searchQuery, ignoreCase = true) ||
                calc.shortDesc.contains(searchQuery, ignoreCase = true) ||
                calc.category.title.contains(searchQuery, ignoreCase = true) ||
                calc.exploreCategory.title.contains(searchQuery, ignoreCase = true) ||
                calc.toolsGroup.title.contains(searchQuery, ignoreCase = true) ||
                calc.id.contains(searchQuery, ignoreCase = true)
            matchesCampaign && matchesToolsGroup && matchesSixCategory && matchesCategory && matchesSearch
        }
    }
    val isGroupedDefaultMode = remember(
        searchQuery,
        selectedCategory,
        selectedToolsGroup,
        selectedSixCategory,
        selectedCampaign
    ) {
        searchQuery.isBlank() &&
            (selectedCategory == null || selectedCategory == CalculatorCategory.ALL) &&
            selectedToolsGroup == null &&
            selectedSixCategory == null &&
            selectedCampaign == null
    }
    val visibleFavoriteCount = remember(favoriteIds) {
        CalculatorType.enabledCalculators.count { favoriteIds.contains(it.id) }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("calculators_screen")
    ) {
        val isCompactPhone = maxWidth < 380.dp
        val horizontalPadding = if (isCompactPhone) 12.dp else 16.dp
        val gridSpacing = if (isCompactPhone) 6.dp else 8.dp
        val columns = if (maxWidth < 280.dp) 3 else 4
        val gridRows = remember(filteredList, columns) {
            filteredList.chunked(columns)
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = horizontalPadding)
                .testTag("calculators_lazy_column"),
            contentPadding = PaddingValues(top = 16.dp, bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "CALCULATORS • CALCULATE. COMPARE. OPTIMIZE. GROW.",
                        color = TextLimeHighlight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = when {
                            selectedCampaign != null -> selectedCampaign!!.title
                            selectedSixCategory != null -> selectedSixCategory!!.title
                            selectedToolsGroup != null -> selectedToolsGroup!!.title
                            selectedCategory != null && selectedCategory != CalculatorCategory.ALL -> selectedCategory!!.title
                            else -> "Financial Calculators (${CalculatorType.enabledCalculators.size})"
                        },
                        color = colorScheme.onBackground,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.testTag("calculators_screen_title")
                    )
                    Text(
                        text = when {
                            selectedCampaign != null -> selectedCampaign!!.headline
                            selectedSixCategory != null -> selectedSixCategory!!.subtitle
                            selectedToolsGroup != null -> selectedToolsGroup!!.subtitle
                            else -> "Organized into 6 intuitive categories across GenZ finance, loans & EMI, SIP & mutual funds, tax & salary, retirement, and business."
                        },
                        color = colorScheme.onSurfaceVariant,
                        fontSize = 13.sp
                    )
                }
            }

            // Search Bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "Search all ${CalculatorType.enabledCalculators.size} tools (SIP, EMI, FIRE, Gold...)",
                            color = colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search calculators",
                            tint = colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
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
                        unfocusedTextColor = colorScheme.onSurface
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxWidth()
                        .testTag("calculator_search_input")
                )
            }

            // Recent Tools Strip (from real Room history when available)
            if (recentCalculators.isNotEmpty() && searchQuery.isBlank()) {
                item {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 840.dp)
                            .fillMaxWidth()
                            .testTag("tools_recent_strip"),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "RECENTLY USED",
                            color = colorScheme.onSurfaceVariant,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            recentCalculators.forEach { calc ->
                                AssistChip(
                                    onClick = { onSelectCalculator(calc) },
                                    label = { Text(calc.shortName, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = calc.icon,
                                            contentDescription = null,
                                            tint = colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 6-Category Discovery Filter Chips (unified with Home Explore Calculators)
            item {
                Column(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "BROWSE BY CATEGORY",
                        color = colorScheme.onSurfaceVariant,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isAllToolsSelected = selectedSixCategory == null &&
                            selectedToolsGroup == null &&
                            selectedCategory == null &&
                            selectedCampaign == null
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isAllToolsSelected) colorScheme.primaryContainer else colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(
                                width = if (isAllToolsSelected) 1.5.dp else 1.dp,
                                color = if (isAllToolsSelected) colorScheme.primary else colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 40.dp)
                                .clickable {
                                    selectedSixCategory = null
                                    selectedToolsGroup = null
                                    selectedCategory = null
                                    selectedCampaign = null
                                }
                                .testTag("tools_group_chip_all")
                        ) {
                            Text(
                                text = "All (${CalculatorType.enabledCalculators.size})",
                                color = if (isAllToolsSelected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                                fontSize = 12.sp,
                                fontWeight = if (isAllToolsSelected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }

                        ExploreCategory.entries.sortedBy { it.sortOrder }.forEach { category ->
                            val isSelected = selectedSixCategory == category
                            val groupCount = CalculatorType.enabledCalculators.count { it.exploreCategory == category }
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (isSelected) colorScheme.primaryContainer else colorScheme.surface,
                                border = androidx.compose.foundation.BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) colorScheme.primary else colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 40.dp)
                                    .clickable {
                                        selectedSixCategory = if (isSelected) null else category
                                        selectedToolsGroup = null
                                        selectedCategory = null
                                        selectedCampaign = null
                                    }
                                    .testTag("explore_category_chip_${category.id}")
                            ) {
                                Text(
                                    text = "${category.title} ($groupCount)",
                                    color = if (isSelected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                )
                            }
                        }

                        // Favorites Pill
                        val isFavSelected = selectedCategory == CalculatorCategory.FAVORITES
                        val favAccent = TextGold
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isFavSelected) favAccent.copy(alpha = 0.18f) else colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(
                                width = if (isFavSelected) 1.5.dp else 1.dp,
                                color = if (isFavSelected) favAccent else colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 40.dp)
                                .clickable {
                                    selectedCategory = CalculatorCategory.FAVORITES
                                    selectedCampaign = null
                                    selectedToolsGroup = null
                                    selectedSixCategory = null
                                }
                                .testTag("campaign_chip_favorites")
                        ) {
                            Text(
                                text = "★ Favorites ($visibleFavoriteCount)",
                                color = if (isFavSelected) favAccent else colorScheme.onSurfaceVariant,
                                fontSize = 12.sp,
                                fontWeight = if (isFavSelected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }

            // Thematic Campaign Packs Filter Bar (Horizontal)
            item {
                Column(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "THEMATIC CAMPAIGNS",
                        color = colorScheme.onSurfaceVariant,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isAllSelected = selectedCampaign == null &&
                            selectedCategory == null &&
                            selectedToolsGroup == null &&
                            selectedSixCategory == null
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isAllSelected) colorScheme.primaryContainer else colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(
                                width = if (isAllSelected) 1.5.dp else 1.dp,
                                color = if (isAllSelected) colorScheme.primary else colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .clickable {
                                    selectedCampaign = null
                                    selectedCategory = null
                                    selectedToolsGroup = null
                                    selectedSixCategory = null
                                }
                                .testTag("campaign_chip_all")
                        ) {
                            Text(
                                text = "All Tools (${CalculatorType.enabledCalculators.size})",
                                color = if (isAllSelected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                                fontSize = 12.sp,
                                fontWeight = if (isAllSelected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }

                        // 4 Campaign Packs
                        CampaignPack.entries.forEach { pack ->
                            val isPackSelected = selectedCampaign == pack
                            val packColor = pack.accentColor
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (isPackSelected) {
                                    packColor.copy(alpha = if (isDark) 0.22f else 0.14f)
                                } else {
                                    colorScheme.surface
                                },
                                border = androidx.compose.foundation.BorderStroke(
                                    width = if (isPackSelected) 1.5.dp else 1.dp,
                                    color = if (isPackSelected) packColor else colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .clickable {
                                        selectedCampaign = pack
                                        selectedCategory = null
                                        selectedToolsGroup = null
                                        selectedSixCategory = null
                                    }
                                    .testTag("campaign_chip_${pack.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = pack.icon,
                                        contentDescription = null,
                                        tint = if (isPackSelected) packColor else colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = pack.title,
                                        color = if (isPackSelected) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                                        fontSize = 12.sp,
                                        fontWeight = if (isPackSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Active Campaign Banner (if one is selected)
            if (selectedCampaign != null) {
                val pack = selectedCampaign!!
                item {
                    GlassCard(
                        modifier = Modifier
                            .widthIn(max = 840.dp)
                            .fillMaxWidth()
                            .testTag("active_campaign_banner"),
                        cornerRadius = 16.dp,
                        borderBrush = Brush.linearGradient(
                            listOf(pack.accentColor.copy(alpha = 0.6f), colorScheme.outlineVariant)
                        )
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = pack.accentColor.copy(alpha = if (isDark) 0.2f else 0.15f),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, pack.accentColor.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = pack.culturalHook,
                                        color = if (isDark) pack.accentColor else MidnightNavy,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }

                                TextButton(
                                    onClick = { selectedCampaign = null },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text("Clear Filter ✕", fontSize = 11.sp, color = colorScheme.onSurfaceVariant)
                                }
                            }

                            Text(
                                text = pack.promotionalChannels,
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 11.5.sp
                            )

                            // Highlight the flagship calculators in this pack
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pack.activeFeaturedCalculators.forEach { featuredCalc ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = colorScheme.surfaceVariant,
                                        border = androidx.compose.foundation.BorderStroke(1.dp, pack.accentColor.copy(alpha = 0.4f)),
                                        modifier = Modifier
                                            .clickable { onSelectCalculator(featuredCalc) }
                                            .testTag("featured_pill_${featuredCalc.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = featuredCalc.icon,
                                                contentDescription = null,
                                                tint = if (isDark) pack.accentColor else colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = featuredCalc.title,
                                                color = colorScheme.onSurface,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Side-by-Side Product Comparison Tool Banner
            item {
                Surface(
                    onClick = { showComparisonSheet = true },
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxWidth()
                        .testTag("open_side_by_side_comparison_banner"),
                    shape = RoundedCornerShape(16.dp),
                    color = colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.35f)),
                    shadowElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CompareArrows,
                                    contentDescription = null,
                                    tint = colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Side-by-Side Product Comparison",
                                    color = colorScheme.onSurface,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Compare 2 loan EMIs or 2 investment portfolios",
                                    color = colorScheme.onSurfaceVariant,
                                    fontSize = 11.5.sp
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isDark) LimeAccentBrand else ElectricBlueButton)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "Compare",
                                color = if (isDark) MidnightNavy else Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Calculators Grid Header
            item {
                Row(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${filteredList.size} TOOLS AVAILABLE",
                        color = colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = "Tap ★ to favorite",
                        color = colorScheme.onSurfaceVariant,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Responsive 4-Column Calculators Grid (Grouped by 6 ExploreCategory sections when unfiltered)
            if (isGroupedDefaultMode) {
                sixCategoryGroups.forEach { (group, groupCalculators) ->
                    item(key = "explore_group_header_${group.id}") {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 840.dp)
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                                .testTag("explore_group_section_${group.id}"),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = group.title,
                                    color = colorScheme.onBackground,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "${groupCalculators.size} tools",
                                    color = colorScheme.primary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = group.subtitle,
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }
                    }

                    val groupRows = groupCalculators.chunked(columns)
                    items(
                        items = groupRows,
                        key = { row -> "explore_${group.id}_${row.joinToString("_") { it.id }}" }
                    ) { rowItems ->
                        Row(
                            modifier = Modifier
                                .widthIn(max = 840.dp)
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max)
                                .testTag("calculators_grid_row"),
                            horizontalArrangement = Arrangement.spacedBy(gridSpacing)
                        ) {
                            rowItems.forEach { calc ->
                                CalculatorCardItem(
                                    calculator = calc,
                                    onClick = { onSelectCalculator(calc) },
                                    isFavorite = favoriteIds.contains(calc.id),
                                    onToggleFavorite = { onToggleFavorite(calc.id) },
                                    isCompactGrid = true,
                                    isCompactWidth = isCompactPhone,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                            repeat(columns - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else {
                items(
                    items = gridRows,
                    key = { row -> row.joinToString("_") { it.id } }
                ) { rowItems ->
                    Row(
                        modifier = Modifier
                            .widthIn(max = 840.dp)
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max)
                            .testTag("calculators_grid_row"),
                        horizontalArrangement = Arrangement.spacedBy(gridSpacing)
                    ) {
                        rowItems.forEach { calc ->
                            CalculatorCardItem(
                                calculator = calc,
                                onClick = { onSelectCalculator(calc) },
                                isFavorite = favoriteIds.contains(calc.id),
                                onToggleFavorite = { onToggleFavorite(calc.id) },
                                isCompactGrid = true,
                                isCompactWidth = isCompactPhone,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                        repeat(columns - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            if (filteredList.isEmpty()) {
                item {
                    NexzyStatusBanner(
                        title = if (selectedCategory == CalculatorCategory.FAVORITES) {
                            "No bookmarked calculators yet"
                        } else {
                            "No matching tools found"
                        },
                        message = if (selectedCategory == CalculatorCategory.FAVORITES) {
                            "Tap the star icon on any tool to save it as a favorite!"
                        } else {
                            "No calculators matching '$searchQuery'"
                        },
                        tone = NexzyStatusTone.EMPTY,
                        actionLabel = "Reset Filters",
                        onActionClick = {
                            searchQuery = ""
                            selectedCategory = null
                            selectedToolsGroup = null
                            selectedSixCategory = null
                            selectedCampaign = null
                        },
                        modifier = Modifier
                            .widthIn(max = 840.dp)
                            .fillMaxWidth()
                    )
                }
            }

            if (searchQuery.isBlank()) {
                item(key = "calculators_faq_section") {
                    CalculatorsFaqSection(
                        onOpenCalculator = onSelectCalculator,
                        activeCategory = selectedSixCategory,
                        modifier = Modifier
                            .widthIn(max = 840.dp)
                            .fillMaxWidth()
                    )
                }
            }
        }
    }

    if (showComparisonSheet) {
        SideBySideComparisonSheet(
            onDismiss = { showComparisonSheet = false }
        )
    }
}
