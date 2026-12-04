package com.rostis.lick.feature.chatlist

import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val chatListModule = module {
    viewModelOf(::ChatListViewModel)
}
