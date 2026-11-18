package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GoalCategory
import com.example.model.SavingsGoal
import com.example.ui.components.ChartSlice
import com.example.ui.components.DonutChart
import com.example.ui.components.DownloadReportButton
import com.example.ui.components.GlassCard
import com.example.ui.theme.*
import com.example.utils.CurrencyFormatter
import com.example.utils.PdfReportData
import com.example.utils.PdfReportItem
import com.example.utils.SavingsGoalManager
import kotlin.math.roundToInt

@Composable
fun SavingsGoalTrackerView(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var goals by remember { mutableStateOf(SavingsGoalManager.getGoals(context)) }

    var showCreateGoalDialog by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<SavingsGoal?>(null) }
    var addingMoneyGoal by remember { mutableStateOf<SavingsGoal?>(null) }
    var selectedFilterTab by remember { mutableStateOf(0) } // 0: All, 1: In Progress, 2: Completed

    val totalTarget = remember(goals) { goals.sumOf { it.targetAmount } }
    val totalSaved = remember(goals) { goals.sumOf { it.currentSaved } }
    val totalMonthlySavings = remember(goals) { goals.sumOf { it.monthlySavingsRate } }
    val overallRatio = if (totalTarget > 0) (totalSaved / totalTarget).toFloat().coerceIn(0f, 1f) else 0f
    val overallPercent = (overallRatio * 100).roundToInt()

    val filteredGoals = remember(goals, selectedFilterTab) {
        when (selectedFilterTab) {
            1 -> goals.filter { !it.isCompleted }
            2 -> goals.filter { it.isCompleted }
            else -> goals
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Overall Portfolio Summary Card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            border = androidx.compose.foundation.BorderStroke(1.dp, LimeAccent.copy(alpha = 0.4f))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(0x33A3E635)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.TrackChanges,
                                contentDescription = null,
                                tint = LimeAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Savings Goals Portfolio",
                                color = TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "${goals.size} Active Financial Targets",
                                color = TextMuted,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x33A3E635))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "$overallPercent% Reached",
                            color = LimeAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Overall Progress Bar
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Accumulated: ${CurrencyFormatter.formatInr(totalSaved)}",
                            color = SageGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Target: ${CurrencyFormatter.formatInr(totalTarget)}",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }

                    LinearProgressIndicator(
                        progress = { overallRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = EmeraldPrimary,
                        trackColor = Color(0x33FFFFFF)
                    )
                }

                // Metric Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x1F10B981))
                            .padding(10.dp)
                    ) {
                        Column {
                            Text("Monthly Savings Rate", color = TextMuted, fontSize = 10.sp)
                            Text(
                                text = "${CurrencyFormatter.formatCompactInr(totalMonthlySavings)} /mo",
                                color = EmeraldPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x1AFFFFFF))
                            .padding(10.dp)
                    ) {
                        Column {
                            Text("Remaining Needed", color = TextMuted, fontSize = 10.sp)
                            Text(
                                text = CurrencyFormatter.formatCompactInr((totalTarget - totalSaved).coerceAtLeast(0.0)),
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Actions: + Add New Goal & Filters
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Filter Pills
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("All (${goals.size})", "In Progress", "Completed").forEachIndexed { index, label ->
                    val isSelected = selectedFilterTab == index
                    Surface(
                        onClick = { selectedFilterTab = index },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) EmeraldPrimary else Color(0x1AFFFFFF),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isSelected) LimeAccent else Color(0x22FFFFFF)
                        )
                    ) {
                        Text(
                            text = label,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            color = if (isSelected) Color(0xFF032219) else TextSecondary,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // + Add Goal Button
            Button(
                onClick = { showCreateGoalDialog = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = Color(0xFF032219)
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.testTag("add_savings_goal_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "New Goal", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        // List of Goals
        if (filteredGoals.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No goals in this category. Tap '+ New Goal' to define a savings target!",
                    color = TextMuted,
                    fontSize = 13.sp
                )
            }
        } else {
            filteredGoals.forEach { goal ->
                GoalItemCard(
                    goal = goal,
                    onAddMoney = { addingMoneyGoal = goal },
                    onEdit = { editingGoal = goal },
                    onDelete = {
                        goals = SavingsGoalManager.deleteGoal(context, goal.id)
                        Toast.makeText(context, "Goal '${goal.name}' removed", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }

        // Export PDF Report Button
        DownloadReportButton(
            calculatorTitle = "Savings Goals Roadmap Report",
            category = "Financial Goals & Targets",
            modifier = Modifier.fillMaxWidth()
        ) { email, mobile ->
            PdfReportData(
                calculatorTitle = "Savings Goal Tracker Summary",
                category = "Financial Milestones & Targets",
                userEmail = email,
                userMobile = mobile,
                summaryMetrics = listOf(
                    PdfReportItem("Total Financial Goals", "${goals.size} Goals Defined"),
                    PdfReportItem("Total Target Corpus Needed", CurrencyFormatter.formatInr(totalTarget), isHighlight = true),
                    PdfReportItem("Total Current Accumulated", CurrencyFormatter.formatInr(totalSaved), isHighlight = true),
                    PdfReportItem("Overall Goal Completion", "$overallPercent%", isHighlight = true),
                    PdfReportItem("Combined Monthly Savings Rate", "${CurrencyFormatter.formatInr(totalMonthlySavings)} /month"),
                    PdfReportItem("Remaining Capital Required", CurrencyFormatter.formatInr((totalTarget - totalSaved).coerceAtLeast(0.0)))
                ),
                additionalNotes = listOf(
                    "Recommendation: Allocate separate high-yield liquid funds or arbitrage funds for short-term goals (<3 years) to keep money safe and liquid.",
                    "For long-term goals (>5 years like Home Down Payment), consider hybrid mutual funds to beat inflation.",
                    "Review monthly savings rate after every salary appraisal and allocate 50% of the increment to boost existing goals."
                ),
                tableHeaders = listOf("Goal Name", "Category", "Target", "Accumulated", "Progress", "Monthly Rate", "Estimated Time"),
                tableRows = goals.map {
                    listOf(
                        it.name,
                        it.category.title,
                        CurrencyFormatter.formatCompactInr(it.targetAmount),
                        CurrencyFormatter.formatCompactInr(it.currentSaved),
                        "${it.progressPercent}%",
                        "${CurrencyFormatter.formatCompactInr(it.monthlySavingsRate)}/mo",
                        it.timeEstimateLabel
                    )
                }
            )
        }
    }

    // Create / Edit Goal Dialog
    if (showCreateGoalDialog || editingGoal != null) {
        GoalEditorDialog(
            initialGoal = editingGoal,
            onDismiss = {
                showCreateGoalDialog = false
                editingGoal = null
            },
            onSave = { savedGoal ->
                goals = SavingsGoalManager.upsertGoal(context, savedGoal)
                showCreateGoalDialog = false
                editingGoal = null
                Toast.makeText(context, "Goal '${savedGoal.name}' saved!", Toast.LENGTH_SHORT).show()
            }
        )
    }

    // Add Money Dialog
    addingMoneyGoal?.let { goal ->
        AddMoneyToGoalDialog(
            goal = goal,
            onDismiss = { addingMoneyGoal = null },
            onConfirmAdd = { addedAmount ->
                goals = SavingsGoalManager.addMoneyToGoal(context, goal.id, addedAmount)
                addingMoneyGoal = null
                Toast.makeText(context, "Added ${CurrencyFormatter.formatInr(addedAmount)} to '${goal.name}'!", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

// -------------------------------------------------------------
// INDIVIDUAL GOAL ITEM CARD
// -------------------------------------------------------------
@Composable
fun GoalItemCard(
    goal: SavingsGoal,
    onAddMoney: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val progressColor = if (goal.isCompleted) LimeAccent else EmeraldPrimary

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("savings_goal_card_${goal.id}"),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (goal.isCompleted) LimeAccent.copy(alpha = 0.5f) else Color(0x2610B981)
        )
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                            .clip(CircleShape)
                            .background(Color(0x3310B981)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = goal.category.icon,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = goal.name,
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = goal.category.title,
                                color = TextMuted,
                                fontSize = 11.sp
                            )
                            if (!goal.targetDeadline.isNullOrBlank()) {
                                Text(
                                    text = " • Target: ${goal.targetDeadline}",
                                    color = SageGreen,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }

                // Percentage Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (goal.isCompleted) Color(0x33A3E635) else Color(0x2210B981))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${goal.progressPercent}%",
                        color = if (goal.isCompleted) LimeAccent else EmeraldLight,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            // Progress Bar
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LinearProgressIndicator(
                    progress = { goal.progressRatio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = progressColor,
                    trackColor = Color(0x33FFFFFF)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Saved: ${CurrencyFormatter.formatInr(goal.currentSaved)}",
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Target: ${CurrencyFormatter.formatInr(goal.targetAmount)}",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            // Monthly Savings & Estimated Time
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0x14FFFFFF))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Payments,
                        contentDescription = null,
                        tint = EmeraldLight,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${CurrencyFormatter.formatInr(goal.monthlySavingsRate)}/mo savings",
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = if (goal.isCompleted) LimeAccent else SageGreen,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = goal.timeEstimateLabel,
                        color = if (goal.isCompleted) LimeAccent else SageGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Boost Tip if not completed
            if (!goal.isCompleted && goal.monthlySavingsRate > 0) {
                val extra5k = goal.calculateMonthsWithBoost(5_000.0)
                val currMonths = goal.monthsToReachGoal ?: 0
                if (extra5k != null && currMonths > extra5k) {
                    val monthsSaved = currMonths - extra5k
                    Text(
                        text = "💡 Boost: Save +₹5,000/mo to reach this goal $monthsSaved month${if (monthsSaved > 1) "s" else ""} sooner!",
                        color = LimeAccent.copy(alpha = 0.9f),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onAddMoney,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldLight),
                    border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderEmerald),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("add_money_to_goal_${goal.id}")
                ) {
                    Icon(imageVector = Icons.Default.AddCircle, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("+ Add Money", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(32.dp).testTag("edit_goal_${goal.id}")
                    ) {
                        Icon(imageVector = Icons.Default.Edit, contentDescription = "Edit", tint = TextSecondary, modifier = Modifier.size(16.dp))
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(32.dp).testTag("delete_goal_${goal.id}")
                    ) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// GOAL EDITOR MODAL DIALOG (CREATE / EDIT)
// -------------------------------------------------------------
@Composable
fun GoalEditorDialog(
    initialGoal: SavingsGoal? = null,
    onDismiss: () -> Unit,
    onSave: (SavingsGoal) -> Unit
) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf(initialGoal?.category ?: GoalCategory.HOME) }
    var name by remember { mutableStateOf(initialGoal?.name ?: selectedCategory.title) }
    var targetAmountText by remember { mutableStateOf((initialGoal?.targetAmount ?: selectedCategory.defaultTarget).toLong().toString()) }
    var currentSavedText by remember { mutableStateOf((initialGoal?.currentSaved ?: 0.0).toLong().toString()) }
    var monthlySavingsText by remember { mutableStateOf((initialGoal?.monthlySavingsRate ?: selectedCategory.defaultMonthly).toLong().toString()) }
    var deadlineText by remember { mutableStateOf(initialGoal?.targetDeadline ?: "Dec 2027") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurfaceElevated,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = if (initialGoal != null) "Edit Savings Goal" else "Create New Savings Target",
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Preset Selector
                Text(text = "Choose Goal Category Preset", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GoalCategory.entries.forEach { cat ->
                        val isSelected = selectedCategory == cat
                        Surface(
                            onClick = {
                                selectedCategory = cat
                                if (initialGoal == null) {
                                    name = cat.title
                                    targetAmountText = cat.defaultTarget.toLong().toString()
                                    monthlySavingsText = cat.defaultMonthly.toLong().toString()
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) EmeraldPrimary else Color(0x1AFFFFFF),
                            border = androidx.compose.foundation.BorderStroke(1.dp, if (isSelected) LimeAccent else Color(0x22FFFFFF))
                        ) {
                            Text(
                                text = cat.title,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                color = if (isSelected) Color(0xFF032219) else TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                // Goal Name
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Goal Title (e.g., Japan Travel, Home)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = Color(0x33FFFFFF),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("goal_name_input")
                )

                // Target Amount
                OutlinedTextField(
                    value = targetAmountText,
                    onValueChange = { targetAmountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Target Goal Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = Color(0x33FFFFFF),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("goal_target_input")
                )

                // Current Saved
                OutlinedTextField(
                    value = currentSavedText,
                    onValueChange = { currentSavedText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Currently Accumulated (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = Color(0x33FFFFFF),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("goal_saved_input")
                )

                // Monthly Savings Rate
                OutlinedTextField(
                    value = monthlySavingsText,
                    onValueChange = { monthlySavingsText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Monthly Savings Rate for this Goal (₹/mo)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = Color(0x33FFFFFF),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("goal_monthly_input")
                )

                // Target Deadline
                OutlinedTextField(
                    value = deadlineText,
                    onValueChange = { deadlineText = it },
                    label = { Text("Target Deadline (e.g. Dec 2027)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = Color(0x33FFFFFF),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val target = targetAmountText.toDoubleOrNull()
                    if (target == null || target <= 0.0) {
                        Toast.makeText(context, "Please enter a valid target amount greater than ₹0", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val saved = (currentSavedText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                    val monthly = (monthlySavingsText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                    val goal = SavingsGoal(
                        id = initialGoal?.id ?: "goal_${System.currentTimeMillis()}",
                        name = name.trim().ifBlank { selectedCategory.title },
                        category = selectedCategory,
                        targetAmount = target,
                        currentSaved = saved,
                        monthlySavingsRate = monthly,
                        targetDeadline = deadlineText.trim().ifBlank { null },
                        createdAtEpochMs = initialGoal?.createdAtEpochMs ?: System.currentTimeMillis()
                    )
                    onSave(goal)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = Color(0xFF032219)
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("save_goal_submit_button")
            ) {
                Text(text = "Save Goal", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancel", color = TextSecondary)
            }
        }
    )
}

// -------------------------------------------------------------
// ADD MONEY MODAL DIALOG
// -------------------------------------------------------------
@Composable
fun AddMoneyToGoalDialog(
    goal: SavingsGoal,
    onDismiss: () -> Unit,
    onConfirmAdd: (Double) -> Unit
) {
    var amountText by remember { mutableStateOf("10000") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurfaceElevated,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = "Deposit to '${goal.name}'",
                color = TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Add recent savings or bonus to accelerate your goal:",
                    color = TextSecondary,
                    fontSize = 12.sp
                )

                // Quick add chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(5_000.0, 10_000.0, 25_000.0, 50_000.0).forEach { amt ->
                        Surface(
                            onClick = { amountText = amt.toInt().toString() },
                            shape = RoundedCornerShape(8.dp),
                            color = if (amountText == amt.toInt().toString()) EmeraldPrimary else Color(0x1AFFFFFF),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "+${CurrencyFormatter.formatCompactInr(amt)}",
                                modifier = Modifier.padding(vertical = 8.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                color = if (amountText == amt.toInt().toString()) Color(0xFF032219) else TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Amount to Deposit (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = Color(0x33FFFFFF),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("add_money_amount_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val addVal = amountText.toDoubleOrNull() ?: 0.0
                    if (addVal > 0) {
                        onConfirmAdd(addVal)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = Color(0xFF032219)
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("confirm_add_money_button")
            ) {
                Text(text = "Add to Goal", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancel", color = TextSecondary)
            }
        }
    )
}
