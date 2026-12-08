package com.rostis.lick.auth

import com.auth0.jwt.JWT
import com.rostis.lick.protocol.ApiError
import com.rostis.lick.config.JwtConfig
import com.rostis.lick.db.TestPostgres
import com.rostis.lick.jsonClient
import com.rostis.lick.lickTestApplication
import com.rostis.lick.protocol.AuthTokens
import com.rostis.lick.protocol.LoginRequest
import com.rostis.lick.protocol.RefreshRequest
import com.rostis.lick.protocol.RegisterRequest
import com.rostis.lick.protocol.UserDto
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import java.sql.DriverManager
import kotlin.test.*
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes

class AuthRoutesTest {

    private suspend fun HttpClient.register(username: String = "vasya", password: String = "password123") =
        post("/api/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(RegisterRequest(username, password, displayName = "Вася", deviceName = "Desktop"))
        }

    private suspend fun HttpClient.login(username: String = "vasya", password: String = "password123", ip: String? = null) =
        post("/api/auth/login") {
            contentType(ContentType.Application.Json)
            ip?.let { header("X-Forwarded-For", it) }
            setBody(LoginRequest(username, password))
        }

    private suspend fun HttpClient.refresh(token: String) =
        post("/api/auth/refresh") {
            contentType(ContentType.Application.Json)
            setBody(RefreshRequest(token))
        }

    private suspend fun HttpClient.me(accessToken: String?) =
        get("/api/me") { accessToken?.let { bearerAuth(it) } }

    private suspend fun HttpResponse.errorCode() = body<ApiError>().code

    @Test
    fun registerReturnsTokensThatOpenMe() = lickTestApplication {
        val client = jsonClient()

        val response = client.register()
        assertEquals(HttpStatusCode.Created, response.status)
        val tokens = response.body<AuthTokens>()
        assertEquals(15 * 60L, tokens.accessExpiresIn)

        val me = client.me(tokens.accessToken)
        assertEquals(HttpStatusCode.OK, me.status)
        assertEquals("vasya", me.body<UserDto>().username)
        assertEquals("Вася", me.body<UserDto>().displayName)
    }

    @Test
    fun meWithoutOrWithBrokenTokenIs401() = lickTestApplication {
        val client = jsonClient()

        client.me(null).let {
            assertEquals(HttpStatusCode.Unauthorized, it.status)
            assertEquals("unauthorized", it.errorCode())
        }
        assertEquals(HttpStatusCode.Unauthorized, client.me("not.a.jwt").status)

        // Подпись чужим ключом: подделать токен без секрета нельзя
        val config = JwtConfig("x".repeat(32), "lick-local", 15.minutes, 30.days)
        val forged = TokenService(config).accessToken(userId = 1, sid = 1)
        assertEquals(HttpStatusCode.Unauthorized, client.me(forged).status)
    }

    @Test
    fun usernameIsUniqueIgnoringCase() = lickTestApplication {
        val client = jsonClient()
        assertEquals(HttpStatusCode.Created, client.register("vasya").status)

        val again = client.register("  VASYA ")
        assertEquals(HttpStatusCode.Conflict, again.status)
        assertEquals("username_taken", again.errorCode())
    }

    @Test
    fun registerValidatesInput() = lickTestApplication {
        val client = jsonClient()
        assertEquals("invalid_username", client.register(username = "a b").errorCode())
        assertEquals("invalid_username", client.register(username = "ab").errorCode())
        assertEquals("password_too_short", client.register(password = "1234567").errorCode())
        assertEquals("password_too_long", client.register(password = "я".repeat(37)).errorCode())   // 74 байта
    }

    @Test
    fun brokenJsonIs400NotServerError() = lickTestApplication {
        val response = client.post("/api/auth/login") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":""")
        }
        assertEquals(HttpStatusCode.BadRequest, response.status)
        assertEquals("""{"code":"bad_request"}""", response.bodyAsText())
    }

    @Test
    fun loginGivesNewSessionAndSameErrorForWrongPasswordAndUnknownUser() = lickTestApplication {
        val client = jsonClient()
        val registered = client.register().body<AuthTokens>()

        val loggedIn = client.login()
        assertEquals(HttpStatusCode.OK, loggedIn.status)
        val tokens = loggedIn.body<AuthTokens>()
        assertNotEquals(registered.refreshToken, tokens.refreshToken)
        assertNotEquals(sidOf(registered.accessToken), sidOf(tokens.accessToken))   // второе устройство
        assertEquals(HttpStatusCode.OK, client.me(tokens.accessToken).status)

        client.login(password = "wrong-password").let {
            assertEquals(HttpStatusCode.Unauthorized, it.status)
            assertEquals("invalid_credentials", it.errorCode())
        }
        assertEquals("invalid_credentials", client.login(username = "petya").errorCode())
    }

    @Test
    fun refreshRotatesTokenAndKeepsSession() = lickTestApplication {
        val client = jsonClient()
        val first = client.register().body<AuthTokens>()

        val response = client.refresh(first.refreshToken)
        assertEquals(HttpStatusCode.OK, response.status)
        val second = response.body<AuthTokens>()
        assertNotEquals(first.refreshToken, second.refreshToken)
        assertEquals(sidOf(first.accessToken), sidOf(second.accessToken))   // то же устройство
        assertEquals(HttpStatusCode.OK, client.me(second.accessToken).status)

        // Старый refresh одноразовый
        client.refresh(first.refreshToken).let {
            assertEquals(HttpStatusCode.Unauthorized, it.status)
            assertEquals("invalid_refresh_token", it.errorCode())
        }
        assertEquals(HttpStatusCode.Unauthorized, client.refresh("garbage").status)
    }

    @Test
    fun revokedOrExpiredSessionCannotRefresh() {
        val db = TestPostgres.freshDatabase()
        lickTestApplication(db) {
            val client = jsonClient()
            val revoked = client.register("vasya").body<AuthTokens>()
            val expired = client.register("petya").body<AuthTokens>()

            DriverManager.getConnection(db.url, db.user, db.password).use { connection ->
                connection.createStatement().use {
                    it.executeUpdate("UPDATE refresh_tokens SET revoked_at = now() WHERE id = ${sidOf(revoked.accessToken)}")
                    it.executeUpdate("UPDATE refresh_tokens SET expires_at = now() - interval '1 second' WHERE id = ${sidOf(expired.accessToken)}")
                }
            }

            assertEquals(HttpStatusCode.Unauthorized, client.refresh(revoked.refreshToken).status)
            assertEquals(HttpStatusCode.Unauthorized, client.refresh(expired.refreshToken).status)
        }
    }

    @Test
    fun sixthWrongPasswordInAMinuteIs429() = lickTestApplication {
        val client = jsonClient()
        client.register()

        repeat(5) { assertEquals(HttpStatusCode.Unauthorized, client.login(password = "wrong-$it", ip = "203.0.113.7").status) }
        assertEquals(HttpStatusCode.TooManyRequests, client.login(password = "wrong-6", ip = "203.0.113.7").status)
        // Даже с верным паролем: лимит на попытки, а не на ошибки
        assertEquals(HttpStatusCode.TooManyRequests, client.login(ip = "203.0.113.7").status)

        // Лимит по IP (через X-Forwarded-For от Caddy): соседа он не задевает
        assertEquals(HttpStatusCode.OK, client.login(ip = "198.51.100.1").status)
    }

    private fun sidOf(accessToken: String): Long =
        JWT.decode(accessToken).getClaim(TokenService.SID_CLAIM).asLong()
}
