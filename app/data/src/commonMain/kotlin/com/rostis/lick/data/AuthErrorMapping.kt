package com.rostis.lick.data

import com.rostis.lick.core.network.ApiResult

/** Ошибка сетевого слоя → ошибка, которую показывает экран входа/регистрации. */
internal fun ApiResult<*>.toAuthError(): AuthError = when (this) {
    is ApiResult.Success -> error("Success is not an error")
    is ApiResult.NetworkError -> AuthError.Network
    is ApiResult.HttpError -> when {
        status == 429 -> AuthError.TooManyAttempts
        code == "invalid_credentials" -> AuthError.InvalidCredentials
        code == "username_taken" -> AuthError.UsernameTaken
        status == 400 -> AuthError.InvalidInput      // invalid_username, password_too_short, bad_request, ...
        else -> AuthError.Unknown
    }
}
