package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.local.entity.ReminderEntity
import com.example.data.local.entity.ReminderFrequency
import com.example.data.local.entity.ReminderStatus
import com.example.data.local.entity.ReminderType
import com.example.data.repository.ReminderRepository
import com.example.ui.components.GlassCard
import com.example.ui.theme.*
import com.example.utils.CurrencyFormatter
import com.example.utils.OemBatteryOptimizationHelper
import com.example.utils.ReminderDateCalculator
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(
    initialPreFillType: ReminderType? = null,
    initialPreFillTitle: String? = null,
    initialPreFillAmount: String? = null,
    initialPreFillDueDay: Int? = null,
    onClearPreFill: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val repository = remember { ReminderRepository(context) }

    val allReminders by repository.allRemindersFlow.collectAsState(initial = emptyList())

    // Month Selector State
    var selectedYearMonth by remember { mutableStateOf(YearMonth.now(ReminderDateCalculator.ZONE_IST)) }
    val today = remember { LocalDate.now(ReminderDateCalculator.ZONE_IST) }

    // Category Filter State
    var selectedCategoryFilter by remember { mutableStateOf("ALL") }

    // Dialog & PreFill State
    var showAddEditSheet by remember { mutableStateOf(initialPreFillTitle != null || initialPreFillAmount != null) }
    var editingReminder by remember { mutableStateOf<ReminderEntity?>(null) }
    var reminderToDelete by remember { mutableStateOf<ReminderEntity?>(null) }

    // OEM Guide State
    var showOemGuide by remember { mutableStateOf(OemBatteryOptimizationHelper.shouldShowGuide(context)) }

    // In-context Notification Permission State (Android 13+)
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }
    var notificationPermissionDeniedInContext by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                } else true
                hasNotificationPermission = granted
                if (granted) {
                    notificationPermissionDeniedInContext = false
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasNotificationPermission = isGranted
        if (!isGranted) {
            notificationPermissionDeniedInContext = true
        } else {
            notificationPermissionDeniedInContext = false
            Toast.makeText(context, "Notification alerts enabled!", Toast.LENGTH_SHORT).show()
        }
    }

    // Filter reminders for the selected month
    val remindersInMonth = remember(allReminders, selectedYearMonth) {
        allReminders.filter { reminder ->
            val dueDate = ReminderDateCalculator.toLocalDateIst(reminder.nextDueDate)
            dueDate.year == selectedYearMonth.year && dueDate.monthValue == selectedYearMonth.monthValue
        }
    }

    // Reminders due in next 7 days
    val next7DaysReminders = remember(allReminders, today) {
        allReminders.filter { reminder ->
            if (reminder.status == ReminderStatus.PAID) return@filter false
            val dueDate = ReminderDateCalculator.toLocalDateIst(reminder.nextDueDate)
            val days = ChronoUnit.DAYS.between(today, dueDate)
            days in -1..7
        }.sortedBy { it.nextDueDate }
    }

    // Monthly outflow total
    val monthlyOutflow = remember(remindersInMonth) {
        remindersInMonth.sumOf { it.amount.toDoubleOrNull() ?: 0.0 }
    }

    val filteredList = remember(allReminders, selectedCategoryFilter, selectedYearMonth) {
        val base = if (selectedCategoryFilter == "MONTH_VIEW") {
            remindersInMonth
        } else {
            allReminders
        }

        when (selectedCategoryFilter) {
            "EMI" -> base.filter { it.type == ReminderType.EMI }
            "INVESTMENTS" -> base.filter { it.type == ReminderType.SIP || it.type == ReminderType.FD_MATURITY || it.type == ReminderType.PPF }
            "OTHER" -> base.filter { it.type == ReminderType.INSURANCE || it.type == ReminderType.TAX || it.type == ReminderType.CUSTOM }
            else -> base
        }
    }

    Scaffold(
        containerColor = DarkBg,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingReminder = null
                    showAddEditSheet = true
                },
                containerColor = EmeraldPrimary,
                contentColor = Color(0xFF0F172A),
                modifier = Modifier.testTag("fab_add_reminder")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Reminder")
            }
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                // Title and Subtitle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Payment Reminders",
                            color = TextPrimary,
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp
                        )
                        Text(
                            text = "Automated EMI & investment due date tracker",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }

                    // Month Navigation Controls
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(DarkSurfaceElevated)
                            .border(1.dp, GlassBorderEmerald, RoundedCornerShape(12.dp))
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        IconButton(
                            onClick = { selectedYearMonth = selectedYearMonth.minusMonths(1) },
                            modifier = Modifier.size(32.dp).testTag("btn_prev_month")
                        ) {
                            Icon(Icons.Default.ChevronLeft, contentDescription = "Previous Month", tint = TextPrimary)
                        }

                        Text(
                            text = selectedYearMonth.format(DateTimeFormatter.ofPattern("MMM yyyy")),
                            color = EmeraldPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )

                        IconButton(
                            onClick = { selectedYearMonth = selectedYearMonth.plusMonths(1) },
                            modifier = Modifier.size(32.dp).testTag("btn_next_month")
                        ) {
                            Icon(Icons.Default.ChevronRight, contentDescription = "Next Month", tint = TextPrimary)
                        }
                    }
                }
            }

            // Notification Permission Denied In-Context Banner
            if (!hasNotificationPermission || notificationPermissionDeniedInContext) {
                item {
                    NotificationSettingsBanner(
                        onOpenSettings = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationPermissionDeniedInContext) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                }
                                runCatching { context.startActivity(intent) }
                            }
                        }
                    )
                }
            }

            // Dismissible OEM Guide Banner
            if (showOemGuide) {
                item {
                    OemBatteryGuideBanner(
                        brand = OemBatteryOptimizationHelper.detectOem(),
                        onOpenSettings = {
                            OemBatteryOptimizationHelper.openOemSettings(context)
                        },
                        onDismiss = {
                            OemBatteryOptimizationHelper.setGuideDismissed(context, true)
                            showOemGuide = false
                        }
                    )
                }
            }

            // Month Total Outflow Card
            item {
                MonthlyOutflowCard(
                    monthTitle = selectedYearMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                    totalOutflow = monthlyOutflow,
                    remindersCount = remindersInMonth.size
                )
            }

            // Next 7 Days Strip
            if (next7DaysReminders.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Next 7 Days Strip",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "${next7DaysReminders.size} payments due",
                                color = EmeraldPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.testTag("next_7_days_row")
                        ) {
                            items(next7DaysReminders, key = { it.id }) { reminder ->
                                UpcomingReminderChipCard(
                                    reminder = reminder,
                                    today = today,
                                    onMarkPaid = {
                                        coroutineScope.launch {
                                            repository.markAsPaid(reminder.id)
                                            Toast.makeText(context, "Marked as paid!", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChipItem(
                        title = "All (${allReminders.size})",
                        isSelected = selectedCategoryFilter == "ALL",
                        onClick = { selectedCategoryFilter = "ALL" },
                        tag = "filter_all"
                    )
                    FilterChipItem(
                        title = "${selectedYearMonth.format(DateTimeFormatter.ofPattern("MMM"))} Month (${remindersInMonth.size})",
                        isSelected = selectedCategoryFilter == "MONTH_VIEW",
                        onClick = { selectedCategoryFilter = "MONTH_VIEW" },
                        tag = "filter_month"
                    )
                    FilterChipItem(
                        title = "EMIs",
                        isSelected = selectedCategoryFilter == "EMI",
                        onClick = { selectedCategoryFilter = "EMI" },
                        tag = "filter_emi"
                    )
                    FilterChipItem(
                        title = "Investments",
                        isSelected = selectedCategoryFilter == "INVESTMENTS",
                        onClick = { selectedCategoryFilter = "INVESTMENTS" },
                        tag = "filter_investments"
                    )
                    FilterChipItem(
                        title = "Tax & Others",
                        isSelected = selectedCategoryFilter == "OTHER",
                        onClick = { selectedCategoryFilter = "OTHER" },
                        tag = "filter_other"
                    )
                }
            }

            // Reminders List
            if (filteredList.isEmpty()) {
                item {
                    EmptyRemindersCard(
                        onAddClick = {
                            editingReminder = null
                            showAddEditSheet = true
                        }
                    )
                }
            } else {
                items(filteredList, key = { it.id }) { reminder ->
                    ReminderListItemCard(
                        reminder = reminder,
                        today = today,
                        onMarkPaid = {
                            coroutineScope.launch {
                                repository.markAsPaid(reminder.id)
                                Toast.makeText(context, "Payment logged & next due date advanced!", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onSnooze = {
                            coroutineScope.launch {
                                repository.snoozeReminder(reminder.id, days = 1)
                                Toast.makeText(context, "Snoozed for 1 day", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onEdit = {
                            editingReminder = reminder
                            showAddEditSheet = true
                        },
                        onDelete = {
                            reminderToDelete = reminder
                        }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(72.dp))
            }
        }
    }

    // Add / Edit Reminder BottomSheet
    if (showAddEditSheet) {
        AddEditReminderBottomSheet(
            editingReminder = editingReminder,
            preFillType = initialPreFillType,
            preFillTitle = initialPreFillTitle,
            preFillAmount = initialPreFillAmount,
            preFillDueDay = initialPreFillDueDay,
            onDismiss = {
                showAddEditSheet = false
                editingReminder = null
                onClearPreFill()
            },
            onSave = { reminderToSave ->
                // Contextual notification permission check on first create
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                coroutineScope.launch {
                    repository.saveReminder(reminderToSave)
                    Toast.makeText(context, "Reminder saved successfully!", Toast.LENGTH_SHORT).show()
                    showAddEditSheet = false
                    editingReminder = null
                    onClearPreFill()
                }
            }
        )
    }

    // Delete Confirmation Dialog
    if (reminderToDelete != null) {
        AlertDialog(
            onDismissRequest = { reminderToDelete = null },
            title = { Text("Delete Reminder?", color = TextPrimary) },
            text = {
                Text(
                    "Are you sure you want to remove '${reminderToDelete?.title}' from automated reminders?",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = reminderToDelete?.id
                        if (id != null) {
                            coroutineScope.launch {
                                repository.deleteReminder(id)
                                Toast.makeText(context, "Reminder deleted", Toast.LENGTH_SHORT).show()
                            }
                        }
                        reminderToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                ) {
                    Text("Delete", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { reminderToDelete = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            containerColor = DarkSurfaceElevated
        )
    }
}

@Composable
fun MonthlyOutflowCard(
    monthTitle: String,
    totalOutflow: Double,
    remindersCount: Int
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_monthly_outflow"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = Brush.horizontalGradient(
                listOf(EmeraldPrimary.copy(alpha = 0.6f), Color(0xFF00F2FE).copy(alpha = 0.4f))
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total Outflow for $monthTitle",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Surface(
                    color = Color(0x3310B981),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "$remindersCount scheduled",
                        color = EmeraldPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Text(
                text = CurrencyFormatter.formatInr(totalOutflow),
                color = TextPrimary,
                fontSize = 26.sp,
                fontWeight = FontWeight.Black
            )

            Text(
                text = "Includes scheduled EMIs, SIP mandates, and recurring deposits.",
                color = TextMuted,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
fun UpcomingReminderChipCard(
    reminder: ReminderEntity,
    today: LocalDate,
    onMarkPaid: () -> Unit
) {
    val dueDate = ReminderDateCalculator.toLocalDateIst(reminder.nextDueDate)
    val daysUntil = ChronoUnit.DAYS.between(today, dueDate).toInt()

    val (badgeText, badgeColor) = when {
        daysUntil < 0 -> Pair("Overdue", Color(0xFFEF4444))
        daysUntil == 0 -> Pair("Due Today", Color(0xFFF59E0B))
        daysUntil == 1 -> Pair("Due Tomorrow", Color(0xFF38BDF8))
        else -> Pair("In $daysUntil days", EmeraldPrimary)
    }

    Card(
        modifier = Modifier
            .width(200.dp)
            .testTag("upcoming_chip_${reminder.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
        border = CardDefaults.outlinedCardBorder().copy(brush = Brush.horizontalGradient(listOf(badgeColor.copy(alpha = 0.5f), GlassBorderEmerald)))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = badgeColor.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = badgeText,
                        color = badgeColor,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Text(
                    text = dueDate.format(DateTimeFormatter.ofPattern("dd MMM")),
                    color = TextSecondary,
                    fontSize = 10.sp
                )
            }

            Text(
                text = reminder.title,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = CurrencyFormatter.formatInr(reminder.amount.toDoubleOrNull() ?: 0.0),
                color = EmeraldPrimary,
                fontWeight = FontWeight.Black,
                fontSize = 15.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onMarkPaid,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.height(26.dp)
                ) {
                    Text("Mark Paid", fontSize = 11.sp, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ReminderListItemCard(
    reminder: ReminderEntity,
    today: LocalDate,
    onMarkPaid: () -> Unit,
    onSnooze: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val dueDate = ReminderDateCalculator.toLocalDateIst(reminder.nextDueDate)
    val daysUntil = ChronoUnit.DAYS.between(today, dueDate).toInt()

    val isPaid = reminder.status == ReminderStatus.PAID
    val isSnoozed = reminder.status == ReminderStatus.SNOOZED

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reminder_item_${reminder.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = Brush.horizontalGradient(
                if (isPaid) listOf(Color(0xFF64748B).copy(alpha = 0.3f), Color(0xFF64748B).copy(alpha = 0.1f))
                else listOf(GlassBorderEmerald, Color(0xFF38BDF8).copy(alpha = 0.2f))
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val icon = when (reminder.type) {
                        ReminderType.EMI -> Icons.Default.AccountBalance
                        ReminderType.SIP -> Icons.Default.TrendingUp
                        ReminderType.FD_MATURITY -> Icons.Default.Savings
                        ReminderType.PPF -> Icons.Default.Shield
                        ReminderType.INSURANCE -> Icons.Default.HealthAndSafety
                        ReminderType.TAX -> Icons.Default.ReceiptLong
                        ReminderType.CUSTOM -> Icons.Default.EventNote
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0x2210B981)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                    }

                    Column {
                        Text(
                            text = reminder.title,
                            color = if (isPaid) TextSecondary else TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = reminder.type.displayName,
                                color = TextMuted,
                                fontSize = 11.sp
                            )
                            Text("•", color = TextMuted, fontSize = 10.sp)
                            Text(
                                text = reminder.frequency.displayName,
                                color = EmeraldLight,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = CurrencyFormatter.formatInr(reminder.amount.toDoubleOrNull() ?: 0.0),
                        color = if (isPaid) TextSecondary else EmeraldPrimary,
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp
                    )

                    Surface(
                        color = when {
                            isPaid -> Color(0x2264748B)
                            isSnoozed -> Color(0x33F59E0B)
                            daysUntil < 0 -> Color(0x33EF4444)
                            daysUntil == 0 -> Color(0x33F59E0B)
                            else -> Color(0x2210B981)
                        },
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = when {
                                isPaid -> "Paid"
                                isSnoozed -> "Snoozed"
                                daysUntil < 0 -> "Overdue"
                                daysUntil == 0 -> "Due Today"
                                daysUntil == 1 -> "Due Tomorrow"
                                else -> "Due in $daysUntil d"
                            },
                            color = when {
                                isPaid -> TextSecondary
                                isSnoozed -> Color(0xFFF59E0B)
                                daysUntil < 0 -> Color(0xFFEF4444)
                                daysUntil == 0 -> Color(0xFFF59E0B)
                                else -> EmeraldPrimary
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = DividerColor.copy(alpha = 0.5f), thickness = 0.8.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Next: ${dueDate.format(DateTimeFormatter.ofPattern("EEE, dd MMM yyyy"))} at ${reminder.notifyTime}",
                    color = TextSecondary,
                    fontSize = 11.sp
                )

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (!isPaid) {
                        TextButton(
                            onClick = onSnooze,
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text("Snooze 1d", fontSize = 11.sp, color = Color(0xFF38BDF8))
                        }

                        Button(
                            onClick = onMarkPaid,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier.height(28.dp).testTag("btn_mark_paid_${reminder.id}")
                        ) {
                            Text("Mark Paid", fontSize = 11.sp, color = Color(0xFF0F172A), fontWeight = FontWeight.Bold)
                        }
                    }

                    IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit", tint = TextSecondary, modifier = Modifier.size(16.dp))
                    }

                    IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun FilterChipItem(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    val isDark = LocalIsDarkTheme.current
    Surface(
        color = if (isSelected) EmeraldPrimary.copy(alpha = if (isDark) 0.2f else 0.14f) else ChipUnselectedBg,
        shape = RoundedCornerShape(20.dp),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = Brush.horizontalGradient(
                if (isSelected) listOf(EmeraldPrimary, Color(0xFF00F2FE))
                else listOf(ChipUnselectedBorder, ChipUnselectedBorder)
            )
        ),
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Text(
            text = title,
            color = if (isSelected) (if (isDark) EmeraldLight else EmeraldDark) else TextSecondary,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun NotificationSettingsBanner(
    onOpenSettings: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("notification_settings_banner"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0x22F59E0B)),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = Brush.horizontalGradient(listOf(Color(0xFFF59E0B), Color(0xFFD97706)))
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.NotificationsOff, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(20.dp))
                Column {
                    Text("Notifications are disabled", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    Text("Enable to receive automated alerts before payments are due.", color = TextSecondary, fontSize = 11.sp)
                }
            }

            Button(
                onClick = onOpenSettings,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B)),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier.height(28.dp).testTag("btn_enable_notifications")
            ) {
                Text("Enable", color = Color(0xFF0F172A), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun OemBatteryGuideBanner(
    brand: OemBatteryOptimizationHelper.OemBrand,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("oem_battery_guide_banner"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0x2238BDF8)),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = Brush.horizontalGradient(listOf(Color(0xFF38BDF8), Color(0xFF818CF8)))
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.BatteryAlert, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(18.dp))
                    Text("${brand.displayName} Optimization Notice", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = TextSecondary, modifier = Modifier.size(16.dp))
                }
            }

            Text(
                text = "${brand.displayName} phones aggressively restrict background workers. Please enable 'Auto-start' and set Battery to 'Unrestricted' so alarms fire reliably.",
                color = TextSecondary,
                fontSize = 11.sp
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                OutlinedButton(
                    onClick = onOpenSettings,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.height(28.dp).testTag("btn_fix_oem_battery")
                ) {
                    Text("Fix Background Settings", fontSize = 11.sp, color = Color(0xFF38BDF8))
                }
            }
        }
    }
}

@Composable
fun EmptyRemindersCard(
    onAddClick: () -> Unit
) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp)
            .testTag("empty_reminders_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(Color(0x3310B981)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.EventAvailable, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(28.dp))
            }

            Text("No Scheduled Reminders", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(
                "Never miss an EMI, SIP, or insurance premium. Add your first due date reminder or save one directly from any calculator.",
                color = TextSecondary,
                fontSize = 12.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            Button(
                onClick = onAddClick,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier.testTag("btn_empty_add_reminder")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = Color(0xFF0F172A))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Reminder", color = Color(0xFF0F172A), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditReminderBottomSheet(
    editingReminder: ReminderEntity?,
    preFillType: ReminderType?,
    preFillTitle: String?,
    preFillAmount: String?,
    preFillDueDay: Int?,
    onDismiss: () -> Unit,
    onSave: (ReminderEntity) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(editingReminder?.title ?: preFillTitle ?: "") }
    var amount by remember { mutableStateOf(editingReminder?.amount ?: preFillAmount ?: "") }
    var type by remember { mutableStateOf(editingReminder?.type ?: preFillType ?: ReminderType.EMI) }
    var frequency by remember { mutableStateOf(editingReminder?.frequency ?: ReminderFrequency.MONTHLY) }
    var dueDay by remember { mutableIntStateOf(editingReminder?.dueDay ?: preFillDueDay ?: 5) }
    var notifyTime by remember { mutableStateOf(editingReminder?.notifyTime ?: "09:00") }
    var notes by remember { mutableStateOf(editingReminder?.notes ?: "") }

    val today = remember { LocalDate.now(ReminderDateCalculator.ZONE_IST) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = DarkSurfaceElevated,
        contentColor = TextPrimary,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (editingReminder != null) "Edit Due Date Reminder" else "New Due Date Reminder",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            // Reminder Type Chips
            Text("Type of Payment", fontSize = 12.sp, color = TextSecondary, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReminderType.entries.forEach { rType ->
                    val isSelected = rType == type
                    Surface(
                        color = if (isSelected) EmeraldPrimary.copy(alpha = 0.25f) else ChipUnselectedBg,
                        shape = RoundedCornerShape(16.dp),
                        border = CardDefaults.outlinedCardBorder().copy(
                            brush = Brush.horizontalGradient(
                                if (isSelected) listOf(EmeraldPrimary, Color(0xFF00F2FE))
                                else listOf(ChipUnselectedBorder, ChipUnselectedBorder)
                            )
                        ),
                        modifier = Modifier.clickable { type = rType }
                    ) {
                        Text(
                            text = rType.displayName,
                            color = if (isSelected) EmeraldLight else TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Title
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Reminder Title / Payee") },
                placeholder = { Text("e.g. HDFC Home Loan, Zerodha Nifty SIP") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("input_reminder_title")
            )

            // Amount
            OutlinedTextField(
                value = amount,
                onValueChange = { amount = sanitizeCurrencyDecimalInput(it) },
                label = { Text("Amount (₹)") },
                placeholder = { Text("e.g. 25000") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("input_reminder_amount")
            )

            // Frequency
            Text("Payment Frequency", fontSize = 12.sp, color = TextSecondary, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ReminderFrequency.entries.forEach { freq ->
                    val isSelected = freq == frequency
                    Surface(
                        color = if (isSelected) Color(0x3338BDF8) else ChipUnselectedBg,
                        shape = RoundedCornerShape(10.dp),
                        border = CardDefaults.outlinedCardBorder().copy(
                            brush = Brush.horizontalGradient(
                                if (isSelected) listOf(Color(0xFF38BDF8), Color(0xFF818CF8))
                                else listOf(ChipUnselectedBorder, ChipUnselectedBorder)
                            )
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { frequency = freq }
                    ) {
                        Text(
                            text = freq.displayName,
                            color = if (isSelected) Color(0xFF38BDF8) else TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            }

            // Due Day Slider (1..31)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Due Day: ${dueDay}th of month",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldPrimary
                    )
                    Text(
                        text = "Month-end clamped (31st -> 30th/28th)",
                        fontSize = 10.sp,
                        color = TextMuted
                    )
                }

                Slider(
                    value = dueDay.toFloat(),
                    onValueChange = { dueDay = it.toInt() },
                    valueRange = 1f..31f,
                    steps = 29,
                    modifier = Modifier.fillMaxWidth().testTag("slider_reminder_due_day")
                )
            }

            // Lead Days Alert Info
            Surface(
                color = Color(0x1F10B981),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Alert schedule: 3 days before, 1 day before, and on the payment date at $notifyTime IST.",
                        color = EmeraldLight,
                        fontSize = 11.sp
                    )
                }
            }

            // Notes
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                placeholder = { Text("Account number, bank details, or auto-debit note") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth().testTag("input_reminder_notes")
            )

            // Save Button
            Button(
                onClick = {
                    if (title.isBlank()) {
                        Toast.makeText(context, "Please enter a reminder title", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val cleanAmount = amount.replace(",", "").trim().ifBlank { "0" }

                    val initialDueDate = ReminderDateCalculator.calculateInitialDueDate(
                        dueDay = dueDay,
                        frequency = frequency,
                        notifyTime = notifyTime,
                        referenceDate = today
                    )

                    val itemToSave = ReminderEntity(
                        id = editingReminder?.id ?: UUID.randomUUID().toString(),
                        type = type,
                        title = title.trim(),
                        amount = cleanAmount,
                        frequency = frequency,
                        dueDay = dueDay,
                        nextDueDate = initialDueDate,
                        leadDays = listOf(3, 1, 0),
                        notifyTime = notifyTime,
                        status = editingReminder?.status ?: ReminderStatus.PENDING,
                        lastPaidDate = editingReminder?.lastPaidDate,
                        linkedHistoryId = editingReminder?.linkedHistoryId,
                        notes = notes.ifBlank { null }
                    )
                    onSave(itemToSave)
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("btn_save_reminder")
            ) {
                Icon(Icons.Default.Save, contentDescription = null, tint = Color(0xFF0F172A))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (editingReminder != null) "Update Reminder" else "Save Reminder",
                    color = Color(0xFF0F172A),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }
    }
}
