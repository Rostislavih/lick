package com.rostis.lick.core.network

import org.koin.dsl.module

/** ServerConfig приходит из :app:shared (у каждой платформы свой адрес). */
val networkModule = module {
    single<TokenStorage> { InMemoryTokenStorage() }
    single { createHttpClient(get(), get()) }
    single { AuthApi(get()) }
}
