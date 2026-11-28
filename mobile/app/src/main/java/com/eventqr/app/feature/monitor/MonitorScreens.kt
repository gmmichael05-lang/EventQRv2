package com.eventqr.app.feature.monitor

import com.eventqr.app.core.ui.plural
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.eventqr.app.core.network.ApiResult
import com.eventqr.app.core.network.AttendeeProgressDto
import com.eventqr.app.core.network.CertificateType
import com.eventqr.app.core.network.DashboardDto
import com.eventqr.app.core.network.EntryType
import com.eventqr.app.core.network.LogResult
import com.eventqr.app.core.network.ParticipationState
import com.eventqr.app.core.network.PauseHistoryDto
import com.eventqr.app.core.network.TimelineItemDto
import com.eventqr.app.core.ui.AppCard
import com.eventqr.app.core.ui.AppScaffold
import com.eventqr.app.core.ui.AppTextField
import com.eventqr.app.core.ui.EmptyState
import com.eventqr.app.core.ui.Eq
import com.eventqr.app.core.ui.ExportDialog
import com.eventqr.app.core.ui.FileSaver
import com.eventqr.app.core.ui.LoadedPage
import com.eventqr.app.core.ui.Loader
import com.eventqr.app.core.ui.ParticipationChip
import com.eventqr.app.core.ui.ProgressBar
import com.eventqr.app.core.ui.SectionTitle
import com.eventqr.app.core.ui.StatTile
import com.eventqr.app.core.ui.StatusChip
import com.eventqr.app.core.ui.Tone
import com.eventqr.app.core.ui.TypeChip
import com.eventqr.app.core.ui.durationText
import com.eventqr.app.core.ui.msText
import com.eventqr.app.core.ui.rememberFileSaver
import com.eventqr.app.core.ui.timeText
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.ResponseBody

// ---- Attendee Progress (UC-M03, organizer)

class AttendeeProgressViewModel(private val load: suspend (ParticipationState?, String, String) -> ApiResult<List<AttendeeProgressDto>>) : ViewModel() {
    private val filters = MutableStateFlow(Triple<ParticipationState?, String, String>(null, "", "progress_desc"))
    val filter = filters.asStateFlow()
    val list = Loader(viewModelScope) { filters.value.let { (s, q, sort) -> load(s, q, sort) } }

    fun status(s: ParticipationState?) { filters.value = filters.value.copy(first = s); list.refresh() }
    fun query(q: String) { filters.value = filters.value.copy(second = q) }
    fun toggleSort() {
        filters.value = filters.value.copy(third = if (filters.value.third == "progress_desc") "progress_asc" else "progress_desc")
        list.refresh()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AttendeeProgressScreen(vm: AttendeeProgressViewModel, onAttendee: (Long, String) -> Unit, onBack: () -> Unit) {
    val state by vm.list.state.collectAsStateWithLifecycle()
    val f by vm.filter.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) { vm.list.refresh(); onPauseOrDispose { } }
    LaunchedEffect(f.second) { delay(300); vm.list.refresh() }
    AppScaffold("Attendee Progress", onBack) { padding ->
        LoadedPage(state, padding, vm.list::refresh) { people ->
            AppTextField("Search attendees", f.second, vm::query)
            Text("Filter by status", color = Eq.Muted)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(f.first == null, { vm.status(null) }, { Text("All") })
                FilterChip(f.first == ParticipationState.NOT_STARTED, { vm.status(ParticipationState.NOT_STARTED) }, { Text("Not Started") })
                FilterChip(f.first == ParticipationState.ACTIVE, { vm.status(ParticipationState.ACTIVE) }, { Text("Active") })
                FilterChip(f.first == ParticipationState.PAUSED, { vm.status(ParticipationState.PAUSED) }, { Text("Paused") })
            }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text("Showing ${people.size} attendee${if (people.size == 1) "" else "s"}", color = Eq.Muted)
                TextButton(vm::toggleSort) {
                    Icon(Icons.Outlined.SwapVert, null)
                    Text(if (f.third == "progress_desc") "Progress: High to low" else "Progress: Low to high")
                }
            }
            if (people.isEmpty()) EmptyState("No attendees match.")
            people.forEach { p ->
                AppCard(onClick = { onAttendee(p.registrationId, p.attendeeName) }) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text(p.attendeeName, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        ParticipationChip(p.status)
                        Icon(Icons.Outlined.ChevronRight, null, tint = Eq.Muted)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ProgressBar(p.progressPct, Modifier.weight(1f))
                        Text("${p.progressPct}%", fontWeight = FontWeight.Bold, color = Eq.Indigo)
                    }
                }
            }
        }
    }
}

// ---- Milestone Dashboard (UC-M06)

