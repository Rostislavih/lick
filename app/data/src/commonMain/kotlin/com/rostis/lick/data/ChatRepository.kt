package com.rostis.lick.data

import com.rostis.lick.data.model.Chat
import com.rostis.lick.data.model.Message
import kotlinx.coroutines.flow.Flow

/** UI только наблюдает Flow (из локальной БД) и вызывает команды. */
interface ChatRepository {
    fun observeChats(): Flow<List<Chat>>
    fun observeMessages(chatId: Long): Flow<List<Message>>
    suspend fun sendText(chatId: Long, text: String)
}
