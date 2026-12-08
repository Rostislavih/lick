package com.rostis.lick.auth

import com.rostis.lick.protocol.ErrorCodes
import com.auth0.jwt.JWT
import com.auth0.jwt.JWTVerifier
import com.auth0.jwt.algorithms.Algorithm
import com.rostis.lick.protocol.ApiError
import com.rostis.lick.config.JwtConfig
import io.ktor.http.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.response.*
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Clock
import java.util.Base64
import java.util.Date

/** Кто сделал запрос. Кладётся в call после проверки JWT, достаётся через call.user(). */
data class UserPrincipal(val userId: Long, val sid: Long)

/**
 * Access-токен (JWT) и refresh-токен (случайная строка) — раздел 8.2.
 * JWT проверяется подписью, без похода в базу; refresh — только через базу, поэтому его можно отозвать.
 */
class TokenService(private val config: JwtConfig, private val clock: Clock = Clock.systemUTC()) {
    private val algorithm = Algorithm.HMAC256(config.secret)
    private val random = SecureRandom()

    val accessTtlSeconds: Long get() = config.accessTtl.inWholeSeconds

    val verifier: JWTVerifier = JWT.require(algorithm)
        .withIssuer(config.issuer)
        .withAudience(AUDIENCE)
        .build()

    /** {"sub":"17","sid":305,"exp":...}: sub — пользователь, sid — сессия входа (строка refresh_tokens). */
    fun accessToken(userId: Long, sid: Long): String {
        val now = clock.instant()
        return JWT.create()
            .withIssuer(config.issuer)
            .withAudience(AUDIENCE)
            .withSubject(userId.toString())
            .withClaim(SID_CLAIM, sid)
            .withIssuedAt(Date.from(now))
            .withExpiresAt(Date.from(now.plusMillis(config.accessTtl.inWholeMilliseconds)))
            .sign(algorithm)
    }

    /** 32 случайных байта. Клиенту — сама строка, в базу — только hashRefreshToken(). */
    fun newRefreshToken(): String {
        val bytes = ByteArray(32).also(random::nextBytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    /**
     * SHA-256, а не bcrypt: токен и так случайный и длинный, перебирать нечего,
     * а искать по хэшу нужно быстро (WHERE token_hash = ?).
     */
    fun hashRefreshToken(token: String): String =
        MessageDigest.getInstance("SHA-256").digest(token.toByteArray()).joinToString("") { "%02x".format(it) }

    /** Настройка плагина Authentication: install(Authentication) { jwt("auth") { tokens.configure(this) } } */
    fun configure(jwt: JWTAuthenticationProvider.Config) {
        jwt.realm = "lick"
        jwt.verifier(verifier)
        jwt.validate { credential ->
            val userId = credential.payload.subject?.toLongOrNull()
            val sid = credential.payload.getClaim(SID_CLAIM).asLong()
            if (userId != null && sid != null) UserPrincipal(userId, sid) else null
        }
        // Без токена, с битым или с истёкшим — один ответ: клиент идёт в /refresh
        jwt.challenge { _, _ -> call.respond(HttpStatusCode.Unauthorized, ApiError(ErrorCodes.UNAUTHORIZED)) }
    }

    companion object {
        const val AUDIENCE = "lick-api"
        const val SID_CLAIM = "sid"
    }
}
