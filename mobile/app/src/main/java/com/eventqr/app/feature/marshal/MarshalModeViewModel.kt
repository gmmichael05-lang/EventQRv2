package com.eventqr.app.feature.marshal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eventqr.app.core.network.ApiResult
import com.eventqr.app.core.network.AttendeePauseStatusDto
import com.eventqr.app.core.network.LookupRequest
import com.eventqr.app.core.network.PauseCheckDto
import com.eventqr.app.core.network.RecentActionDto
import com.eventqr.app.core.network.ResumeRequest
import com.eventqr.app.core.network.ResumeResultDto
import com.eventqr.app.core.network.SecretCodeStatusDto
import com.eventqr.app.core.ui.Loader
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MarshalUiState(
    val qrValue: String? = null,
    /** When the QR was read, for the marshal-time report. */
    val scannedAt: Long = 0,
    val attendee: AttendeePauseStatusDto? = null,
    val busy: Boolean = false,
    val codeDialog: Boolean = false,
    val codeMessage: String? = null,
    val done: String? = null,
    val problem: ApiResult.Problem? = null,
) {
    val scanning get() = qrValue == null
}

/** UC-M09 and UC-M10 for marshals: scan, then confirm the pause, resume, or log an exit without pause. */
class MarshalModeViewModel(
    private val lookup: suspend (LookupRequest) -> ApiResult<AttendeePauseStatusDto>,
    private val check: suspend (LookupRequest) -> ApiResult<PauseCheckDto>,
    private val resume: suspend (ResumeRequest) -> ApiResult<ResumeResultDto>,
    private val exit: suspend (LookupRequest) -> ApiResult<*>,
    loadRecent: suspend () -> ApiResult<List<RecentActionDto>>,
    private val now: () -> Long = System::currentTimeMillis,
    loadCode: suspend () -> ApiResult<SecretCodeStatusDto> = { ApiResult.Ok(SecretCodeStatusDto(codeSet = false)) },
) : ViewModel() {
    private val mutable = MutableStateFlow(MarshalUiState())
    val state = mutable.asStateFlow()
    val recent = Loader(viewModelScope, loadRecent)
    val code = Loader(viewModelScope, loadCode)

    init {
        recent.refresh()
        code.refresh()
    }

    /** The camera repeats a code on many frames; only the first one while scanning is used. */
    fun onCode(code: String) {
        val value = code.trim()
        if (value.isEmpty() || !state.value.scanning || state.value.busy) return
        mutable.value = MarshalUiState(qrValue = value, scannedAt = now(), busy = true)
        viewModelScope.launch {
            when (val r = lookup(LookupRequest(value))) {
                is ApiResult.Ok -> mutable.update { it.copy(busy = false, attendee = r.value) }
                is ApiResult.Problem -> mutable.update { it.copy(busy = false, problem = r) }
            }
        }
    }

    private fun elapsed() = (now() - state.value.scannedAt).coerceAtLeast(0)

    fun confirmPause() = act { qr ->
        when (val r = check(LookupRequest(qr, elapsed()))) {
            is ApiResult.Ok -> done("Pause checked for ${state.value.attendee?.attendeeName}.")
            is ApiResult.Problem -> mutable.update { it.copy(busy = false, problem = r) }
        }
    }

    fun logExit() = act { qr ->
        when (val r = exit(LookupRequest(qr, elapsed()))) {
            is ApiResult.Ok -> done("Exit without pause logged for ${state.value.attendee?.attendeeName}.")
            is ApiResult.Problem -> mutable.update { it.copy(busy = false, problem = r) }
        }
    }

    fun openCodeDialog() = mutable.update { it.copy(codeDialog = true, codeMessage = null, problem = null) }
    fun closeCodeDialog() = mutable.update { it.copy(codeDialog = false, codeMessage = null) }

    fun resume(code: String) {
        if (code.isBlank()) {
            mutable.update { it.copy(codeMessage = "Enter the event code.") }
            return
        }
        act { qr ->
            when (val r = resume(ResumeRequest(qr, code.trim(), elapsed()))) {
                is ApiResult.Ok -> done("${state.value.attendee?.attendeeName} resumed after ${r.value.pausedDurationSec / 60} min paused.")
                is ApiResult.Failure -> if (r.code == "WRONG_CODE" || r.code == "RESUME_BLOCKED") {
                    // Keep the dialog open with the attempt count; this 401 is not a sign-out.
                    mutable.update { it.copy(busy = false, codeMessage = "${r.message} ${r.nextStep}") }
                } else {
                    mutable.update { it.copy(busy = false, codeDialog = false, problem = r) }
                }
                is ApiResult.NetworkError -> mutable.update { it.copy(busy = false, codeMessage = "${r.message} ${r.nextStep}") }
            }
        }
    }

    fun scanNext() {
        mutable.value = MarshalUiState()
        recent.refresh()
    }

    private fun done(message: String) {
        mutable.update { it.copy(busy = false, codeDialog = false, done = message) }
        recent.refresh()
    }

    private fun act(block: suspend (String) -> Unit) {
        val qr = state.value.qrValue ?: return
        if (state.value.busy || state.value.done != null) return
        mutable.update { it.copy(busy = true, problem = null) }
        viewModelScope.launch { block(qr) }
    }
}
