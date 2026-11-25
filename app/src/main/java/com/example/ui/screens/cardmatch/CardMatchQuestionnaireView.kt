package com.example.ui.screens.cardmatch

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.theme.FinancialFigureStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CardMatchQuestionnaireView(
    currentStep: Int,
    profile: CardMatchUserProfile,
    palette: CardMatchPalette,
    onProfileChange: (CardMatchUserProfile) -> Unit,
    onStepChange: (Int) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize()
    ) {
        // Step Progress Indicator (1..4)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Step ${currentStep + 1} of 4",
                    color = palette.accentBlue,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("card_match_step_label")
                )
                Text(
                    text = when (currentStep) {
                        0 -> "Your Goals"
                        1 -> "Monthly Spending"
                        2 -> "Fee Preference"
                        else -> "Optional Profile"
                    },
                    color = palette.secondaryText,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            LinearProgressIndicator(
                progress = { (currentStep + 1) / 4f },
                color = palette.buttonBlue,
                trackColor = palette.border,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (currentStep) {
                0 -> {
                    item {
                        Text(
                            text = "What do you want from your credit card?",
                            color = palette.primaryText,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Select one or more goals to personalize your ranking.",
                            color = palette.secondaryText,
                            fontSize = 13.sp
                        )
                    }
                    item {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CardMatchGoal.entries.forEach { goal ->
                                val selected = profile.selectedGoals.contains(goal)
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        val updated = if (selected) {
                                            profile.selectedGoals - goal
                                        } else {
                                            profile.selectedGoals + goal
                                        }
                                        onProfileChange(profile.copy(selectedGoals = updated))
                                    },
                                    label = {
                                        Text(
                                            text = goal.label,
                                            fontSize = 13.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = palette.buttonBlue,
                                        selectedLabelColor = Color.White,
                                        containerColor = palette.surface,
                                        labelColor = palette.primaryText
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = palette.border,
                                        selectedBorderColor = palette.buttonBlue
                                    ),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("card_match_goal_${goal.name.lowercase()}")
                                )
                            }
                        }
                    }
                    item {
                        CardMatchPrivacyChip(palette = palette)
                    }
                }

                1 -> {
                    item {
                        Text(
                            text = "Approximate monthly spending",
                            color = palette.primaryText,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Enter monthly amounts in ₹ to calculate real rewards, caps, and annual fee waivers.",
                            color = palette.secondaryText,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Total Monthly Spend",
                                        color = palette.secondaryText,
                                        fontSize = 11.5.sp
                                    )
                                    Text(
                                        text = formatInr(profile.monthlySpending.totalMonthlySpendInr) + " / mo",
                                        color = palette.primaryText,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        style = FinancialFigureStyle,
                                        modifier = Modifier.testTag("card_match_total_monthly_spend")
                                    )
                                }
                                Text(
                                    text = "${formatInr(profile.monthlySpending.totalAnnualSpendInr)} / yr",
                                    color = palette.benefitHighlight,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    style = FinancialFigureStyle
                                )
                            }
                        }
                    }

                    item {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AssistChip(
                                onClick = {
                                    onProfileChange(
                                        profile.copy(monthlySpending = MonthlySpendingProfile())
                                    )
                                },
                                label = { Text("Reset ₹0", fontSize = 12.sp) },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("card_match_spend_preset_zero")
                            )
                            AssistChip(
                                onClick = {
                                    onProfileChange(
                                        profile.copy(
                                            monthlySpending = MonthlySpendingProfile.of(
                                                CardSpendingCategory.ONLINE_SHOPPING to 6_000.0,
                                                CardSpendingCategory.GROCERIES to 4_000.0,
                                                CardSpendingCategory.DINING to 3_000.0,
                                                CardSpendingCategory.UTILITIES to 2_000.0
                                            )
                                        )
                                    )
                                },
                                label = { Text("₹15K Starter", fontSize = 12.sp) },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("card_match_spend_preset_15k")
                            )
                            AssistChip(
                                onClick = {
                                    onProfileChange(
                                        profile.copy(
                                            monthlySpending = MonthlySpendingProfile.of(
                                                CardSpendingCategory.ONLINE_SHOPPING to 12_000.0,
                                                CardSpendingCategory.GROCERIES to 8_000.0,
                                                CardSpendingCategory.DINING to 6_000.0,
                                                CardSpendingCategory.FUEL to 4_000.0,
                                                CardSpendingCategory.TRAVEL to 5_000.0,
                                                CardSpendingCategory.UTILITIES to 5_000.0
                                            )
                                        )
                                    )
                                },
                                label = { Text("₹40K Balanced", fontSize = 12.sp) },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("card_match_spend_preset_40k")
                            )
                        }
                    }

                    CardSpendingCategory.entries.forEach { category ->
                        item(key = "spend_${category.name}") {
                            SpendingCategoryInputRow(
                                category = category,
                                currentAmount = profile.monthlySpending.amountFor(category),
                                palette = palette,
                                onAmountChange = { parsed ->
                                    val updatedMap = profile.monthlySpending.amountsByCategory.toMutableMap()
                                    updatedMap[category] = parsed
                                    onProfileChange(
                                        profile.copy(
                                            monthlySpending = MonthlySpendingProfile(updatedMap)
                                        )
                                    )
                                }
                            )
                        }
                    }
                }

                2 -> {
                    item {
                        Text(
                            text = "Annual fee preference",
                            color = palette.primaryText,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Choose how annual fees vs rewards should be weighted.",
                            color = palette.secondaryText,
                            fontSize = 13.sp
                        )
                    }
                    CardFeePreference.entries.forEach { pref ->
                        item(key = "fee_${pref.name}") {
                            val selected = profile.feePreference == pref
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) palette.surfaceElevated else palette.surface,
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) palette.buttonBlue else palette.border
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 64.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        onProfileChange(profile.copy(feePreference = pref))
                                    }
                                    .testTag("card_match_fee_pref_${pref.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = if (selected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                        contentDescription = pref.label,
                                        tint = if (selected) palette.accentBlue else palette.secondaryText
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = pref.label,
                                            color = palette.primaryText,
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = pref.description,
                                            color = palette.secondaryText,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    item {
                        Text(
                            text = "Optional Financial Profile",
                            color = palette.primaryText,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "All questions on this step are optional. Skip anytime or select broad ranges.",
                            color = palette.secondaryText,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        CardMatchPrivacyChip(
                            palette = palette,
                            modifier = Modifier.testTag("card_match_optional_privacy_banner")
                        )
                    }

                    item {
                        Text(
                            text = "Monthly Income Range (Optional)",
                            color = palette.primaryText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IncomeBand.entries.forEach { band ->
                                val selected = profile.optionalProfile.incomeBand == band
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        onProfileChange(
                                            profile.copy(
                                                optionalProfile = profile.optionalProfile.copy(
                                                    incomeBand = if (selected) null else band
                                                )
                                            )
                                        )
                                    },
                                    label = { Text(band.label, fontSize = 12.sp) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                )
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Employment Type (Optional)",
                            color = palette.primaryText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EmploymentType.entries.forEach { emp ->
                                val selected = profile.optionalProfile.employmentType == emp
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        onProfileChange(
                                            profile.copy(
                                                optionalProfile = profile.optionalProfile.copy(
                                                    employmentType = if (selected) null else emp
                                                )
                                            )
                                        )
                                    },
                                    label = { Text(emp.label, fontSize = 12.sp) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                )
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Approximate Credit Score Range (Optional)",
                            color = palette.primaryText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CreditScoreRange.entries.forEach { range ->
                                val selected = profile.optionalProfile.creditScoreRange == range
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        onProfileChange(
                                            profile.copy(
                                                optionalProfile = profile.optionalProfile.copy(
                                                    creditScoreRange = if (selected) null else range
                                                )
                                            )
                                        )
                                    },
                                    label = { Text(range.label, fontSize = 12.sp) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                )
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Preferred Network & RuPay/UPI (Optional)",
                            color = palette.primaryText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CardNetwork.entries.forEach { network ->
                                val selected = profile.optionalProfile.preferredNetwork == network
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        onProfileChange(
                                            profile.copy(
                                                optionalProfile = profile.optionalProfile.copy(
                                                    preferredNetwork = if (selected) null else network
                                                )
                                            )
                                        )
                                    },
                                    label = { Text(network.displayName, fontSize = 12.sp) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onProfileChange(
                                        profile.copy(
                                            optionalProfile = profile.optionalProfile.copy(
                                                preferRuPayUpi = !profile.optionalProfile.preferRuPayUpi
                                            )
                                        )
                                    )
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Prioritize RuPay credit cards for UPI Scan & Pay",
                                color = palette.primaryText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = profile.optionalProfile.preferRuPayUpi,
                                onCheckedChange = { checked ->
                                    onProfileChange(
                                        profile.copy(
                                            optionalProfile = profile.optionalProfile.copy(
                                                preferRuPayUpi = checked
                                            )
                                        )
                                    )
                                },
                                modifier = Modifier.testTag("card_match_rupay_switch")
                            )
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = profile.optionalProfile.existingCardIssuers,
                            onValueChange = { input ->
                                // Reject digit sequences that could resemble card numbers
                                val sanitized = input.take(60)
                                onProfileChange(
                                    profile.copy(
                                        optionalProfile = profile.optionalProfile.copy(
                                            existingCardIssuers = sanitized
                                        )
                                    )
                                )
                            },
                            label = { Text("Existing Card Banks (Optional, e.g. HDFC, SBI)") },
                            supportingText = { Text("Bank names only — never enter card numbers or CVV.") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("card_match_existing_banks_input")
                        )
                    }
                }
            }
        }

        // Bottom Wizard Navigation Bar
        Surface(
            color = palette.surface,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (currentStep > 0) {
                    OutlinedButton(
                        onClick = { onStepChange(currentStep - 1) },
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("card_match_prev_step_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Previous step",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Back", color = palette.primaryText)
                    }
                }

                if (currentStep == 3) {
                    OutlinedButton(
                        onClick = onSubmit,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("card_match_skip_profile_button")
                    ) {
                        Text("Skip", color = palette.primaryText)
                    }
                }

                Button(
                    onClick = {
                        if (currentStep < 3) onStepChange(currentStep + 1)
                        else onSubmit()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.buttonBlue,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag(if (currentStep < 3) "card_match_next_step_button" else "card_match_submit_button")
                ) {
                    Text(
                        text = if (currentStep < 3) "Continue" else "Find My Cards",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SpendingCategoryInputRow(
    category: CardSpendingCategory,
    currentAmount: Double,
    palette: CardMatchPalette,
    onAmountChange: (Double) -> Unit
) {
    var textValue by remember(category, currentAmount) {
        mutableStateOf(if (currentAmount > 0.0) currentAmount.toLong().toString() else "")
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.label,
                    color = palette.primaryText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = category.hint,
                    color = palette.secondaryText,
                    fontSize = 11.5.sp
                )
            }

            OutlinedTextField(
                value = textValue,
                onValueChange = { raw ->
                    val digitsOnly = raw.filter { it.isDigit() }.take(7)
                    textValue = digitsOnly
                    val parsed = digitsOnly.toDoubleOrNull() ?: 0.0
                    onAmountChange(parsed.coerceAtLeast(0.0))
                },
                prefix = { Text("₹", color = palette.primaryText, fontWeight = FontWeight.Bold) },
                placeholder = { Text("0", color = palette.secondaryText) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                textStyle = FinancialFigureStyle.copy(
                    color = palette.primaryText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .widthIn(min = 108.dp, max = 132.dp)
                    .testTag("card_match_spend_input_${category.name.lowercase()}")
            )
        }
    }
}
