package com.travelplanner.auth.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record LoginRequest(@NotBlank @Size(max = 120) String login,
                           @NotNull @Size(min = 1, max = 1024) String password) {
}
