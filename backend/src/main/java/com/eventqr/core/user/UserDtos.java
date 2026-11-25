package com.eventqr.core.user;

import com.eventqr.integration.CurrentUser;
import com.eventqr.integration.UserRole;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.util.StdConverter;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

final class UserDtos {
    private UserDtos() {
    }

    static class Strip extends StdConverter<String, String> {
        @Override
        public String convert(String value) {
            return value == null ? null : value.strip();
        }
    }

    record RegisterRequest(
            @JsonDeserialize(converter = Strip.class)
            @NotBlank(message = "Enter your email address.")
            @Email(message = "Enter a valid email address.")
            @Size(max = 254, message = "Enter a valid email address.") String email,
            @NotNull(message = "Enter a password.")
            @Size(min = 8, message = "Use at least 8 characters.") String password,
            @JsonDeserialize(converter = Strip.class)
            @NotBlank(message = "Enter your full name.")
            @Size(max = 120, message = "Use at most 120 characters.") String fullName) {
    }

    record LoginRequest(
            @NotBlank(message = "Enter your email address.") String email,
            @NotBlank(message = "Enter your password.") String password) {
    }

    record UserDto(Long userId, String email, String fullName, UserRole role) {
        static UserDto of(UserAccount u) {
            return new UserDto(u.getUserId(), u.getEmail(), u.getFullName(), u.getRole());
        }

        static UserDto of(CurrentUser u) {
            return new UserDto(u.userId(), u.email(), u.fullName(), u.role());
        }
    }

    record SessionDto(String token, UserDto user) {
    }
}
