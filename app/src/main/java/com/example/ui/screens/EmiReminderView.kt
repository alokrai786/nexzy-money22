package com.example.ui.screens

import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.utils.EmiReminderManager
import com.example.utils.EmiReminderNotificationHelper
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmiReminderView(
    modifier: Modifier = Modifier,
    initialPreFillLoanType: EmiLoanCategory? = null,
    initialPreFillEmi: Double? = null,
    initialPreFillTenureMonths: Int? = null,
    embedInParentScroll: Boolean = false
) {
    val context = LocalContext.current

    // State for reminder items
    var reminders by remember { mutableStateOf(EmiReminderManager.getAllReminders(context)) }
    val approachingReminders = remember(reminders) {
        reminders.filter { item ->
            if (item.isPaidForCurrentMonth()) false
            else {
                val status = item.getPaymentStatus()
                val daysUntil = item.getDaysUntilDue()
                status == EmiPaymentStatus.DUE_TODAY ||
                status == EmiPaymentStatus.DUE_TOMORROW ||
                status == EmiPaymentStatus.OVERDUE ||
                daysUntil <= 7 ||
                daysUntil <= item.reminderAdvanceDays
            }
        }.sortedBy { it.getDaysUntilDue() }
    }
    var selectedTab by remember { mutableIntStateOf(if (approachingReminders.isNotEmpty()) 0 else 1) } // 0: Due Soon, 1: Calendar, 2: Timeline, 3: Portfolio

    // Calendar state
    val calendar = remember { Calendar.getInstance() }
    var currentYear by remember { mutableIntStateOf(calendar.get(Calendar.YEAR)) }
    var currentMonthIndex by remember { mutableIntStateOf(calendar.get(Calendar.MONTH)) } // 0-based
    var selectedDayOfMonth by remember { mutableIntStateOf(calendar.get(Calendar.DAY_OF_MONTH)) }

    // Dialog state for Add/Edit
    var showAddDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<EmiReminderItem?>(null) }

    // Delete confirmation dialog
    var itemToDelete by remember { mutableStateOf<EmiReminderItem?>(null) }

    // Permission launcher for Android 13+
    var hasPostNotificationPermission by remember {
        mutableStateOf(EmiReminderNotificationHelper.hasNotificationPermission(context))
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasPostNotificationPermission = isGranted
        if (isGranted) {
            Toast.makeText(context, "Notifications enabled! Automated alerts will appear.", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Notification permission was declined.", Toast.LENGTH_SHORT).show()
        }
    }

    // Refresh helper
    fun refreshData() {
        reminders = EmiReminderManager.getAllReminders(context)
    }

    // Launch add dialog if initial pre-fill provided
    LaunchedEffect(initialPreFillLoanType, initialPreFillEmi) {
        if (initialPreFillLoanType != null || initialPreFillEmi != null) {
            editingItem = null
            showAddDialog = true
        }
    }

    val containerModifier = if (embedInParentScroll) {
        modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    } else {
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    }

    Column(
        modifier = containerModifier,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Header
        EmiHeaderSection(
            hasPermission = hasPostNotificationPermission,
            onRequestPermission = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    Toast.makeText(context, "Notification alerts are active on this device", Toast.LENGTH_SHORT).show()
                }
            },
            onTestNotification = {
                EmiReminderNotificationHelper.triggerTestNotification(context)
                Toast.makeText(context, "🔔 Test notification sent to system tray!", Toast.LENGTH_SHORT).show()
            },
            onAddNewLoan = {
                editingItem = null
                showAddDialog = true
            }
        )

        // KPI Summary Cards
        EmiKpiSummaryRibbon(reminders = reminders, year = currentYear, month1Indexed = currentMonthIndex + 1)

        // Navigation Tabs (Due Soon List, Calendar, Upcoming Timeline, Portfolio Alerts)
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color(0xFF1E293B),
            contentColor = Color(0xFF38BDF8),
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, Color(0xFF334155), RoundedCornerShape(12.dp))
                .testTag("emi_view_tabs")
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = {
                    Text(
                        text = if (approachingReminders.isNotEmpty()) "⚡ Due Soon (${approachingReminders.size})" else "⚡ Due Soon",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = if (selectedTab == 0 && approachingReminders.isNotEmpty()) Color(0xFFFBBF24) else Color.Unspecified
                    )
                },
                modifier = Modifier.testTag("tab_emi_approaching")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("📅 Calendar", fontWeight = FontWeight.SemiBold, fontSize = 12.sp) },
                modifier = Modifier.testTag("tab_emi_calendar")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("📋 All Loans", fontWeight = FontWeight.SemiBold, fontSize = 12.sp) },
                modifier = Modifier.testTag("tab_emi_timeline")
            )
            Tab(
                selected = selectedTab == 3,
                onClick = { selectedTab = 3 },
                text = { Text("📊 Alerts", fontWeight = FontWeight.SemiBold, fontSize = 12.sp) },
                modifier = Modifier.testTag("tab_emi_portfolio")
            )
        }

        // Tab Content
        when (selectedTab) {
            0 -> {
                // Dedicated List View for Approaching Due Payments
                EmiApproachingListTab(
                    reminders = reminders,
                    year = currentYear,
                    month1Indexed = currentMonthIndex + 1,
                    onTogglePaid = { item ->
                        EmiReminderManager.togglePaidStatus(context, item.id, currentYear, currentMonthIndex + 1)
                        refreshData()
                    },
                    onToggleNotification = { item, enabled ->
                        EmiReminderManager.toggleNotification(context, item.id, enabled)
                        refreshData()
                        Toast.makeText(
                            context,
                            if (enabled) "Notifications turned ON for ${item.loanName}" else "Notifications paused for ${item.loanName}",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onEdit = { item ->
                        editingItem = item
                        showAddDialog = true
                    },
                    onDelete = { item ->
                        itemToDelete = item
                    },
                    onTriggerTestAlert = { item ->
                        EmiReminderNotificationHelper.triggerTestNotification(context, item.loanName, item.formatEmi())
                        Toast.makeText(context, "🔔 Alert dispatched for ${item.loanName}!", Toast.LENGTH_SHORT).show()
                    },
                    onSwitchToCalendar = { selectedTab = 1 },
                    onAddNewLoan = {
                        editingItem = null
                        showAddDialog = true
                    }
                )
            }
            1 -> {
                // Calendar View
                EmiCalendarTab(
                    year = currentYear,
                    monthIndex = currentMonthIndex,
                    selectedDay = selectedDayOfMonth,
                    reminders = reminders,
                    onPrevMonth = {
                        if (currentMonthIndex == 0) {
                            currentMonthIndex = 11
                            currentYear -= 1
                        } else {
                            currentMonthIndex -= 1
                        }
                    },
                    onNextMonth = {
                        if (currentMonthIndex == 11) {
                            currentMonthIndex = 0
                            currentYear += 1
                        } else {
                            currentMonthIndex += 1
                        }
                    },
                    onJumpToday = {
                        val now = Calendar.getInstance()
                        currentYear = now.get(Calendar.YEAR)
                        currentMonthIndex = now.get(Calendar.MONTH)
                        selectedDayOfMonth = now.get(Calendar.DAY_OF_MONTH)
                    },
                    onSelectDay = { day ->
                        selectedDayOfMonth = day
                    },
                    onTogglePaid = { item ->
                        EmiReminderManager.togglePaidStatus(context, item.id, currentYear, currentMonthIndex + 1)
                        refreshData()
                    },
                    onEdit = { item ->
                        editingItem = item
                        showAddDialog = true
                    },
                    onDelete = { item ->
                        itemToDelete = item
                    }
                )
            }
            2 -> {
                // Upcoming Timeline View
                EmiTimelineTab(
                    reminders = reminders,
                    year = currentYear,
                    month1Indexed = currentMonthIndex + 1,
                    onTogglePaid = { item ->
                        EmiReminderManager.togglePaidStatus(context, item.id, currentYear, currentMonthIndex + 1)
                        refreshData()
                    },
                    onToggleNotification = { item, enabled ->
                        EmiReminderManager.toggleNotification(context, item.id, enabled)
                        refreshData()
                        Toast.makeText(
                            context,
                            if (enabled) "Notifications turned ON for ${item.loanName}" else "Notifications paused for ${item.loanName}",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onEdit = { item ->
                        editingItem = item
                        showAddDialog = true
                    },
                    onDelete = { item ->
                        itemToDelete = item
                    }
                )
            }
            3 -> {
                // Portfolio & Health Tab
                EmiPortfolioHealthTab(
                    reminders = reminders,
                    hasPermission = hasPostNotificationPermission,
                    onRequestPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            Toast.makeText(context, "System alerts are enabled", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onSendTestAlert = {
                        EmiReminderNotificationHelper.triggerTestNotification(context)
                        Toast.makeText(context, "🔔 Test notification dispatched!", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    }

    // Add / Edit Dialog
    if (showAddDialog) {
        AddEditEmiDialog(
            existingItem = editingItem,
            preFillCategory = initialPreFillLoanType,
            preFillEmi = initialPreFillEmi,
            preFillTenure = initialPreFillTenureMonths,
            onDismiss = { showAddDialog = false },
            onSave = { newItem ->
                EmiReminderManager.saveReminder(context, newItem)
                refreshData()
                showAddDialog = false
                Toast.makeText(context, "Saved: ${newItem.loanName} with automated alerts", Toast.LENGTH_SHORT).show()
            }
        )
    }

    // Delete confirmation
    if (itemToDelete != null) {
        val item = itemToDelete!!
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = { Text("Delete Loan Reminder?") },
            text = { Text("Are you sure you want to remove reminder for \"${item.loanName}\"? All scheduled notifications for this loan will be cancelled.") },
            confirmButton = {
                Button(
                    onClick = {
                        EmiReminderManager.deleteReminder(context, item.id)
                        refreshData()
                        itemToDelete = null
                        Toast.makeText(context, "Reminder deleted", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { itemToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

// -------------------------------------------------------------
// Header Section
// -------------------------------------------------------------
@Composable
private fun EmiHeaderSection(
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    onTestNotification: () -> Unit,
    onAddNewLoan: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
        shape = RoundedCornerShape(16.dp),
        border = CardDefaults.outlinedCardBorder().copy(brush = Brush.horizontalGradient(listOf(Color(0xFF38BDF8), Color(0xFF818CF8))))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF38BDF8).copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.EventNote,
                            contentDescription = "EMI Calendar",
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "EMI Payment Reminder",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Automated Alerts & Calendar Tracker",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }

                // Add Loan Button
                Button(
                    onClick = onAddNewLoan,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("btn_add_emi_reminder")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add Loan",
                        tint = Color(0xFF0F172A),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Add Loan",
                        color = Color(0xFF0F172A),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }

            // Quick actions & notification status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Permission status chip
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (hasPermission) Color(0xFF10B981).copy(alpha = 0.15f) else Color(0xFFF59E0B).copy(alpha = 0.15f),
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = Brush.horizontalGradient(
                            if (hasPermission) listOf(Color(0xFF10B981), Color(0xFF059669))
                            else listOf(Color(0xFFF59E0B), Color(0xFFD97706))
                        )
                    ),
                    modifier = Modifier.clickable { if (!hasPermission) onRequestPermission() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (hasPermission) Color(0xFF10B981) else Color(0xFFF59E0B))
                        )
                        Text(
                            text = if (hasPermission) "Notifications: Active" else "Enable Alerts",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (hasPermission) Color(0xFF34D399) else Color(0xFFFBBF24)
                        )
                    }
                }

                // Test Notification Action Button
                OutlinedButton(
                    onClick = onTestNotification,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE2E8F0)),
                    modifier = Modifier.testTag("btn_test_emi_alert")
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = "Test Alert",
                        tint = Color(0xFFFBBF24),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "Test Alert Now", fontSize = 12.sp)
                }
            }
        }
    }
}

// -------------------------------------------------------------
// KPI Summary Ribbon
// -------------------------------------------------------------
@Composable
private fun EmiKpiSummaryRibbon(
    reminders: List<EmiReminderItem>,
    year: Int,
    month1Indexed: Int
) {
    val totalMonthlyOutflow = reminders.sumOf { it.monthlyEmi }
    val paidCount = reminders.count { it.isPaidForMonth(year, month1Indexed) }
    val totalCount = reminders.size
    val pendingAmount = reminders.filter { !it.isPaidForMonth(year, month1Indexed) }.sumOf { it.monthlyEmi }

    val format = NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply { maximumFractionDigits = 0 }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Total Outflow
        Card(
            modifier = Modifier.weight(1f),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("Monthly EMI", fontSize = 11.sp, color = Color(0xFF94A3B8))
                Text(
                    text = format.format(totalMonthlyOutflow),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "$totalCount Active Loans",
                    fontSize = 10.sp,
                    color = Color(0xFF38BDF8)
                )
            }
        }

        // Remaining this month
        Card(
            modifier = Modifier.weight(1f),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("Pending Due", fontSize = 11.sp, color = Color(0xFF94A3B8))
                Text(
                    text = format.format(pendingAmount),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (pendingAmount == 0.0) Color(0xFF10B981) else Color(0xFFF87171)
                )
                Text(
                    text = if (pendingAmount == 0.0) "All Paid for Month! 🎉" else "$paidCount of $totalCount Paid",
                    fontSize = 10.sp,
                    color = if (pendingAmount == 0.0) Color(0xFF34D399) else Color(0xFFFBBF24)
                )
            }
        }
    }
}

// -------------------------------------------------------------
// Calendar Tab
// -------------------------------------------------------------
@Composable
private fun EmiCalendarTab(
    year: Int,
    monthIndex: Int,
    selectedDay: Int,
    reminders: List<EmiReminderItem>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToday: () -> Unit,
    onSelectDay: (Int) -> Unit,
    onTogglePaid: (EmiReminderItem) -> Unit,
    onEdit: (EmiReminderItem) -> Unit,
    onDelete: (EmiReminderItem) -> Unit
) {
    val monthCalendar = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, monthIndex)
        set(Calendar.DAY_OF_MONTH, 1)
    }

    val monthName = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(monthCalendar.time)
    val daysInMonth = monthCalendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOfWeek = monthCalendar.get(Calendar.DAY_OF_WEEK) // 1 = Sun, 7 = Sat

    // Check today
    val todayCal = Calendar.getInstance()
    val isCurrentViewingMonth = todayCal.get(Calendar.YEAR) == year && todayCal.get(Calendar.MONTH) == monthIndex
    val todayDay = if (isCurrentViewingMonth) todayCal.get(Calendar.DAY_OF_MONTH) else -1

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Month Navigation Header
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPrevMonth, modifier = Modifier.testTag("btn_prev_month")) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "Previous Month", tint = Color.White)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = monthName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    if (!isCurrentViewingMonth) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF38BDF8).copy(alpha = 0.2f),
                            modifier = Modifier.clickable { onJumpToday() }
                        ) {
                            Text(
                                text = "Today",
                                fontSize = 11.sp,
                                color = Color(0xFF38BDF8),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                IconButton(onClick = onNextMonth, modifier = Modifier.testTag("btn_next_month")) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "Next Month", tint = Color.White)
                }
            }
        }

        // Days of week header (Sun, Mon, Tue, Wed, Thu, Fri, Sat)
        val dayNames = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        Row(modifier = Modifier.fillMaxWidth()) {
            dayNames.forEach { dayName ->
                Text(
                    text = dayName,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (dayName == "Sun" || dayName == "Sat") Color(0xFFF87171) else Color(0xFF94A3B8)
                )
            }
        }

        // Calendar Grid
        val totalCells = 42 // 6 weeks * 7 days
        val leadingEmptyCells = firstDayOfWeek - 1

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
            shape = RoundedCornerShape(12.dp),
            border = CardDefaults.outlinedCardBorder().copy(brush = Brush.linearGradient(listOf(Color(0xFF334155), Color(0xFF1E293B))))
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                var cellIndex = 0
                for (row in 0 until 6) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        for (col in 0 until 7) {
                            val dayNumber = cellIndex - leadingEmptyCells + 1
                            if (cellIndex in leadingEmptyCells until (leadingEmptyCells + daysInMonth)) {
                                val emisForDay = reminders.filter { it.dueDayOfMonth == dayNumber }
                                val hasEmi = emisForDay.isNotEmpty()
                                val isSelected = dayNumber == selectedDay
                                val isToday = dayNumber == todayDay
                                val allPaid = hasEmi && emisForDay.all { it.isPaidForMonth(year, monthIndex + 1) }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .padding(2.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            when {
                                                isSelected -> Color(0xFF38BDF8).copy(alpha = 0.25f)
                                                hasEmi && allPaid -> Color(0xFF10B981).copy(alpha = 0.12f)
                                                hasEmi -> Color(0xFFF59E0B).copy(alpha = 0.12f)
                                                else -> Color.Transparent
                                            }
                                        )
                                        .border(
                                            width = if (isSelected) 1.5.dp else if (isToday) 1.dp else 0.5.dp,
                                            color = when {
                                                isSelected -> Color(0xFF38BDF8)
                                                isToday -> Color(0xFFA78BFA)
                                                hasEmi && allPaid -> Color(0xFF10B981).copy(alpha = 0.4f)
                                                hasEmi -> Color(0xFFF59E0B).copy(alpha = 0.4f)
                                                else -> Color(0xFF334155).copy(alpha = 0.3f)
                                            },
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable { onSelectDay(dayNumber) }
                                        .testTag("cal_day_$dayNumber"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = "$dayNumber",
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected || isToday || hasEmi) FontWeight.Bold else FontWeight.Normal,
                                            color = when {
                                                isSelected -> Color(0xFF38BDF8)
                                                isToday -> Color(0xFFA78BFA)
                                                hasEmi && allPaid -> Color(0xFF34D399)
                                                hasEmi -> Color(0xFFFBBF24)
                                                else -> Color(0xFFE2E8F0)
                                            }
                                        )

                                        // Indicator dot or tick for EMI
                                        if (hasEmi) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                emisForDay.take(2).forEach { item ->
                                                    Box(
                                                        modifier = Modifier
                                                            .size(4.dp)
                                                            .clip(CircleShape)
                                                            .background(if (item.isPaidForMonth(year, monthIndex + 1)) Color(0xFF10B981) else item.category.primaryColor)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                // Empty cell outside month range
                                Spacer(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                )
                            }
                            cellIndex++
                        }
                    }
                    if (cellIndex >= leadingEmptyCells + daysInMonth && row >= 4) break
                }
            }
        }

        // Selected Day Inspector Card
        val selectedDayEmis = reminders.filter { it.dueDayOfMonth == selectedDay }
        val format = NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply { maximumFractionDigits = 0 }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            shape = RoundedCornerShape(16.dp),
            border = CardDefaults.outlinedCardBorder().copy(brush = Brush.horizontalGradient(listOf(Color(0xFF38BDF8).copy(alpha = 0.5f), Color(0xFF818CF8).copy(alpha = 0.5f))))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF38BDF8).copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$selectedDay",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF38BDF8),
                                fontSize = 14.sp
                            )
                        }
                        Column {
                            Text(
                                text = "Payments Due: $selectedDay $monthName",
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontSize = 14.sp
                            )
                            Text(
                                text = if (selectedDayEmis.isEmpty()) "No scheduled EMI for this day" else "${selectedDayEmis.size} Loan(s) Scheduled",
                                color = Color(0xFF94A3B8),
                                fontSize = 12.sp
                            )
                        }
                    }

                    if (selectedDayEmis.isNotEmpty()) {
                        val totalDayAmount = selectedDayEmis.sumOf { it.monthlyEmi }
                        Text(
                            text = format.format(totalDayAmount),
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF38BDF8),
                            fontSize = 16.sp
                        )
                    }
                }

                if (selectedDayEmis.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "✨ Zero payments due on this date. Your cashflow is clear!",
                            color = Color(0xFF94A3B8),
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    selectedDayEmis.forEach { item ->
                        EmiLoanItemRow(
                            item = item,
                            year = year,
                            month1Indexed = monthIndex + 1,
                            onTogglePaid = { onTogglePaid(item) },
                            onEdit = { onEdit(item) },
                            onDelete = { onDelete(item) }
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// Approaching Due List View Tab
// -------------------------------------------------------------
@Composable
private fun EmiApproachingListTab(
    reminders: List<EmiReminderItem>,
    year: Int,
    month1Indexed: Int,
    onTogglePaid: (EmiReminderItem) -> Unit,
    onToggleNotification: (EmiReminderItem, Boolean) -> Unit,
    onEdit: (EmiReminderItem) -> Unit,
    onDelete: (EmiReminderItem) -> Unit,
    onTriggerTestAlert: (EmiReminderItem) -> Unit,
    onSwitchToCalendar: () -> Unit,
    onAddNewLoan: () -> Unit
) {
    val approachingReminders = remember(reminders) {
        reminders.filter { item ->
            if (item.isPaidForCurrentMonth()) false
            else {
                val status = item.getPaymentStatus()
                val daysUntil = item.getDaysUntilDue()
                status == EmiPaymentStatus.DUE_TODAY ||
                status == EmiPaymentStatus.DUE_TOMORROW ||
                status == EmiPaymentStatus.OVERDUE ||
                daysUntil <= 7 ||
                daysUntil <= item.reminderAdvanceDays
            }
        }.sortedBy { it.getDaysUntilDue() }
    }

    val totalApproachingAmount = approachingReminders.sumOf { it.monthlyEmi }
    val format = NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply { maximumFractionDigits = 0 }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Approaching Summary Visual Banner
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_approaching_summary"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
            border = CardDefaults.outlinedCardBorder().copy(
                brush = Brush.horizontalGradient(
                    if (approachingReminders.any { it.getPaymentStatus() == EmiPaymentStatus.DUE_TODAY || it.getPaymentStatus() == EmiPaymentStatus.OVERDUE })
                        listOf(Color(0xFFEF4444), Color(0xFFDC2626))
                    else if (approachingReminders.any { it.getPaymentStatus() == EmiPaymentStatus.DUE_TOMORROW })
                        listOf(Color(0xFFF59E0B), Color(0xFFD97706))
                    else
                        listOf(Color(0xFF38BDF8), Color(0xFF818CF8))
                )
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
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
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0x3338BDF8)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = "Approaching",
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Approaching Payment Deadlines",
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "Due within 7 days or requiring urgent action",
                                fontSize = 11.sp,
                                color = Color(0xFF94A3B8)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0x2238BDF8),
                        border = CardDefaults.outlinedCardBorder().copy(brush = Brush.horizontalGradient(listOf(Color(0xFF38BDF8), Color(0xFF818CF8))))
                    ) {
                        Text(
                            text = "${approachingReminders.size} Due",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF38BDF8),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                if (approachingReminders.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF1E293B))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Total Cash Outflow Needed", fontSize = 11.sp, color = Color(0xFF94A3B8))
                            Text(
                                text = format.format(totalApproachingAmount),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF34D399)
                            )
                        }
                        Text(
                            text = "Maintain sufficient balance across accounts",
                            fontSize = 10.sp,
                            color = Color(0xFFFBBF24),
                            modifier = Modifier.widthIn(max = 160.dp),
                            textAlign = TextAlign.End
                        )
                    }
                }
            }
        }

        // Empty state vs List View
        if (approachingReminders.isEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("empty_approaching_card"),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(14.dp),
                border = CardDefaults.outlinedCardBorder().copy(brush = Brush.horizontalGradient(listOf(Color(0xFF10B981).copy(alpha = 0.5f), Color(0xFF059669).copy(alpha = 0.5f))))
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "All Clear",
                        tint = Color(0xFF34D399),
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = "🎉 You're All Caught Up!",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "No EMI payments are due within the next 7 days. All your active commitments are either settled for this month or scheduled for later in the month.",
                        fontSize = 12.sp,
                        color = Color(0xFF94A3B8),
                        textAlign = TextAlign.Center,
                        lineHeight = 17.sp
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onSwitchToCalendar,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("View Full Calendar", fontSize = 12.sp, color = Color(0xFF38BDF8))
                        }
                        Button(
                            onClick = onAddNewLoan,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Add Loan", fontSize = 12.sp, color = Color(0xFF0F172A), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            approachingReminders.forEach { item ->
                ApproachingLoanCard(
                    item = item,
                    year = year,
                    month1Indexed = month1Indexed,
                    onTogglePaid = { onTogglePaid(item) },
                    onToggleNotification = { enabled -> onToggleNotification(item, enabled) },
                    onEdit = { onEdit(item) },
                    onDelete = { onDelete(item) },
                    onTriggerTestAlert = { onTriggerTestAlert(item) }
                )
            }
        }
    }
}

