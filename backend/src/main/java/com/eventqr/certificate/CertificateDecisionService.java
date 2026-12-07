package com.eventqr.certificate;

import com.eventqr.certificate.CertificateRuleEngine.CertificateInput;
import com.eventqr.certificate.CertificateRuleEngine.Decision;
import com.eventqr.certificate.CertificateRuleEngine.GradedResult;
import com.eventqr.core.common.ApiException;
import com.eventqr.integration.AttendanceRecordReader;
import com.eventqr.integration.CurrentUser;
import com.eventqr.integration.EventAccessChecker;
import com.eventqr.integration.EventInfo;
import com.eventqr.integration.RegistrationInfo;
import com.eventqr.integration.RegistrationReader;
import com.eventqr.milestone.Milestone;
import com.eventqr.milestone.MilestoneRepository;
import com.eventqr.milestone.MilestoneSettingsService;
import com.eventqr.participation.MilestoneCompletion;
import com.eventqr.participation.MilestoneCompletionRepository;
import com.eventqr.participation.ParticipationActivationService;
import com.eventqr.participation.ParticipationActivationService.Effective;
import com.eventqr.pause.PauseRecord;
import com.eventqr.pause.PauseRecordRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/** UC-M07 assignment and UC-M08 finalize. */
@Service
public class CertificateDecisionService {
    public record ProposalDto(Long registrationId, Long attendeeId, String attendeeName, CertificateType certificateType,
                              int progressPct, Integer gradedScorePct, String ruleApplied, boolean pausedNotResumed,
                              String sendStatus) {
    }

    public record PreviewDto(boolean milestonesEnabled, boolean eventEnded, Instant eventEndsAt, boolean finalized,
                             Map<CertificateType, Long> counts, List<ProposalDto> attendees) {
    }

    public record FinalizeResultDto(Map<CertificateType, Long> counts, int sent, int failed) {
    }

    private final AttendanceRecordReader attendance;
    private final RegistrationReader registrations;
    private final ParticipationActivationService participation;
    private final MilestoneRepository milestones;
    private final MilestoneCompletionRepository completions;
    private final PauseRecordRepository pauses;
    private final CertificateRuleService rules;
    private final CertificateRuleEngine engine;
    private final CertificateDecisionRepository decisions;
    private final CertificateGenerationAdapter adapter;
    private final MilestoneSettingsService settings;
    private final EventAccessChecker access;
    private final TransactionTemplate tx;
    private final TransactionTemplate newTx;
    private final Clock clock;

    CertificateDecisionService(AttendanceRecordReader attendance, RegistrationReader registrations,
                               ParticipationActivationService participation, MilestoneRepository milestones,
                               MilestoneCompletionRepository completions, PauseRecordRepository pauses,
                               CertificateRuleService rules, CertificateRuleEngine engine,
                               CertificateDecisionRepository decisions, CertificateGenerationAdapter adapter,
                               MilestoneSettingsService settings, EventAccessChecker access,
                               PlatformTransactionManager transactions, Clock clock) {
        this.attendance = attendance;
        this.registrations = registrations;
        this.participation = participation;
        this.milestones = milestones;
        this.completions = completions;
        this.pauses = pauses;
        this.rules = rules;
        this.engine = engine;
        this.decisions = decisions;
        this.adapter = adapter;
        this.settings = settings;
        this.access = access;
        this.tx = new TransactionTemplate(transactions);
        this.newTx = new TransactionTemplate(transactions);
        this.newTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.clock = clock;
    }

    public PreviewDto preview(Long eventId, CurrentUser user) {
        EventInfo event = access.requireOrganizer(user.userId(), eventId);
        return tx.execute(s -> {
            if (!settings.milestonesEnabled(eventId)) {
                return new PreviewDto(false, event.hasEnded(clock.instant()), event.endsAt(), false, counts(List.of()), List.of());
            }
            Map<Long, CertificateDecision> stored = decisions.ofEvent(eventId).stream()
                    .collect(Collectors.toMap(CertificateDecision::getRegistrationId, d -> d));
            List<ProposalDto> list = proposals(eventId).stream().map(p -> {
                CertificateDecision d = stored.get(p.registrationId());
                return d == null ? p : new ProposalDto(p.registrationId(), p.attendeeId(), p.attendeeName(),
                        d.getCertificateType(), d.getProgressPct(), p.gradedScorePct(), d.getRuleApplied(),
                        p.pausedNotResumed(), d.getSendStatus());
            }).toList();
            return new PreviewDto(true, event.hasEnded(clock.instant()), event.endsAt(), !stored.isEmpty(), counts(list), list);
        });
    }

