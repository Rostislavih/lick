package com.rostis.lick.feature.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rostis.lick.data.AuthError
import com.rostis.lick.feature.auth.resources.Res
import com.rostis.lick.feature.auth.resources.auth_error_invalid_credentials
import com.rostis.lick.feature.auth.resources.auth_error_invalid_input
import com.rostis.lick.feature.auth.resources.auth_error_network
import com.rostis.lick.feature.auth.resources.auth_error_too_many_attempts
import com.rostis.lick.feature.auth.resources.auth_error_unknown
import com.rostis.lick.feature.auth.resources.auth_error_username_taken
import com.rostis.lick.feature.auth.resources.auth_logging_in
import com.rostis.lick.feature.auth.resources.auth_login
import com.rostis.lick.feature.auth.resources.auth_password
import com.rostis.lick.feature.auth.resources.auth_username
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AuthScreen(
    onLoggedIn: () -> Unit,
    viewModel: AuthViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.isLoggedIn) { if (state.isLoggedIn) onLoggedIn() }

    Column(
        modifier = Modifier.fillMaxSize().safeContentPadding().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Lick", style = MaterialTheme.typography.headlineLarge)
        OutlinedTextField(
            value = state.username,
            onValueChange = viewModel::onUsernameChange,
            label = { Text(stringResource(Res.string.auth_username)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = state.password,
            onValueChange = viewModel::onPasswordChange,
            label = { Text(stringResource(Res.string.auth_password)) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth(),
        )
        state.error?.let { Text(stringResource(it.toStringResource()), color = MaterialTheme.colorScheme.error) }
        Button(onClick = viewModel::onLoginClick, enabled = !state.isLoading, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(if (state.isLoading) Res.string.auth_logging_in else Res.string.auth_login))
        }
    }
}

private fun AuthError.toStringResource(): StringResource = when (this) {
    AuthError.InvalidCredentials -> Res.string.auth_error_invalid_credentials
    AuthError.UsernameTaken -> Res.string.auth_error_username_taken
    AuthError.InvalidInput -> Res.string.auth_error_invalid_input
    AuthError.TooManyAttempts -> Res.string.auth_error_too_many_attempts
    AuthError.Network -> Res.string.auth_error_network
    AuthError.Unknown -> Res.string.auth_error_unknown
}
