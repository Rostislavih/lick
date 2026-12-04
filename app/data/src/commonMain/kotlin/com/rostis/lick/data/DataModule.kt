package com.rostis.lick.data

import com.rostis.lick.data.fake.FakeAuthRepository
import com.rostis.lick.data.fake.FakeChatRepository
import org.koin.dsl.module

/** Пока фейки. В волне 2 здесь появятся реальные репозитории (сеть → БД). */
val dataModule = module {
    single<AuthRepository> { FakeAuthRepository() }
    single<ChatRepository> { FakeChatRepository() }
}
