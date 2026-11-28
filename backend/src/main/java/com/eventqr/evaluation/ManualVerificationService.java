package com.eventqr.evaluation;

import com.eventqr.certificate.CertificateType;
import com.eventqr.core.common.ApiException;
import com.eventqr.integration.CurrentUser;
import com.eventqr.integration.EventAccessChecker;
import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class ManualVerificationService {
    record ManualRequest(Integer manualProgressPct, CertificateType expectedCertificateType) {
    }

    private final EvaluationSampleRepository samples;
    private final ManualVerificationRepository manuals;
    private final EventAccessChecker access;
    private final Clock clock;

    ManualVerificationService(EvaluationSampleRepository samples, ManualVerificationRepository manuals,
                              EventAccessChecker access, Clock clock) {
        this.samples = samples;
        this.manuals = manuals;
        this.access = access;
        this.clock = clock;
    }

    @Transactional
    SampleDrawingService.ManualDto save(Long eventId, Long sampleId, ManualRequest req, CurrentUser user) {
        access.requireOrganizer(user.userId(), eventId);
        EvaluationSample sample = samples.findById(sampleId).filter(s -> s.getEventId().equals(eventId))
                .orElseThrow(() -> ApiException.notFound("SAMPLE_NOT_FOUND", "This sampled attendee does not exist.",
                        "Refresh the sample."));
        if (req.manualProgressPct() == null || req.manualProgressPct() < 0 || req.manualProgressPct() > 100) {
            throw ApiException.invalidField("manualProgressPct", "Enter a progress from 0 to 100%.");
        }
        if (req.expectedCertificateType() == null) {
            throw ApiException.invalidField("expectedCertificateType", "Choose the expected certificate type.");
        }
        ManualVerification m = manuals.findBySampleId(sample.getSampleId())
                .orElseGet(() -> new ManualVerification(sample.getSampleId()));
        m.enter(req.manualProgressPct(), req.expectedCertificateType(), user.userId(), clock.instant());
        manuals.save(m);
        return new SampleDrawingService.ManualDto(m.getManualProgressPct(), m.getExpectedCertificateType());
    }
}
