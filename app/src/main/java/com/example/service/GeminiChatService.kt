package com.example.service

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

enum class ChatSender {
    USER,
    AI,
    SYSTEM
}

data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val sender: ChatSender,
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class AiModelOption(
    val modelId: String,
    val label: String
)

internal fun interface AiInferenceGateway {
    suspend fun generateReply(
        modelId: String,
        systemInstruction: String,
        history: List<ChatMessage>,
        userMessage: String
    ): String?
}

object GeminiChatService {
    private const val TAG = "GeminiChatService"
    private const val REQUEST_TIMEOUT_MS = 60_000L

    const val DEFAULT_MODEL_ID = "gemini-3.8-flash"
    const val LITE_MODEL_ID = "gemini-3.5-flash-lite"

    val supportedModels: List<AiModelOption> = listOf(
        AiModelOption(modelId = DEFAULT_MODEL_ID, label = "Flash"),
        AiModelOption(modelId = LITE_MODEL_ID, label = "Lite")
    )

    fun resolveModelId(requestedModelId: String?): String {
        val candidate = requestedModelId?.trim().orEmpty()
        return supportedModels.firstOrNull { it.modelId == candidate }?.modelId ?: DEFAULT_MODEL_ID
    }

    const val MIN_REQUEST_INTERVAL_MS = 3_000L

    private const val SYSTEM_INSTRUCTION =
        "You are NexzyMoney AI, an educational Indian personal finance assistant. " +
            "You are NOT a SEBI-registered investment adviser, chartered accountant, tax advisor, or lender. " +
            "All outputs are educational estimates for planning purposes only and not financial, tax, or investment advice. " +
            "Format Indian currency amounts clearly in Rupees (₹) using Lakhs and Crores (e.g. ₹50,000, ₹5 Lakhs, ₹1.5 Crore). " +
            "Help users understand SIP compounding math, equity vs debt mutual fund concepts, Union Budget New vs Old Tax Regime rules, " +
            "home loan EMI prepayment math, emergency funds, and retirement planning. Keep explanations structured with bullet points."

    private val defaultGateway = AiInferenceGateway { modelId, systemInstruction, history, userMessage ->
        val config = generationConfig {
            temperature = 0.7f
            topP = 0.95f
        }
        val model by lazy {
            Firebase.ai.generativeModel(
                modelName = modelId,
                generationConfig = config,
                systemInstruction = content { text(systemInstruction) }
            )
        }

        val response = withTimeout(REQUEST_TIMEOUT_MS) {
            if (history.isEmpty()) {
                model.generateContent(userMessage)
            } else {
                val mappedHistory: List<Content> = history.map { msg ->
                    val role = if (msg.sender == ChatSender.USER) "user" else "model"
                    content(role = role) { text(msg.text) }
                }
                model.startChat(history = mappedHistory).sendMessage(userMessage)
            }
        }
        response.text
    }

    @Volatile
    internal var aiGateway: AiInferenceGateway = defaultGateway

    @Volatile
    private var lastSuccessTimestampMs: Long = 0L

    internal fun resetRateLimit() {
        lastSuccessTimestampMs = 0L
    }

    internal fun resetGateway() {
        aiGateway = defaultGateway
        lastSuccessTimestampMs = 0L
    }

    internal fun buildEffectiveSystemInstruction(verifiedRulesContext: String?): String {
        return if (!verifiedRulesContext.isNullOrBlank()) {
            "$SYSTEM_INSTRUCTION\n\nOFFICIALLY VERIFIED INDIAN FINANCIAL DATA:\n$verifiedRulesContext\n" +
                "Always adhere strictly to these verified rules, tax rates, standard deductions, and interest figures. " +
                "CRITICAL UNCERTAINTY MANDATE: If a rule is marked [STALE], [UNVERIFIED], or if the user asks for a financial value that cannot be verified from the active database records above, you MUST explicitly disclose the uncertainty to the user rather than guessing, estimating, or inventing a figure."
        } else {
            "$SYSTEM_INSTRUCTION\n\nCRITICAL UNCERTAINTY MANDATE: If any tax rate, slab, or financial figure cannot be verified from official government sources, you MUST explicitly disclose the uncertainty to the user rather than inventing a value."
        }
    }

