package com.rostis.lick.core.network

import com.rostis.lick.protocol.AuthTokens
import com.rostis.lick.protocol.LickJson
import com.rostis.lick.protocol.LoginRequest
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class AuthApiTest {

    private val tokens = AuthTokens(accessToken = "acc", refreshToken = "ref", accessExpiresIn = 900)
    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

    private fun api(handler: MockRequestHandler) =
        AuthApi(createHttpClient(ServerConfig("http://localhost:8080"), InMemoryTokenStorage(), MockEngine(handler)))

    @Test
    fun loginSendsJsonAndParsesTokens() = runTest {
        val api = api { request ->
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("http://localhost:8080/api/auth/login", request.url.toString())

            val sent = LickJson.decodeFromString<LoginRequest>((request.body as TextContent).text)
            assertEquals(LoginRequest("demo", "password"), sent)

            respond(LickJson.encodeToString(tokens), HttpStatusCode.OK, jsonHeaders)
        }

        assertEquals(ApiResult.Success(tokens), api.login(LoginRequest("demo", "password")))
    }

    @Test
    fun errorBodyGivesCode() = runTest {
        val api = api { respond("""{"code":"invalid_credentials"}""", HttpStatusCode.Unauthorized, jsonHeaders) }

        assertEquals(ApiResult.HttpError(401, "invalid_credentials"), api.login(LoginRequest("demo", "wrong")))
    }

    @Test
    fun errorWithoutBodyGivesNullCode() = runTest {
        val api = api { respond("", HttpStatusCode.TooManyRequests) }   // так отвечает RateLimit сервера

        assertEquals(ApiResult.HttpError(429, null), api.login(LoginRequest("demo", "password")))
    }

    @Test
    fun ioExceptionGivesNetworkError() = runTest {
        val api = api { throw IOException("connection refused") }

        assertIs<ApiResult.NetworkError>(api.login(LoginRequest("demo", "password")))
    }
}
