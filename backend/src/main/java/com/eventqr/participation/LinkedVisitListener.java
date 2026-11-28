package com.eventqr.participation;

import com.eventqr.integration.VisitRecorded;
import com.eventqr.milestone.Milestone;
import com.eventqr.milestone.MilestoneRepository;
import com.eventqr.milestone.MilestoneSettingsService;
import com.eventqr.integration.EventInfo;
import com.eventqr.integration.EventReader;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** A booth or session scan completes a linked Other Activity, unless the attendee is paused (then it is flagged). */
@Component
class LinkedVisitListener {
    private final MilestoneRepository milestones;
    private final MilestoneSettingsService settings;
    private final ParticipationActivationService participation;
    private final MilestoneCompletionRepository completions;
    private final MilestoneCompletionService completionService;
    private final LockedAttemptHandler locked;
    private final EventReader events;
    private final com.eventqr.integration.RegistrationReader registrations;

    LinkedVisitListener(MilestoneRepository milestones, MilestoneSettingsService settings,
                        ParticipationActivationService participation, MilestoneCompletionRepository completions,
                        MilestoneCompletionService completionService, LockedAttemptHandler locked, EventReader events,
                        com.eventqr.integration.RegistrationReader registrations) {
        this.milestones = milestones;
        this.settings = settings;
        this.participation = participation;
        this.completions = completions;
        this.completionService = completionService;
        this.locked = locked;
        this.events = events;
        this.registrations = registrations;
    }

    @EventListener
    void onVisit(VisitRecorded visit) {
        if (!settings.isReady(visit.eventId())) {
            return;
        }
        var linked = milestones.findByEventIdAndLinkedScanPurposeId(visit.eventId(), visit.scanPurposeId());
        if (linked.isEmpty()) {
            return;
        }
        EventInfo event = events.require(visit.eventId());
        ParticipationStatus status = participation.lockAndActivate(visit.registrationId());
        for (Milestone m : linked) {
            if (completions.existsByMilestoneIdAndRegistrationId(m.getMilestoneId(), visit.registrationId())) {
                continue;
            }
            if (status.getStatus() == ParticipationState.PAUSED) {
                // The attendee is the one whose relay attempt this may be.
                locked.flag(visit.eventId(), visit.registrationId(),
                        registrations.require(visit.registrationId()).attendeeId(), "Booth scan for " + m.getName());
                continue;
            }
            boolean open = !visit.visitedAt().isBefore(m.opensAt(event.startsAt()))
                    && visit.visitedAt().isBefore(m.closesAt(event.endsAt()));
            if (status.getStatus() == ParticipationState.ACTIVE && open) {
                completionService.recordLinked(m, visit.registrationId(), visit.visitTransactionId(), visit.visitedAt(), status);
            }
        }
    }
}
