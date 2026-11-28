package com.eventqr.app.feature.certificates

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.eventqr.app.core.network.ApiResult
import com.eventqr.app.core.network.CertificateRuleDto
import com.eventqr.app.core.network.CertificateRuleRequest
import com.eventqr.app.core.network.CertificateType
import com.eventqr.app.core.network.FinalizeResultDto
import com.eventqr.app.core.network.MinScore
import com.eventqr.app.core.network.PreviewDto
import com.eventqr.app.core.ui.ActionRunner
import com.eventqr.app.core.ui.AppCard
import com.eventqr.app.core.ui.AppScaffold
import com.eventqr.app.core.ui.AppTextField
import com.eventqr.app.core.ui.EmptyState
import com.eventqr.app.core.ui.Eq
import com.eventqr.app.core.ui.IconLine
import com.eventqr.app.core.ui.LoadedPage
import com.eventqr.app.core.ui.Loader
import com.eventqr.app.core.ui.Notice
import com.eventqr.app.core.ui.NoticeKind
import com.eventqr.app.core.ui.PrimaryButton
import com.eventqr.app.core.ui.ProblemNotice
import com.eventqr.app.core.ui.SecondaryButton
import com.eventqr.app.core.ui.SectionTitle
import com.eventqr.app.core.ui.StatusChip
import com.eventqr.app.core.ui.Tone
import com.eventqr.app.core.ui.TypeChip
import com.eventqr.app.core.ui.timeText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

// ---- Certificate Rules (UC-M07)

data class RulesForm(val threshold: String = "", val requireCompletion: Boolean = true, val minScores: Map<Long, String> = emptyMap(),
                     val errors: Map<String, String> = emptyMap(), val saved: Boolean = false)

class CertificateRulesViewModel(load: suspend () -> ApiResult<CertificateRuleDto>, private val save: suspend (CertificateRuleRequest) -> ApiResult<CertificateRuleDto>) : ViewModel() {
    val rules = Loader(viewModelScope) {
        load().also { r -> if (r is ApiResult.Ok) mutable.value = fromDto(r.value) }
    }
    val action = ActionRunner(viewModelScope)
    private val mutable = MutableStateFlow(RulesForm())
    val form = mutable.asStateFlow()

    init {
        rules.refresh()
    }

    private fun fromDto(d: CertificateRuleDto) = RulesForm(d.participationThresholdPct?.toString().orEmpty(), d.excellenceRequiresCompletion,
        d.gradedMilestones.associate { it.milestoneId to (it.minScorePct?.toString().orEmpty()) })

    fun onThreshold(v: String) = mutable.update { it.copy(threshold = v.filter(Char::isDigit).take(2), errors = it.errors - "participationThresholdPct", saved = false) }
    fun onRequire(v: Boolean) = mutable.update { it.copy(requireCompletion = v, saved = false) }
    fun onMin(id: Long, v: String) = mutable.update { it.copy(minScores = it.minScores + (id to v.filter(Char::isDigit).take(3)), errors = it.errors - "minScores", saved = false) }

    fun submit() {
        val f = form.value
        val threshold = f.threshold.toIntOrNull()
        val errors = buildMap {
            if (f.threshold.isNotBlank() && (threshold == null || threshold !in 1..99)) put("participationThresholdPct", "Whole number from 1 to 99.")
            if (f.minScores.values.any { it.isNotBlank() && (it.toInt() !in 0..100) }) put("minScores", "Use a percentage from 0 to 100.")
        }
        mutable.update { it.copy(errors = errors) }
        if (errors.isNotEmpty()) return
        val request = CertificateRuleRequest(threshold, f.requireCompletion,
            f.minScores.map { (id, v) -> MinScore(id, v.toIntOrNull()) })
        action.run({ save(request) }, onProblem = { p ->
            if (p is ApiResult.Failure && p.fieldErrors.isNotEmpty()) { mutable.update { it.copy(errors = p.fieldErrors) }; true } else false
        }) {
            rules.set(it)
            mutable.value = fromDto(it).copy(saved = true)
        }
    }
}

@Composable
fun CertificateRulesScreen(vm: CertificateRulesViewModel, onBack: () -> Unit) {
    val state by vm.rules.state.collectAsStateWithLifecycle()
    val f by vm.form.collectAsStateWithLifecycle()
    val busy by vm.action.busy.collectAsStateWithLifecycle()
    val problem by vm.action.problem.collectAsStateWithLifecycle()
    val editable = state.data?.editable == true
    AppScaffold("Certificate Rules", onBack, bottom = if (editable) { { PrimaryButton("Save Rules", vm::submit, busy = busy) } } else null) { padding ->
        LoadedPage(state, padding, vm.rules::refresh) { d ->
            problem?.let { ProblemNotice(it) }
            if (f.saved) Notice("Rules saved.")
            if (!editable) Notice("The event has started, so the certificate rules are fixed.", icon = Icons.Outlined.Lock)
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Certificate priority", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                    IconLine(Icons.Outlined.Lock, "Read only")
                }
                Text("Each attendee receives the highest type they qualify for.", color = Eq.Muted)
                listOf(
                    CertificateType.EXCELLENCE to (if (f.requireCompletion) "Completes every milestone and meets each minimum score." else "Meets each minimum score."),
                    CertificateType.COMPLETION to "Completes every milestone.",
                    CertificateType.PARTICIPATION to "Reaches the participation percentage, or completes at least one milestone if left blank.",
                    CertificateType.ATTENDANCE to "Attends the event.",
                ).forEachIndexed { i, (type, rule) ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.size(28.dp).background(Eq.Gradient, CircleShape), Alignment.Center) { Text("${i + 1}", color = Color.White, fontWeight = FontWeight.Bold) }
                        Column { TypeChip(type); Text(rule, color = Eq.Muted) }
                    }
                }
            }
            AppCard {
                SectionTitle("Participation percentage (optional)")
                AppTextField("Percentage", f.threshold, vm::onThreshold, suffix = "%", enabled = editable, error = f.errors["participationThresholdPct"],
                    hint = "Whole number from 1 to 99. Leave blank to require at least one completed milestone.",
                    keyboard = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
            if (d.gradedMilestones.isNotEmpty()) {
                AppCard {
                    SectionTitle("Excellence minimum scores")
                    Text("One field per graded milestone, as a percentage of the maximum score (0–100%).", color = Eq.Muted)
                    d.gradedMilestones.forEach { g ->
                        AppTextField(g.name, f.minScores[g.milestoneId].orEmpty(), { vm.onMin(g.milestoneId, it) }, suffix = "%", enabled = editable,
                            hint = "Maximum score ${g.maxScore ?: "-"}", keyboard = KeyboardOptions(keyboardType = KeyboardType.Number))
                    }
                    f.errors["minScores"]?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Excellence also needs 100% progress", Modifier.weight(1f))
                        Switch(f.requireCompletion, vm::onRequire, enabled = editable)
                    }
                }
            } else {
                Notice("There is no graded quiz, so Excellence is not assigned.")
            }
        }
    }
}

