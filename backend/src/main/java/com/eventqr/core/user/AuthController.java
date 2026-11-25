package com.eventqr.core.user;

import com.eventqr.core.user.UserDtos.LoginRequest;
import com.eventqr.core.user.UserDtos.RegisterRequest;
import com.eventqr.core.user.UserDtos.SessionDto;
import com.eventqr.core.user.UserDtos.UserDto;
import com.eventqr.integration.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class AuthController {
    private final AuthService auth;

    AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    SessionDto register(@Valid @RequestBody RegisterRequest req) {
        return auth.register(req);
    }

    @PostMapping("/auth/login")
    SessionDto login(@Valid @RequestBody LoginRequest req) {
        return auth.login(req);
    }

    @GetMapping("/me")
    UserDto me(@AuthenticationPrincipal CurrentUser user) {
        return UserDto.of(user);
    }
}
