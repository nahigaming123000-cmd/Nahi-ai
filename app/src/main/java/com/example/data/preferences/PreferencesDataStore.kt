package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppThemeMode
import com.example.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "nahi_preferences")

class PreferencesDataStore(private val context: Context) {

    private object Keys {
        val HAS_SEEN_WELCOME = booleanPreferencesKey("has_seen_welcome")
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        val API_KEY = stringPreferencesKey("gemini_api_key")
        val IS_API_KEY_VALIDATED = booleanPreferencesKey("is_api_key_validated")
        val PREFERRED_LANGUAGE = stringPreferencesKey("preferred_language")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val SELECTED_VOICE_NAME = stringPreferencesKey("selected_voice_name")
        val AUTO_SPEAK_RESPONSES = booleanPreferencesKey("auto_speak_responses")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val themeName = prefs[Keys.THEME_MODE] ?: AppThemeMode.DARK.name
            val themeMode = runCatching { AppThemeMode.valueOf(themeName) }.getOrDefault(AppThemeMode.DARK)

            UserPreferences(
                hasSeenWelcome = prefs[Keys.HAS_SEEN_WELCOME] ?: false,
                hasCompletedOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false,
                apiKey = prefs[Keys.API_KEY] ?: "",
                isApiKeyValidated = prefs[Keys.IS_API_KEY_VALIDATED] ?: false,
                preferredLanguage = AppLanguage.fromCode(prefs[Keys.PREFERRED_LANGUAGE]),
                speechRate = (prefs[Keys.SPEECH_RATE] ?: 1.0f).coerceIn(0.5f, 1.8f),
                selectedVoiceName = prefs[Keys.SELECTED_VOICE_NAME] ?: "",
                autoSpeakResponses = prefs[Keys.AUTO_SPEAK_RESPONSES] ?: true,
                themeMode = themeMode
            )
        }

    suspend fun setWelcomeSeen(seen: Boolean) {
        context.dataStore.edit { it[Keys.HAS_SEEN_WELCOME] = seen }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit {
            it[Keys.HAS_COMPLETED_ONBOARDING] = completed
            if (completed) it[Keys.HAS_SEEN_WELCOME] = true
        }
    }

    suspend fun saveApiKey(apiKey: String, validated: Boolean) {
        context.dataStore.edit {
            it[Keys.API_KEY] = apiKey.trim()
            it[Keys.IS_API_KEY_VALIDATED] = validated
        }
    }

    suspend fun deleteApiKey() {
        context.dataStore.edit {
            it.remove(Keys.API_KEY)
            it[Keys.IS_API_KEY_VALIDATED] = false
        }
    }

    suspend fun setPreferredLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.PREFERRED_LANGUAGE] = language.code }
    }

    suspend fun setSpeechRate(rate: Float) {
        context.dataStore.edit { it[Keys.SPEECH_RATE] = rate.coerceIn(0.5f, 1.8f) }
    }

    suspend fun setSelectedVoiceName(voiceName: String) {
        context.dataStore.edit { it[Keys.SELECTED_VOICE_NAME] = voiceName }
    }

    suspend fun setAutoSpeakResponses(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_SPEAK_RESPONSES] = enabled }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun resetUserPreferences(keepApiKey: Boolean = true) {
        context.dataStore.edit { prefs ->
            val currentKey = prefs[Keys.API_KEY]
            val currentValidated = prefs[Keys.IS_API_KEY_VALIDATED]
            prefs.clear()
            prefs[Keys.HAS_SEEN_WELCOME] = true
            prefs[Keys.HAS_COMPLETED_ONBOARDING] = true
            if (keepApiKey && !currentKey.isNullOrBlank()) {
                prefs[Keys.API_KEY] = currentKey
                prefs[Keys.IS_API_KEY_VALIDATED] = currentValidated ?: false
            }
        }
    }
}
