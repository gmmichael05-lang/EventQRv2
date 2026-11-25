package com.eventqr.integration;

import java.time.Instant;

public record EventInfo(Long eventId, String eventName, String venue, Long organizerId, Instant startsAt,
                        Instant endsAt) {

    public boolean hasStarted(Instant now) {
        return !now.isBefore(startsAt);
    }

    public boolean hasEnded(Instant now) {
        return !now.isBefore(endsAt);
    }
}
