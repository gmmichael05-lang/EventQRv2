package com.eventqr.app.core.network

import com.eventqr.app.core.AppContainer
import com.eventqr.app.core.session.SessionStorage
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ApiResultTest {
    private val server = MockWebServer()
    private lateinit var container: AppContainer
    private val signedIn = SessionDto("token-1", UserDto(1, "a@x.com", "Ana", Role.ATTENDEE))

    private class Memory : SessionStorage {
        var value: String? = null
        override fun load() = value
        override fun save(value: String?) { this.value = value }
    }

    @Before
    fun start() {
        server.start()
        container = AppContainer(server.url("/").toString(), Memory())
        container.session.signIn(signedIn)
    }

    @After
    fun stop() = server.shutdown()

    private fun reply(status: Int, body: String) = server.enqueue(
        MockResponse().setResponseCode(status).setHeader("Content-Type", "application/json").setBody(body),
    )

    @Test
    fun serverErrorKeepsItsMessageNextStepAndFields() = runTest {
        reply(400, """{"code":"VALIDATION_FAILED","message":"Enter the venue.","nextStep":"Fix it.","fieldErrors":{"venue":"Enter the venue."}}""")
        val result = apiCall { container.api.events() } as ApiResult.Failure
        assertEquals("Enter the venue.", result.message)
        assertEquals("Fix it.", result.nextStep)
        assertEquals("Enter the venue.", result.fieldErrors["venue"])
        assertEquals(400, result.httpStatus)
    }

    @Test
    fun nonJsonErrorsAndBrokenBodiesBecomeAFailure() = runTest {
        reply(502, "<html>Bad gateway</html>")
        assertEquals("SERVER_ERROR", (apiCall { container.api.events() } as ApiResult.Failure).code)
        reply(200, """{"not":"a list"}""")
        assertTrue(apiCall { container.api.events() } is ApiResult.Failure)
    }

    @Test
    fun noConnectionIsANetworkError() = runTest {
        server.shutdown()
        assertEquals(ApiResult.NetworkError, apiCall { container.api.events() })
    }

    @Test
    fun emptySuccessAndEmptyFailureAreToldApart() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))
        assertTrue(apiCall { container.api.removeStaff(1, 2) } is ApiResult.Ok)
        reply(404, """{"code":"STAFF_NOT_FOUND","message":"Gone.","nextStep":"Refresh."}""")
        assertEquals("STAFF_NOT_FOUND", (apiCall { container.api.removeStaff(1, 2) } as ApiResult.Failure).code)
    }

    @Test
    fun expiredSessionSignsOutButAWrongCodeDoesNot() = runTest {
        reply(401, """{"code":"WRONG_CODE","message":"Wrong code.","nextStep":"Try again."}""")
        apiCall { container.api.events() }
        assertNotNull(container.session.session.value)
        reply(401, """{"code":"UNAUTHENTICATED","message":"Not signed in.","nextStep":"Sign in."}""")
        apiCall { container.api.events() }
        assertNull(container.session.session.value)
    }

    @Test
    fun aLateReplyToAnOldTokenDoesNotEndANewSession() {
        container.session.signIn(signedIn.copy(token = "token-2"))
        container.session.expire("token-1")
        assertEquals("token-2", container.session.session.value?.token)
    }

    @Test
    fun tokenIsSentAndTimesAreRead() = runTest {
        reply(200, """[{"eventId":1,"eventName":"E","venue":"V","organizerId":2,"startsAt":"2026-11-25T10:00:00.123456Z","endsAt":"2026-11-25T12:00:00Z","phase":"RUNNING","extra":1}]""")
        val events = (apiCall { container.api.events() } as ApiResult.Ok).value
        assertEquals(Phase.RUNNING, events.single().phase)
        assertEquals("Bearer token-1", server.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun theSessionSurvivesARestartAndACorruptOneIsIgnored() {
        val storage = Memory()
        AppContainer("http://localhost/", storage).session.signIn(signedIn)
        assertEquals("Ana", AppContainer("http://localhost/", storage).session.session.value?.user?.fullName)
        storage.value = "{broken"
        assertNull(AppContainer("http://localhost/", storage).session.session.value)
    }
}
