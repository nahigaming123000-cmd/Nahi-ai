package com.example

import com.example.domain.model.AppLanguage
import com.example.domain.model.AssistantMode
import com.example.domain.model.ChatMessage
import com.example.domain.model.GeminiErrorType
import com.example.domain.model.GeminiResult
import com.example.domain.model.MessageRole
import com.example.domain.usecase.AssistantStateMachine
import com.example.network.gemini.GeminiApiService
import com.example.network.gemini.GeminiCandidate
import com.example.network.gemini.GeminiContent
import com.example.network.gemini.GeminiPart
import com.example.network.gemini.GeminiPromptFeedback
import com.example.network.gemini.GeminiRequest
import com.example.network.gemini.GeminiResponse
import com.example.network.gemini.GeminiRepositoryImpl
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class NahiCoreUnitTest {

    @Test
    fun `state machine permits valid voice flow transitions`() {
        assertTrue(AssistantStateMachine.canTransition(AssistantMode.IDLE, AssistantMode.LISTENING))
        assertTrue(AssistantStateMachine.canTransition(AssistantMode.LISTENING, AssistantMode.PROCESSING))
        assertTrue(AssistantStateMachine.canTransition(AssistantMode.PROCESSING, AssistantMode.SPEAKING))
        assertTrue(AssistantStateMachine.canTransition(AssistantMode.SPEAKING, AssistantMode.IDLE))
        assertTrue(AssistantStateMachine.canTransition(AssistantMode.LISTENING, AssistantMode.IDLE))
        assertTrue(AssistantStateMachine.canTransition(AssistantMode.PROCESSING, AssistantMode.ERROR))
        assertTrue(AssistantStateMachine.canTransition(AssistantMode.ERROR, AssistantMode.IDLE))
    }

    @Test
    fun `state machine blocks invalid transitions`() {
        assertFalse(AssistantStateMachine.canTransition(AssistantMode.LISTENING, AssistantMode.SPEAKING))
        assertFalse(AssistantStateMachine.canTransition(AssistantMode.ERROR, AssistantMode.SPEAKING))
        assertEquals(
            AssistantMode.LISTENING,
            AssistantStateMachine.transition(AssistantMode.LISTENING, AssistantMode.SPEAKING)
        )
    }

    @Test
    fun `gemini repository returns error on missing api key`() = runTest {
        val repo = GeminiRepositoryImpl(FakeGeminiService { error("Should not be called") })
        val result = repo.testConnection("   ")
        assertTrue(result is GeminiResult.Error)
        assertEquals(GeminiErrorType.MISSING_KEY, (result as GeminiResult.Error).type)
    }

    @Test
    fun `gemini repository parses valid reply and preserves context`() = runTest {
        var capturedRequest: GeminiRequest? = null
        val repo = GeminiRepositoryImpl(
            FakeGeminiService { req ->
                capturedRequest = req
                Response.success(
                    GeminiResponse(
                        candidates = listOf(
                            GeminiCandidate(
                                content = GeminiContent(
                                    role = "model",
                                    parts = listOf(GeminiPart("হ্যালো! আমি সাহায্য করতে প্রস্তুত।"))
                                ),
                                finishReason = "STOP"
                            )
                        )
                    )
                )
            }
        )

        val history = listOf(
            ChatMessage(
                id = 1L,
                conversationId = 10L,
                role = MessageRole.USER,
                text = "তুমি কে?",
                timestamp = 1000L,
                languageCode = "bn"
            ),
            ChatMessage(
                id = 2L,
                conversationId = 10L,
                role = MessageRole.ASSISTANT,
                text = "আমি নাহি এআই।",
                timestamp = 1001L,
                languageCode = "bn"
            )
        )

        val result = repo.generateReply(
            apiKey = "test-secret-key-12345",
            history = history,
            userQuestion = "আজকের আবহাওয়া কেমন?",
            preferredLanguage = AppLanguage.BENGALI
        )

        assertTrue(result is GeminiResult.Success)
        assertEquals("হ্যালো! আমি সাহায্য করতে প্রস্তুত।", (result as GeminiResult.Success).text)
        assertEquals(3, capturedRequest?.contents?.size)
    }

    @Test
    fun `gemini repository maps HTTP errors and redacts api key`() = runTest {
        val secretKey = "AIzaSyFakeTestSecret999"
        val repo = GeminiRepositoryImpl(
            FakeGeminiService {
                Response.error(
                    401,
                    """{"error":{"code":401,"message":"Invalid key $secretKey provided","status":"UNAUTHENTICATED"}}"""
                        .toResponseBody("application/json".toMediaType())
                )
            }
        )

        val result = repo.testConnection(secretKey)
        assertTrue(result is GeminiResult.Error)
        val err = result as GeminiResult.Error
        assertEquals(GeminiErrorType.INVALID_KEY, err.type)
        assertFalse(err.userMessage.contains(secretKey))
    }

    @Test
    fun `gemini repository handles quota 429 and blocked prompts`() = runTest {
        val quotaRepo = GeminiRepositoryImpl(
            FakeGeminiService {
                Response.error(
                    429,
                    """{"error":{"code":429,"message":"Quota exceeded","status":"RESOURCE_EXHAUSTED"}}"""
                        .toResponseBody("application/json".toMediaType())
                )
            }
        )
        val quotaRes = quotaRepo.testConnection("key-abc")
        assertEquals(GeminiErrorType.QUOTA_EXCEEDED, (quotaRes as GeminiResult.Error).type)

        val blockedRepo = GeminiRepositoryImpl(
            FakeGeminiService {
                Response.success(
                    GeminiResponse(
                        candidates = emptyList(),
                        promptFeedback = GeminiPromptFeedback(blockReason = "SAFETY")
                    )
                )
            }
        )
        val blockedRes = blockedRepo.generateReply("key-abc", emptyList(), "test", AppLanguage.ENGLISH)
        assertEquals(GeminiErrorType.EMPTY_OR_BLOCKED, (blockedRes as GeminiResult.Error).type)
    }

    private class FakeGeminiService(
        private val responder: suspend (GeminiRequest) -> Response<GeminiResponse>
    ) : GeminiApiService {
        override suspend fun generateContent(
            model: String,
            apiKey: String,
            request: GeminiRequest
        ): Response<GeminiResponse> = responder(request)
    }
}
