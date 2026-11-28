package com.eventqr.app.feature.evaluation

import com.eventqr.app.core.ui.plural
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eventqr.app.core.network.CertificateType
import com.eventqr.app.core.network.GroupMeans
import com.eventqr.app.core.network.Ratio
import com.eventqr.app.core.ui.AppCard
import com.eventqr.app.core.ui.AppScaffold
import com.eventqr.app.core.ui.AppTextField
import com.eventqr.app.core.ui.EmptyState
import com.eventqr.app.core.ui.Eq
import com.eventqr.app.core.ui.ExportDialog
import com.eventqr.app.core.ui.LoadedPage
import com.eventqr.app.core.ui.Notice
import com.eventqr.app.core.ui.NoticeKind
import com.eventqr.app.core.ui.Page
import com.eventqr.app.core.ui.PrimaryButton
import com.eventqr.app.core.ui.ProblemNotice
import com.eventqr.app.core.ui.ProgressBar
import com.eventqr.app.core.ui.SecondaryButton
import com.eventqr.app.core.ui.SectionTitle
import com.eventqr.app.core.ui.StatTile
import com.eventqr.app.core.ui.StatusChip
import com.eventqr.app.core.ui.Tone
import com.eventqr.app.core.ui.certificateLabel
import com.eventqr.app.core.ui.msText
import com.eventqr.app.core.ui.rememberFileSaver

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun EvaluationScreen(vm: EvaluationViewModel, eventId: Long, onBack: () -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val snackbar = remember { SnackbarHostState() }
    val saver = rememberFileSaver(snackbar)
    var exporting by rememberSaveable { mutableStateOf(false) }
    val busy by vm.action.busy.collectAsStateWithLifecycle()
    val problem by vm.action.problem.collectAsStateWithLifecycle()
    LaunchedEffect(tab) {
        when (tab) {
            0 -> vm.baseline.refresh()
            1 -> vm.samples.refresh()
            else -> { vm.metrics.refresh(); vm.accounts.refresh() }
        }
    }
    AppScaffold("Evaluation", onBack, snackbar = snackbar) { padding ->
        Column(Modifier.padding(padding)) {
            PrimaryTabRow(selectedTabIndex = tab) {
                listOf("Baseline", "Manual Verification", "Metrics").forEachIndexed { i, t ->
                    Tab(tab == i, { tab = i }, text = { Text(t, maxLines = 1) })
                }
            }
            when (tab) {
                0 -> {
                    val state by vm.baseline.state.collectAsStateWithLifecycle()
                    val f by vm.baselineState.collectAsStateWithLifecycle()
                    LoadedPage(state, androidx.compose.foundation.layout.PaddingValues(), vm.baseline::refresh) { _ ->
                        problem?.let { ProblemNotice(it) }
                        if (f.saved) Notice("Baseline saved.", icon = Icons.Outlined.CheckCircle)
                        Text("Record how the organizer verifies attendance and decides certificates today, from observation and interviews.", color = Eq.Muted)
                        AppCard {
                            AppTextField("Current verification method", f.method, vm::onMethod, error = f.errors["verificationMethod"], hint = "For example: paper sign-in sheet, observation")
                            AppTextField("How certificates are decided", f.basis, vm::onBasis, error = f.errors["certificateBasis"])
                            AppTextField("Time spent (minutes)", f.minutes, vm::onMinutes, error = f.errors["timeSpentMin"], keyboard = KeyboardOptions(keyboardType = KeyboardType.Number))
                            AppTextField("Interview notes (optional)", f.notes, vm::onNotes, singleLine = false)
                        }
                        PrimaryButton("Save Baseline", vm::saveBaseline, busy = busy)
                    }
                }
                1 -> {
                    val state by vm.samples.state.collectAsStateWithLifecycle()
                    val drafts by vm.manual.collectAsStateWithLifecycle()
                    val size by vm.sampleSize.collectAsStateWithLifecycle()
                    val entered by vm.entered.collectAsStateWithLifecycle()
                    var confirmDraw by rememberSaveable { mutableStateOf(false) }
                    LoadedPage(state, androidx.compose.foundation.layout.PaddingValues(), vm.samples::refresh) { s ->
                        problem?.let { ProblemNotice(it) }
                        if (s.samples.isEmpty()) {
                            AppCard {
                                SectionTitle("Random sample")
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    AppTextField("Sample size", size, vm::onSize, Modifier.weight(1f), enabled = s.eventEnded,
                                        keyboard = KeyboardOptions(keyboardType = KeyboardType.Number))
                                    PrimaryButton("Draw", { confirmDraw = true }, Modifier.weight(0.6f), enabled = s.eventEnded && (size.toIntOrNull() ?: 0) > 0, busy = busy)
                                }
                                Text(if (s.eventEnded) "Draws from ${s.attendedCount} attendees who attended. The sample can be drawn once."
                                    else "Available after the event.", color = Eq.Muted)
                            }
                            if (confirmDraw) {
                                AlertDialog(
                                    onDismissRequest = { confirmDraw = false },
                                    title = { Text("Draw $size attendees?") },
                                    text = { Text("The sample is drawn once and cannot be redrawn.") },
                                    confirmButton = { TextButton({ confirmDraw = false; vm.draw() }) { Text("Draw") } },
                                    dismissButton = { TextButton({ confirmDraw = false }) { Text("Cancel") } },
                                )
                            }
                        } else {
                            Notice("${entered.size} of ${s.samples.size} sampled attendees verified. Enter what your own records show; the system's values are hidden.")
                            AppCard {
                                SectionTitle("Milestones of this event")
                                s.milestones.forEach { Text("${it.name} · ${it.weightPct}%") }
                            }
                            s.samples.forEach { sample ->
                                val d = drafts[sample.sampleId] ?: ManualDraft()
                                AppCard {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(sample.attendeeName, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                                        if (d.saved) StatusChip("Saved", Tone.GREEN)
                                    }
                                    AppTextField("Manually verified progress", d.progress, { vm.onManualProgress(sample.sampleId, it) }, suffix = "%",
                                        keyboard = KeyboardOptions(keyboardType = KeyboardType.Number))
                                    Text("Expected certificate type", color = Eq.Muted)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CertificateType.entries.forEach { t ->
                                            FilterChip(d.type == t, { vm.onManualType(sample.sampleId, t) }, { Text(certificateLabel(t)) })
                                        }
                                    }
                                    d.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                                    SecondaryButton("Save", { vm.saveManual(sample.sampleId) }, enabled = !busy)
                                }
                            }
                        }
                    }
                }
                else -> {
                    val state by vm.metrics.state.collectAsStateWithLifecycle()
                    val accounts by vm.accounts.state.collectAsStateWithLifecycle()
                    LoadedPage(state, androidx.compose.foundation.layout.PaddingValues(), vm.metrics::refresh) { m ->
                        problem?.let { ProblemNotice(it) }
                        MetricCard("Progress accuracy", "Compared with manual verification", m.progressAccuracy, "No sample data")
                        MetricCard("Certificate-type agreement", "Assigned type equals the expected type", m.certificateAgreement, "No sample data")
                        MetricCard("Relay prevention", "Scripted relay attempts rejected or flagged", m.relayPrevention, "No scripted scenarios recorded")
                        AppCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SectionTitle("Marshal time")
                                Box(Modifier.weight(1f))
                                StatusChip("No target", Tone.GRAY)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatTile(msText(m.avgPauseCheckMs), "Average pause check", Modifier.weight(1f))
                                StatTile(msText(m.avgResumeMs), "Average resume", Modifier.weight(1f))
                            }
                        }
                        AppCard {
                            SectionTitle("Baseline (before milestones)")
                            val b = m.baseline
                            if (b == null) Text("Not recorded yet. Use the Baseline tab.", color = Eq.Muted) else {
                                Text("Verification method: ${b.verificationMethod}")
                                Text("Certificate basis: ${b.certificateBasis}")
                                Text("Time spent: ${b.timeSpentMin ?: "-"} min")
                            }
                        }
                        accounts.data?.let { (people, marked) ->
                            AppCard {
                                Row { SectionTitle("Relay test accounts"); Box(Modifier.weight(1f)); Text("${marked.size} marked", color = Eq.Muted) }
                                Text("Mark the registrations used for the scripted relay tests before testing.", color = Eq.Muted)
                                people.forEach { p ->
                                    val on = marked.any { it.registrationId == p.registrationId }
                                    // The whole row toggles, so the name is the switch's label for screen readers too.
                                    Row(
                                        Modifier.fillMaxWidth().toggleable(on, enabled = !busy, role = Role.Switch) { vm.toggleAccount(p.registrationId, it) }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(p.attendeeName, Modifier.weight(1f))
                                        Switch(on, null, enabled = !busy)
                                    }
                                }
                            }
                        }
                        PrimaryButton("Export Metrics", { exporting = true }, enabled = !saver.busy, icon = Icons.Outlined.FileDownload)
                    }
                }
            }
        }
    }
    if (exporting) {
        ExportDialog("Export metrics", "Includes each measure with its ratio, target and status, the marshal times and the baseline record.",
            { format -> exporting = false; saver.save(format, "evaluation-metrics-$eventId", vm.export) }, { exporting = false })
    }
}

