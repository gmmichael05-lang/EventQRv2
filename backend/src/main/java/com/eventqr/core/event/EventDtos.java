package com.eventqr.core.event;

import com.eventqr.integration.EventInfo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class EventDtos {
    private EventDtos() {
    }

    public enum Phase {
        UPCOMING, RUNNING, ENDED;

        static Phase of(EventInfo e, Instant now) {
            return e.hasEnded(now) ? ENDED : e.hasStarted(now) ? RUNNING : UPCOMING;
        }
    }

    record EventRequest(
            @NotBlank(message = "Enter the event name.")
            @Size(max = 150, message = "Use at most 150 characters.") String eventName,
            @Size(max = 2000, message = "Use at most 2000 characters.") String description,
            @NotBlank(message = "Enter the venue.")
            @Size(max = 200, message = "Use at most 200 characters.") String venue,
            @NotNull(message = "Choose the start time.") Instant startsAt,
            @NotNull(message = "Choose the end time.") Instant endsAt) {
    }

    /** registrationId is the signed-in attendee's own registration, if any. */
    public record EventDto(Long eventId, String eventName, String description, String venue, Long organizerId,
                           Instant startsAt, Instant endsAt, Phase phase, Long registrationId) {
        public static EventDto of(Event event, Instant now, Long registrationId) {
            EventInfo e = event.info();
            return new EventDto(e.eventId(), e.eventName(), event.getDescription(), e.venue(), e.organizerId(),
                    e.startsAt(), e.endsAt(), Phase.of(e, now), registrationId);
        }
    }
}
