package com.travelplanner.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.travelplanner.auth.application.BootstrapUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
@Testcontainers
class UserManagementIntegrationTest {

    private static final String ADMIN_LOGIN = "owner@example.com";
    private static final String ADMIN_PASSWORD = "test-only-password-123";
    private static final String USER_PASSWORD = "user-test-password-123";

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
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private BootstrapUserService bootstrap;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void accountExists() {
        bootstrap.bootstrap(ADMIN_LOGIN, ADMIN_PASSWORD);
        jdbc.update("DELETE FROM users WHERE is_admin = false");
    }

    @Test
    void adminCanCreateReadListUpdateAndDeletePersistedUser() throws Exception {
        CsrfSession admin = login(ADMIN_LOGIN, ADMIN_PASSWORD);
        MvcResult created = mvc.perform(post("/api/v1/users").session(admin.session())
                        .header("X-CSRF-TOKEN", admin.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"GUEST@EXAMPLE.COM\",\"password\":\"" + USER_PASSWORD + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.login").value("guest@example.com"))
                .andExpect(jsonPath("$.admin").value(false))
                .andReturn();
        UUID id = UUID.fromString(mapper.readTree(created.getResponse().getContentAsString()).get("id").asText());
        assertThat(jdbc.queryForObject("SELECT password_hash FROM users WHERE id = ?", String.class, id))
                .startsWith("{bcrypt}").doesNotContain(USER_PASSWORD);
        assertThat(created.getResponse().getContentAsString()).doesNotContain("password");

        mvc.perform(get("/api/v1/users/{id}", id).session(admin.session()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.login").value("guest@example.com"));
        mvc.perform(get("/api/v1/users").session(admin.session()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.items.length()").value(2));
        mvc.perform(get("/api/v1/users?page=0&size=1").session(admin.session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].login").value("guest@example.com"));
        mvc.perform(get("/api/v1/users?page=1&size=1").session(admin.session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].login").value(ADMIN_LOGIN));

        CsrfSession guest = login("guest@example.com", USER_PASSWORD);
        mvc.perform(patch("/api/v1/users/{id}", id).session(admin.session())
                        .header("X-CSRF-TOKEN", admin.token()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"password-only-change-123\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.login").value("guest@example.com"));
        mvc.perform(get("/api/v1/auth/me").session(guest.session()))
                .andExpect(status().isUnauthorized());

        CsrfSession passwordUpdatedGuest = login("guest@example.com", "password-only-change-123");
        mvc.perform(patch("/api/v1/users/{id}", id).session(admin.session())
                        .header("X-CSRF-TOKEN", admin.token()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"newguest@example.com\",\"password\":\"changed-password-123\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.login").value("newguest@example.com"));
        assertThat(jdbc.queryForObject("SELECT login FROM users WHERE id = ?", String.class, id))
                .isEqualTo("newguest@example.com");
        mvc.perform(get("/api/v1/auth/me").session(passwordUpdatedGuest.session()))
                .andExpect(status().isUnauthorized());

        CsrfSession updatedGuest = login("newguest@example.com", "changed-password-123");
        mvc.perform(delete("/api/v1/users/{id}", id).session(admin.session())
                        .header("X-CSRF-TOKEN", admin.token()))
                .andExpect(status().isNoContent());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM users WHERE id = ?", Integer.class, id)).isZero();
        mvc.perform(get("/api/v1/auth/me").session(updatedGuest.session()))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/users/{id}", id).session(admin.session()))
                .andExpect(status().isNotFound());
    }

    @Test
    void onlyAdminCanManageUsersAndInvalidWritesHaveStableErrors() throws Exception {
        mvc.perform(get("/api/v1/users")).andExpect(status().isUnauthorized());
        CsrfSession admin = login(ADMIN_LOGIN, ADMIN_PASSWORD);
        UUID adminId = jdbc.queryForObject("SELECT id FROM users WHERE is_admin", UUID.class);
        mvc.perform(delete("/api/v1/users/{id}", adminId).session(admin.session())
                        .header("X-CSRF-TOKEN", admin.token()))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ADMIN_IMMUTABLE"));
        mvc.perform(patch("/api/v1/users/{id}", adminId).session(admin.session())
                        .header("X-CSRF-TOKEN", admin.token()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"other-admin@example.com\"}"))
                .andExpect(status().isConflict());

        mvc.perform(post("/api/v1/users").session(admin.session()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"guest@example.com\",\"password\":\"" + USER_PASSWORD + "\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/users").session(admin.session())
                        .header("X-CSRF-TOKEN", admin.token()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"guest@example.com\",\"password\":\"short\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_PASSWORD"));
        mvc.perform(post("/api/v1/users").session(admin.session())
                        .header("X-CSRF-TOKEN", admin.token()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"guest@example.com\",\"password\":\"" + USER_PASSWORD + "\"}"))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/v1/users").session(admin.session())
                        .header("X-CSRF-TOKEN", admin.token()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"guest@example.com\",\"password\":\"" + USER_PASSWORD + "\"}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("LOGIN_CONFLICT"));

        CsrfSession guest = login("guest@example.com", USER_PASSWORD);
        UUID guestId = jdbc.queryForObject("SELECT id FROM users WHERE login = ?", UUID.class, "guest@example.com");
        mvc.perform(get("/api/v1/users").session(guest.session()))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"));
        mvc.perform(get("/api/v1/users/{id}", guestId).session(guest.session()))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"));
        mvc.perform(post("/api/v1/users").session(guest.session())
                        .header("X-CSRF-TOKEN", guest.token()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"other@example.com\",\"password\":\"" + USER_PASSWORD + "\"}"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"));
        mvc.perform(patch("/api/v1/users/{id}", guestId).session(guest.session())
                        .header("X-CSRF-TOKEN", guest.token()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"other@example.com\"}"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"));
        mvc.perform(delete("/api/v1/users/{id}", guestId).session(guest.session())
                        .header("X-CSRF-TOKEN", guest.token()))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"));
        mvc.perform(patch("/api/v1/users/{id}", guestId).session(admin.session())
                        .header("X-CSRF-TOKEN", admin.token()).contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("EMPTY_UPDATE"));
        mvc.perform(get("/api/v1/users/{id}", UUID.randomUUID()).session(admin.session()))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
        mvc.perform(get("/api/v1/users?page=0&size=101").session(admin.session()))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_PAGE"));
    }

    private CsrfSession login(String login, String password) throws Exception {
        CsrfSession initial = csrf(null);
        mvc.perform(post("/api/v1/auth/login").session(initial.session())
                        .header("X-CSRF-TOKEN", initial.token()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"" + login + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk());
        return csrf(initial.session());
    }

    private CsrfSession csrf(MockHttpSession session) throws Exception {
        var request = get("/api/v1/auth/csrf");
        if (session != null) {
            request.session(session);
        }
        MvcResult response = mvc.perform(request).andExpect(status().isOk()).andReturn();
        String token = mapper.readTree(response.getResponse().getContentAsString()).get("token").asText();
        return new CsrfSession((MockHttpSession) response.getRequest().getSession(false), token);
    }

    private record CsrfSession(MockHttpSession session, String token) {
    }
}
