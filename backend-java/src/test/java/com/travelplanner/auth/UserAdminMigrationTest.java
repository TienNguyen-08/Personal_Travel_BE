package com.travelplanner.auth;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Testcontainers
class UserAdminMigrationTest {

    @Container
    static final PostgreSQLContainer<?> database = new PostgreSQLContainer<>(
            DockerImageName.parse("postgis/postgis:16-3.7").asCompatibleSubstituteFor("postgres"))
            .withDatabaseName("travel_planner_test")
            .withUsername("travel_planner_test")
            .withPassword("test_only_password")
            .withCreateContainerCmdModifier(command -> command.withPlatform("linux/amd64"));

    @Test
    void upgradingExistingUserFromV2GrantsOneAdmin() {
        Flyway.configure().dataSource(database.getJdbcUrl(), database.getUsername(), database.getPassword())
                .locations("classpath:db/migration").target(MigrationVersion.fromVersion("2"))
                .load().migrate();
        JdbcTemplate jdbc = new JdbcTemplate(new DriverManagerDataSource(
                database.getJdbcUrl(), database.getUsername(), database.getPassword()));
        UUID existingId = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO users (id, login, password_hash, created_at, updated_at)
                VALUES (?, ?, ?, now(), now())
                """, existingId, "existing@example.com", "{bcrypt}test-only-hash");

        Flyway latest = Flyway.configure()
                .dataSource(database.getJdbcUrl(), database.getUsername(), database.getPassword())
                .locations("classpath:db/migration").load();
        latest.migrate();

        assertThat(latest.info().current().getVersion().toString()).isEqualTo("3");
        assertThat(jdbc.queryForObject("SELECT is_admin FROM users WHERE id = ?", Boolean.class, existingId))
                .isTrue();
        UUID secondId = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO users (id, login, password_hash, created_at, updated_at)
                VALUES (?, ?, ?, now(), now())
                """, secondId, "second@example.com", "{bcrypt}test-only-hash");
        assertThatThrownBy(() -> jdbc.update("UPDATE users SET is_admin = true WHERE id = ?", secondId))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
