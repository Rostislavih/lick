package com.rostis.lick

import kotlinx.serialization.Serializable

@Serializable
data object AuthRoute

@Serializable
data object ChatListRoute

@Serializable
data class ChatRoute(val chatId: Long)
