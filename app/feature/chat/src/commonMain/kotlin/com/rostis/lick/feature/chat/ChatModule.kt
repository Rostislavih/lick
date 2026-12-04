package com.rostis.lick.feature.chat

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val chatModule = module {
    viewModel { params -> ChatViewModel(chatId = params.get(), chatRepository = get()) }
}
