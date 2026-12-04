package com.rostis.lick.data.fake

import com.rostis.lick.data.AuthError
import com.rostis.lick.data.AuthRepository
import com.rostis.lick.data.AuthResult
import com.rostis.lick.data.model.Session
import com.rostis.lick.data.model.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Пользователь «demo» с паролем «password» есть сразу. */
class FakeAuthRepository : AuthRepository {
    private val passwords = mutableMapOf("demo" to "password")
    private val users = mutableMapOf("demo" to User(FAKE_ME_ID, "demo", "Demo"))

    private val _session = MutableStateFlow<Session>(Session.LoggedOut)
    override val session: StateFlow<Session> = _session.asStateFlow()

    override suspend fun login(username: String, password: String): AuthResult {
        if (passwords[username] != password) return AuthResult.Failure(AuthError.InvalidCredentials)
        _session.value = Session.LoggedIn(users.getValue(username))
        return AuthResult.Success
    }

    override suspend fun register(username: String, password: String, displayName: String?): AuthResult {
        if (username.isBlank() || password.length < 8) return AuthResult.Failure(AuthError.InvalidInput)
        if (username in passwords) return AuthResult.Failure(AuthError.UsernameTaken)
        val user = User(id = users.size + 1L, username = username, displayName = displayName ?: username)
        passwords[username] = password
        users[username] = user
        _session.value = Session.LoggedIn(user)
        return AuthResult.Success
    }

    override suspend fun logout() {
        _session.value = Session.LoggedOut
    }

    companion object {
        const val FAKE_ME_ID = 1L
    }
}
