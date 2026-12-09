package com.travelplanner.auth.application;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class BootstrapUserServiceTest {

    private final UserAccountRepository repository = mock(UserAccountRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final BootstrapUserService service = new BootstrapUserService(repository, encoder);

    @Test
    void rejectsPasswordBeyondBcryptByteLimitBeforeDatabaseAccess() {
        assertThatThrownBy(() -> service.bootstrap("owner", "a".repeat(73)))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(repository, encoder);
    }

    @Test
    void rejectsInvalidLoginAndControlCharacterInPassword() {
        assertThatThrownBy(() -> service.bootstrap("bad login", "test-only-password-123"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.bootstrap("owner", "test-only\npassword-123"))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(repository, encoder);
    }
}
