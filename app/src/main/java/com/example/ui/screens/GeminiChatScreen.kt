package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.service.ChatMessage
import com.example.service.ChatSender
import com.example.service.GeminiChatService
import com.example.ui.components.GlassCard
import com.example.ui.theme.*
import kotlinx.coroutines.launch

import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.filled.VerifiedUser
import com.example.data.local.AppDatabase
import com.example.data.repository.FinancialRuleRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import com.example.ui.components.VerifiedRulesDialog

@Composable
fun GeminiChatScreen(
    initialPrompt: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val database = remember { AppDatabase.getInstance(context) }
    val ruleRepository = remember { FinancialRuleRepository(database.financialRuleDao()) }
    val lastVerifiedTimestamp by ruleRepository.lastVerifiedTimestamp.collectAsState(initial = null)

    val formattedLastVerified = remember(lastVerifiedTimestamp) {
        val ts = lastVerifiedTimestamp ?: System.currentTimeMillis()
        SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date(ts))
    }

    var selectedModel by remember { mutableStateOf(GeminiChatService.DEFAULT_MODEL_ID) }
    var inputText by remember { mutableStateOf(initialPrompt ?: "") }
    var isLoading by remember { mutableStateOf(false) }
    var showRulesDialog by remember { mutableStateOf(false) }
    var remainingTokens by remember { mutableStateOf(com.example.utils.AITokenManager.getRemainingTokens(context)) }
    var quotaStatusText by remember { mutableStateOf(com.example.utils.AITokenManager.getQuotaStatusText(context)) }

    val messages = remember {
        mutableStateListOf(
            ChatMessage(
                sender = ChatSender.AI,
                text = "Namaste! I am your **NexzyMoney Educational AI Assistant**.\n\n" +
                        "I can help explain Indian personal finance concepts:\n" +
                        "• **SIP & Wealth Planning**: Compounding calculations & goal math\n" +
                        "• **Tax Year 2026-27**: New vs Old Tax Regime rule comparisons\n" +
                        "• **Loans**: EMI reduction and smart prepayment math\n" +
                        "• **Retirement & Goals**: Reaching ₹1 Crore or building emergency funds\n\n" +
                        "_Educational estimates only — not financial, tax, or investment advice._"
            )
        )
    }

    // If an initial prompt was provided from another screen (like the SIP calculator), send it automatically
    LaunchedEffect(initialPrompt) {
        if (!initialPrompt.isNullOrBlank()) {
            val userMsg = ChatMessage(sender = ChatSender.USER, text = initialPrompt)
            messages.add(userMsg)
            inputText = ""
            if (!com.example.utils.AITokenManager.consumeToken(context)) {
                remainingTokens = com.example.utils.AITokenManager.getRemainingTokens(context)
                quotaStatusText = com.example.utils.AITokenManager.getQuotaStatusText(context)
                messages.add(
                    ChatMessage(
                        sender = ChatSender.AI,
                        text = "⏳ **Daily AI Limit Reached**\n\nYou have used your daily AI quota. All ${com.example.model.CalculatorType.enabledCalculators.size} financial calculators remain 100% free and available offline, and your AI quota resets at midnight."
                    )
                )
                listState.animateScrollToItem(messages.size - 1)
                return@LaunchedEffect
            }
            remainingTokens = com.example.utils.AITokenManager.getRemainingTokens(context)
            quotaStatusText = com.example.utils.AITokenManager.getQuotaStatusText(context)
            isLoading = true
            coroutineScope.launch {
                listState.animateScrollToItem(messages.size - 1)
                val verifiedRulesContext = ruleRepository.buildAiVerificationContext()
                val responseResult = GeminiChatService.sendMessage(
                    history = messages,
                    userMessage = initialPrompt,
                    modelName = selectedModel,
                    verifiedRulesContext = verifiedRulesContext
                )
                isLoading = false
                val aiMsg = responseResult.fold(
                    onSuccess = { reply ->
                        ChatMessage(sender = ChatSender.AI, text = reply)
                    },
                    onFailure = { error ->
                        ChatMessage(
                            sender = ChatSender.AI,
                            text = "⚠️ **AI Service Unavailable**\n\n${error.message ?: "Unable to reach NexzyMoney AI right now. Please try again."}"
                        )
                    }
                )
                messages.add(aiMsg)
                listState.animateScrollToItem(messages.size - 1)
            }
        }
    }

    val suggestions = listOf(
        "How much monthly SIP is needed for ₹1 Crore in 12 years?",
        "New vs Old Tax Regime for ₹15 Lakhs annual salary?",
        "Should I prepay my home loan or invest in SIP?",
        "What is the ideal emergency fund buffer in India?"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBg)
    ) {
        // AI Advisor Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkSurfaceElevated)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0x3310B981))
                            .border(1.dp, GlassBorderEmerald, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.SmartToy,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Nexzy Wealth AI",
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldPrimary)
                            )
                        }
                        Text(
                            text = "Educational Estimates • $quotaStatusText",
                            color = SageGreen,
                            fontSize = 11.sp
                        )
                    }
                }

                // Model Selection Pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(ChipUnselectedBg)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    GeminiChatService.supportedModels.forEach { option ->
                        val modelId = option.modelId
                        val label = option.label
                        val isSelected = selectedModel == modelId
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) EmeraldPrimary else Color.Transparent)
                                .clickable { selectedModel = modelId }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("model_selector_$label"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (isSelected) Color.White else TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Verified Indian Financial Rules Status Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x1A10B981))
                    .border(0.5.dp, EmeraldPrimary.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                    .clickable { showRulesDialog = true }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("verified_rules_pill"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = "Verified Data",
                    tint = TextGreen,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Verified Rules Active: FY 2026-27 Tax Slabs, Repo (6.5%), PPF (7.1%) • $formattedLastVerified",
                    color = TextGreen,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "View",
                    color = TextAccent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Suggestions Carousel
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            suggestions.forEach { suggestion ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(ChipUnselectedBg)
                        .border(1.dp, ChipUnselectedBorder, RoundedCornerShape(16.dp))
                        .clickable(enabled = !isLoading) {
                            inputText = suggestion
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = suggestion,
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // Messages Thread
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp)
        ) {
            items(messages, key = { it.id }) { message ->
                ChatBubble(message = message)
            }

            if (isLoading) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(0x3310B981)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = TextAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Analyzing financial parameters with $selectedModel...",
                            color = TextAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Message Input Bar
        Surface(
            color = DarkSurfaceElevated,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            text = "Ask about SIPs, taxes, EMIs, wealth...",
                            color = TextMuted,
                            fontSize = 13.sp
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input_field"),
                    maxLines = 3,
                    shape = RoundedCornerShape(20.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = GlassBorderSubtle,
                        focusedContainerColor = DarkBg,
                        unfocusedContainerColor = DarkBg,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = {
                        val promptToSend = inputText.trim()
                        if (promptToSend.isNotBlank() && !isLoading) {
                            val userMsg = ChatMessage(sender = ChatSender.USER, text = promptToSend)
                            messages.add(userMsg)
                            inputText = ""

                            if (!com.example.utils.AITokenManager.consumeToken(context)) {
                                remainingTokens = com.example.utils.AITokenManager.getRemainingTokens(context)
                                quotaStatusText = com.example.utils.AITokenManager.getQuotaStatusText(context)
                                messages.add(
                                    ChatMessage(
                                        sender = ChatSender.AI,
                                        text = "⏳ **Daily AI Limit Reached**\n\nYou have used all available AI queries for today. All calculators continue working offline without limits, and your AI quota resets at midnight."
                                    )
                                )
                                coroutineScope.launch {
                                    listState.animateScrollToItem(messages.size - 1)
                                }
                                return@IconButton
                            }
                            remainingTokens = com.example.utils.AITokenManager.getRemainingTokens(context)
                            quotaStatusText = com.example.utils.AITokenManager.getQuotaStatusText(context)
                            isLoading = true

                            coroutineScope.launch {
                                listState.animateScrollToItem(messages.size - 1)
                                val verifiedRulesContext = ruleRepository.buildAiVerificationContext()
                                val result = GeminiChatService.sendMessage(
                                    history = messages,
                                    userMessage = promptToSend,
                                    modelName = selectedModel,
                                    verifiedRulesContext = verifiedRulesContext
                                )
                                isLoading = false
                                val aiMsg = result.fold(
                                    onSuccess = { reply ->
                                        ChatMessage(sender = ChatSender.AI, text = reply)
                                    },
                                    onFailure = { error ->
                                        ChatMessage(
                                            sender = ChatSender.AI,
                                            text = "⚠️ **AI Service Unavailable**\n\n${error.message ?: "Unable to reach NexzyMoney AI right now. Please try again."}"
                                        )
                                    }
                                )
                                messages.add(aiMsg)
                                listState.animateScrollToItem(messages.size - 1)
                            }
                        }
                    },
                    enabled = inputText.isNotBlank() && !isLoading && remainingTokens >= 0,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (inputText.isNotBlank() && !isLoading) EmeraldPrimary else ChipUnselectedBg)
                        .testTag("chat_send_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = "Send Message",
                        tint = if (inputText.isNotBlank() && !isLoading) Color.White else TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        if (showRulesDialog) {
            VerifiedRulesDialog(
                onDismissRequest = { showRulesDialog = false }
            )
        }
    }
}

@Composable
fun ChatBubble(message: ChatMessage) {
    val isUser = message.sender == ChatSender.USER
    val isDark = LocalIsDarkTheme.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (!isUser) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(0x3310B981)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        Box(
            modifier = Modifier
                .widthIn(max = 300.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (isUser) 16.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 16.dp
                    )
                )
                .background(
                    when {
                        isUser -> Brush.horizontalGradient(listOf(Color(0xFF064E3B), Color(0xFF047857)))
                        isDark -> Brush.horizontalGradient(listOf(Color(0xFF131D2A), Color(0xFF172435)))
                        else -> Brush.horizontalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF1F5F9)))
                    }
                )
                .border(
                    width = 1.dp,
                    color = if (isUser) GlassBorderEmerald else DividerColor,
                    shape = RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (isUser) 16.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 16.dp
                    )
                )
                .padding(14.dp)
        ) {
            Text(
                text = message.text,
                color = if (isUser) Color.White else TextPrimary,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }
    }
}
