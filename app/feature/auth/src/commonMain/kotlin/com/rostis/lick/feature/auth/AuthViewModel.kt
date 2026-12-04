package com.rostis.lick.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rostis.lick.data.AuthError
import com.rostis.lick.data.AuthRepository
import com.rostis.lick.data.AuthResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val username: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val error: AuthError? = null,
    val isLoggedIn: Boolean = false,
)

/** Каркас: только вход. Регистрация и нормальная форма — волна 1C. */
class AuthViewModel(private val authRepository: AuthRepository) : ViewModel() {
    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun onUsernameChange(value: String) = _state.update { it.copy(username = value, error = null) }
    fun onPasswordChange(value: String) = _state.update { it.copy(password = value, error = null) }

    fun onLoginClick() {
        val current = _state.value
        if (current.isLoading) return
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = authRepository.login(current.username, current.password)) {
                AuthResult.Success -> _state.update { it.copy(isLoading = false, isLoggedIn = true) }
                is AuthResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }
}
