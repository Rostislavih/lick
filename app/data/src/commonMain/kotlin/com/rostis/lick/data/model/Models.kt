package com.rostis.lick.data.model

/** Модели для UI. Это не DTO: DTO протокола лежат только в :core. */

data class User(
    val id: Long,
    val username: String,
    val displayName: String,
)

sealed interface Session {
    /** Ещё не прочитали токены с диска. */
    data object Unknown : Session
    data object LoggedOut : Session
    data class LoggedIn(val user: User) : Session
}

data class Chat(
    val id: Long,
    val title: String,
    val lastMessageText: String?,
    val lastMessageAt: Long?,
    val unreadCount: Int,
)

data class Message(
    /** clientMessageId: есть с момента создания, ещё до ответа сервера. */
    val localId: String,
    val chatId: Long,
    val senderId: Long,
    val text: String,
    val createdAt: Long,
    val isMine: Boolean,
    val status: MessageStatus,
)

enum class MessageStatus { Sending, Sent, Failed }
