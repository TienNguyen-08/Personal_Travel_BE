package com.travelplanner.auth.domain;

import java.time.Instant;
import java.util.UUID;

public record UserAccount(UUID id, String login, String passwordHash, boolean admin,
                          Instant createdAt, Instant updatedAt) {
}
