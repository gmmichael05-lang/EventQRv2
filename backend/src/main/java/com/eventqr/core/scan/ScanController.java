package com.eventqr.core.scan;

import com.eventqr.core.scan.ScanPurposeService.ScanPurposeDto;
import com.eventqr.core.scan.ScanService.ScanDto;
import com.eventqr.integration.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/events/{eventId}")
class ScanController {
    record ScanRequest(@NotBlank(message = "Scan a QR code.") String qrValue,
                       @NotNull(message = "Choose a scan purpose.") Long scanPurposeId) {
    }

    record AddPurposeRequest(@NotBlank(message = "Enter a name.")
                             @Size(max = 120, message = "Use at most 120 characters.") String name) {
    }

    private final ScanService scans;
    private final ScanPurposeService purposes;

    ScanController(ScanService scans, ScanPurposeService purposes) {
        this.scans = scans;
        this.purposes = purposes;
    }

    @PostMapping("/scans")
    @ResponseStatus(HttpStatus.CREATED)
    ScanDto scan(@PathVariable Long eventId, @Valid @RequestBody ScanRequest req,
                 @AuthenticationPrincipal CurrentUser user) {
        return scans.scan(eventId, req.qrValue(), req.scanPurposeId(), user);
    }

    @GetMapping("/scan-purposes")
    List<ScanPurposeDto> purposes(@PathVariable Long eventId, @AuthenticationPrincipal CurrentUser user) {
        return purposes.list(eventId, user);
    }

    @PostMapping("/scan-purposes")
    @ResponseStatus(HttpStatus.CREATED)
    ScanPurposeDto addPurpose(@PathVariable Long eventId, @Valid @RequestBody AddPurposeRequest req,
                              @AuthenticationPrincipal CurrentUser user) {
        return purposes.add(eventId, req.name(), user);
    }
}
