package com.rostis.lick.core.network

import com.rostis.lick.protocol.AuthTokens
import com.rostis.lick.protocol.LickJson
import com.rostis.lick.protocol.RefreshRequest
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondOk
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TokenRefreshTest {

    private val old = AuthTokens(accessToken = "acc-old", refreshToken = "ref-old", accessExpiresIn = 900)
    private val new = AuthTokens(accessToken = "acc-new", refreshToken = "ref-new", accessExpiresIn = 900)

    private val storage = InMemoryTokenStorage()
    private val requests = mutableListOf<String>()   // "GET /api/me Bearer acc-old", "POST /api/auth/refresh ref-old", ...

    /** Сервер: /api/me пускает только с acc-new, /api/auth/refresh отвечает тем, что вернёт onRefresh. */
    private fun client(onRefresh: MockRequestHandleScope.(HttpRequestData) -> HttpResponseData = { respondTokens(new) }) =
        createHttpClient(ServerConfig("http://localhost:8080"), storage, MockEngine { request ->
            val path = request.url.encodedPath
            when (path) {
                "/api/auth/refresh" -> {
                    val body = LickJson.decodeFromString<RefreshRequest>((request.body as TextContent).text)
                    requests += "POST $path ${body.refreshToken}"
                    onRefresh(request)
                }
                else -> {
                    val auth = request.headers[HttpHeaders.Authorization]
                    requests += "${request.method.value} $path $auth"
                    if (path == "/api/me" && auth == "Bearer acc-new") respondOk() else respond("", HttpStatusCode.Unauthorized)
                }
            }
        })

    private fun MockRequestHandleScope.respondTokens(tokens: AuthTokens) =
        respond(LickJson.encodeToString(tokens), HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))

    @Test
    fun expiredAccessTokenIsRefreshedAndRequestRepeated() = runTest {
        storage.save(old)

        val response = client().get("/api/me")

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals(
            listOf("GET /api/me Bearer acc-old", "POST /api/auth/refresh ref-old", "GET /api/me Bearer acc-new"),
            requests,
        )
        assertEquals(new, storage.read())
    }

    @Test
    fun revokedRefreshTokenClearsSession() = runTest {
        storage.save(old)

        val response = client(onRefresh = { respond("""{"code":"invalid_refresh_token"}""", HttpStatusCode.Unauthorized) })
            .get("/api/me")

        assertEquals(HttpStatusCode.Unauthorized, response.status)
        assertNull(storage.read())
    }

    @Test
    fun networkErrorDuringRefreshKeepsTokens() = runTest {
        storage.save(old)

        val response = client(onRefresh = { throw IOException("timeout") }).get("/api/me")

        assertEquals(HttpStatusCode.Unauthorized, response.status)
        assertEquals(old, storage.read())
    }

    @Test
    fun wrongPasswordOnLoginDoesNotRefresh() = runTest {
        storage.save(old)   // токены от прошлого входа

        val response = client().post("/api/auth/login")

        assertEquals(HttpStatusCode.Unauthorized, response.status)
        assertEquals(listOf("POST /api/auth/login null"), requests)
    }

    @Test
    fun tokensAlreadyRefreshedByAnotherRequestAreReused() = runTest {
        storage.save(old)
        val client = createHttpClient(ServerConfig("http://localhost:8080"), storage, MockEngine { request ->
            val auth = request.headers[HttpHeaders.Authorization]
            requests += "${request.method.value} ${request.url.encodedPath} $auth"
            if (auth == "Bearer acc-old") {
                storage.save(new)   // пока шёл этот запрос, другой уже сделал refresh и сохранил новые токены
                respond("", HttpStatusCode.Unauthorized)
            } else {
                respondOk()
            }
        })

        val response = client.get("/api/me")

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals(listOf("GET /api/me Bearer acc-old", "GET /api/me Bearer acc-new"), requests)   // без POST /refresh
    }

    /** Сквозная проверка: сколько бы запросов ни получили 401 одновременно, refresh-токен тратится один раз. */
    @Test
    fun parallelRequestsRefreshOnce() = runTest {
        storage.save(old)
        val client = client()

        val statuses = List(3) { async { client.get("/api/me").status } }.awaitAll()

        assertEquals(List(3) { HttpStatusCode.OK }, statuses)
        assertEquals(1, requests.count { it.startsWith("POST /api/auth/refresh") })
    }
}
