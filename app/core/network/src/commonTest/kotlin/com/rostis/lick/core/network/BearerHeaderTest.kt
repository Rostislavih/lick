package com.rostis.lick.core.network

import com.rostis.lick.protocol.AuthTokens
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondOk
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BearerHeaderTest {

    private val storage = InMemoryTokenStorage()
    private var sentAuthorization: String? = null

    private val client = createHttpClient(
        ServerConfig("http://localhost:8080"),
        storage,
        MockEngine { request ->
            sentAuthorization = request.headers[HttpHeaders.Authorization]
            respondOk()
        },
    )

    @Test
    fun addsAccessTokenToApiRequests() = runTest {
        storage.save(AuthTokens(accessToken = "acc-1", refreshToken = "ref-1", accessExpiresIn = 900))

        client.get("/api/me")

        assertEquals("Bearer acc-1", sentAuthorization)
    }

    @Test
    fun noTokenNoHeader() = runTest {
        client.get("/api/me")

        assertNull(sentAuthorization)
    }

    @Test
    fun authEndpointsGoWithoutToken() = runTest {
        storage.save(AuthTokens(accessToken = "acc-1", refreshToken = "ref-1", accessExpiresIn = 900))

        client.post("/api/auth/login")

        assertNull(sentAuthorization)
    }

    @Test
    fun newTokenIsUsedRightAway() = runTest {
        storage.save(AuthTokens(accessToken = "acc-1", refreshToken = "ref-1", accessExpiresIn = 900))
        client.get("/api/me")

        storage.save(AuthTokens(accessToken = "acc-2", refreshToken = "ref-2", accessExpiresIn = 900))
        client.get("/api/me")

        assertEquals("Bearer acc-2", sentAuthorization)   // кэша нет: взят новый токен
    }
}
