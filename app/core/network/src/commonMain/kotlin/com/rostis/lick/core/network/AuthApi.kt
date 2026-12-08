package com.rostis.lick.core.network

import com.rostis.lick.protocol.AuthTokens
import com.rostis.lick.protocol.LoginRequest
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody

/** Запросы /api/auth/... Обработка ошибок сервера (не 2xx) — следующий шаг. */
class AuthApi(private val client: HttpClient) {

    suspend fun login(request: LoginRequest): AuthTokens =
        client.post("/api/auth/login") { setBody(request) }.body()
}
