package com.eventqr.pause;

import com.eventqr.core.common.ApiException;
import com.eventqr.integration.CurrentUser;
import com.eventqr.integration.EventInfo;
import com.eventqr.integration.EventReader;
import com.eventqr.integration.ExistingQrVerificationService;
import com.eventqr.integration.RegistrationInfo;
import com.eventqr.milestone.MarshalAssignment;
import com.eventqr.milestone.MarshalAssignmentRepository;
import com.eventqr.milestone.MarshalPermissionChecker;
import com.eventqr.milestone.MilestoneSettingsService;
import com.eventqr.participation.ParticipationActivationService;
import com.eventqr.participation.ParticipationState;
import com.eventqr.participation.ParticipationStatus;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** UC-M09 (marshal side) and UC-M10. Every refusal is logged and kept although the request fails. */
@Service
class MarshalModeService {
    record PauseInfo(Long pauseId, Instant pausedAt, String checkStatus, Instant checkedAt) {
    }

    record AttendeePauseStatusDto(Long registrationId, String attendeeName, String eventName, ParticipationState status,
                                  int progressPct, PauseInfo pause) {
    }

    record PauseCheckDto(Long pauseId, Instant checkedAt) {
    }

    record ResumeResultDto(ParticipationState status, long pausedDurationSec) {
    }

    record RecentActionDto(String attendeeName, EntryType entryType, LogResult result, Instant createdAt) {
    }

    private final MarshalPermissionChecker permission;
    private final ExistingQrVerificationService qrCodes;
    private final EventReader events;
    private final MilestoneSettingsService settings;
    private final ParticipationActivationService participation;
    private final PauseRecordRepository pauses;
    private final MarshalAssignmentRepository marshals;
    private final SecretCodeVerifier codes;
    private final WrongCodeLimiter limiter;
    private final PauseActivityLogger log;
    private final PauseActivityLogRepository logs;
    private final com.eventqr.integration.RegistrationReader registrations;

    MarshalModeService(MarshalPermissionChecker permission, ExistingQrVerificationService qrCodes, EventReader events,
                       MilestoneSettingsService settings, ParticipationActivationService participation,
                       PauseRecordRepository pauses, MarshalAssignmentRepository marshals, SecretCodeVerifier codes,
                       WrongCodeLimiter limiter, PauseActivityLogger log, PauseActivityLogRepository logs,
                       com.eventqr.integration.RegistrationReader registrations) {
        this.permission = permission;
        this.qrCodes = qrCodes;
        this.events = events;
        this.settings = settings;
        this.participation = participation;
        this.pauses = pauses;
        this.marshals = marshals;
        this.codes = codes;
        this.limiter = limiter;
        this.log = log;
        this.logs = logs;
        this.registrations = registrations;
    }

    @Transactional(noRollbackFor = ApiException.class)
    AttendeePauseStatusDto lookup(Long eventId, String qrValue, CurrentUser user) {
        Scan s = scan(eventId, qrValue, user);
        PauseInfo info = pauses.findOpen(s.attendee().registrationId())
                .map(p -> new PauseInfo(p.getPauseId(), p.getPausedAt(), p.getCheckStatus(), p.getCheckedAt())).orElse(null);
        return new AttendeePauseStatusDto(s.attendee().registrationId(), s.attendee().attendeeName(), s.event().eventName(),
                s.status().getStatus(), info == null ? s.status().getProgressPct() : pauses.findOpen(
                s.attendee().registrationId()).get().getProgressAtPause(), info);
    }

    @Transactional(noRollbackFor = ApiException.class)
    PauseCheckDto checkPause(Long eventId, String qrValue, Long durationMs, CurrentUser user) {
        Scan s = scan(eventId, qrValue, user);
        PauseRecord open = pauses.findOpen(s.attendee().registrationId()).orElseThrow(MarshalModeService::notPaused);
        if ("CHECKED".equals(open.getCheckStatus())) {
            throw ApiException.conflict("ALREADY_CHECKED", "This pause was already checked.", "Let the attendee leave.");
        }
        Instant now = limiter.now();
        open.check(user.userId(), now);
        log.log(eventId, s.attendee().registrationId(), open.getPauseId(), user.userId(), user.userId(),
                EntryType.PAUSE_CHECKED, LogResult.ACCEPTED, clampDuration(durationMs), null);
        return new PauseCheckDto(open.getPauseId(), now);
    }