@Composable
private fun MetricCard(title: String, subtitle: String, r: Ratio, empty: String) = AppCard {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Eq.Muted, style = MaterialTheme.typography.bodySmall)
        }
        when (r.met) {
            true -> StatusChip("Met", Tone.GREEN)
            false -> StatusChip("Not met", Tone.RED)
            null -> StatusChip("No data", Tone.GRAY)
        }
    }
    if (r.percent == null) Text(empty, color = Eq.Muted) else {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${r.percent}%", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Eq.Indigo)
            Text("${r.numerator} of ${r.denominator}", color = Eq.Muted)
        }
        ProgressBar(r.percent.toInt())
    }
    Text("Target: at least ${r.targetPct.toInt()}%", color = Eq.Muted, style = MaterialTheme.typography.bodySmall)
}

// ---- Event Feedback (UC-M14)

@Composable
fun FeedbackScreen(vm: FeedbackViewModel, onBack: () -> Unit) {
    val state by vm.questionnaire.state.collectAsStateWithLifecycle()
    val s by vm.state.collectAsStateWithLifecycle()
    val q = state.data
    val canAnswer = q != null && q.status == "OPEN" && !q.alreadyAnswered && q.userGroup != null && !s.submitted
    val missing = if (s.showMissing) vm.missing() else emptyList()
    AppScaffold("Event Feedback", onBack, bottom = if (canAnswer) {
        {
            if (s.showMissing && (missing.isNotEmpty() || !s.consent)) {
                Text(if (!s.consent) "Agree to take part to submit, or leave without answering."
                else "${missing.size} item${if (missing.size == 1) " still needs" else "s still need"} an answer.",
                    Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
            }
            PrimaryButton("Submit", vm::submit, busy = s.busy)
        }
    } else null) { padding ->
        LoadedPage(state, padding, vm.questionnaire::refresh) { d ->
            s.problem?.let { ProblemNotice(it) }
            when {
                s.submitted || d.alreadyAnswered -> { Notice("Thank you. You have already answered this questionnaire.", icon = Icons.Outlined.CheckCircle); return@LoadedPage }
                d.status != "OPEN" -> { EmptyState("The questionnaire opens after the event."); return@LoadedPage }
                d.userGroup == null -> { EmptyState("Only the organizer, marshals and attendees of this event can answer."); return@LoadedPage }
            }
            Notice("${d.eventName}: tell us how useful and easy the milestone feature was. Rate each statement from 1 to 5.")
            AppCard {
                Row(Modifier.fillMaxWidth().toggleable(s.consent, role = Role.Checkbox, onValueChange = vm::consent), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(s.consent, null)
                    Text("I agree to take part in this evaluation and allow my answers to be used for the study.")
                }
            }
            listOf("PERCEIVED_USEFULNESS" to "Perceived Usefulness", "PERCEIVED_EASE_OF_USE" to "Perceived Ease of Use").forEach { (construct, title) ->
                AppCard {
                    Text(title, fontWeight = FontWeight.SemiBold, color = Eq.Indigo)
                    d.items.filter { it.construct == construct }.forEach { item ->
                        val isMissing = item.itemId in missing
                        Text(item.itemText, color = if (isMissing) MaterialTheme.colorScheme.error else Color.Unspecified)
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                            (1..5).forEach { n ->
                                Column(Modifier.selectable(s.ratings[item.itemId] == n, role = Role.RadioButton) { vm.rate(item.itemId, n) },
                                    horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("$n", color = Eq.Muted)
                                    RadioButton(s.ratings[item.itemId] == n, null)
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                            Text("Strongly disagree", color = Eq.Muted, style = MaterialTheme.typography.bodySmall)
                            Text("Strongly agree", color = Eq.Muted, style = MaterialTheme.typography.bodySmall)
                        }
                        if (isMissing) Text("Please answer this item.", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

// ---- Questionnaire Results

@Composable
fun QuestionnaireResultsScreen(vm: QuestionnaireResultsViewModel, eventEnded: Boolean, onBack: () -> Unit) {
    val state by vm.results.state.collectAsStateWithLifecycle()
    val busy by vm.action.busy.collectAsStateWithLifecycle()
    val problem by vm.action.problem.collectAsStateWithLifecycle()
    val r = state.data
    AppScaffold("Questionnaire Results", onBack, bottom = if (r != null && r.status != "OPEN") {
        { PrimaryButton("Open Questionnaire", vm::open, enabled = eventEnded, busy = busy) }
    } else null) { padding ->
        LoadedPage(state, padding, vm.results::refresh) { d ->
            problem?.let { ProblemNotice(it) }
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Responses", color = Eq.Muted)
                        Text("${d.responses}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Eq.Indigo)
                    }
                    if (d.status == "OPEN") StatusChip("Open", Tone.GREEN) else StatusChip("Not open", Tone.GRAY)
                }
                if (d.status != "OPEN") Text("Open the questionnaire after the event ends so organizers, marshals and attendees can respond.", color = Eq.Muted)
            }
            if (d.responses == 0) { EmptyState("Results appear here once responses come in."); return@LoadedPage }
            MeanCard("Perceived Usefulness", d.overall.usefulness, d.overall.usefulnessMet)
            MeanCard("Perceived Ease of Use", d.overall.easeOfUse, d.overall.easeOfUseMet)
            MeanCard("Overall mean", d.overall.mean, d.overall.met)
            SectionTitle("By respondent group")
            listOf("ORGANIZER" to "Organizers", "MARSHAL" to "Marshals", "ATTENDEE" to "Attendees").forEach { (key, label) ->
                val g: GroupMeans = d.groups[key] ?: return@forEach
                AppCard {
                    Row { Text(label, Modifier.weight(1f), fontWeight = FontWeight.SemiBold); Text(plural(g.responses, "response"), color = Eq.Muted) }
                    GroupLine("Usefulness", g.usefulness, g.usefulnessMet)
                    GroupLine("Ease of use", g.easeOfUse, g.easeOfUseMet)
                }
            }
        }
    }
}

@Composable
private fun MeanCard(title: String, value: Double?, met: Boolean?) = AppCard {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
        MetChip(met)
    }
    Text(value?.let { "%.1f out of 5".format(it) } ?: "No data", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
        color = if (met == false) Color(0xFFC2410C) else Eq.Indigo)
    ProgressBar(((value ?: 0.0) * 20).toInt())
    Text("Target: mean of at least 4.0", color = Eq.Muted, style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun GroupLine(label: String, value: Double?, met: Boolean?) = Row(verticalAlignment = Alignment.CenterVertically) {
    Text(label, Modifier.weight(1f), color = Eq.Muted)
    Text(value?.let { "%.1f".format(it) } ?: "-", fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 8.dp))
    MetChip(met)
}

@Composable
private fun MetChip(met: Boolean?) = when (met) {
    true -> StatusChip("Met", Tone.GREEN)
    false -> StatusChip("Not met", Tone.RED)
    null -> StatusChip("No data", Tone.GRAY)
}
