package com.rostis.lick.data

import com.rostis.lick.data.model.Session
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    val session: StateFlow<Session>

    suspend fun login(username: String, password: String): AuthResult
    suspend fun register(username: String, password: String, displayName: String?): AuthResult
    suspend fun logout()
}

sealed interface AuthResult {
    data object Success : AuthResult
    data class Failure(val error: AuthError) : AuthResult
}

enum class AuthError {
    InvalidCredentials,  // 401 на login
    UsernameTaken,       // 409 на register
    InvalidInput,        // 400: короткий пароль, плохой username
    TooManyAttempts,     // 429: сработал лимит запросов по IP
    Network,             // нет связи
    Unknown,
}
