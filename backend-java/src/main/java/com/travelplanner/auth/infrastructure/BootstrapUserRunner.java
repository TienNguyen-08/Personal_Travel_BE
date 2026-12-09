package com.travelplanner.auth.infrastructure;

import com.travelplanner.auth.application.BootstrapUserService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
@Profile("!test")
class BootstrapUserRunner implements ApplicationRunner {

    private final BootstrapProperties properties;
    private final BootstrapUserService bootstrapUserService;

    BootstrapUserRunner(BootstrapProperties properties, BootstrapUserService bootstrapUserService) {
        this.properties = properties;
        this.bootstrapUserService = bootstrapUserService;
    }

    @Override
    public void run(ApplicationArguments arguments) {
        boolean hasLogin = properties.login() != null && !properties.login().isBlank();
        boolean hasFile = properties.passwordFile() != null && !properties.passwordFile().isBlank();
        if (!hasLogin && !hasFile) {
            return;
        }
        if (!hasLogin || !hasFile) {
            throw new IllegalStateException("Set both APP_BOOTSTRAP_LOGIN and APP_BOOTSTRAP_PASSWORD_FILE");
        }

        Path path = Path.of(properties.passwordFile());
        if (!path.isAbsolute() || !Files.isRegularFile(path)) {
            throw new IllegalStateException("Bootstrap password file must be an existing absolute regular file");
        }
        try {
            if (Files.size(path) > 4096) {
                throw new IllegalStateException("Bootstrap password file is too large");
            }
            String password = Files.readString(path, StandardCharsets.UTF_8);
            if (password.endsWith("\r\n")) {
                password = password.substring(0, password.length() - 2);
            } else if (password.endsWith("\n")) {
                password = password.substring(0, password.length() - 1);
            }
            bootstrapUserService.bootstrap(properties.login(), password);
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read bootstrap password file", exception);
        }
    }
}
