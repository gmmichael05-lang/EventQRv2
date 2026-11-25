package com.eventqr.app.feature

import com.eventqr.app.MainDispatcherRule
import com.eventqr.app.core.network.ApiResult
import com.eventqr.app.core.network.EventDto
import com.eventqr.app.core.network.EventRequest
import com.eventqr.app.core.network.LoginRequest
import com.eventqr.app.core.network.Phase
import com.eventqr.app.core.network.PurposeType
import com.eventqr.app.core.network.Role
import com.eventqr.app.core.network.ScanDto
import com.eventqr.app.core.network.ScanPurposeDto
import com.eventqr.app.core.network.ScanRequest
import com.eventqr.app.core.network.SessionDto
import com.eventqr.app.core.network.UserDto
import com.eventqr.app.core.ui.Loader
import com.eventqr.app.feature.auth.AuthViewModel
import com.eventqr.app.feature.organizer.EventFormViewModel
import com.eventqr.app.feature.staff.ScanViewModel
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
class ViewModelsTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val noon = Instant.parse("2026-12-01T12:00:00Z")
    private val failure = ApiResult.Failure("DUPLICATE_SCAN", "John Doe already has a record for Entry.", "No new scan is needed.", emptyMap(), 409)

    // ---- sign in

    @Test
    fun emptySignInShowsFieldErrorsWithoutCallingTheServer() = runTest {
        var calls = 0
        val vm = AuthViewModel({ calls++; ApiResult.NetworkError }, { ApiResult.NetworkError }, {})
        vm.signIn()
        advanceUntilIdle()
        assertEquals(0, calls)
        assertEquals(setOf("email", "password"), vm.uiState.value.errors.keys)
    }

    @Test
    fun doubleTapSignsInOnceAndTrimsTheEmail() = runTest {
        val sent = mutableListOf<LoginRequest>()
        var session: SessionDto? = null
        val vm = AuthViewModel(
            { sent += it; delay(100); ApiResult.Ok(SessionDto("t", UserDto(1, it.email, "Ana", Role.ATTENDEE))) },
            { ApiResult.NetworkError },
            { session = it },
        )
        vm.onEmail(" a@x.com ")
        vm.onPassword("Passw0rd!")
        vm.signIn()
        vm.signIn()
        advanceUntilIdle()
        assertEquals(listOf(LoginRequest("a@x.com", "Passw0rd!")), sent)
        assertEquals("t", session?.token)
        assertEquals("", vm.uiState.value.password)
    }

    @Test
    fun failedSignInKeepsTheFormAndShowsTheReason() = runTest {
        val wrong = ApiResult.Failure("BAD_CREDENTIALS", "The email or password is not correct.", "Check both.", emptyMap(), 401)
        val vm = AuthViewModel({ wrong }, { wrong }, {})
        vm.onEmail("a@x.com")
        vm.onPassword("nope")
        vm.signIn()
        advanceUntilIdle()
        assertEquals(wrong, vm.uiState.value.problem)
        assertEquals("a@x.com", vm.uiState.value.email)
        assertFalse(vm.uiState.value.busy)
    }

    // ---- event form

    @Test
    fun endBeforeStartIsAFieldErrorAndNothingIsSent() = runTest {
        val sent = mutableListOf<EventRequest>()
        val vm = EventFormViewModel(null) { sent += it; ApiResult.NetworkError }
        vm.onName("Summit")
        vm.onVenue("Hall")
        vm.onStart(noon)
        vm.onEnd(noon)
        vm.submit()
        advanceUntilIdle()
        assertTrue(sent.isEmpty())
        assertEquals("The end must be after the start.", vm.uiState.value.errors["endsAt"])
    }

    @Test
    fun serverFieldErrorsAppearOnTheForm() = runTest {
        val vm = EventFormViewModel(null) {
            ApiResult.Failure("VALIDATION_FAILED", "Too long", "Fix", mapOf("venue" to "Use at most 200 characters."), 400)
        }
        vm.onName("Summit"); vm.onVenue("Hall"); vm.onStart(noon); vm.onEnd(noon.plusSeconds(60))
        vm.submit()
        advanceUntilIdle()
        assertEquals("Use at most 200 characters.", vm.uiState.value.errors["venue"])
        assertNull(vm.uiState.value.problem)
    }

    @Test
    fun editingCannotSaveUntilTheEventHasLoaded() = runTest {
        var saves = 0
        val vm = EventFormViewModel({ ApiResult.NetworkError }) { saves++; ApiResult.NetworkError }
        advanceUntilIdle()
        vm.submit()
        advanceUntilIdle()
        assertEquals(0, saves)
        assertNotNull(vm.uiState.value.problem)
    }

    @Test
    fun savingClosesTheForm() = runTest {
        val vm = EventFormViewModel(null) {
            ApiResult.Ok(EventDto(1, it.eventName, it.description, it.venue, 1, it.startsAt, it.endsAt, Phase.UPCOMING))
        }
        vm.onName("Summit"); vm.onVenue("Hall"); vm.onStart(noon); vm.onEnd(noon.plusSeconds(60))
        vm.submit()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.saved)
    }

    // ---- scanning

    private val entry = ScanPurposeDto(1, "Entry", PurposeType.ENTRY)

    private fun scanner(sent: MutableList<ScanRequest>, reply: ApiResult<ScanDto>) =
        ScanViewModel({ ApiResult.Ok(listOf(entry)) }) { sent += it; delay(300); reply }

    @Test
    fun oneQrOnManyFramesSendsOneRequest() = runTest {
        val sent = mutableListOf<ScanRequest>()
        val vm = scanner(sent, ApiResult.Ok(ScanDto(7, "John Doe", "Entry", noon)))
        advanceUntilIdle()
        repeat(20) { vm.onCode("EQR.abc") }
        advanceUntilIdle()
        repeat(20) { vm.onCode("EQR.abc") }
        advanceUntilIdle()
        assertEquals(1, sent.size)
        assertEquals("John Doe", vm.uiState.value.accepted?.attendeeName)
        vm.next()
        vm.onCode("EQR.def")
        advanceUntilIdle()
        assertEquals(listOf("EQR.abc", "EQR.def"), sent.map { it.qrValue })
    }

    @Test
    fun aRejectedScanShowsTheServerReason() = runTest {
        val vm = scanner(mutableListOf(), failure)
        advanceUntilIdle()
        vm.onCode("EQR.abc")
        advanceUntilIdle()
        assertEquals(failure, vm.uiState.value.rejected)
        assertNull(vm.uiState.value.accepted)
    }

    @Test
    fun nothingIsSentBeforeAPurposeIsKnown() = runTest {
        val sent = mutableListOf<ScanRequest>()
        val vm = ScanViewModel({ ApiResult.NetworkError }) { sent += it; ApiResult.NetworkError }
        advanceUntilIdle()
        vm.onCode("EQR.abc")
        advanceUntilIdle()
        assertTrue(sent.isEmpty())
    }

    // ---- loading

    @Test
    fun aFailedRefreshKeepsTheLastDataAndSaysSo() = runTest {
        var reply: ApiResult<String> = ApiResult.Ok("first")
        val loader = Loader(this) { reply }
        loader.refresh()
        advanceUntilIdle()
        reply = ApiResult.NetworkError
        loader.refresh()
        advanceUntilIdle()
        assertEquals("first", loader.state.value.data)
        assertEquals(ApiResult.NetworkError, loader.state.value.problem)
        assertFalse(loader.state.value.loading)
    }
}
