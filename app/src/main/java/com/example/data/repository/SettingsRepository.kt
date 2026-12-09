package com.example.data.repository

import com.example.data.preferences.PreferencesDataStore
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppThemeMode
import com.example.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val preferences: Flow<UserPreferences>
    suspend fun setWelcomeSeen(seen: Boolean)
    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun saveApiKey(apiKey: String, validated: Boolean)
    suspend fun deleteApiKey()
    suspend fun setPreferredLanguage(language: AppLanguage)
    suspend fun setSpeechRate(rate: Float)
    suspend fun setSelectedVoiceName(voiceName: String)
    suspend fun setAutoSpeakResponses(enabled: Boolean)
    suspend fun setThemeMode(mode: AppThemeMode)
    suspend fun resetSettings()
}

class SettingsRepositoryImpl(
    private val dataStore: PreferencesDataStore
) : SettingsRepository {
    override val preferences: Flow<UserPreferences> = dataStore.preferencesFlow

    override suspend fun setWelcomeSeen(seen: Boolean) = dataStore.setWelcomeSeen(seen)

    override suspend fun setOnboardingCompleted(completed: Boolean) =
        dataStore.setOnboardingCompleted(completed)

    override suspend fun saveApiKey(apiKey: String, validated: Boolean) =
        dataStore.saveApiKey(apiKey, validated)

    override suspend fun deleteApiKey() = dataStore.deleteApiKey()

    override suspend fun setPreferredLanguage(language: AppLanguage) =
        dataStore.setPreferredLanguage(language)

    override suspend fun setSpeechRate(rate: Float) = dataStore.setSpeechRate(rate)

    override suspend fun setSelectedVoiceName(voiceName: String) =
        dataStore.setSelectedVoiceName(voiceName)

    override suspend fun setAutoSpeakResponses(enabled: Boolean) =
        dataStore.setAutoSpeakResponses(enabled)

    override suspend fun setThemeMode(mode: AppThemeMode) = dataStore.setThemeMode(mode)

    override suspend fun resetSettings() = dataStore.resetUserPreferences(keepApiKey = true)
}
