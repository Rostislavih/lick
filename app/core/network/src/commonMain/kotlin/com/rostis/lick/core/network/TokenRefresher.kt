package com.rostis.lick.core.network

import com.rostis.lick.protocol.ApiPaths
import com.rostis.lick.protocol.AuthTokens
import com.rostis.lick.protocol.RefreshRequest
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.RefreshTokensParams
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Обновляет токены, когда сервер ответил 401 на запрос с access-токеном.
 * Возвращает новые токены (плагин Auth повторит исходный запрос) или null (вернётся исходный 401).
 */
internal class TokenRefresher(private val storage: TokenStorage) {

    // Несколько запросов могут получить 401 одновременно. refresh-токен одноразовый (сервер его ротирует),
    // поэтому на сервер идёт только первый, остальные ждут и берут уже сохранённые токены.
    private val mutex = Mutex()

    suspend fun refresh(params: RefreshTokensParams): BearerTokens? = mutex.withLock {
        val failed = params.response.call.request
        val current = storage.read() ?: return null
        val sentAccess = failed.headers[HttpHeaders.Authorization]?.removePrefix("Bearer ")
        // Пока этот запрос ждал mutex, другой уже обновил токены: повторяем с ними
        if (sentAccess != current.accessToken) return current.toBearer()

        val result = apiCall<AuthTokens> {
            params.client.post(ApiPaths.REFRESH) {
                with(params) { markAsRefreshTokenRequest() }   // плагин Auth не трогает этот запрос
                setBody(RefreshRequest(current.refreshToken))
            }
        }
        when (result) {
            is ApiResult.Success -> {
                storage.save(result.value)
                result.value.toBearer()
            }
            is ApiResult.HttpError -> {
                // refresh-токен отозван или истёк: сессия закончилась, нужен повторный вход
                if (result.status == HttpStatusCode.Unauthorized.value) storage.clear()
                null
            }
            is ApiResult.NetworkError -> null   // токены не трогаем: сеть вернётся — refresh повторится
        }
    }
}

private fun AuthTokens.toBearer() = BearerTokens(accessToken, refreshToken)