    @Transactional(noRollbackFor = ApiException.class)
    ResumeResultDto resume(Long eventId, String qrValue, String code, Long durationMs, CurrentUser user) {
        Scan s = scan(eventId, qrValue, user);
        Long registrationId = s.attendee().registrationId();
        if (s.event().hasEnded(limiter.now())) {
            throw ApiException.conflict("EVENT_ENDED", "The event has ended.", "Progress stays as it was at the pause.");
        }
        if (s.status().getStatus() != ParticipationState.PAUSED) {
            log.log(eventId, registrationId, null, user.userId(), user.userId(), EntryType.UNAUTHORIZED_RESUME,
                    LogResult.REJECTED, null, "Attendee is not paused");
            throw notPaused();
        }
        PauseRecord open = pauses.findOpen(registrationId).orElseThrow();
        marshals.lock(s.marshal().getMarshalAssignmentId());
        Optional<Duration> blocked = limiter.isBlocked(user.userId(), eventId);
        if (blocked.isPresent()) {
            log.log(eventId, registrationId, open.getPauseId(), user.userId(), user.userId(), EntryType.WRONG_CODE,
                    LogResult.REJECTED, null, WrongCodeLimiter.BLOCKED);
            long minutes = Math.max(1, (blocked.get().getSeconds() + 59) / 60);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "RESUME_BLOCKED",
                    "Resume is blocked for " + minutes + " more minute" + (minutes == 1 ? "" : "s") + " after five wrong codes.",
                    "Wait, then try again with the event code from the organizer.");
        }
        Optional<Boolean> correct = codes.verify(eventId, code);
        if (correct.isEmpty()) {
            throw ApiException.conflict("NO_SECRET_CODE", "The organizer has not set an event code yet.",
                    "Ask the organizer to set the event code.");
        }
        if (!correct.get()) {
            int attempt = limiter.recordFailure(user.userId(), eventId);
            boolean last = attempt >= WrongCodeLimiter.LIMIT;
            log.log(eventId, registrationId, open.getPauseId(), user.userId(), user.userId(), EntryType.WRONG_CODE,
                    last ? LogResult.FLAGGED : LogResult.REJECTED, null, "Attempt " + attempt + " of 5");
            throw new ApiException(HttpStatus.UNAUTHORIZED, "WRONG_CODE",
                    "Wrong code (" + attempt + " of 5)." + (last ? " Resume is blocked for 5 minutes." : ""),
                    last ? "Wait 5 minutes and check the code with the organizer." : "Check the event code and try again.");
        }
        Instant now = limiter.now();
        s.status().resume(now);
        open.resume(user.userId(), now);
        log.log(eventId, registrationId, open.getPauseId(), user.userId(), user.userId(), EntryType.RESUME,
                LogResult.ACCEPTED, clampDuration(durationMs), "Paused " + open.getPausedDurationSec() + " s");
        return new ResumeResultDto(ParticipationState.ACTIVE, open.getPausedDurationSec());
    }

    @Transactional(noRollbackFor = ApiException.class)
    void exitWithoutPause(Long eventId, String qrValue, Long durationMs, CurrentUser user) {
        Scan s = scan(eventId, qrValue, user);
        if (s.status().getStatus() == ParticipationState.PAUSED) {
            throw ApiException.conflict("ALREADY_PAUSED", "This attendee is paused.", "Confirm the pause instead.");
        }
        log.log(eventId, s.attendee().registrationId(), null, user.userId(), user.userId(), EntryType.EXIT_WITHOUT_PAUSE,
                LogResult.ACCEPTED, clampDuration(durationMs), "Left without pausing");
    }

    @Transactional(readOnly = true)
    List<RecentActionDto> recent(Long eventId, CurrentUser user) {
        if (!permission.isMarshal(user.userId(), eventId)) {
            throw ApiException.forbidden("NOT_MARSHAL", "Only marshals of this event can see this.",
                    "Ask the organizer to assign you as a marshal.");
        }
        return logs.findByActorUserIdAndEventIdAndMarshalUserIdNotNullOrderByLogIdDesc(user.userId(), eventId,
                        PageRequest.of(0, 20)).stream()
                .filter(e -> e.getEntryType() != EntryType.WRONG_CODE)
                .map(e -> new RecentActionDto(e.getRegistrationId() == null ? null
                        : registrations.require(e.getRegistrationId()).attendeeName(), e.getEntryType(), e.getResult(),
                        e.getCreatedAt()))
                .toList();
    }

    /** Marshal check, then the existing QR verification; both refusals are logged (activity diagram 4.1). */
    private Scan scan(Long eventId, String qrValue, CurrentUser user) {
        EventInfo event = events.require(eventId);
        MarshalAssignment marshal = permission.requireMarshal(user, eventId);
        settings.requireEnabled(eventId);
        RegistrationInfo attendee;
        try {
            attendee = qrCodes.verify(qrValue, eventId);
        } catch (ApiException e) {
            log.log(eventId, null, null, user.userId(), user.userId(), EntryType.UNAUTHORIZED_RESUME, LogResult.REJECTED,
                    null, "Invalid QR code");
            throw e;
        }
        ParticipationStatus status = participation.lockAndActivate(attendee.registrationId());
        return new Scan(event, marshal, attendee, status);
    }

    private record Scan(EventInfo event, MarshalAssignment marshal, RegistrationInfo attendee, ParticipationStatus status) {
    }

    private static ApiException notPaused() {
        return ApiException.conflict("NOT_PAUSED", "Attendee is not paused. Ask the attendee to request a pause.",
                "If they are leaving anyway, log Exit Without Pause.");
    }

    private static Long clampDuration(Long ms) {
        return ms == null ? null : Math.max(0, Math.min(ms, 600_000));
    }
}
