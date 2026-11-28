package com.eventqr.app.feature.milestone

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eventqr.app.core.network.ApiResult
import com.eventqr.app.core.network.MilestoneDto
import com.eventqr.app.core.network.MilestoneRequest
import com.eventqr.app.core.network.MilestoneSetDto
import com.eventqr.app.core.network.MilestoneType
import com.eventqr.app.core.network.QuestionRequest
import com.eventqr.app.core.network.SavedMilestoneDto
import com.eventqr.app.core.network.ScanPurposeDto
import com.eventqr.app.core.network.PurposeType
import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class QuestionDraft(
    val text: String = "",
    val choices: List<String> = listOf("", ""),
    val correct: Int? = null,
    val points: String = "1",
)

data class MilestoneFormState(
    val loading: Boolean = true,
    val type: MilestoneType = MilestoneType.SUBMISSION,
    val name: String = "",
    val description: String = "",
    val weight: String = "",
    val openAt: Instant? = null,
    val closeAt: Instant? = null,
    val graded: Boolean = true,
    val linkedPurposeId: Long? = null,
    val questions: List<QuestionDraft> = emptyList(),
    val othersTotal: Int = 0,
    val booths: List<ScanPurposeDto> = emptyList(),
    val busy: Boolean = false,
    val done: Boolean = false,
    val errors: Map<String, String> = emptyMap(),
    val problem: ApiResult.Problem? = null,
) {
    val weightValue: Int? get() = weight.trim().toIntOrNull()
    /** What is left of 100% after this milestone, as shown under the weight field. */
    val remaining: Int get() = 100 - othersTotal - (weightValue ?: 0)
    val maxScore: Int get() = questions.sumOf { it.points.trim().toIntOrNull() ?: 0 }
}

