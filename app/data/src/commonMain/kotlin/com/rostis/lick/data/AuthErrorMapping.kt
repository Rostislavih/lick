package com.rostis.lick.data

import com.rostis.lick.core.network.ApiResult
import com.rostis.lick.protocol.ErrorCodes
import io.ktor.http.HttpStatusCode

/** Ошибка сетевого слоя → ошибка, которую показывает экран входа/регистрации. */
internal fun ApiResult<*>.toAuthError(): AuthError = when (this) {
    is ApiResult.Success -> error("Success is not an error")
    is ApiResult.NetworkError -> AuthError.Network
    is ApiResult.HttpError -> when {
        status == HttpStatusCode.TooManyRequests.value -> AuthError.TooManyAttempts
        code == ErrorCodes.INVALID_CREDENTIALS -> AuthError.InvalidCredentials
        code == ErrorCodes.USERNAME_TAKEN -> AuthError.UsernameTaken
        status == HttpStatusCode.BadRequest.value -> AuthError.InvalidInput   // invalid_username, password_too_short, ...
        else -> AuthError.Unknown
    }
}
