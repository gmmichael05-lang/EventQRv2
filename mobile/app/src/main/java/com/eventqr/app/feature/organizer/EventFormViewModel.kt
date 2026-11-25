package com.eventqr.app.feature.organizer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eventqr.app.core.network.ApiResult
import com.eventqr.app.core.network.EventDto
import com.eventqr.app.core.network.EventRequest
import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EventFormState(
    val eventName: String = "",
    val description: String = "",
    val venue: String = "",
    val startsAt: Instant? = null,
    val endsAt: Instant? = null,
    val loading: Boolean = false,
    val busy: Boolean = false,
    val saved: Boolean = false,
    val errors: Map<String, String> = emptyMap(),
    val problem: ApiResult.Problem? = null,
)

class EventFormViewModel(
    private val load: (suspend () -> ApiResult<EventDto>)?,
    private val save: suspend (EventRequest) -> ApiResult<EventDto>,
) : ViewModel() {
    private val state = MutableStateFlow(EventFormState(loading = load != null))
    val uiState = state.asStateFlow()
    val editing = load != null

    init {
        reload()
    }

    fun reload() {
        val fetch = load ?: return
        state.update { it.copy(loading = true, problem = null) }
        viewModelScope.launch {
            when (val result = fetch()) {
                is ApiResult.Ok -> state.value = result.value.let {
                    EventFormState(it.eventName, it.description.orEmpty(), it.venue, it.startsAt, it.endsAt)
                }
                is ApiResult.Problem -> state.update { it.copy(problem = result) }
            }
        }
    }

    fun onName(v: String) = state.update { it.copy(eventName = v, errors = it.errors - "eventName") }
    fun onDescription(v: String) = state.update { it.copy(description = v, errors = it.errors - "description") }
    fun onVenue(v: String) = state.update { it.copy(venue = v, errors = it.errors - "venue") }
    fun onStart(v: Instant) = state.update { it.copy(startsAt = v, errors = it.errors - "startsAt" - "endsAt") }
    fun onEnd(v: Instant) = state.update { it.copy(endsAt = v, errors = it.errors - "endsAt") }

    fun submit() {
        val form = state.value
        if (form.busy || form.loading) return
        val start = form.startsAt
        val end = form.endsAt
        val errors = buildMap {
            if (form.eventName.isBlank()) put("eventName", "Enter the event name.")
            if (form.venue.isBlank()) put("venue", "Enter the venue.")
            if (start == null) put("startsAt", "Choose the start time.")
            if (end == null) put("endsAt", "Choose the end time.")
            else if (start != null && !end.isAfter(start)) put("endsAt", "The end must be after the start.")
        }
        state.update { it.copy(errors = errors, problem = null) }
        if (errors.isNotEmpty() || start == null || end == null) return
        state.update { it.copy(busy = true) }
        viewModelScope.launch {
            val request = EventRequest(form.eventName.trim(), form.description.trim().ifEmpty { null }, form.venue.trim(), start, end)
            when (val result = save(request)) {
                is ApiResult.Ok -> state.update { it.copy(busy = false, saved = true) }
                is ApiResult.Failure -> state.update {
                    it.copy(busy = false, errors = result.fieldErrors, problem = result.takeIf { r -> r.fieldErrors.isEmpty() })
                }
                is ApiResult.NetworkError -> state.update { it.copy(busy = false, problem = result) }
            }
        }
    }
}
