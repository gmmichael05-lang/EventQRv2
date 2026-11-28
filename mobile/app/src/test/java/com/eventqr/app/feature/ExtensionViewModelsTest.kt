package com.eventqr.app.feature

import com.eventqr.app.MainDispatcherRule
import com.eventqr.app.core.network.ApiResult
import com.eventqr.app.core.network.AttendeePauseStatusDto
import com.eventqr.app.core.network.CompletionRequest
import com.eventqr.app.core.network.CompletionResultDto
import com.eventqr.app.core.network.LookupRequest
import com.eventqr.app.core.network.MilestoneDetailDto
import com.eventqr.app.core.network.MilestoneDto
import com.eventqr.app.core.network.MilestoneRequest
import com.eventqr.app.core.network.MilestoneSetDto
import com.eventqr.app.core.network.MilestoneState
import com.eventqr.app.core.network.MilestoneType
import com.eventqr.app.core.network.MyMilestoneDto
import com.eventqr.app.core.network.ParticipationState
import com.eventqr.app.core.network.PauseCheckDto
import com.eventqr.app.core.network.PauseInfo
import com.eventqr.app.core.network.QuestionView
import com.eventqr.app.core.network.QuestionnaireDto
import com.eventqr.app.core.network.ItemDto
import com.eventqr.app.core.network.ResponseRequest
import com.eventqr.app.core.network.ResumeRequest
import com.eventqr.app.core.network.ResumeResultDto
import com.eventqr.app.core.network.SavedMilestoneDto
import com.eventqr.app.core.network.SetCodeRequest
import com.eventqr.app.core.network.SetStatus
import com.eventqr.app.core.network.SampleDto
import com.eventqr.app.core.network.SamplesDto
import com.eventqr.app.core.network.CertificateType
import com.eventqr.app.core.network.ManualDto
import com.eventqr.app.feature.evaluation.FeedbackViewModel
import com.eventqr.app.feature.marshal.MarshalModeViewModel
import com.eventqr.app.feature.milestone.MilestoneFormViewModel
import com.eventqr.app.feature.monitor.SecretCodeViewModel
import com.eventqr.app.feature.participation.MilestoneDetailViewModel
import java.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExtensionViewModelsTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val noon = Instant.parse("2026-12-01T04:00:00Z")

    // ---- milestone form (UC-M02)

    private fun set(vararg weights: Int) = MilestoneSetDto(
        weights.mapIndexed { i, w -> MilestoneDto(i + 1L, "M$i", milestoneType = MilestoneType.OTHER_ACTIVITY, weightPct = w) },
        weights.sum(), SetStatus.DRAFT, milestonesEnabled = true, readOnly = false,
    )

    private fun form(existing: MilestoneSetDto, id: Long? = null, sent: MutableList<MilestoneRequest> = mutableListOf(),
                     reply: ApiResult<SavedMilestoneDto>? = null) = MilestoneFormViewModel(
        milestoneId = id,
        load = { ApiResult.Ok(existing) },
        loadBooths = { ApiResult.Ok(emptyList()) },
        save = { sent += it; reply ?: ApiResult.Ok(SavedMilestoneDto(MilestoneDto(9, it.name, milestoneType = it.milestoneType, weightPct = it.weightPct), 100, SetStatus.READY)) },
    )

    @Test
    fun remainingWeightCountsTheOtherMilestonesOnly() = runTest {
        val vm = form(set(20, 30, 20), id = 2)
        advanceUntilIdle()
        assertEquals("30", vm.state.value.weight)
        assertEquals(30, vm.state.value.remaining)
        vm.onWeight("45")
        assertEquals(15, vm.state.value.remaining)
    }

    @Test
    fun aWeightAboveWhatRemainsIsRefusedWithoutCallingTheServer() = runTest {
        val sent = mutableListOf<MilestoneRequest>()
        val vm = form(set(20, 50), sent = sent)
        advanceUntilIdle()
        vm.onName("Reflection")
        vm.onWeight("40")
        vm.submit()
        advanceUntilIdle()
        assertTrue(sent.isEmpty())
        assertEquals("Only 30% remains.", vm.state.value.errors["weightPct"])
    }

    @Test
    fun theServersWeightRefusalAppearsUnderTheWeight() = runTest {
        val over = ApiResult.Failure("WEIGHT_OVER_100", "The weights would total 110%. Only 20% remains.", "Lower it.", emptyMap(), 422)
        val vm = form(set(80), reply = over)
        advanceUntilIdle()
        vm.onName("X"); vm.onWeight("20")
        vm.submit()
        advanceUntilIdle()
        assertEquals(over.message, vm.state.value.errors["weightPct"])
        assertNull(vm.state.value.problem)
    }

    @Test
    fun quizBuilderNeedsTwoToSixChoicesAndAnAnswer() = runTest {
        val sent = mutableListOf<MilestoneRequest>()
        val vm = form(set(), sent = sent)
        advanceUntilIdle()
        vm.onType(MilestoneType.QUIZ); vm.onName("Quiz"); vm.onWeight("50")
        vm.onQuestionText(0, "2 + 2?"); vm.onChoice(0, 0, "3"); vm.onChoice(0, 1, "4")
        vm.submit()
        advanceUntilIdle()
        assertEquals("Question 1: select the correct choice.", vm.state.value.errors["questions"])
        vm.onChoice(0, 1, "3")
        vm.onCorrect(0, 1)
        assertFalse(vm.checkQuestions())
        assertEquals("Question 1: each choice must be different.", vm.state.value.errors["questions"])
        vm.onChoice(0, 1, "4")
        repeat(6) { vm.addChoice(0) }
        assertEquals(6, vm.state.value.questions[0].choices.size)
        repeat(4) { vm.removeChoice(0, 5 - it) }
        assertEquals(2, vm.state.value.questions[0].choices.size)
        assertTrue(vm.checkQuestions())
        vm.submit()
        advanceUntilIdle()
        val q = sent.single().questions.single()
        assertEquals(listOf("3", "4"), q.choices)
        assertEquals("4", q.correctAnswer)
        assertTrue(sent.single().graded)
        assertTrue(vm.state.value.done)
    }

    @Test
    fun aTimeWindowMustCloseAfterItOpens() = runTest {
        val vm = form(set())
        advanceUntilIdle()
        vm.onName("Talk"); vm.onWeight("10"); vm.onOpen(noon); vm.onClose(noon)
        vm.submit()
        advanceUntilIdle()
        assertNotNull(vm.state.value.errors["closeAt"])
    }

    // ---- milestone detail (UC-M05)

    private fun detail(type: MilestoneType, questions: List<QuestionView> = emptyList()) = MilestoneDetailDto(
        MyMilestoneDto(1, "Quiz", milestoneType = type, weightPct = 50, openAt = noon, closeAt = noon.plusSeconds(3600), state = MilestoneState.OPEN),
        questions,
    )

    @Test
    fun quizAnswersAreSentAsQuestionIdToChoiceAndOnlyWhenComplete() = runTest {
        val sent = mutableListOf<CompletionRequest>()
        val questions = listOf(QuestionView(11, "A?", listOf("x", "y"), 1), QuestionView(12, "B?", listOf("p", "q"), 1))
        val vm = MilestoneDetailViewModel({ ApiResult.Ok(detail(MilestoneType.QUIZ, questions)) },
            { sent += it; delay(100); ApiResult.Ok(CompletionResultDto(1, 1, noon, 1, 2, 50)) }, { ApiResult.NetworkError })
        advanceUntilIdle()
        vm.answer(11, "y")
        vm.submitAnswers()
        advanceUntilIdle()
        assertTrue(sent.isEmpty())
        assertEquals(setOf(12L), vm.state.value.unanswered)
        vm.answer(12, "p")
        vm.submitAnswers()
        vm.submitAnswers()
        advanceUntilIdle()
        assertEquals(listOf(CompletionRequest(mapOf("11" to "y", "12" to "p"))), sent)
        assertEquals(1, vm.state.value.result?.score)
    }

    @Test
    fun a423MeansPausedAndLocksTheMilestone() = runTest {
        val locked = ApiResult.Failure("MILESTONES_LOCKED", "Milestones are locked while paused.", "See a marshal.", emptyMap(), 423)
        val vm = MilestoneDetailViewModel({ ApiResult.Ok(detail(MilestoneType.OTHER_ACTIVITY)) }, { locked }, { ApiResult.NetworkError })
        advanceUntilIdle()
        vm.markComplete()
        advanceUntilIdle()
        assertTrue(vm.state.value.locked)
        assertNull(vm.state.value.problem)
    }

    @Test
    fun filesAreCheckedBeforeUpload() {
        assertNotNull(MilestoneDetailViewModel.fileError("notes.exe", 10))
        assertNotNull(MilestoneDetailViewModel.fileError("big.pdf", 10L * 1024 * 1024 + 1))
        assertNull(MilestoneDetailViewModel.fileError("Reflection.PDF", 2048))
    }

    // ---- marshal mode (UC-M09, M10)

    private val paused = AttendeePauseStatusDto(7, "John Doe", "Summit", ParticipationState.PAUSED, 50, PauseInfo(3, noon, "PENDING"))

    private class Clock(var t: Long = 1_000)

    @Test
    fun oneCodeOnManyFramesLooksUpOnceAndTheActionCarriesItsDuration() = runTest {
        val lookups = mutableListOf<LookupRequest>()
        val checks = mutableListOf<LookupRequest>()
        val clock = Clock()
        val vm = MarshalModeViewModel({ lookups += it; delay(50); ApiResult.Ok(paused) }, { checks += it; ApiResult.Ok(PauseCheckDto(3, noon)) },
            { ApiResult.NetworkError }, { ApiResult.NetworkError }, { ApiResult.Ok(emptyList()) }, now = { clock.t })
        repeat(15) { vm.onCode("EQR.abc") }
        advanceUntilIdle()
        repeat(15) { vm.onCode("EQR.abc") }
        assertEquals(1, lookups.size)
        clock.t += 2500
        vm.confirmPause()
        vm.confirmPause()
        advanceUntilIdle()
        assertEquals(listOf(LookupRequest("EQR.abc", 2500)), checks)
        assertNotNull(vm.state.value.done)
    }

    @Test
    fun aWrongCodeKeepsTheDialogOpenWithTheCount() = runTest {
        val wrong = ApiResult.Failure("WRONG_CODE", "Wrong code (2 of 5).", "Check the event code and try again.", emptyMap(), 401)
        val sent = mutableListOf<ResumeRequest>()
        var reply: ApiResult<ResumeResultDto> = wrong
        val vm = MarshalModeViewModel({ ApiResult.Ok(paused) }, { ApiResult.NetworkError }, { sent += it; reply },
            { ApiResult.NetworkError }, { ApiResult.Ok(emptyList()) })
        vm.onCode("EQR.abc")
        advanceUntilIdle()
        vm.openCodeDialog()
        vm.resume(" ")
        assertTrue(sent.isEmpty())
        vm.resume("Nope1234")
        advanceUntilIdle()
        assertTrue(vm.state.value.codeDialog)
        assertTrue(vm.state.value.codeMessage!!.contains("2 of 5"))
        assertNull(vm.state.value.problem)
        reply = ApiResult.Ok(ResumeResultDto(ParticipationState.ACTIVE, 600))
        vm.resume("Resume2026")
        advanceUntilIdle()
        assertFalse(vm.state.value.codeDialog)
        assertTrue(vm.state.value.done!!.contains("10 min"))
        assertEquals("EQR.abc", sent.last().qrValue)
    }

    @Test
    fun anUnknownCodeShowsTheReasonAndScanNextStartsOver() = runTest {
        val invalid = ApiResult.Failure("INVALID_QR", "This QR code is not a registration of this event.", "Scan again.", emptyMap(), 404)
        val vm = MarshalModeViewModel({ invalid }, { ApiResult.NetworkError }, { ApiResult.NetworkError }, { ApiResult.NetworkError },
            { ApiResult.Ok(emptyList()) })
        vm.onCode("garbage")
        advanceUntilIdle()
        assertEquals(invalid, vm.state.value.problem)
        vm.scanNext()
        assertTrue(vm.state.value.scanning)
    }

    // ---- evaluation

    @Test
    fun noBaselineYetIsALoadedEmptyForm() = runTest {
        val vm = com.eventqr.app.feature.evaluation.EvaluationViewModel(
            loadBaseline = { ApiResult.Ok(null) }, saveBaseline = { ApiResult.NetworkError },
            loadSamples = { ApiResult.NetworkError }, draw = { ApiResult.NetworkError }, saveManual = { _, _ -> ApiResult.NetworkError },
            loadMetrics = { ApiResult.NetworkError }, loadAccounts = { ApiResult.NetworkError }, setAccounts = { ApiResult.NetworkError },
            export = { error("unused") },
        )
        vm.baseline.refresh()
        advanceUntilIdle()
        assertNotNull(vm.baseline.state.value.data)
        assertFalse(vm.baseline.state.value.loading)
        assertEquals("", vm.baselineState.value.method)
    }

    @Test
    fun savingAManualEntryCountsItAsVerified() = runTest {
        val sample = SampleDto(sampleId = 7, registrationId = 70, attendeeName = "Nina Lim", manual = null)
        val vm = com.eventqr.app.feature.evaluation.EvaluationViewModel(
            loadBaseline = { ApiResult.Ok(null) }, saveBaseline = { ApiResult.NetworkError },
            loadSamples = { ApiResult.Ok(SamplesDto(eventEnded = true, attendedCount = 5, entered = 0, milestones = emptyList(), samples = listOf(sample))) },
            draw = { ApiResult.NetworkError }, saveManual = { _, r -> ApiResult.Ok(ManualDto(r.manualProgressPct!!, r.expectedCertificateType!!)) },
            loadMetrics = { ApiResult.NetworkError }, loadAccounts = { ApiResult.NetworkError }, setAccounts = { ApiResult.NetworkError },
            export = { error("unused") },
        )
        vm.samples.refresh(); advanceUntilIdle()
        assertEquals(0, vm.entered.value.size)
        vm.onManualProgress(7, "70"); vm.onManualType(7, CertificateType.COMPLETION)
        vm.saveManual(7); advanceUntilIdle()
        assertEquals(setOf(7L), vm.entered.value)
        vm.onManualProgress(7, "80")
        assertEquals(setOf(7L), vm.entered.value)
    }

    // ---- secret code and questionnaire

    @Test
    fun secretCodeIsCheckedLocallyFirst() = runTest {
        val sent = mutableListOf<SetCodeRequest>()
        val vm = SecretCodeViewModel({ ApiResult.NetworkError }, { sent += it; ApiResult.NetworkError }, { ApiResult.NetworkError })
        vm.onCode("Gate-26"); vm.save()
        assertNotNull(vm.form.value.errors["code"])
        vm.onCode("Gate2026"); vm.onConfirm("Gate2027"); vm.save()
        assertNotNull(vm.form.value.errors["confirm"])
        advanceUntilIdle()
        assertTrue(sent.isEmpty())
    }

    @Test
    fun theQuestionnaireRefusesToSubmitWithUnansweredItemsOrNoConsent() = runTest {
        val sent = mutableListOf<ResponseRequest>()
        val items = (1L..6L).map { ItemDto(it, if (it <= 3) "PERCEIVED_USEFULNESS" else "PERCEIVED_EASE_OF_USE", "Item $it") }
        val vm = FeedbackViewModel({ ApiResult.Ok(QuestionnaireDto("Summit", "OPEN", false, "ATTENDEE", items)) }, { sent += it; ApiResult.Ok(Unit) })
        advanceUntilIdle()
        (1L..5L).forEach { vm.rate(it, 4) }
        vm.consent(true)
        vm.submit()
        advanceUntilIdle()
        assertEquals(listOf(6L), vm.missing())
        assertTrue(sent.isEmpty())
        vm.rate(6, 5)
        vm.consent(false)
        vm.submit()
        advanceUntilIdle()
        assertTrue(sent.isEmpty())
        vm.consent(true)
        vm.submit()
        advanceUntilIdle()
        assertEquals(6, sent.single().ratings.size)
        assertEquals(5, sent.single().ratings["6"])
        assertTrue(vm.state.value.submitted)
    }
}
