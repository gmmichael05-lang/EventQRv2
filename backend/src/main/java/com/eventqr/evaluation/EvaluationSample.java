package com.eventqr.evaluation;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "evaluation_sample")
class EvaluationSample {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long sampleId;
    private Long eventId;
    private Long registrationId;
    private Long drawnBy;
    private Instant drawnAt;

    protected EvaluationSample() {
    }

    EvaluationSample(Long eventId, Long registrationId, Long drawnBy, Instant drawnAt) {
        this.eventId = eventId;
        this.registrationId = registrationId;
        this.drawnBy = drawnBy;
        this.drawnAt = drawnAt;
    }

    Long getSampleId() {
        return sampleId;
    }

    Long getEventId() {
        return eventId;
    }

    Long getRegistrationId() {
        return registrationId;
    }
}
