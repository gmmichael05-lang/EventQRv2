package com.eventqr.pause;

import com.eventqr.core.common.ApiException;
import com.eventqr.integration.CurrentUser;
import com.eventqr.integration.EventAccessChecker;
import com.eventqr.integration.EventReader;
import com.eventqr.milestone.MarshalPermissionChecker;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** UC-M10 step 1: stored only as a hash; the old code stops at once (NFR-SEC-M03). */
@Service
class SecretCodeService {
    record SecretCodeStatusDto(boolean codeSet, Instant lastChangedAt, String code) {
    }

    /** The code is returned once, so the organizer can tell the marshals. */
    record SetCodeResponse(String code, Instant changedAt) {
    }

    private final EventSecretCodeRepository codes;
    private final CodeHasher hasher;
    private final CodeGenerator generator;
    private final EventAccessChecker access;
    private final MarshalPermissionChecker marshals;
    private final EventReader events;
    private final PauseActivityLogger log;
    private final Clock clock;

    SecretCodeService(EventSecretCodeRepository codes, CodeHasher hasher, CodeGenerator generator,
                      EventAccessChecker access, MarshalPermissionChecker marshals, EventReader events,
                      PauseActivityLogger log, Clock clock) {
        this.codes = codes;
        this.hasher = hasher;
        this.generator = generator;
        this.access = access;
        this.marshals = marshals;
        this.events = events;
        this.log = log;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    SecretCodeStatusDto status(Long eventId, CurrentUser user) {
        access.requireOrganizer(user.userId(), eventId);
        return statusOf(eventId);
    }

    /** The organizer and the event's marshals can read the code back, so a forgotten code never blocks them. */
    @Transactional(readOnly = true)
    SecretCodeStatusDto current(Long eventId, CurrentUser user) {
        boolean organizer = events.require(eventId).organizerId().equals(user.userId());
        if (!organizer && !marshals.isMarshal(user.userId(), eventId)) {
            throw ApiException.forbidden("ACCESS_DENIED", "Only the organizer or a marshal of this event can see the code.",
                    "Ask the event's organizer.");
        }
        return statusOf(eventId);
    }

    private SecretCodeStatusDto statusOf(Long eventId) {
        return codes.findActive(eventId).map(c -> new SecretCodeStatusDto(true, c.getSetAt(), c.getCodePlain()))
                .orElse(new SecretCodeStatusDto(false, null, null));
    }

    @Transactional
    SetCodeResponse setCode(Long eventId, String code, String confirm, CurrentUser user) {
        access.requireOrganizer(user.userId(), eventId);
        if (code == null || !code.matches("[A-Za-z0-9]{6,12}")) {
            throw ApiException.invalidField("code", "Use 6 to 12 letters or digits.");
        }
        if (!code.equals(confirm)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "The two entries do not match.",
                    "Type the same code twice.", Map.of("confirm", "The two entries do not match."));
        }
        return save(eventId, code, user);
    }

    @Transactional
    SetCodeResponse generate(Long eventId, CurrentUser user) {
        access.requireOrganizer(user.userId(), eventId);
        return save(eventId, generator.generate(6), user);
    }

    private SetCodeResponse save(Long eventId, String code, CurrentUser user) {
        Instant now = clock.instant();
        codes.findActive(eventId).ifPresent(old -> {
            if (hasher.matches(code, old.getCodeHash())) {
                throw ApiException.conflict("SAME_CODE", "This is already the event code.", "Enter a different code.");
            }
            old.deactivate(now);
            codes.saveAndFlush(old);
        });
        codes.save(new EventSecretCode(eventId, hasher.hash(code), code, user.userId(), now));
        log.log(eventId, null, null, null, user.userId(), EntryType.CODE_CHANGED, LogResult.ACCEPTED, null, null);
        return new SetCodeResponse(code, now);
    }
}
