package com.rostis.lick.di

import com.rostis.lick.core.database.databaseModule
import com.rostis.lick.core.network.ServerConfig
import com.rostis.lick.core.network.networkModule
import com.rostis.lick.data.dataModule
import com.rostis.lick.feature.auth.authModule
import com.rostis.lick.feature.chat.chatModule
import com.rostis.lick.feature.chatlist.chatListModule
import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module
import org.koin.mp.KoinPlatform

/** Адрес сервера по умолчанию для платформы (эмулятор Android ходит на хост через 10.0.2.2). */
internal expect fun defaultServerUrl(): String

val appModules = listOf(
    module { single { ServerConfig(defaultServerUrl()) } },
    networkModule,
    databaseModule,
    dataModule,
    authModule,
    chatListModule,
    chatModule,
)

/** Запускает Koin один раз; повторный вызов ничего не делает. */
fun initKoin(config: KoinAppDeclaration = {}) {
    if (KoinPlatform.getKoinOrNull() != null) return
    startKoin {
        config()
        modules(appModules)
    }
}
