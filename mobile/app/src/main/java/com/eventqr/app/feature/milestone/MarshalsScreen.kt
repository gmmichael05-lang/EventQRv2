package com.eventqr.app.feature.milestone

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.eventqr.app.core.network.ApiResult
import com.eventqr.app.core.network.StaffRoleDto
import com.eventqr.app.core.ui.ActionRunner
import com.eventqr.app.core.ui.AppCard
import com.eventqr.app.core.ui.AppScaffold
import com.eventqr.app.core.ui.EmptyState
import com.eventqr.app.core.ui.Eq
import com.eventqr.app.core.ui.InitialsAvatar
import com.eventqr.app.core.ui.LoadedPage
import com.eventqr.app.core.ui.Loader
import com.eventqr.app.core.ui.Notice
import com.eventqr.app.core.ui.ProblemNotice
import com.eventqr.app.core.ui.SecondaryButton
import com.eventqr.app.core.ui.StatusChip
import com.eventqr.app.core.ui.Tone

class MarshalsViewModel(
    load: suspend () -> ApiResult<List<StaffRoleDto>>,
    private val assign: suspend (Long) -> ApiResult<*>,
    private val remove: suspend (Long) -> ApiResult<*>,
) : ViewModel() {
    val staff = Loader(viewModelScope, load)
    val action = ActionRunner(viewModelScope)

    fun assign(staffAssignmentId: Long) = action.run({ assign.invoke(staffAssignmentId) }) { staff.refresh() }
    fun remove(marshalAssignmentId: Long) = action.run({ remove.invoke(marshalAssignmentId) }) { staff.refresh() }
}

@Composable
fun MarshalsScreen(vm: MarshalsViewModel, onStaff: () -> Unit, onBack: () -> Unit) {
    val state by vm.staff.state.collectAsStateWithLifecycle()
    val busy by vm.action.busy.collectAsStateWithLifecycle()
    val problem by vm.action.problem.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        vm.staff.refresh()
        onPauseOrDispose { }
    }
    AppScaffold("Marshals", onBack, bottom = { SecondaryButton("Go to Staff Assignment", onStaff) }) { padding ->
        LoadedPage(state, padding, vm.staff::refresh) { staff ->
            Notice("Marshals are chosen from the event's assigned staff. A marshal can only check pauses and resume attendees.")
            problem?.let { ProblemNotice(it) }
            val marshals = staff.count { it.marshal }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                Text("Assigned staff (${staff.size})", fontWeight = FontWeight.SemiBold)
                Text("$marshals marshal${if (marshals == 1) "" else "s"} · ${staff.size - marshals} staff", color = Eq.Muted)
            }
            if (staff.isEmpty()) EmptyState("No staff assigned yet. Assign staff to this event first, then come back to choose marshals.")
            staff.forEach { s ->
                AppCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        InitialsAvatar(s.fullName)
                        Column(Modifier.weight(1f)) {
                            Text(s.fullName, fontWeight = FontWeight.SemiBold)
                            if (s.marshal) StatusChip("Marshal", Tone.VIOLET) else StatusChip("Staff", Tone.GRAY)
                        }
                        if (s.marshal) {
                            OutlinedButton({ s.marshalAssignmentId?.let(vm::remove) }, enabled = !busy) { Text("Remove", color = Eq.ErrorInk) }
                        } else {
                            OutlinedButton({ vm.assign(s.staffAssignmentId) }, enabled = !busy) { Text("Assign Marshal") }
                        }
                    }
                }
            }
        }
    }
}
