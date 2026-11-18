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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CalculatorCategory
import com.example.model.CalculatorType
import com.example.model.CampaignPack
import com.example.ui.components.CalculatorCardItem
import com.example.ui.components.GlassCard
import com.example.ui.components.SideBySideComparisonSheet
import com.example.ui.theme.*

@Composable
fun CalculatorsScreen(
    onSelectCalculator: (CalculatorType) -> Unit,
    favoriteIds: Set<String> = emptySet(),
    onToggleFavorite: (String) -> Unit = {},
    initialCampaign: CampaignPack? = null,
    initialCategory: CalculatorCategory? = null,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember(initialCategory) { mutableStateOf<CalculatorCategory?>(initialCategory) }
    var selectedCampaign by remember(initialCampaign) { mutableStateOf(initialCampaign) }
    var showComparisonSheet by remember { mutableStateOf(false) }
    val isDark = LocalIsDarkTheme.current

    val filteredList = remember(searchQuery, selectedCategory, selectedCampaign, favoriteIds) {
        CalculatorType.enabledCalculators.filter { calc ->
            val matchesCampaign = selectedCampaign == null || selectedCampaign!!.activeCalculators.contains(calc)
            val matchesCategory = when {
                selectedCategory == null -> true
                selectedCategory == CalculatorCategory.ALL -> true
                selectedCategory == CalculatorCategory.FAVORITES -> favoriteIds.contains(calc.id)
                else -> calc.category == selectedCategory
            }
            val matchesSearch = searchQuery.isBlank() ||
                calc.title.contains(searchQuery, ignoreCase = true) ||
                calc.shortDesc.contains(searchQuery, ignoreCase = true) ||
                calc.category.title.contains(searchQuery, ignoreCase = true) ||
                calc.id.contains(searchQuery, ignoreCase = true)
            matchesCampaign && matchesCategory && matchesSearch
        }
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
                .padding(horizontal = horizontalPadding),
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
                        text = "FINANCIAL CALCULATION SUITE",
                        color = if (isDark) LimeAccent else EmeraldDark,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = when {
                            selectedCampaign != null -> selectedCampaign!!.title
                            selectedCategory != null && selectedCategory != CalculatorCategory.ALL -> selectedCategory!!.title
                            else -> "All Financial Tools"
                        },
                        color = TextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = if (selectedCampaign != null)
                            selectedCampaign!!.headline
                        else
                            "Grouped into categories and searchable across all ${CalculatorType.enabledCalculators.size} calculators.",
                        color = TextSecondary,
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
                            text = "Search all ${CalculatorType.enabledCalculators.size} calculators (FIRE, Stock P&L, Gold...)",
                            color = TextMuted,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.Search, contentDescription = "Search calculators", tint = EmeraldPrimary)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear search", tint = TextSecondary)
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
                        .widthIn(max = 840.dp)
                        .fillMaxWidth()
                        .testTag("calculator_search_input")
                )
            }

        // Original 4 Category Filter Chips (Architecture Preserved)
        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val categoryOptions = listOf(
                    CalculatorCategory.ALL,
                    CalculatorCategory.INVESTING,
                    CalculatorCategory.LOANS_TAX,
                    CalculatorCategory.GOLD,
                    CalculatorCategory.CAREER_GOALS
                )
                categoryOptions.forEach { cat ->
                    val isCatSelected = (selectedCategory == cat) || (cat == CalculatorCategory.ALL && selectedCategory == null && selectedCampaign == null)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isCatSelected) {
                            if (isDark) Color(0x338B5CF6) else Color(0xFFEDE9FE)
                        } else ChipUnselectedBg,
                        border = androidx.compose.foundation.BorderStroke(
                            width = if (isCatSelected) 1.5.dp else 1.dp,
                            color = if (isCatSelected) (if (isDark) Color(0xFFA78BFA) else Color(0xFF7C3AED)) else ChipUnselectedBorder
                        ),
                        modifier = Modifier
                            .clickable {
                                selectedCampaign = null
                                selectedCategory = if (cat == CalculatorCategory.ALL) null else cat
                            }
                            .testTag("category_chip_${cat.name.lowercase()}")
                    ) {
                        Text(
                            text = cat.title,
                            color = if (isCatSelected) (if (isDark) Color(0xFFDDD6FE) else Color(0xFF5B21B6)) else TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (isCatSelected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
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
                    color = TextSecondary,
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
                    // "All 45 Tools" pill
                    val isAllSelected = selectedCampaign == null && selectedCategory == null
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isAllSelected) {
                            if (isDark) EmeraldPrimary.copy(alpha = 0.22f) else Color(0xFFDCFCE7)
                        } else ChipUnselectedBg,
                        border = androidx.compose.foundation.BorderStroke(
                            width = if (isAllSelected) 1.5.dp else 1.dp,
                            color = if (isAllSelected) (if (isDark) EmeraldPrimary else EmeraldDark) else ChipUnselectedBorder
                        ),
                        modifier = Modifier
                            .clickable {
                                selectedCampaign = null
                                selectedCategory = null
                            }
                            .testTag("campaign_chip_all")
                    ) {
                        Text(
                            text = "All Tools (${CalculatorType.enabledCalculators.size})",
                            color = if (isAllSelected) (if (isDark) EmeraldLight else EmeraldDark) else TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (isAllSelected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }

                    // 4 Campaign Packs
                    CampaignPack.entries.forEach { pack ->
                        val isPackSelected = selectedCampaign == pack
                        val packColor = pack.accentColor
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isPackSelected) {
                                if (isDark) packColor.copy(alpha = 0.22f) else packColor.copy(alpha = 0.15f)
                            } else ChipUnselectedBg,
                            border = androidx.compose.foundation.BorderStroke(
                                width = if (isPackSelected) 1.5.dp else 1.dp,
                                color = if (isPackSelected) packColor else ChipUnselectedBorder
                            ),
                            modifier = Modifier
                                .clickable {
                                    selectedCampaign = pack
                                    selectedCategory = null
                                }
                                .testTag("campaign_chip_${pack.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = pack.icon,
                                    contentDescription = null,
                                    tint = if (isPackSelected) packColor else TextSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = pack.title,
                                    color = if (isPackSelected) TextPrimary else TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = if (isPackSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }

                    // Favorites Pill
                    val isFavSelected = selectedCategory == CalculatorCategory.FAVORITES
                    val favAccent = if (LocalIsDarkTheme.current) Color(0xFFFBBF24) else Color(0xFFB45309)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isFavSelected) Color(0x33FBBF24) else ChipUnselectedBg,
                        border = androidx.compose.foundation.BorderStroke(
                            width = if (isFavSelected) 1.5.dp else 1.dp,
                            color = if (isFavSelected) favAccent else ChipUnselectedBorder
                        ),
                        modifier = Modifier
                            .clickable {
                                selectedCategory = CalculatorCategory.FAVORITES
                                selectedCampaign = null
                            }
                            .testTag("campaign_chip_favorites")
                    ) {
                        Text(
                            text = "★ Favorites ($visibleFavoriteCount)",
                            color = if (isFavSelected) favAccent else TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (isFavSelected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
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
                        listOf(pack.accentColor.copy(alpha = 0.6f), GlassBorderSubtle)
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
                                    color = if (isDark) pack.accentColor else Color(0xFF0F172A),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }

                            TextButton(
                                onClick = { selectedCampaign = null },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text("Clear Filter ✕", fontSize = 11.sp, color = TextSecondary)
                            }
                        }

                        Text(
                            text = pack.promotionalChannels,
                            color = TextSecondary,
                            fontSize = 11.sp
                        )

                        // Highlight the 3 flagship calculators in this pack
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pack.activeFeaturedCalculators.forEach { featuredCalc ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isDark) DarkSurfaceElevated else Color(0xFFF1F5F9),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, pack.accentColor.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .clickable { onSelectCalculator(featuredCalc) }
                                        .testTag("featured_pill_${featuredCalc.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = featuredCalc.icon,
                                            contentDescription = null,
                                            tint = if (isDark) pack.accentColor else EmeraldDark,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = featuredCalc.title,
                                            color = TextPrimary,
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
                shape = RoundedCornerShape(14.dp),
                color = if (isDark) Color(0x1F10B981) else Color(0x14059669),
                border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderEmerald)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0x3310B981)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CompareArrows,
                                contentDescription = null,
                                tint = if (isDark) LimeAccent else EmeraldDark,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Side-by-Side Product Comparison",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Compare 2 loan EMIs or 2 investment portfolios",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isDark) Color(0x33A3E635) else Color(0x22059669))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Compare",
                            color = if (isDark) LimeAccent else EmeraldDark,
                            fontSize = 10.sp,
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
                    color = TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
                Text(
                    text = "Tap ★ to favorite",
                    color = TextMuted,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Responsive 4-Column Calculators Grid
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

        if (filteredList.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (selectedCategory == CalculatorCategory.FAVORITES)
                            "No bookmarked calculators yet. Tap the star icon on any tool to save it as a favorite!"
                        else "No calculators matching '$searchQuery'",
                        color = TextMuted,
                        fontSize = 14.sp
                    )
                }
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
