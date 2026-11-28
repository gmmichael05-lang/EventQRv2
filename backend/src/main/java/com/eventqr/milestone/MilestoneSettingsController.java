package com.eventqr.milestone;

import com.eventqr.core.common.ApiException;
import com.eventqr.integration.CurrentUser;
import com.eventqr.milestone.MilestoneDtos.SettingDto;
import com.eventqr.milestone.MilestoneDtos.UpdateSettingRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class MilestoneSettingsController {
    private final MilestoneSettingsService service;

    MilestoneSettingsController(MilestoneSettingsService service) {
        this.service = service;
    }

    @GetMapping("/events/{eventId}/milestone-settings")
    SettingDto get(@PathVariable Long eventId, @AuthenticationPrincipal CurrentUser user) {
        return service.get(eventId, user);
    }

    @PutMapping("/events/{eventId}/milestone-settings")
    SettingDto update(@PathVariable Long eventId, @RequestBody UpdateSettingRequest req,
                      @AuthenticationPrincipal CurrentUser user) {
        if (req.enabled() == null) {
            throw ApiException.invalidField("enabled", "Choose on or off.");
        }
        return service.setEnabled(eventId, req.enabled(), user);
    }
}
