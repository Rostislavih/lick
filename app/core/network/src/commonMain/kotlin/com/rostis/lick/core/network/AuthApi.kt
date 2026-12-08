package com.rostis.lick.core.network

import com.rostis.lick.protocol.ApiPaths
import com.rostis.lick.protocol.AuthTokens
import com.rostis.lick.protocol.LoginRequest
import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody

/** Запросы /api/auth/... */
class AuthApi(private val client: HttpClient) {

    suspend fun login(request: LoginRequest): ApiResult<AuthTokens> =
        apiCall { client.post(ApiPaths.LOGIN) { setBody(request) } }
}
