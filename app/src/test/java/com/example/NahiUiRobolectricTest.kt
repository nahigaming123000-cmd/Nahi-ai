package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.NahiDatabase
import com.example.data.preferences.PreferencesDataStore
import com.example.data.repository.ConversationRepositoryImpl
import com.example.data.repository.SettingsRepositoryImpl
import com.example.network.gemini.GeminiApiService
import com.example.network.gemini.GeminiCandidate
import com.example.network.gemini.GeminiContent
import com.example.network.gemini.GeminiPart
import com.example.network.gemini.GeminiRepositoryImpl
import com.example.network.gemini.GeminiRequest
import com.example.network.gemini.GeminiResponse
import com.example.speech.recognition.NahiSpeechRecognizer
import com.example.speech.synthesis.NahiTextToSpeech
import com.example.ui.MainViewModel
import com.example.ui.navigation.NahiNavRoot
import com.example.ui.theme.NahiTheme
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.Response

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NahiUiRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var db: NahiDatabase
    private lateinit var viewModel: MainViewModel

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, NahiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val fakeGemini = object : GeminiApiService {
            override suspend fun generateContent(
                model: String,
                apiKey: String,
                request: GeminiRequest
            ): Response<GeminiResponse> {
                return Response.success(
                    GeminiResponse(
                        candidates = listOf(
                            GeminiCandidate(
                                content = GeminiContent(
                                    role = "model",
                                    parts = listOf(GeminiPart("Hello from NAHI AI Gemini test!"))
                                ),
                                finishReason = "STOP"
                            )
                        )
                    )
                )
            }
        }
        viewModel = MainViewModel(
            settingsRepository = SettingsRepositoryImpl(PreferencesDataStore(context)),
            conversationRepository = ConversationRepositoryImpl(db.conversationDao()),
            geminiRepository = GeminiRepositoryImpl(fakeGemini),
            speechRecognizer = NahiSpeechRecognizer(context),
            textToSpeech = NahiTextToSpeech(context)
        )
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `first launch welcome onboarding api setup home and text mode flow`() {
        composeTestRule.setContent {
            NahiTheme {
                NahiNavRoot(viewModel = viewModel)
            }
        }
        composeTestRule.waitUntil(5_000) {
            composeTestRule.onAllNodesWithTag("welcome_get_started_button")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Screen 1: Welcome
        composeTestRule.onNodeWithTag("welcome_get_started_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        // Screen 2: Onboarding -> Skip
        composeTestRule.onNodeWithTag("onboarding_skip_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        // Screen 3: API Setup -> Enter key and Save
        composeTestRule.onNodeWithTag("api_key_input").performScrollTo().performTextInput("AIzaTestKey1234567890")
        composeTestRule.onNodeWithTag("api_save_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Screen 4: Mic Permission -> Not Now -> Home
        composeTestRule.onNodeWithTag("mic_not_now_button").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        // Screen 5: Home -> Navigate to Text Input
        composeTestRule.onNodeWithTag("home_mic_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_keyboard_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Screen 10: Text Input -> Ask question and receive Gemini answer
        composeTestRule.onNodeWithTag("text_mode_input").performTextInput("What is NAHI AI?")
        composeTestRule.onNodeWithTag("text_mode_send_button").performClick()

        composeTestRule.waitUntil(5_000) {
            composeTestRule.onAllNodesWithText("Hello from NAHI AI Gemini test!")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Hello from NAHI AI Gemini test!").assertIsDisplayed()
    }
}
