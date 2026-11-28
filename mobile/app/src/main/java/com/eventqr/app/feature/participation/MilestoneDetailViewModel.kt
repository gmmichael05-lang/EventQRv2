package com.eventqr.app.feature.participation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eventqr.app.core.network.ApiResult
import com.eventqr.app.core.network.CompletionRequest
import com.eventqr.app.core.network.CompletionResultDto
import com.eventqr.app.core.network.MilestoneDetailDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** A file the attendee picked, already read into memory (at most 10 MB). */
class PickedFile(val name: String, val mimeType: String, val bytes: ByteArray)

data class MilestoneDetailState(
    val loading: Boolean = true,
    val detail: MilestoneDetailDto? = null,
    /** Set after a 423: the attendee is paused. */
    val locked: Boolean = false,
    val answers: Map<Long, String> = emptyMap(),
    val showUnanswered: Boolean = false,
    val file: PickedFile? = null,
    val fileError: String? = null,
    val busy: Boolean = false,
    val result: CompletionResultDto? = null,
    val problem: ApiResult.Problem? = null,
) {
    val unanswered: Set<Long> get() = detail?.questions?.map { it.questionId }?.filterNot { answers.containsKey(it) }?.toSet().orEmpty()
}

class MilestoneDetailViewModel(
    private val load: suspend () -> ApiResult<MilestoneDetailDto>,
    private val complete: suspend (CompletionRequest) -> ApiResult<CompletionResultDto>,
    private val submit: suspend (PickedFile) -> ApiResult<CompletionResultDto>,
) : ViewModel() {
    private val mutable = MutableStateFlow(MilestoneDetailState())
    val state = mutable.asStateFlow()

    init {
        reload()
    }

    fun reload() {
        mutable.update { it.copy(loading = true, problem = null) }
        viewModelScope.launch {
            when (val r = load()) {
                is ApiResult.Ok -> mutable.update { it.copy(loading = false, detail = r.value, locked = false) }
                is ApiResult.Problem -> mutable.update { handle(it.copy(loading = false), r) }
            }
        }
    }

    fun answer(questionId: Long, choice: String) = mutable.update { it.copy(answers = it.answers + (questionId to choice)) }

    fun pick(file: PickedFile?, error: String?) = mutable.update { it.copy(file = file, fileError = error) }

    fun markComplete() = send { complete(CompletionRequest()) }

    fun submitAnswers() {
        val s = state.value
        if (s.unanswered.isNotEmpty()) {
            mutable.update { it.copy(showUnanswered = true) }
            return
        }
        send { complete(CompletionRequest(s.answers.mapKeys { it.key.toString() })) }
    }

    fun submitFile() {
        val file = state.value.file
        if (file == null) {
            mutable.update { it.copy(fileError = "Choose a file to submit.") }
            return
        }
        send { submit(file) }
    }

    private fun send(call: suspend () -> ApiResult<CompletionResultDto>) {
        if (state.value.busy || state.value.result != null) return
        mutable.update { it.copy(busy = true, problem = null) }
        viewModelScope.launch {
            when (val r = call()) {
                is ApiResult.Ok -> mutable.update { it.copy(busy = false, result = r.value) }
                is ApiResult.Problem -> mutable.update { handle(it.copy(busy = false), r) }
            }
        }
    }

    private fun handle(s: MilestoneDetailState, p: ApiResult.Problem) =
        if (p is ApiResult.Failure && p.httpStatus == 423) s.copy(locked = true, problem = null) else s.copy(problem = p)

    companion object {
        const val MAX_BYTES = 10L * 1024 * 1024
        private val ACCEPTED = setOf("pdf", "jpg", "jpeg", "png", "doc", "docx")

        /** Client-side check before uploading; the server checks again. */
        fun fileError(name: String, size: Long): String? {
            val ext = name.substringAfterLast('.', "").lowercase()
            return when {
                ext !in ACCEPTED -> "Choose a PDF, JPG, PNG, DOC or DOCX file."
                size > MAX_BYTES -> "The file is larger than 10 MB. Choose a smaller file."
                else -> null
            }
        }
    }
}
