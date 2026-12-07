package com.eventqr.app.feature.marshal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eventqr.app.core.network.EntryType
import com.eventqr.app.core.network.ParticipationState
import com.eventqr.app.core.qr.QrScannerView
import com.eventqr.app.core.ui.AppCard
import com.eventqr.app.core.ui.AppScaffold
import com.eventqr.app.core.ui.AppTextField
import com.eventqr.app.core.ui.Eq
import com.eventqr.app.core.ui.EventCard
import com.eventqr.app.core.ui.IconLine
import com.eventqr.app.core.ui.InitialsAvatar
import com.eventqr.app.core.ui.Notice
import com.eventqr.app.core.ui.NoticeKind
import com.eventqr.app.core.ui.Page
import com.eventqr.app.core.ui.ParticipationChip
import com.eventqr.app.core.ui.PrimaryButton
import com.eventqr.app.core.ui.ProblemNotice
import com.eventqr.app.core.ui.ProgressBar
import com.eventqr.app.core.ui.SecondaryButton
import com.eventqr.app.core.ui.SectionTitle
import com.eventqr.app.core.ui.StatusChip
import com.eventqr.app.core.ui.Tone
import com.eventqr.app.core.ui.timeText

@Composable
fun MarshalModeScreen(vm: MarshalModeViewModel, eventName: String, onBack: () -> Unit) {
    val s by vm.state.collectAsStateWithLifecycle()
    val recent by vm.recent.state.collectAsStateWithLifecycle()
    val eventCode by vm.code.state.collectAsStateWithLifecycle()
    var typed by rememberSaveable { mutableStateOf("") }
    var askedForCamera by rememberSaveable { mutableStateOf(false) }
    val a = s.attendee
    AppScaffold(
        if (a != null) "Attendee Status" else "Marshal Mode", onBack,
        bottom = when {
            s.done != null || (s.problem != null && a == null && !s.scanning) -> { { PrimaryButton("Scan Next", { typed = ""; vm.scanNext() }) } }
            a == null -> null
            else -> {
                {
                    val paused = a.status == ParticipationState.PAUSED
                    if (paused && a.pause?.checkStatus == "PENDING") PrimaryButton("Confirm Pause", vm::confirmPause, busy = s.busy)
                    if (paused) SecondaryButton("Resume Attendee", vm::openCodeDialog, enabled = !s.busy)
                    if (!paused) SecondaryButton("Log Exit Without Pause", vm::logExit, enabled = !s.busy)
                    SecondaryButton("Scan Next", { typed = ""; vm.scanNext() }, enabled = !s.busy)
                }
            }
        },
    ) { padding ->
        Page(padding) {
            EventCard(eventName, listOf(null to "Exit check")) { StatusChip("Marshal", Tone.VIOLET) }
            s.problem?.let { ProblemNotice(it) }
            s.done?.let { Notice(it, icon = Icons.Outlined.CheckCircle) }
            if (a != null && s.done == null) {
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        InitialsAvatar(a.attendeeName)
                        Column(Modifier.weight(1f)) {
                            Text(a.attendeeName, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                            Text(a.eventName, color = Eq.Muted)
                        }
                        ParticipationChip(a.status)
                    }
                    HorizontalDivider(color = Eq.Border)
                    a.pause?.let { p ->
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Text("Paused at", color = Eq.Muted); Text(timeText(p.pausedAt), fontWeight = FontWeight.SemiBold) }
                    }
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Text(if (a.status == ParticipationState.PAUSED) "Frozen progress" else "Progress", color = Eq.Muted)
                        Text("${a.progressPct}%", fontWeight = FontWeight.Bold, color = Eq.Indigo)
                    }
                    ProgressBar(a.progressPct, muted = a.status == ParticipationState.PAUSED)
                    a.pause?.let { p ->
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Text("Check status", color = Eq.Muted)
                            if (p.checkStatus == "CHECKED") StatusChip("Checked", Tone.GREEN) else StatusChip("Not checked", Tone.AMBER)
                        }
                        if (p.checkStatus != "CHECKED") Text("Confirm the pause once the attendee is at the exit.", color = Eq.Muted,
                            style = MaterialTheme.typography.bodySmall)
                    }
                    if (a.status != ParticipationState.PAUSED) {
                        Notice("Attendee is not paused. Ask the attendee to request a pause, or log the exit.", kind = NoticeKind.WARN)
                    }
                }
            }
            if (s.scanning) {
                AppCard {
                    SectionTitle("Check an attendee at the exit")
                    Text("Scan the attendee's QR credential to confirm their pause, resume them, or log their exit. " +
                        "Your scan time is recorded for marshal-time reports.", color = Eq.Muted)
                }
                AppCard {
                    SectionTitle("Event code")
                    val c = eventCode.data?.code
                    if (c != null) {
                        Text(c, style = MaterialTheme.typography.headlineMedium, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        Text("Use this code to resume an attendee.", color = Eq.Muted)
                    } else {
                        Text(if (eventCode.data?.codeSet == true) "The organizer needs to set a new code to show it here." else "The organizer has not set the event code yet.", color = Eq.Muted)
                    }
                }
                QrScannerView(vm::onCode, askedForCamera, { askedForCamera = true })
                AppCard {
                    AppTextField(
                        "Or type the code", typed, { typed = it },
                        keyboard = KeyboardOptions(imeAction = ImeAction.Search),
                        onDone = KeyboardActions(onSearch = { vm.onCode(typed) }),
                    )
                    SecondaryButton("Look Up", { vm.onCode(typed) }, enabled = typed.isNotBlank())
                }
            }
            if (s.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            val actions = recent.data.orEmpty()
            if (s.scanning && actions.isNotEmpty()) {
                SectionTitle("Recent actions")
                actions.take(10).forEach { r ->
                    AppCard {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(r.attendeeName ?: "Unknown code", fontWeight = FontWeight.SemiBold)
                                Text(timeText(r.createdAt), color = Eq.Muted)
                            }
                            when (r.entryType) {
                                EntryType.PAUSE_CHECKED -> StatusChip("Pause checked", Tone.GREEN)
                                EntryType.RESUME -> StatusChip("Resumed", Tone.BLUE)
                                EntryType.EXIT_WITHOUT_PAUSE -> StatusChip("Exit logged without pause", Tone.AMBER)
                                else -> StatusChip("Refused", Tone.RED)
                            }
                        }
                    }
                }
            }
        }
    }
    if (s.codeDialog) {
        var code by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = vm::closeCodeDialog,
            title = { Text("Enter the event code") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Resume ${a?.attendeeName ?: "the attendee"} with the code the organizer gave the marshals.", color = Eq.Muted)
                    AppTextField("Event code", code, { code = it }, secret = true, error = s.codeMessage,
                        keyboard = KeyboardOptions(keyboardType = KeyboardType.Password))
                }
            },
            confirmButton = { TextButton({ vm.resume(code) }, enabled = !s.busy) { Text("Resume") } },
            dismissButton = { TextButton(vm::closeCodeDialog) { Text("Cancel") } },
        )
    }
}
