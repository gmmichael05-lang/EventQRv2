package com.eventqr.app.feature.milestone

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.eventqr.app.core.network.ApiResult
import com.eventqr.app.core.network.EventDto
import com.eventqr.app.core.network.SetStatus
import com.eventqr.app.core.network.SettingDto
import com.eventqr.app.core.ui.ActionRunner
import com.eventqr.app.core.ui.AppCard
import com.eventqr.app.core.ui.AppScaffold
import com.eventqr.app.core.ui.Eq
import com.eventqr.app.core.ui.EventCard
import com.eventqr.app.core.ui.LoadedPage
import com.eventqr.app.core.ui.Loader
import com.eventqr.app.core.ui.Notice
import com.eventqr.app.core.ui.NoticeKind
import com.eventqr.app.core.ui.PrimaryButton
import com.eventqr.app.core.ui.ProblemNotice
import com.eventqr.app.core.ui.SectionTitle
import com.eventqr.app.core.ui.StatTile
import com.eventqr.app.core.ui.StatusChip
import com.eventqr.app.core.ui.Tone

class MilestoneSettingsViewModel(
    load: suspend () -> ApiResult<Pair<EventDto, SettingDto>>,
    private val save: suspend (Boolean) -> ApiResult<SettingDto>,
) : ViewModel() {
    val state = Loader(viewModelScope, load)
    val action = ActionRunner(viewModelScope)

    fun toggle(enabled: Boolean) {
        val event = state.state.value.data?.first ?: return
        action.run({ save(enabled) }) { state.set(event to it) }
    }
}

@Composable
fun MilestoneSettingsScreen(vm: MilestoneSettingsViewModel, onMilestones: () -> Unit, onBack: () -> Unit) {
    val loaded by vm.state.state.collectAsStateWithLifecycle()
    val busy by vm.action.busy.collectAsStateWithLifecycle()
    val problem by vm.action.problem.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        vm.state.refresh()
        onPauseOrDispose { }
    }
    val enabled = loaded.data?.second?.milestonesEnabled == true
    AppScaffold(
        "Milestone Settings", onBack,
        bottom = if (enabled) { { PrimaryButton("Manage Milestones", onMilestones) } } else null,
    ) { padding ->
        LoadedPage(loaded, padding, vm.state::refresh) { (event, s) ->
            EventCard(event)
            problem?.let { ProblemNotice(it) }
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Flag, null, tint = Eq.Violet)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Milestones", fontWeight = FontWeight.SemiBold)
                        Text(if (s.milestonesEnabled) "Enabled" else "Disabled", color = Eq.Muted)
                    }
                    Switch(
                        checked = s.milestonesEnabled,
                        onCheckedChange = vm::toggle,
                        enabled = !busy && !s.locked && !(s.eventStarted && !s.milestonesEnabled),
                        modifier = Modifier.semantics { contentDescription = "Milestones" },
                    )
                }
                Text(
                    "Turn on milestones to verify that attendees stay and take part. Leave them off to keep the " +
                        "current attendance-only certificate.",
                    color = Eq.Muted,
                )
                if (s.locked) {
                    Notice("This setting is locked because attendees have already completed milestones.", icon = Icons.Outlined.Lock,
                        kind = NoticeKind.WARN)
                } else if (s.eventStarted && !s.milestonesEnabled) {
                    Notice("The event has started, so milestones can no longer be turned on.", kind = NoticeKind.WARN)
                }
            }
            AppCard {
                SectionTitle("How certificates are issued")
                IssueOption(Icons.Outlined.QrCode2, "Attendance only",
                    "Certificate is issued once check-in is verified. This is the existing behavior.", !s.milestonesEnabled)
                IssueOption(Icons.Outlined.TaskAlt, "Milestone-based",
                    "The certificate type follows the milestones each attendee completes. Attendees who complete none " +
                        "still receive an Attendance certificate.", s.milestonesEnabled)
            }
            if (s.milestonesEnabled) {
                AppCard {
                    SectionTitle("Milestone Summary")
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatTile("${s.milestoneCount}", "Milestones", Modifier.weight(1f))
                        StatTile("${s.totalWeight}%", "Total weight", Modifier.weight(1f))
                    }
                    if (s.setStatus == SetStatus.DRAFT) {
                        Notice("Weights must total 100% before the event starts.", kind = NoticeKind.WARN)
                    }
                }
            }
        }
    }
}

@Composable
private fun IssueOption(icon: ImageVector, title: String, text: String, active: Boolean) = Surface(
    Modifier.fillMaxWidth(), RoundedCornerShape(12.dp), if (active) Color(0xFFF5F3FF) else Color.White,
    border = BorderStroke(1.dp, if (active) Eq.Violet else Eq.Border),
) {
    Row(Modifier.padding(12.dp)) {
        Icon(icon, null, tint = if (active) Eq.Violet else Eq.Muted)
        Spacer(Modifier.width(12.dp))
        Column {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                if (active) StatusChip("Active", Tone.VIOLET)
            }
            Text(text, color = Eq.Muted, style = MaterialTheme.typography.bodySmall)
        }
    }
}
