package com.travelplanner.auth.api;

import jakarta.validation.constraints.NotBlank;

public record CreateUserRequest(@NotBlank String login, @NotBlank String password) {
}
