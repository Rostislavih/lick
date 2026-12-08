package com.rostis.lick.auth

import com.rostis.lick.protocol.ErrorCodes
import com.rostis.lick.ConflictException
import com.rostis.lick.NotFoundException
import com.rostis.lick.UnauthorizedException
import com.rostis.lick.ValidationException
import com.rostis.lick.config.JwtConfig
import com.rostis.lick.db.LickDatabase
import com.rostis.lick.protocol.AuthTokens
import com.rostis.lick.protocol.LoginRequest
import com.rostis.lick.protocol.RefreshRequest
import com.rostis.lick.protocol.RegisterRequest
import com.rostis.lick.protocol.UserDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Clock
import java.time.OffsetDateTime
import java.time.ZoneOffset

/** Регистрация, вход, обмен refresh-токена (разделы 8.1–8.2). */
class AuthService(
    private val db: LickDatabase,
    private val users: UserRepository,
    private val refreshTokens: RefreshTokenRepository,
    private val hasher: PasswordHasher,
    private val tokens: TokenService,
    private val jwt: JwtConfig,
    private val clock: Clock = Clock.systemUTC(),
) {
    suspend fun register(request: RegisterRequest): AuthTokens {
        val username = normalizeUsername(request.username)
        validatePassword(request.password)
        val displayName = request.displayName?.trim()?.takeIf { it.isNotEmpty() } ?: username
        if (displayName.length > MAX_DISPLAY_NAME) throw ValidationException(ErrorCodes.DISPLAY_NAME_TOO_LONG)

        // Медленный bcrypt — до транзакции: соединение из пула не простаивает 0,3 секунды
        val hash = withContext(Dispatchers.Default) { hasher.hash(request.password) }
        return db.dbQuery {
            val userId = users.create(username, displayName, hash) ?: throw ConflictException(ErrorCodes.USERNAME_TAKEN)
            startSession(userId, request.deviceName)
        }
    }

    suspend fun login(request: LoginRequest): AuthTokens {
        // Неверный формат логина = такого пользователя нет. Отдельной ошибки не даём.
        val username = request.username.trim().lowercase()
        val credentials = db.dbQuery { users.findCredentials(username) }
        val ok = withContext(Dispatchers.Default) {
            when {
                request.password.toByteArray().size > PasswordHasher.MAX_PASSWORD_BYTES -> false
                credentials == null -> { hasher.verifyAgainstDummy(request.password); false }
                else -> hasher.verify(request.password, credentials.passwordHash)
            }
        }
        // Один и тот же код для «нет такого» и «пароль не тот»: не подсказываем, какие логины есть
        if (!ok || credentials == null) throw UnauthorizedException(ErrorCodes.INVALID_CREDENTIALS)
        return db.dbQuery { startSession(credentials.userId, request.deviceName) }
    }

    suspend fun refresh(request: RefreshRequest): AuthTokens {
        val newRefresh = tokens.newRefreshToken()
        val session = db.dbQuery {
            refreshTokens.rotate(
                oldHash = tokens.hashRefreshToken(request.refreshToken),
                newHash = tokens.hashRefreshToken(newRefresh),
                newExpiresAt = refreshExpiresAt(),
                now = now(),
            )
        } ?: throw UnauthorizedException(ErrorCodes.INVALID_REFRESH_TOKEN)   // клиент стирает токены → экран входа
        return AuthTokens(tokens.accessToken(session.userId, session.sid), newRefresh, tokens.accessTtlSeconds)
    }

    suspend fun me(userId: Long): UserDto =
        db.dbQuery { users.findById(userId) } ?: throw NotFoundException(ErrorCodes.USER_NOT_FOUND)

    /** Новая строка refresh_tokens = новый sid. Вызывать внутри dbQuery. */
    private fun startSession(userId: Long, deviceName: String?): AuthTokens {
        val refresh = tokens.newRefreshToken()
        val sid = refreshTokens.create(
            userId = userId,
            tokenHash = tokens.hashRefreshToken(refresh),
            deviceName = deviceName?.trim()?.take(MAX_DEVICE_NAME)?.takeIf { it.isNotEmpty() },
            expiresAt = refreshExpiresAt(),
        )
        return AuthTokens(tokens.accessToken(userId, sid), refresh, tokens.accessTtlSeconds)
    }

    private fun now(): OffsetDateTime = OffsetDateTime.now(clock).withOffsetSameInstant(ZoneOffset.UTC)
    private fun refreshExpiresAt(): OffsetDateTime = now().plusSeconds(jwt.refreshTtl.inWholeSeconds)

    private fun normalizeUsername(raw: String): String {
        val username = raw.trim().lowercase()   // Vasya и vasya — один пользователь
        if (!USERNAME.matches(username)) throw ValidationException(ErrorCodes.INVALID_USERNAME)
        return username
    }

    private fun validatePassword(password: String) {
        if (password.length < MIN_PASSWORD) throw ValidationException(ErrorCodes.PASSWORD_TOO_SHORT)
        if (password.toByteArray().size > PasswordHasher.MAX_PASSWORD_BYTES) throw ValidationException(ErrorCodes.PASSWORD_TOO_LONG)
    }

    companion object {
        private val USERNAME = Regex("^[a-z0-9_]{3,32}$")
        private const val MIN_PASSWORD = 8
        private const val MAX_DISPLAY_NAME = 64
        private const val MAX_DEVICE_NAME = 64
    }
}
