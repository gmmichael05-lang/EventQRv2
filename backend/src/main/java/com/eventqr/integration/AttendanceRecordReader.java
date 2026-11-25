package com.eventqr.integration;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Reads existing entry and attendance records; either one is enough. Named in SDD 3.2. */
public interface AttendanceRecordReader {
    List<Long> attendedRegistrations(Long eventId);

    boolean hasAttended(Long registrationId);

    Optional<Instant> firstAttendedAt(Long registrationId);

    Map<Long, Instant> firstAttendedByRegistration(Long eventId);
}
