package com.rostis.lick.data

import com.rostis.lick.core.network.ApiResult
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals

class AuthErrorMappingTest {

    @Test
    fun mapsServerResponses() {
        assertEquals(AuthError.InvalidCredentials, ApiResult.HttpError(401, "invalid_credentials").toAuthError())
        assertEquals(AuthError.UsernameTaken, ApiResult.HttpError(409, "username_taken").toAuthError())
        assertEquals(AuthError.InvalidInput, ApiResult.HttpError(400, "password_too_short").toAuthError())
        assertEquals(AuthError.TooManyAttempts, ApiResult.HttpError(429, null).toAuthError())
        assertEquals(AuthError.Unknown, ApiResult.HttpError(500, "internal").toAuthError())
    }

    @Test
    fun mapsNetworkError() {
        assertEquals(AuthError.Network, ApiResult.NetworkError(IOException("timeout")).toAuthError())
    }
}
