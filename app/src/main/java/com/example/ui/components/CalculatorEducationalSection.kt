package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.utils.CurrencyFormatter
import java.math.BigDecimal

/**
 * Live "in words" hint displayed under currency input fields (e.g., "12.5 Lakh", "1.25 Crore").
 */
@Composable
fun InWordsAmountHint(
    amount: BigDecimal,
    modifier: Modifier = Modifier
) {
    if (amount > BigDecimal.ZERO) {
        val inWords = CurrencyFormatter.formatInWords(amount)
        Text(
            text = "≈ $inWords",
            color = EmeraldLight,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            modifier = modifier.padding(start = 4.dp, top = 2.dp)
        )
    }
}

/**
 * Expandable "How this is calculated" component with mathematical formula and worked numerical example.
 */
@Composable
fun HowItIsCalculatedCard(
    formulaTitle: String,
    formulaExpression: String,
    workedExampleTitle: String,
    workedExampleDetails: List<String>,
    modifier: Modifier = Modifier,
    initialExpanded: Boolean = false
) {
    var isExpanded by remember { mutableStateOf(initialExpanded) }
    val isDark = LocalIsDarkTheme.current

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("how_it_is_calculated_card"),
        cornerRadius = 14.dp,
        backgroundColor = if (isDark) Color(0xEE111827) else Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, GlassBorderSubtle)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isExpanded = !isExpanded }
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MenuBook,
                        contentDescription = null,
                        tint = EmeraldLight,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "How this is calculated",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }

                Icon(
                    imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (isExpanded) "Collapse" else "Expand",
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = Color(0x1AFFFFFF))

                    // Formula Block
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "FORMULA",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = LimeAccent,
                            letterSpacing = 0.5.sp
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isDark) Color(0x40000000) else Color(0xFFE2E8F0),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = formulaExpression,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    // Worked Example Block
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = workedExampleTitle.uppercase(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldLight,
                            letterSpacing = 0.5.sp
                        )
                        workedExampleDetails.forEach { step ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("•", color = EmeraldLight, fontSize = 12.sp)
                                Text(
                                    text = step,
                                    fontSize = 12.sp,
                                    color = TextSecondary,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Standardized Fintech Disclaimer required for all financial tools.
 */
@Composable
fun EducationalDisclaimerCard(
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isDark) Color(0x1F64748B) else Color(0xFFF1F5F9),
        border = BorderStroke(1.dp, Color(0x2264748B)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = "Disclaimer",
                tint = TextMuted,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Educational estimate only, not financial, tax or legal advice.",
                fontSize = 11.sp,
                color = TextMuted,
                lineHeight = 15.sp,
                fontWeight = FontWeight.Normal
            )
        }
    }
}
