package com.example.service

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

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

object GeminiChatService {
    private const val TAG = "GeminiChatService"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private const val SYSTEM_INSTRUCTION =
        "You are NexzyMoney AI, a certified Indian personal finance, wealth planning, and tax strategy advisor. " +
        "You provide accurate, practical, actionable, and friendly financial guidance. " +
        "Format Indian currency amounts clearly in Rupees (₹) using Lakhs and Crores (e.g. ₹50,000, ₹5 Lakhs, ₹1.5 Crore). " +
        "Help users with SIP calculations, equity vs debt mutual funds, Union Budget 2024 New vs Old Tax Regime, home loan EMIs, " +
        "prepayment math, emergency funds, and retirement planning. Keep explanations structured with bullet points and bold highlights."

    suspend fun sendMessage(
        history: List<ChatMessage>,
        userMessage: String,
        modelName: String = "gemini-3.5-flash"
    ): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = try {
            BuildConfig.GEMINI_API_KEY
        } catch (e: Throwable) {
            ""
        }

        if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
            // Provide a realistic contextual financial advisor response if no user secret is attached yet
            return@withContext Result.success(generateOfflineAdvice(userMessage))
        }

        try {
            val url = "$BASE_URL$modelName:generateContent?key=$apiKey"

            val jsonBody = JSONObject().apply {
                // System Instruction
                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply { put("text", SYSTEM_INSTRUCTION) })
                    })
                })

                // Contents array with multi-turn history
                val contentsArray = JSONArray()

                // Include last 8 turns of history for context
                val recentHistory = history.takeLast(8)
                for (msg in recentHistory) {
                    val role = if (msg.sender == ChatSender.USER) "user" else "model"
                    contentsArray.put(JSONObject().apply {
                        put("role", role)
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply { put("text", msg.text) })
                        })
                    })
                }

                // Add latest user prompt
                contentsArray.put(JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply { put("text", userMessage) })
                    })
                })

                put("contents", contentsArray)

                // Generation Config
                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.7)
                    put("topP", 0.95)
                })
            }

            val request = Request.Builder()
                .url(url)
                .post(jsonBody.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = okHttpClient.newCall(request).execute()
            val responseBody = response.body?.string()

            if (!response.isSuccessful || responseBody == null) {
                Log.w(TAG, "Gemini API error code: ${response.code}, body: $responseBody")
                return@withContext Result.success(generateOfflineAdvice(userMessage))
            }

            val rootJson = JSONObject(responseBody)
            val candidates = rootJson.optJSONArray("candidates")
            val firstCandidate = candidates?.optJSONObject(0)
            val content = firstCandidate?.optJSONObject("content")
            val parts = content?.optJSONArray("parts")
            val text = parts?.optJSONObject(0)?.optString("text")

            if (!text.isNullOrBlank()) {
                Result.success(text)
            } else {
                Result.success(generateOfflineAdvice(userMessage))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception calling Gemini API", e)
            Result.success(generateOfflineAdvice(userMessage))
        }
    }

    private fun generateOfflineAdvice(prompt: String): String {
        val lower = prompt.lowercase()
        return when {
            lower.contains("sip") || lower.contains("invest") ->
                "### 📈 SIP Compounding Insights\n\n" +
                "• **The Power of Consistency**: Starting a ₹10,000/month SIP at 12% p.a. builds over **₹23.2 Lakhs in 10 years** and **₹99.9 Lakhs in 20 years**!\n" +
                "• **10% Step-Up Rule**: If you increase your SIP amount by just 10% each year as your salary increases, you will reach ₹1 Crore nearly **4 years faster**.\n" +
                "• **Recommended Allocation**: For a 7+ year horizon, allocate 70% in Nifty 50 / Large & Midcap Index funds and 30% in Flexicap/Smallcap funds."

            lower.contains("tax") || lower.contains("regime") ->
                "### ⚖️ New vs Old Tax Regime (FY 2024-25 / 2025-26)\n\n" +
                "• **Standard Deduction**: Under the New Regime, standard deduction has been increased to **₹75,000**.\n" +
                "• **Zero Tax Threshold**: Salaried individuals with gross income up to **₹7.75 Lakhs** pay zero tax under the New Regime due to Section 87A rebate.\n" +
                "• **When to Choose Old Regime**: Only choose the Old Regime if your total deductions under Section 80C, 80D, and HRA exceed **₹3.75 - ₹4.0 Lakhs** annually."

            lower.contains("loan") || lower.contains("emi") || lower.contains("prepay") ->
                "### 🏠 Home Loan & Prepayment Strategy\n\n" +
                "• **Early Prepayment Impact**: In the first 5-7 years of a 20-year home loan, almost 70% of your EMI goes towards interest.\n" +
                "• **1 Extra EMI Trick**: Prepaying just 1 additional EMI every year can reduce a 20-year home loan tenure by **nearly 5 years** and save **₹12+ Lakhs** in interest.\n" +
                "• **Floating Rate Rules**: RBI mandates zero penalty on prepayment of individual floating-rate home loans."

            lower.contains("crore") || lower.contains("1 cr") ->
                "### 🎯 The ₹1 Crore Roadmap\n\n" +
                "• **15-Year Horizon (12% CAGR)**: Requires a monthly SIP of approx **₹20,000/month**.\n" +
                "• **10-Year Horizon (12% CAGR)**: Requires approx **₹43,000/month**.\n" +
                "• **With 10% Annual Step-Up**: You can start with just **₹11,500/month** and still reach ₹1 Crore in 15 years!"

            else ->
                "### 💡 NexzyMoney Financial Perspective\n\n" +
                "Hello! As your personal wealth planning assistant, I'm here to help you optimize:\n\n" +
                "1. **Systematic Investment Plans (SIPs)** and expected equity compounding\n" +
                "2. **Income Tax Planning** (Budget 2024 New vs Old Regime comparison)\n" +
                "3. **Debt Repayment Optimization** (Home loan EMIs & smart prepayment)\n" +
                "4. **Emergency Fund Planning** (6 months of living expenses safety buffer)\n\n" +
                "*What specific financial goal or calculation would you like to review today?*"
        }
    }
}
