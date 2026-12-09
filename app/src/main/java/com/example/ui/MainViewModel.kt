package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repository.ConversationRepository
import com.example.data.repository.SettingsRepository
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppThemeMode
import com.example.domain.model.AssistantMode
import com.example.domain.model.ChatMessage
import com.example.domain.model.ConversationSummary
import com.example.domain.model.DeviceVoiceOption
import com.example.domain.model.GeminiErrorType
import com.example.domain.model.GeminiResult
import com.example.domain.model.MessageRole
import com.example.domain.model.UserPreferences
import com.example.domain.usecase.AssistantStateMachine
import com.example.network.gemini.GeminiRepository
import com.example.speech.recognition.NahiSpeechRecognizer
import com.example.speech.recognition.SpeechRecognitionEvent
import com.example.speech.synthesis.NahiTextToSpeech
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface ApiTestState {
    data object Idle : ApiTestState
    data object Testing : ApiTestState
    data class Success(val message: String) : ApiTestState
    data class Failure(val errorType: GeminiErrorType, val message: String) : ApiTestState
}

data class AssistantUiState(
    val mode: AssistantMode = AssistantMode.IDLE,
    val rmsLevel: Float = 0f,
    val partialTranscript: String = "",
    val submittedQuestion: String = "",
    val activeConversationId: Long? = null,
    val messages: List<ChatMessage> = emptyList(),
    val isSpeaking: Boolean = false,
    val speakingText: String = "",
    val speakingMessageId: Long? = null,
    val errorMessage: String? = null,
    val errorType: GeminiErrorType? = null,
    val canRetry: Boolean = false,
    val lastFailedQuestion: String? = null,
    val isSpeechRecognizerAvailable: Boolean = true,
    val ttsReady: Boolean = false,
    val ttsInitFailed: Boolean = false,
    val ttsWarning: String? = null,
    val availableVoices: List<DeviceVoiceOption> = emptyList()
) {
    val latestUserMessage: ChatMessage?
        get() = messages.lastOrNull { it.role == MessageRole.USER }

    val latestAssistantMessage: ChatMessage?
        get() = messages.lastOrNull { it.role == MessageRole.ASSISTANT }
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val settingsRepository: SettingsRepository,
    private val conversationRepository: ConversationRepository,
    private val geminiRepository: GeminiRepository,
    private val speechRecognizer: NahiSpeechRecognizer,
    private val textToSpeech: NahiTextToSpeech
) : ViewModel() {

    private val _preferencesLoaded = MutableStateFlow(false)
    val preferencesLoaded: StateFlow<Boolean> = _preferencesLoaded.asStateFlow()

    val preferences: StateFlow<UserPreferences> = settingsRepository.preferences
        .also {
            viewModelScope.launch {
                settingsRepository.preferences.collect {
                    _preferencesLoaded.value = true
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = UserPreferences()
        )

    private val _historySearchQuery = MutableStateFlow("")
    val historySearchQuery: StateFlow<String> = _historySearchQuery.asStateFlow()

    val conversations: StateFlow<List<ConversationSummary>> = _historySearchQuery
        .flatMapLatest { query -> conversationRepository.observeConversations(query) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _activeConversationId = MutableStateFlow<Long?>(null)

    private val activeMessages: StateFlow<List<ChatMessage>> = _activeConversationId
        .flatMapLatest { convId ->
            if (convId == null) flowOf(emptyList())
            else conversationRepository.observeMessages(convId)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _uiState = MutableStateFlow(
        AssistantUiState(isSpeechRecognizerAvailable = speechRecognizer.isAvailable())
    )
    val uiState: StateFlow<AssistantUiState> = _uiState.asStateFlow()

    private val _apiTestState = MutableStateFlow<ApiTestState>(ApiTestState.Idle)
    val apiTestState: StateFlow<ApiTestState> = _apiTestState.asStateFlow()

    private var activeRequestJob: Job? = null

    init {
        observeSpeechEvents()
        observeTtsAndMessages()
    }

    private fun observeSpeechEvents() {
        viewModelScope.launch {
            speechRecognizer.rmsNormalized.collect { rms ->
                _uiState.update { state ->
                    if (state.mode == AssistantMode.LISTENING) state.copy(rmsLevel = rms)
                    else state.copy(rmsLevel = 0f)
                }
            }
        }

        viewModelScope.launch {
            speechRecognizer.events.collect { event ->
                when (event) {
                    SpeechRecognitionEvent.Idle -> Unit
                    SpeechRecognitionEvent.Ready -> {
                        _uiState.update {
                            it.copy(
                                mode = AssistantStateMachine.transition(it.mode, AssistantMode.LISTENING),
                                errorMessage = null,
                                errorType = null
                            )
                        }
                    }
                    is SpeechRecognitionEvent.Partial -> {
                        _uiState.update { it.copy(partialTranscript = event.text) }
                    }
                    is SpeechRecognitionEvent.FinalResult -> {
                        speechRecognizer.resetEvents()
                        val recognized = event.text.trim()
                        if (recognized.isNotEmpty() && _uiState.value.mode == AssistantMode.LISTENING) {
                            _uiState.update { it.copy(partialTranscript = recognized) }
                            submitQuestion(recognized, speakResult = true)
                        }
                    }
                    is SpeechRecognitionEvent.Error -> {
                        speechRecognizer.resetEvents()
                        _uiState.update {
                            it.copy(
                                mode = AssistantStateMachine.transition(it.mode, AssistantMode.ERROR),
                                rmsLevel = 0f,
                                isSpeechRecognizerAvailable = !event.isServiceUnavailable && speechRecognizer.isAvailable(),
                                errorMessage = event.message,
                                errorType = null,
                                canRetry = false
                            )
                        }
                    }
                }
            }
        }
    }

    private fun observeTtsAndMessages() {
        viewModelScope.launch {
            combine(
                textToSpeech.state,
                activeMessages,
                _activeConversationId
            ) { tts, messages, convId ->
                Triple(tts, messages, convId)
            }.collect { (tts, messages, convId) ->
                _uiState.update { current ->
                    val nextMode = when {
                        tts.isSpeaking && current.mode != AssistantMode.LISTENING && current.mode != AssistantMode.PROCESSING ->
                            AssistantMode.SPEAKING
                        !tts.isSpeaking && current.mode == AssistantMode.SPEAKING ->
                            AssistantMode.IDLE
                        else -> current.mode
                    }
                    current.copy(
                        mode = nextMode,
                        activeConversationId = convId,
                        messages = messages,
                        isSpeaking = tts.isSpeaking,
                        speakingText = tts.speakingText,
                        speakingMessageId = tts.speakingMessageId,
                        ttsReady = tts.isReady,
                        ttsInitFailed = tts.initFailed,
                        ttsWarning = tts.warningMessage,
                        availableVoices = tts.availableVoices
                    )
                }
            }
        }
    }

    fun completeWelcome() {
        viewModelScope.launch { settingsRepository.setWelcomeSeen(true) }
    }

    fun completeOnboarding() {
        viewModelScope.launch { settingsRepository.setOnboardingCompleted(true) }
    }

    fun testApiKey(candidateKey: String) {
        val trimmed = candidateKey.trim()
        if (trimmed.isEmpty()) {
            _apiTestState.value = ApiTestState.Failure(
                GeminiErrorType.MISSING_KEY,
                "Please enter a Google AI Studio API key."
            )
            return
        }
        viewModelScope.launch {
            _apiTestState.value = ApiTestState.Testing
            when (val result = geminiRepository.testConnection(trimmed)) {
                is GeminiResult.Success -> {
                    _apiTestState.value = ApiTestState.Success(
                        "Connected to ${result.modelUsed}. Test response verified."
                    )
                }
                is GeminiResult.Error -> {
                    _apiTestState.value = ApiTestState.Failure(result.type, result.userMessage)
                }
            }
        }
    }

    fun saveApiKey(candidateKey: String, validated: Boolean) {
        val trimmed = candidateKey.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            settingsRepository.saveApiKey(trimmed, validated)
        }
    }

    fun deleteApiKey() {
        viewModelScope.launch {
            settingsRepository.deleteApiKey()
            _apiTestState.value = ApiTestState.Idle
        }
    }

    fun resetApiTestState() {
        _apiTestState.value = ApiTestState.Idle
    }

    fun startVoiceListening() {
        if (_uiState.value.mode == AssistantMode.PROCESSING) return
        if (textToSpeech.state.value.isSpeaking) {
            textToSpeech.stop()
        }
        _uiState.update {
            it.copy(
                mode = AssistantStateMachine.transition(it.mode, AssistantMode.LISTENING),
                partialTranscript = "",
                errorMessage = null,
                errorType = null,
                canRetry = false,
                isSpeechRecognizerAvailable = speechRecognizer.isAvailable()
            )
        }
        speechRecognizer.startListening(preferences.value.preferredLanguage)
    }

    fun stopVoiceListening() {
        speechRecognizer.stopListening()
    }

    fun cancelVoiceListening() {
        speechRecognizer.cancelListening()
        _uiState.update {
            it.copy(
                mode = AssistantStateMachine.transition(it.mode, AssistantMode.IDLE),
                rmsLevel = 0f,
                partialTranscript = ""
            )
        }
    }

    fun submitQuestion(question: String, speakResult: Boolean = true) {
        val cleanQuestion = question.trim()
        if (cleanQuestion.isEmpty()) return
        if (_uiState.value.mode == AssistantMode.PROCESSING && activeRequestJob?.isActive == true) {
            return
        }

        val currentPrefs = preferences.value
        if (currentPrefs.apiKey.isBlank()) {
            _uiState.update {
                it.copy(
                    mode = AssistantMode.ERROR,
                    errorMessage = "Gemini API key is missing. Configure your API key in Settings to get answers.",
                    errorType = GeminiErrorType.MISSING_KEY,
                    canRetry = false,
                    lastFailedQuestion = cleanQuestion
                )
            }
            return
        }

        if (textToSpeech.state.value.isSpeaking) {
            textToSpeech.stop()
        }

        activeRequestJob?.cancel()
        activeRequestJob = viewModelScope.launch {
            val lang = currentPrefs.preferredLanguage
            _uiState.update {
                it.copy(
                    mode = AssistantStateMachine.transition(it.mode, AssistantMode.PROCESSING),
                    submittedQuestion = cleanQuestion,
                    partialTranscript = "",
                    errorMessage = null,
                    errorType = null,
                    canRetry = false,
                    lastFailedQuestion = null
                )
            }

            try {
                val convId = _activeConversationId.value
                    ?: conversationRepository.createConversation(cleanQuestion, lang.code)
                        .also { newId -> _activeConversationId.value = newId }

                val historyBeforePrompt = conversationRepository.getMessagesSnapshot(convId)

                conversationRepository.addMessage(
                    conversationId = convId,
                    role = MessageRole.USER,
                    text = cleanQuestion,
                    languageCode = lang.code
                )

                when (
                    val result = geminiRepository.generateReply(
                        apiKey = currentPrefs.apiKey,
                        history = historyBeforePrompt,
                        userQuestion = cleanQuestion,
                        preferredLanguage = lang
                    )
                ) {
                    is GeminiResult.Success -> {
                        val assistantMsgId = conversationRepository.addMessage(
                            conversationId = convId,
                            role = MessageRole.ASSISTANT,
                            text = result.text,
                            languageCode = lang.code,
                            modelName = result.modelUsed
                        )
                        _uiState.update {
                            it.copy(
                                mode = AssistantStateMachine.transition(it.mode, AssistantMode.IDLE),
                                errorMessage = null,
                                errorType = null,
                                canRetry = false,
                                lastFailedQuestion = null
                            )
                        }
                        if (speakResult && currentPrefs.autoSpeakResponses) {
                            textToSpeech.speak(
                                text = result.text,
                                language = lang,
                                speechRate = currentPrefs.speechRate,
                                preferredVoiceName = currentPrefs.selectedVoiceName,
                                messageId = assistantMsgId
                            )
                        }
                    }

                    is GeminiResult.Error -> {
                        val recoverable = result.type == GeminiErrorType.NETWORK_UNAVAILABLE ||
                            result.type == GeminiErrorType.SERVER_ERROR ||
                            result.type == GeminiErrorType.QUOTA_EXCEEDED ||
                            result.type == GeminiErrorType.UNKNOWN
                        _uiState.update {
                            it.copy(
                                mode = AssistantStateMachine.transition(it.mode, AssistantMode.ERROR),
                                errorMessage = result.userMessage,
                                errorType = result.type,
                                canRetry = recoverable,
                                lastFailedQuestion = cleanQuestion
                            )
                        }
                    }
                }
            } catch (ce: CancellationException) {
                _uiState.update {
                    it.copy(
                        mode = AssistantStateMachine.transition(it.mode, AssistantMode.IDLE)
                    )
                }
                throw ce
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        mode = AssistantStateMachine.transition(it.mode, AssistantMode.ERROR),
                        errorMessage = "Could not complete request. Please retry.",
                        errorType = GeminiErrorType.UNKNOWN,
                        canRetry = true,
                        lastFailedQuestion = cleanQuestion
                    )
                }
            }
        }
    }

    fun cancelProcessing() {
        activeRequestJob?.cancel()
        activeRequestJob = null
        _uiState.update {
            it.copy(
                mode = AssistantStateMachine.transition(it.mode, AssistantMode.IDLE),
                errorMessage = null,
                errorType = null
            )
        }
    }

    fun retryLastQuestion() {
        val question = _uiState.value.lastFailedQuestion ?: return
        submitQuestion(question, speakResult = true)
    }

    fun dismissError() {
        _uiState.update {
            it.copy(
                mode = AssistantStateMachine.transition(it.mode, AssistantMode.IDLE),
                errorMessage = null,
                errorType = null,
                canRetry = false
            )
        }
    }

    fun speakMessage(message: ChatMessage) {
        val prefs = preferences.value
        val msgLanguage = AppLanguage.fromCode(message.languageCode)
        textToSpeech.speak(
            text = message.text,
            language = msgLanguage,
            speechRate = prefs.speechRate,
            preferredVoiceName = prefs.selectedVoiceName,
            messageId = message.id
        )
    }

    fun testVoiceSample(language: AppLanguage, speechRate: Float, voiceName: String) {
        textToSpeech.speak(
            text = language.sampleTestPhrase,
            language = language,
            speechRate = speechRate,
            preferredVoiceName = voiceName,
            messageId = null
        )
    }

    fun stopSpeaking() {
        textToSpeech.stop()
        _uiState.update {
            val next = if (it.mode == AssistantMode.SPEAKING) AssistantMode.IDLE else it.mode
            it.copy(mode = next, isSpeaking = false, speakingText = "", speakingMessageId = null)
        }
    }

    fun clearTtsWarning() {
        textToSpeech.clearWarning()
    }

    fun startNewConversation() {
        stopSpeaking()
        _activeConversationId.value = null
        _uiState.update {
            it.copy(
                mode = AssistantMode.IDLE,
                submittedQuestion = "",
                partialTranscript = "",
                errorMessage = null,
                errorType = null,
                canRetry = false,
                lastFailedQuestion = null
            )
        }
    }

    fun openConversation(conversationId: Long) {
        _activeConversationId.value = conversationId
        _uiState.update {
            it.copy(
                mode = AssistantMode.IDLE,
                errorMessage = null,
                errorType = null
            )
        }
    }

    fun deleteConversation(conversationId: Long) {
        viewModelScope.launch {
            if (_activeConversationId.value == conversationId) {
                _activeConversationId.value = null
            }
            conversationRepository.deleteConversation(conversationId)
        }
    }

    fun deleteAllConversations() {
        viewModelScope.launch {
            _activeConversationId.value = null
            conversationRepository.deleteAllConversations()
        }
    }

    fun updateHistorySearchQuery(query: String) {
        _historySearchQuery.value = query
    }

    fun setPreferredLanguage(language: AppLanguage) {
        viewModelScope.launch {
            settingsRepository.setPreferredLanguage(language)
        }
    }

    fun setSpeechRate(rate: Float) {
        viewModelScope.launch {
            settingsRepository.setSpeechRate(rate)
        }
    }

    fun setSelectedVoiceName(voiceName: String) {
        viewModelScope.launch {
            settingsRepository.setSelectedVoiceName(voiceName)
        }
    }

    fun setAutoSpeakResponses(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAutoSpeakResponses(enabled)
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            settingsRepository.setThemeMode(mode)
        }
    }

    fun resetAllSettings() {
        viewModelScope.launch {
            settingsRepository.resetSettings()
        }
    }

    fun onAppPausedOrStopped() {
        if (_uiState.value.mode == AssistantMode.LISTENING) {
            cancelVoiceListening()
        }
        if (textToSpeech.state.value.isSpeaking) {
            stopSpeaking()
        }
    }

    override fun onCleared() {
        super.onCleared()
        activeRequestJob?.cancel()
        speechRecognizer.destroy()
        textToSpeech.shutdown()
    }

    class Factory(
        private val settingsRepository: SettingsRepository,
        private val conversationRepository: ConversationRepository,
        private val geminiRepository: GeminiRepository,
        private val speechRecognizer: NahiSpeechRecognizer,
        private val textToSpeech: NahiTextToSpeech
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(
                settingsRepository = settingsRepository,
                conversationRepository = conversationRepository,
                geminiRepository = geminiRepository,
                speechRecognizer = speechRecognizer,
                textToSpeech = textToSpeech
            ) as T
        }
    }
}
