package com.example.domain.model

data class UserPreferences(
    val hasSeenWelcome: Boolean = false,
    val hasCompletedOnboarding: Boolean = false,
    val apiKey: String = "",
    val isApiKeyValidated: Boolean = false,
    val preferredLanguage: AppLanguage = AppLanguage.ENGLISH,
    val speechRate: Float = 1.0f,
    val selectedVoiceName: String = "",
    val autoSpeakResponses: Boolean = true,
    val themeMode: AppThemeMode = AppThemeMode.DARK
)

enum class GeminiErrorType {
    MISSING_KEY,
    INVALID_KEY,
    NETWORK_UNAVAILABLE,
    QUOTA_EXCEEDED,
    PERMISSION_OR_CONFIG,
    UNSUPPORTED_MODEL,
    SERVER_ERROR,
    EMPTY_OR_BLOCKED,
    CANCELLED,
    UNKNOWN
}

sealed class GeminiResult {
    data class Success(
        val text: String,
        val modelUsed: String
    ) : GeminiResult()

    data class Error(
        val type: GeminiErrorType,
        val userMessage: String
    ) : GeminiResult()
}

data class DeviceVoiceOption(
    val name: String,
    val displayName: String,
    val localeTag: String,
    val languageDisplay: String,
    val requiresNetwork: Boolean
)