class DashboardViewModel(load: suspend () -> ApiResult<DashboardDto>, val report: suspend (String) -> ResponseBody) : ViewModel() {
    val dashboard = Loader(viewModelScope, load)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(vm: DashboardViewModel, eventId: Long, onAttendee: (Long, String) -> Unit, onBack: () -> Unit) {
    val state by vm.dashboard.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val saver: FileSaver = rememberFileSaver(snackbar)
    var exporting by rememberSaveable { mutableStateOf(false) }
    var search by rememberSaveable { mutableStateOf("") }
    LifecycleResumeEffect(Unit) { vm.dashboard.refresh(); onPauseOrDispose { } }
    AppScaffold("Milestone Dashboard", onBack, snackbar = snackbar, actions = {
        IconButton({ exporting = true }, enabled = !saver.busy) { Icon(Icons.Outlined.FileDownload, "Export") }
    }) { padding ->
        LoadedPage(state, padding, vm.dashboard::refresh) { d ->
            val s = d.summary
            Text("${d.eventName} · ${plural(s.attendees, "attendee")}", color = Eq.Muted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("${s.active}", "Active", Modifier.weight(1f))
                StatTile("${s.paused}", "Paused", Modifier.weight(1f))
                StatTile("${s.notStarted}", "Not started", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("${s.averageProgressPct}%", "Average progress", Modifier.weight(1f))
                StatTile("${s.flaggedAttempts}", "Flagged attempts", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile(msText(s.avgPauseCheckMs), "Avg pause check", Modifier.weight(1f))
                StatTile(msText(s.avgResumeMs), "Avg resume", Modifier.weight(1f))
            }
            AppCard {
                SectionTitle("Certificate types")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CertificateType.entries.forEach { t -> TypeChip(t, " ${s.countByType[t.name] ?: 0}") }
                }
            }
            SectionTitle("Attendees")
            AppTextField("Search attendees", search, { search = it })
            d.attendees.filter { search.isBlank() || it.attendeeName.contains(search.trim(), ignoreCase = true) }.forEach { a ->
                AppCard(onClick = { onAttendee(a.registrationId, a.attendeeName) }) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text(a.attendeeName, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        ParticipationChip(a.status)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ProgressBar(a.progressPct, Modifier.weight(1f))
                        Text("${a.progressPct}%", fontWeight = FontWeight.Bold, color = Eq.Indigo)
                    }
                    when {
                        a.finalType != null -> TypeChip(a.finalType)
                        a.proposedType != null -> TypeChip(a.proposedType, " (proposed)")
                        else -> StatusChip("No attendance record", Tone.GRAY)
                    }
                }
            }
        }
    }
    if (exporting) {
        ExportDialog("Export report", "Includes each attendee's status, progress, milestones, pauses and certificate type, " +
            "plus the summary figures.", { format ->
            exporting = false
            saver.save(format, "milestone-report-$eventId", vm.report)
        }, { exporting = false })
    }
}

// ---- Attendee Timeline

class TimelineViewModel(load: suspend () -> ApiResult<List<TimelineItemDto>>) : ViewModel() {
    val items = Loader(viewModelScope, load)

    init {
        items.refresh()
    }
}

@Composable
fun TimelineScreen(vm: TimelineViewModel, attendeeName: String, onBack: () -> Unit) {
    val state by vm.items.state.collectAsStateWithLifecycle()
    AppScaffold("Attendee Timeline", onBack) { padding ->
        LoadedPage(state, padding, vm.items::refresh) { items ->
            Text(attendeeName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(plural(items.size, "event"), color = Eq.Muted)
            if (items.isEmpty()) EmptyState("Nothing recorded yet.")
            items.forEach { i ->
                AppCard {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        when (i.kind) {
                            "ENTRY" -> StatusChip("Entry", Tone.BLUE)
                            "COMPLETION" -> StatusChip("Completion", Tone.GREEN)
                            "PAUSE" -> StatusChip("Pause", Tone.AMBER)
                            "CHECK" -> StatusChip("Check", Tone.VIOLET)
                            "RESUME" -> StatusChip("Resume", Tone.GREEN)
                            "WRONG_CODE" -> StatusChip("Wrong code", Tone.RED)
                            "EXIT_WITHOUT_PAUSE" -> StatusChip("Exit without pause", Tone.AMBER)
                            else -> StatusChip("Flag", Tone.RED)
                        }
                        Text(timeText(i.at), color = Eq.Muted)
                    }
                    Text(i.title + (i.detail?.let { " · $it" } ?: ""))
                }
            }
        }
    }
}

// ---- Pause History (UC-M11)

data class HistoryFilter(val type: EntryType? = null, val result: LogResult? = null, val marshal: Long? = null, val attendee: Long? = null)

class PauseHistoryViewModel(private val load: suspend (HistoryFilter) -> ApiResult<PauseHistoryDto>) : ViewModel() {
    private val filters = MutableStateFlow(HistoryFilter())
    val filter = filters.asStateFlow()
    val history = Loader(viewModelScope) { load(filters.value) }

