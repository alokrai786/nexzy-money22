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
import androidx.compose.material.icons.filled.AccountBalance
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

import androidx.compose.material.icons.filled.Whatshot

enum class AppNavTab(val title: String) {
    HOME("Home"),
    REMINDERS("Reminders"),
    SIP_CALC("SIP Calculator"),
    FIRE_CALC("FIRE Calculator"),
    LOAN_EMI("Loan EMI"),
    CALCULATORS("Calculators"),
    FAVORITES("Favorites"),
    SAVED("Saved"),
    PROFILE("Profile"),
    HISTORY("History"),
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
    themeMode: ThemeMode = ThemeMode.LIGHT,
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
                        .background(if (isDark) Color(0x2200F2FE) else Color(0x1F0891B2))
                        .border(1.dp, GlassBorderEmerald, RoundedCornerShape(10.dp))
                        .testTag("explore_calculators_cta_top")
                ) {
                    BadgedBox(
                        badge = {
                            Badge(
                                containerColor = if (isDark) Color(0xFFFF2E93) else GenZPink,
                                contentColor = Color.White,
                                modifier = Modifier.offset(x = (-4).dp, y = 4.dp)
                            ) {
                                Text(
                                    text = "${CalculatorType.enabledCalculators.size}",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Calculate,
                            contentDescription = "All Tools (${CalculatorType.enabledCalculators.size})",
                            tint = if (isDark) Color(0xFF00F2FE) else FiroziPrimary,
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
            val visibleTabs = listOf(
                AppNavTab.REMINDERS,
                AppNavTab.SIP_CALC,
                AppNavTab.FIRE_CALC,
                AppNavTab.LOAN_EMI,
                AppNavTab.GUIDES,
                AppNavTab.AI_ADVISOR,
                AppNavTab.ABOUT
            )
            visibleTabs.forEach { tab ->
                val isSelected = tab == selectedTab
                val isFireTab = tab == AppNavTab.FIRE_CALC
                val isLoanEmiTab = tab == AppNavTab.LOAN_EMI

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            when {
                                isSelected -> if (isDark) Color(0x3300F2FE) else Color(0xFFE0F2FE) // Firozi ice
                                isFireTab -> if (isDark) Color(0x26FF2E93) else Color(0xFFFCE7F3) // Gen-Z Pink soft
                                isLoanEmiTab -> if (isDark) Color(0x1F38BDF8) else Color(0xFFF0F9FF)
                                else -> ChipUnselectedBg
                            }
                        )
                        .border(
                            width = if (isSelected || isFireTab || isLoanEmiTab) 1.2.dp else 1.dp,
                            color = when {
                                isSelected -> if (isDark) Color(0xFF00F2FE) else FiroziPrimary
                                isFireTab -> if (isDark) Color(0x66FF2E93) else GenZPink.copy(alpha = 0.5f)
                                isLoanEmiTab -> if (isDark) Color(0x6638BDF8) else Color(0xFF38BDF8).copy(alpha = 0.5f)
                                else -> ChipUnselectedBorder
                            },
                            shape = RoundedCornerShape(20.dp)
                        )
                        .clickable {
                            if (tab == AppNavTab.FIRE_CALC) {
                                onOpenCalculator(CalculatorType.FIRE_ENGINE)
                            } else {
                                onTabSelected(tab)
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                        .testTag("nav_tab_${tab.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    if (isFireTab) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Whatshot,
                                contentDescription = "FIRE Calculator",
                                tint = if (isDark) Color(0xFFFF2E93) else GenZPink,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "FIRE Calc",
                                color = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isDark) Color(0xFFFF2E93) else GenZPink
                            ) {
                                Text(
                                    text = "🔥",
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                    } else if (isLoanEmiTab) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountBalance,
                                contentDescription = "Loan EMI",
                                tint = if (isSelected) (if (isDark) Color(0xFF00F2FE) else FiroziPrimary) else Color(0xFF38BDF8),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Loan EMI",
                                color = if (isSelected) (if (isDark) Color(0xFF00F2FE) else FiroziPrimary) else (if (isDark) Color(0xFFE2E8F0) else Color(0xFF0F172A)),
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                            )
                        }
                    } else {
                        Text(
                            text = tab.title,
                            color = if (isSelected) (if (isDark) Color(0xFF00F2FE) else FiroziPrimary) else TextSecondary,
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
