package com.example.ui.components

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.EmiLoanCategory
import com.example.model.EmiReminderItem
import com.example.ui.theme.*
import com.example.utils.CurrencyFormatter
import com.example.utils.EmiReminderManager

/**
 * Reusable section embedded inside loan calculators (Home Loan, Personal Loan, Car Loan)
 * allowing users to immediately save calculated loan details into the EMI Reminder system.
 */
@Composable
fun SaveLoanReminderSection(
    defaultLoanTitle: String,
    monthlyEmi: Double,
    category: EmiLoanCategory,
    tenureMonths: Int,
    defaultBank: String = "Bank",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isExpanded by remember { mutableStateOf(false) }
    var loanTitle by remember { mutableStateOf(defaultLoanTitle) }
    var lenderBank by remember { mutableStateOf(defaultBank) }
    var dueDay by remember { mutableIntStateOf(5) }
    var isAutoDebit by remember { mutableStateOf(true) }
    var reminderAdvanceDays by remember { mutableIntStateOf(2) }
    var accountLast4 by remember { mutableStateOf("") }
    var isSaved by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("save_loan_reminder_card"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = Brush.horizontalGradient(
                listOf(Color(0xFF38BDF8).copy(alpha = 0.5f), Color(0xFF818CF8).copy(alpha = 0.5f))
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.EventNote,
                        contentDescription = "Reminder",
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Track EMI in Payment Reminders",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = TextPrimary
                        )
                        Text(
                            text = "Get automated alerts before due date so you never miss a payment",
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                }

                if (!isSaved) {
                    TextButton(
                        onClick = { isExpanded = !isExpanded },
                        modifier = Modifier.testTag("btn_toggle_setup_alert")
                    ) {
                        Text(
                            text = if (isExpanded) "Hide" else "Setup Alert",
                            fontSize = 12.sp,
                            color = Color(0xFF38BDF8),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (isSaved) {
                Surface(
                    color = Color(0x2210B981),
                    shape = RoundedCornerShape(8.dp),
                    border = CardDefaults.outlinedCardBorder().copy(brush = Brush.horizontalGradient(listOf(Color(0xFF10B981), Color(0xFF059669))))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = "Saved", tint = Color(0xFF34D399), modifier = Modifier.size(16.dp))
                        Text(
                            text = "Reminder scheduled for ${dueDay}th of each month ($reminderAdvanceDays days advance alert)",
                            fontSize = 12.sp,
                            color = Color(0xFF34D399),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            AnimatedVisibility(visible = isExpanded && !isSaved) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = loanTitle,
                        onValueChange = { loanTitle = it },
                        label = { Text("Loan Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_calc_loan_title")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = lenderBank,
                            onValueChange = { lenderBank = it },
                            label = { Text("Lender Bank") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("input_calc_lender_bank")
                        )
                        OutlinedTextField(
                            value = accountLast4,
                            onValueChange = { accountLast4 = it.take(4) },
                            label = { Text("A/c Last 4") },
                            placeholder = { Text("e.g. 1234") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("input_calc_account_last4")
                        )
                    }

                    // Due Day Slider
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Payment Due Day: ${dueDay}th of month", fontSize = 12.sp, color = Color(0xFF38BDF8), fontWeight = FontWeight.SemiBold)
                            Text("1 to 31", fontSize = 11.sp, color = TextMuted)
                        }
                        Slider(
                            value = dueDay.toFloat(),
                            onValueChange = { dueDay = it.toInt() },
                            valueRange = 1f..31f,
                            steps = 29,
                            modifier = Modifier.fillMaxWidth().testTag("slider_calc_due_day")
                        )
                    }

                    // Auto debit switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("NACH Auto-Debit Active", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                            Text("Reminds to maintain minimum balance", fontSize = 10.sp, color = TextMuted)
                        }
                        Switch(
                            checked = isAutoDebit,
                            onCheckedChange = { isAutoDebit = it },
                            modifier = Modifier.testTag("switch_calc_auto_debit")
                        )
                    }

                    // Save Button
                    Button(
                        onClick = {
                            val newItem = EmiReminderItem(
                                id = "loan_${System.currentTimeMillis()}",
                                loanName = loanTitle.ifBlank { defaultLoanTitle },
                                lenderBank = lenderBank.ifBlank { "Bank" },
                                monthlyEmi = monthlyEmi,
                                dueDayOfMonth = dueDay,
                                category = category,
                                totalTenureMonths = tenureMonths,
                                paidTenureMonths = 0,
                                isAutoDebit = isAutoDebit,
                                reminderAdvanceDays = reminderAdvanceDays,
                                accountNumberLast4 = accountLast4,
                                notes = "Saved from loan calculator"
                            )
                            EmiReminderManager.saveReminder(context, newItem)
                            isSaved = true
                            isExpanded = false
                            Toast.makeText(context, "💳 EMI Reminder saved! Automated alert scheduled for ${dueDay}th.", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8)),
                        modifier = Modifier.fillMaxWidth().testTag("btn_save_calc_reminder")
                    ) {
                        Icon(Icons.Default.AddAlarm, contentDescription = "Save", tint = Color(0xFF0F172A), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Save EMI Reminder (${CurrencyFormatter.formatInr(monthlyEmi)}/mo)",
                            color = Color(0xFF0F172A),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}
