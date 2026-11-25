package com.eventqr.core.user;

import com.eventqr.core.common.ApiException;
import com.eventqr.core.security.TokenService;
import com.eventqr.core.user.UserDtos.LoginRequest;
import com.eventqr.core.user.UserDtos.RegisterRequest;
import com.eventqr.core.user.UserDtos.SessionDto;
import com.eventqr.core.user.UserDtos.UserDto;
import com.eventqr.integration.UserRole;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
class AuthService {
    /** BCrypt reads at most 72 bytes. */
    private static final int MAX_PASSWORD_BYTES = 72;

    private final UserAccountRepository users;
    private final PasswordEncoder passwords;
    private final TokenService tokens;
    private final Clock clock;
    private final String unknownUserHash;

    AuthService(UserAccountRepository users, PasswordEncoder passwords, TokenService tokens, Clock clock) {
        this.users = users;
        this.passwords = passwords;
        this.tokens = tokens;
        this.clock = clock;
        this.unknownUserHash = passwords.encode("no such user");
    }

    SessionDto register(RegisterRequest req) {
        if (tooLong(req.password())) {
            throw ApiException.invalidField("password", "Use at most 72 characters.");
        }
        if (users.existsByEmail(UserAccount.normalize(req.email()))) {
            throw ApiException.conflict("EMAIL_TAKEN", "This email already has an account.",
                    "Sign in, or use another email.");
        }
        UserAccount user = users.save(new UserAccount(req.email(), passwords.encode(req.password()), req.fullName(),
                UserRole.ATTENDEE, clock.instant()));
        return session(user);
    }

    SessionDto login(LoginRequest req) {
        UserAccount user = users.findByEmail(UserAccount.normalize(req.email())).orElse(null);
        // Always compare, so an unknown email takes as long as a wrong password.
        String hash = user == null ? unknownUserHash : user.getPasswordHash();
        boolean matches = !tooLong(req.password()) && passwords.matches(req.password(), hash);
        if (user == null || !matches) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "BAD_CREDENTIALS",
                    "The email or password is not correct.", "Check both and try again.");
        }
        return session(user);
    }

    private SessionDto session(UserAccount user) {
        return new SessionDto(tokens.issue(user.getUserId()), UserDto.of(user));
    }

    private static boolean tooLong(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES;
    }
}
