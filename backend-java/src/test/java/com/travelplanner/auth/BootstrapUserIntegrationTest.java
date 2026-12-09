package com.travelplanner.auth;

import com.travelplanner.auth.application.BootstrapUserService;
import com.travelplanner.auth.application.UserAccountRepository;
import com.travelplanner.auth.domain.UserAccount;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("local")
@Testcontainers
class BootstrapUserIntegrationTest {

    private static final String LOGIN = "owner@example.com";
    private static final String PASSWORD = "test-only-password-123";
    private static final Path PASSWORD_FILE = createPasswordFile();

    @Container
    static final PostgreSQLContainer<?> database = new PostgreSQLContainer<>(
            DockerImageName.parse("postgis/postgis:16-3.7").asCompatibleSubstituteFor("postgres"))
            .withDatabaseName("travel_planner_test")
            .withUsername("travel_planner_test")
            .withPassword("test_only_password")
            .withCreateContainerCmdModifier(command -> command.withPlatform("linux/amd64"));

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", database::getJdbcUrl);
        registry.add("spring.datasource.username", database::getUsername);
        registry.add("spring.datasource.password", database::getPassword);
        registry.add("app.bootstrap.login", () -> LOGIN);
        registry.add("app.bootstrap.password-file", PASSWORD_FILE::toString);
    }

    @AfterAll
    static void deleteSecretFile() throws IOException {
        Files.deleteIfExists(PASSWORD_FILE);
    }

    @Autowired
    private UserAccountRepository repository;

    @Autowired
    private BootstrapUserService bootstrapUserService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void startupCreatesOneUserWithVerifiableHashAndKeepsItOnRestart() {
        UserAccount account = repository.findByLogin(LOGIN).orElseThrow();
        assertThat(account.id()).isNotNull();
        assertThat(account.passwordHash()).startsWith("{bcrypt}").doesNotContain(PASSWORD);
        assertThat(passwordEncoder.matches(PASSWORD, account.passwordHash())).isTrue();
        assertThat(account.createdAt()).isNotNull();
        assertThat(account.updatedAt()).isNotNull();

        bootstrapUserService.bootstrap("OWNER@EXAMPLE.COM", "different-password-123");
        UserAccount unchanged = repository.findByLogin(LOGIN).orElseThrow();
        assertThat(unchanged.id()).isEqualTo(account.id());
        assertThat(unchanged.passwordHash()).isEqualTo(account.passwordHash());
        assertThat(countUsers()).isEqualTo(1);
    }

    @Test
    void refusesToCreateDifferentBootstrapLoginInPopulatedDatabase() {
        assertThatThrownBy(() -> bootstrapUserService.bootstrap("other@example.com", PASSWORD))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("does not match");
        assertThat(countUsers()).isEqualTo(1);
    }

    @Test
    void databaseRejectsDuplicateAndInvalidLogin() {
        assertThatThrownBy(() -> jdbcTemplate.update("""
                        INSERT INTO users (id, login, password_hash, created_at, updated_at)
                        VALUES (?, ?, ?, now(), now())
                        """, UUID.randomUUID(), LOGIN, "hash"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbcTemplate.update("""
                        INSERT INTO users (id, login, password_hash, created_at, updated_at)
                        VALUES (?, ?, ?, now(), now())
                        """, UUID.randomUUID(), "Invalid Login", "hash"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(countUsers()).isEqualTo(1);
    }

    @Test
    void concurrentFirstBootstrapsCreateOnlyOneUser() throws Exception {
        jdbcTemplate.update("DELETE FROM users");
        try (var executor = Executors.newFixedThreadPool(2)) {
            CountDownLatch start = new CountDownLatch(1);
            Future<?> first = executor.submit(() -> bootstrapWhenReleased(start));
            Future<?> second = executor.submit(() -> bootstrapWhenReleased(start));
            start.countDown();
            first.get(Duration.ofSeconds(15).toMillis(), TimeUnit.MILLISECONDS);
            second.get(Duration.ofSeconds(15).toMillis(), TimeUnit.MILLISECONDS);
        }
        assertThat(countUsers()).isEqualTo(1);
        assertThat(passwordEncoder.matches(PASSWORD, repository.findByLogin(LOGIN).orElseThrow().passwordHash()))
                .isTrue();
    }

    private void bootstrapWhenReleased(CountDownLatch start) {
        try {
            start.await();
            bootstrapUserService.bootstrap(LOGIN, PASSWORD);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted before bootstrap", exception);
        }
    }

    private int countUsers() {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM users", Integer.class);
    }

    private static Path createPasswordFile() {
        try {
            Path path = Files.createTempFile("be101-bootstrap-", ".secret");
            Files.writeString(path, PASSWORD);
            return path;
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot create test secret file", exception);
        }
    }
}
