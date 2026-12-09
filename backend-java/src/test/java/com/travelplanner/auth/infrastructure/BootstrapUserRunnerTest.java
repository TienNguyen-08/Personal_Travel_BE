package com.travelplanner.auth.infrastructure;

import com.travelplanner.auth.application.BootstrapUserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.DefaultApplicationArguments;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class BootstrapUserRunnerTest {

    @TempDir
    Path tempDir;

    @Test
    void absentConfigurationCreatesNoUser() {
        BootstrapUserService service = mock(BootstrapUserService.class);
        new BootstrapUserRunner(new BootstrapProperties("", ""), service)
                .run(new DefaultApplicationArguments());
        verifyNoInteractions(service);
    }

    @Test
    void partialConfigurationFailsBeforeCreatingUser() {
        BootstrapUserService service = mock(BootstrapUserService.class);
        assertThatThrownBy(() -> new BootstrapUserRunner(new BootstrapProperties("owner", ""), service)
                .run(new DefaultApplicationArguments()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("both APP_BOOTSTRAP_LOGIN and APP_BOOTSTRAP_PASSWORD_FILE");
        verifyNoInteractions(service);
    }

    @Test
    void readsExplicitSecretFileAndRemovesOneTerminalNewline() throws Exception {
        Path passwordFile = tempDir.resolve("bootstrap-password");
        Files.writeString(passwordFile, "test-only-password-123\n");
        BootstrapUserService service = mock(BootstrapUserService.class);
        new BootstrapUserRunner(new BootstrapProperties("owner", passwordFile.toString()), service)
                .run(new DefaultApplicationArguments());
        verify(service).bootstrap("owner", "test-only-password-123");
    }

    @Test
    void rejectsRelativeOrMissingSecretFile() {
        BootstrapUserService service = mock(BootstrapUserService.class);
        assertThatThrownBy(() -> new BootstrapUserRunner(new BootstrapProperties("owner", "relative.txt"), service)
                .run(new DefaultApplicationArguments()))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new BootstrapUserRunner(
                new BootstrapProperties("owner", tempDir.resolve("missing").toString()), service)
                .run(new DefaultApplicationArguments()))
                .isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(service);
    }
}
