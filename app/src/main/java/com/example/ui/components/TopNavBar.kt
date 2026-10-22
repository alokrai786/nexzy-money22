package com.example.ui.components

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
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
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

import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.runtime.*
import com.example.utils.ThemeMode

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
    onOpenCalculator: (CalculatorType) -> Unit = {},
    onOpenSecuritySettings: () -> Unit = {},
    onOpenCloudAccount: () -> Unit = {},
    themeMode: ThemeMode = ThemeMode.DARK,
    onThemeToggle: () -> Unit = {},
    onSelectThemeMode: (ThemeMode) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(NavContainerBg)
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
                var showThemeMenu by remember { mutableStateOf(false) }
                val isDark = LocalIsDarkTheme.current

                // Global Theme Toggle Quick Button & Mode Selector
                Box {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isDark) Color(0x1F10B981) else Color(0x14059669))
                            .border(1.dp, GlassBorderEmerald, RoundedCornerShape(10.dp))
                    ) {
                        IconButton(
                            onClick = onThemeToggle,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("top_bar_theme_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = if (isDark) "Switch to Light Mode" else "Switch to Dark Mode",
                                tint = if (isDark) LimeAccent else EmeraldDark,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        IconButton(
                            onClick = { showThemeMenu = true },
                            modifier = Modifier
                                .size(24.dp)
                                .padding(end = 4.dp)
                                .testTag("top_bar_theme_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = "Choose Theme Mode",
                                tint = if (isDark) LimeAccent else EmeraldDark,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showThemeMenu,
                        onDismissRequest = { showThemeMenu = false },
                        modifier = Modifier.background(DarkSurface)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(text = mode.title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(text = mode.subtitle, color = TextSecondary, fontSize = 11.sp)
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = when (mode) {
                                            ThemeMode.DARK -> Icons.Default.DarkMode
                                            ThemeMode.LIGHT -> Icons.Default.LightMode
                                            ThemeMode.SYSTEM -> Icons.Default.SettingsBrightness
                                        },
                                        contentDescription = null,
                                        tint = if (themeMode == mode) EmeraldPrimary else TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    onSelectThemeMode(mode)
                                    showThemeMenu = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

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

                Spacer(modifier = Modifier.width(6.dp))

                // Cloud Sync / Account Button
                IconButton(
                    onClick = onOpenCloudAccount,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isDark) Color(0x1F10B981) else Color(0x14059669))
                        .border(1.dp, GlassBorderEmerald, RoundedCornerShape(10.dp))
                        .testTag("top_bar_cloud_sync_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudSync,
                        contentDescription = "Cloud Account & Firebase Sync",
                        tint = if (isDark) EmeraldPrimary else EmeraldDark,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Compact All Tools Quick Button with Count Badge
                IconButton(
                    onClick = onExploreCalculatorsClick,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isDark) Color(0x2E10B981) else Color(0x22059669))
                        .border(1.dp, GlassBorderEmerald, RoundedCornerShape(10.dp))
                        .testTag("explore_calculators_cta_top")
                ) {
                    BadgedBox(
                        badge = {
                            Badge(
                                containerColor = if (isDark) EmeraldPrimary else EmeraldDark,
                                contentColor = if (isDark) Color(0xFF022C22) else Color.White,
                                modifier = Modifier.offset(x = (-4).dp, y = 4.dp)
                            ) {
                                Text(
                                    text = "${CalculatorType.entries.size}",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Calculate,
                            contentDescription = "All Tools (${CalculatorType.entries.size})",
                            tint = if (isDark) LimeAccent else EmeraldDark,
                            modifier = Modifier.size(20.dp)
                        )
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
            val isDark = LocalIsDarkTheme.current
            AppNavTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val isToolsTab = tab == AppNavTab.CALCULATORS

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            when {
                                isSelected -> if (isDark) EmeraldPrimary.copy(alpha = 0.2f) else Color(0xFFDCFCE7)
                                isToolsTab -> if (isDark) Color(0x1F10B981) else Color(0x18059669)
                                else -> ChipUnselectedBg
                            }
                        )
                        .border(
                            width = if (isSelected || isToolsTab) 1.2.dp else 1.dp,
                            color = when {
                                isSelected -> if (isDark) EmeraldPrimary else EmeraldDark
                                isToolsTab -> GlassBorderEmerald
                                else -> ChipUnselectedBorder
                            },
                            shape = RoundedCornerShape(20.dp)
                        )
                        .clickable { onTabSelected(tab) }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                        .testTag("nav_tab_${tab.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    if (isToolsTab) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Calculate,
                                contentDescription = null,
                                tint = if (isSelected) (if (isDark) LimeAccent else EmeraldDark) else (if (isDark) EmeraldPrimary else EmeraldDark),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "All Tools",
                                color = if (isSelected) (if (isDark) EmeraldLight else EmeraldDark) else TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) (if (isDark) EmeraldPrimary else EmeraldDark) else (if (isDark) Color(0x3310B981) else Color(0x22059669))
                            ) {
                                Text(
                                    text = "${CalculatorType.entries.size}",
                                    color = if (isSelected) (if (isDark) Color(0xFF022C22) else Color.White) else (if (isDark) LimeAccent else EmeraldDark),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    } else {
                        Text(
                            text = tab.title,
                            color = if (isSelected) (if (isDark) EmeraldLight else EmeraldDark) else TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        HorizontalDivider(
            color = DividerColor,
            thickness = 1.dp,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}
