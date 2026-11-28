package com.eventqr.app.feature.organizer

import com.eventqr.app.core.network.AttendeeDto
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.eventqr.app.core.network.AddPurposeRequest
import com.eventqr.app.core.network.AddStaffRequest
import com.eventqr.app.core.network.ApiResult
import com.eventqr.app.core.network.ApiService
import com.eventqr.app.core.network.PurposeType
import com.eventqr.app.core.network.StaffDto
import com.eventqr.app.core.network.apiCall
import com.eventqr.app.core.ui.AppCard
import com.eventqr.app.core.ui.AppScaffold
import com.eventqr.app.core.ui.AppTextField
import com.eventqr.app.core.ui.DateTimeField
import com.eventqr.app.core.ui.EmptyState
import com.eventqr.app.core.ui.Eq
import com.eventqr.app.core.ui.InitialsAvatar
import com.eventqr.app.core.ui.LoadedPage
import com.eventqr.app.core.ui.Loader
import com.eventqr.app.core.ui.Page
import com.eventqr.app.core.ui.PrimaryButton
import com.eventqr.app.core.ui.ProblemNotice
import com.eventqr.app.core.ui.SecondaryButton
import com.eventqr.app.core.ui.StatusChip
import com.eventqr.app.core.ui.Tone
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@Composable
fun EventFormScreen(vm: EventFormViewModel, onBack: () -> Unit) {
    val ui by vm.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(ui.saved) { if (ui.saved) onBack() }
    AppScaffold(
        if (vm.editing) "Edit Event" else "Create Event",
        onBack,
        bottom = { PrimaryButton("Save Event", vm::submit, enabled = !ui.loading, busy = ui.busy) },
    ) { padding ->
        Page(padding) {
            ui.problem?.let {
                ProblemNotice(it)
                if (ui.loading) SecondaryButton("Try again", vm::reload)
            }
            if (ui.loading) return@Page
            AppCard {
                AppTextField("Event name", ui.eventName, vm::onName, error = ui.errors["eventName"], keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
                AppTextField("Venue", ui.venue, vm::onVenue, error = ui.errors["venue"], keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
                AppTextField("Description (optional)", ui.description, vm::onDescription, error = ui.errors["description"], singleLine = false)
            }
            AppCard {
                DateTimeField("Starts", ui.startsAt, vm::onStart, error = ui.errors["startsAt"])
                DateTimeField("Ends", ui.endsAt, vm::onEnd, error = ui.errors["endsAt"])
            }
        }
    }
}

/** A list with one add form, used by Staff and Scan Purposes. */
class AddListViewModel<T>(
    fetch: suspend () -> ApiResult<T>,
    private val add: suspend (String) -> ApiResult<*>,
    private val remove: suspend (Long) -> ApiResult<*> = { ApiResult.NetworkError },
) : ViewModel() {
    val list = Loader(viewModelScope, fetch)
    private val textState = MutableStateFlow("")
    val text = textState.asStateFlow()
    private val busyState = MutableStateFlow(false)
    val busy = busyState.asStateFlow()
    private val problemState = MutableStateFlow<ApiResult.Problem?>(null)
    val problem = problemState.asStateFlow()

    init {
        list.refresh()
    }

    fun onText(v: String) {
        textState.value = v
    }

    fun submit() {
        val value = textState.value.trim()
        if (value.isEmpty()) return
        run(clear = true) { add(value) }
    }

    fun remove(id: Long) = run(clear = false) { remove.invoke(id) }

    private fun run(clear: Boolean, call: suspend () -> ApiResult<*>) {
        if (busyState.value) return
        busyState.value = true
        problemState.value = null
        viewModelScope.launch {
            when (val result = call()) {
                is ApiResult.Ok -> if (clear) textState.value = ""
                is ApiResult.Problem -> problemState.value = result
            }
            busyState.value = false
            list.refresh()
        }
    }
}

@Composable
fun StaffScreen(vm: AddListViewModel<List<StaffDto>>, onBack: () -> Unit) {
    val state by vm.list.state.collectAsStateWithLifecycle()
    val text by vm.text.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val problem by vm.problem.collectAsStateWithLifecycle()
    var removing by remember { mutableStateOf<StaffDto?>(null) }
    AppScaffold("Staff", onBack) { padding ->
        LoadedPage(state, padding, vm.list::refresh) { staff ->
            AppCard {
                AppTextField("Staff email", text, vm::onText, keyboard = KeyboardOptions(keyboardType = KeyboardType.Email))
                PrimaryButton("Add Staff", vm::submit, enabled = text.isNotBlank(), busy = busy)
            }
            problem?.let { ProblemNotice(it) }
            Text("Assigned staff (${staff.size})", fontWeight = FontWeight.SemiBold)
            if (staff.isEmpty()) EmptyState("No staff assigned yet.")
            staff.forEach { s ->
                AppCard {
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                        InitialsAvatar(s.fullName)
                        Column(Modifier.weight(1f)) {
                            Text(s.fullName, fontWeight = FontWeight.SemiBold)
                            Text(s.email, color = Eq.Muted)
                        }
                        TextButton({ removing = s }) { Text("Remove", color = Eq.ErrorInk) }
                    }
                }
            }
        }
    }
    removing?.let { s ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text("Remove ${s.fullName}?") },
            text = { Text("They lose scanning access to this event at once.") },
            confirmButton = {
                TextButton({
                    vm.remove(s.assignmentId)
                    removing = null
                }) { Text("Remove", color = Eq.ErrorInk) }
            },
            dismissButton = { TextButton({ removing = null }) { Text("Cancel") } },
        )
    }
}

