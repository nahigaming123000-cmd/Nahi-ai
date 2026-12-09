package com.example.data.repository

import com.example.data.local.ConversationDao
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageEntity
import com.example.domain.model.ChatMessage
import com.example.domain.model.ConversationSummary
import com.example.domain.model.MessageRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface ConversationRepository {
    fun observeConversations(query: String = ""): Flow<List<ConversationSummary>>
    fun observeMessages(conversationId: Long): Flow<List<ChatMessage>>
    suspend fun getMessagesSnapshot(conversationId: Long): List<ChatMessage>
    suspend fun createConversation(title: String, languageCode: String): Long
    suspend fun addMessage(
        conversationId: Long,
        role: MessageRole,
        text: String,
        languageCode: String,
        isError: Boolean = false,
        modelName: String? = null
    ): Long
    suspend fun deleteConversation(conversationId: Long)
    suspend fun deleteAllConversations()
}

class ConversationRepositoryImpl(
    private val dao: ConversationDao
) : ConversationRepository {

    override fun observeConversations(query: String): Flow<List<ConversationSummary>> {
        val source = if (query.isBlank()) {
            dao.getAllConversations()
        } else {
            dao.searchConversations(query.trim())
        }
        return source.map { list ->
            list.map { entity ->
                ConversationSummary(
                    id = entity.id,
                    title = entity.title,
                    preview = entity.preview,
                    languageCode = entity.languageCode,
                    updatedAt = entity.updatedAt,
                    messageCount = entity.messageCount
                )
            }
        }
    }

    override fun observeMessages(conversationId: Long): Flow<List<ChatMessage>> {
        return dao.getMessagesForConversation(conversationId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getMessagesSnapshot(conversationId: Long): List<ChatMessage> {
        return dao.getMessagesSnapshot(conversationId).map { it.toDomain() }
    }

    override suspend fun createConversation(title: String, languageCode: String): Long {
        val now = System.currentTimeMillis()
        val cleanTitle = title.trim().take(72).ifBlank { "New Conversation" }
        return dao.insertConversation(
            ConversationEntity(
                title = cleanTitle,
                preview = cleanTitle,
                languageCode = languageCode,
                createdAt = now,
                updatedAt = now,
                messageCount = 0
            )
        )
    }

    override suspend fun addMessage(
        conversationId: Long,
        role: MessageRole,
        text: String,
        languageCode: String,
        isError: Boolean,
        modelName: String?
    ): Long {
        val now = System.currentTimeMillis()
        val messageId = dao.insertMessage(
            MessageEntity(
                conversationId = conversationId,
                role = role.name,
                text = text,
                timestamp = now,
                languageCode = languageCode,
                isError = isError,
                modelName = modelName
            )
        )

        val existing = dao.getConversationById(conversationId)
        if (existing != null) {
            val updatedTitle = if (
                existing.messageCount == 0 &&
                role == MessageRole.USER &&
                existing.title == "New Conversation"
            ) {
                text.trim().take(72).ifBlank { existing.title }
            } else {
                existing.title
            }
            dao.updateConversation(
                existing.copy(
                    title = updatedTitle,
                    preview = text.trim().replace("\n", " ").take(110),
                    languageCode = languageCode,
                    updatedAt = now,
                    messageCount = existing.messageCount + 1
                )
            )
        }

        return messageId
    }

    override suspend fun deleteConversation(conversationId: Long) {
        dao.deleteConversationById(conversationId)
    }

    override suspend fun deleteAllConversations() {
        dao.deleteAllConversations()
    }

    private fun MessageEntity.toDomain(): ChatMessage {
        val parsedRole = runCatching { MessageRole.valueOf(role) }.getOrDefault(MessageRole.USER)
        return ChatMessage(
            id = id,
            conversationId = conversationId,
            role = parsedRole,
            text = text,
            timestamp = timestamp,
            languageCode = languageCode,
            isError = isError,
            modelName = modelName
        )
    }
}