@Composable
private fun ApproachingLoanCard(
    item: EmiReminderItem,
    year: Int,
    month1Indexed: Int,
    onTogglePaid: () -> Unit,
    onToggleNotification: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTriggerTestAlert: () -> Unit
) {
    val status = item.getPaymentStatus()
    val daysUntil = item.getDaysUntilDue()
    val isPaid = item.isPaidForMonth(year, month1Indexed)

    val (cardBorder, badgeColor, badgeText) = when (status) {
        EmiPaymentStatus.DUE_TODAY -> Triple(
            listOf(Color(0xFFEF4444), Color(0xFFDC2626)),
            Color(0xFFEF4444),
            "🚨 Due Today"
        )
        EmiPaymentStatus.OVERDUE -> Triple(
            listOf(Color(0xFFDC2626), Color(0xFF991B1B)),
            Color(0xFFDC2626),
            "⚠️ Overdue"
        )
        EmiPaymentStatus.DUE_TOMORROW -> Triple(
            listOf(Color(0xFFF59E0B), Color(0xFFD97706)),
            Color(0xFFF59E0B),
            "⏰ Due Tomorrow"
        )
        else -> Triple(
            listOf(Color(0xFF38BDF8), Color(0xFF818CF8)),
            Color(0xFF38BDF8),
            if (daysUntil == 1) "In 1 Day" else "In $daysUntil Days"
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("approaching_loan_${item.id}"),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
        shape = RoundedCornerShape(14.dp),
        border = CardDefaults.outlinedCardBorder().copy(brush = Brush.horizontalGradient(cardBorder))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header: Category icon, Name & Bank, Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(item.category.primaryColor.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = item.category.icon,
                            contentDescription = item.category.title,
                            tint = item.category.primaryColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column {
                        Text(
                            text = item.loanName,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "${item.lenderBank} • Due ${item.dueDayOfMonth}th",
                            fontSize = 11.sp,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = badgeColor.copy(alpha = 0.15f),
                    border = CardDefaults.outlinedCardBorder().copy(brush = Brush.horizontalGradient(listOf(badgeColor, badgeColor.copy(alpha = 0.6f))))
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Amount & Mode
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0F172A))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Monthly EMI", fontSize = 11.sp, color = Color(0xFF94A3B8))
                    Text(
                        text = item.formatEmi(),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF34D399)
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (item.isAutoDebit) "NACH Auto-Debit" else "Manual Payment",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (item.isAutoDebit) Color(0xFF38BDF8) else Color(0xFFFBBF24)
                    )
                    if (item.accountNumberLast4.isNotBlank()) {
                        Text(
                            text = "A/c •••• ${item.accountNumberLast4}",
                            fontSize = 10.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                }
            }

            // Advisory text
            Text(
                text = if (item.isAutoDebit) {
                    "Auto-debit will execute on ${item.dueDayOfMonth}th. Keep sufficient balance to prevent ECS bounce fee."
                } else {
                    "Complete manual payment via UPI / Net banking before due date."
                },
                fontSize = 11.sp,
                color = Color(0xFF94A3B8)
            )

            // Actions row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onTogglePaid,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isPaid) Color(0xFF059669) else Color(0xFF10B981)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_mark_paid_${item.id}"),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = if (isPaid) Icons.Default.CheckCircle else Icons.Default.Check,
                        contentDescription = "Paid",
                        modifier = Modifier.size(16.dp),
                        tint = Color.White
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isPaid) "Paid ✅" else "Mark Paid",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                OutlinedButton(
                    onClick = onTriggerTestAlert,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("btn_test_alert_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = "Test Notification",
                        tint = Color(0xFFFBBF24),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Test Alert", fontSize = 11.sp, color = Color(0xFFE2E8F0))
                }

                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("btn_edit_${item.id}")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = Color(0xFF94A3B8), modifier = Modifier.size(16.dp))
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("btn_delete_${item.id}")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

// -------------------------------------------------------------
// Timeline View Tab
// -------------------------------------------------------------
@Composable
private fun EmiTimelineTab(
    reminders: List<EmiReminderItem>,
    year: Int,
    month1Indexed: Int,
    onTogglePaid: (EmiReminderItem) -> Unit,
    onToggleNotification: (EmiReminderItem, Boolean) -> Unit,
    onEdit: (EmiReminderItem) -> Unit,
    onDelete: (EmiReminderItem) -> Unit
) {
    val sortedList = remember(reminders) {
        reminders.sortedBy { it.getDaysUntilDue() }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Upcoming Payment Deadlines",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )

        if (sortedList.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                    Text("No loans configured. Click \"Add Loan\" above to set your first reminder.", color = Color(0xFF94A3B8))
                }
            }
        } else {
            sortedList.forEach { item ->
                EmiDetailedCard(
                    item = item,
                    year = year,
                    month1Indexed = month1Indexed,
                    onTogglePaid = { onTogglePaid(item) },
                    onToggleNotification = { enabled -> onToggleNotification(item, enabled) },
                    onEdit = { onEdit(item) },
                    onDelete = { onDelete(item) }
                )
            }
        }
    }
}

