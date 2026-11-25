package com.eventqr.integration;

public interface EventReader {
    /** Throws 404 EVENT_NOT_FOUND when the event does not exist. */
    EventInfo require(Long eventId);
}
