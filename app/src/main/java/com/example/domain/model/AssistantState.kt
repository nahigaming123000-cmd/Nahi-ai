package com.example.domain.model

enum class AssistantMode {
    IDLE,
    LISTENING,
    PROCESSING,
    SPEAKING,
    ERROR
}

enum class AppLanguage(
    val code: String,
    val bcp47Tag: String,
    val nativeName: String,
    val englishName: String,
    val shortBadge: String,
    val sampleTestPhrase: String,
    val uiLocalized: Boolean
) {
    BENGALI(
        code = "bn",
        bcp47Tag = "bn-BD",
        nativeName = "বাংলা",
        englishName = "Bengali",
        shortBadge = "বাং",
        sampleTestPhrase = "হ্যালো, আমি নাহি এআই, আপনার ব্যক্তিগত ভয়েস অ্যাসিস্ট্যান্ট।",
        uiLocalized = true
    ),
    ENGLISH(
        code = "en",
        bcp47Tag = "en-US",
        nativeName = "English",
        englishName = "English",
        shortBadge = "EN",
        sampleTestPhrase = "Hello, I am NAHI AI, your personal voice assistant.",
        uiLocalized = true
    ),
    HINDI(
        code = "hi",
        bcp47Tag = "hi-IN",
        nativeName = "हिन्दी",
        englishName = "Hindi",
        shortBadge = "हिं",
        sampleTestPhrase = "नमस्ते, मैं नाही एआई हूँ, आपका व्यक्तिगत वॉइस असिस्टेंट।",
        uiLocalized = false
    ),
    ARABIC(
        code = "ar",
        bcp47Tag = "ar-SA",
        nativeName = "العربية",
        englishName = "Arabic",
        shortBadge = "عر",
        sampleTestPhrase = "مرحباً، أنا ناهي الذكاء الاصطناعي، مساعدك الصوتي الشخصي.",
        uiLocalized = false
    ),
    SPANISH(
        code = "es",
        bcp47Tag = "es-ES",
        nativeName = "Español",
        englishName = "Spanish",
        shortBadge = "ES",
        sampleTestPhrase = "Hola, soy NAHI AI, tu asistente de voz personal.",
        uiLocalized = false
    );

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ENGLISH
    }
}

enum class AppThemeMode(val label: String) {
    DARK("Dark (Default)"),
    LIGHT("Light"),
    SYSTEM("System")
}