// -------------------------------------------------------------
// Portfolio & Health Tab
// -------------------------------------------------------------
@Composable
private fun EmiPortfolioHealthTab(
    reminders: List<EmiReminderItem>,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    onSendTestAlert: () -> Unit
) {
    val context = LocalContext.current
    var monthlyNetIncomeInput by remember { mutableStateOf("125000") }
    val monthlyNetIncome = monthlyNetIncomeInput.toDoubleOrNull() ?: 125000.0

    val totalMonthlyEmi = reminders.sumOf { it.monthlyEmi }
    val totalRemainingDebt = reminders.sumOf { it.getRemainingAmount() }
    val foirPercentage = if (monthlyNetIncome > 0) (totalMonthlyEmi / monthlyNetIncome) * 100 else 0.0

    val format = NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply { maximumFractionDigits = 0 }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Notification Settings Status Banner
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = if (hasPermission) Color(0xFF064E3B).copy(alpha = 0.5f) else Color(0xFF78350F).copy(alpha = 0.5f)
            ),
            shape = RoundedCornerShape(14.dp),
            border = CardDefaults.outlinedCardBorder().copy(
                brush = Brush.horizontalGradient(
                    if (hasPermission) listOf(Color(0xFF10B981), Color(0xFF059669))
                    else listOf(Color(0xFFF59E0B), Color(0xFFDC2626))
                )
            )
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (hasPermission) Icons.Default.CheckCircle else Icons.Default.Warning,
                            contentDescription = "Status",
                            tint = if (hasPermission) Color(0xFF34D399) else Color(0xFFFBBF24)
                        )
                        Text(
                            text = if (hasPermission) "Automated Alerts Ready" else "Notifications Required",
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    if (!hasPermission) {
                        Button(
                            onClick = onRequestPermission,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("Enable Alerts", fontSize = 12.sp, color = Color(0xFF0F172A), fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Text(
                    text = if (hasPermission)
                        "Background alarms are synchronized with system AlarmManager. You will receive punctual alerts 1 to 3 days before your due date."
                    else
                        "Grant notification permission to allow NexzyMoney to alert you prior to NACH debits and avoid ECS bounce charges.",
                    fontSize = 12.sp,
                    color = Color(0xFFE2E8F0)
                )

                Button(
                    onClick = onSendTestAlert,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.NotificationsActive, contentDescription = "Test", tint = Color(0xFF38BDF8), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Trigger Instant Test Notification in Status Bar", color = Color(0xFF38BDF8), fontSize = 12.sp)
                }
            }
        }

        // Debt-to-Income / FOIR Health Gauge
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "FOIR / Debt Obligation Health",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Text(
                    text = "Fixed Obligation to Income Ratio (FOIR) measures what percentage of your monthly salary is committed to EMIs.",
                    fontSize = 12.sp,
                    color = Color(0xFF94A3B8)
                )

                // Monthly income input
                OutlinedTextField(
                    value = monthlyNetIncomeInput,
                    onValueChange = { monthlyNetIncomeInput = it },
                    label = { Text("Your Monthly Net In-Hand Income (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFF38BDF8),
                        unfocusedBorderColor = Color(0xFF475569)
                    )
                )

                // FOIR Result Bar
                val healthColor = when {
                    foirPercentage <= 40.0 -> Color(0xFF10B981) // Healthy
                    foirPercentage <= 50.0 -> Color(0xFFF59E0B) // Moderate
                    else -> Color(0xFFEF4444) // Over-leveraged
                }

                val healthStatusText = when {
                    foirPercentage <= 40.0 -> "Safe & Healthy (Ideal is <40%)"
                    foirPercentage <= 50.0 -> "Moderate Burden (Exercise caution)"
                    else -> "High Debt Risk (>50% of income in EMIs)"
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Current FOIR: ${"%.1f".format(foirPercentage)}%", fontWeight = FontWeight.Bold, color = healthColor)
                        Text(text = healthStatusText, fontSize = 12.sp, color = healthColor)
                    }

                    LinearProgressIndicator(
                        progress = { (foirPercentage / 100.0).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = healthColor,
                        trackColor = Color(0xFF334155)
                    )
                }

                // Summary Numbers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Total Monthly EMI", fontSize = 11.sp, color = Color(0xFF94A3B8))
                            Text(format.format(totalMonthlyEmi), fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Estimated Total Balance", fontSize = 11.sp, color = Color(0xFF94A3B8))
                            Text(format.format(totalRemainingDebt), fontWeight = FontWeight.Bold, color = Color(0xFF38BDF8))
                        }
                    }
                }
            }
        }

        // NACH Auto-Debit Best Practices Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Security, contentDescription = "Security", tint = Color(0xFF34D399))
                    Text("NACH Auto-Debit Protection Rules", fontWeight = FontWeight.Bold, color = Color.White)
                }
                Text("• Maintain 1.5x your EMI amount in the bank at least 24 hours prior to the due date.", fontSize = 12.sp, color = Color(0xFFCBD5E1))
                Text("• Failed NACH debits incur ₹450-₹750 bounce fees from the bank plus penal interest from the lender.", fontSize = 12.sp, color = Color(0xFFCBD5E1))
                Text("• A single bounce is reported to CIBIL/Experian and can lower credit scores by 25-50 points.", fontSize = 12.sp, color = Color(0xFFCBD5E1))
            }
        }
    }
}

