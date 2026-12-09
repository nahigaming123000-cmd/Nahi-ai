package com.example.ui.navigation

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.domain.model.AssistantMode
import com.example.ui.MainViewModel
import com.example.ui.about.AboutScreen
import com.example.ui.about.PrivacySecurityScreen
import com.example.ui.api.ApiConfigurationScreen
import com.example.ui.api.ApiKeySetupScreen
import com.example.ui.components.NahiGradientBackground
import com.example.ui.components.NahiOrb
import com.example.ui.conversation.AiResponseScreen
import com.example.ui.conversation.AiThinkingScreen
import com.example.ui.conversation.TextInputScreen
import com.example.ui.history.HistoryScreen
import com.example.ui.home.HomeScreen
import com.example.ui.language.LanguageSelectionScreen
import com.example.ui.onboarding.OnboardingScreen
import com.example.ui.permission.MicPermissionScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.speech.VoiceSpeechSettingsScreen
import com.example.ui.voice.InterruptSpeakingScreen
import com.example.ui.voice.VoiceListeningScreen
import com.example.ui.welcome.WelcomeScreen

@Composable
fun NahiNavRoot(
    viewModel: MainViewModel,
    navController: NavHostController = rememberNavController()
) {
    val prefsLoaded by viewModel.preferencesLoaded.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val historyQuery by viewModel.historySearchQuery.collectAsStateWithLifecycle()
    val apiTestState by viewModel.apiTestState.collectAsStateWithLifecycle()

    val context = LocalContext.current
    var startVoiceAfterPermission by remember { mutableStateOf(false) }

    if (!prefsLoaded) {
        NahiGradientBackground {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                NahiOrb(mode = AssistantMode.IDLE, size = 160.dp)
            }
        }
        return
    }

    val startDestination = remember(prefsLoaded) {
        when {
            !prefs.hasSeenWelcome -> NahiRoutes.WELCOME
            !prefs.hasCompletedOnboarding -> NahiRoutes.ONBOARDING
            else -> NahiRoutes.HOME
        }
    }

    fun launchVoiceFlow() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.startVoiceListening()
            navController.navigate(NahiRoutes.VOICE_LISTENING) {
                launchSingleTop = true
            }
        } else {
            startVoiceAfterPermission = true
            navController.navigate(NahiRoutes.MIC_PERMISSION) {
                launchSingleTop = true
            }
        }
    }

    fun navigateTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(NahiRoutes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        // Screen 1: Welcome
        composable(NahiRoutes.WELCOME) {
            WelcomeScreen(
                onGetStarted = {
                    viewModel.completeWelcome()
                    navController.navigate(NahiRoutes.ONBOARDING) {
                        popUpTo(NahiRoutes.WELCOME) { inclusive = true }
                    }
                }
            )
        }

        // Screen 2: Onboarding
        composable(NahiRoutes.ONBOARDING) {
            OnboardingScreen(
                onSkip = {
                    viewModel.completeOnboarding()
                    val next = if (prefs.apiKey.isBlank()) NahiRoutes.API_SETUP else NahiRoutes.HOME
                    navController.navigate(next) {
                        popUpTo(NahiRoutes.ONBOARDING) { inclusive = true }
                    }
                },
                onFinish = {
                    viewModel.completeOnboarding()
                    val next = if (prefs.apiKey.isBlank()) NahiRoutes.API_SETUP else NahiRoutes.HOME
                    navController.navigate(next) {
                        popUpTo(NahiRoutes.ONBOARDING) { inclusive = true }
                    }
                }
            )
        }

        // Screen 3: Initial Gemini API Key Setup
        composable(NahiRoutes.API_SETUP) {
            ApiKeySetupScreen(
                existingKey = prefs.apiKey,
                isExistingValidated = prefs.isApiKeyValidated,
                apiTestState = apiTestState,
                onTestConnection = viewModel::testApiKey,
                onSaveKey = { key, validated ->
                    viewModel.saveApiKey(key, validated)
                    val micGranted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    val next = if (micGranted) NahiRoutes.HOME else NahiRoutes.MIC_PERMISSION
                    startVoiceAfterPermission = false
                    navController.navigate(next) {
                        popUpTo(NahiRoutes.API_SETUP) { inclusive = true }
                    }
                },
                onDeleteKey = viewModel::deleteApiKey,
                onCancel = {
                    val micGranted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    val next = if (micGranted) NahiRoutes.HOME else NahiRoutes.MIC_PERMISSION
                    startVoiceAfterPermission = false
                    navController.navigate(next) {
                        popUpTo(NahiRoutes.API_SETUP) { inclusive = true }
                    }
                }
            )
        }

        // Screen 4: Microphone Permission
        composable(NahiRoutes.MIC_PERMISSION) {
            MicPermissionScreen(
                onPermissionGranted = {
                    if (startVoiceAfterPermission) {
                        startVoiceAfterPermission = false
                        viewModel.startVoiceListening()
                        navController.navigate(NahiRoutes.VOICE_LISTENING) {
                            popUpTo(NahiRoutes.MIC_PERMISSION) { inclusive = true }
                        }
                    } else {
                        navController.navigate(NahiRoutes.HOME) {
                            popUpTo(NahiRoutes.MIC_PERMISSION) { inclusive = true }
                        }
                    }
                },
                onUseTextInstead = {
                    startVoiceAfterPermission = false
                    navController.navigate(NahiRoutes.TEXT_INPUT) {
                        popUpTo(NahiRoutes.MIC_PERMISSION) { inclusive = true }
                    }
                },
                onNotNow = {
                    startVoiceAfterPermission = false
                    navController.navigate(NahiRoutes.HOME) {
                        popUpTo(NahiRoutes.MIC_PERMISSION) { inclusive = true }
                    }
                }
            )
        }

        // Screen 5: Main Home Screen
        composable(NahiRoutes.HOME) {
            HomeScreen(
                uiState = uiState,
                preferences = prefs,
                onMicClick = { launchVoiceFlow() },
                onKeyboardClick = {
                    navController.navigate(NahiRoutes.TEXT_INPUT) { launchSingleTop = true }
                },
                onQuickPromptClick = { prompt ->
                    viewModel.submitQuestion(prompt, speakResult = true)
                    navController.navigate(NahiRoutes.AI_THINKING) { launchSingleTop = true }
                },
                onOpenConversation = {
                    navController.navigate(NahiRoutes.AI_RESPONSE) { launchSingleTop = true }
                },
                onStopSpeaking = viewModel::stopSpeaking,
                onOpenInterruptScreen = {
                    navController.navigate(NahiRoutes.INTERRUPT_SPEAKING) { launchSingleTop = true }
                },
                onNewConversation = viewModel::startNewConversation,
                onNavigateRoute = { route ->
                    when (route) {
                        NahiRoutes.HOME, NahiRoutes.HISTORY, NahiRoutes.SETTINGS -> navigateTopTab(route)
                        else -> navController.navigate(route) { launchSingleTop = true }
                    }
                }
            )
        }

        // Screen 6: Voice Listening
        composable(NahiRoutes.VOICE_LISTENING) {
            VoiceListeningScreen(
                uiState = uiState,
                preferredLanguage = prefs.preferredLanguage,
                onStopListening = viewModel::stopVoiceListening,
                onCancelListening = {
                    viewModel.cancelVoiceListening()
                    navController.popBackStack()
                },
                onRetryListening = viewModel::startVoiceListening,
                onSwitchToTextInput = {
                    viewModel.cancelVoiceListening()
                    navController.navigate(NahiRoutes.TEXT_INPUT) {
                        popUpTo(NahiRoutes.VOICE_LISTENING) { inclusive = true }
                    }
                },
                onOpenLanguageSelector = {
                    navController.navigate(NahiRoutes.LANGUAGE_SELECTION)
                },
                onNavigateToThinking = {
                    navController.navigate(NahiRoutes.AI_THINKING) {
                        popUpTo(NahiRoutes.VOICE_LISTENING) { inclusive = true }
                    }
                }
            )
        }

        // Screen 7: AI Thinking / Processing
        composable(NahiRoutes.AI_THINKING) {
            AiThinkingScreen(
                uiState = uiState,
                onCancelRequest = {
                    viewModel.cancelProcessing()
                    navController.popBackStack()
                },
                onRetry = viewModel::retryLastQuestion,
                onOpenApiConfig = {
                    viewModel.dismissError()
                    navController.navigate(NahiRoutes.API_CONFIGURATION)
                },
                onNavigateToResponse = {
                    navController.navigate(NahiRoutes.AI_RESPONSE) {
                        popUpTo(NahiRoutes.AI_THINKING) { inclusive = true }
                    }
                },
                onBackHome = {
                    viewModel.dismissError()
                    navController.popBackStack(NahiRoutes.HOME, inclusive = false)
                }
            )
        }

        // Screen 8: AI Response / Text and Speech
        composable(NahiRoutes.AI_RESPONSE) {
            AiResponseScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onSpeakMessage = viewModel::speakMessage,
                onStopSpeaking = viewModel::stopSpeaking,
                onOpenInterruptScreen = {
                    navController.navigate(NahiRoutes.INTERRUPT_SPEAKING) { launchSingleTop = true }
                },
                onRetryLast = viewModel::retryLastQuestion,
                onAskByVoice = { launchVoiceFlow() },
                onAskByText = {
                    navController.navigate(NahiRoutes.TEXT_INPUT) { launchSingleTop = true }
                },
                onNewConversation = {
                    viewModel.startNewConversation()
                    navController.popBackStack(NahiRoutes.HOME, inclusive = false)
                }
            )
        }

        // Screen 9: Interrupt / Stop Speaking
        composable(NahiRoutes.INTERRUPT_SPEAKING) {
            InterruptSpeakingScreen(
                uiState = uiState,
                onStopSpeaking = viewModel::stopSpeaking,
                onReturnToConversation = { navController.popBackStack() }
            )
        }

        // Screen 10: Text Input Mode
        composable(NahiRoutes.TEXT_INPUT) {
            TextInputScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onSubmitText = { text -> viewModel.submitQuestion(text, speakResult = true) },
                onRetry = viewModel::retryLastQuestion,
                onSpeakMessage = viewModel::speakMessage,
                onStopSpeaking = viewModel::stopSpeaking,
                onNewConversation = viewModel::startNewConversation
            )
        }

        // Screen 11: Conversation History
        composable(NahiRoutes.HISTORY) {
            HistoryScreen(
                conversations = conversations,
                searchQuery = historyQuery,
                onSearchQueryChange = viewModel::updateHistorySearchQuery,
                onOpenConversation = { convId ->
                    viewModel.openConversation(convId)
                    navController.navigate(NahiRoutes.AI_RESPONSE)
                },
                onDeleteConversation = viewModel::deleteConversation,
                onClearAllConversations = viewModel::deleteAllConversations,
                onNavigateRoute = { route -> navigateTopTab(route) }
            )
        }

        // Screen 12: Settings
        composable(NahiRoutes.SETTINGS) {
            SettingsScreen(
                preferences = prefs,
                conversationCount = conversations.size,
                onToggleAutoSpeak = viewModel::setAutoSpeakResponses,
                onSelectThemeMode = viewModel::setThemeMode,
                onClearHistory = viewModel::deleteAllConversations,
                onResetSettings = viewModel::resetAllSettings,
                onNavigateRoute = { route ->
                    when (route) {
                        NahiRoutes.HOME, NahiRoutes.HISTORY, NahiRoutes.SETTINGS -> navigateTopTab(route)
                        else -> navController.navigate(route) { launchSingleTop = true }
                    }
                }
            )
        }

        // Screen 13: Language Selection
        composable(NahiRoutes.LANGUAGE_SELECTION) {
            LanguageSelectionScreen(
                currentLanguage = prefs.preferredLanguage,
                onSaveLanguage = viewModel::setPreferredLanguage,
                onBack = { navController.popBackStack() }
            )
        }

        // Screen 14: Voice & Speech Settings
        composable(NahiRoutes.VOICE_SPEECH_SETTINGS) {
            VoiceSpeechSettingsScreen(
                uiState = uiState,
                currentLanguage = prefs.preferredLanguage,
                currentSpeechRate = prefs.speechRate,
                currentVoiceName = prefs.selectedVoiceName,
                onTestVoice = viewModel::testVoiceSample,
                onStopTestVoice = viewModel::stopSpeaking,
                onSaveSpeechSettings = { rate, voice ->
                    viewModel.setSpeechRate(rate)
                    viewModel.setSelectedVoiceName(voice)
                },
                onBack = {
                    viewModel.clearTtsWarning()
                    navController.popBackStack()
                }
            )
        }

        // Screen 15: API Configuration
        composable(NahiRoutes.API_CONFIGURATION) {
            ApiConfigurationScreen(
                existingKey = prefs.apiKey,
                isExistingValidated = prefs.isApiKeyValidated,
                apiTestState = apiTestState,
                onTestConnection = viewModel::testApiKey,
                onSaveKey = viewModel::saveApiKey,
                onDeleteKey = viewModel::deleteApiKey,
                onBack = {
                    viewModel.resetApiTestState()
                    navController.popBackStack()
                }
            )
        }

        // Screen 16: About / App Information
        composable(NahiRoutes.ABOUT) {
            AboutScreen(onBack = { navController.popBackStack() })
        }

        // Privacy & Security Detail Screen
        composable(NahiRoutes.PRIVACY_SECURITY) {
            PrivacySecurityScreen(onBack = { navController.popBackStack() })
        }
    }
}
