package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AppDatabase
import com.example.data.local.entity.SavedCalculationPlanEntity
import com.example.data.repository.SavedCalculationPlanRepository
import com.example.model.CalculatorType
import com.example.ui.components.NexzyStatusBanner
import com.example.ui.components.NexzyStatusTone
import com.example.ui.theme.*
import com.example.utils.CurrencyFormatter
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun SavedPlansView(
    onOpenCalculator: ((CalculatorType) -> Unit)? = null,
    modifier: Modifier = Modifier,
    embedInParentScroll: Boolean = false
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val database = remember { AppDatabase.getInstance(context) }
    val repository = remember { SavedCalculationPlanRepository(database.savedCalculationPlanDao()) }

    val allPlans by repository.allPlans.collectAsState(initial = emptyList())
    var selectedFilter by remember { mutableStateOf("ALL") } // "ALL", "FIRE_ENGINE", "LOAN_SWITCH", "OTHER"
    var planToDelete by remember { mutableStateOf<SavedCalculationPlanEntity?>(null) }
    var selectedForCompare by remember { mutableStateOf<List<SavedCalculationPlanEntity>>(emptyList()) }
    var showCompareModal by remember { mutableStateOf(false) }

    val otherPlansCount = remember(allPlans) {
        allPlans.count { it.planType != "FIRE_ENGINE" && it.planType != "LOAN_SWITCH" }
    }

    val filteredPlans = remember(allPlans, selectedFilter) {
        when (selectedFilter) {
            "FIRE_ENGINE" -> allPlans.filter { it.planType == "FIRE_ENGINE" }
            "LOAN_SWITCH" -> allPlans.filter { it.planType == "LOAN_SWITCH" }
            "OTHER" -> allPlans.filter { it.planType != "FIRE_ENGINE" && it.planType != "LOAN_SWITCH" }
            else -> allPlans
        }
    }

    val containerModifier = if (embedInParentScroll) {
        modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .testTag("saved_plans_view")
    } else {
        modifier
            .fillMaxSize()
            .background(DarkBg)
            .padding(16.dp)
            .testTag("saved_plans_view")
    }

    Column(
        modifier = containerModifier
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Saved Scenarios",
                    color = TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Deliberately saved financial plans (${allPlans.size})",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 12.sp
                )
            }

            if (selectedForCompare.size == 2) {
                Button(
                    onClick = { showCompareModal = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricBlueButton,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("compare_plans_button")
                ) {
                    Icon(Icons.Default.CompareArrows, contentDescription = "Compare", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Compare (2)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Filter Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChipTab(
                text = "All (${allPlans.size})",
                selected = selectedFilter == "ALL",
                onClick = { selectedFilter = "ALL" }
            )
            FilterChipTab(
                text = "FIRE (${allPlans.count { it.planType == "FIRE_ENGINE" }})",
                selected = selectedFilter == "FIRE_ENGINE",
                onClick = { selectedFilter = "FIRE_ENGINE" }
            )
            FilterChipTab(
                text = "Loan Switch (${allPlans.count { it.planType == "LOAN_SWITCH" }})",
                selected = selectedFilter == "LOAN_SWITCH",
                onClick = { selectedFilter = "LOAN_SWITCH" }
            )
            if (otherPlansCount > 0 || selectedFilter == "OTHER") {
                FilterChipTab(
                    text = "Other Tools ($otherPlansCount)",
                    selected = selectedFilter == "OTHER",
                    onClick = { selectedFilter = "OTHER" }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (filteredPlans.isEmpty()) {
            Box(
                modifier = if (embedInParentScroll) {
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                } else {
                    Modifier
                        .fillMaxSize()
                        .padding(top = 12.dp)
                },
                contentAlignment = Alignment.TopCenter
            ) {
                NexzyStatusBanner(
                    tone = NexzyStatusTone.EMPTY,
                    title = "No saved scenarios yet",
                    message = "Tap 'Save Plan' inside supported calculators like FIRE Engine, Loan Switcher, Lumpsum, Bonus, SSY, or Stock tools to store scenarios here.",
                    icon = Icons.Default.BookmarkBorder
                )
            }
        } else if (embedInParentScroll) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                filteredPlans.forEach { plan ->
                    key(plan.id) {
                        val isSelected = selectedForCompare.any { it.id == plan.id }

                        SavedPlanCard(
                            plan = plan,
                            isSelectedForCompare = isSelected,
                            onOpenCalculator = onOpenCalculator,
                            onToggleCompare = {
                                selectedForCompare = if (isSelected) {
                                    selectedForCompare.filter { it.id != plan.id }
                                } else {
                                    if (selectedForCompare.size < 2) {
                                        selectedForCompare + plan
                                    } else {
                                        listOf(selectedForCompare[1], plan)
                                    }
                                }
                            },
                            onDelete = { planToDelete = plan },
                            onShare = {
                                val shareText = formatPlanShareText(plan)
                                val sendIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share Scenario"))
                            }
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredPlans, key = { it.id }) { plan ->
                    val isSelected = selectedForCompare.any { it.id == plan.id }

                    SavedPlanCard(
                        plan = plan,
                        isSelectedForCompare = isSelected,
                        onOpenCalculator = onOpenCalculator,
                        onToggleCompare = {
                            selectedForCompare = if (isSelected) {
                                selectedForCompare.filter { it.id != plan.id }
                            } else {
                                if (selectedForCompare.size < 2) {
                                    selectedForCompare + plan
                                } else {
                                    listOf(selectedForCompare[1], plan)
                                }
                            }
                        },
                        onDelete = { planToDelete = plan },
                        onShare = {
                            val shareText = formatPlanShareText(plan)
                            val sendIntent = Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_TEXT, shareText)
                                type = "text/plain"
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share Scenario"))
                        }
                    )
                }
            }
        }
    }

    // Delete confirmation dialog
    planToDelete?.let { plan ->
        AlertDialog(
            onDismissRequest = { planToDelete = null },
            title = { Text("Delete Scenario", color = TextPrimary) },
            text = { Text("Are you sure you want to delete \"${plan.title}\"? This cannot be undone.", color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            repository.deletePlan(plan.id)
                            selectedForCompare = selectedForCompare.filter { it.id != plan.id }
                            planToDelete = null
                            Toast.makeText(context, "Scenario deleted", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { planToDelete = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            containerColor = DarkSurfaceElevated
        )
    }

    // Compare side-by-side dialog
    if (showCompareModal && selectedForCompare.size == 2) {
        CompareScenariosDialog(
            plan1 = selectedForCompare[0],
            plan2 = selectedForCompare[1],
            onDismiss = { showCompareModal = false }
        )
    }
}

@Composable
private fun FilterChipTab(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (selected) colorScheme.primaryContainer else DarkSurfaceElevated,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) colorScheme.primary else GlassBorderSubtle
        ),
        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = text,
                color = if (selected) colorScheme.onPrimaryContainer else TextSecondary,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

@Composable
private fun SavedPlanCard(
    plan: SavedCalculationPlanEntity,
    isSelectedForCompare: Boolean,
    onOpenCalculator: ((CalculatorType) -> Unit)? = null,
    onToggleCompare: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit
) {
    val context = LocalContext.current
    val dateStr = remember(plan.createdAtEpochMs) {
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(plan.createdAtEpochMs))
    }
    val resolvedCalculator = remember(plan.planType) {
        resolveSavedPlanCalculator(plan.planType)
    }
    val calculatorLabel = remember(plan.planType, resolvedCalculator) {
        calculatorDisplayName(plan.planType, resolvedCalculator)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("saved_plan_card_${plan.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
        border = BorderStroke(
            width = if (isSelectedForCompare) 2.dp else 1.dp,
            color = if (isSelectedForCompare) MaterialTheme.colorScheme.primary else GlassBorderSubtle
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Row: Plan Name, Calculator Name, Date Saved & Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                when (plan.planType) {
                                    "FIRE_ENGINE" -> Color(0xFFF59E0B).copy(alpha = 0.2f)
                                    "LOAN_SWITCH" -> EmeraldPrimary.copy(alpha = 0.2f)
                                    "LUMPSUM" -> Color(0xFF38BDF8).copy(alpha = 0.2f)
                                    "CTC_INHAND", "SALARY_HIKE" -> Color(0xFF34D399).copy(alpha = 0.2f)
                                    "RD" -> Color(0xFFA78BFA).copy(alpha = 0.2f)
                                    "SSY" -> Color(0xFFF43F5E).copy(alpha = 0.2f)
                                    "GRATUITY" -> Color(0xFFFBBF24).copy(alpha = 0.2f)
                                    "BONUS" -> EmeraldPrimary.copy(alpha = 0.2f)
                                    "STOCK_PROFIT_LOSS" -> Color(0xFF06B6D4).copy(alpha = 0.2f)
                                    "STOCK_BROKERAGE" -> Color(0xFFF59E0B).copy(alpha = 0.2f)
                                    "DIVIDEND_INCOME" -> Color(0xFF10B981).copy(alpha = 0.2f)
                                    else -> EmeraldPrimary.copy(alpha = 0.2f)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when (plan.planType) {
                                "FIRE_ENGINE" -> Icons.Default.LocalFireDepartment
                                "LOAN_SWITCH" -> Icons.Default.SwapHoriz
                                "LUMPSUM" -> Icons.Default.TrendingUp
                                "CTC_INHAND", "SALARY_HIKE" -> Icons.Default.Payments
                                "RD" -> Icons.Default.Savings
                                "SSY" -> Icons.Default.ChildCare
                                "GRATUITY" -> Icons.Default.AccountBalance
                                "BONUS" -> Icons.Default.CardGiftcard
                                "STOCK_PROFIT_LOSS" -> Icons.AutoMirrored.Filled.ShowChart
                                "STOCK_BROKERAGE" -> Icons.Default.ReceiptLong
                                "DIVIDEND_INCOME" -> Icons.Default.Payments
                                else -> resolvedCalculator?.icon ?: Icons.Default.Bookmark
                            },
                            contentDescription = calculatorLabel,
                            tint = when (plan.planType) {
                                "FIRE_ENGINE" -> Color(0xFFF59E0B)
                                "LUMPSUM" -> Color(0xFF38BDF8)
                                "CTC_INHAND", "SALARY_HIKE" -> Color(0xFF34D399)
                                "RD" -> Color(0xFFA78BFA)
                                "SSY" -> Color(0xFFF43F5E)
                                "GRATUITY" -> Color(0xFFFBBF24)
                                "BONUS" -> EmeraldPrimary
                                "STOCK_PROFIT_LOSS" -> Color(0xFF06B6D4)
                                "STOCK_BROKERAGE" -> Color(0xFFF59E0B)
                                "DIVIDEND_INCOME" -> Color(0xFF10B981)
                                else -> EmeraldLight
                            },
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = plan.title,
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$calculatorLabel • Saved $dateStr",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier.size(48.dp).testTag("share_saved_plan_${plan.id}")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share", tint = TextSecondary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(48.dp).testTag("delete_saved_plan_${plan.id}")
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = TextMuted, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Body Key Results
            if (plan.planType == "FIRE_ENGINE") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MetricMiniBlock("Required Corpus", CurrencyFormatter.formatInr(plan.requiredCorpus ?: 0.0))
                    MetricMiniBlock("Target Age", "${plan.targetFireAge ?: 0} yrs")
                    MetricMiniBlock("Readiness", "${plan.readinessPercent ?: 0}%")
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MetricMiniBlock("Monthly Expense", CurrencyFormatter.formatInr(plan.monthlyExpense ?: 0.0))
                    MetricMiniBlock("Current Net Worth", CurrencyFormatter.formatInr(plan.currentNetWorth ?: 0.0))
                    MetricMiniBlock("SWR", "${plan.safeWithdrawalRate ?: 3.5}%")
                }
            } else if (plan.planType == "LOAN_SWITCH") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MetricMiniBlock("Loan Principal", CurrencyFormatter.formatInr(plan.outstandingPrincipal ?: 0.0))
                    MetricMiniBlock("Rate Switch", "${plan.currentRatePercent}% → ${plan.newRatePercent}%")
                    MetricMiniBlock("Monthly EMI Saved", CurrencyFormatter.formatInr(plan.monthlyEmiSavings ?: 0.0))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MetricMiniBlock("Net Lifetime Savings", CurrencyFormatter.formatInr(plan.netLifetimeSavings ?: 0.0))
                    MetricMiniBlock("Breakeven", "${plan.breakevenMonths ?: 0} Months")
                    MetricMiniBlock("Tenure Saved", "${(plan.tenureMonthsSaved ?: 0) / 12} Yrs")
                }
            } else {
                val parsedSummary = remember(plan.rawResultJson) {
                    formatRawPlanSummary(plan.rawResultJson)
                }
                if (parsedSummary.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = DarkBg,
                        border = BorderStroke(1.dp, DividerColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = parsedSummary,
                            color = TextSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(10.dp),
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            plan.userNotes?.takeIf { it.isNotBlank() }?.let { notes ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Summary: $notes",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Compare + Open / Recalculate Actions Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onToggleCompare() },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isSelectedForCompare,
                        onCheckedChange = { onToggleCompare() },
                        colors = CheckboxDefaults.colors(
                            checkedColor = ElectricBlueButton,
                            uncheckedColor = TextMuted,
                            checkmarkColor = Color.White
                        )
                    )
                    Text(
                        text = if (isSelectedForCompare) "Selected" else "Compare",
                        color = if (isSelectedForCompare) MaterialTheme.colorScheme.primary else TextMuted,
                        fontSize = 12.sp,
                        fontWeight = if (isSelectedForCompare) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (resolvedCalculator != null &&
                    resolvedCalculator != CalculatorType.SAVED_PLANS &&
                    resolvedCalculator.isReleaseEnabled &&
                    onOpenCalculator != null
                ) {
                    OutlinedButton(
                        onClick = {
                            Toast.makeText(context, "Opening ${resolvedCalculator.title}...", Toast.LENGTH_SHORT).show()
                            onOpenCalculator(resolvedCalculator)
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("open_saved_plan_${plan.id}")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Open ${resolvedCalculator.title}",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Open / Recalculate",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else if (resolvedCalculator != null && !resolvedCalculator.isReleaseEnabled) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = DarkBg,
                        border = BorderStroke(1.dp, DividerColor),
                        modifier = Modifier.testTag("disabled_saved_plan_${plan.id}")
                    ) {
                        Text(
                            text = "Temporarily unavailable",
                            color = TextMuted,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                } else if (resolvedCalculator == null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = DarkBg,
                        border = BorderStroke(1.dp, DividerColor),
                        modifier = Modifier.testTag("unsupported_saved_plan_${plan.id}")
                    ) {
                        Text(
                            text = "Snapshot only",
                            color = TextMuted,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun resolveSavedPlanCalculator(planType: String): CalculatorType? {
    val normalized = planType.trim().uppercase(Locale.US)
    return when (normalized) {
        "FIRE_ENGINE" -> CalculatorType.FIRE_ENGINE
        "LOAN_SWITCH" -> CalculatorType.LOAN_SWITCH
        "LUMPSUM" -> CalculatorType.LUMPSUM
        "CTC_INHAND" -> CalculatorType.CTC_INHAND
        "SALARY_HIKE" -> CalculatorType.SALARY_HIKE
        "RD" -> CalculatorType.RD
        "SSY" -> CalculatorType.SSY
        "GRATUITY" -> CalculatorType.GRATUITY
        "BONUS" -> CalculatorType.BONUS
        "STOCK_PROFIT_LOSS" -> CalculatorType.STOCK_PROFIT_LOSS
        "STOCK_BROKERAGE" -> CalculatorType.STOCK_BROKERAGE
        "DIVIDEND_INCOME" -> CalculatorType.DIVIDEND_INCOME
        else -> CalculatorType.entries.firstOrNull {
            it != CalculatorType.SAVED_PLANS &&
                (it.name.equals(normalized, ignoreCase = true) ||
                    it.id.equals(normalized, ignoreCase = true))
        }
    }
}

private fun calculatorDisplayName(planType: String, resolved: CalculatorType?): String {
    return when (planType.trim().uppercase(Locale.US)) {
        "FIRE_ENGINE" -> "FIRE Engine"
        "LOAN_SWITCH" -> "Loan Switch"
        else -> resolved?.title ?: planType.replace("_", " ").lowercase(Locale.getDefault())
            .split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { it.replaceFirstChar { ch -> ch.uppercase() } }
    }
}

private fun formatRawPlanSummary(rawResultJson: String?): String {
    val raw = rawResultJson?.trim().orEmpty()
    if (raw.isBlank() || raw == "{}") return ""
    return try {
        val json = JSONObject(raw)
        val keys = json.keys()
        val parts = mutableListOf<String>()
        while (keys.hasNext() && parts.size < 4) {
            val k = keys.next()
            val v = json.optString(k, "")
            if (v.isNotBlank()) {
                val label = k.replace(Regex("([a-z])([A-Z])"), "$1 $2")
                    .replace("_", " ")
                    .split(" ")
                    .filter { it.isNotBlank() }
                    .joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }
                parts.add("$label: $v")
            }
        }
        if (parts.isNotEmpty()) parts.joinToString(" • ") else raw
    } catch (_: Exception) {
        raw
    }
}

@Composable
private fun MetricMiniBlock(label: String, value: String) {
    Column {
        Text(text = label, color = TextMuted, fontSize = 11.sp)
        Text(
            text = value,
            style = FinancialFigureStyle.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Bold),
            color = TextPrimary
        )
    }
}

@Composable
private fun CompareScenariosDialog(
    plan1: SavedCalculationPlanEntity,
    plan2: SavedCalculationPlanEntity,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Scenario Comparison", color = TextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Plan A:\n${plan1.title}",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        "Plan B:\n${plan2.title}",
                        color = TextGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider(color = GlassBorderSubtle)

                if (plan1.planType == "FIRE_ENGINE" && plan2.planType == "FIRE_ENGINE") {
                    CompareRow("Target FIRE Age", "${plan1.targetFireAge} yrs", "${plan2.targetFireAge} yrs")
                    CompareRow("Required Corpus", CurrencyFormatter.formatInr(plan1.requiredCorpus ?: 0.0), CurrencyFormatter.formatInr(plan2.requiredCorpus ?: 0.0))
                    CompareRow("Monthly Expense", CurrencyFormatter.formatInr(plan1.monthlyExpense ?: 0.0), CurrencyFormatter.formatInr(plan2.monthlyExpense ?: 0.0))
                    CompareRow("Readiness", "${plan1.readinessPercent}%", "${plan2.readinessPercent}%")
                    CompareRow("Req. Monthly SIP", CurrencyFormatter.formatInr(plan1.requiredMonthlySavings ?: 0.0), CurrencyFormatter.formatInr(plan2.requiredMonthlySavings ?: 0.0))
                } else if (plan1.planType == "LOAN_SWITCH" && plan2.planType == "LOAN_SWITCH") {
                    CompareRow("Principal", CurrencyFormatter.formatInr(plan1.outstandingPrincipal ?: 0.0), CurrencyFormatter.formatInr(plan2.outstandingPrincipal ?: 0.0))
                    CompareRow("New Rate", "${plan1.newRatePercent}%", "${plan2.newRatePercent}%")
                    CompareRow("Monthly Saved", CurrencyFormatter.formatInr(plan1.monthlyEmiSavings ?: 0.0), CurrencyFormatter.formatInr(plan2.monthlyEmiSavings ?: 0.0))
                    CompareRow("Net Lifetime Saved", CurrencyFormatter.formatInr(plan1.netLifetimeSavings ?: 0.0), CurrencyFormatter.formatInr(plan2.netLifetimeSavings ?: 0.0))
                    CompareRow("Breakeven", "${plan1.breakevenMonths} Mos", "${plan2.breakevenMonths} Mos")
                } else {
                    Text(
                        text = "Note: Plan A is a ${plan1.planType} scenario and Plan B is a ${plan2.planType} scenario.",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlueButton, contentColor = Color.White)
            ) {
                Text("Close", fontWeight = FontWeight.Bold)
            }
        },
        containerColor = DarkSurfaceElevated
    )
}

@Composable
private fun CompareRow(label: String, val1: String, val2: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(text = label, color = TextMuted, fontSize = 11.sp)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = val1, style = FinancialFigureStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold), color = TextPrimary)
            Text(text = val2, style = FinancialFigureStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold), color = TextPrimary)
        }
    }
}

private fun formatPlanShareText(plan: SavedCalculationPlanEntity): String {
    return when (plan.planType) {
        "FIRE_ENGINE" -> {
            "📊 NexzyMoney FIRE Plan: ${plan.title}\n" +
            "Target FIRE Age: ${plan.targetFireAge} years\n" +
            "Required Corpus: ${CurrencyFormatter.formatInr(plan.requiredCorpus ?: 0.0)}\n" +
            "Current Net Worth: ${CurrencyFormatter.formatInr(plan.currentNetWorth ?: 0.0)}\n" +
            "Readiness: ${plan.readinessPercent}%\n" +
            "Safe Withdrawal Rate: ${plan.safeWithdrawalRate}%\n" +
            "#NexzyMoney #FIREMovement #WealthPlanning"
        }
        "LOAN_SWITCH" -> {
            "🏠 NexzyMoney Loan Switch Plan: ${plan.title}\n" +
            "Outstanding Principal: ${CurrencyFormatter.formatInr(plan.outstandingPrincipal ?: 0.0)}\n" +
            "Rate Switch: ${plan.currentRatePercent}% → ${plan.newRatePercent}%\n" +
            "Monthly Savings: ${CurrencyFormatter.formatInr(plan.monthlyEmiSavings ?: 0.0)}\n" +
            "Net Lifetime Savings: ${CurrencyFormatter.formatInr(plan.netLifetimeSavings ?: 0.0)}\n" +
            "Breakeven Period: ${plan.breakevenMonths} Months\n" +
            "#NexzyMoney #HomeLoanOptimization"
        }
        else -> {
            "📈 NexzyMoney Scenario: ${plan.title}\n" +
            "${plan.rawResultJson ?: ""}\n" +
            "${plan.userNotes?.let { "Notes: $it\n" } ?: ""}" +
            "#NexzyMoney #PersonalFinance"
        }
    }
}
