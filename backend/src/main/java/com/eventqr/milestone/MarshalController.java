package com.eventqr.milestone;

import com.eventqr.core.common.ApiException;
import com.eventqr.integration.CurrentUser;
import com.eventqr.milestone.MarshalAssignmentService.MarshalDto;
import com.eventqr.milestone.MarshalAssignmentService.MarshalEventDto;
import com.eventqr.milestone.MarshalAssignmentService.StaffRoleDto;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class MarshalController {
    record AssignMarshalRequest(Long staffAssignmentId) {
    }

    private final MarshalAssignmentService service;

    MarshalController(MarshalAssignmentService service) {
        this.service = service;
    }

    @GetMapping("/events/{eventId}/marshals")
    List<StaffRoleDto> list(@PathVariable Long eventId, @AuthenticationPrincipal CurrentUser user) {
        return service.list(eventId, user);
    }

    @PostMapping("/events/{eventId}/marshals")
    @ResponseStatus(HttpStatus.CREATED)
    MarshalDto assign(@PathVariable Long eventId, @RequestBody AssignMarshalRequest req,
                      @AuthenticationPrincipal CurrentUser user) {
        if (req.staffAssignmentId() == null) {
            throw ApiException.invalidField("staffAssignmentId", "Choose a staff member.");
        }
        return service.assign(eventId, req.staffAssignmentId(), user);
    }

    @DeleteMapping("/events/{eventId}/marshals/{marshalAssignmentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void remove(@PathVariable Long eventId, @PathVariable Long marshalAssignmentId,
                @AuthenticationPrincipal CurrentUser user) {
        service.remove(eventId, marshalAssignmentId, user);
    }

    /** Events where the signed-in staff member is a marshal; drives the Marshal Mode entry. */
    @GetMapping("/marshal/events")
    List<MarshalEventDto> myEvents(@AuthenticationPrincipal CurrentUser user) {
        return service.myEvents(user);
    }
}
