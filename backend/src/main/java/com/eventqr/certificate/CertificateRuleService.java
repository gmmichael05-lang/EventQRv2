package com.eventqr.certificate;

import com.eventqr.core.common.ApiException;
import com.eventqr.integration.CurrentUser;
import com.eventqr.integration.EventAccessChecker;
import com.eventqr.integration.EventInfo;
import com.eventqr.milestone.Milestone;
import com.eventqr.milestone.MilestoneRepository;
import com.eventqr.milestone.MilestoneSettingsService;
import com.eventqr.certificate.ThresholdValidator.MinScore;
import java.time.Clock;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** UC-M07 rules. */
@Service
class CertificateRuleService {
    record GradedMilestoneDto(Long milestoneId, String name, Integer maxScore, Integer minScorePct) {
    }

    record CertificateRuleDto(Integer participationThresholdPct, boolean excellenceRequiresCompletion,
                              List<GradedMilestoneDto> gradedMilestones, boolean editable) {
    }

    record CertificateRuleRequest(Integer participationThresholdPct, Boolean excellenceRequiresCompletion,
                                  List<MinScore> minScores) {
    }

    private final CertificateRuleRepository rules;
    private final MilestoneRepository milestones;
    private final MilestoneSettingsService settings;
    private final ThresholdValidator validator;
    private final EventAccessChecker access;
    private final Clock clock;

    CertificateRuleService(CertificateRuleRepository rules, MilestoneRepository milestones,
                           MilestoneSettingsService settings, ThresholdValidator validator, EventAccessChecker access,
                           Clock clock) {
        this.rules = rules;
        this.milestones = milestones;
        this.settings = settings;
        this.validator = validator;
        this.access = access;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    CertificateRuleDto get(Long eventId, CurrentUser user) {
        EventInfo event = access.requireOrganizer(user.userId(), eventId);
        settings.requireEnabled(eventId);
        return dto(eventId, event);
    }

    @Transactional
    CertificateRuleDto save(Long eventId, CertificateRuleRequest req, CurrentUser user) {
        EventInfo event = access.requireOrganizer(user.userId(), eventId);
        settings.requireEnabled(eventId);
        if (event.hasStarted(clock.instant())) {
            throw ApiException.conflict("EVENT_STARTED", "The event has started, so the certificate rules are fixed.",
                    "Set the rules before an event starts.");
        }
        List<Milestone> graded = graded(eventId);
        List<MinScore> minScores = req.minScores() == null ? List.of() : req.minScores();
        validator.validate(req.participationThresholdPct(), minScores, graded);
        CertificateRule rule = rules.findByEventId(eventId).orElseGet(() -> new CertificateRule(eventId));
        rule.update(req.participationThresholdPct(), req.excellenceRequiresCompletion() == null
                || req.excellenceRequiresCompletion(), user.userId(), clock.instant());
        rules.save(rule);
        for (MinScore s : minScores) {
            graded.stream().filter(m -> m.getMilestoneId().equals(s.milestoneId())).findFirst()
                    .ifPresent(m -> m.excellenceMinScorePct(s.minScorePct()));
        }
        return dto(eventId, event);
    }

    CertificateRule ruleOf(Long eventId) {
        return rules.findByEventId(eventId).orElseGet(() -> new CertificateRule(eventId));
    }

    private CertificateRuleDto dto(Long eventId, EventInfo event) {
        CertificateRule rule = ruleOf(eventId);
        return new CertificateRuleDto(rule.getParticipationThresholdPct(), rule.isExcellenceRequiresCompletion(),
                graded(eventId).stream().map(m -> new GradedMilestoneDto(m.getMilestoneId(), m.getName(), m.getMaxScore(),
                        m.getExcellenceMinScorePct())).toList(), !event.hasStarted(clock.instant()));
    }

    private List<Milestone> graded(Long eventId) {
        return milestones.findByEventIdOrderByDisplayOrderAscMilestoneIdAsc(eventId).stream().filter(Milestone::isGraded)
                .toList();
    }
}