    /** The type each attended attendee would get now; frozen progress for an open pause. */
    public List<ProposalDto> proposals(Long eventId) {
        CertificateRule rule = rules.ruleOf(eventId);
        List<Milestone> graded = milestones.findByEventIdOrderByDisplayOrderAscMilestoneIdAsc(eventId).stream()
                .filter(Milestone::isGraded).toList();
        Map<Long, Map<Long, MilestoneCompletion>> done = new HashMap<>();
        completions.ofEvent(eventId).forEach(c -> done.computeIfAbsent(c.getRegistrationId(), k -> new HashMap<>())
                .put(c.getMilestoneId(), c));
        Set<Long> attended = attendance.firstAttendedByRegistration(eventId).keySet();
        Set<Long> openPause = pauses.openOfEvent(eventId).stream().map(PauseRecord::getRegistrationId)
                .collect(Collectors.toSet());
        Set<Long> notResumed = pauses.ofEvent(eventId).stream().filter(p -> "NOT_RESUMED".equals(p.getStatus()))
                .map(PauseRecord::getRegistrationId).collect(Collectors.toSet());
        Map<Long, Effective> effective = participation.effectiveForEvent(eventId);
        List<ProposalDto> out = new ArrayList<>();
        for (RegistrationInfo r : registrations.listByEvent(eventId)) {
            if (!attended.contains(r.registrationId())) {
                continue;
            }
            Map<Long, MilestoneCompletion> mine = done.getOrDefault(r.registrationId(), Map.of());
            int progress = effective.get(r.registrationId()).progressPct();
            List<GradedResult> results = graded.stream().map(m -> new GradedResult(m.getExcellenceMinScorePct(),
                    mine.containsKey(m.getMilestoneId()) ? mine.get(m.getMilestoneId()).getScore() : null, m.getMaxScore()))
                    .toList();
            int counted = (int) mine.values().stream().filter(MilestoneCompletion::isCounted).count();
            Decision d = engine.decide(new CertificateInput(progress, counted, results),
                    rule.getParticipationThresholdPct(), rule.isExcellenceRequiresCompletion());
            out.add(new ProposalDto(r.registrationId(), r.attendeeId(), r.attendeeName(), d.type(), progress,
                    gradedScore(results), d.ruleApplied(),
                    openPause.contains(r.registrationId()) || notResumed.contains(r.registrationId()), null));
        }
        out.sort(Comparator.comparing(ProposalDto::attendeeName));
        return out;
    }

    public FinalizeResultDto finalizeAll(Long eventId, CurrentUser user) {
        EventInfo event = access.requireOrganizer(user.userId(), eventId);
        List<CertificateDecision> saved = tx.execute(s -> {
            if (!settings.milestonesEnabled(eventId)) {
                throw ApiException.conflict("MILESTONES_DISABLED", "This event uses attendance only.",
                        "The existing attendance certificate applies; nothing to finalize.");
            }
            if (!event.hasEnded(clock.instant())) {
                throw ApiException.conflict("EVENT_NOT_ENDED", "Finalizing opens after the event ends.",
                        "Come back after the event ends.");
            }
            if (!decisions.ofEvent(eventId).isEmpty()) {
                throw ApiException.conflict("ALREADY_FINALIZED", "Certificates were already finalized for this event.",
                        "Use Retry for any failed sends.");
            }
            pauses.openOfEvent(eventId).forEach(p -> p.markNotResumed(event.endsAt()));
            Instant now = clock.instant();
            return proposals(eventId).stream().map(p -> decisions.save(new CertificateDecision(p.registrationId(),
                    p.certificateType(), p.progressPct(), p.ruleApplied(), user.userId(), now))).toList();
        });
        return send(eventId, saved);
    }

    public FinalizeResultDto retry(Long eventId, CurrentUser user) {
        access.requireOrganizer(user.userId(), eventId);
        List<CertificateDecision> failed = tx.execute(s -> decisions.ofEvent(eventId).stream()
                .filter(d -> !"SENT".equals(d.getSendStatus())).toList());
        return send(eventId, failed);
    }

    /** Each send has its own transaction: one failure keeps every decision (NFR-REL-M08). */
    private FinalizeResultDto send(Long eventId, List<CertificateDecision> list) {
        int sent = 0;
        int failed = 0;
        for (CertificateDecision d : list) {
            Long attendeeId = registrations.require(d.getRegistrationId()).attendeeId();
            boolean ok;
            try {
                ok = true;
                for (CertificateType type : d.getCertificateType().earned(d.getProgressPct())) {
                    boolean one = Boolean.TRUE.equals(newTx.execute(s -> adapter.send(attendeeId, eventId, type).ok()));
                    ok = ok && one;
                }
            } catch (RuntimeException e) {
                // A failure inside the existing generation can mark its transaction for rollback.
                ok = false;
            }
            boolean delivered = ok;
            String error = ok ? null : "Certificate generation failed. Try again.";
            newTx.executeWithoutResult(s -> decisions.findByRegistrationId(d.getRegistrationId()).ifPresent(row -> {
                if (delivered) {
                    row.sent(clock.instant());
                } else {
                    row.failed(error);
                }
            }));
            if (ok) {
                sent++;
            } else {
                failed++;
            }
        }
        List<CertificateDecision> all = tx.execute(s -> decisions.ofEvent(eventId));
        Map<CertificateType, Long> counts = new EnumMap<>(CertificateType.class);
        for (CertificateType t : CertificateType.values()) {
            counts.put(t, all.stream().filter(x -> x.getCertificateType() == t).count());
        }
        return new FinalizeResultDto(counts, sent, failed);
    }

    private static Integer gradedScore(List<GradedResult> results) {
        List<GradedResult> scored = results.stream().filter(g -> g.score() != null && g.maxScore() != null && g.maxScore() > 0)
                .toList();
        if (scored.isEmpty()) {
            return null;
        }
        return (int) Math.round(scored.stream().mapToDouble(g -> g.score() * 100.0 / g.maxScore()).average().orElse(0));
    }

    private static Map<CertificateType, Long> counts(List<ProposalDto> list) {
        Map<CertificateType, Long> counts = new EnumMap<>(CertificateType.class);
        for (CertificateType t : CertificateType.values()) {
            counts.put(t, list.stream().filter(p -> p.certificateType() == t).count());
        }
        return counts;
    }
}
