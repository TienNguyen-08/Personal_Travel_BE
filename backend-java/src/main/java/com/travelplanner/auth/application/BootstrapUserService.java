package com.travelplanner.auth.application;

import com.travelplanner.auth.domain.UserAccount;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
@Profile("!test")
public class BootstrapUserService {

    private static final Pattern LOGIN = Pattern.compile("[a-z0-9][a-z0-9._@-]{2,119}");
    private final UserAccountRepository repository;
    private final PasswordEncoder passwordEncoder;

    public BootstrapUserService(UserAccountRepository repository, PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void bootstrap(String suppliedLogin, String password) {
        String login = normalizeLogin(suppliedLogin);
        validatePassword(password);
        repository.lockForBootstrap();
        if (repository.findByLogin(login).isPresent()) {
            return;
        }
        if (repository.hasUsers()) {
            throw new IllegalStateException("Bootstrap login does not match the existing user");
        }
        Instant now = Instant.now();
        repository.saveNew(new UserAccount(UUID.randomUUID(), login, passwordEncoder.encode(password), now, now));
    }

    private String normalizeLogin(String suppliedLogin) {
        if (suppliedLogin == null) {
            throw new IllegalArgumentException("Bootstrap login is required");
        }
        String login = suppliedLogin.trim().toLowerCase(Locale.ROOT);
        if (!LOGIN.matcher(login).matches()) {
            throw new IllegalArgumentException("Bootstrap login must be 3-120 lowercase ASCII letters, digits or ._@-");
        }
        return login;
    }

    private void validatePassword(String password) {
        if (password == null || password.length() < 12 || password.getBytes(StandardCharsets.UTF_8).length > 72
                || password.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Bootstrap password must be 12-72 UTF-8 bytes without control characters");
        }
    }
}
