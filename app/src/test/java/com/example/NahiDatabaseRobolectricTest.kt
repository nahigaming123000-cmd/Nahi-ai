package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.NahiDatabase
import com.example.data.repository.ConversationRepositoryImpl
import com.example.domain.model.MessageRole
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NahiDatabaseRobolectricTest {

    private lateinit var db: NahiDatabase
    private lateinit var repository: ConversationRepositoryImpl

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, NahiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = ConversationRepositoryImpl(db.conversationDao())
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `create search and delete conversations including Bengali text`() = runTest {
        val conv1 = repository.createConversation("বাংলা সহায়তা", "bn")
        repository.addMessage(conv1, MessageRole.USER, "তুমি কেমন আছো?", "bn")
        repository.addMessage(conv1, MessageRole.ASSISTANT, "আমি ভালো আছি!", "bn", modelName = "gemini-2.5-flash")

        val conv2 = repository.createConversation("Kotlin Coroutines", "en")
        repository.addMessage(conv2, MessageRole.USER, "Explain StateFlow", "en")

        val all = repository.observeConversations().first()
        assertEquals(2, all.size)

        val msgs = repository.getMessagesSnapshot(conv1)
        assertEquals(2, msgs.size)
        assertEquals("তুমি কেমন আছো?", msgs[0].text)

        val searched = repository.observeConversations("Kotlin").first()
        assertEquals(1, searched.size)
        assertEquals(conv2, searched[0].id)

        repository.deleteConversation(conv1)
        assertEquals(1, repository.observeConversations().first().size)

        repository.deleteAllConversations()
        assertTrue(repository.observeConversations().first().isEmpty())
    }
}
