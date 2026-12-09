package com.travelplanner.auth.api;

import com.travelplanner.auth.domain.UserAccount;

import java.time.Instant;
import java.util.UUID;

public record UserResponse(UUID id, String login, boolean admin, Instant createdAt, Instant updatedAt) {

    static UserResponse from(UserAccount account) {
        return new UserResponse(account.id(), account.login(), account.admin(),
                account.createdAt(), account.updatedAt());
    }
}