// -------------------------------------------------------------
// Component: Single Loan Item Row inside Calendar Day
// -------------------------------------------------------------
@Composable
private fun EmiLoanItemRow(
    item: EmiReminderItem,
    year: Int,
    month1Indexed: Int,
    onTogglePaid: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isPaid = item.isPaidForMonth(year, month1Indexed)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
        shape = RoundedCornerShape(12.dp),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = Brush.horizontalGradient(
                if (isPaid) listOf(Color(0xFF10B981).copy(alpha = 0.5f), Color(0xFF059669).copy(alpha = 0.5f))
                else listOf(Color(0xFF334155), Color(0xFF475569))
            )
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
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(item.category.primaryColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.category.icon,
                        contentDescription = item.category.title,
                        tint = item.category.primaryColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column {
                    Text(
                        text = item.loanName,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.lenderBank} • ${if (item.isAutoDebit) "NACH Auto" else "Manual"}",
                        fontSize = 11.sp,
                        color = Color(0xFF94A3B8)
                    )
                    Text(
                        text = item.formatEmi(),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isPaid) Color(0xFF34D399) else Color(0xFF38BDF8)
                    )
                }
            }

            // Actions: Mark paid button and edit
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Paid Toggle Button
                Button(
                    onClick = onTogglePaid,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isPaid) Color(0xFF10B981) else Color(0xFF1E293B)
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("btn_paid_toggle_${item.id}")
                ) {
                    Icon(
                        imageVector = if (isPaid) Icons.Default.Check else Icons.Default.CheckCircleOutline,
                        contentDescription = "Paid",
                        tint = if (isPaid) Color.White else Color(0xFF94A3B8),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isPaid) "Paid" else "Pay",
                        fontSize = 11.sp,
                        color = if (isPaid) Color.White else Color(0xFFE2E8F0)
                    )
                }

                IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = Color(0xFF94A3B8), modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

