package com.rostis.lick.di

import com.rostis.lick.data.AuthRepository
import com.rostis.lick.data.ChatRepository
import org.koin.dsl.koinApplication
import kotlin.test.Test
import kotlin.test.assertNotNull

/** Граф Koin собирается: репозитории и драйвер БД находятся. На jvm, т.к. Android-драйверу нужен Context. */
class KoinGraphTest {
    @Test
    fun repositoriesResolve() {
        val koin = koinApplication { modules(appModules) }.koin
        assertNotNull(koin.get<AuthRepository>())
        assertNotNull(koin.get<ChatRepository>())
        koin.close()
    }
}
