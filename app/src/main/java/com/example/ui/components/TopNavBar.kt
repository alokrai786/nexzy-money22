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

import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Whatshot

enum class AppNavTab(val title: String) {
    HOME("Home"),
    MY_MONEY("My Money"),
    REMINDERS("Reminders"),
    SIP_CALC("SIP Calculator"),
    FIRE_CALC("FIRE Calculator"),
    LOAN_EMI("Loan EMI"),
    LOAN_CARD_EXPLAINER("Loan & Card Terms"),
    CARD_MATCH("CardMatch"),
    CALCULATORS("Tools"),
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
    onOpenProfile: () -> Unit = { onTabSelected(AppNavTab.MY_MONEY) },
    themeMode: ThemeMode = ThemeMode.LIGHT,
    onThemeToggle: () -> Unit = {},
    onSelectThemeMode: (ThemeMode) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colorScheme.surface)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        // Main Brand Header Row (responsive sizing prevents 360dp overflow)
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isCompactWidth = maxWidth < 380.dp
            val hPad = if (isCompactWidth) 12.dp else 16.dp
            val actionGap = if (isCompactWidth) 4.dp else 6.dp
            val actionSize = if (isCompactWidth) 36.dp else 40.dp
            val brandFontSize = if (isCompactWidth) 15.sp else 17.sp

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = hPad, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Brand Logo & Name
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f, fill = false)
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
                            .size(if (isCompactWidth) 32.dp else 36.dp)
                            .clip(CircleShape)
                            .border(1.dp, colorScheme.primary.copy(alpha = 0.45f), CircleShape),
                        contentScale = ContentScale.Crop
                    )

                    Spacer(modifier = Modifier.width(if (isCompactWidth) 6.dp else 10.dp))

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "NEXZY",
                                color = colorScheme.onSurface,
                                fontWeight = FontWeight.Black,
                                fontSize = brandFontSize,
                                letterSpacing = 0.4.sp,
                                maxLines = 1
                            )
                            Text(
                                text = "MONEY",
                                color = if (isDark) LimeAccentBrand else colorScheme.primary,
                                fontWeight = FontWeight.Black,
                                fontSize = brandFontSize,
                                letterSpacing = 0.4.sp,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = "MONEY INTELLIGENCE",
                            color = colorScheme.onSurfaceVariant,
                            fontSize = if (isCompactWidth) 8.sp else 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(actionGap))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    var showThemeMenu by remember { mutableStateOf(false) }

                    // Global Theme Toggle Quick Button & Mode Selector
                    Box {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(colorScheme.surfaceVariant)
                                .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                        ) {
                            IconButton(
                                onClick = onThemeToggle,
                                modifier = Modifier
                                    .size(actionSize)
                                    .testTag("top_bar_theme_toggle_button")
                            ) {
                                Icon(
                                    imageVector = if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                                    contentDescription = if (isDark) "Switch to Light Mode" else "Switch to Dark Mode",
                                    tint = TextGold,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            IconButton(
                                onClick = { showThemeMenu = true },
                                modifier = Modifier
                                    .size(width = if (isCompactWidth) 20.dp else 24.dp, height = actionSize)
                                    .padding(end = 2.dp)
                                    .testTag("top_bar_theme_menu_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "Choose Theme Mode",
                                    tint = colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showThemeMenu,
                            onDismissRequest = { showThemeMenu = false },
                            modifier = Modifier.background(colorScheme.surface)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(text = mode.title, color = colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            Text(text = mode.subtitle, color = colorScheme.onSurfaceVariant, fontSize = 11.sp)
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
                                            tint = if (themeMode == mode) colorScheme.primary else colorScheme.onSurfaceVariant,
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

                    Spacer(modifier = Modifier.width(actionGap))

                    // Security / Biometric Protection Quick Button
                    IconButton(
                        onClick = onOpenSecuritySettings,
                        modifier = Modifier
                            .size(actionSize)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colorScheme.surfaceVariant)
                            .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                            .testTag("top_bar_security_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = "App Security & Biometric Lock",
                            tint = colorScheme.primary,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(actionGap))

                    // Cloud Sync / Account Button
                    IconButton(
                        onClick = onOpenCloudAccount,
                        modifier = Modifier
                            .size(actionSize)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colorScheme.surfaceVariant)
                            .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                            .testTag("top_bar_cloud_sync_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudSync,
                            contentDescription = "Cloud Account & Firebase Sync",
                            tint = TextLimeHighlight,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(actionGap))

                    // Compact All Tools Quick Button with Count Badge
                    IconButton(
                        onClick = onExploreCalculatorsClick,
                        modifier = Modifier
                            .size(actionSize)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colorScheme.primaryContainer)
                            .border(1.dp, colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                            .testTag("explore_calculators_cta_top")
                    ) {
                        BadgedBox(
                            badge = {
                                Badge(
                                    containerColor = if (isDark) LimeAccentBrand else ElectricBlueButton,
                                    contentColor = if (isDark) MidnightNavy else Color.White,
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
                                tint = colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(actionGap))

                    IconButton(
                        onClick = onOpenProfile,
                        modifier = Modifier
                            .size(actionSize)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colorScheme.surfaceVariant)
                            .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                            .testTag("top_bar_profile_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "My Money Settings & Profile",
                            tint = colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Contextual Quick-Utility Bar (no duplicate primary bottom tabs)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val visibleTabs = listOf(
                AppNavTab.LOAN_CARD_EXPLAINER,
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
                                isSelected -> colorScheme.primaryContainer
                                isFireTab -> colorScheme.tertiaryContainer
                                isLoanEmiTab -> colorScheme.secondaryContainer
                                else -> colorScheme.surfaceVariant
                            }
                        )
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = when {
                                isSelected -> colorScheme.primary
                                isFireTab -> colorScheme.tertiary.copy(alpha = 0.55f)
                                isLoanEmiTab -> colorScheme.secondary.copy(alpha = 0.45f)
                                else -> colorScheme.outlineVariant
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
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("nav_tab_${tab.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    if (isFireTab) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Whatshot,
                                contentDescription = "FIRE Calculator",
                                tint = colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "FIRE Calc",
                                color = colorScheme.onTertiaryContainer,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else if (isLoanEmiTab) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountBalance,
                                contentDescription = "Loan EMI",
                                tint = if (isSelected) colorScheme.onPrimaryContainer else colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Loan EMI",
                                color = if (isSelected) colorScheme.onPrimaryContainer else colorScheme.onSecondaryContainer,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                            )
                        }
                    } else {
                        Text(
                            text = tab.title,
                            color = if (isSelected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        HorizontalDivider(
            color = colorScheme.outlineVariant,
            thickness = 1.dp,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}
