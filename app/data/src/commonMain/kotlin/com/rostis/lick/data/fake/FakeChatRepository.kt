package com.rostis.lick.data.fake

import com.rostis.lick.data.ChatRepository
import com.rostis.lick.data.model.Chat
import com.rostis.lick.data.model.Message
import com.rostis.lick.data.model.MessageStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** Данные в памяти: два чата с парой сообщений. Время условное, просто растёт. */
class FakeChatRepository : ChatRepository {
    private var clock = 1_000L
    private var nextId = 0

    private val chats = MutableStateFlow(
        listOf(
            Chat(id = 1, title = "Алия", lastMessageText = null, lastMessageAt = null, unreadCount = 1),
            Chat(id = 2, title = "Команда Lick", lastMessageText = null, lastMessageAt = null, unreadCount = 0),
        )
    )
    private val messages = MutableStateFlow<List<Message>>(emptyList())

    init {
        addMessage(chatId = 1, senderId = 2, text = "Привет! Как дела?", status = MessageStatus.Sent)
        addMessage(chatId = 2, senderId = 3, text = "Каркас клиента готов", status = MessageStatus.Sent)
    }

    override fun observeChats(): Flow<List<Chat>> =
        chats.map { list -> list.sortedByDescending { it.lastMessageAt ?: 0 } }

    override fun observeMessages(chatId: Long): Flow<List<Message>> =
        messages.map { list -> list.filter { it.chatId == chatId } }

    override suspend fun sendText(chatId: Long, text: String) {
        addMessage(chatId, FakeAuthRepository.FAKE_ME_ID, text, MessageStatus.Sent)
    }

    private fun addMessage(chatId: Long, senderId: Long, text: String, status: MessageStatus) {
        val message = Message(
            localId = "fake-${nextId++}",
            chatId = chatId,
            senderId = senderId,
            text = text,
            createdAt = clock++,
            isMine = senderId == FakeAuthRepository.FAKE_ME_ID,
            status = status,
        )
        messages.update { it + message }
        chats.update { list ->
            list.map { if (it.id == chatId) it.copy(lastMessageText = text, lastMessageAt = message.createdAt) else it }
        }
    }
}
