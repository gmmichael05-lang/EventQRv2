package com.eventqr.app.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eventqr.app.core.network.ApiResult
import com.eventqr.app.core.network.LoginRequest
import com.eventqr.app.core.network.RegisterRequest
import com.eventqr.app.core.network.SessionDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val fullName: String = "",
    val email: String = "",
    val password: String = "",
    val busy: Boolean = false,
    val errors: Map<String, String> = emptyMap(),
    val problem: ApiResult.Problem? = null,
)

class AuthViewModel(
    private val login: suspend (LoginRequest) -> ApiResult<SessionDto>,
    private val register: suspend (RegisterRequest) -> ApiResult<SessionDto>,
    private val onSession: (SessionDto) -> Unit,
) : ViewModel() {
    private val state = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = state.asStateFlow()

    fun onFullName(v: String) = state.update { it.copy(fullName = v, errors = it.errors - "fullName") }
    fun onEmail(v: String) = state.update { it.copy(email = v, errors = it.errors - "email") }
    fun onPassword(v: String) = state.update { it.copy(password = v, errors = it.errors - "password") }

    fun signIn() = submit(signUp = false)
    fun signUp() = submit(signUp = true)

    private fun submit(signUp: Boolean) {
        val form = state.value
        if (form.busy) return
        val errors = buildMap {
            if (signUp && form.fullName.isBlank()) put("fullName", "Enter your full name.")
            if (form.email.isBlank()) put("email", "Enter your email address.")
            if (form.password.isEmpty()) put("password", "Enter your password.")
            else if (signUp && form.password.length < 8) put("password", "Use at least 8 characters.")
        }
        state.update { it.copy(errors = errors, problem = null) }
        if (errors.isNotEmpty()) return
        state.update { it.copy(busy = true) }
        viewModelScope.launch {
            val result = if (signUp) register(RegisterRequest(form.email.trim(), form.password, form.fullName.trim()))
            else login(LoginRequest(form.email.trim(), form.password))
            when (result) {
                is ApiResult.Ok -> {
                    state.value = AuthUiState()
                    onSession(result.value)
                }
                is ApiResult.Failure -> state.update {
                    it.copy(busy = false, errors = result.fieldErrors, problem = result.takeIf { r -> r.fieldErrors.isEmpty() })
                }
                is ApiResult.NetworkError -> state.update { it.copy(busy = false, problem = result) }
            }
        }
    }
}
