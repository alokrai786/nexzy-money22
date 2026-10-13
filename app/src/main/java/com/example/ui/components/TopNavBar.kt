package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CalculatorType
import com.example.ui.theme.*

enum class AppNavTab(val title: String) {
    HOME("Home"),
    SIP_CALC("SIP Calculator"),
    CALCULATORS("All Calculators"),
    AI_ADVISOR("AI Advisor"),
    GUIDES("Financial Guides"),
    ABOUT("About")
}

@Composable
fun TopNavBar(
    selectedTab: AppNavTab,
    onTabSelected: (AppNavTab) -> Unit,
    onExploreCalculatorsClick: () -> Unit,
    onOpenCalculator: (CalculatorType) -> Unit,
    onOpenSecuritySettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var isSearchActive by remember { mutableStateOf(false) }

    val matchingCalculators = remember(searchQuery) {
        if (searchQuery.isBlank()) emptyList()
        else {
            CalculatorType.entries.filter { calc ->
                calc.title.contains(searchQuery, ignoreCase = true) ||
                calc.shortDesc.contains(searchQuery, ignoreCase = true) ||
                calc.category.title.contains(searchQuery, ignoreCase = true) ||
                (calc.badge != null && calc.badge.contains(searchQuery, ignoreCase = true))
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(DarkBg.copy(alpha = 0.95f))
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        // Main Brand Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Brand Logo & Name
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        searchQuery = ""
                        isSearchActive = false
                        onTabSelected(AppNavTab.HOME)
                    }
                    .testTag("brand_logo_title")
            ) {
                Image(
                    painter = painterResource(id = R.drawable.nexzy_logo),
                    contentDescription = "NexzyMoney Logo",
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .border(1.dp, GlassBorderEmerald, CircleShape),
                    contentScale = ContentScale.Crop
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "NEXZY",
                            color = TextPrimary,
                            fontWeight = FontWeight.Black,
                            fontSize = 17.sp,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = "MONEY",
                            color = EmeraldPrimary,
                            fontWeight = FontWeight.Black,
                            fontSize = 17.sp,
                            letterSpacing = 0.5.sp
                        )
                    }
                    Text(
                        text = "FINANCIAL DASHBOARD",
                        color = TextMuted,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                // Security / Biometric Protection Quick Button
                IconButton(
                    onClick = onOpenSecuritySettings,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x1F10B981))
                        .border(1.dp, GlassBorderEmerald, RoundedCornerShape(10.dp))
                        .testTag("top_bar_security_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = "App Security & Biometric Lock",
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Prominent "Explore Calculators" Action Button
                Button(
                    onClick = onExploreCalculatorsClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = Color(0xFF032219)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("explore_calculators_cta_top")
                ) {
                    Icon(
                        imageVector = Icons.Default.Calculate,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "All Tools (${CalculatorType.entries.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // ==============================================================
        // TOP GLOBAL SEARCH BAR
        // ==============================================================
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    isSearchActive = it.isNotBlank()
                },
                placeholder = {
                    Text(
                        text = "Search ${CalculatorType.entries.size} calculators (e.g. Crorepati SIP, SWP, Tax, EMI)...",
                        color = TextMuted,
                        fontSize = 12.sp
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search Calculators",
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                searchQuery = ""
                                isSearchActive = false
                            },
                            modifier = Modifier.testTag("top_search_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Clear Search",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldPrimary,
                    unfocusedBorderColor = GlassBorderEmerald,
                    focusedContainerColor = DarkSurfaceElevated,
                    unfocusedContainerColor = Color(0xCC111B29),
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("top_search_bar_input")
            )

            // Popular Quick-Search Suggestions (visible when user focuses or enters search)
            AnimatedVisibility(visible = searchQuery.isEmpty() && isSearchActive) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("SIP", "HRA", "Tax", "Car Loan", "NPS", "EPF", "Crypto", "Rent vs Buy", "CAGR").forEach { tag ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0x2210B981))
                                .border(1.dp, Color(0x3310B981), RoundedCornerShape(12.dp))
                                .clickable {
                                    searchQuery = tag
                                    isSearchActive = true
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = tag,
                                color = SageGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Live Search Results Dropdown List
            AnimatedVisibility(visible = searchQuery.isNotBlank()) {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .testTag("top_search_results_container"),
                    cornerRadius = 16.dp,
                    borderBrush = androidx.compose.ui.graphics.Brush.linearGradient(
                        listOf(EmeraldPrimary, GlassBorderEmerald)
                    ),
                    backgroundColor = DarkSurfaceElevated
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Found ${matchingCalculators.size} matching calculator${if (matchingCalculators.size != 1) "s" else ""}:",
                                color = LimeAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Tap to open",
                                color = TextMuted,
                                fontSize = 10.sp
                            )
                        }

                        if (matchingCalculators.isEmpty()) {
                            Text(
                                text = "No calculators matching '$searchQuery'. Try 'SIP', 'Tax', 'Loan' or 'Retirement'.",
                                color = TextSecondary,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        } else {
                            matchingCalculators.take(5).forEach { calc ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0x18FFFFFF))
                                        .clickable {
                                            searchQuery = ""
                                            isSearchActive = false
                                            onOpenCalculator(calc)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                        .testTag("search_result_${calc.id}"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0x3310B981)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = calc.icon,
                                            contentDescription = null,
                                            tint = EmeraldPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = calc.title,
                                                color = TextPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (calc.badge != null) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(Color(0x33A3E635))
                                                        .padding(horizontal = 5.dp, vertical = 1.dp)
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
                                            text = calc.shortDesc,
                                            color = TextSecondary,
                                            fontSize = 11.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            if (matchingCalculators.size > 5) {
                                TextButton(
                                    onClick = {
                                        searchQuery = ""
                                        isSearchActive = false
                                        onExploreCalculatorsClick()
                                    },
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                ) {
                                    Text(
                                        text = "View all ${matchingCalculators.size} results in Tools Catalog",
                                        color = EmeraldLight,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Horizontal Navigation Tabs Row (Responsive)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppNavTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (isSelected) EmeraldPrimary.copy(alpha = 0.15f)
                            else Color(0x11FFFFFF)
                        )
                        .border(
                            width = 1.dp,
                            color = if (isSelected) EmeraldPrimary else Color(0x1AFFFFFF),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .clickable { onTabSelected(tab) }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("nav_tab_${tab.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.title,
                        color = if (isSelected) EmeraldLight else TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        HorizontalDivider(
            color = Color(0x14FFFFFF),
            thickness = 1.dp,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}
