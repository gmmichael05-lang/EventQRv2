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

class EventListViewModel(load: suspend () -> ApiResult<List<EventDto>>) : ViewModel() {
    val events = Loader(viewModelScope, load)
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