// ---- Certificate Eligibility (UC-M07, UC-M08)

class EligibilityViewModel(
    load: suspend () -> ApiResult<PreviewDto>,
    private val finalize: suspend () -> ApiResult<FinalizeResultDto>,
    private val retry: suspend () -> ApiResult<FinalizeResultDto>,
) : ViewModel() {
    val preview = Loader(viewModelScope, load)
    val action = ActionRunner(viewModelScope)
    private val resultState = MutableStateFlow<FinalizeResultDto?>(null)
    val result = resultState.asStateFlow()

    fun finalize() = action.run({ finalize.invoke() }) { resultState.value = it; preview.refresh() }
    fun retry() = action.run({ retry.invoke() }) { resultState.value = it; preview.refresh() }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EligibilityScreen(vm: EligibilityViewModel, onBack: () -> Unit) {
    val state by vm.preview.state.collectAsStateWithLifecycle()
    val busy by vm.action.busy.collectAsStateWithLifecycle()
    val problem by vm.action.problem.collectAsStateWithLifecycle()
    val result by vm.result.collectAsStateWithLifecycle()
    var confirm by rememberSaveable { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) { vm.preview.refresh(); onPauseOrDispose { } }
    val p = state.data
    val failed = p?.attendees?.count { it.sendStatus == "FAILED" || it.sendStatus == "PENDING" } ?: 0
    AppScaffold("Certificate Eligibility", onBack, bottom = if (p == null || !p.milestonesEnabled) null else {
        {
            if (p.finalized && failed > 0) PrimaryButton("Retry $failed Failed Send${if (failed == 1) "" else "s"}", vm::retry, busy = busy)
            else if (!p.finalized) {
                PrimaryButton("Finalize Certificates", { confirm = true }, enabled = p.eventEnded && p.attendees.isNotEmpty(), busy = busy)
                if (!p.eventEnded) Text("Available after the event ends.", Modifier.fillMaxWidth(), color = Eq.Muted,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    }) { padding ->
        LoadedPage(state, padding, vm.preview::refresh) { d ->
            if (!d.milestonesEnabled) {
                EmptyState("This event uses attendance only. The existing attendance certificate applies.")
                return@LoadedPage
            }
            problem?.let { ProblemNotice(it) }
            result?.let { Notice("Sent ${it.sent} certificate${if (it.sent == 1) "" else "s"}" + if (it.failed > 0) ", ${it.failed} failed. Use Retry." else ".",
                kind = if (it.failed > 0) NoticeKind.WARN else NoticeKind.INFO) }
            if (!d.eventEnded) Notice("Finalizing opens after the event ends at ${timeText(d.eventEndsAt)}.")
            if (d.finalized) Notice("Certificates are finalized. Attendees see their certificate in the app.")
            AppCard {
                SectionTitle(if (d.finalized) "Final certificate types" else "Proposed certificate types")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CertificateType.entries.forEach { t -> TypeChip(t, " ${d.counts[t.name] ?: 0}") }
                }
            }
            SectionTitle("Attendees (${d.attendees.size})")
            if (d.attendees.isEmpty()) EmptyState("No attendee has an attendance record yet.")
            d.attendees.forEach { a ->
                AppCard {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text(a.attendeeName, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        TypeChip(a.certificateType)
                    }
                    Text("Progress ${a.progressPct}% · Graded score ${a.gradedScorePct?.let { "$it%" } ?: "none"}", color = Eq.Muted)
                    if (a.pausedNotResumed) IconLine(Icons.Outlined.Pause, "Paused and not resumed. Progress is counted as of the pause.", Color(0xFF9A3412))
                    Text(a.ruleApplied, color = Eq.Muted, style = MaterialTheme.typography.bodySmall)
                    when (a.sendStatus) {
                        "SENT" -> StatusChip("Sent", Tone.GREEN)
                        "FAILED" -> StatusChip("Failed", Tone.RED)
                        "PENDING" -> StatusChip("Pending", Tone.AMBER)
                        else -> StatusChip("Not sent", Tone.GRAY)
                    }
                }
            }
        }
    }
    if (confirm && p != null) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Finalize certificates?") },
            text = { Text("${p.attendees.size} attendees will receive the types shown. This cannot be undone.") },
            confirmButton = { TextButton({ confirm = false; vm.finalize() }) { Text("Finalize") } },
            dismissButton = { TextButton({ confirm = false }) { Text("Cancel") } },
        )
    }
}
