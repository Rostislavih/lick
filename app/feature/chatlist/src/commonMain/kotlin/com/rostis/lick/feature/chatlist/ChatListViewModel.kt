package com.rostis.lick.feature.chatlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rostis.lick.data.ChatRepository
import com.rostis.lick.data.model.Chat
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class ChatListUiState(
    val chats: List<Chat> = emptyList(),
    val isLoading: Boolean = true,
)

class ChatListViewModel(chatRepository: ChatRepository) : ViewModel() {
    val state: StateFlow<ChatListUiState> = chatRepository.observeChats()
        .map { ChatListUiState(chats = it, isLoading = false) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ChatListUiState())
}
