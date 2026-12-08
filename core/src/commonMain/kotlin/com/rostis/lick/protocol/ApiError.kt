package com.rostis.lick.protocol

import kotlinx.serialization.Serializable

/** Тело REST-ответа с ошибкой: {"code":"invalid_credentials"}. Подробностей наружу не отдаём. */
@Serializable
data class ApiError(val code: String)

/**
 * Коды ошибок (раздел 9.3 гайда). Сервер их отправляет, клиент по ним решает, что показать.
 * Одни и те же коды приходят и в REST (ApiError), и в сокет (ServerEvent.Error).
 */
object ErrorCodes {
    // общие
    const val UNAUTHORIZED = "unauthorized"
    const val FORBIDDEN = "forbidden"
    const val NOT_FOUND = "not_found"
    const val INVALID = "invalid"
    const val CONFLICT = "conflict"
    const val BAD_REQUEST = "bad_request"
    const val INTERNAL = "internal"

    // авторизация
    const val INVALID_CREDENTIALS = "invalid_credentials"
    const val INVALID_REFRESH_TOKEN = "invalid_refresh_token"
    const val USERNAME_TAKEN = "username_taken"
    const val INVALID_USERNAME = "invalid_username"
    const val PASSWORD_TOO_SHORT = "password_too_short"
    const val PASSWORD_TOO_LONG = "password_too_long"
    const val DISPLAY_NAME_TOO_LONG = "display_name_too_long"
    const val USER_NOT_FOUND = "user_not_found"
}
