package com.travelplanner.auth.application;

import com.travelplanner.auth.domain.UserAccount;
import com.travelplanner.shared.error.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class UserManagementServiceTest {

    private final UserAccountRepository repository = mock(UserAccountRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final UserManagementService service = new UserManagementService(repository, encoder);

    private final AuthenticatedUser admin = new AuthenticatedUser(
            UUID.randomUUID(), "owner@example.com", true, Instant.parse("2026-12-09T10:00:00Z"));
    private final AuthenticatedUser regular = new AuthenticatedUser(
            UUID.randomUUID(), "guest@example.com", false, Instant.parse("2026-12-09T10:00:00Z"));

    @Test
    void nonAdminCannotInvokeAnyManagementOperation() {
        UUID targetId = UUID.randomUUID();
        assertApiError(() -> service.create(regular, "other@example.com", "valid-password-123"),
                HttpStatus.FORBIDDEN, "FORBIDDEN");
        assertApiError(() -> service.get(regular, targetId), HttpStatus.FORBIDDEN, "FORBIDDEN");
        assertApiError(() -> service.list(regular, 0, 20), HttpStatus.FORBIDDEN, "FORBIDDEN");
        assertApiError(() -> service.update(regular, targetId, "new@example.com", null),
                HttpStatus.FORBIDDEN, "FORBIDDEN");
        assertApiError(() -> service.delete(regular, targetId), HttpStatus.FORBIDDEN, "FORBIDDEN");
        assertApiError(() -> service.list(null, 0, 20), HttpStatus.FORBIDDEN, "FORBIDDEN");
        verifyNoInteractions(repository, encoder);
    }

    @Test
    void validatesLoginPasswordPageAndEmptyUpdate() {
        UUID targetId = UUID.randomUUID();
        assertApiError(() -> service.create(admin, "bad login", "valid-password-123"),
                HttpStatus.BAD_REQUEST, "INVALID_LOGIN");
        assertApiError(() -> service.create(admin, "guest@example.com", "a".repeat(73)),
                HttpStatus.BAD_REQUEST, "INVALID_PASSWORD");
        assertApiError(() -> service.create(admin, "guest@example.com", "line\nbreak-password"),
                HttpStatus.BAD_REQUEST, "INVALID_PASSWORD");
        assertApiError(() -> service.list(admin, -1, 20), HttpStatus.BAD_REQUEST, "INVALID_PAGE");
        assertApiError(() -> service.list(admin, 0, 0), HttpStatus.BAD_REQUEST, "INVALID_PAGE");
        assertApiError(() -> service.list(admin, 0, 101), HttpStatus.BAD_REQUEST, "INVALID_PAGE");
        assertApiError(() -> service.update(admin, targetId, null, null),
                HttpStatus.BAD_REQUEST, "EMPTY_UPDATE");
        verifyNoInteractions(repository, encoder);
    }

    @Test
    void mapsDatabaseConstraintConflictsForCreateUpdateAndDelete() {
        UUID userId = UUID.randomUUID();
        Instant now = Instant.parse("2026-12-09T10:00:00Z");
        UserAccount existing = new UserAccount(userId, "guest@example.com", "{bcrypt}hash", false, now, now);

        when(repository.findByLogin("guest@example.com")).thenReturn(Optional.empty());
        when(encoder.encode("valid-password-123")).thenReturn("{bcrypt}encoded");
        doThrow(new DataIntegrityViolationException("duplicate")).when(repository).saveNew(any());
        assertApiError(() -> service.create(admin, "guest@example.com", "valid-password-123"),
                HttpStatus.CONFLICT, "LOGIN_CONFLICT");

        when(repository.findById(userId)).thenReturn(Optional.of(existing));
        when(repository.findByLogin("other@example.com")).thenReturn(Optional.empty());
        doThrow(new DataIntegrityViolationException("duplicate")).when(repository).save(any());
        assertApiError(() -> service.update(admin, userId, "other@example.com", null),
                HttpStatus.CONFLICT, "LOGIN_CONFLICT");

        doThrow(new DataIntegrityViolationException("fk")).when(repository).delete(userId);
        assertApiError(() -> service.delete(admin, userId), HttpStatus.CONFLICT, "USER_IN_USE");
    }

    private static void assertApiError(org.assertj.core.api.ThrowableAssert.ThrowingCallable call,
            HttpStatus status, String code) {
        assertThatThrownBy(call)
                .isInstanceOf(ApiException.class)
                .satisfies(error -> {
                    ApiException api = (ApiException) error;
                    assertThat(api.status()).isEqualTo(status);
                    assertThat(api.code()).isEqualTo(code);
                });
    }
}
