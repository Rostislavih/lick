package com.rostis.lick.core.network

import com.rostis.lick.protocol.LickJson
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json

/** Рабочий клиент: движок выбирается по платформе (OkHttp на Android/jvm, Darwin на iOS). */
fun createHttpClient(config: ServerConfig, tokens: TokenStorage): HttpClient =
    HttpClient { lickDefaults(config, tokens) }

/** Тот же клиент с явным движком: в тестах сюда передаётся MockEngine. */
fun createHttpClient(config: ServerConfig, tokens: TokenStorage, engine: HttpClientEngine): HttpClient =
    HttpClient(engine) { lickDefaults(config, tokens) }

private fun HttpClientConfig<*>.lickDefaults(config: ServerConfig, tokens: TokenStorage) {
    val refresher = TokenRefresher(tokens)
    expectSuccess = false
    install(ContentNegotiation) { json(LickJson) }
    install(SkipAuthForAuthPaths)   // до Auth: /api/auth/... плагин Auth не трогает
    install(Auth) {
        bearer {
            // Токен читается из TokenStorage перед каждым запросом, без кэша внутри Ktor:
            // после login/logout в хранилище сразу меняется и заголовок.
            cacheTokens = false
            loadTokens { tokens.read()?.let { BearerTokens(it.accessToken, it.refreshToken) } }
            sendWithoutRequest { true }   // токен ставим сразу, не дожидаясь 401
            // 401 на запрос с токеном → POST /api/auth/refresh → повтор исходного запроса
            refreshTokens { refresher.refresh(this) }
        }
    }
    defaultRequest {
        url(config.baseUrl)
        contentType(ContentType.Application.Json)
    }
}
