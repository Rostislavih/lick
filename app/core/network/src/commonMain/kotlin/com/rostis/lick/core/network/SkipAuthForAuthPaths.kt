package com.rostis.lick.core.network

import com.rostis.lick.protocol.ApiPaths
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.plugins.auth.AuthCircuitBreaker
import io.ktor.http.encodedPath

/**
 * Запросы /api/auth/... (login, register, refresh) идут мимо плагина Auth:
 * без Authorization и без повтора/refresh на 401 (там 401 значит «неверный пароль»).
 * Ставить ДО install(Auth): onRequest плагинов выполняются в порядке установки.
 */
internal val SkipAuthForAuthPaths = createClientPlugin("SkipAuthForAuthPaths") {
    onRequest { request, _ ->
        if (request.url.encodedPath.startsWith(ApiPaths.AUTH_PREFIX)) {
            request.attributes.put(AuthCircuitBreaker, Unit)
        }
    }
}
