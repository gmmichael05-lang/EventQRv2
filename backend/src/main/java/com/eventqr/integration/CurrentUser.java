package com.eventqr.integration;

import com.eventqr.core.common.ApiException;

/** The signed-in user, read from the database for this request. */
public record CurrentUser(Long userId, UserRole role, String fullName, String email) {

    public void require(UserRole needed) {
        if (role != needed) {
            throw ApiException.forbidden("ACCESS_DENIED", "Your account cannot do this.",
                    "Sign in with an account that has access.");
        }
    }
}
