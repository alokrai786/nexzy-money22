package com.example.ui.components

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.EmiPaymentStatus
import com.example.model.EmiReminderItem
import com.example.ui.theme.*
import com.example.utils.EmiReminderManager

/**
 * High-visibility visual notification and approaching EMI payment banner.
 * Displays real-time approaching loans with urgency badges, auto-debit warnings,
 * quick "Mark as Paid" action, and direct navigation to the full EMI Reminder system.
 */
@Composable
fun ApproachingEmiBanner(
    onOpenEmiReminder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var approachingReminders by remember {
        mutableStateOf(EmiReminderManager.getApproachingReminders(context, withinDays = 7))
    }

    // If no approaching loans, don't show the intrusive alert banner
    if (approachingReminders.isEmpty()) {
        return
    }

    val primaryReminder = approachingReminders.first()
    val remainingCount = approachingReminders.size - 1
    val status = primaryReminder.getPaymentStatus()
    val daysUntil = primaryReminder.getDaysUntilDue()

    // Determine urgency color scheme
    val (statusColor, statusBg, statusTitle, statusBadge) = when (status) {
        EmiPaymentStatus.DUE_TODAY -> Quadruple(
            Color(0xFFEF4444), // Red
            Color(0x33EF4444),
            "Payment Due Today!",
            "🚨 Due Today"
        )
        EmiPaymentStatus.OVERDUE -> Quadruple(
            Color(0xFFDC2626), // Dark Red
            Color(0x33DC2626),
            "Action Required: Overdue EMI",
            "⚠️ Overdue"
        )
        EmiPaymentStatus.DUE_TOMORROW -> Quadruple(
            Color(0xFFF59E0B), // Amber
            Color(0x33F59E0B),
            "Payment Due Tomorrow!",
            "⏰ Due Tomorrow"
        )
        else -> Quadruple(
            Color(0xFF38BDF8), // Sky Blue
            Color(0x3338BDF8),
            "EMI Payment Approaching",
            if (daysUntil == 1) "In 1 Day" else "In $daysUntil Days"
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("approaching_emi_banner"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = Brush.horizontalGradient(
                listOf(statusColor, statusColor.copy(alpha = 0.4f))
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: Visual Alert Badge + Multi-loan Counter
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
                            .background(statusBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (status == EmiPaymentStatus.DUE_TODAY || status == EmiPaymentStatus.OVERDUE)
                                Icons.Default.Warning else Icons.Default.NotificationsActive,
                            contentDescription = "Alert",
                            tint = statusColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Column {
                        Text(
                            text = statusTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusColor
                        )
                        Text(
                            text = "Due on ${primaryReminder.dueDayOfMonth}th • ${primaryReminder.lenderBank}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                // Status Badge Chip
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = statusBg,
                    border = CardDefaults.outlinedCardBorder().copy(brush = Brush.horizontalGradient(listOf(statusColor, statusColor.copy(alpha = 0.6f))))
                ) {
                    Text(
                        text = statusBadge,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Loan Information & Outflow Metric
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0F172A))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(primaryReminder.category.primaryColor.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = primaryReminder.category.icon,
                            contentDescription = primaryReminder.category.title,
                            tint = primaryReminder.category.primaryColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column {
                        Text(
                            text = primaryReminder.loanName,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (primaryReminder.isAutoDebit) "NACH Auto-Debit" else "Manual Payment",
                                fontSize = 11.sp,
                                color = if (primaryReminder.isAutoDebit) Color(0xFF34D399) else Color(0xFFFBBF24),
                                fontWeight = FontWeight.SemiBold
                            )
                            if (primaryReminder.accountNumberLast4.isNotBlank()) {
                                Text(
                                    text = "• A/c •••• ${primaryReminder.accountNumberLast4}",
                                    fontSize = 11.sp,
                                    color = TextMuted
                                )
                            }
                        }
                    }
                }

                // Amount
                Text(
                    text = primaryReminder.formatEmi(),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = EmeraldPrimary
                )
            }

            // Advice / Safety note
            Text(
                text = if (primaryReminder.isAutoDebit) {
                    "💡 Keep sufficient balance in your linked account to prevent ECS bounce penalties (typically ₹500 + GST) and maintain a high credit score."
                } else {
                    "💡 Pay before due date via net banking or UPI to prevent late payment interest charges."
                },
                fontSize = 11.sp,
                color = Color(0xFF94A3B8),
                lineHeight = 15.sp
            )

            // Multiple loans counter notice
            if (remainingCount > 0) {
                Text(
                    text = "+ $remainingCount more EMI payment(s) approaching in the next 7 days",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF38BDF8)
                )
            }

            // Action Buttons Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Mark As Paid
                OutlinedButton(
                    onClick = {
                        EmiReminderManager.markAsPaidCurrentMonth(context, primaryReminder.id)
                        approachingReminders = EmiReminderManager.getApproachingReminders(context, withinDays = 7)
                        Toast.makeText(context, "✅ Marked \"${primaryReminder.loanName}\" as Paid for this month!", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_banner_mark_paid"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF10B981)),
                    border = CardDefaults.outlinedCardBorder().copy(brush = Brush.horizontalGradient(listOf(Color(0xFF10B981), Color(0xFF059669)))),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Mark Paid",
                        tint = Color(0xFF10B981),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "Mark Paid", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                // View All Reminders
                Button(
                    onClick = onOpenEmiReminder,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_banner_view_reminders"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "View Schedule",
                        color = Color(0xFF0F172A),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.ArrowForward,
                        contentDescription = "View",
                        tint = Color(0xFF0F172A),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
