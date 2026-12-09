package com.example.speech.synthesis

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.example.domain.model.AppLanguage
import com.example.domain.model.DeviceVoiceOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import java.util.UUID

data class TtsState(
    val isReady: Boolean = false,
    val initFailed: Boolean = false,
    val isSpeaking: Boolean = false,
    val speakingText: String = "",
    val speakingMessageId: Long? = null,
    val availableVoices: List<DeviceVoiceOption> = emptyList(),
    val warningMessage: String? = null
)

class NahiTextToSpeech(context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var deviceVoicesRaw: List<Voice> = emptyList()
    private var activeUtteranceGroupId: String? = null
    private var pendingChunksRemaining: Int = 0

    private val _state = MutableStateFlow(TtsState())
    val state: StateFlow<TtsState> = _state.asStateFlow()

    init {
        try {
            tts = TextToSpeech(context.applicationContext, this)
        } catch (_: Exception) {
            _state.update {
                it.copy(
                    isReady = false,
                    initFailed = true,
                    warningMessage = "Text-to-Speech engine could not be initialized on this device."
                )
            }
        }
    }

    override fun onInit(status: Int) {
        val engine = tts
        if (status != TextToSpeech.SUCCESS || engine == null) {
            _state.update {
                it.copy(
                    isReady = false,
                    initFailed = true,
                    warningMessage = "Text-to-Speech is unavailable on this device."
                )
            }
            return
        }

        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                if (utteranceId?.startsWith(activeUtteranceGroupId ?: "__none__") == true) {
                    _state.update { it.copy(isSpeaking = true) }
                }
            }

            override fun onDone(utteranceId: String?) {
                if (utteranceId?.startsWith(activeUtteranceGroupId ?: "__none__") == true) {
                    pendingChunksRemaining = (pendingChunksRemaining - 1).coerceAtLeast(0)
                    if (pendingChunksRemaining == 0) {
                        _state.update {
                            it.copy(
                                isSpeaking = false,
                                speakingText = "",
                                speakingMessageId = null
                            )
                        }
                    }
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                handleUtteranceError()
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                handleUtteranceError()
            }

            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                _state.update {
                    it.copy(
                        isSpeaking = false,
                        speakingText = "",
                        speakingMessageId = null
                    )
                }
            }
        })

        refreshAvailableVoices()
    }

    private fun handleUtteranceError() {
        pendingChunksRemaining = 0
        _state.update {
            it.copy(
                isSpeaking = false,
                speakingText = "",
                speakingMessageId = null,
                warningMessage = "Speech playback failed for the selected voice or language."
            )
        }
    }

    fun refreshAvailableVoices() {
        val engine = tts ?: return
        val voices = try {
            engine.voices?.toList().orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
        deviceVoicesRaw = voices

        val options = voices
            .filter { it.locale != null }
            .sortedWith(compareBy({ it.locale.language }, { it.name }))
            .map { voice ->
                val locale = voice.locale
                val langName = locale.getDisplayLanguage(Locale.ENGLISH).ifBlank { locale.language }
                val country = locale.getDisplayCountry(Locale.ENGLISH)
                val fullLocaleLabel = if (country.isNotBlank()) "$langName ($country)" else langName
                DeviceVoiceOption(
                    name = voice.name,
                    displayName = formatVoiceLabel(voice),
                    localeTag = locale.toLanguageTag(),
                    languageDisplay = fullLocaleLabel,
                    requiresNetwork = voice.isNetworkConnectionRequired
                )
            }

        _state.update {
            it.copy(
                isReady = true,
                initFailed = false,
                availableVoices = options
            )
        }
    }

    fun speak(
        text: String,
        language: AppLanguage,
        speechRate: Float,
        preferredVoiceName: String,
        messageId: Long? = null
    ): Boolean {
        val engine = tts
        if (engine == null || !_state.value.isReady) {
            _state.update {
                it.copy(warningMessage = "Text-to-Speech is not ready on this device.")
            }
            return false
        }

        val cleanedText = cleanForSpeech(text)
        if (cleanedText.isBlank()) return false

        val desiredLocale = Locale.forLanguageTag(language.bcp47Tag)
        var warning: String? = null

        val chosenVoice = if (preferredVoiceName.isNotBlank()) {
            deviceVoicesRaw.firstOrNull { it.name == preferredVoiceName }
        } else {
            null
        }

        if (chosenVoice != null) {
            engine.voice = chosenVoice
        } else {
            val langResult = engine.setLanguage(desiredLocale)
            if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                // Fall back to language-only locale or English
                val langOnly = Locale(language.code)
                val fallbackRes = engine.setLanguage(langOnly)
                if (fallbackRes == TextToSpeech.LANG_MISSING_DATA || fallbackRes == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.setLanguage(Locale.US)
                    warning = "${language.englishName} voice data is not installed on this device. Falling back to default voice."
                }
            }
        }

        engine.setSpeechRate(speechRate.coerceIn(0.5f, 1.8f))

        val maxLen = TextToSpeech.getMaxSpeechInputLength().coerceAtMost(3500)
        val chunks = splitTextIntoChunks(cleanedText, maxLen)
        val groupId = UUID.randomUUID().toString()
        activeUtteranceGroupId = groupId
        pendingChunksRemaining = chunks.size

        _state.update {
            it.copy(
                isSpeaking = true,
                speakingText = text,
                speakingMessageId = messageId,
                warningMessage = warning
            )
        }

        chunks.forEachIndexed { index, chunk ->
            val queueMode = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val utteranceId = "${groupId}_$index"
            val result = engine.speak(chunk, queueMode, null, utteranceId)
            if (result == TextToSpeech.ERROR) {
                handleUtteranceError()
                return false
            }
        }

        return true
    }

    fun stop() {
        activeUtteranceGroupId = null
        pendingChunksRemaining = 0
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        _state.update {
            it.copy(
                isSpeaking = false,
                speakingText = "",
                speakingMessageId = null
            )
        }
    }

    fun clearWarning() {
        _state.update { it.copy(warningMessage = null) }
    }

    fun shutdown() {
        stop()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        } finally {
            tts = null
        }
    }

    private fun cleanForSpeech(raw: String): String {
        return raw
            .replace(Regex("```[\\s\\S]*?```"), " Code snippet omitted from speech. ")
            .replace("`", "")
            .replace("**", "")
            .replace("__", "")
            .replace(Regex("^#{1,6}\\s*", RegexOption.MULTILINE), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun splitTextIntoChunks(text: String, maxChunkSize: Int): List<String> {
        if (text.length <= maxChunkSize) return listOf(text)
        val result = mutableListOf<String>()
        var start = 0
        while (start < text.length) {
            var end = (start + maxChunkSize).coerceAtMost(text.length)
            if (end < text.length) {
                val lastPeriod = text.lastIndexOf('.', end)
                val lastSpace = text.lastIndexOf(' ', end)
                end = when {
                    lastPeriod > start + maxChunkSize / 2 -> lastPeriod + 1
                    lastSpace > start + maxChunkSize / 2 -> lastSpace + 1
                    else -> end
                }
            }
            result.add(text.substring(start, end).trim())
            start = end
        }
        return result.filter { it.isNotBlank() }
    }

    private fun formatVoiceLabel(voice: Voice): String {
        val locale = voice.locale
        val lang = locale.getDisplayLanguage(Locale.ENGLISH).ifBlank { locale.language }
        val region = locale.country.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""
        val quality = if (voice.quality >= Voice.QUALITY_HIGH) "High" else "Standard"
        val shortId = voice.name.substringAfterLast("-").take(14)
        return "$lang$region • $shortId • $quality"
    }
}
