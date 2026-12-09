package com.travelplanner.auth.application;

import com.travelplanner.auth.domain.UserAccount;
import com.travelplanner.shared.error.ApiException;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@Profile("local")
public class UserManagementService {

    private final UserAccountRepository users;
    private final PasswordEncoder passwords;

    public UserManagementService(UserAccountRepository users, PasswordEncoder passwords) {
        this.users = users;
        this.passwords = passwords;
    }

    @Transactional
    public UserAccount create(AuthenticatedUser actor, String suppliedLogin, String password) {
        requireAdmin(actor);
        String login = checkedLogin(suppliedLogin);
        checkedPassword(password);
        if (users.findByLogin(login).isPresent()) {
            throw conflict();
        }
        Instant now = Instant.now();
        UserAccount account = new UserAccount(UUID.randomUUID(), login, passwords.encode(password), false, now, now);
        try {
            users.saveNew(account);
        } catch (DataIntegrityViolationException exception) {
            throw conflict();
        }
        return account;
    }

    @Transactional(readOnly = true)
    public UserAccount get(AuthenticatedUser actor, UUID id) {
        requireAdmin(actor);
        return users.findById(id).orElseThrow(UserManagementService::notFound);
    }

    @Transactional(readOnly = true)
    public UserPage list(AuthenticatedUser actor, int page, int size) {
        requireAdmin(actor);
        if (page < 0 || size < 1 || size > 100) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PAGE", "Page or size is invalid.");
        }
        return users.findPage(page, size);
    }

    @Transactional
    public UserAccount update(AuthenticatedUser actor, UUID id, String suppliedLogin, String password) {
        requireAdmin(actor);
        if (suppliedLogin == null && password == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "EMPTY_UPDATE", "Login or password is required.");
        }
        UserAccount current = users.findById(id).orElseThrow(UserManagementService::notFound);
        String login = suppliedLogin == null ? current.login() : checkedLogin(suppliedLogin);
        if (current.admin() && !current.login().equals(login)) {
            throw new ApiException(HttpStatus.CONFLICT, "ADMIN_IMMUTABLE", "Bootstrap admin login cannot change.");
        }
        if (!login.equals(current.login()) && users.findByLogin(login).isPresent()) {
            throw conflict();
        }
        String hash = password == null ? current.passwordHash() : passwords.encode(checkedPassword(password));
        UserAccount updated = new UserAccount(current.id(), login, hash, current.admin(),
                current.createdAt(), Instant.now());
        try {
            users.save(updated);
        } catch (DataIntegrityViolationException exception) {
            throw conflict();
        }
        return updated;
    }

    @Transactional
    public void delete(AuthenticatedUser actor, UUID id) {
        requireAdmin(actor);
        UserAccount current = users.findById(id).orElseThrow(UserManagementService::notFound);
        if (current.admin()) {
            throw new ApiException(HttpStatus.CONFLICT, "ADMIN_IMMUTABLE", "Bootstrap admin cannot be deleted.");
        }
        try {
            users.delete(id);
        } catch (DataIntegrityViolationException exception) {
            throw new ApiException(HttpStatus.CONFLICT, "USER_IN_USE", "User has owned data.");
        }
    }

    private void requireAdmin(AuthenticatedUser actor) {
        if (actor == null || !actor.admin()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Request is forbidden.");
        }
    }

    private String checkedLogin(String suppliedLogin) {
        try {
            return UserCredentials.normalizeLogin(suppliedLogin);
        } catch (IllegalArgumentException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_LOGIN", exception.getMessage());
        }
    }

    private String checkedPassword(String password) {
        try {
            UserCredentials.validatePassword(password);
            return password;
        } catch (IllegalArgumentException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PASSWORD", exception.getMessage());
        }
    }

    private static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Resource not found.");
    }

    private ApiException conflict() {
        return new ApiException(HttpStatus.CONFLICT, "LOGIN_CONFLICT", "Login is already in use.");
    }
}
