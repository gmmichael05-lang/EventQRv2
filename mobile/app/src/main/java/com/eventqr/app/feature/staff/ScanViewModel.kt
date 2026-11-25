package com.eventqr.app.feature.staff

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eventqr.app.core.network.ApiResult
import com.eventqr.app.core.network.ScanDto
import com.eventqr.app.core.network.ScanPurposeDto
import com.eventqr.app.core.network.ScanRequest
import com.eventqr.app.core.ui.Loader
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ScanUiState(
    val purpose: ScanPurposeDto? = null,
    val busy: Boolean = false,
    val accepted: ScanDto? = null,
    val rejected: ApiResult.Problem? = null,
) {
    val showingResult get() = accepted != null || rejected != null
}

class ScanViewModel(
    loadPurposes: suspend () -> ApiResult<List<ScanPurposeDto>>,
    private val scan: suspend (ScanRequest) -> ApiResult<ScanDto>,
) : ViewModel() {
    val purposes = Loader(viewModelScope) {
        loadPurposes().also { result ->
            if (result is ApiResult.Ok) state.update { it.copy(purpose = it.purpose ?: result.value.firstOrNull()) }
        }
    }
    private val state = MutableStateFlow(ScanUiState())
    val uiState = state.asStateFlow()

    init {
        purposes.refresh()
    }

    fun choose(purpose: ScanPurposeDto) = state.update { if (it.busy) it else ScanUiState(purpose) }

    /** The camera reports one code on many frames; nothing is sent until the result is dismissed. */
    fun onCode(code: String) {
        val now = state.value
        val purpose = now.purpose ?: return
        if (code.isBlank() || now.busy || now.showingResult) return
        state.update { it.copy(busy = true) }
        viewModelScope.launch {
            val result = scan(ScanRequest(code.trim(), purpose.scanPurposeId))
            state.update {
                when (result) {
                    is ApiResult.Ok -> it.copy(busy = false, accepted = result.value)
                    is ApiResult.Problem -> it.copy(busy = false, rejected = result)
                }
            }
        }
    }

    fun next() = state.update { it.copy(accepted = null, rejected = null) }
}
