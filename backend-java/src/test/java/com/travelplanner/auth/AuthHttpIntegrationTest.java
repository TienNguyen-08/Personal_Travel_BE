package com.travelplanner.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.travelplanner.auth.application.BootstrapUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
@Testcontainers
class AuthHttpIntegrationTest {

    private static final String LOGIN = "owner@example.com";
    private static final String PASSWORD = "test-only-password-123";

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
        registry.add("app.security.allowed-origins", () -> "http://localhost:3000");
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private BootstrapUserService bootstrap;

    @BeforeEach
    void accountExists() {
        bootstrap.bootstrap(LOGIN, PASSWORD);
    }

    @Test
    void loginMeAndLogoutUseSessionAndRotateCsrf() throws Exception {
        CsrfSession before = csrf(null);
        String oldSessionId = before.session().getId();
        MvcResult login = mvc.perform(post("/api/v1/auth/login")
                        .session(before.session())
                        .header("X-CSRF-TOKEN", before.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"OWNER@EXAMPLE.COM\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.login").value(LOGIN))
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andReturn();
        assertThat(login.getResponse().getContentAsString()).doesNotContain("passwordHash");
        assertThat(before.session().getId()).isNotEqualTo(oldSessionId);

        mvc.perform(get("/api/v1/auth/me").session(before.session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.login").value(LOGIN));

        CsrfSession after = csrf(before.session());
        assertThat(after.token()).isNotEqualTo(before.token());
        mvc.perform(post("/api/v1/auth/logout").session(after.session())
                        .header("X-CSRF-TOKEN", before.token()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/auth/logout").session(after.session())
                        .header("X-CSRF-TOKEN", after.token()))
                .andExpect(status().isNoContent());
        assertThat(after.session().isInvalid()).isTrue();
        mvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test
    void invalidLoginAndMissingSessionReturnSafeProblems() throws Exception {
        mvc.perform(get("/api/v1/auth/me").header("X-Request-ID", "auth-42"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("Content-Type", "application/problem+json"))
                .andExpect(jsonPath("$.requestId").value("auth-42"))
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
        mvc.perform(get("/api/v1/places"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/places"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
        CsrfSession csrf = csrf(null);
        mvc.perform(post("/api/v1/auth/login").session(csrf.session())
                        .header("X-CSRF-TOKEN", csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"" + LOGIN + "\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.detail").value("Invalid login or password."));
        mvc.perform(get("/api/v1/auth/me").session(csrf.session()))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/login").session(csrf.session())
                        .header("X-CSRF-TOKEN", csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"unknown@example.com\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid login or password."));
    }

    @Test
    void csrfIsRequiredEvenForLoginAndLogout() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"" + LOGIN + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isForbidden())
                .andExpect(header().string("Content-Type", "application/problem+json"))
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        CsrfSession csrf = csrf(null);
        mvc.perform(post("/api/v1/auth/login").session(csrf.session())
                        .header("X-CSRF-TOKEN", csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"" + LOGIN + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/v1/auth/logout").session(csrf.session()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        mvc.perform(get("/api/v1/auth/me").session(csrf.session()))
                .andExpect(status().isOk());
    }

    @Test
    void corsOnlyAllowsConfiguredOriginWithCredentials() throws Exception {
        mvc.perform(options("/api/v1/auth/login")
                        .header("Origin", "http://localhost:3000")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "content-type,x-csrf-token"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"));
        mvc.perform(options("/api/v1/auth/login")
                        .header("Origin", "https://other.example")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @Test
    void loginValidationAndOpenApiExposeAuthContract() throws Exception {
        CsrfSession csrf = csrf(null);
        mvc.perform(post("/api/v1/auth/login").session(csrf.session())
                        .header("X-CSRF-TOKEN", csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/auth/login'].post.responses['401'].$ref")
                        .value("#/components/responses/Unauthorized"))
                .andExpect(jsonPath("$.paths['/api/v1/auth/logout'].post.responses['403'].$ref")
                        .value("#/components/responses/Forbidden"))
                .andExpect(jsonPath("$.paths['/api/v1/auth/me'].get.responses['401'].$ref")
                        .value("#/components/responses/Unauthorized"));
    }

    private CsrfSession csrf(MockHttpSession session) throws Exception {
        var request = get("/api/v1/auth/csrf");
        if (session != null) {
            request.session(session);
        }
        MvcResult result = mvc.perform(request)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.headerName").value("X-CSRF-TOKEN"))
                .andReturn();
        JsonNode response = mapper.readTree(result.getResponse().getContentAsString());
        return new CsrfSession((MockHttpSession) result.getRequest().getSession(false), response.get("token").asText());
    }

    private record CsrfSession(MockHttpSession session, String token) {
    }
}
