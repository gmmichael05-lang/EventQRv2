package com.eventqr.app.feature.events

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.eventqr.app.core.network.ApiResult
import com.eventqr.app.core.network.ApiService
import com.eventqr.app.core.network.EventDto
import com.eventqr.app.core.network.Phase
import com.eventqr.app.core.network.Role
import com.eventqr.app.core.network.UserDto
import com.eventqr.app.core.network.apiCall
import com.eventqr.app.core.ui.AppCard
import com.eventqr.app.core.ui.AppScaffold
import com.eventqr.app.core.ui.EmptyState
import com.eventqr.app.core.ui.EventCard
import com.eventqr.app.core.ui.IconLine
import com.eventqr.app.core.ui.LoadedPage
import com.eventqr.app.core.ui.Loader
import com.eventqr.app.core.ui.PrimaryButton
import com.eventqr.app.core.ui.ProblemNotice
import com.eventqr.app.core.ui.SecondaryButton
import com.eventqr.app.core.ui.StatusChip
import com.eventqr.app.core.ui.Tone
import com.eventqr.app.core.ui.eventTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class EventListViewModel(api: ApiService) : ViewModel() {
    val events = Loader(viewModelScope) { apiCall { api.events() } }
}

@Composable
fun PhaseChip(phase: Phase) = when (phase) {
    Phase.UPCOMING -> StatusChip("Upcoming", Tone.BLUE)
    Phase.RUNNING -> StatusChip("Happening now", Tone.GREEN)
    Phase.ENDED -> StatusChip("Ended", Tone.GRAY)
}

@Composable
fun EventListScreen(vm: EventListViewModel, user: UserDto, onEvent: (Long) -> Unit, onCreate: () -> Unit, onProfile: () -> Unit) {
    val state by vm.events.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        vm.events.refresh()
        onPauseOrDispose { }
    }
    AppScaffold(
        title = when (user.role) {
            Role.ORGANIZER -> "My Events"
            Role.STAFF -> "Assigned Events"
            Role.ATTENDEE -> "Events"
        },
        actions = {
            IconButton(vm.events::refresh) { Icon(Icons.Filled.Refresh, "Refresh") }
            IconButton(onProfile) { Icon(Icons.Outlined.AccountCircle, "Profile") }
        },
        bottom = if (user.role == Role.ORGANIZER) {
            { PrimaryButton("Create Event", onCreate, icon = Icons.Filled.Add) }
        } else null,
    ) { padding ->
        LoadedPage(state, padding, vm.events::refresh) { events ->
            if (events.isEmpty()) {
                EmptyState(
                    when (user.role) {
                        Role.ORGANIZER -> "You have no events yet. Create one to get started."
                        Role.STAFF -> "You are not assigned to any event yet. Ask the organizer to add you."
                        Role.ATTENDEE -> "There are no open events right now."
                    },
                )
            }
            events.forEach { e ->
                AppCard(onClick = { onEvent(e.eventId) }) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text(e.eventName, Modifier.weight(1f), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                        PhaseChip(e.phase)
                    }
                    IconLine(Icons.Outlined.CalendarToday, eventTime(e.startsAt, e.endsAt))
                    IconLine(Icons.Outlined.Place, e.venue)
                    if (user.role == Role.ATTENDEE && e.registrationId != null) StatusChip("Registered", Tone.VIOLET)
                }
            }
        }
    }
}

class EventDetailsViewModel(private val api: ApiService, private val eventId: Long) : ViewModel() {
    val event = Loader(viewModelScope) { apiCall { api.event(eventId) } }
    private val busyState = MutableStateFlow(false)
    val busy = busyState.asStateFlow()
    private val problemState = MutableStateFlow<ApiResult.Problem?>(null)
    val problem = problemState.asStateFlow()

    fun register() {
        if (busyState.value) return
        busyState.value = true
        problemState.value = null
        viewModelScope.launch {
            when (val result = apiCall { api.register(eventId) }) {
                is ApiResult.Ok -> event.set(result.value.event)
                is ApiResult.Problem -> {
                    problemState.value = result
                    event.refresh()
                }
            }
            busyState.value = false
        }
    }
}

/** What each role can open from an event. */
class EventLinks(
    val edit: () -> Unit,
    val staff: () -> Unit,
    val purposes: () -> Unit,
    val registrations: () -> Unit,
    val scan: () -> Unit,
    val qr: (Long) -> Unit,
    val certificate: (Long) -> Unit,
)

@Composable
fun EventDetailsScreen(vm: EventDetailsViewModel, user: UserDto, links: EventLinks, onBack: () -> Unit) {
    val state by vm.event.state.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val problem by vm.problem.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        vm.event.refresh()
        onPauseOrDispose { }
    }
    AppScaffold("Event", onBack) { padding ->
        LoadedPage(state, padding, vm.event::refresh) { e ->
            EventCard(e) { PhaseChip(e.phase) }
            problem?.let { ProblemNotice(it) }
            e.description?.let { AppCard { Text(it) } }
            when (user.role) {
                Role.ATTENDEE -> AttendeeActions(e, busy, vm::register, links)
                Role.STAFF -> PrimaryButton("Scan Attendees", links.scan, enabled = e.phase != Phase.ENDED)
                Role.ORGANIZER -> if (e.organizerId == user.userId) {
                    SecondaryButton("Registrations", links.registrations)
                    SecondaryButton("Staff", links.staff)
                    SecondaryButton("Scan Purposes", links.purposes)
                    SecondaryButton("Edit Event", links.edit, enabled = e.phase == Phase.UPCOMING)
                }
            }
        }
    }
}

@Composable
private fun AttendeeActions(e: EventDto, busy: Boolean, onRegister: () -> Unit, links: EventLinks) {
    val registration = e.registrationId
    when {
        registration == null && e.phase != Phase.ENDED -> PrimaryButton("Register", onRegister, busy = busy)
        registration == null -> EmptyState("You did not register for this event.")
        else -> {
            if (e.phase != Phase.ENDED) PrimaryButton("My QR Code", { links.qr(registration) })
            if (e.phase == Phase.ENDED) PrimaryButton("My Certificate", { links.certificate(registration) })
        }
    }
}
