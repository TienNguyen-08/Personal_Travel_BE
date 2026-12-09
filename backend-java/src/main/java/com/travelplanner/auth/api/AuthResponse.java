package com.travelplanner.auth.api;

import com.travelplanner.auth.application.AuthenticatedUser;

import java.util.UUID;

public record AuthResponse(UUID id, String login, boolean admin) {

    static AuthResponse from(AuthenticatedUser user) {
        return new AuthResponse(user.id(), user.login(), user.admin());
    }
}
