package com.eventqr.integration;

import java.time.Instant;

/** Lets the extension refuse a schedule that would leave its records outside the event. */
public interface ScheduleChangeGuard {
    void check(Long eventId, Instant startsAt, Instant endsAt);
}
