package com.eventqr.app.core.ui

import com.eventqr.app.core.network.ApiResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** [problem] together with [data] means the data shown was not updated. */
data class LoadState<T>(
    val loading: Boolean = true,
    val data: T? = null,
    val problem: ApiResult.Problem? = null,
)

class Loader<T>(private val scope: CoroutineScope, private val fetch: suspend () -> ApiResult<T>) {
    private val mutable = MutableStateFlow(LoadState<T>())
    val state: StateFlow<LoadState<T>> = mutable.asStateFlow()
    private var job: Job? = null

    fun refresh() {
        job?.cancel()
        mutable.value = mutable.value.copy(loading = true)
        job = scope.launch {
            mutable.value = when (val result = fetch()) {
                is ApiResult.Ok -> LoadState(loading = false, data = result.value)
                is ApiResult.Problem -> LoadState(loading = false, data = mutable.value.data, problem = result)
            }
        }
    }

    fun set(value: T) {
        mutable.value = LoadState(loading = false, data = value)
    }
}
