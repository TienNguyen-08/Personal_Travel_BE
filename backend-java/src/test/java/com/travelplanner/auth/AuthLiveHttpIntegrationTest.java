package com.travelplanner.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.travelplanner.auth.application.BootstrapUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("local")
@Testcontainers
class AuthLiveHttpIntegrationTest {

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

    @LocalServerPort
    private int port;

    @Autowired
    private BootstrapUserService bootstrap;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ObjectMapper mapper;

    @BeforeEach
    void accountExists() {
        bootstrap.bootstrap(LOGIN, PASSWORD);
    }

    @Test
    void loginReadsDatabaseAndSessionCookieWorksAcrossRealHttpRequests() throws Exception {
        Browser browser = browser();
        HttpResponse<String> csrf = browser.request("GET", "/api/v1/auth/csrf", null, Map.of());
        assertThat(csrf.statusCode()).isEqualTo(200);
        String cookie = csrf.headers().firstValue("set-cookie").orElseThrow();
        assertThat(cookie).contains("JSESSIONID=").contains("HttpOnly").contains("SameSite=Lax");
        assertThat(cookie).doesNotContain("Secure"); // local HTTP loopback exception
        String oldSessionId = browser.sessionId();
        String oldToken = token(csrf);

        HttpResponse<String> login = browser.request("POST", "/api/v1/auth/login", credentials(),
                Map.of("Content-Type", "application/json", "X-CSRF-TOKEN", oldToken));
        assertThat(login.statusCode()).isEqualTo(200);
        assertThat(browser.sessionId()).isNotEqualTo(oldSessionId);
        UUID databaseId = jdbc.queryForObject("SELECT id FROM users WHERE login = ?", UUID.class, LOGIN);
        assertThat(mapper.readTree(login.body()).get("id").asText()).isEqualTo(databaseId.toString());
        assertThat(login.body()).doesNotContain("password").doesNotContain("hash");

        HttpResponse<String> me = browser.request("GET", "/api/v1/auth/me", null, Map.of());
        assertThat(me.statusCode()).isEqualTo(200);
        assertThat(mapper.readTree(me.body()).get("id").asText()).isEqualTo(databaseId.toString());

        String newToken = token(browser.request("GET", "/api/v1/auth/csrf", null, Map.of()));
        assertThat(newToken).isNotEqualTo(oldToken);
        assertThat(browser.request("POST", "/api/v1/auth/logout", null,
                Map.of("X-CSRF-TOKEN", oldToken)).statusCode()).isEqualTo(403);
        assertThat(browser.request("POST", "/api/v1/auth/logout", null,
                Map.of("X-CSRF-TOKEN", newToken)).statusCode()).isEqualTo(204);
        assertThat(browser.request("GET", "/api/v1/auth/me", null, Map.of()).statusCode()).isEqualTo(401);
    }

    @Test
    void failuresReturnExpectedStatusAndProblemBodyOverHttp() throws Exception {
        Browser browser = browser();
        HttpResponse<String> unauthenticated = browser.request("GET", "/api/v1/auth/me", null,
                Map.of("X-Request-ID", "live-42"));
        assertThat(unauthenticated.statusCode()).isEqualTo(401);
        assertThat(unauthenticated.headers().firstValue("content-type").orElseThrow())
                .contains("application/problem+json");
        assertThat(mapper.readTree(unauthenticated.body()).get("requestId").asText()).isEqualTo("live-42");

        assertThat(browser.request("POST", "/api/v1/auth/login", credentials(),
                Map.of("Content-Type", "application/json")).statusCode()).isEqualTo(403);
        String csrf = token(browser.request("GET", "/api/v1/auth/csrf", null, Map.of()));
        HttpResponse<String> wrongPassword = browser.request("POST", "/api/v1/auth/login",
                "{\"login\":\"" + LOGIN + "\",\"password\":\"wrong-password\"}",
                Map.of("Content-Type", "application/json", "X-CSRF-TOKEN", csrf));
        assertThat(wrongPassword.statusCode()).isEqualTo(401);
        assertThat(mapper.readTree(wrongPassword.body()).get("code").asText()).isEqualTo("INVALID_CREDENTIALS");
        assertThat(browser.request("GET", "/api/v1/auth/me", null, Map.of()).statusCode()).isEqualTo(401);
    }

    @Test
    void credentialedCorsPreflightOnlyAllowsConfiguredOrigin() throws Exception {
        Browser browser = browser();
        HttpResponse<String> allowed = browser.request("OPTIONS", "/api/v1/auth/login", null,
                Map.of("Origin", "http://localhost:3000", "Access-Control-Request-Method", "POST",
                        "Access-Control-Request-Headers", "content-type,x-csrf-token"));
        assertThat(allowed.statusCode()).isEqualTo(200);
        assertThat(allowed.headers().firstValue("access-control-allow-origin").orElseThrow())
                .isEqualTo("http://localhost:3000");
        assertThat(allowed.headers().firstValue("access-control-allow-credentials").orElseThrow())
                .isEqualTo("true");

        HttpResponse<String> denied = browser.request("OPTIONS", "/api/v1/auth/login", null,
                Map.of("Origin", "https://other.example", "Access-Control-Request-Method", "POST"));
        assertThat(denied.statusCode()).isEqualTo(403);
        assertThat(denied.headers().firstValue("access-control-allow-origin")).isEmpty();
    }

    private String credentials() {
        return "{\"login\":\"" + LOGIN + "\",\"password\":\"" + PASSWORD + "\"}";
    }

    private String token(HttpResponse<String> response) throws Exception {
        assertThat(response.statusCode()).isEqualTo(200);
        return mapper.readTree(response.body()).get("token").asText();
    }

    private Browser browser() {
        CookieManager cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
        HttpClient client = HttpClient.newBuilder().cookieHandler(cookies).build();
        return new Browser(client, cookies, "http://127.0.0.1:" + port);
    }

    private record Browser(HttpClient client, CookieManager cookies, String baseUrl) {

        HttpResponse<String> request(String method, String path, String body, Map<String, String> headers)
                throws Exception {
            HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(10));
            headers.forEach(request::header);
            request.method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(body));
            return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
        }

        String sessionId() {
            return cookies.getCookieStore().getCookies().stream()
                    .filter(cookie -> "JSESSIONID".equals(cookie.getName()))
                    .findFirst().orElseThrow().getValue();
        }
    }
}
