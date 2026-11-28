package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Star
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.HistoryEntryEntity
import com.example.data.repository.HistoryRepository
import com.example.model.CalculatorType
import com.example.ui.components.NexzyStatusBanner
import com.example.ui.components.NexzyStatusTone
import com.example.ui.theme.*
import com.example.utils.HistoryShareHelper
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Full-featured History Screen for NexzyMoney:
 * - Records calculation & report runs with instant retrieval
 * - Search by keyword, calculator title or input numbers
 * - Filter chips (All, Favorites & Saved, SIP, Loan EMI, FIRE, Tax, Lumpsum)
 * - Tap an entry to reopen the corresponding calculator with inputs restored
 * - Share options: PDF report on-demand, WhatsApp summary, Branded Image Card
 * - Pre-share sensitivity warning dialog notifying user about financial figures
 * - Device storage privacy disclaimer note
 * - Swipe/button to delete and "Clear All History" with safety confirmation
 */
@Composable
fun HistoryScreen(
    onNavigateBack: () -> Unit = {},
    onOpenCalculator: (CalculatorType) -> Unit = {},
    isPrimaryDestination: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val repository = remember { HistoryRepository.getInstance(context) }

    val allHistory by repository.allHistory.collectAsState(initial = emptyList())
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("ALL") } // ALL, FAVORITES, SIP, LOAN, RETIREMENT, TAX, LUMPSUM
    var showClearAllDialog by remember { mutableStateOf(false) }
    var itemToDelete by remember { mutableStateOf<HistoryEntryEntity?>(null) }
    var pendingShareEntry by remember { mutableStateOf<HistoryEntryEntity?>(null) }
    var pendingShareType by remember { mutableStateOf<ShareMode?>(null) }
    var showShareWarningDialog by remember { mutableStateOf(false) }

    if (!isPrimaryDestination) {
        BackHandler {
            onNavigateBack()
        }
    }

    // Filter and search logic
    val filteredEntries = remember(allHistory, searchQuery, selectedFilter) {
        allHistory.filter { entry ->
            val resolvedCalc = resolveHistoryCalculator(entry.calculatorId)
            val matchesFilter = when (selectedFilter) {
                "FAVORITES" -> entry.isFavorite || entry.isSaved
                "SIP" -> entry.calculatorId.contains("sip", ignoreCase = true)
                "LOAN" -> entry.calculatorId.contains("loan", ignoreCase = true) || entry.calculatorId.contains("emi", ignoreCase = true)
                "RETIREMENT" -> entry.calculatorId.contains("retirement", ignoreCase = true) || entry.calculatorId.contains("fire", ignoreCase = true)
                "TAX" -> entry.calculatorId.contains("tax", ignoreCase = true) || entry.calculatorId.contains("gains", ignoreCase = true)
                "LUMPSUM" -> entry.calculatorId.contains("lump", ignoreCase = true)
                else -> true
            }

            val matchesSearch = if (searchQuery.isBlank()) true else {
                entry.title.contains(searchQuery, ignoreCase = true) ||
                entry.calculatorId.contains(searchQuery, ignoreCase = true) ||
                resolvedCalc.title.contains(searchQuery, ignoreCase = true) ||
                resolvedCalc.category.title.contains(searchQuery, ignoreCase = true) ||
                entry.resultSummaryJson.contains(searchQuery, ignoreCase = true) ||
                entry.inputsJson.contains(searchQuery, ignoreCase = true)
            }

            matchesFilter && matchesSearch
        }
    }

    val groupedEntries = remember(filteredEntries) {
        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val startOfToday = cal.timeInMillis
        cal.add(java.util.Calendar.DAY_OF_YEAR, -1)
        val startOfYesterday = cal.timeInMillis

        val todayList = mutableListOf<HistoryEntryEntity>()
        val yesterdayList = mutableListOf<HistoryEntryEntity>()
        val earlierList = mutableListOf<HistoryEntryEntity>()

        filteredEntries.forEach { entry ->
            when {
                entry.createdAt >= startOfToday -> todayList.add(entry)
                entry.createdAt >= startOfYesterday -> yesterdayList.add(entry)
                else -> earlierList.add(entry)
            }
        }

        listOf(
            HistoryDateGroup.TODAY to todayList,
            HistoryDateGroup.YESTERDAY to yesterdayList,
            HistoryDateGroup.EARLIER to earlierList
        ).filter { it.second.isNotEmpty() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBg)
            .testTag("history_screen")
    ) {
        // Inline Header (avoids nested Scaffold & duplicate window inset padding)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkSurface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (!isPrimaryDestination) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("history_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Column {
                    Text(
                        text = "Calculation History",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = "${allHistory.size} saved simulations on this device",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            if (allHistory.isNotEmpty()) {
                TextButton(
                    onClick = { showClearAllDialog = true },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("history_clear_all_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Clear all",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Clear All",
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        HorizontalDivider(color = DividerColor, thickness = 1.dp)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Privacy & Device Storage Disclaimer
            item {
                val colorScheme = MaterialTheme.colorScheme
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colorScheme.primaryContainer.copy(alpha = if (LocalIsDarkTheme.current) 0.45f else 0.55f),
                    border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth().testTag("history_privacy_notice")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "History is stored privately only on this device unless you sign in and turn on cloud sync. It is excluded from system cloud backups.",
                            color = colorScheme.onSurface,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            // Search Bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search simulations, amounts, or calculators...", color = TextMuted, fontSize = 13.sp) },
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.Search, contentDescription = "Search", tint = TextMuted)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear Search", tint = TextMuted)
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = DarkSurfaceElevated,
                        unfocusedContainerColor = DarkSurfaceElevated,
                        focusedBorderColor = FiroziElectric,
                        unfocusedBorderColor = GlassBorderSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_search_input")
                )
            }

            // Category Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HistoryFilterChip("All", selectedFilter == "ALL") { selectedFilter = "ALL" }
                    HistoryFilterChip("★ Favorites & Saved", selectedFilter == "FAVORITES") { selectedFilter = "FAVORITES" }
                    HistoryFilterChip("SIP", selectedFilter == "SIP") { selectedFilter = "SIP" }
                    HistoryFilterChip("Loan EMI", selectedFilter == "LOAN") { selectedFilter = "LOAN" }
                    HistoryFilterChip("Retirement & FIRE", selectedFilter == "RETIREMENT") { selectedFilter = "RETIREMENT" }
                    HistoryFilterChip("Tax & Gains", selectedFilter == "TAX") { selectedFilter = "TAX" }
                    HistoryFilterChip("Lumpsum", selectedFilter == "LUMPSUM") { selectedFilter = "LUMPSUM" }
                }
            }

            // Empty State
            if (filteredEntries.isEmpty()) {
                item {
                    NexzyStatusBanner(
                        tone = NexzyStatusTone.EMPTY,
                        title = if (searchQuery.isNotBlank()) "No simulations match \"$searchQuery\"" else "No history records yet",
                        message = "Simulations are recorded when you calculate, save plans, or export reports.",
                        icon = Icons.Default.History,
                        modifier = Modifier
                            .padding(vertical = 20.dp)
                            .testTag("history_empty_state")
                    )
                }
            } else {
                // Chronologically grouped history list (Today, Yesterday, Earlier)
                groupedEntries.forEach { (group, groupEntries) ->
                    item(key = "group_header_${group.name}") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                                .testTag("history_group_${group.name.lowercase(Locale.getDefault())}"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = group.label.uppercase(Locale.getDefault()),
                                color = TextSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = DarkSurfaceElevated,
                                border = BorderStroke(1.dp, DividerColor)
                            ) {
                                Text(
                                    text = "${groupEntries.size}",
                                    color = TextMuted,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    items(groupEntries, key = { it.id }) { entry ->
                        HistoryItemCard(
                            entry = entry,
                            onClick = {
                                // Map calculatorId to CalculatorType and check release availability
                                val calcType = resolveHistoryCalculator(entry.calculatorId)
                                val (consolidated, _) = CalculatorType.mapToConsolidated(calcType)
                                if (!consolidated.isReleaseEnabled) {
                                    Toast.makeText(
                                        context,
                                        CalculatorType.unavailableMessage(consolidated),
                                        Toast.LENGTH_LONG
                                    ).show()
                                    return@HistoryItemCard
                                }
                                // Check if statutory rules differ
                                val currentRules = HistoryRepository.CURRENT_RULES_VERSION
                                if (entry.rulesVersion != currentRules && entry.rulesVersion.isNotBlank()) {
                                    val oldSummary = entry.resultSummaryJson.take(60)
                                    Toast.makeText(
                                        context,
                                        "Recalculated with current rules (was: $oldSummary)",
                                        Toast.LENGTH_LONG
                                    ).show()
                                } else {
                                    Toast.makeText(context, "Reopening ${entry.title}", Toast.LENGTH_SHORT).show()
                                }
                                onOpenCalculator(consolidated)
                            },
                            onToggleFavorite = {
                                coroutineScope.launch {
                                    repository.toggleFavorite(entry.id, entry.isFavorite)
                                }
                            },
                            onDelete = {
                                itemToDelete = entry
                            },
                            onShare = { mode ->
                                pendingShareEntry = entry
                                pendingShareType = mode
                                showShareWarningDialog = true
                            }
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }

    // Pre-Share Financial Warning Dialog
    if (showShareWarningDialog && pendingShareEntry != null && pendingShareType != null) {
        val entry = pendingShareEntry!!
        val mode = pendingShareType!!

        AlertDialog(
            onDismissRequest = {
                showShareWarningDialog = false
                pendingShareEntry = null
                pendingShareType = null
            },
            icon = {
                Icon(
                    imageVector = Icons.Default.WarningAmber,
                    contentDescription = null,
                    tint = AmberAccent,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = "Share Financial Figures?",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            },
            text = {
                Text(
                    text = "This simulation for \"${entry.title}\" contains personal financial projections, portfolio totals, or loan figures. Ensure you only share with trusted recipients.",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showShareWarningDialog = false
                        val targetEntry = entry
                        val targetMode = mode
                        pendingShareEntry = null
                        pendingShareType = null
                        coroutineScope.launch {
                            repository.incrementShareCount(targetEntry.id)
                            when (targetMode) {
                                ShareMode.WHATSAPP -> {
                                    HistoryShareHelper.shareWhatsAppText(context, targetEntry, isWhatsAppOnly = true)
                                }
                                ShareMode.TEXT -> {
                                    HistoryShareHelper.shareWhatsAppText(context, targetEntry, isWhatsAppOnly = false)
                                }
                                ShareMode.IMAGE_CARD -> {
                                    val result = HistoryShareHelper.generateAndShareImageCardAsync(context, targetEntry)
                                    if (result.isFailure) {
                                        Toast.makeText(context, "Failed to generate image card", Toast.LENGTH_SHORT).show()
                                    }
                                }
                                ShareMode.PDF -> {
                                    val result = HistoryShareHelper.generateAndSharePdfOnDemandAsync(context, targetEntry)
                                    if (result.isFailure) {
                                        Toast.makeText(context, "Failed to generate report PDF", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricBlueButton,
                        contentColor = Color.White
                    )
                ) {
                    Text("Proceed & Share", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showShareWarningDialog = false
                        pendingShareEntry = null
                        pendingShareType = null
                    }
                ) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            containerColor = DarkSurfaceElevated,
            modifier = Modifier.testTag("share_financial_warning_dialog")
        )
    }

    // Delete Single Entry Confirmation Dialog
    itemToDelete?.let { entry ->
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = { Text("Delete Simulation?", color = TextPrimary) },
            text = { Text("Remove \"${entry.title}\" from your calculation history?", color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            repository.deleteEntry(entry.id)
                            itemToDelete = null
                            Toast.makeText(context, "Item deleted", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            containerColor = DarkSurfaceElevated
        )
    }

    // Clear All History Dialog
    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            title = { Text("Clear All History?", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to delete all saved calculations and simulation history? This action cannot be reversed.", color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            repository.clearAllHistory()
                            showClearAllDialog = false
                            Toast.makeText(context, "History cleared", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Clear Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            containerColor = DarkSurfaceElevated
        )
    }
}

private enum class HistoryDateGroup(val label: String) {
    TODAY("Today"),
    YESTERDAY("Yesterday"),
    EARLIER("Earlier")
}

private fun resolveHistoryCalculator(calculatorId: String): CalculatorType {
    val exact = CalculatorType.entries.firstOrNull {
        it.id.equals(calculatorId, ignoreCase = true) ||
            it.title.replace(" ", "_").equals(calculatorId, ignoreCase = true) ||
            it.name.equals(calculatorId, ignoreCase = true)
    }
    return exact ?: CalculatorType.fromLegacyId(calculatorId)
}

enum class ShareMode {
    WHATSAPP,
    TEXT,
    IMAGE_CARD,
    PDF
}

@Composable
private fun HistoryFilterChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) colorScheme.primaryContainer else DarkSurfaceElevated,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) colorScheme.primary else GlassBorderSubtle),
        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                color = if (isSelected) colorScheme.onPrimaryContainer else TextSecondary,
                fontSize = 11.5.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun HistoryItemCard(
    entry: HistoryEntryEntity,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
    onShare: (ShareMode) -> Unit
) {
    var showShareMenu by remember { mutableStateOf(false) }

    val resolvedCalc = remember(entry.calculatorId) {
        resolveHistoryCalculator(entry.calculatorId)
    }

    val dateFormatted = remember(entry.createdAt) {
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(entry.createdAt))
    }

    // Parse primary metrics from resultSummaryJson
    val summaryPairs = remember(entry.resultSummaryJson) {
        parseJsonKeyValuePairs(entry.resultSummaryJson, maxPairs = 3)
    }

    val plainResultText = remember(entry.resultSummaryJson, summaryPairs) {
        if (summaryPairs.isEmpty() && entry.resultSummaryJson.isNotBlank() && entry.resultSummaryJson.trim() != "{}") {
            entry.resultSummaryJson.trim().lines().take(3).joinToString(" • ")
        } else {
            ""
        }
    }

    // Parse input summary from inputsJson
    val inputSummaryText = remember(entry.inputsJson, entry.resultSummaryJson, entry.mode) {
        val rawInputs = entry.inputsJson.trim()
        when {
            rawInputs.isBlank() || rawInputs == "{}" -> {
                entry.mode?.takeIf { it.isNotBlank() }?.let { "Mode: ${formatLabel(it)}" } ?: ""
            }
            rawInputs == entry.resultSummaryJson.trim() -> {
                entry.mode?.takeIf { it.isNotBlank() }?.let { "Mode: ${formatLabel(it)}" } ?: ""
            }
            else -> {
                val inputPairs = parseJsonKeyValuePairs(rawInputs, maxPairs = 3)
                if (inputPairs.isNotEmpty()) {
                    inputPairs.joinToString(" • ") { (k, v) -> "${formatLabel(k)}: $v" }
                } else {
                    rawInputs.replace('\n', ' ').trim().take(110)
                }
            }
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("history_item_${entry.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
        border = BorderStroke(
            1.dp,
            if (entry.isFavorite) AmberAccent.copy(alpha = 0.5f) else GlassBorderSubtle
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Row: Title, Calculator Name, Category, Timestamp & Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val colorScheme = MaterialTheme.colorScheme
                    val isDark = LocalIsDarkTheme.current
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    entry.calculatorId.contains("sip") -> EmeraldPrimary.copy(alpha = 0.18f)
                                    entry.calculatorId.contains("loan") || entry.calculatorId.contains("emi") -> colorScheme.primary.copy(alpha = 0.16f)
                                    entry.calculatorId.contains("fire") || entry.calculatorId.contains("retirement") -> AmberAccent.copy(alpha = 0.18f)
                                    else -> colorScheme.primary.copy(alpha = 0.14f)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = resolvedCalc.icon,
                            contentDescription = resolvedCalc.title,
                            tint = when {
                                entry.calculatorId.contains("sip") -> TextGreen
                                entry.calculatorId.contains("loan") || entry.calculatorId.contains("emi") -> colorScheme.primary
                                entry.calculatorId.contains("fire") || entry.calculatorId.contains("retirement") -> TextGold
                                else -> colorScheme.primary
                            },
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = entry.title,
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (entry.isSaved) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isDark) Color(0xFF133326) else Color(0xFFE7F7EF))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text("Saved", color = TextGreen, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Text(
                            text = "${resolvedCalc.title} • ${resolvedCalc.category.title}",
                            color = colorScheme.primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = dateFormatted,
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }
                }

                // Quick Action Buttons (48dp accessibility targets)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val colorScheme = MaterialTheme.colorScheme
                    val isDark = LocalIsDarkTheme.current
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.size(48.dp).testTag("fav_btn_${entry.id}")
                    ) {
                        Icon(
                            imageVector = if (entry.isFavorite) Icons.Filled.Star else Icons.Outlined.Star,
                            contentDescription = "Favorite",
                            tint = if (entry.isFavorite) TextGold else TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { showShareMenu = true },
                            modifier = Modifier.size(48.dp).testTag("share_btn_${entry.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = "Share",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = showShareMenu,
                            onDismissRequest = { showShareMenu = false },
                            modifier = Modifier.background(DarkSurfaceElevated)
                        ) {
                            val whatsappInk = if (isDark) Color(0xFF4ADE80) else EmeraldAccessibleLight
                            val pdfInk = TextLimeHighlight
                            val cardInk = colorScheme.primary
                            DropdownMenuItem(
                                text = { Text("Share on WhatsApp", color = whatsappInk) },
                                onClick = {
                                    showShareMenu = false
                                    onShare(ShareMode.WHATSAPP)
                                },
                                leadingIcon = {
                                    Icon(imageVector = Icons.Default.Share, contentDescription = null, tint = whatsappInk)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Export On-Demand PDF", color = pdfInk) },
                                onClick = {
                                    showShareMenu = false
                                    onShare(ShareMode.PDF)
                                },
                                leadingIcon = {
                                    Icon(imageVector = Icons.Default.PictureAsPdf, contentDescription = null, tint = pdfInk)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Generate Social Image Card", color = cardInk) },
                                onClick = {
                                    showShareMenu = false
                                    onShare(ShareMode.IMAGE_CARD)
                                },
                                leadingIcon = {
                                    Icon(imageVector = Icons.Default.Image, contentDescription = null, tint = cardInk)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Share as Text Summary", color = TextPrimary) },
                                onClick = {
                                    showShareMenu = false
                                    onShare(ShareMode.TEXT)
                                },
                                leadingIcon = {
                                    Icon(imageVector = Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = TextPrimary)
                                }
                            )
                        }
                    }

                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(48.dp).testTag("delete_btn_${entry.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete",
                            tint = TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Input Summary Row
            if (inputSummaryText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DarkBg,
                    border = BorderStroke(1.dp, DividerColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (inputSummaryText.startsWith("Mode:")) inputSummaryText else "Inputs: $inputSummaryText",
                        color = TextSecondary,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }

            // Summary Breakdown Chips / Key Result
            if (summaryPairs.isNotEmpty() || plainResultText.isNotBlank()) {
                HorizontalDivider(color = DividerColor, thickness = 1.dp)

                if (summaryPairs.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        summaryPairs.take(2).forEach { (label, value) ->
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = formatLabel(label),
                                    color = TextMuted,
                                    fontSize = 10.sp
                                )
                                Text(
                                    text = value,
                                    style = FinancialFigureStyle.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Bold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (entry.shareCount > 0) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "${entry.shareCount} shares",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = plainResultText,
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Reopen CTA
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tap to reopen in calculator →",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

private fun parseJsonKeyValuePairs(rawJson: String, maxPairs: Int): List<Pair<String, String>> {
    return try {
        val json = JSONObject(rawJson)
        val list = mutableListOf<Pair<String, String>>()
        val keys = json.keys()
        var count = 0
        while (keys.hasNext() && count < maxPairs) {
            val k = keys.next()
            val v = json.optString(k, "")
            if (v.isNotBlank()) {
                list.add(k to v)
                count++
            }
        }
        list
    } catch (_: Exception) {
        emptyList()
    }
}

private fun formatLabel(raw: String): String {
    return raw.replace(Regex("([a-z])([A-Z])"), "$1 $2")
        .replace("_", " ")
        .split(" ")
        .filter { it.isNotBlank() }
        .joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }
}
