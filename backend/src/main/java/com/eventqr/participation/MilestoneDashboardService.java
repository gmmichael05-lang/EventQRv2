package com.eventqr.participation;

import com.eventqr.certificate.CertificateDecision;
import com.eventqr.certificate.CertificateDecisionRepository;
import com.eventqr.certificate.CertificateDecisionService;
import com.eventqr.certificate.CertificateDecisionService.ProposalDto;
import com.eventqr.certificate.CertificateType;
import com.eventqr.integration.CurrentUser;
import com.eventqr.integration.EventAccessChecker;
import com.eventqr.integration.EventInfo;
import com.eventqr.integration.RegistrationInfo;
import com.eventqr.integration.RegistrationReader;
import com.eventqr.milestone.MilestoneSettingsService;
import com.eventqr.participation.ParticipationActivationService.Effective;
import com.eventqr.pause.EntryType;
import com.eventqr.pause.LogResult;
import com.eventqr.pause.PauseActivityEntry;
import com.eventqr.pause.PauseActivityLogRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** UC-M06 summary and attendee list. */
@Service
public class MilestoneDashboardService {
    public record AttendeeRowDto(Long registrationId, String attendeeName, ParticipationState status, int progressPct,
                                 CertificateType proposedType, CertificateType finalType) {
    }

    public record DashboardDto(String eventName, DashboardSummary summary, List<AttendeeRowDto> attendees) {
    }

    private final EventAccessChecker access;
    private final MilestoneSettingsService settings;
    private final RegistrationReader registrations;
    private final ParticipationActivationService participation;
    private final PauseActivityLogRepository logs;
    private final CertificateDecisionService certificates;
    private final CertificateDecisionRepository decisions;

    MilestoneDashboardService(EventAccessChecker access, MilestoneSettingsService settings,
                              RegistrationReader registrations, ParticipationActivationService participation,
                              PauseActivityLogRepository logs, CertificateDecisionService certificates,
                              CertificateDecisionRepository decisions) {
        this.access = access;
        this.settings = settings;
        this.registrations = registrations;
        this.participation = participation;
        this.logs = logs;
        this.certificates = certificates;
        this.decisions = decisions;
    }

    @Transactional(readOnly = true)
    public DashboardDto dashboard(Long eventId, CurrentUser user) {
        EventInfo event = access.requireOrganizer(user.userId(), eventId);
        settings.requireEnabled(eventId);
        List<RegistrationInfo> people = registrations.listByEvent(eventId);
        Map<Long, Effective> status = participation.effectiveForEvent(eventId);
        Map<Long, ProposalDto> proposed = certificates.proposals(eventId).stream()
                .collect(Collectors.toMap(ProposalDto::registrationId, Function.identity()));
        Map<Long, CertificateDecision> finals = decisions.ofEvent(eventId).stream()
                .collect(Collectors.toMap(CertificateDecision::getRegistrationId, Function.identity()));
        List<AttendeeRowDto> rows = people.stream().map(r -> {
            Effective e = status.get(r.registrationId());
            ProposalDto p = proposed.get(r.registrationId());
            CertificateDecision d = finals.get(r.registrationId());
            return new AttendeeRowDto(r.registrationId(), r.attendeeName(), e.state(), e.progressPct(),
                    p == null ? null : p.certificateType(), d == null ? null : d.getCertificateType());
        }).toList();
        List<PauseActivityEntry> log = logs.findByEventIdOrderByLogIdDesc(eventId);
        Map<String, Long> byType = new LinkedHashMap<>();
        for (CertificateType t : CertificateType.values()) {
            byType.put(t.name(), rows.stream().filter(r -> (r.finalType() != null ? r.finalType() : r.proposedType()) == t)
                    .count());
        }
        DashboardSummary summary = new DashboardSummary(rows.size(),
                count(rows, ParticipationState.ACTIVE), count(rows, ParticipationState.PAUSED),
                count(rows, ParticipationState.NOT_STARTED),
                Math.round(rows.stream().mapToInt(AttendeeRowDto::progressPct).average().orElse(0) * 10) / 10.0,
                log.stream().filter(e -> e.getResult() == LogResult.FLAGGED).count(),
                average(log, EntryType.PAUSE_CHECKED), average(log, EntryType.RESUME), byType);
        return new DashboardDto(event.eventName(), summary, rows);
    }

    static Long average(List<PauseActivityEntry> log, EntryType type) {
        OptionalDouble avg = log.stream().filter(e -> e.getEntryType() == type && e.getResult() == LogResult.ACCEPTED
                && e.getActionDurationMs() != null).mapToLong(PauseActivityEntry::getActionDurationMs).average();
        return avg.isPresent() ? Math.round(avg.getAsDouble()) : null;
    }

    private static int count(List<AttendeeRowDto> rows, ParticipationState s) {
        return (int) rows.stream().filter(r -> r.status() == s).count();
    }
}
