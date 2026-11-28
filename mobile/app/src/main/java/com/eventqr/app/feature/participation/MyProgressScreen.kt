package com.eventqr.app.feature.participation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.eventqr.app.core.network.ApiResult
import com.eventqr.app.core.network.MilestoneState
import com.eventqr.app.core.network.MyMilestoneDto
import com.eventqr.app.core.network.MyProgressDto
import com.eventqr.app.core.network.ParticipationState
import com.eventqr.app.core.network.PauseResultDto
import com.eventqr.app.core.network.SetStatus
import com.eventqr.app.core.ui.ActionRunner
import com.eventqr.app.core.ui.AppCard
import com.eventqr.app.core.ui.AppScaffold
import com.eventqr.app.core.ui.EmptyState
import com.eventqr.app.core.ui.Eq
import com.eventqr.app.core.ui.LoadedPage
import com.eventqr.app.core.ui.Loader
import com.eventqr.app.core.ui.MilestoneStateChip
import com.eventqr.app.core.ui.Notice
import com.eventqr.app.core.ui.NoticeKind
import com.eventqr.app.core.ui.ParticipationChip
import com.eventqr.app.core.ui.PrimaryButton
import com.eventqr.app.core.ui.ProblemNotice
import com.eventqr.app.core.ui.ProgressBar
import com.eventqr.app.core.ui.SecondaryButton
import com.eventqr.app.core.ui.timeText
import com.eventqr.app.core.ui.typeLabel
import kotlinx.coroutines.launch

class MyProgressViewModel(
    load: suspend () -> ApiResult<MyProgressDto>,
    private val pause: suspend () -> ApiResult<PauseResultDto>,
) : ViewModel() {
    val progress = Loader(viewModelScope, load)
    val action = ActionRunner(viewModelScope)

    fun pause(onPaused: () -> Unit) = action.run({ pause.invoke() }) {
        progress.refresh()
        onPaused()
    }
}

@Composable
fun MyProgressScreen(
    vm: MyProgressViewModel,
    eventEnded: Boolean,
    onMilestone: (Long) -> Unit,
    onPaused: () -> Unit,
    onBack: () -> Unit,
) {
    val state by vm.progress.state.collectAsStateWithLifecycle()
    val busy by vm.action.busy.collectAsStateWithLifecycle()
    val problem by vm.action.problem.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var confirm by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        vm.progress.refresh()
        onPauseOrDispose { }
    }
    val p = state.data
    AppScaffold(
        "My Progress", onBack, snackbar = snackbar,
        bottom = when {
            p == null || !p.milestonesEnabled || eventEnded -> null
            p.status == ParticipationState.ACTIVE -> { { SecondaryButton("Request Pause", { confirm = true }, icon = Icons.Outlined.Pause) } }
            p.status == ParticipationState.PAUSED -> { { PrimaryButton("Show My QR to a Marshal", onPaused) } }
            else -> null
        },
    ) { padding ->
        LoadedPage(state, padding, vm.progress::refresh) { data ->
            if (!data.milestonesEnabled) {
                EmptyState("This event uses attendance only. Your certificate is based on check-in.")
                return@LoadedPage
            }
            problem?.let { ProblemNotice(it) }
            ProgressCard(data)
            when {
                data.status == ParticipationState.PAUSED -> Notice(
                    "Your progress is paused. Remaining milestones are locked until a marshal resumes you.",
                    icon = Icons.Outlined.Lock, kind = NoticeKind.WARN,
                )
                data.status == ParticipationState.NOT_STARTED -> Notice("Check in at the event first. Show your QR code to staff at the entrance.")
                data.setStatus == SetStatus.DRAFT -> Notice("The organizer is still setting up milestones.", kind = NoticeKind.WARN)
            }
            Text("Milestones", fontWeight = FontWeight.SemiBold)
            data.milestones.forEach { m ->
                MilestoneRow(m) {
                    when (m.state) {
                        MilestoneState.LOCKED -> scope.launch { snackbar.showSnackbar("Locked while paused. See a marshal to resume.") }
                        else -> onMilestone(m.milestoneId)
                    }
                }
            }
        }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            icon = { Icon(Icons.Outlined.Pause, null, tint = Color(0xFFB91C1C)) },
            title = { Text("Pause your progress?") },
            text = {
                Text("Pause before you leave the venue. Your completed milestones stay counted, but the rest are locked " +
                    "until a marshal enters the event code to resume you.")
            },
            confirmButton = { TextButton({ confirm = false; vm.pause(onPaused) }, enabled = !busy) { Text("Pause") } },
            dismissButton = { TextButton({ confirm = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun ProgressCard(p: MyProgressDto) = AppCard {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Your progress", color = Eq.Muted)
            Text("${p.progressPct}%", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Eq.Indigo)
        }
        ParticipationChip(p.status)
    }
    ProgressBar(p.progressPct, muted = p.status == ParticipationState.PAUSED)
    Text("${p.completedCount} of ${p.totalCount} milestones completed", color = Eq.Muted, style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun MilestoneRow(m: MyMilestoneDto, onClick: () -> Unit) = AppCard(onClick = onClick) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        val (icon, bg, tint) = when (m.state) {
            MilestoneState.COMPLETED -> Triple(Icons.Filled.Check, Color(0xFFDCFCE7), Color(0xFF166534))
            MilestoneState.OPEN -> Triple(Icons.Outlined.RadioButtonChecked, Color(0xFFEDE9FE), Eq.Violet)
            MilestoneState.CLOSED -> Triple(Icons.Filled.Close, Color(0xFFFEE2E2), Color(0xFFB91C1C))
            MilestoneState.LOCKED -> Triple(Icons.Outlined.Lock, Color(0xFFE5E7EB), Eq.Muted)
            MilestoneState.UPCOMING -> Triple(Icons.Outlined.Schedule, Color(0xFFE5E7EB), Eq.Muted)
        }
        Box(Modifier.size(40.dp).clip(CircleShape).background(bg), Alignment.Center) { Icon(icon, null, tint = tint) }
        Column(Modifier.weight(1f)) {
            Text(m.name, fontWeight = FontWeight.SemiBold)
            Text("${typeLabel(m.milestoneType)} · ${timeText(m.openAt)}–${timeText(m.closeAt)}", color = Eq.Muted,
                style = MaterialTheme.typography.bodySmall)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text("${m.weightPct}%", fontWeight = FontWeight.Bold, color = Eq.Indigo)
            MilestoneStateChip(m.state)
        }
    }
}
