package com.eventqr.app.feature.evaluation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eventqr.app.core.network.ApiResult
import com.eventqr.app.core.network.AttendeeDto
import com.eventqr.app.core.network.BaselineDto
import com.eventqr.app.core.network.BaselineRequest
import com.eventqr.app.core.network.CertificateType
import com.eventqr.app.core.network.ManualDto
import com.eventqr.app.core.network.ManualRequest
import com.eventqr.app.core.network.MetricsDto
import com.eventqr.app.core.network.QuestionnaireDto
import com.eventqr.app.core.network.ResponseRequest
import com.eventqr.app.core.network.ResultsDto
import com.eventqr.app.core.network.SamplesDto
import com.eventqr.app.core.network.TestAccountDto
import com.eventqr.app.core.ui.ActionRunner
import com.eventqr.app.core.ui.Loader
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.ResponseBody

data class BaselineForm(val method: String = "", val basis: String = "", val minutes: String = "", val notes: String = "",
                        val errors: Map<String, String> = emptyMap(), val saved: Boolean = false)

data class ManualDraft(val progress: String = "", val type: CertificateType? = null, val error: String? = null, val saved: Boolean = false)

/** UC-M12 and UC-M13 on one screen with three tabs. */
class EvaluationViewModel(
    loadBaseline: suspend () -> ApiResult<BaselineDto?>,
    private val saveBaseline: suspend (BaselineRequest) -> ApiResult<BaselineDto>,
    loadSamples: suspend () -> ApiResult<SamplesDto>,
    private val draw: suspend (Int) -> ApiResult<SamplesDto>,
    private val saveManual: suspend (Long, ManualRequest) -> ApiResult<ManualDto>,
    loadMetrics: suspend () -> ApiResult<MetricsDto>,
    loadAccounts: suspend () -> ApiResult<Pair<List<AttendeeDto>, List<TestAccountDto>>>,
    private val setAccounts: suspend (List<Long>) -> ApiResult<List<TestAccountDto>>,
    val export: suspend (String) -> ResponseBody,
) : ViewModel() {
    /** No baseline yet (204) is a normal, loaded state: the form simply starts empty. */
    val baseline = Loader(viewModelScope) {
        when (val r = loadBaseline()) {
            is ApiResult.Ok -> {
                r.value?.let { b -> baselineForm.value = BaselineForm(b.verificationMethod, b.certificateBasis, b.timeSpentMin?.toString().orEmpty(), b.notes.orEmpty()) }
                ApiResult.Ok(Unit)
            }
            is ApiResult.Problem -> r
        }
    }
    val samples = Loader(viewModelScope) {
        loadSamples().also { r ->
            if (r is ApiResult.Ok) {
                drafts.value = r.value.samples.associate { s -> s.sampleId to ManualDraft(s.manual?.manualProgressPct?.toString().orEmpty(), s.manual?.expectedCertificateType, saved = s.manual != null) }
                enteredIds.value = r.value.samples.filter { it.manual != null }.map { it.sampleId }.toSet()
            }
        }
    }
    val metrics = Loader(viewModelScope, loadMetrics)
    val accounts = Loader(viewModelScope, loadAccounts)
    val action = ActionRunner(viewModelScope)

    private val baselineForm = MutableStateFlow(BaselineForm())
    val baselineState = baselineForm.asStateFlow()
    private val drafts = MutableStateFlow<Map<Long, ManualDraft>>(emptyMap())
    val manual = drafts.asStateFlow()
    /** Sampled attendees with a manual entry on the server; editing a saved entry keeps it counted. */
    private val enteredIds = MutableStateFlow<Set<Long>>(emptySet())
    val entered = enteredIds.asStateFlow()
    private val sizeState = MutableStateFlow("")
    val sampleSize = sizeState.asStateFlow()

    fun onMethod(v: String) = baselineForm.update { it.copy(method = v, errors = it.errors - "verificationMethod", saved = false) }
    fun onBasis(v: String) = baselineForm.update { it.copy(basis = v, errors = it.errors - "certificateBasis", saved = false) }
    fun onMinutes(v: String) = baselineForm.update { it.copy(minutes = v.filter(Char::isDigit).take(5), errors = it.errors - "timeSpentMin", saved = false) }
    fun onNotes(v: String) = baselineForm.update { it.copy(notes = v, saved = false) }

    fun saveBaseline() {
        val f = baselineForm.value
        val errors = buildMap {
            if (f.method.isBlank()) put("verificationMethod", "Describe how attendance and participation are verified now.")
            if (f.basis.isBlank()) put("certificateBasis", "Describe how certificates are decided now.")
            if (f.minutes.isBlank()) put("timeSpentMin", "Enter the minutes spent.")
        }
        baselineForm.update { it.copy(errors = errors) }
        if (errors.isNotEmpty()) return
        action.run({ saveBaseline(BaselineRequest(f.method.trim(), f.basis.trim(), f.minutes.toIntOrNull(), f.notes.trim().ifEmpty { null })) },
            onProblem = { p -> if (p is ApiResult.Failure && p.fieldErrors.isNotEmpty()) { baselineForm.update { it.copy(errors = p.fieldErrors) }; true } else false }) {
            baselineForm.update { it.copy(saved = true) }
        }
    }

    fun onSize(v: String) { sizeState.value = v.filter(Char::isDigit).take(4) }
    fun draw() {
        val size = sampleSize.value.toIntOrNull() ?: return
        action.run({ draw.invoke(size) }) { samples.set(it); drafts.value = it.samples.associate { s -> s.sampleId to ManualDraft() }; enteredIds.value = emptySet() }
    }

    fun onManualProgress(id: Long, v: String) = drafts.update { it + (id to (it[id] ?: ManualDraft()).copy(progress = v.filter(Char::isDigit).take(3), error = null, saved = false)) }
    fun onManualType(id: Long, t: CertificateType) = drafts.update { it + (id to (it[id] ?: ManualDraft()).copy(type = t, error = null, saved = false)) }

    fun saveManual(id: Long) {
        val d = manual.value[id] ?: ManualDraft()
        val progress = d.progress.toIntOrNull()
        val error = when {
            progress == null || progress !in 0..100 -> "Enter a progress from 0 to 100%."
            d.type == null -> "Choose the expected certificate type."
            else -> null
        }
        if (error != null) { drafts.update { it + (id to d.copy(error = error)) }; return }
        action.run({ saveManual(id, ManualRequest(progress, d.type)) }) { drafts.update { m -> m + (id to d.copy(saved = true)) }; enteredIds.update { it + id } }
    }

    fun toggleAccount(registrationId: Long, on: Boolean) {
        val current = accounts.state.value.data ?: return
        val ids = current.second.map { it.registrationId }.toSet().let { if (on) it + registrationId else it - registrationId }
        action.run({ setAccounts(ids.toList()) }) { accounts.set(current.first to it) }
    }
}

