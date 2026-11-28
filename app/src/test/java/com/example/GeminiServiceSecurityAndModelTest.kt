package com.example

import com.example.model.ExplainerLanguage
import com.example.model.TermsAnalysisErrorCode
import com.example.model.TermsAnalysisOutcome
import com.example.model.TermsDocumentType
import com.example.service.AiInferenceGateway
import com.example.service.ChatMessage
import com.example.service.ChatSender
import com.example.service.GeminiChatService
import com.example.service.LoanCardTermsAnalyzerService
import com.example.service.LoanCardTermsGateway
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiServiceSecurityAndModelTest {

    @After
    fun tearDown() {
        GeminiChatService.resetGateway()
        LoanCardTermsAnalyzerService.resetGateway()
    }

    @Test
    fun `BuildConfig must contain only the five standard AGP fields`() {
        val expectedFields = setOf(
            "DEBUG",
            "APPLICATION_ID",
            "BUILD_TYPE",
            "VERSION_CODE",
            "VERSION_NAME"
        )
        val actualFields = BuildConfig::class.java.declaredFields
            .filterNot { it.isSynthetic }
            .map { it.name }
            .toSet()

        assertEquals(
            "BuildConfig must not expose any custom or secret fields beyond standard AGP fields",
            expectedFields,
            actualFields
        )
    }

    @Test
    fun `BuildConfig must not contain GEMINI_API_KEY field in compiled APK config`() {
        val fieldNames = BuildConfig::class.java.declaredFields.map { it.name }
        assertFalse(
            "GEMINI_API_KEY must not be compiled into BuildConfig",
            fieldNames.contains("GEMINI_API_KEY")
        )
        assertFalse(
            "FIREBASE_APPCHECK_DEBUG_TOKEN must not be compiled into BuildConfig",
            fieldNames.contains("FIREBASE_APPCHECK_DEBUG_TOKEN")
        )
    }

    @Test
    fun `central model configuration uses supported Gemini 3x models and rejects legacy ids`() {
        assertEquals("gemini-3.8-flash", GeminiChatService.DEFAULT_MODEL_ID)
        assertEquals("gemini-3.5-flash-lite", GeminiChatService.LITE_MODEL_ID)
        assertEquals("gemini-3.8-flash", LoanCardTermsAnalyzerService.MODEL_ID)

        val modelIds = GeminiChatService.supportedModels.map { it.modelId }
        assertFalse(modelIds.contains("gemini-2.5-flash"))
        assertFalse(modelIds.contains("gemini-3.5-flash"))
        assertFalse(modelIds.contains("gemini-3.1-pro-preview"))

        assertEquals(GeminiChatService.DEFAULT_MODEL_ID, GeminiChatService.resolveModelId("gemini-2.5-flash"))
        assertEquals(GeminiChatService.DEFAULT_MODEL_ID, GeminiChatService.resolveModelId("gemini-3.5-flash"))
        assertEquals(GeminiChatService.LITE_MODEL_ID, GeminiChatService.resolveModelId("gemini-3.5-flash-lite"))
    }

    @Test
    fun `normalizeHistoryForRequest strips leading AI greeting and deduplicates trailing user prompt`() {
        val history = listOf(
            ChatMessage(sender = ChatSender.AI, text = "Namaste! Welcome."),
            ChatMessage(sender = ChatSender.USER, text = "How much SIP for 1 Cr?"),
            ChatMessage(sender = ChatSender.AI, text = "About 20,000/month."),
            ChatMessage(sender = ChatSender.SYSTEM, text = "internal note"),
            ChatMessage(sender = ChatSender.USER, text = "What if I do 10% step up?")
        )

        val normalized = GeminiChatService.normalizeHistoryForRequest(
            history = history,
            currentUserMessage = "What if I do 10% step up?"
        )

        assertEquals(2, normalized.size)
        assertEquals(ChatSender.USER, normalized[0].sender)
        assertEquals("How much SIP for 1 Cr?", normalized[0].text)
        assertEquals(ChatSender.AI, normalized[1].sender)
    }

    @Test
    fun `sendMessage returns failure instead of silent offline fallback when backend throws`() = runBlocking {
        GeminiChatService.aiGateway = AiInferenceGateway { _, _, _, _ ->
            throw IllegalStateException("App Check failed HTTP 403")
        }

        val result = GeminiChatService.sendMessage(
            history = emptyList(),
            userMessage = "How should I plan SIP?",
            modelName = GeminiChatService.DEFAULT_MODEL_ID
        )

        assertTrue(result.isFailure)
        val message = result.exceptionOrNull()?.message.orEmpty()
        assertTrue(message.contains("attestation failed", ignoreCase = true))
        assertFalse(message.contains("10% Step-Up Rule"))
    }

    @Test
    fun `sendMessage returns friendly error on 429 quota and 404 unsupported model`() = runBlocking {
        GeminiChatService.aiGateway = AiInferenceGateway { _, _, _, _ ->
            throw IllegalStateException("HTTP 429 RESOURCE_EXHAUSTED: quota exceeded")
        }
        val quotaResult = GeminiChatService.sendMessage(
            history = emptyList(),
            userMessage = "Check quota handling"
        )
        assertTrue(quotaResult.isFailure)
        val quotaMsg = quotaResult.exceptionOrNull()?.message.orEmpty()
        assertTrue(quotaMsg.contains("busy", ignoreCase = true) || quotaMsg.contains("quota", ignoreCase = true))
        assertFalse(quotaMsg.contains("RESOURCE_EXHAUSTED"))

        GeminiChatService.aiGateway = AiInferenceGateway { _, _, _, _ ->
            throw IllegalStateException("HTTP 404 NOT_FOUND: model gemini-3.8-flash is not available")
        }
        val modelErrorResult = GeminiChatService.sendMessage(
            history = emptyList(),
            userMessage = "Check unsupported model handling"
        )
        assertTrue(modelErrorResult.isFailure)
        val modelMsg = modelErrorResult.exceptionOrNull()?.message.orEmpty()
        assertTrue(modelMsg.contains("model", ignoreCase = true))
        assertTrue(modelMsg.contains("unavailable", ignoreCase = true))
        assertFalse(modelMsg.contains("404 NOT_FOUND"))
    }

    @Test
    fun `LoanCardTermsAnalyzerService maps 429 quota and 404 model errors to friendly Errors`() = runBlocking {
        LoanCardTermsAnalyzerService.gateway = LoanCardTermsGateway { _, _, _, _ ->
            throw IllegalStateException("429 RESOURCE_EXHAUSTED")
        }
        val quotaOutcome = LoanCardTermsAnalyzerService.analyzeTerms(
            documentType = TermsDocumentType.LOAN,
            language = ExplainerLanguage.ENGLISH,
            attachments = emptyList(),
            pastedText = "Interest rate 9.5% p.a. floating."
        )
        assertTrue(quotaOutcome is TermsAnalysisOutcome.Error)
        quotaOutcome as TermsAnalysisOutcome.Error
        assertEquals(TermsAnalysisErrorCode.SERVICE_ERROR, quotaOutcome.code)
        assertEquals("AI service busy", quotaOutcome.title)

        LoanCardTermsAnalyzerService.gateway = LoanCardTermsGateway { _, _, _, _ ->
            throw IllegalStateException("404 NOT_FOUND model unsupported")
        }
        val modelOutcome = LoanCardTermsAnalyzerService.analyzeTerms(
            documentType = TermsDocumentType.CREDIT_CARD,
            language = ExplainerLanguage.ENGLISH,
            attachments = emptyList(),
            pastedText = "Annual fee Rs 500 plus GST."
        )
        assertTrue(modelOutcome is TermsAnalysisOutcome.Error)
        modelOutcome as TermsAnalysisOutcome.Error
        assertEquals(TermsAnalysisErrorCode.SERVICE_ERROR, modelOutcome.code)
        assertEquals("AI model unavailable", modelOutcome.title)
    }

    @Test
    fun `sendMessage returns failure on timeout and blank responses`() = runBlocking {
        GeminiChatService.aiGateway = AiInferenceGateway { _, _, _, _ ->
            withTimeout(1L) {
                kotlinx.coroutines.delay(50L)
                "late"
            }
        }
        val timeoutResult = GeminiChatService.sendMessage(
            history = emptyList(),
            userMessage = "Check timeout handling"
        )
        assertTrue(timeoutResult.isFailure)
        assertTrue(timeoutResult.exceptionOrNull()?.message.orEmpty().contains("timed out", ignoreCase = true))

        GeminiChatService.aiGateway = AiInferenceGateway { _, _, _, _ -> "   " }
        val blankResult = GeminiChatService.sendMessage(
            history = emptyList(),
            userMessage = "Check blank response"
        )
        assertTrue(blankResult.isFailure)
        assertTrue(blankResult.exceptionOrNull()?.message.orEmpty().contains("empty response", ignoreCase = true))
    }

    @Test
    fun `sendMessage passes verified rules context and central model id to gateway`() = runBlocking {
        var capturedModel = ""
        var capturedSystem = ""
        GeminiChatService.aiGateway = AiInferenceGateway { modelId, systemInstruction, _, _ ->
            capturedModel = modelId
            capturedSystem = systemInstruction
            "Verified AI Strategy Response"
        }

        val result = GeminiChatService.sendMessage(
            history = emptyList(),
            userMessage = "Explain PPF rate",
            modelName = "gemini-2.5-flash",
            verifiedRulesContext = "PPF Rate: 7.10% (MoF)"
        )

        assertTrue(result.isSuccess)
        assertEquals("Verified AI Strategy Response", result.getOrNull())
        assertEquals(GeminiChatService.DEFAULT_MODEL_ID, capturedModel)
        assertTrue(capturedSystem.contains("PPF Rate: 7.10% (MoF)"))
    }
}
