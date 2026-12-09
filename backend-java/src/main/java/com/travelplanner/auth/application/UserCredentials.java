package com.travelplanner.auth.application;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Pattern;

final class UserCredentials {

    private static final Pattern LOGIN = Pattern.compile("[a-z0-9][a-z0-9._@-]{2,119}");

    private UserCredentials() {
    }

    static String normalizeLogin(String suppliedLogin) {
        if (suppliedLogin == null) {
            throw new IllegalArgumentException("Login is required");
        }
        String login = suppliedLogin.trim().toLowerCase(Locale.ROOT);
        if (!LOGIN.matcher(login).matches()) {
            throw new IllegalArgumentException("Login must be 3-120 lowercase ASCII letters, digits or ._@-");
        }
        return login;
    }

    static void validatePassword(String password) {
        if (password == null || password.length() < 12 || password.getBytes(StandardCharsets.UTF_8).length > 72
                || password.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Password must be 12-72 UTF-8 bytes without control characters");
        }
    }
}
