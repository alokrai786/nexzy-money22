package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.CurrencyFormatter
import com.example.utils.FinancialCalculators
import com.example.utils.PdfReportData
import com.example.utils.PdfReportItem
import com.example.data.local.AppDatabase
import com.example.data.local.entity.CurrencyConversionEntity
import com.example.data.repository.CurrencyConversionRepository
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun CurrencyConverterView(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val currencyRepository = remember(context) {
        val db = AppDatabase.getInstance(context)
        CurrencyConversionRepository(db.currencyConversionDao(), db.cachedExchangeRateDao())
    }
    val cachedRates by currencyRepository.allCachedRates.collectAsStateWithLifecycle(initialValue = emptyList())
    var selectedTab by remember { mutableStateOf(0) } // 0: Quick Converter, 1: Trip Budget, 2: Global Investment, 3: Rate Table

    // Quick Converter State
    var selectedCurrency by remember { mutableStateOf(GlobalCurrency.USD) }
    var isForeignToInr by remember { mutableStateOf(true) } // true: Foreign -> INR, false: INR -> Foreign
    var inputAmountText by remember { mutableStateOf("1000") }
    var customExchangeRates by remember { mutableStateOf<Map<String, Double>>(emptyMap()) }
    var showCustomRateDialog by remember { mutableStateOf(false) }

    LaunchedEffect(cachedRates) {
        val persistedCustomRates = cachedRates
            .filter { it.isCustomRate && it.inrRate > 0.0 }
            .associate { it.currencyCode to it.inrRate }
        customExchangeRates = persistedCustomRates
    }

    val currentRate = customExchangeRates[selectedCurrency.code] ?: selectedCurrency.defaultInrRate

    // Trip Planner State
    var selectedTripPreset by remember { mutableStateOf(TripDestinationPresets.presets[0]) } // Thailand default
    var tripDays by remember { mutableStateOf(selectedTripPreset.defaultDays) }
    var travelersCount by remember { mutableStateOf(2) }
    var flightInrPerPersonText by remember { mutableStateOf(selectedTripPreset.typicalFlightInr.toInt().toString()) }
    var stayDailyForeignText by remember { mutableStateOf(selectedTripPreset.stayDailyForeign.toInt().toString()) }
    var foodDailyForeignText by remember { mutableStateOf(selectedTripPreset.foodDailyForeign.toInt().toString()) }
    var activitiesDailyForeignText by remember { mutableStateOf(selectedTripPreset.activitiesDailyForeign.toInt().toString()) }
    var transportDailyForeignText by remember { mutableStateOf(selectedTripPreset.transportDailyForeign.toInt().toString()) }
    var shoppingForeignText by remember { mutableStateOf(selectedTripPreset.shoppingForeign.toInt().toString()) }

    // Global Investment State
    var investmentCurrency by remember { mutableStateOf(GlobalCurrency.USD) }
    var monthlyForeignInvestmentText by remember { mutableStateOf("300") } // $300/mo
    var investmentTenureYears by remember { mutableStateOf(10) }
    var expectedReturnForeignPercent by remember { mutableStateOf(10.5) } // S&P 500 CAGR
    var expectedInrDepreciationPercent by remember { mutableStateOf(3.5) } // 3.5% p.a.
    var includeInrDepreciationBonus by remember { mutableStateOf(true) }

    // Affiliate Sheet
    var showAffiliateSheet by remember { mutableStateOf(false) }
    val affiliateOffer = remember {
        AffiliateRepository.getActiveOfferForCalculator(com.example.model.CalculatorType.CURRENCY_CONVERTER)
    }

    // Dialog for PDF Export
    var showPdfReportDialog by remember { mutableStateOf(false) }

    val decimalFormat = remember { DecimalFormat("#,##0.00") }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Mode Selector Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0x33000000))
                .padding(4.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val tabs = listOf(
                "⚡ Quick FX",
                "✈️ Trip Planner",
                "📈 Global Investing",
                "📊 Reference Rates"
            )
            tabs.forEachIndexed { index, title ->
                val isSelected = selectedTab == index
                Surface(
                    onClick = { selectedTab = index },
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) EmeraldPrimary else Color.Transparent,
                    modifier = Modifier.testTag("tab_currency_$index")
                ) {
                    Text(
                        text = title,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        color = if (isSelected) Color(0xFF032219) else TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> {
                // TAB 0: QUICK CONVERTER
                val inputAmount = inputAmountText.toDoubleOrNull() ?: 0.0
                val convertedAmount = if (isForeignToInr) {
                    inputAmount * currentRate
                } else {
                    if (currentRate > 0) inputAmount / currentRate else 0.0
                }

                val standardBankCharges = if (isForeignToInr) {
                    convertedAmount * 0.035 * 1.18 // 3.5% markup + 18% GST
                } else {
                    inputAmount * 0.035 * 1.18
                }

                // Currency selector chips
                Text(
                    text = "Select Global Currency:",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlobalCurrency.entries.forEach { curr ->
                        val isSelected = curr == selectedCurrency
                        val rate = customExchangeRates[curr.code] ?: curr.defaultInrRate
                        Surface(
                            onClick = { selectedCurrency = curr },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) EmeraldPrimary else Color(0x1AFFFFFF),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isSelected) LimeAccent else Color(0x22FFFFFF)
                            ),
                            modifier = Modifier.testTag("currency_chip_${curr.code}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = curr.flagEmoji, fontSize = 16.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text(
                                        text = curr.code,
                                        color = if (isSelected) Color(0xFF032219) else TextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "₹${decimalFormat.format(rate)}",
                                        color = if (isSelected) Color(0xFF032219).copy(alpha = 0.8f) else SageGreen,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // Direction Switcher & Amount Card
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    border = androidx.compose.foundation.BorderStroke(1.dp, LimeAccent.copy(alpha = 0.4f))
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isForeignToInr) "${selectedCurrency.flagEmoji} ${selectedCurrency.code} ➔ 🇮🇳 INR" else "🇮🇳 INR ➔ ${selectedCurrency.flagEmoji} ${selectedCurrency.code}",
                                color = TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )

                            IconButton(
                                onClick = { isForeignToInr = !isForeignToInr },
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(0x3310B981))
                                    .testTag("swap_currency_direction_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SwapVert,
                                    contentDescription = "Swap conversion direction",
                                    tint = LimeAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Input Field
                        OutlinedTextField(
                            value = inputAmountText,
                            onValueChange = { inputAmountText = sanitizeCurrencyDecimalInput(it) },
                            label = {
                                Text(
                                    if (isForeignToInr) "Amount in ${selectedCurrency.code} (${selectedCurrency.symbol})" else "Amount in Indian Rupees (₹)"
                                )
                            },
                            leadingIcon = {
                                Text(
                                    text = if (isForeignToInr) selectedCurrency.symbol else "₹",
                                    color = EmeraldPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                            },
                            trailingIcon = {
                                if (inputAmountText.isNotEmpty()) {
                                    IconButton(onClick = { inputAmountText = "" }) {
                                        Icon(Icons.Default.Clear, contentDescription = "Clear", tint = TextMuted)
                                    }
                                }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("currency_input_field"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EmeraldPrimary,
                                unfocusedBorderColor = Color(0x33FFFFFF),
                                focusedLabelColor = EmeraldPrimary,
                                cursorColor = EmeraldPrimary
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )

                        // Quick Amount Chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val presets = if (isForeignToInr) {
                                listOf(100, 250, 500, 1000, 2500, 5000, 10000)
                            } else {
                                listOf(10000, 25000, 50000, 100000, 250000, 500000)
                            }

                            presets.forEach { preset ->
                                Surface(
                                    onClick = { inputAmountText = preset.toString() },
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0x1AFFFFFF),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x22FFFFFF))
                                ) {
                                    Text(
                                        text = if (isForeignToInr) "${selectedCurrency.symbol}$preset" else CurrencyFormatter.formatCompactInr(preset.toDouble()),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = Color(0x1FFFFFFF))

                        // CONVERSION RESULT HERO BOX
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0x2210B981))
                                .border(1.dp, GlassBorderEmerald, RoundedCornerShape(14.dp))
                                .padding(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "CONVERTED ESTIMATE",
                                    color = TextMuted,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )

                                Text(
                                    text = if (isForeignToInr) {
                                        CurrencyFormatter.formatInr(convertedAmount)
                                    } else {
                                        "${selectedCurrency.symbol} ${decimalFormat.format(convertedAmount)} ${selectedCurrency.code}"
                                    },
                                    color = LimeAccent,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Black
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "1 ${selectedCurrency.code} = ₹${decimalFormat.format(currentRate)} INR",
                                        color = SageGreen,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )

                                    TextButton(
                                        onClick = { showCustomRateDialog = true },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (customExchangeRates.containsKey(selectedCurrency.code)) "✏️ Custom Rate" else "⚙️ Adjust Rate",
                                            color = EmeraldLight,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }

                        // Forex Markup Card Alert (Affiliate hook — rendered only when partner destination is verified)
                        if (affiliateOffer != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0x1F38BDF8))
                                    .border(1.dp, Color(0x3338BDF8), RoundedCornerShape(10.dp))
                                    .clickable { showAffiliateSheet = true }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.CreditCard,
                                            contentDescription = null,
                                            tint = Color(0xFF38BDF8),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Forex Card Fee Comparison",
                                            color = Color(0xFF38BDF8),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Standard bank card markup (3.5% + GST): ₹${decimalFormat.format(standardBankCharges)}.",
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = Color(0xFF38BDF8),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Popular Uses info card
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = Color(0x0FFFFFFF)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "About ${selectedCurrency.currencyName} (${selectedCurrency.code})",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "Country: ${selectedCurrency.country}",
                            color = TextSecondary,
                            fontSize = 11.5.sp
                        )
                        Text(
                            text = "Popular Uses for Indians: ${selectedCurrency.popularUses}",
                            color = SageGreen,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }

            1 -> {
                // TAB 1: INTERNATIONAL TRIP BUDGET PLANNER
                Text(
                    text = "Pick Popular Destination Preset:",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TripDestinationPresets.presets.forEach { preset ->
                        val isSelected = preset.id == selectedTripPreset.id
                        Surface(
                            onClick = {
                                selectedTripPreset = preset
                                tripDays = preset.defaultDays
                                flightInrPerPersonText = preset.typicalFlightInr.toInt().toString()
                                stayDailyForeignText = preset.stayDailyForeign.toInt().toString()
                                foodDailyForeignText = preset.foodDailyForeign.toInt().toString()
                                activitiesDailyForeignText = preset.activitiesDailyForeign.toInt().toString()
                                transportDailyForeignText = preset.transportDailyForeign.toInt().toString()
                                shoppingForeignText = preset.shoppingForeign.toInt().toString()
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) EmeraldPrimary else Color(0x1AFFFFFF),
                            border = androidx.compose.foundation.BorderStroke(1.dp, if (isSelected) LimeAccent else Color(0x22FFFFFF)),
                            modifier = Modifier.testTag("preset_btn_${preset.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = preset.flag, fontSize = 16.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = preset.name.substringBefore(" ("),
                                    color = if (isSelected) Color(0xFF032219) else TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                val curr = selectedTripPreset.currency
                val rate = customExchangeRates[curr.code] ?: curr.defaultInrRate

                val flightPerPerson = flightInrPerPersonText.toDoubleOrNull() ?: 0.0
                val stayDaily = stayDailyForeignText.toDoubleOrNull() ?: 0.0
                val foodDaily = foodDailyForeignText.toDoubleOrNull() ?: 0.0
                val activitiesDaily = activitiesDailyForeignText.toDoubleOrNull() ?: 0.0
                val transportDaily = transportDailyForeignText.toDoubleOrNull() ?: 0.0
                val shoppingTotal = shoppingForeignText.toDoubleOrNull() ?: 0.0

                val tripResult = remember(
                    selectedTripPreset,
                    rate,
                    tripDays,
                    travelersCount,
                    flightPerPerson,
                    stayDaily,
                    foodDaily,
                    activitiesDaily,
                    transportDaily,
                    shoppingTotal
                ) {
                    FinancialCalculators.calculateTripBudget(
                        destinationName = selectedTripPreset.name,
                        currency = curr,
                        exchangeRate = rate,
                        tripDays = tripDays,
                        numberOfTravelers = travelersCount,
                        flightCostInrPerPerson = flightPerPerson,
                        stayDailyForeign = stayDaily,
                        foodDailyForeignPerPerson = foodDaily,
                        activitiesDailyForeignPerPerson = activitiesDaily,
                        transportDailyForeign = transportDaily,
                        shoppingForeignTotal = shoppingTotal
                    )
                }

                // Trip Settings Cards
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderEmerald)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "${selectedTripPreset.flag} ${selectedTripPreset.name} Travel Plan",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )

                        // Days and Travelers Sliders
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Trip Duration:", color = TextSecondary, fontSize = 12.sp)
                            Text("$tripDays Days", color = LimeAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = tripDays.toFloat(),
                            onValueChange = { tripDays = it.roundToInt() },
                            valueRange = 2f..30f,
                            steps = 27,
                            colors = SliderDefaults.colors(thumbColor = LimeAccent, activeTrackColor = EmeraldPrimary),
                            modifier = Modifier.height(24.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Number of Travelers:", color = TextSecondary, fontSize = 12.sp)
                            Text("$travelersCount Persons", color = EmeraldLight, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = travelersCount.toFloat(),
                            onValueChange = { travelersCount = it.roundToInt() },
                            valueRange = 1f..8f,
                            steps = 6,
                            colors = SliderDefaults.colors(thumbColor = EmeraldLight, activeTrackColor = EmeraldPrimary),
                            modifier = Modifier.height(24.dp)
                        )

                        HorizontalDivider(color = Color(0x1AFFFFFF))

                        // Expense Inputs Grid
                        Text("Estimated Cost Breakdown:", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)

                        OutlinedTextField(
                            value = flightInrPerPersonText,
                            onValueChange = { flightInrPerPersonText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Flight Tickets (INR per person)") },
                            leadingIcon = { Text("₹", color = EmeraldPrimary, fontWeight = FontWeight.Bold) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = EmeraldPrimary, unfocusedBorderColor = Color(0x33FFFFFF))
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = stayDailyForeignText,
                                onValueChange = { stayDailyForeignText = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Hotel/Stay (${curr.code}/day)") },
                                leadingIcon = { Text(curr.symbol, color = EmeraldPrimary, fontWeight = FontWeight.Bold) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = EmeraldPrimary, unfocusedBorderColor = Color(0x33FFFFFF))
                            )

                            OutlinedTextField(
                                value = foodDailyForeignText,
                                onValueChange = { foodDailyForeignText = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Food/Dining (${curr.code}/day/p)") },
                                leadingIcon = { Text(curr.symbol, color = EmeraldPrimary, fontWeight = FontWeight.Bold) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = EmeraldPrimary, unfocusedBorderColor = Color(0x33FFFFFF))
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = activitiesDailyForeignText,
                                onValueChange = { activitiesDailyForeignText = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Activities (${curr.code}/day/p)") },
                                leadingIcon = { Text(curr.symbol, color = EmeraldPrimary, fontWeight = FontWeight.Bold) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = EmeraldPrimary, unfocusedBorderColor = Color(0x33FFFFFF))
                            )

                            OutlinedTextField(
                                value = shoppingForeignText,
                                onValueChange = { shoppingForeignText = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Shopping (${curr.code} total)") },
                                leadingIcon = { Text(curr.symbol, color = EmeraldPrimary, fontWeight = FontWeight.Bold) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = EmeraldPrimary, unfocusedBorderColor = Color(0x33FFFFFF))
                            )
                        }
                    }
                }

                // TRIP SUMMARY RESULTS
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    border = androidx.compose.foundation.BorderStroke(1.dp, LimeAccent.copy(alpha = 0.5f))
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("ESTIMATED TOTAL TRIP COST", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = CurrencyFormatter.formatInr(tripResult.grandTotalTripCostInr),
                                    color = LimeAccent,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0x3310B981))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "${curr.symbol} ${decimalFormat.format(tripResult.totalForeignSpend)} ${curr.code}",
                                    color = SageGreen,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Donut Chart slices
                        val slices = listOf(
                            ChartSlice("Flights (INR)", tripResult.flightsCostInr, Color(0xFF10B981)),
                            ChartSlice("Hotels / Stay", tripResult.stayForeign * rate, Color(0xFFA3E635)),
                            ChartSlice("Food & Dining", tripResult.foodForeign * rate, Color(0xFF38BDF8)),
                            ChartSlice("Sightseeing & Cabs", (tripResult.activitiesForeign + tripResult.transportForeign) * rate, Color(0xFFFBBF24)),
                            ChartSlice("Shopping & Forex", (tripResult.shoppingForeign * rate) + tripResult.totalBankChargesInr, Color(0xFFF43F5E))
                        )

                        DonutChart(
                            slices = slices,
                            modifier = Modifier.fillMaxWidth(),
                            centerTitle = CurrencyFormatter.formatCompactInr(tripResult.grandTotalTripCostInr),
                            centerSubtitle = "Total Trip Budget"
                        )

                        HorizontalDivider(color = Color(0x1FFFFFFF))

                        // Metrics breakdown
                        ResultMetricRow("Return Flights ($travelersCount pax)", CurrencyFormatter.formatInr(tripResult.flightsCostInr))
                        ResultMetricRow("Destination Living Spends", "${curr.symbol} ${decimalFormat.format(tripResult.totalForeignSpend)} (₹${decimalFormat.format(tripResult.baseSpendInr)})")
                        ResultMetricRow("Exchange Rate Benchmark", "1 ${curr.code} = ₹${decimalFormat.format(rate)} INR")
                        ResultMetricRow("Standard Bank Forex Markup (3.5% + GST)", "₹${decimalFormat.format(tripResult.totalBankChargesInr)}", valueColor = Color(0xFFF87171))
                        ResultMetricRow("Zero Forex Card Savings", "Save ₹${decimalFormat.format(tripResult.zeroForexCardSavingsInr)}!", valueColor = LimeAccent, isBold = true)

                        // Download PDF button
                        DownloadReportButton(
                            calculatorTitle = "Trip Budget: ${tripResult.destinationName}",
                            category = "Travel Forex & Currency Planning",
                            modifier = Modifier.fillMaxWidth()
                        ) { email, mobile ->
                            PdfReportData(
                                calculatorTitle = "International Trip Budget: ${tripResult.destinationName}",
                                category = "Travel Forex & Currency Planning",
                                userEmail = email,
                                userMobile = mobile,
                                summaryMetrics = listOf(
                                    PdfReportItem("Destination", tripResult.destinationName),
                                    PdfReportItem("Duration & Travelers", "${tripResult.tripDays} Days • ${tripResult.numberOfTravelers} Persons"),
                                    PdfReportItem("Exchange Rate Applied", "1 ${curr.code} = ₹${decimalFormat.format(rate)}"),
                                    PdfReportItem("Foreign Currency Required", "${curr.symbol} ${decimalFormat.format(tripResult.totalForeignSpend)} ${curr.code}", isHighlight = true),
                                    PdfReportItem("Flight Tickets Cost", CurrencyFormatter.formatInr(tripResult.flightsCostInr)),
                                    PdfReportItem("Destination Spends in INR", CurrencyFormatter.formatInr(tripResult.baseSpendInr)),
                                    PdfReportItem("Bank Forex Markup (3.5% + GST)", "₹${decimalFormat.format(tripResult.totalBankChargesInr)}"),
                                    PdfReportItem("Potential Zero-Forex Card Savings", "₹${decimalFormat.format(tripResult.zeroForexCardSavingsInr)}", isHighlight = true),
                                    PdfReportItem("Total Estimated Trip Cost", CurrencyFormatter.formatInr(tripResult.grandTotalTripCostInr), isHighlight = true)
                                ),
                                additionalNotes = listOf(
                                    "Note: LRS (Liberalised Remittance Scheme) threshold applies for overseas payments exceeding ₹7 Lakhs per FY.",
                                    "Using a Zero Forex Markup card saves ~4.13% on overseas merchant transactions compared to traditional bank cards."
                                )
                            )
                        }
                    }
                }
            }

            2 -> {
                // TAB 2: GLOBAL INVESTMENTS (US STOCKS / GLOBAL ASSETS)
                val rate = customExchangeRates[investmentCurrency.code] ?: investmentCurrency.defaultInrRate
                val monthlyForeign = monthlyForeignInvestmentText.toDoubleOrNull() ?: 0.0

                val investmentResult = remember(
                    investmentCurrency,
                    rate,
                    monthlyForeign,
                    investmentTenureYears,
                    expectedReturnForeignPercent,
                    expectedInrDepreciationPercent
                ) {
                    FinancialCalculators.calculateGlobalInvestment(
                        currency = investmentCurrency,
                        exchangeRate = rate,
                        monthlyForeignInvestment = monthlyForeign,
                        tenureYears = investmentTenureYears,
                        expectedAnnualReturnForeignPercent = expectedReturnForeignPercent,
                        expectedAnnualInrDepreciationPercent = if (includeInrDepreciationBonus) expectedInrDepreciationPercent else 0.0
                    )
                }

                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderEmerald)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = "🇺🇸 Overseas Investment SIP (US Stocks / ETFs)",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )

                        Text(
                            text = "Model wealth compounding from investing monthly in US S&P 500, Nasdaq 100, or global assets with the historic INR depreciation tailwind.",
                            color = TextSecondary,
                            fontSize = 11.5.sp
                        )

                        // Monthly Investment Input
                        OutlinedTextField(
                            value = monthlyForeignInvestmentText,
                            onValueChange = { monthlyForeignInvestmentText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Monthly Investment in USD ($)") },
                            leadingIcon = { Text("$", color = EmeraldPrimary, fontWeight = FontWeight.Bold) },
                            trailingIcon = {
                                Text(
                                    text = "≈ ${CurrencyFormatter.formatInr(monthlyForeign * rate)}/mo",
                                    color = SageGreen,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(end = 12.dp)
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = EmeraldPrimary, unfocusedBorderColor = Color(0x33FFFFFF))
                        )

                        // Tenure Slider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Investment Horizon:", color = TextSecondary, fontSize = 12.sp)
                            Text("$investmentTenureYears Years", color = LimeAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = investmentTenureYears.toFloat(),
                            onValueChange = { investmentTenureYears = it.roundToInt() },
                            valueRange = 1f..25f,
                            steps = 23,
                            colors = SliderDefaults.colors(thumbColor = LimeAccent, activeTrackColor = EmeraldPrimary),
                            modifier = Modifier.height(24.dp)
                        )

                        // Expected Foreign Return Slider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Expected US Index CAGR (USD):", color = TextSecondary, fontSize = 12.sp)
                            Text("${decimalFormat.format(expectedReturnForeignPercent)}% p.a.", color = EmeraldLight, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = expectedReturnForeignPercent.toFloat(),
                            onValueChange = { expectedReturnForeignPercent = (it * 2).roundToInt() / 2.0 },
                            valueRange = 5f..18f,
                            steps = 25,
                            colors = SliderDefaults.colors(thumbColor = EmeraldLight, activeTrackColor = EmeraldPrimary),
                            modifier = Modifier.height(24.dp)
                        )

                        // INR Depreciation Toggle
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0x1A10B981))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("INR Depreciation Tailwind (~3.5% p.a.)", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text("Historically, USD gains ~3-4% yearly against INR, boosting your real INR corpus.", color = TextMuted, fontSize = 10.sp)
                            }
                            Switch(
                                checked = includeInrDepreciationBonus,
                                onCheckedChange = { includeInrDepreciationBonus = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = EmeraldPrimary, checkedTrackColor = Color(0x3310B981))
                            )
                        }
                    }
                }

                // Global Investment Results Hero Card
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    border = androidx.compose.foundation.BorderStroke(1.dp, LimeAccent.copy(alpha = 0.5f))
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("PROJECTED CORPUS IN RUPEES", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = CurrencyFormatter.formatInr(investmentResult.projectedInrCorpusWithFxDepreciation),
                                    color = LimeAccent,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0x3310B981))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "$ ${decimalFormat.format(investmentResult.projectedForeignCorpus)} USD",
                                    color = SageGreen,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        HorizontalDivider(color = Color(0x1FFFFFFF))

                        ResultMetricRow("Total Amount Invested in INR", CurrencyFormatter.formatInr(investmentResult.totalInrInvested))
                        ResultMetricRow("Total USD Invested", "$ ${decimalFormat.format(investmentResult.totalForeignInvested)} USD")
                        ResultMetricRow("Effective Combined CAGR in INR", "${decimalFormat.format(investmentResult.effectiveInrAnnualReturnPercent)}% p.a.", valueColor = EmeraldPrimary, isBold = true)
                        if (includeInrDepreciationBonus && investmentResult.fxDepreciationGainInr > 0) {
                            ResultMetricRow("Currency Depreciation Bonus", "+ ${CurrencyFormatter.formatInr(investmentResult.fxDepreciationGainInr)}", valueColor = LimeAccent, isBold = true)
                        }

                        // Download PDF button
                        DownloadReportButton(
                            calculatorTitle = "Global US Stock & Forex Wealth Projection",
                            category = "International Asset Allocation",
                            modifier = Modifier.fillMaxWidth()
                        ) { email, mobile ->
                            PdfReportData(
                                calculatorTitle = "Global US Stock & Forex Wealth Projection",
                                category = "International Asset Allocation",
                                userEmail = email,
                                userMobile = mobile,
                                summaryMetrics = listOf(
                                    PdfReportItem("Monthly Investment", "$${monthlyForeign} USD (≈ ${CurrencyFormatter.formatInr(investmentResult.monthlyInrInvestment)})"),
                                    PdfReportItem("Horizon Tenure", "$investmentTenureYears Years"),
                                    PdfReportItem("Total Capital Invested (INR)", CurrencyFormatter.formatInr(investmentResult.totalInrInvested)),
                                    PdfReportItem("Total Capital Invested (USD)", "$${decimalFormat.format(investmentResult.totalForeignInvested)} USD"),
                                    PdfReportItem("Expected US Stock CAGR", "${decimalFormat.format(expectedReturnForeignPercent)}% p.a."),
                                    PdfReportItem("Effective Return in INR Terms", "${decimalFormat.format(investmentResult.effectiveInrAnnualReturnPercent)}% p.a.", isHighlight = true),
                                    PdfReportItem("Projected Wealth in USD", "$${decimalFormat.format(investmentResult.projectedForeignCorpus)} USD", isHighlight = true),
                                    PdfReportItem("Projected Wealth in Rupees (INR)", CurrencyFormatter.formatInr(investmentResult.projectedInrCorpusWithFxDepreciation), isHighlight = true)
                                ),
                                additionalNotes = listOf(
                                    "LRS allows up to $250,000 USD remittance per individual per financial year without RBI prior approval.",
                                    "Global diversification mitigates single-country currency and economic risk."
                                )
                            )
                        }
                    }
                }
            }

            3 -> {
                // TAB 3: INDICATIVE REFERENCE RATES TABLE
                Text(
                    text = "Major Global Currencies Reference Rates to INR:",
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Indicative offline reference rates (not live market feeds). Tap any currency to convert or adjust to your bank quote.",
                    color = TextSecondary,
                    fontSize = 11.5.sp
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlobalCurrency.entries.forEach { curr ->
                        val rate = customExchangeRates[curr.code] ?: curr.defaultInrRate
                        val inr10kForeign = if (rate > 0) 10_000.0 / rate else 0.0

                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedCurrency = curr
                                    selectedTab = 0
                                },
                            backgroundColor = Color(0x14FFFFFF)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(text = curr.flagEmoji, fontSize = 22.sp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "${curr.code} • ${curr.currencyName}",
                                                color = TextPrimary,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
                                            )
                                        }
                                        Text(
                                            text = "₹10,000 buys ${curr.symbol} ${decimalFormat.format(inr10kForeign)}",
                                            color = TextMuted,
                                            fontSize = 11.sp
                                        )
                                    }
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "₹${decimalFormat.format(rate)}",
                                        color = LimeAccent,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "1 ${curr.code}",
                                        color = SageGreen,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Strategic Partner Offer Banner (Zero Forex Card)
        if (affiliateOffer != null) {
            AffiliateContextualCard(
                offer = affiliateOffer,
                customTitle = affiliateOffer.title
            )
        }
    }

    // Custom Exchange Rate Dialog
    if (showCustomRateDialog) {
        var tempRateText by remember { mutableStateOf(currentRate.toString()) }
        AlertDialog(
            onDismissRequest = { showCustomRateDialog = false },
            containerColor = DarkSurfaceElevated,
            title = {
                Text(
                    text = "Adjust Rate for ${selectedCurrency.code}",
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Customize the conversion exchange rate to match your bank, credit card, or money changer quote:",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )

                    OutlinedTextField(
                        value = tempRateText,
                        onValueChange = { tempRateText = sanitizeCurrencyDecimalInput(it) },
                        label = { Text("1 ${selectedCurrency.code} in INR (₹)") },
                        leadingIcon = { Text("₹", color = EmeraldPrimary, fontWeight = FontWeight.Bold) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "Reference Standard: ₹${selectedCurrency.defaultInrRate} INR",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = tempRateText.toDoubleOrNull()
                        if (parsed != null && parsed > 0.0) {
                            customExchangeRates = customExchangeRates + (selectedCurrency.code to parsed)
                            coroutineScope.launch {
                                currencyRepository.saveCustomExchangeRate(selectedCurrency.code, parsed)
                            }
                            showCustomRateDialog = false
                            Toast.makeText(context, "Rate for ${selectedCurrency.code} updated to ₹$parsed", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Please enter a valid exchange rate greater than 0", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color(0xFF032219))
                ) {
                    Text("Apply Rate")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        customExchangeRates = customExchangeRates - selectedCurrency.code
                        coroutineScope.launch {
                            currencyRepository.resetExchangeRateToDefault(selectedCurrency)
                        }
                        showCustomRateDialog = false
                        Toast.makeText(context, "Reset to reference rate", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Reset to Reference", color = TextSecondary)
                }
            }
        )
    }

    // Affiliate Sheet
    if (showAffiliateSheet && affiliateOffer != null) {
        AffiliateOfferDetailSheet(
            offer = affiliateOffer,
            onDismiss = { showAffiliateSheet = false }
        )
    }
}

internal fun sanitizeCurrencyDecimalInput(raw: String): String {
    val sb = StringBuilder()
    var seenDecimal = false
    for (ch in raw) {
        when {
            ch.isDigit() -> sb.append(ch)
            ch == '.' && !seenDecimal -> {
                seenDecimal = true
                sb.append(ch)
            }
        }
    }
    return sb.toString()
}
