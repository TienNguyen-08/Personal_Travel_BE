package com.travelplanner.auth.application;

import java.io.Serializable;
import java.util.UUID;

public record AuthenticatedUser(UUID id, String login) implements Serializable {
}
