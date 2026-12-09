package com.example.speech.recognition

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.example.domain.model.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface SpeechRecognitionEvent {
    data object Idle : SpeechRecognitionEvent
    data object Ready : SpeechRecognitionEvent
    data class Partial(val text: String) : SpeechRecognitionEvent
    data class FinalResult(val text: String) : SpeechRecognitionEvent
    data class Error(
        val message: String,
        val isServiceUnavailable: Boolean = false,
        val isPermissionError: Boolean = false
    ) : SpeechRecognitionEvent
}

class NahiSpeechRecognizer(private val context: Context) {

    private var recognizer: SpeechRecognizer? = null
    private var isListeningActive = false
    private var hasDeliveredTerminalEvent = false
    private var userCancelled = false

    private val _rmsNormalized = MutableStateFlow(0f)
    val rmsNormalized: StateFlow<Float> = _rmsNormalized.asStateFlow()

    private val _events = MutableStateFlow<SpeechRecognitionEvent>(SpeechRecognitionEvent.Idle)
    val events: StateFlow<SpeechRecognitionEvent> = _events.asStateFlow()

    fun isAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    fun startListening(language: AppLanguage) {
        if (!isAvailable()) {
            _events.value = SpeechRecognitionEvent.Error(
                message = "Speech recognition service is not available on this device. You can use text input instead.",
                isServiceUnavailable = true
            )
            return
        }

        // Prevent multiple active recognizers
        cleanupRecognizer()

        userCancelled = false
        hasDeliveredTerminalEvent = false
        _rmsNormalized.value = 0f

        val instance = try {
            SpeechRecognizer.createSpeechRecognizer(context)
        } catch (_: Exception) {
            _events.value = SpeechRecognitionEvent.Error(
                message = "Could not initialize speech recognizer on this device.",
                isServiceUnavailable = true
            )
            return
        }

        recognizer = instance
        instance.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListeningActive = true
                _events.value = SpeechRecognitionEvent.Ready
            }

            override fun onBeginningOfSpeech() {
                isListeningActive = true
            }

            override fun onRmsChanged(rmsdB: Float) {
                // SpeechRecognizer rmsdB typically ranges from -2f to ~10f
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                _rmsNormalized.value = normalized
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                isListeningActive = false
                _rmsNormalized.value = 0f
            }

            override fun onError(error: Int) {
                isListeningActive = false
                _rmsNormalized.value = 0f
                if (userCancelled || hasDeliveredTerminalEvent) {
                    return
                }
                hasDeliveredTerminalEvent = true
                val (msg, permError) = mapErrorCode(error)
                _events.value = SpeechRecognitionEvent.Error(
                    message = msg,
                    isPermissionError = permError
                )
            }

            override fun onResults(results: Bundle?) {
                isListeningActive = false
                _rmsNormalized.value = 0f
                if (userCancelled || hasDeliveredTerminalEvent) return
                hasDeliveredTerminalEvent = true

                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val best = matches?.firstOrNull()?.trim().orEmpty()
                if (best.isBlank()) {
                    _events.value = SpeechRecognitionEvent.Error(
                        message = "No speech was recognized. Please try speaking again."
                    )
                } else {
                    _events.value = SpeechRecognitionEvent.FinalResult(best)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                if (userCancelled || hasDeliveredTerminalEvent) return
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                if (!partial.isNullOrBlank()) {
                    _events.value = SpeechRecognitionEvent.Partial(partial)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.bcp47Tag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language.bcp47Tag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        }

        try {
            _events.value = SpeechRecognitionEvent.Ready
            instance.startListening(intent)
        } catch (_: SecurityException) {
            cleanupRecognizer()
            _events.value = SpeechRecognitionEvent.Error(
                message = "Microphone permission is required for voice recognition.",
                isPermissionError = true
            )
        } catch (_: Exception) {
            cleanupRecognizer()
            _events.value = SpeechRecognitionEvent.Error(
                message = "Failed to start speech recognition. Please try again or use text mode."
            )
        }
    }

    fun stopListening() {
        if (isListeningActive) {
            try {
                recognizer?.stopListening()
            } catch (_: Exception) {
            }
        }
    }

    fun cancelListening() {
        userCancelled = true
        isListeningActive = false
        _rmsNormalized.value = 0f
        try {
            recognizer?.cancel()
        } catch (_: Exception) {
        }
        cleanupRecognizer()
        _events.value = SpeechRecognitionEvent.Idle
    }

    fun resetEvents() {
        _events.value = SpeechRecognitionEvent.Idle
    }

    fun destroy() {
        cancelListening()
    }

    private fun cleanupRecognizer() {
        try {
            recognizer?.destroy()
        } catch (_: Exception) {
        } finally {
            recognizer = null
            isListeningActive = false
        }
    }

    private fun mapErrorCode(error: Int): Pair<String, Boolean> {
        return when (error) {
            SpeechRecognizer.ERROR_AUDIO ->
                "Audio recording error. Check if another app is using the microphone." to false
            SpeechRecognizer.ERROR_CLIENT ->
                "Speech recognition was cancelled." to false
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                "Microphone permission is required to listen to your voice." to true
            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                "Speech recognition network error. Check your internet connection." to false
            SpeechRecognizer.ERROR_NO_MATCH ->
                "Didn't catch that. Please speak clearly and try again." to false
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                "Speech recognizer is busy. Please wait a moment and try again." to false
            SpeechRecognizer.ERROR_SERVER ->
                "Speech recognition service encountered a server error." to false
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                "No speech detected before timeout. Tap the microphone to try again." to false
            else ->
                "Speech recognition error (code $error). Try again or switch to text input." to false
        }
    }
}