    fun set(f: HistoryFilter) {
        filters.value = f
        history.refresh()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PauseHistoryScreen(vm: PauseHistoryViewModel, onBack: () -> Unit) {
    val state by vm.history.state.collectAsStateWithLifecycle()
    val f by vm.filter.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) { vm.history.refresh(); onPauseOrDispose { } }
    AppScaffold("Pause History", onBack) { padding ->
        LoadedPage(state, padding, vm.history::refresh) { h ->
            Text("Newest first", color = Eq.Muted)
            AppCard {
                SectionTitle("Filters")
                Text("Entry type", color = Eq.Muted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(null to "All", EntryType.PAUSE to "Pause", EntryType.PAUSE_CHECKED to "Check", EntryType.RESUME to "Resume",
                        EntryType.WRONG_CODE to "Wrong code", EntryType.LOCKED_ATTEMPT to "Locked attempt",
                        EntryType.UNAUTHORIZED_RESUME to "Refused resume", EntryType.EXIT_WITHOUT_PAUSE to "Exit", EntryType.CODE_CHANGED to "Code changed")
                        .forEach { (t, label) -> FilterChip(f.type == t, { vm.set(f.copy(type = t)) }, { Text(label) }) }
                }
                Text("Result", color = Eq.Muted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(null to "All", LogResult.ACCEPTED to "Success", LogResult.FLAGGED to "Flagged", LogResult.REJECTED to "Rejected")
                        .forEach { (r, label) -> FilterChip(f.result == r, { vm.set(f.copy(result = r)) }, { Text(label) }) }
                }
                if (h.marshals.isNotEmpty()) {
                    Text("Marshal", color = Eq.Muted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(f.marshal == null, { vm.set(f.copy(marshal = null)) }, { Text("All") })
                        h.marshals.forEach { m -> FilterChip(f.marshal == m.id, { vm.set(f.copy(marshal = m.id)) }, { Text(m.name ?: "Marshal") }) }
                    }
                }
                if (h.attendees.isNotEmpty()) {
                    Text("Attendee", color = Eq.Muted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(f.attendee == null, { vm.set(f.copy(attendee = null)) }, { Text("All") })
                        h.attendees.forEach { a -> FilterChip(f.attendee == a.id, { vm.set(f.copy(attendee = a.id)) }, { Text(a.name ?: "Attendee") }) }
                    }
                }
            }
            val totals = h.totals.filter { f.attendee == null || it.registrationId == f.attendee }
            totals.forEach { t ->
                AppCard {
                    Text(t.attendeeName, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatTile(durationText(t.totalPausedSec), "Total paused", Modifier.weight(1f))
                        StatTile("${t.flaggedAttempts}", "Flagged attempts", Modifier.weight(1f))
                    }
                    if (t.notResumed) StatusChip("Not resumed", Tone.AMBER)
                }
            }
            Text("Showing ${h.entries.size} of ${h.total} entries", color = Eq.Muted)
            if (h.entries.isEmpty()) EmptyState("No pause activity yet.")
            h.entries.forEach { e ->
                AppCard {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        StatusChip(entryLabel(e.entryType), entryTone(e.entryType))
                        Text(timeText(e.createdAt), color = Eq.Muted)
                    }
                    Text(e.attendeeName ?: "No attendee", fontWeight = FontWeight.SemiBold)
                    Text(
                        when {
                            e.entryType == EntryType.PAUSE -> "Requested by attendee"
                            e.marshalName != null -> "Marshal: ${e.marshalName}"
                            else -> "By ${e.actorName ?: "unknown"}"
                        },
                        color = Eq.Muted,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        when (e.result) {
                            LogResult.ACCEPTED -> StatusChip("Success", Tone.GREEN)
                            LogResult.FLAGGED -> StatusChip("Flagged", Tone.RED)
                            LogResult.REJECTED -> StatusChip("Rejected", Tone.RED)
                        }
                        e.detail?.let { Text(it, color = Eq.Muted, style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
        }
    }
}

private fun entryLabel(t: EntryType) = when (t) {
    EntryType.PAUSE -> "Pause"
    EntryType.PAUSE_CHECKED -> "Check"
    EntryType.RESUME -> "Resume"
    EntryType.WRONG_CODE -> "Wrong code"
    EntryType.LOCKED_ATTEMPT -> "Locked attempt"
    EntryType.UNAUTHORIZED_RESUME -> "Refused resume"
    EntryType.EXIT_WITHOUT_PAUSE -> "Exit without pause"
    EntryType.CODE_CHANGED -> "Code changed"
}

private fun entryTone(t: EntryType) = when (t) {
    EntryType.PAUSE, EntryType.EXIT_WITHOUT_PAUSE -> Tone.AMBER
    EntryType.PAUSE_CHECKED, EntryType.CODE_CHANGED -> Tone.VIOLET
    EntryType.RESUME -> Tone.BLUE
    else -> Tone.RED
}
