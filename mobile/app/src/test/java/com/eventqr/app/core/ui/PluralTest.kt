package com.eventqr.app.core.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class PluralTest {
    @Test
    fun oneIsSingularEverythingElseIsPlural() {
        assertEquals("0 responses", plural(0, "response"))
        assertEquals("1 response", plural(1, "response"))
        assertEquals("2 responses", plural(2, "response"))
        assertEquals("1 attendee", plural(1L, "attendee"))
    }
}
