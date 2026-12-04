package com.rostis.lick.core.network

import com.rostis.lick.protocol.LickJson
import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.serialization.kotlinx.json.json

/**
 * Общий HttpClient. Токен в заголовке и refresh при 401 добавит волна 1A.
 */
fun createHttpClient(config: ServerConfig): HttpClient = HttpClient {
    expectSuccess = false
    install(ContentNegotiation) { json(LickJson) }
    defaultRequest { url(config.baseUrl) }
}