// -------------------------------------------------------------
// Component: Detailed Loan Card inside Timeline
// -------------------------------------------------------------
@Composable
private fun EmiDetailedCard(
    item: EmiReminderItem,
    year: Int,
    month1Indexed: Int,
    onTogglePaid: () -> Unit,
    onToggleNotification: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isPaid = item.isPaidForMonth(year, month1Indexed)
    val daysUntilDue = item.getDaysUntilDue()
    val tenureProgress = if (item.totalTenureMonths > 0) item.paidTenureMonths.toFloat() / item.totalTenureMonths else 0f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_loan_${item.id}"),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
        shape = RoundedCornerShape(14.dp),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = Brush.horizontalGradient(
                if (isPaid) listOf(Color(0xFF10B981).copy(alpha = 0.5f), Color(0xFF059669).copy(alpha = 0.5f))
                else listOf(Color(0xFF334155), Color(0xFF475569))
            )
        )
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Top Row: Category icon, Name & Bank, Amount
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(item.category.primaryColor.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = item.category.icon,
                            contentDescription = item.category.title,
                            tint = item.category.primaryColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column {
                        Text(
                            text = item.loanName,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "${item.lenderBank} • Due ${item.dueDayOfMonth}th of month",
                            fontSize = 11.sp,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = item.formatEmi(),
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF38BDF8),
                        fontSize = 16.sp
                    )
                    // Due countdown chip
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = when {
                            isPaid -> Color(0xFF10B981).copy(alpha = 0.2f)
                            daysUntilDue == 0 -> Color(0xFFEF4444).copy(alpha = 0.2f)
                            daysUntilDue <= 2 -> Color(0xFFF59E0B).copy(alpha = 0.2f)
                            else -> Color(0xFF3B82F6).copy(alpha = 0.2f)
                        }
                    ) {
                        Text(
                            text = when {
                                isPaid -> "Paid for Month ✓"
                                daysUntilDue == 0 -> "Due Today!"
                                daysUntilDue == 1 -> "Due Tomorrow"
                                else -> "Due in $daysUntilDue days"
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                isPaid -> Color(0xFF34D399)
                                daysUntilDue == 0 -> Color(0xFFF87171)
                                daysUntilDue <= 2 -> Color(0xFFFBBF24)
                                else -> Color(0xFF60A5FA)
                            },
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Tenure Progress Bar
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Tenure: ${item.paidTenureMonths} of ${item.totalTenureMonths} EMIs completed",
                        fontSize = 11.sp,
                        color = Color(0xFF94A3B8)
                    )
                    Text(
                        text = "${"%.0f".format(tenureProgress * 100)}%",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFCBD5E1)
                    )
                }
                LinearProgressIndicator(
                    progress = { tenureProgress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = item.category.primaryColor,
                    trackColor = Color(0xFF334155)
                )
            }

            // Action row: NACH status, notification toggle, mark paid button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Auto Debit badge
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        imageVector = if (item.isAutoDebit) Icons.Default.Autorenew else Icons.Default.Payment,
                        contentDescription = "Mode",
                        tint = if (item.isAutoDebit) Color(0xFF34D399) else Color(0xFFFBBF24),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (item.isAutoDebit) "NACH Auto Debit" else "Manual Transfer",
                        fontSize = 11.sp,
                        color = if (item.isAutoDebit) Color(0xFF34D399) else Color(0xFFFBBF24)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Notification toggle icon
                    IconButton(
                        onClick = { onToggleNotification(!item.isNotificationEnabled) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = if (item.isNotificationEnabled) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                            contentDescription = "Alerts",
                            tint = if (item.isNotificationEnabled) Color(0xFFFBBF24) else Color(0xFF64748B),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Mark as Paid Button
                    Button(
                        onClick = onTogglePaid,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isPaid) Color(0xFF10B981) else Color(0xFF38BDF8)
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (isPaid) "Paid ✓" else "Mark Paid",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isPaid) Color.White else Color(0xFF0F172A)
                        )
                    }

                    IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit", tint = Color(0xFF94A3B8), modifier = Modifier.size(16.dp))
                    }

                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// Dialog: Add / Edit Loan EMI Reminder
