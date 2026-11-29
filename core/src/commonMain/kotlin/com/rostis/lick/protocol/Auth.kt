package com.rostis.lick.protocol

import kotlinx.serialization.Serializable

// REST-DTO авторизации (раздел 8 гайда). Общие для клиента и сервера.

/** POST /api/auth/register. displayName не задан — берётся username. */
@Serializable
data class RegisterRequest(
    val username: String,
    val password: String,
    val displayName: String? = null,
    val deviceName: String? = null,   // «Pixel 8», «Desktop» — для списка сессий (раздел 8.4)
)

/** POST /api/auth/login */
@Serializable
data class LoginRequest(
    val username: String,
    val password: String,
    val deviceName: String? = null,
)

/** POST /api/auth/refresh */
@Serializable
data class RefreshRequest(val refreshToken: String)

/**
 * Ответ на register, login и refresh.
 * accessToken кладётся в `Authorization: Bearer ...`, refreshToken нужен только для /refresh.
 * После refresh старый refreshToken больше не работает: храни новый.
 */
@Serializable
data class AuthTokens(
    val accessToken: String,
    val refreshToken: String,
    val accessExpiresIn: Long,        // секунд до истечения accessToken
)

/** GET /api/me */
@Serializable
data class UserDto(
    val id: Long,
    val username: String,
    val displayName: String,
)
