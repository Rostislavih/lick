package com.rostis.lick.auth

import com.auth0.jwt.exceptions.JWTVerificationException
import com.rostis.lick.config.JwtConfig
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.*
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes

class TokenServiceTest {
    private val config = JwtConfig(JwtConfig.DEV_SECRET, "lick-local", 15.minutes, 30.days)

    @Test
    fun accessTokenCarriesUserAndSession() {
        val tokens = TokenService(config)
        val decoded = tokens.verifier.verify(tokens.accessToken(userId = 17, sid = 305))

        assertEquals("17", decoded.subject)
        assertEquals(305L, decoded.getClaim("sid").asLong())
        assertEquals(15.minutes.inWholeSeconds, (decoded.expiresAtAsInstant.epochSecond - decoded.issuedAtAsInstant.epochSecond))
    }

    @Test
    fun expiredAccessTokenIsRejected() {
        val past = Clock.fixed(Instant.now().minusSeconds(16 * 60), ZoneOffset.UTC)
        val token = TokenService(config, past).accessToken(userId = 17, sid = 305)

        assertFailsWith<JWTVerificationException> { TokenService(config).verifier.verify(token) }
    }

    @Test
    fun tokenFromAnotherIssuerIsRejected() {
        val other = TokenService(config.copy(issuer = "someone-else")).accessToken(1, 1)
        assertFailsWith<JWTVerificationException> { TokenService(config).verifier.verify(other) }
    }

    @Test
    fun refreshTokensAreRandomAndStoredOnlyAsHash() {
        val tokens = TokenService(config)
        val a = tokens.newRefreshToken()
        val b = tokens.newRefreshToken()

        assertNotEquals(a, b)
        assertEquals(43, a.length)   // 32 байта в base64url без '='
        assertEquals(tokens.hashRefreshToken(a), tokens.hashRefreshToken(a))
        assertNotEquals(a, tokens.hashRefreshToken(a))
    }

    @Test
    fun passwordHashVerifies() {
        val hasher = PasswordHasher(cost = 4)   // в тестах дешевле; на проде 12
        val hash = hasher.hash("password123")

        assertTrue(hash.startsWith("\$2a\$04\$"))
        assertTrue(hasher.verify("password123", hash))
        assertFalse(hasher.verify("password124", hash))
    }
}
