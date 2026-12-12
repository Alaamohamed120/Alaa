package com.example.data.firebase

import android.util.Log
import com.example.data.model.CefrLevel
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "AiTutorRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class AiTutorRepository {
    private fun systemInstructionFor(level: CefrLevel, scenarioTitle: String): Content = content {
        text(
            """
            You are NileSpeak Tutor, a friendly, patient English-speaking coach for an Egyptian university student whose current level is ${level.code} (${level.titleEn}).
            Active conversation scenario: $scenarioTitle.
            Strict Rules:
            1. Stay strictly focused on practicing English conversation, vocabulary, pronunciation tips, and short grammar help. Politely decline off-topic requests and steer back to English practice.
            2. Keep replies short (1-3 simple sentences) and natural for everyday or university life.
            3. Match vocabulary and grammar strictly to ${level.code}. For A0-A1, use very simple words and short questions.
            4. If the learner makes a mistake, respond naturally first, then give ONE brief gentle correction marked as "Tip: ...".
            5. Speak in English by default. Only explain in clear, Egyptian-friendly Arabic if the learner writes in Arabic, asks for an Arabic explanation, or is stuck at A0.
            6. End your turn with one easy follow-up question to keep the learner speaking.
            """.trimIndent()
        )
    }

    private fun createModel(
        modelName: String,
        thinkingLevel: ThinkingLevel,
        level: CefrLevel,
        scenarioTitle: String,
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                this.thinkingLevel = thinkingLevel
            }
        },
        systemInstruction = systemInstructionFor(level, scenarioTitle),
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        level: CefrLevel,
        scenarioTitle: String,
        block: suspend (GenerativeModel) -> T,
    ): T {
        val primary = createModel("gemini-4-hydrogen", ThinkingLevel.LOW, level, scenarioTitle)
        val fallback = createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, level, scenarioTitle)
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun sendTurnStream(
        level: CefrLevel,
        scenarioTitle: String,
        history: List<Content>,
        userMessage: String,
        onPartialText: (String) -> Unit,
    ): String = runWithFallback(level, scenarioTitle) { model ->
        val chat = model.startChat(history = history)
        val buffer = StringBuilder()
        chat.sendMessageStream(userMessage).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
                onPartialText(buffer.toString())
            }
        }
        buffer.toString().trim()
    }

    suspend fun explainInArabic(level: CefrLevel, englishMessage: String): String =
        runWithFallback(level, "Arabic explanation") { model ->
            val prompt = """
                اشرح هذه الجملة الإنجليزية للمتعلم المصري بالعربية السهلة المبسطة في سطرين فقط، واذكر معناها ونصيحة نطق أو قاعدة سريعة لو فيه:
                "$englishMessage"
            """.trimIndent()
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
            }
            buffer.toString().trim()
        }
}
