package com.eventqr.pause;

import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
class SecretCodeVerifier {
    private final EventSecretCodeRepository codes;
    private final CodeHasher hasher;

    SecretCodeVerifier(EventSecretCodeRepository codes, CodeHasher hasher) {
        this.codes = codes;
        this.hasher = hasher;
    }

    /** Empty when the event has no code yet. */
    Optional<Boolean> verify(Long eventId, String code) {
        return codes.findActive(eventId).map(c -> hasher.matches(code, c.getCodeHash()));
    }
}