/** UC-M02: add or edit one milestone, including its quiz questions. */
class MilestoneFormViewModel(
    private val milestoneId: Long?,
    private val load: suspend () -> ApiResult<MilestoneSetDto>,
    private val loadBooths: suspend () -> ApiResult<List<ScanPurposeDto>>,
    private val save: suspend (MilestoneRequest) -> ApiResult<SavedMilestoneDto>,
    private val delete: suspend () -> ApiResult<*> = { ApiResult.NetworkError },
) : ViewModel() {
    private val mutable = MutableStateFlow(MilestoneFormState())
    val state = mutable.asStateFlow()
    val editing = milestoneId != null

    init {
        reload()
    }

    fun reload() {
        mutable.update { it.copy(loading = true, problem = null) }
        viewModelScope.launch {
            val booths = (loadBooths() as? ApiResult.Ok)?.value.orEmpty().filter { it.purposeType == PurposeType.VISIT }
            when (val r = load()) {
                is ApiResult.Ok -> {
                    val existing = r.value.milestones.firstOrNull { it.milestoneId == milestoneId }
                    val others = r.value.milestones.filter { it.milestoneId != milestoneId }.sumOf { it.weightPct }
                    mutable.value = (existing?.let(::fromDto) ?: MilestoneFormState(loading = false))
                        .copy(loading = false, othersTotal = others, booths = booths)
                }
                is ApiResult.Problem -> mutable.update { it.copy(problem = r) }
            }
        }
    }

    private fun fromDto(m: MilestoneDto) = MilestoneFormState(
        loading = false, type = m.milestoneType, name = m.name, description = m.description.orEmpty(),
        weight = m.weightPct.toString(), openAt = m.openAt, closeAt = m.closeAt, graded = m.graded,
        linkedPurposeId = m.linkedScanPurposeId,
        questions = m.questions.map { q ->
            QuestionDraft(q.questionText, q.choices, q.choices.indexOf(q.correctAnswer).takeIf { it >= 0 }, q.points.toString())
        },
    )

    private fun edit(key: String, change: (MilestoneFormState) -> MilestoneFormState) =
        mutable.update { change(it).copy(errors = it.errors - key, problem = null) }

    fun onType(t: MilestoneType) = edit("milestoneType") { s ->
        s.copy(type = t, questions = if (t == MilestoneType.QUIZ && s.questions.isEmpty()) listOf(QuestionDraft()) else s.questions)
    }
    fun onName(v: String) = edit("name") { it.copy(name = v) }
    fun onDescription(v: String) = edit("description") { it.copy(description = v) }
    fun onWeight(v: String) = edit("weightPct") { it.copy(weight = v.filter(Char::isDigit).take(3)) }
    fun onOpen(v: Instant) = edit("closeAt") { it.copy(openAt = v) }
    fun onClose(v: Instant) = edit("closeAt") { it.copy(closeAt = v) }
    fun clearWindow() = edit("closeAt") { it.copy(openAt = null, closeAt = null) }
    fun onGraded(v: Boolean) = edit("graded") { it.copy(graded = v) }
    fun onLinked(id: Long?) = edit("linkedScanPurposeId") { it.copy(linkedPurposeId = id) }

    // ---- quiz builder
    private fun question(i: Int, change: (QuestionDraft) -> QuestionDraft) = edit("questions") { s ->
        s.copy(questions = s.questions.mapIndexed { j, q -> if (j == i) change(q) else q })
    }
    fun addQuestion() = edit("questions") { it.copy(questions = it.questions + QuestionDraft()) }
    fun removeQuestion(i: Int) = edit("questions") { s -> s.copy(questions = s.questions.filterIndexed { j, _ -> j != i }) }
    fun onQuestionText(i: Int, v: String) = question(i) { it.copy(text = v) }
    fun onChoice(i: Int, c: Int, v: String) = question(i) { q -> q.copy(choices = q.choices.mapIndexed { k, x -> if (k == c) v else x }) }
    fun addChoice(i: Int) = question(i) { q -> if (q.choices.size >= 6) q else q.copy(choices = q.choices + "") }
    fun removeChoice(i: Int, c: Int) = question(i) { q ->
        if (q.choices.size <= 2) q else q.copy(
            choices = q.choices.filterIndexed { k, _ -> k != c },
            correct = q.correct?.let { if (it == c) null else if (it > c) it - 1 else it },
        )
    }
    fun onCorrect(i: Int, c: Int) = question(i) { it.copy(correct = c) }
    fun onPoints(i: Int, v: String) = question(i) { it.copy(points = v.filter(Char::isDigit).take(3)) }

    /** Checks the quiz on its own; used by the Quiz Builder's Save Questions button. Returns true when valid. */
    fun checkQuestions(): Boolean {
        val error = questionError(state.value.questions)
        mutable.update { it.copy(errors = if (error == null) it.errors - "questions" else it.errors + ("questions" to error)) }
        return error == null
    }

    fun submit() {
        val s = state.value
        if (s.busy || s.loading) return
        val errors = buildMap {
            if (s.name.isBlank()) put("name", "Enter the milestone name.")
            val w = s.weightValue
            if (w == null || w < 1 || w > 100) put("weightPct", "Enter a whole number from 1 to 100.")
            else if (s.remaining < 0) put("weightPct", "Only ${100 - s.othersTotal}% remains.")
            if (s.openAt != null && s.closeAt != null && !s.closeAt.isAfter(s.openAt)) put("closeAt", "The close time must be after the open time.")
            if (s.type == MilestoneType.QUIZ) questionError(s.questions)?.let { put("questions", it) }
        }
        mutable.update { it.copy(errors = errors, problem = null) }
        if (errors.isNotEmpty()) return
        val quiz = s.type == MilestoneType.QUIZ
        val request = MilestoneRequest(
            name = s.name.trim(), description = s.description.trim().ifEmpty { null }, milestoneType = s.type,
            weightPct = s.weightValue!!, openAt = s.openAt, closeAt = s.closeAt, graded = quiz && s.graded,
            linkedScanPurposeId = if (s.type == MilestoneType.OTHER_ACTIVITY) s.linkedPurposeId else null,
            questions = if (!quiz) emptyList() else s.questions.map { q ->
                QuestionRequest(q.text.trim(), q.choices.map(String::trim), q.choices[q.correct!!].trim(), q.points.toInt())
            },
        )
        mutable.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (val r = save(request)) {
                is ApiResult.Ok -> mutable.update { it.copy(busy = false, done = true) }
                is ApiResult.Failure -> mutable.update {
                    val fields = if (r.code == "WEIGHT_OVER_100") mapOf("weightPct" to r.message) else r.fieldErrors
                    it.copy(busy = false, errors = fields, problem = r.takeIf { fields.isEmpty() })
                }
                is ApiResult.NetworkError -> mutable.update { it.copy(busy = false, problem = r) }
            }
        }
    }

    fun delete() {
        if (state.value.busy || !editing) return
        mutable.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (val r = delete.invoke()) {
                is ApiResult.Ok -> mutable.update { it.copy(busy = false, done = true) }
                is ApiResult.Problem -> mutable.update { it.copy(busy = false, problem = r) }
            }
        }
    }

    companion object {
        fun questionError(questions: List<QuestionDraft>): String? {
            if (questions.isEmpty()) return "Add at least one question."
            questions.forEachIndexed { i, q ->
                val n = "Question ${i + 1}: "
                val choices = q.choices.map(String::trim)
                when {
                    q.text.isBlank() -> return n + "enter the question."
                    choices.size !in 2..6 -> return n + "give 2 to 6 choices."
                    choices.any { it.isEmpty() } -> return n + "fill in every choice."
                    choices.toSet().size != choices.size -> return n + "each choice must be different."
                    q.correct == null || q.correct !in choices.indices -> return n + "select the correct choice."
                    (q.points.toIntOrNull() ?: 0) !in 1..100 -> return n + "points must be from 1 to 100."
                }
            }
            return null
        }
    }
}
