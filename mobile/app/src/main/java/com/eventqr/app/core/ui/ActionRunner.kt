package com.eventqr.app.core.ui

import com.eventqr.app.core.network.ApiResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Runs one server action at a time; a second tap while busy does nothing. */
class ActionRunner(private val scope: CoroutineScope) {
    private val busyState = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = busyState.asStateFlow()
    private val problemState = MutableStateFlow<ApiResult.Problem?>(null)
    val problem: StateFlow<ApiResult.Problem?> = problemState.asStateFlow()

    fun clear() {
        problemState.value = null
    }

    fun <T> run(call: suspend () -> ApiResult<T>, onProblem: (ApiResult.Problem) -> Boolean = { false }, onOk: (T) -> Unit = {}): Boolean {
        if (busyState.value) return false
        busyState.value = true
        problemState.value = null
        scope.launch {
            when (val result = call()) {
                is ApiResult.Ok -> onOk(result.value)
                is ApiResult.Problem -> if (!onProblem(result)) problemState.value = result
            }
            busyState.value = false
        }
        return true
    }
}
