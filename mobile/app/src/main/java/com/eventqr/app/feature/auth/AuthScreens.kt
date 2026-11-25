package com.eventqr.app.feature.auth

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eventqr.app.core.ui.AppCard
import com.eventqr.app.core.ui.AppScaffold
import com.eventqr.app.core.ui.AppTextField
import com.eventqr.app.core.ui.Eq
import com.eventqr.app.core.ui.Page
import com.eventqr.app.core.ui.PrimaryButton
import com.eventqr.app.core.ui.ProblemNotice

@Composable
fun LoginScreen(vm: AuthViewModel, onRegister: () -> Unit) = AuthForm(vm, signUp = false, onSwitch = onRegister, onBack = null)

@Composable
fun RegisterScreen(vm: AuthViewModel, onBack: () -> Unit) = AuthForm(vm, signUp = true, onSwitch = onBack, onBack = onBack)

@Composable
private fun AuthForm(vm: AuthViewModel, signUp: Boolean, onSwitch: () -> Unit, onBack: (() -> Unit)?) {
    val ui by vm.uiState.collectAsStateWithLifecycle()
    val submit: () -> Unit = { if (signUp) vm.signUp() else vm.signIn() }
    AppScaffold(if (signUp) "Create account" else "EventQR", onBack) { padding ->
        Page(padding) {
            Text(if (signUp) "Join as an attendee" else "Welcome back", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                if (signUp) "Register for events and collect your certificates." else "Sign in to see your events.",
                color = Eq.Muted,
            )
            ui.problem?.let { ProblemNotice(it) }
            AppCard {
                if (signUp) {
                    AppTextField(
                        "Full name", ui.fullName, vm::onFullName, error = ui.errors["fullName"],
                        hint = "Shown on your certificate.",
                        keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                    )
                }
                AppTextField(
                    "Email", ui.email, vm::onEmail, error = ui.errors["email"],
                    keyboard = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                )
                AppTextField(
                    "Password", ui.password, vm::onPassword, error = ui.errors["password"], secret = true,
                    hint = if (signUp) "At least 8 characters." else null,
                    keyboard = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    onDone = KeyboardActions(onDone = { submit() }),
                )
                PrimaryButton(if (signUp) "Create account" else "Sign in", submit, busy = ui.busy)
                TextButton(onSwitch, Modifier.fillMaxWidth()) {
                    Text(if (signUp) "I already have an account" else "Create an attendee account")
                }
            }
        }
    }
}
