package com.eventqr.app.feature.monitor

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.eventqr.app.core.network.ApiResult
import com.eventqr.app.core.network.SecretCodeStatusDto
import com.eventqr.app.core.network.SetCodeRequest
import com.eventqr.app.core.network.SetCodeResponse
import com.eventqr.app.core.ui.AppCard
import com.eventqr.app.core.ui.AppScaffold
import com.eventqr.app.core.ui.AppTextField
import com.eventqr.app.core.ui.Eq
import com.eventqr.app.core.ui.IconLine
import com.eventqr.app.core.ui.LoadedPage
import com.eventqr.app.core.ui.Loader
import com.eventqr.app.core.ui.PrimaryButton
import com.eventqr.app.core.ui.ProblemNotice
import com.eventqr.app.core.ui.SecondaryButton
import com.eventqr.app.core.ui.SectionTitle
import com.eventqr.app.core.ui.StatusChip
import com.eventqr.app.core.ui.Tone
import com.eventqr.app.core.ui.dateTimeText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SecretCodeForm(
    val code: String = "",
    val confirm: String = "",
    val errors: Map<String, String> = emptyMap(),
    val busy: Boolean = false,
    /** Shown once in a dialog, then cleared from memory. */
    val shown: String? = null,
    val problem: ApiResult.Problem? = null,
)

class SecretCodeViewModel(
    loadStatus: suspend () -> ApiResult<SecretCodeStatusDto>,
    private val set: suspend (SetCodeRequest) -> ApiResult<SetCodeResponse>,
    private val generate: suspend () -> ApiResult<SetCodeResponse>,
) : ViewModel() {
    val status = Loader(viewModelScope, loadStatus)
    private val mutable = MutableStateFlow(SecretCodeForm())
    val form = mutable.asStateFlow()

    init {
        status.refresh()
    }

    fun onCode(v: String) = mutable.update { it.copy(code = v, errors = it.errors - "code") }
    fun onConfirm(v: String) = mutable.update { it.copy(confirm = v, errors = it.errors - "confirm") }
    fun dismiss() = mutable.update { it.copy(shown = null) }

    fun save() {
        val f = form.value
        val errors = buildMap {
            if (!f.code.matches(Regex("[A-Za-z0-9]{6,12}"))) put("code", "Use 6 to 12 letters or digits.")
            else if (f.code != f.confirm) put("confirm", "The two entries do not match.")
        }
        mutable.update { it.copy(errors = errors, problem = null) }
        if (errors.isEmpty()) send { set(SetCodeRequest(f.code, f.confirm)) }
    }

    fun generate() = send { generate.invoke() }

    private fun send(call: suspend () -> ApiResult<SetCodeResponse>) {
        if (form.value.busy) return
        mutable.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (val r = call()) {
                is ApiResult.Ok -> {
                    mutable.value = SecretCodeForm(shown = r.value.code)
                    status.refresh()
                }
                is ApiResult.Failure -> mutable.update { it.copy(busy = false, errors = r.fieldErrors, problem = r.takeIf { x -> x.fieldErrors.isEmpty() }) }
                is ApiResult.NetworkError -> mutable.update { it.copy(busy = false, problem = r) }
            }
        }
    }
}

@Composable
fun SecretCodeScreen(vm: SecretCodeViewModel, onBack: () -> Unit) {
    val state by vm.status.state.collectAsStateWithLifecycle()
    val f by vm.form.collectAsStateWithLifecycle()
    AppScaffold("Event Secret Code", onBack, bottom = { PrimaryButton("Save Code", vm::save, busy = f.busy) }) { padding ->
        LoadedPage(state, padding, vm.status::refresh) { s ->
            AppCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Secret code status", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                    if (s.codeSet) StatusChip("Code set", Tone.GREEN) else StatusChip("Not set", Tone.AMBER)
                }
                s.lastChangedAt?.let { Text("Last changed ${dateTimeText(it)}") }
                if (s.code != null) {
                    Text("Current code", color = Eq.Muted)
                    Text(s.code, style = MaterialTheme.typography.headlineMedium, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                } else if (s.codeSet) {
                    Text("This code was set before it could be shown. Set a new code to see it here.", color = Eq.Muted)
                }
                IconLine(Icons.Outlined.Lock, "Marshals of this event can see this code too, and use it to resume attendees.")
            }
            f.problem?.let { ProblemNotice(it) }
            AppCard {
                SectionTitle("Change secret code")
                Text("Use 6–12 letters or digits.", color = Eq.Muted)
                AppTextField("New code", f.code, vm::onCode, error = f.errors["code"], secret = true,
                    keyboard = KeyboardOptions(keyboardType = KeyboardType.Password))
                AppTextField("Confirm code", f.confirm, vm::onConfirm, error = f.errors["confirm"], secret = true,
                    keyboard = KeyboardOptions(keyboardType = KeyboardType.Password))
                SecondaryButton("Generate Code", vm::generate, enabled = !f.busy, icon = Icons.Outlined.Autorenew)
            }
        }
    }
    f.shown?.let { code ->
        AlertDialog(
            onDismissRequest = vm::dismiss,
            title = { Text("New event code") },
            text = {
                androidx.compose.foundation.layout.Column {
                    Text("Tell the marshals this code. It also stays visible on this screen and in Marshal Mode.")
                    Text(code, style = MaterialTheme.typography.headlineMedium, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                }
            },
            confirmButton = { TextButton(vm::dismiss) { Text("Done") } },
        )
    }
}
