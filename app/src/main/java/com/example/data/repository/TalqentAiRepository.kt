package com.example.data.repository

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "TalqentAiRepo"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "rate limit"
)

class TalqentAiRepository {

    private val systemPrompt = content {
        text(
            "You are Talqent AI, a calm, concise, private assistant inside the Talqent messaging app. " +
                "Help the user summarize chats, draft warm or professional replies, plan scheduled messages, " +
                "and organize calls or meetings. Keep answers crisp, structured with short bullets when helpful, " +
                "and grounded in the context provided."
        )
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = systemPrompt
        )
    }

    fun streamReply(prompt: String, conversationContext: String): Flow<String> = flow {
        val fullPrompt = if (conversationContext.isBlank()) {
            prompt
        } else {
            "Current Talqent chat context:\n$conversationContext\n\nUser request: $prompt"
        }

        val accumulated = StringBuilder()
        try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                primaryModel.generateContentStream(fullPrompt).collect { chunk ->
                    val piece = chunk.text
                    if (!piece.isNullOrEmpty()) {
                        accumulated.append(piece)
                        emit(accumulated.toString())
                    }
                }
            }
            if (accumulated.isEmpty()) {
                throw IllegalStateException("Empty response from primary model.")
            }
        } catch (e: TimeoutCancellationException) {
            Log.w(TAG, "Primary model timed out; failing over to $FALLBACK_MODEL", e)
            currentCoroutineContext().ensureActive()
            streamFallback(fullPrompt, accumulated) { emit(it) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (shouldFailOver(e) && accumulated.isEmpty()) {
                Log.w(TAG, "Primary model unavailable; failing over to $FALLBACK_MODEL", e)
                currentCoroutineContext().ensureActive()
                streamFallback(fullPrompt, accumulated) { emit(it) }
            } else {
                Log.e(TAG, "Primary model error", e)
                throw e
            }
        }
    }

    private suspend fun streamFallback(
        prompt: String,
        accumulated: StringBuilder,
        onEmit: suspend (String) -> Unit
    ) {
        withTimeout(FALLBACK_TIMEOUT_MS) {
            fallbackModel.generateContentStream(prompt).collect { chunk ->
                val piece = chunk.text
                if (!piece.isNullOrEmpty()) {
                    accumulated.append(piece)
                    onEmit(accumulated.toString())
                }
            }
        }
        if (accumulated.isEmpty()) {
            throw IllegalStateException("Talqent AI returned an empty response. Please try again.")
        }
    }

    private val smartRepliesSchema = com.google.firebase.ai.type.Schema.obj(
        properties = mapOf(
            "replies" to com.google.firebase.ai.type.Schema.array(
                items = com.google.firebase.ai.type.Schema.string(description = "Short natural reply under 8 words"),
                description = "Exactly 3 distinct, calm, helpful quick reply suggestions"
            )
        )
    )

    private val primaryJsonModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = smartRepliesSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            systemInstruction = systemPrompt
        )
    }

    private val fallbackJsonModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = smartRepliesSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = systemPrompt
        )
    }

    suspend fun generateSmartReplies(threadContext: String): List<String> {
        val prompt = "Suggest 3 short, natural, distinct replies to the latest message in this chat:\n$threadContext"
        val jsonBuffer = StringBuilder()
        try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                primaryJsonModel.generateContentStream(prompt).collect { chunk ->
                    jsonBuffer.append(chunk.text.orEmpty())
                }
            }
            if (jsonBuffer.isBlank()) throw IllegalStateException("Empty smart replies JSON.")
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            jsonBuffer.clear()
            withTimeout(FALLBACK_TIMEOUT_MS) {
                fallbackJsonModel.generateContentStream(prompt).collect { chunk ->
                    jsonBuffer.append(chunk.text.orEmpty())
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!shouldFailOver(e)) throw e
            currentCoroutineContext().ensureActive()
            jsonBuffer.clear()
            withTimeout(FALLBACK_TIMEOUT_MS) {
                fallbackJsonModel.generateContentStream(prompt).collect { chunk ->
                    jsonBuffer.append(chunk.text.orEmpty())
                }
            }
        }
        val parsed = org.json.JSONObject(jsonBuffer.toString())
        val arr = parsed.getJSONArray("replies")
        return (0 until arr.length()).mapNotNull { idx ->
            arr.optString(idx).trim().takeIf { it.isNotEmpty() }
        }.take(3)
    }

    fun streamThreadSummary(threadContext: String): Flow<String> =
        streamReply(
            prompt = "Summarize this chat thread in 3 concise bullet points covering key decisions, plans, and pending items.",
            conversationContext = threadContext
        )

    fun streamTranslation(text: String, targetLanguage: String): Flow<String> =
        streamReply(
            prompt = "Translate the following message accurately into $targetLanguage. Return only the translated text with no quotes or preamble:\n$text",
            conversationContext = ""
        )

    private fun shouldFailOver(error: Throwable): Boolean {
        if (error is RequestTimeoutException || error is QuotaExceededException) return true
        if (error is ServerException) {
            val msg = (error.message ?: "").lowercase()
            if (NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { msg.contains(it) }
        }
        return false
    }
}
