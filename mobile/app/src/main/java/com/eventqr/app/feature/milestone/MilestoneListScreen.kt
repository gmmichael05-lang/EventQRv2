package com.eventqr.app.feature.milestone

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.eventqr.app.core.network.ApiResult
import com.eventqr.app.core.network.MilestoneSetDto
import com.eventqr.app.core.network.SetStatus
import com.eventqr.app.core.ui.AppCard
import com.eventqr.app.core.ui.AppScaffold
import com.eventqr.app.core.ui.EmptyState
import com.eventqr.app.core.ui.Eq
import com.eventqr.app.core.ui.IconLine
import com.eventqr.app.core.ui.LoadedPage
import com.eventqr.app.core.ui.Loader
import com.eventqr.app.core.ui.MilestoneTypeChip
import com.eventqr.app.core.ui.Notice
import com.eventqr.app.core.ui.PrimaryButton
import com.eventqr.app.core.ui.ProgressBar
import com.eventqr.app.core.ui.StatusChip
import com.eventqr.app.core.ui.Tone
import com.eventqr.app.core.ui.timeText

class MilestoneListViewModel(load: suspend () -> ApiResult<MilestoneSetDto>) : ViewModel() {
    val set = Loader(viewModelScope, load)
}

@Composable
fun MilestoneListScreen(vm: MilestoneListViewModel, onAdd: () -> Unit, onEdit: (Long) -> Unit, onBack: () -> Unit) {
    val state by vm.set.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        vm.set.refresh()
        onPauseOrDispose { }
    }
    val readOnly = state.data?.readOnly == true
    AppScaffold("Milestones", onBack, bottom = if (state.data != null && !readOnly) { { PrimaryButton("Add Milestone", onAdd, icon = Icons.Filled.Add) } } else null) { padding ->
        LoadedPage(state, padding, vm.set::refresh) { set ->
            AppCard {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text("Total weight", color = Eq.Muted)
                    if (set.setStatus == SetStatus.READY) StatusChip("Ready", Tone.GREEN) else StatusChip("Draft", Tone.AMBER)
                }
                Text("${set.totalWeight}% of 100%", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Eq.Indigo)
                ProgressBar(set.totalWeight)
                Text(
                    if (set.totalWeight == 100) "All 100% is assigned. Milestones are ready."
                    else "${100 - set.totalWeight}% remaining. Weights must total 100% before the event starts.",
                    color = Eq.Muted,
                )
            }
            if (readOnly) Notice("The event has started, so milestones are read-only.", icon = Icons.Outlined.Lock)
            Text("Milestones (${set.milestones.size})", fontWeight = FontWeight.SemiBold)
            if (set.milestones.isEmpty()) EmptyState("No milestones yet. Add the first one.")
            set.milestones.forEach { m ->
                AppCard(onClick = if (readOnly) null else ({ onEdit(m.milestoneId) })) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text(m.name, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        Text("${m.weightPct}%", fontWeight = FontWeight.Bold, color = Eq.Indigo)
                    }
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        MilestoneTypeChip(m.milestoneType)
                        if (readOnly) IconLine(Icons.Outlined.Lock, "Read-only") else IconLine(Icons.Outlined.Edit, "Edit", Eq.Violet)
                    }
                    if (m.openAt != null || m.closeAt != null) {
                        Text(listOfNotNull(m.openAt?.let { "Opens ${timeText(it)}" }, m.closeAt?.let { "Closes ${timeText(it)}" })
                            .joinToString(" · "), color = Eq.Muted, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