@Composable
fun ScanPurposesScreen(vm: AddListViewModel<List<com.eventqr.app.core.network.ScanPurposeDto>>, onBack: () -> Unit) {
    val state by vm.list.state.collectAsStateWithLifecycle()
    val text by vm.text.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val problem by vm.problem.collectAsStateWithLifecycle()
    AppScaffold("Scan Purposes", onBack) { padding ->
        LoadedPage(state, padding, vm.list::refresh) { purposes ->
            AppCard {
                AppTextField("Booth or session name", text, vm::onText, keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
                PrimaryButton("Add Booth or Session", vm::submit, enabled = text.isNotBlank(), busy = busy)
            }
            problem?.let { ProblemNotice(it) }
            purposes.forEach { p ->
                AppCard {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text(p.name, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        when (p.purposeType) {
                            PurposeType.ENTRY -> StatusChip("Entry", Tone.BLUE)
                            PurposeType.ATTENDANCE -> StatusChip("Attendance", Tone.GREEN)
                            PurposeType.VISIT -> StatusChip("Booth or session", Tone.VIOLET)
                        }
                    }
                }
            }
        }
    }
}

class RegistrationsViewModel(load: suspend () -> ApiResult<List<AttendeeDto>>) : ViewModel() {
    val list = Loader(viewModelScope, load)

    init {
        list.refresh()
    }
}

@Composable
fun RegistrationsScreen(vm: RegistrationsViewModel, onBack: () -> Unit) {
    val state by vm.list.state.collectAsStateWithLifecycle()
    AppScaffold("Registrations", onBack) { padding ->
        LoadedPage(state, padding, vm.list::refresh) { people ->
            Text("Registered attendees (${people.size})", fontWeight = FontWeight.SemiBold)
            if (people.isEmpty()) EmptyState("Nobody has registered yet.")
            people.forEach { p ->
                AppCard {
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                        InitialsAvatar(p.attendeeName)
                        Column {
                            Text(p.attendeeName, fontWeight = FontWeight.SemiBold)
                            Text(p.attendeeEmail, color = Eq.Muted)
                        }
                    }
                }
            }
        }
    }
}

fun staffViewModel(api: ApiService, eventId: Long) = AddListViewModel(
    fetch = { apiCall { api.staff(eventId) } },
    add = { apiCall { api.addStaff(eventId, AddStaffRequest(it)) } },
    remove = { apiCall { api.removeStaff(eventId, it) } },
)

fun purposesViewModel(api: ApiService, eventId: Long) = AddListViewModel(
    fetch = { apiCall { api.purposes(eventId) } },
    add = { apiCall { api.addPurpose(eventId, AddPurposeRequest(it)) } },
)
