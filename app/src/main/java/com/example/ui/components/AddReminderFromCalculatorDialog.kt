package com.example.ui.components

import android.Manifest
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAlert
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.local.entity.ReminderEntity
import com.example.data.local.entity.ReminderFrequency
import com.example.data.local.entity.ReminderStatus
import com.example.data.local.entity.ReminderType
import com.example.data.repository.ReminderRepository
import com.example.ui.theme.*
import com.example.utils.CurrencyFormatter
import com.example.utils.ReminderDateCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/**
 * Universal "Add as Reminder" dialog triggered from any calculator result screen
 * (Loan EMI, SIP, Fixed Deposit, Gold Loan, etc.).
 *
 * Automatically pre-fills:
 * - Title based on the active calculator
 * - Amount extracted from quantitative results
 * - Type (EMI, SIP, FD_MATURITY, etc.)
 * - Frequency (Monthly, Yearly, etc.)
 */
@Composable
fun AddReminderFromCalculatorDialog(
    calculatorTitle: String,
    defaultAmount: Double,
    defaultType: ReminderType,
    defaultFrequency: ReminderFrequency = ReminderFrequency.MONTHLY,
    onDismiss: () -> Unit,
    onReminderSaved: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val repository = remember { ReminderRepository(context) }

    var title by remember { mutableStateOf("$calculatorTitle Reminder") }
    var amountText by remember { mutableStateOf(defaultAmount.toLong().toString()) }
    var frequency by remember { mutableStateOf(defaultFrequency) }
    var dueDay by remember { mutableIntStateOf(5) }
    val today = remember { LocalDate.now(ReminderDateCalculator.ZONE_IST) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = DarkSurfaceElevated,
            border = CardDefaults.outlinedCardBorder().copy(
                brush = Brush.horizontalGradient(
                    listOf(EmeraldPrimary.copy(alpha = 0.6f), Color(0xFF00F2FE).copy(alpha = 0.4f))
                )
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
                .testTag("dialog_add_calculator_reminder")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = Icons.Default.AddAlert,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Add as Reminder",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }

                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary, modifier = Modifier.size(18.dp))
                    }
                }

                Text(
                    text = "Track this calculated obligation in your automated Payment Reminders schedule.",
                    color = TextSecondary,
                    fontSize = 12.sp
                )

                // Title Input
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Reminder Title") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = GlassBorderSubtle
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("input_calc_reminder_title")
                )

                // Amount Input
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { if (it.all { ch -> ch.isDigit() }) amountText = it },
                    label = { Text("Amount (₹)") },
                    prefix = { Text("₹ ", color = EmeraldPrimary, fontWeight = FontWeight.Bold) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = GlassBorderSubtle
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("input_calc_reminder_amount")
                )

                // Due Day Slider
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Payment Due Day: ${dueDay}th of month",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldPrimary
                        )
                        Text("1-31", fontSize = 11.sp, color = TextMuted)
                    }

                    Slider(
                        value = dueDay.toFloat(),
                        onValueChange = { dueDay = it.toInt() },
                        valueRange = 1f..31f,
                        steps = 29,
                        colors = SliderDefaults.colors(
                            thumbColor = EmeraldPrimary,
                            activeTrackColor = EmeraldPrimary,
                            inactiveTrackColor = ChipUnselectedBg
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("slider_calc_reminder_due_day")
                    )
                }

                // Alert Schedule Note
                Surface(
                    color = Color(0x1F10B981),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Automated alerts will fire 3 days, 1 day, and on the due date at 09:00 AM IST.",
                        color = if (LocalIsDarkTheme.current) EmeraldLight else EmeraldDark,
                        fontSize = 10.5.sp,
                        modifier = Modifier.padding(8.dp)
                    )
                }

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", color = TextSecondary)
                    }

                    Button(
                        onClick = {
                            val cleanAmount = amountText.ifBlank { "0" }
                            val initialDueDate = ReminderDateCalculator.calculateInitialDueDate(
                                dueDay = dueDay,
                                frequency = frequency,
                                notifyTime = "09:00",
                                referenceDate = today
                            )

                            val reminder = ReminderEntity(
                                id = UUID.randomUUID().toString(),
                                type = defaultType,
                                title = title.ifBlank { "$calculatorTitle Reminder" },
                                amount = cleanAmount,
                                frequency = frequency,
                                dueDay = dueDay,
                                nextDueDate = initialDueDate,
                                leadDays = listOf(3, 1, 0),
                                notifyTime = "09:00",
                                status = ReminderStatus.PENDING,
                                notes = "Saved from $calculatorTitle"
                            )

                            CoroutineScope(Dispatchers.IO).launch {
                                repository.saveReminder(reminder)
                            }
                            Toast.makeText(context, "✅ Reminder saved for ${dueDay}th of each month!", Toast.LENGTH_SHORT).show()
                            onReminderSaved?.invoke()
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        modifier = Modifier.weight(1.5f).testTag("btn_confirm_calc_reminder")
                    ) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = Color(0xFF0F172A), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Reminder", color = Color(0xFF0F172A), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
