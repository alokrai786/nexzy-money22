package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CalculatorCategory
import com.example.model.CalculatorType
import com.example.ui.components.CalculatorCardItem
import com.example.ui.components.SideBySideComparisonSheet
import com.example.ui.theme.*

@Composable
fun CalculatorsScreen(
    onSelectCalculator: (CalculatorType) -> Unit,
    favoriteIds: Set<String> = emptySet(),
    onToggleFavorite: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(CalculatorCategory.ALL) }
    var showComparisonSheet by remember { mutableStateOf(false) }

    val filteredList = remember(searchQuery, selectedCategory, favoriteIds) {
        CalculatorType.entries.filter { calc ->
            val matchesCategory = when (selectedCategory) {
                CalculatorCategory.ALL -> true
                CalculatorCategory.FAVORITES -> favoriteIds.contains(calc.id)
                else -> calc.category == selectedCategory
            }
            val matchesSearch = searchQuery.isBlank() ||
                    calc.title.contains(searchQuery, ignoreCase = true) ||
                    calc.shortDesc.contains(searchQuery, ignoreCase = true)
            matchesCategory && matchesSearch
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "ALL CALCULATORS",
                    color = LimeAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "Financial Calculation Suite",
                    color = TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "Choose from ${CalculatorType.entries.size} specialized tools covering investments, loans, taxes, and retirement.",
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
                placeholder = { Text("Search calculators (e.g. SIP, Tax, EMI)", color = TextMuted, fontSize = 13.sp) },
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = EmeraldPrimary)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear", tint = TextSecondary)
                        }
                    }
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldPrimary,
                    unfocusedBorderColor = GlassBorderSubtle,
                    focusedContainerColor = DarkSurfaceElevated,
                    unfocusedContainerColor = DarkSurfaceElevated,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("calculator_search_input")
            )
        }

        // Category Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CalculatorCategory.entries.forEach { category ->
                    val isSelected = category == selectedCategory
                    val chipTitle = if (category == CalculatorCategory.FAVORITES) {
                        "★ Favorites (${favoriteIds.size})"
                    } else category.title

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (isSelected) {
                                    if (category == CalculatorCategory.FAVORITES) Color(0x33FBBF24)
                                    else EmeraldPrimary.copy(alpha = 0.2f)
                                } else Color(0x14FFFFFF)
                            )
                            .border(
                                width = 1.dp,
                                color = if (isSelected) {
                                    if (category == CalculatorCategory.FAVORITES) Color(0xFFFBBF24)
                                    else EmeraldPrimary
                                } else Color(0x1AFFFFFF),
                                shape = RoundedCornerShape(20.dp)
                            )
                            .clickable { selectedCategory = category }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("filter_chip_${category.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = chipTitle,
                            color = if (isSelected) {
                                if (category == CalculatorCategory.FAVORITES) Color(0xFFFBBF24)
                                else EmeraldLight
                            } else TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Side-by-Side Product Comparison Tool Banner
        item {
            Surface(
                onClick = { showComparisonSheet = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_side_by_side_comparison_banner"),
                shape = RoundedCornerShape(14.dp),
                color = Color(0x1F10B981),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x4410B981))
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
                                tint = LimeAccent,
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
                            .background(Color(0x33A3E635))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Compare",
                            color = LimeAccent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Calculators List
        items(filteredList, key = { it.id }) { calc ->
            CalculatorCardItem(
                calculator = calc,
                onClick = { onSelectCalculator(calc) },
                isFavorite = favoriteIds.contains(calc.id),
                onToggleFavorite = { onToggleFavorite(calc.id) }
            )
        }

        if (filteredList.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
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

    if (showComparisonSheet) {
        SideBySideComparisonSheet(
            onDismiss = { showComparisonSheet = false }
        )
    }
}
