package com.eventqr.core.staff;

import com.eventqr.integration.CurrentUser;
import com.eventqr.integration.StaffAssignmentInfo;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/events/{eventId}/staff")
class StaffController {
    record AddStaffRequest(@NotBlank(message = "Enter the staff email.") String email) {
    }

    private final StaffService staff;

    StaffController(StaffService staff) {
        this.staff = staff;
    }

    @GetMapping
    List<StaffAssignmentInfo> list(@PathVariable Long eventId, @AuthenticationPrincipal CurrentUser user) {
        return staff.list(eventId, user);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    StaffAssignmentInfo add(@PathVariable Long eventId, @Valid @RequestBody AddStaffRequest req,
                            @AuthenticationPrincipal CurrentUser user) {
        return staff.add(eventId, req.email(), user);
    }

    @DeleteMapping("/{assignmentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void remove(@PathVariable Long eventId, @PathVariable Long assignmentId,
                @AuthenticationPrincipal CurrentUser user) {
        staff.remove(eventId, assignmentId, user);
    }
}
