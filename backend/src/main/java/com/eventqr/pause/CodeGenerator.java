package com.eventqr.pause;

import java.security.SecureRandom;
import org.springframework.stereotype.Component;

/** Random codes without 0/O or 1/I, easy to read aloud. */
@Component
class CodeGenerator {
    private static final String LETTERS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private final SecureRandom random = new SecureRandom();

    String generate(int length) {
        StringBuilder code = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            code.append(LETTERS.charAt(random.nextInt(LETTERS.length())));
        }
        return code.toString();
    }
}
