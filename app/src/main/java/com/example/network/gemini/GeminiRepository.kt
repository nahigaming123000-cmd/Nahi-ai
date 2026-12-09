package com.example.network.gemini

import com.example.domain.model.AppLanguage
import com.example.domain.model.ChatMessage
import com.example.domain.model.GeminiErrorType
import com.example.domain.model.GeminiResult
import com.example.domain.model.MessageRole
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

interface GeminiRepository {
    suspend fun testConnection(apiKey: String): GeminiResult

    suspend fun generateReply(
        apiKey: String,
        history: List<ChatMessage>,
        userQuestion: String,
        preferredLanguage: AppLanguage
    ): GeminiResult
}

class GeminiRepositoryImpl(
    private val apiService: GeminiApiService,
    private val model: String = GeminiApiService.DEFAULT_MODEL
) : GeminiRepository {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val errorAdapter = moshi.adapter(GeminiErrorEnvelope::class.java)

    override suspend fun testConnection(apiKey: String): GeminiResult {
        val trimmedKey = apiKey.trim()
        if (trimmedKey.isEmpty()) {
            return GeminiResult.Error(
                type = GeminiErrorType.MISSING_KEY,
                userMessage = "Please enter your Gemini API key before testing."
            )
        }

        val request = GeminiRequest(
            contents = listOf(
                GeminiContent(
                    role = "user",
                    parts = listOf(GeminiPart(text = "Reply with only the word OK."))
                )
            ),
            generationConfig = GeminiGenerationConfig(
                temperature = 0.0f,
                maxOutputTokens = 16
            )
        )

        return executeRequest(trimmedKey, request)
    }

    override suspend fun generateReply(
        apiKey: String,
        history: List<ChatMessage>,
        userQuestion: String,
        preferredLanguage: AppLanguage
    ): GeminiResult {
        val trimmedKey = apiKey.trim()
        if (trimmedKey.isEmpty()) {
            return GeminiResult.Error(
                type = GeminiErrorType.MISSING_KEY,
                userMessage = "Gemini API key is not configured. Add your key in API Configuration."
            )
        }
        val cleanQuestion = userQuestion.trim()
        if (cleanQuestion.isEmpty()) {
            return GeminiResult.Error(
                type = GeminiErrorType.EMPTY_OR_BLOCKED,
                userMessage = "Please enter or speak a question first."
            )
        }

        // Keep conversation context within reasonable limits (up to last 12 turns).
        val recentHistory = history
            .filter { !it.isError && it.text.isNotBlank() }
            .takeLast(12)
            .map { msg ->
                GeminiContent(
                    role = if (msg.role == MessageRole.USER) "user" else "model",
                    parts = listOf(GeminiPart(text = msg.text))
                )
            }

        val allContents = recentHistory + GeminiContent(
            role = "user",
            parts = listOf(GeminiPart(text = cleanQuestion))
        )

        val systemInstruction = GeminiContent(
            parts = listOf(
                GeminiPart(
                    text = buildSystemPrompt(preferredLanguage)
                )
            )
        )

        val request = GeminiRequest(
            systemInstruction = systemInstruction,
            contents = allContents,
            generationConfig = GeminiGenerationConfig(
                temperature = 0.7f,
                maxOutputTokens = 1024
            )
        )

        return executeRequest(trimmedKey, request)
    }

    private fun buildSystemPrompt(preferredLanguage: AppLanguage): String {
        return """
            You are NAHI AI, a helpful, concise, and natural personal voice assistant.
            - Respond clearly and conversationally so your answer sounds natural when spoken aloud via Text-to-Speech.
            - Avoid excessive markdown tables or raw ASCII formatting unless the user explicitly asks for code.
            - If the user writes or speaks in Bengali (বাংলা), reply in natural, fluent Bengali.
            - If the user writes or speaks in Hindi, Arabic, Spanish, or English, reply in that same language.
            - When the user's language is ambiguous, default to ${preferredLanguage.englishName} (${preferredLanguage.nativeName}).
            - Keep answers accurate and grounded; never invent user data or fake device actions.
        """.trimIndent()
    }

    private suspend fun executeRequest(apiKey: String, request: GeminiRequest): GeminiResult =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.generateContent(
                    model = model,
                    apiKey = apiKey,
                    request = request
                )
                parseResponse(response, apiKey)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: UnknownHostException) {
                GeminiResult.Error(
                    type = GeminiErrorType.NETWORK_UNAVAILABLE,
                    userMessage = "No internet connection or DNS unavailable. Check your network and try again."
                )
            } catch (_: SocketTimeoutException) {
                GeminiResult.Error(
                    type = GeminiErrorType.NETWORK_UNAVAILABLE,
                    userMessage = "The request timed out while waiting for Gemini. Please try again."
                )
            } catch (_: IOException) {
                GeminiResult.Error(
                    type = GeminiErrorType.NETWORK_UNAVAILABLE,
                    userMessage = "Network error while contacting Gemini. Check your connection and retry."
                )
            } catch (he: HttpException) {
                mapHttpError(he.code(), null, apiKey)
            } catch (_: Exception) {
                GeminiResult.Error(
                    type = GeminiErrorType.UNKNOWN,
                    userMessage = "Unexpected error while processing the Gemini request."
                )
            }
        }

    private fun parseResponse(response: Response<GeminiResponse>, apiKey: String): GeminiResult {
        if (!response.isSuccessful) {
            val rawError = try {
                response.errorBody()?.string()
            } catch (_: Exception) {
                null
            }
            return mapHttpError(response.code(), rawError, apiKey)
        }

        val body = response.body()
        if (body == null) {
            return GeminiResult.Error(
                type = GeminiErrorType.EMPTY_OR_BLOCKED,
                userMessage = "Gemini returned an empty response."
            )
        }

        val blockReason = body.promptFeedback?.blockReason
        if (!blockReason.isNullOrBlank()) {
            return GeminiResult.Error(
                type = GeminiErrorType.EMPTY_OR_BLOCKED,
                userMessage = "Request could not be answered due to safety filters ($blockReason)."
            )
        }

        val candidate = body.candidates?.firstOrNull()
        val text = candidate?.content?.parts
            ?.mapNotNull { it.text.takeIf { t -> t.isNotBlank() } }
            ?.joinToString("\n")
            ?.trim()

        if (text.isNullOrBlank()) {
            val finishReason = candidate?.finishReason
            val reasonText = if (!finishReason.isNullOrBlank() && finishReason != "STOP") {
                "Response unavailable (reason: $finishReason)."
            } else {
                "Gemini returned an empty response. Please try rephrasing your question."
            }
            return GeminiResult.Error(
                type = GeminiErrorType.EMPTY_OR_BLOCKED,
                userMessage = reasonText
            )
        }

        return GeminiResult.Success(text = text, modelUsed = model)
    }

    private fun mapHttpError(code: Int, rawErrorBody: String?, apiKey: String): GeminiResult {
        val parsed = try {
            rawErrorBody?.let { errorAdapter.fromJson(it)?.error }
        } catch (_: Exception) {
            null
        }
        val safeMessage = parsed?.message
            ?.replace(apiKey, "[REDACTED]")
            ?.take(220)
        val status = parsed?.status.orEmpty()

        return when {
            code == 400 && (safeMessage?.contains("API key", ignoreCase = true) == true ||
                status.equals("INVALID_ARGUMENT", ignoreCase = true) && safeMessage?.contains("key", ignoreCase = true) == true) -> {
                GeminiResult.Error(
                    type = GeminiErrorType.INVALID_KEY,
                    userMessage = "Invalid API key. Please check your Google AI Studio key and try again."
                )
            }
            code == 401 -> {
                GeminiResult.Error(
                    type = GeminiErrorType.INVALID_KEY,
                    userMessage = "Authentication failed (401). Please verify your Gemini API key."
                )
            }
            code == 403 -> {
                GeminiResult.Error(
                    type = GeminiErrorType.PERMISSION_OR_CONFIG,
                    userMessage = safeMessage ?: "Permission denied (403). Check API key restrictions or Generative Language API access."
                )
            }
            code == 404 -> {
                GeminiResult.Error(
                    type = GeminiErrorType.UNSUPPORTED_MODEL,
                    userMessage = "Selected Gemini model ($model) is unavailable or unsupported for this key."
                )
            }
            code == 429 -> {
                GeminiResult.Error(
                    type = GeminiErrorType.QUOTA_EXCEEDED,
                    userMessage = "Gemini API quota or rate limit exceeded (429). Wait a moment or check Google AI Studio quota."
                )
            }
            code in 500..599 -> {
                GeminiResult.Error(
                    type = GeminiErrorType.SERVER_ERROR,
                    userMessage = "Gemini service is temporarily unavailable (HTTP $code). Please retry shortly."
                )
            }
            else -> {
                GeminiResult.Error(
                    type = GeminiErrorType.UNKNOWN,
                    userMessage = safeMessage ?: "Request failed with HTTP $code."
                )
            }
        }
    }
}
