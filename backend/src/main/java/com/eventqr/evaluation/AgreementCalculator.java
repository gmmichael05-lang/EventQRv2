package com.eventqr.evaluation;

import com.eventqr.certificate.CertificateDecisionRepository;
import com.eventqr.certificate.CertificateDecisionService;
import com.eventqr.certificate.CertificateType;
import com.eventqr.participation.ParticipationActivationService;
import com.eventqr.participation.ParticipationActivationService.Effective;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Compares the system's progress and certificate type with the organizer's manual check, for sampled attendees. */
@Component
class AgreementCalculator {
    private final EvaluationSampleRepository samples;
    private final ManualVerificationRepository manuals;
    private final ParticipationActivationService participation;
    private final CertificateDecisionService certificates;
    private final CertificateDecisionRepository decisions;

    AgreementCalculator(EvaluationSampleRepository samples, ManualVerificationRepository manuals,
                        ParticipationActivationService participation, CertificateDecisionService certificates,
                        CertificateDecisionRepository decisions) {
        this.samples = samples;
        this.manuals = manuals;
        this.participation = participation;
        this.certificates = certificates;
        this.decisions = decisions;
    }

    record Agreement(Ratio progressAccuracy, Ratio certificateAgreement, int sampled, int entered) {
    }

    Agreement compute(Long eventId) {
        List<EvaluationSample> drawn = samples.findByEventIdOrderBySampleId(eventId);
        Map<Long, ManualVerification> entered = manuals.findBySampleIdIn(drawn.stream().map(EvaluationSample::getSampleId)
                .toList()).stream().collect(Collectors.toMap(ManualVerification::getSampleId, Function.identity()));
        Map<Long, Effective> progress = participation.effectiveForEvent(eventId);
        Map<Long, CertificateType> system = new HashMap<>();
        certificates.proposals(eventId).forEach(p -> system.put(p.registrationId(), p.certificateType()));
        decisions.ofEvent(eventId).forEach(d -> system.put(d.getRegistrationId(), d.getCertificateType()));
        int progressMatch = 0;
        int typeMatch = 0;
        for (EvaluationSample s : drawn) {
            ManualVerification m = entered.get(s.getSampleId());
            if (m == null) {
                continue;
            }
            if (progress.get(s.getRegistrationId()).progressPct() == m.getManualProgressPct()) {
                progressMatch++;
            }
            if (system.get(s.getRegistrationId()) == m.getExpectedCertificateType()) {
                typeMatch++;
            }
        }
        return new Agreement(Ratio.of(progressMatch, entered.size(), 90), Ratio.of(typeMatch, entered.size(), 95),
                drawn.size(), entered.size());
    }
}