    internal fun normalizeHistoryForRequest(
        history: List<ChatMessage>,
        currentUserMessage: String
    ): List<ChatMessage> {
        val withoutCurrentEcho = history
            .filter { it.sender != ChatSender.SYSTEM && it.text.isNotBlank() }
            .let { list ->
                if (list.lastOrNull()?.let { it.sender == ChatSender.USER && it.text.trim() == currentUserMessage.trim() } == true) {
                    list.dropLast(1)
                } else {
                    list
                }
            }
            .takeLast(8)

        // Gemini multi-turn chat history must start with a USER turn
        val firstUserIndex = withoutCurrentEcho.indexOfFirst { it.sender == ChatSender.USER }
        return if (firstUserIndex >= 0) {
            withoutCurrentEcho.subList(firstUserIndex, withoutCurrentEcho.size)
        } else {
            emptyList()
        }
    }

    suspend fun sendMessage(
        history: List<ChatMessage>,
        userMessage: String,
        modelName: String = DEFAULT_MODEL_ID,
        verifiedRulesContext: String? = null,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Result<String> = withContext(Dispatchers.IO) {
        val trimmedPrompt = userMessage.trim()
        if (trimmedPrompt.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Please enter a financial question first."))
        }

        val elapsedSinceLastSuccess = nowEpochMs - lastSuccessTimestampMs
        if (lastSuccessTimestampMs > 0L && elapsedSinceLastSuccess in 0 until MIN_REQUEST_INTERVAL_MS) {
            val waitSeconds = ((MIN_REQUEST_INTERVAL_MS - elapsedSinceLastSuccess) + 999L) / 1000L
            return@withContext Result.failure(
                IllegalStateException("Rate limit active: please wait ${waitSeconds}s before sending another AI request.")
            )
        }

        val resolvedModel = resolveModelId(modelName)
        val systemInstruction = buildEffectiveSystemInstruction(verifiedRulesContext)
        val normalizedHistory = normalizeHistoryForRequest(history, trimmedPrompt)

        try {
            val reply = aiGateway.generateReply(
                modelId = resolvedModel,
                systemInstruction = systemInstruction,
                history = normalizedHistory,
                userMessage = trimmedPrompt
            )

            if (!reply.isNullOrBlank()) {
                lastSuccessTimestampMs = nowEpochMs
                Result.success(reply.trim())
            } else {
                safeLogW("Firebase AI returned an empty response for model=$resolvedModel")
                Result.failure(IllegalStateException("Gemini AI returned an empty response. Please try again."))
            }
        } catch (e: TimeoutCancellationException) {
            safeLogE("Firebase AI request timed out for model=$resolvedModel")
            Result.failure(
                IllegalStateException(
                    "AI request timed out after 60 seconds. Please check your internet connection and try again.",
                    e
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            safeLogE("Firebase AI request failed (${e.javaClass.simpleName}) for model=$resolvedModel")
            Result.failure(IllegalStateException(formatUserFacingError(e), e))
        }
    }

    private fun safeLogW(message: String) {
        try {
            Log.w(TAG, message)
        } catch (_: Throwable) {
            // Safe fallback when android.util.Log is unmocked in pure JVM tests
        }
    }

    private fun safeLogE(message: String) {
        try {
            Log.e(TAG, message)
        } catch (_: Throwable) {
            // Safe fallback when android.util.Log is unmocked in pure JVM tests
        }
    }

    internal fun formatUserFacingError(error: Exception): String {
        val raw = error.localizedMessage.orEmpty()
        return when {
            raw.contains("App Check", ignoreCase = true) || raw.contains("403") ->
                "AI service attestation failed. Please update or install NexzyMoney from an official release channel and check connectivity."
            raw.contains("429") ||
                raw.contains("RESOURCE_EXHAUSTED", ignoreCase = true) ||
                raw.contains("quota", ignoreCase = true) ||
                raw.contains("rate limit", ignoreCase = true) ->
                "AI service capacity or quota was temporarily reached. Please wait a moment and try again."
            raw.contains("404") ||
                raw.contains("NOT_FOUND", ignoreCase = true) ||
                raw.contains("not found for API version", ignoreCase = true) ||
                (raw.contains("model", ignoreCase = true) &&
                    (raw.contains("unsupported", ignoreCase = true) ||
                        raw.contains("not available", ignoreCase = true) ||
                        raw.contains("not found", ignoreCase = true))) ->
                "The selected Gemini model is currently unavailable on Firebase AI Logic. Please switch models or try again later."
            raw.contains("network", ignoreCase = true) ||
                raw.contains("Unable to resolve host", ignoreCase = true) ||
                raw.contains("timeout", ignoreCase = true) ->
                "No reliable internet connection. Connect online to use NexzyMoney AI Advisor."
            raw.isNotBlank() ->
                "Unable to get a live AI response right now: $raw"
            else ->
                "Unable to get a live AI response right now. Please try again later."
        }
    }
}
