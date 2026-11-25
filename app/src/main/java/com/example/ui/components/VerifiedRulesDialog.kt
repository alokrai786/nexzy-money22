package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.AppDatabase
import com.example.data.local.entity.FinancialRuleEntity
import com.example.data.repository.FinancialRuleRepository
import com.example.ui.theme.*
import com.example.worker.FinancialDataSyncScheduler
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun VerifiedRulesDialog(
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val coroutineScope = rememberCoroutineScope()
    val database = remember { AppDatabase.getInstance(context) }
    val ruleRepo = remember { FinancialRuleRepository(database.financialRuleDao()) }

    val activeRules by ruleRepo.allActiveRules.collectAsState(initial = emptyList())
    val lastVerifiedEpoch by ruleRepo.lastVerifiedTimestamp.collectAsState(initial = null)

    var isCheckingUpdates by remember { mutableStateOf(false) }
    var selectedCategoryFilter by remember { mutableStateOf<String?>("ALL") }

    val formattedDate = remember(lastVerifiedEpoch) {
        lastVerifiedEpoch?.let {
            SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(it))
        } ?: SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
    }

    val categories = listOf("ALL" to "All Rules", "TAX" to "Tax Slabs", "INTEREST" to "Interest Rates", "REGULATION" to "Regulations")

    val filteredRules = remember(activeRules, selectedCategoryFilter) {
        if (selectedCategoryFilter == null || selectedCategoryFilter == "ALL") {
            activeRules
        } else {
            activeRules.filter { it.category.contains(selectedCategoryFilter!!, ignoreCase = true) }
        }
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.85f)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, GlassBorderEmerald, RoundedCornerShape(24.dp))
                .testTag("verified_rules_dialog"),
            color = DarkSurfaceElevated,
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(0x2E10B981)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = "Verified Data",
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Verified Indian Rules",
                                color = TextPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Authoritative CBDT, RBI & Gazette Data",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismissRequest,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_rules_dialog_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = TextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Verification Badge Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0x1F10B981),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldLight)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "OFFICIALLY ENACTED & ACTIVE",
                                    color = if (isDark) EmeraldLight else EmeraldDark,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Last Verified: $formattedDate",
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Automated daily refresh via background sync (inexact execution per Android Doze/battery policy)",
                                color = TextMuted,
                                fontSize = 10.sp
                            )
                        }

                        // Refresh button
                        Button(
                            onClick = {
                                isCheckingUpdates = true
                                coroutineScope.launch {
                                    when (val result = FinancialDataSyncScheduler.performDirectSync(context)) {
                                        is com.example.worker.SyncResult.Success -> {
                                            Toast.makeText(context, "Sync complete: ${result.syncedCount} verified rules updated (${result.bytesDownloaded} bytes transferred)", Toast.LENGTH_SHORT).show()
                                        }
                                        is com.example.worker.SyncResult.AlreadyUpToDate -> {
                                            Toast.makeText(context, "Verified rules up to date with official gazette (~${result.bytesDownloaded} bytes manifest check)", Toast.LENGTH_SHORT).show()
                                        }
                                        is com.example.worker.SyncResult.Failure -> {
                                            Toast.makeText(context, "Sync failed: ${result.reason}", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                    isCheckingUpdates = false
                                }
                            },
                            enabled = !isCheckingUpdates,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricBlueButton,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("check_updates_button")
                        ) {
                            if (isCheckingUpdates) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Sync",
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Check", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Category Filter Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { (key, label) ->
                        val isSelected = selectedCategoryFilter == key
                        Surface(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else ChipUnselectedBorder,
                                    shape = RoundedCornerShape(10.dp)
                                ),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else ChipUnselectedBg,
                            shape = RoundedCornerShape(10.dp),
                            onClick = { selectedCategoryFilter = key }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Rule Items List
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredRules, key = { it.id }) { rule ->
                        RuleCard(rule = rule)
                    }
                }
            }
        }
    }
}

@Composable
private fun RuleCard(rule: FinancialRuleEntity) {
    val isDark = LocalIsDarkTheme.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = ChipUnselectedBg,
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, ChipUnselectedBorder)
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = rule.title,
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = EmeraldPrimary.copy(alpha = if (isDark) 0.2f else 0.14f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "v${rule.version}",
                        color = if (isDark) EmeraldLight else EmeraldDark,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Subtitle / Authority
            Text(
                text = "${rule.sourceAuthority} • Effective: ${rule.effectiveDate}",
                color = TextSecondary,
                fontSize = 11.sp
            )

            if (!rule.financialYear.isNullOrBlank()) {
                Text(
                    text = "Applies to: FY ${rule.financialYear} (AY ${rule.assessmentYear ?: "N/A"})",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Rule Details
            Text(
                text = rule.changeNotes ?: "Enacted provisions and tax slabs active for financial planning.",
                color = TextMuted,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val verifiedStr = remember(rule.lastVerifiedEpochMs) {
                    if (rule.lastVerifiedEpochMs > 0) {
                        java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.ENGLISH).format(java.util.Date(rule.lastVerifiedEpochMs))
                    } else "Unverified"
                }
                Text(
                    text = "Source Checked: $verifiedStr",
                    color = TextGreen,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
                if (rule.isStale || rule.verificationStatus == "STALE") {
                    Surface(
                        color = Color(0x33F59E0B),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "STALE / UNCONFIRMED",
                            color = Color(0xFFF59E0B),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                } else {
                    Text(
                        text = "Status: ${rule.verificationStatus}",
                        color = TextMuted,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}
