package com.example.domain.model

enum class MessageRole {
    USER,
    ASSISTANT
}

data class ChatMessage(
    val id: Long = 0L,
    val conversationId: Long,
    val role: MessageRole,
    val text: String,
    val timestamp: Long,
    val languageCode: String,
    val isError: Boolean = false,
    val modelName: String? = null
)

data class ConversationSummary(
    val id: Long,
    val title: String,
    val preview: String,
    val languageCode: String,
    val updatedAt: Long,
    val messageCount: Int
)
