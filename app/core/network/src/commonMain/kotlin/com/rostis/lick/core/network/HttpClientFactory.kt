package com.rostis.lick.core.network

import com.rostis.lick.protocol.LickJson
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json

/** Рабочий клиент: движок выбирается по платформе (OkHttp на Android/jvm, Darwin на iOS). */
fun createHttpClient(config: ServerConfig): HttpClient = HttpClient { lickDefaults(config) }

/** Тот же клиент с явным движком: в тестах сюда передаётся MockEngine. */
fun createHttpClient(config: ServerConfig, engine: HttpClientEngine): HttpClient =
    HttpClient(engine) { lickDefaults(config) }

private fun HttpClientConfig<*>.lickDefaults(config: ServerConfig) {
    expectSuccess = false
    install(ContentNegotiation) { json(LickJson) }
    defaultRequest {
        url(config.baseUrl)
        contentType(ContentType.Application.Json)
    }
}
