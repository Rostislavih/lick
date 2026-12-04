package com.rostis.lick.feature.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rostis.lick.data.ChatRepository
import com.rostis.lick.data.model.Message
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class ChatUiState(
    val messages: List<Message> = emptyList(),
)

/** Каркас: только показ ленты. Поле ввода и отправка — волна 1C. */
class ChatViewModel(
    val chatId: Long,
    chatRepository: ChatRepository,
) : ViewModel() {
    val state: StateFlow<ChatUiState> = chatRepository.observeMessages(chatId)
        .map { ChatUiState(messages = it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ChatUiState())
}
