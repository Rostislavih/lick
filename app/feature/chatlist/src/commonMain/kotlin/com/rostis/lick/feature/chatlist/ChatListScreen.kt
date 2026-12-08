package com.rostis.lick.feature.chatlist

import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rostis.lick.feature.chatlist.resources.Res
import com.rostis.lick.feature.chatlist.resources.chatlist_no_messages
import com.rostis.lick.feature.chatlist.resources.chatlist_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatListScreen(
    onChatClick: (chatId: Long) -> Unit,
    viewModel: ChatListViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(Res.string.chatlist_title)) }) }) { padding ->
        LazyColumn(contentPadding = padding) {
            items(state.chats, key = { it.id }) { chat ->
                ListItem(
                    headlineContent = { Text(chat.title) },
                    supportingContent = { Text(chat.lastMessageText ?: stringResource(Res.string.chatlist_no_messages), maxLines = 1) },
                    trailingContent = { if (chat.unreadCount > 0) Text(chat.unreadCount.toString()) },
                    modifier = Modifier.clickable { onChatClick(chat.id) },
                )
                HorizontalDivider()
            }
        }
    }
}