// -------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditEmiDialog(
    existingItem: EmiReminderItem?,
    preFillCategory: EmiLoanCategory? = null,
    preFillEmi: Double? = null,
    preFillTenure: Int? = null,
    onDismiss: () -> Unit,
    onSave: (EmiReminderItem) -> Unit
) {
    var loanName by remember {
        mutableStateOf(
            existingItem?.loanName
                ?: if (preFillCategory != null) "${preFillCategory.title} EMI" else "Home Loan EMI"
        )
    }
    var lenderBank by remember { mutableStateOf(existingItem?.lenderBank ?: "HDFC Bank") }
    var monthlyEmiInput by remember {
        mutableStateOf(
            existingItem?.monthlyEmi?.toLong()?.toString()
                ?: preFillEmi?.toLong()?.toString()
                ?: "25000"
        )
    }
    var dueDayOfMonth by remember { mutableIntStateOf(existingItem?.dueDayOfMonth ?: 5) }
    var selectedCategory by remember {
        mutableStateOf(existingItem?.category ?: preFillCategory ?: EmiLoanCategory.HOME)
    }
    var totalTenureInput by remember {
        mutableStateOf(
            existingItem?.totalTenureMonths?.toString()
                ?: preFillTenure?.toString()
                ?: selectedCategory.defaultTenureMonths.toString()
        )
    }
    var paidTenureInput by remember {
        mutableStateOf(existingItem?.paidTenureMonths?.toString() ?: "6")
    }
    var isAutoDebit by remember { mutableStateOf(existingItem?.isAutoDebit ?: true) }
    var reminderAdvanceDays by remember { mutableIntStateOf(existingItem?.reminderAdvanceDays ?: 2) }
    var accountNumberLast4 by remember { mutableStateOf(existingItem?.accountNumberLast4 ?: "") }
    var notes by remember { mutableStateOf(existingItem?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existingItem == null) "Schedule New EMI Reminder" else "Edit Loan Reminder",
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
                // Category Selector Chips
                Text("Loan Category", fontSize = 12.sp, color = Color(0xFF94A3B8), fontWeight = FontWeight.SemiBold)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(EmiLoanCategory.values()) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = {
                                selectedCategory = cat
                                if (existingItem == null && loanName.endsWith("EMI")) {
                                    loanName = "${cat.title} EMI"
                                    totalTenureInput = cat.defaultTenureMonths.toString()
                                }
                            },
                            label = { Text(cat.shortName, fontSize = 12.sp) },
                            leadingIcon = {
                                Icon(cat.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        )
                    }
                }

                // Loan Name Input
                OutlinedTextField(
                    value = loanName,
                    onValueChange = { loanName = it },
                    label = { Text("Loan Title / Name") },
                    placeholder = { Text("e.g. HDFC Home Loan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_loan_name")
                )

                // Bank Name Input
                OutlinedTextField(
                    value = lenderBank,
                    onValueChange = { lenderBank = it },
                    label = { Text("Lender / Bank") },
                    placeholder = { Text("e.g. HDFC, SBI, ICICI") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_lender_bank")
                )

                // Monthly EMI Amount
                OutlinedTextField(
                    value = monthlyEmiInput,
                    onValueChange = { monthlyEmiInput = it },
                    label = { Text("Monthly EMI Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_emi_amount")
                )

                // Due Day of Month Selector (1..31)
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Due Date: ${dueDayOfMonth}th of month", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF38BDF8))
                        Text("Day 1 to 31", fontSize = 11.sp, color = Color(0xFF94A3B8))
                    }
                    Slider(
                        value = dueDayOfMonth.toFloat(),
                        onValueChange = { dueDayOfMonth = it.toInt() },
                        valueRange = 1f..31f,
                        steps = 29,
                        modifier = Modifier.fillMaxWidth().testTag("slider_due_day")
                    )
                }

                // Reminder notice advance days
                Text("Alert Schedule", fontSize = 12.sp, color = Color(0xFF94A3B8), fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0 to "Same Day", 1 to "1 Day Prior", 2 to "2 Days Prior", 3 to "3 Days Prior").forEach { (days, label) ->
                        FilterChip(
                            selected = reminderAdvanceDays == days,
                            onClick = { reminderAdvanceDays = days },
                            label = { Text(label, fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Tenure inputs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = totalTenureInput,
                        onValueChange = { totalTenureInput = it },
                        label = { Text("Total EMIs") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = paidTenureInput,
                        onValueChange = { paidTenureInput = it },
                        label = { Text("Paid EMIs") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Auto-Debit switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("NACH Auto-Debit (ECS)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text("Keep balance ready 24h prior to prevent bounce", fontSize = 11.sp, color = Color(0xFF94A3B8))
                    }
                    Switch(
                        checked = isAutoDebit,
                        onCheckedChange = { isAutoDebit = it }
                    )
                }

                // Account number last 4
                OutlinedTextField(
                    value = accountNumberLast4,
                    onValueChange = { if (it.length <= 4) accountNumberLast4 = it },
                    label = { Text("Debit Account (Last 4 digits)") },
                    placeholder = { Text("e.g. 5432") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val emiVal = monthlyEmiInput.toDoubleOrNull() ?: 25000.0
                    val totalTenure = totalTenureInput.toIntOrNull() ?: 60
                    val paidTenure = paidTenureInput.toIntOrNull() ?: 0

                    val item = EmiReminderItem(
                        id = existingItem?.id ?: "emi_${System.currentTimeMillis()}",
                        loanName = loanName.ifBlank { "Loan EMI" },
                        lenderBank = lenderBank.ifBlank { "Bank" },
                        monthlyEmi = emiVal,
                        dueDayOfMonth = dueDayOfMonth,
                        category = selectedCategory,
                        totalTenureMonths = totalTenure,
                        paidTenureMonths = paidTenure,
                        isAutoDebit = isAutoDebit,
                        reminderAdvanceDays = reminderAdvanceDays,
                        reminderTimeHour = 9,
                        reminderTimeMinute = 0,
                        isNotificationEnabled = true,
                        lastPaidMonthKey = existingItem?.lastPaidMonthKey,
                        accountNumberLast4 = accountNumberLast4,
                        notes = notes
                    )
                    onSave(item)
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8)),
                modifier = Modifier.testTag("btn_save_emi_dialog")
            ) {
                Text("Save Reminder", color = Color(0xFF0F172A), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
