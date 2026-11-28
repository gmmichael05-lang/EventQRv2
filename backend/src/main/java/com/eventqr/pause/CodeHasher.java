package com.eventqr.pause;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Salted one-way hash, the same BCrypt the accounts use. */
@Component
class CodeHasher {
    private final PasswordEncoder encoder;

    CodeHasher(PasswordEncoder encoder) {
        this.encoder = encoder;
    }

    String hash(String raw) {
        return encoder.encode(raw);
    }

    boolean matches(String raw, String hash) {
        return raw != null && raw.length() <= 72 && encoder.matches(raw, hash);
    }
}
