package com.eventqr.evaluation;

import com.eventqr.core.common.ApiException;
import com.eventqr.integration.CurrentUser;
import com.eventqr.integration.EventAccessChecker;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** UC-M12 baseline. */
@Service
class BaselineService {
    record BaselineRequest(String verificationMethod, String certificateBasis, Integer timeSpentMin, String notes) {
    }

    record BaselineDto(String verificationMethod, String certificateBasis, Integer timeSpentMin, String notes,
                       Instant recordedAt) {
    }

    private final BaselineRecordRepository baselines;
    private final EventAccessChecker access;
    private final Clock clock;

    BaselineService(BaselineRecordRepository baselines, EventAccessChecker access, Clock clock) {
        this.baselines = baselines;
        this.access = access;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    BaselineDto get(Long eventId, CurrentUser user) {
        access.requireOrganizer(user.userId(), eventId);
        return find(eventId);
    }

    BaselineDto find(Long eventId) {
        return baselines.findByEventId(eventId).map(b -> new BaselineDto(b.getVerificationMethod(), b.getCertificateBasis(),
                b.getTimeSpentMin(), b.getNotes(), b.getRecordedAt())).orElse(null);
    }

    @Transactional
    BaselineDto save(Long eventId, BaselineRequest req, CurrentUser user) {
        access.requireOrganizer(user.userId(), eventId);
        Map<String, String> errors = new LinkedHashMap<>();
        if (blank(req.verificationMethod()) || req.verificationMethod().length() > 300) {
            errors.put("verificationMethod", "Describe how attendance and participation are verified now.");
        }
        if (blank(req.certificateBasis()) || req.certificateBasis().length() > 300) {
            errors.put("certificateBasis", "Describe how certificates are decided now.");
        }
        if (req.timeSpentMin() == null || req.timeSpentMin() < 0 || req.timeSpentMin() > 100_000) {
            errors.put("timeSpentMin", "Enter the minutes spent, 0 or more.");
        }
        if (!errors.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", errors.values().iterator().next(),
                    "Fill in the required fields.", errors);
        }
        BaselineRecord record = baselines.findByEventId(eventId).orElseGet(() -> new BaselineRecord(eventId));
        record.record(req.verificationMethod().strip(), req.certificateBasis().strip(), req.timeSpentMin(),
                blank(req.notes()) ? null : req.notes().strip(), user.userId(), clock.instant());
        baselines.save(record);
        return find(eventId);
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }
}
