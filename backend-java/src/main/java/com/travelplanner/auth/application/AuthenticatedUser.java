package com.travelplanner.auth.application;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

public record AuthenticatedUser(UUID id, String login, boolean admin, Instant updatedAt) implements Serializable {
}
