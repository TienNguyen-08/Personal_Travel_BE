package com.travelplanner.auth.application;

import com.travelplanner.auth.domain.UserAccount;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@Profile("!test")
public class BootstrapUserService {

    private final UserAccountRepository repository;
    private final PasswordEncoder passwordEncoder;

    public BootstrapUserService(UserAccountRepository repository, PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void bootstrap(String suppliedLogin, String password) {
        String login = UserCredentials.normalizeLogin(suppliedLogin);
        UserCredentials.validatePassword(password);
        repository.lockForBootstrap();
        if (repository.findByLogin(login).isPresent()) {
            return;
        }
        if (repository.hasUsers()) {
            throw new IllegalStateException("Bootstrap login does not match the existing user");
        }
        Instant now = Instant.now();
        repository.saveNew(new UserAccount(UUID.randomUUID(), login, passwordEncoder.encode(password), true, now, now));
    }
}
