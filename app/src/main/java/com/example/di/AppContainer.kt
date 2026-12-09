package com.example.di

import android.content.Context
import com.example.data.local.NahiDatabase
import com.example.data.preferences.PreferencesDataStore
import com.example.data.repository.ConversationRepository
import com.example.data.repository.ConversationRepositoryImpl
import com.example.data.repository.SettingsRepository
import com.example.data.repository.SettingsRepositoryImpl
import com.example.network.gemini.GeminiApiService
import com.example.network.gemini.GeminiRepository
import com.example.network.gemini.GeminiRepositoryImpl
import com.example.speech.recognition.NahiSpeechRecognizer
import com.example.speech.synthesis.NahiTextToSpeech

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val database: NahiDatabase by lazy { NahiDatabase.getInstance(appContext) }
    private val dataStore: PreferencesDataStore by lazy { PreferencesDataStore(appContext) }
    private val geminiApiService: GeminiApiService by lazy { GeminiApiService.create() }

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepositoryImpl(dataStore)
    }

    val conversationRepository: ConversationRepository by lazy {
        ConversationRepositoryImpl(database.conversationDao())
    }

    val geminiRepository: GeminiRepository by lazy {
        GeminiRepositoryImpl(geminiApiService)
    }

    val speechRecognizer: NahiSpeechRecognizer by lazy {
        NahiSpeechRecognizer(appContext)
    }

    val textToSpeech: NahiTextToSpeech by lazy {
        NahiTextToSpeech(appContext)
    }
}
