package com.eventqr.milestone;

import com.eventqr.core.common.ApiException;
import com.eventqr.integration.CurrentUser;
import com.eventqr.integration.EventAccessChecker;
import com.eventqr.integration.EventInfo;
import com.eventqr.integration.MilestoneModeReader;
import com.eventqr.milestone.MilestoneDtos.SettingDto;
import com.eventqr.participation.MilestoneCompletionRepository;
import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** UC-M01. Also tells the base whether an event uses milestones. */
@Service
public class MilestoneSettingsService implements MilestoneModeReader {
    private final EventMilestoneSettingRepository settings;
    private final MilestoneRepository milestones;
    private final MilestoneCompletionRepository completions;
    private final EventAccessChecker access;
    private final Clock clock;

    MilestoneSettingsService(EventMilestoneSettingRepository settings, MilestoneRepository milestones,
                             MilestoneCompletionRepository completions, EventAccessChecker access, Clock clock) {
        this.settings = settings;
        this.milestones = milestones;
        this.completions = completions;
        this.access = access;
        this.clock = clock;
    }

    @Override
    public boolean milestonesEnabled(Long eventId) {
        return settings.findByEventId(eventId).map(EventMilestoneSetting::isMilestonesEnabled).orElse(false);
    }

    public boolean isReady(Long eventId) {
        return settings.findByEventId(eventId).map(s -> s.isMilestonesEnabled() && s.getSetStatus() == SetStatus.READY)
                .orElse(false);
    }

    public SetStatus setStatus(Long eventId) {
        return settings.findByEventId(eventId).map(EventMilestoneSetting::getSetStatus).orElse(SetStatus.DRAFT);
    }

    public void requireEnabled(Long eventId) {
        if (!milestonesEnabled(eventId)) {
            throw ApiException.conflict("ATTENDANCE_ONLY", "This event uses attendance only.",
                    "The existing attendance certificate applies.");
        }
    }

    @Transactional(readOnly = true)
    SettingDto get(Long eventId, CurrentUser user) {
        return dto(access.requireOrganizer(user.userId(), eventId));
    }

    @Transactional
    SettingDto setEnabled(Long eventId, boolean enabled, CurrentUser user) {
        EventInfo event = access.requireOrganizer(user.userId(), eventId);
        EventMilestoneSetting setting = settings.findByEventId(eventId)
                .orElseGet(() -> new EventMilestoneSetting(eventId, clock.instant()));
        if (setting.isMilestonesEnabled() != enabled) {
            if (completions.countByEventId(eventId) > 0) {
                throw ApiException.conflict("MILESTONES_LOCKED",
                        "Milestones cannot be turned off after attendees have completed them.",
                        "Keep milestones on for this event.");
            }
            if (enabled && event.hasStarted(clock.instant())) {
                throw ApiException.conflict("EVENT_STARTED",
                        "The event has started, so milestones can no longer be turned on.",
                        "Turn milestones on before an event starts.");
            }
            setting.enable(enabled, user.userId(), clock.instant());
            settings.save(setting);
        }
        return dto(event);
    }

    /** READY only at exactly 100% (NFR-REL-M01). */
    @Transactional
    public SetStatus refreshSetStatus(Long eventId) {
        EventMilestoneSetting setting = settings.findByEventId(eventId)
                .orElseGet(() -> new EventMilestoneSetting(eventId, clock.instant()));
        SetStatus status = milestones.totalWeight(eventId) == 100 ? SetStatus.READY : SetStatus.DRAFT;
        setting.status(status, clock.instant());
        settings.save(setting);
        return status;
    }

    private SettingDto dto(EventInfo event) {
        Long id = event.eventId();
        EventMilestoneSetting setting = settings.findByEventId(id).orElse(null);
        return new SettingDto(id, setting != null && setting.isMilestonesEnabled(),
                setting == null ? SetStatus.DRAFT : setting.getSetStatus(),
                milestones.findByEventIdOrderByDisplayOrderAscMilestoneIdAsc(id).size(), milestones.totalWeight(id),
                completions.countByEventId(id) > 0, event.hasStarted(clock.instant()));
    }
}