data class FeedbackState(val consent: Boolean = false, val ratings: Map<Long, Int> = emptyMap(), val showMissing: Boolean = false,
                         val busy: Boolean = false, val submitted: Boolean = false, val problem: ApiResult.Problem? = null)

/** UC-M14 for every respondent. */
class FeedbackViewModel(load: suspend () -> ApiResult<QuestionnaireDto>, private val respond: suspend (ResponseRequest) -> ApiResult<*>) : ViewModel() {
    val questionnaire = Loader(viewModelScope, load)
    private val mutable = MutableStateFlow(FeedbackState())
    val state = mutable.asStateFlow()

    init {
        questionnaire.refresh()
    }

    fun consent(v: Boolean) = mutable.update { it.copy(consent = v, problem = null) }
    fun rate(itemId: Long, rating: Int) = mutable.update { it.copy(ratings = it.ratings + (itemId to rating)) }

    fun missing(): List<Long> = questionnaire.state.value.data?.items?.map { it.itemId }?.filterNot { state.value.ratings.containsKey(it) }.orEmpty()

    fun submit() {
        val s = state.value
        if (s.busy) return
        if (!s.consent || missing().isNotEmpty()) {
            mutable.update { it.copy(showMissing = true) }
            return
        }
        mutable.update { it.copy(busy = true, problem = null) }
        viewModelScope.launch {
            when (val r = respond(ResponseRequest(true, s.ratings.mapKeys { it.key.toString() }))) {
                is ApiResult.Ok -> mutable.update { it.copy(busy = false, submitted = true) }
                is ApiResult.Problem -> mutable.update { it.copy(busy = false, problem = r) }
            }
        }
    }
}

class QuestionnaireResultsViewModel(load: suspend () -> ApiResult<ResultsDto>, private val open: suspend () -> ApiResult<*>) : ViewModel() {
    val results = Loader(viewModelScope, load)
    val action = ActionRunner(viewModelScope)

    init {
        results.refresh()
    }

    fun open() = action.run({ open.invoke() }) { results.refresh() }
}
