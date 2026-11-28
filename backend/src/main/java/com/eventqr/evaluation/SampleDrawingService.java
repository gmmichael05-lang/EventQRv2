package com.eventqr.evaluation;

import com.eventqr.certificate.CertificateType;
import com.eventqr.core.common.ApiException;
import com.eventqr.integration.AttendanceRecordReader;
import com.eventqr.integration.CurrentUser;
import com.eventqr.integration.EventAccessChecker;
import com.eventqr.integration.EventInfo;
import com.eventqr.integration.RegistrationReader;
import com.eventqr.milestone.MilestoneRepository;
import com.eventqr.milestone.MilestoneSettingsService;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** UC-M12 sample: a uniform random sample of attended attendees, drawn once per event. */
@Service
class SampleDrawingService {
    record MilestoneLine(String name, int weightPct) {
    }

    record ManualDto(int manualProgressPct, CertificateType expectedCertificateType) {
    }

    /** No system values, so the organizer verifies from their own records. */
    record SampleDto(Long sampleId, Long registrationId, String attendeeName, ManualDto manual) {
    }

    record SamplesDto(boolean eventEnded, int attendedCount, List<MilestoneLine> milestones, int entered,
                      List<SampleDto> samples) {
    }

    private final EvaluationSampleRepository samples;
    private final ManualVerificationRepository manuals;
    private final AttendanceRecordReader attendance;
    private final RegistrationReader registrations;
    private final MilestoneRepository milestones;
    private final MilestoneSettingsService settings;
    private final EventAccessChecker access;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    SampleDrawingService(EvaluationSampleRepository samples, ManualVerificationRepository manuals,
                         AttendanceRecordReader attendance, RegistrationReader registrations,
                         MilestoneRepository milestones, MilestoneSettingsService settings, EventAccessChecker access,
                         Clock clock) {
        this.samples = samples;
        this.manuals = manuals;
        this.attendance = attendance;
        this.registrations = registrations;
        this.milestones = milestones;
        this.settings = settings;
        this.access = access;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    SamplesDto get(Long eventId, CurrentUser user) {
        EventInfo event = access.requireOrganizer(user.userId(), eventId);
        return dto(event);
    }

    @Transactional
    SamplesDto draw(Long eventId, Integer size, CurrentUser user) {
        EventInfo event = access.requireOrganizer(user.userId(), eventId);
        settings.requireEnabled(eventId);
        if (!event.hasEnded(clock.instant())) {
            throw ApiException.conflict("EVENT_NOT_ENDED", "Available after the event.", "Draw the sample after the event ends.");
        }
        if (size == null || size < 1) {
            throw ApiException.invalidField("size", "Enter a sample size of at least 1.");
        }
        if (samples.existsByEventId(eventId)) {
            throw ApiException.conflict("ALREADY_DRAWN", "The sample for this event was already drawn.",
                    "Enter the manual verification for the drawn attendees.");
        }
        List<Long> attended = new ArrayList<>(attendance.attendedRegistrations(eventId));
        Collections.shuffle(attended, random);
        for (Long id : attended.subList(0, Math.min(size, attended.size()))) {
            samples.save(new EvaluationSample(eventId, id, user.userId(), clock.instant()));
        }
        return dto(event);
    }

    private SamplesDto dto(EventInfo event) {
        Long eventId = event.eventId();
        List<EvaluationSample> drawn = samples.findByEventIdOrderBySampleId(eventId);
        Map<Long, ManualVerification> entered = manuals.findBySampleIdIn(drawn.stream().map(EvaluationSample::getSampleId).toList())
                .stream().collect(Collectors.toMap(ManualVerification::getSampleId, Function.identity()));
        List<SampleDto> list = drawn.stream().map(s -> {
            ManualVerification m = entered.get(s.getSampleId());
            return new SampleDto(s.getSampleId(), s.getRegistrationId(), registrations.require(s.getRegistrationId()).attendeeName(),
                    m == null ? null : new ManualDto(m.getManualProgressPct(), m.getExpectedCertificateType()));
        }).toList();
        return new SamplesDto(event.hasEnded(clock.instant()), attendance.attendedRegistrations(eventId).size(),
                milestones.findByEventIdOrderByDisplayOrderAscMilestoneIdAsc(eventId).stream()
                        .map(m -> new MilestoneLine(m.getName(), m.getWeightPct())).toList(),
                entered.size(), list);
    }
}
