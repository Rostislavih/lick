package com.rostis.lick.core.network

import com.rostis.lick.protocol.AuthTokens
import com.rostis.lick.protocol.LickJson
import com.rostis.lick.protocol.LoginRequest
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class AuthApiTest {

    private val tokens = AuthTokens(accessToken = "acc", refreshToken = "ref", accessExpiresIn = 900)

    @Test
    fun loginSendsJsonAndParsesTokens() = runTest {
        val engine = MockEngine { request ->
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("http://localhost:8080/api/auth/login", request.url.toString())

            val sent = LickJson.decodeFromString<LoginRequest>((request.body as TextContent).text)
            assertEquals(LoginRequest("demo", "password"), sent)

            respond(
                content = LickJson.encodeToString(tokens),
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val api = AuthApi(createHttpClient(ServerConfig("http://localhost:8080"), engine))

        val result = api.login(LoginRequest("demo", "password"))

        assertEquals(tokens, result)
    }
}
