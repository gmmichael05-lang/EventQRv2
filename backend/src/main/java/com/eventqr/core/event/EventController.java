package com.eventqr.core.event;

import com.eventqr.core.event.EventDtos.EventDto;
import com.eventqr.core.event.EventDtos.EventRequest;
import com.eventqr.integration.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/events")
class EventController {
    private final EventService events;

    EventController(EventService events) {
        this.events = events;
    }

    @GetMapping
    List<EventDto> list(@AuthenticationPrincipal CurrentUser user) {
        return events.list(user);
    }

    @GetMapping("/{eventId}")
    EventDto get(@PathVariable Long eventId, @AuthenticationPrincipal CurrentUser user) {
        return events.get(eventId, user);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    EventDto create(@Valid @RequestBody EventRequest req, @AuthenticationPrincipal CurrentUser user) {
        return events.create(req, user);
    }

    @DeleteMapping("/{eventId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Long eventId, @AuthenticationPrincipal CurrentUser user) {
        events.delete(eventId, user);
    }

    @PutMapping("/{eventId}")
    EventDto update(@PathVariable Long eventId, @Valid @RequestBody EventRequest req,
                    @AuthenticationPrincipal CurrentUser user) {
        return events.update(eventId, req, user);
    }
}
