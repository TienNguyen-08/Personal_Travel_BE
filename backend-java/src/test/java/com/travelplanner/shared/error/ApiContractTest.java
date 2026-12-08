package com.travelplanner.shared.error;

import com.travelplanner.TravelPlannerApplication;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = TravelPlannerApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(ApiContractTest.ContractController.class)
class ApiContractTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void acceptsValidBodyAndEchoesSafeRequestId() throws Exception {
        mvc.perform(post("/api/v1/contract-test")
                        .header("X-Request-ID", "client-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Da Nang\"}"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Request-ID", "client-123"))
                .andExpect(jsonPath("$.name").value("Da Nang"));
        assertThat(MDC.get("requestId")).isNull();
    }

    @Test
    void invalidBodyReturnsProblemWithFieldViolationAndCorrelationId() throws Exception {
        mvc.perform(post("/api/v1/contract-test")
                        .header("X-Request-ID", "trace-42")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("Content-Type", "application/problem+json"))
                .andExpect(header().string("X-Request-ID", "trace-42"))
                .andExpect(jsonPath("$.type").value("about:blank"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.requestId").value("trace-42"))
                .andExpect(jsonPath("$.violations[0].field").value("name"));
    }

    @Test
    void malformedJsonDoesNotExposeParserOrBody() throws Exception {
        mvc.perform(post("/api/v1/contract-test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{secret-value"))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("X-Request-ID", matchesPattern("[0-9a-f-]{36}")))
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.detail").value("Invalid request."))
                .andExpect(jsonPath("$.requestId").exists());
    }

    @Test
    void queryConstraintUsesSameValidationContract() throws Exception {
        mvc.perform(get("/api/v1/contract-test/query").param("count", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.violations[0].field").value("count"));
    }

    @Test
    void missingParameterAndWrongMethodKeepProblemContract() throws Exception {
        mvc.perform(get("/api/v1/contract-test/query"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.requestId").exists());
        mvc.perform(post("/api/v1/contract-test/query"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", "GET"))
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
    }

    @Test
    void domainConflictAndMissingRouteUseProblemDetails() throws Exception {
        mvc.perform(get("/api/v1/contract-test/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("REVISION_CONFLICT"))
                .andExpect(jsonPath("$.detail").value("Revision is stale."));
        mvc.perform(get("/api/v1/does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"))
                .andExpect(jsonPath("$.requestId").exists());
    }

    @Test
    void unexpectedErrorHidesInternalMessage() throws Exception {
        mvc.perform(get("/api/v1/contract-test/failure"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.detail").value("Unexpected server error."));
    }

    @Test
    void unsafeIncomingRequestIdIsReplaced() throws Exception {
        mvc.perform(get("/api/v1/contract-test/query").param("count", "1")
                        .header("X-Request-ID", "bad\nvalue"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Request-ID", matchesPattern("[0-9a-f-]{36}")));
    }

    @Test
    void openApiExposesProblemSchemaAndReusableResponses() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.version").value("v1"))
                .andExpect(jsonPath("$.components.schemas.ApiProblem.properties.code.type").value("string"))
                .andExpect(jsonPath("$.components.schemas.ApiProblem.properties.requestId.type").value("string"))
                .andExpect(jsonPath("$.components.responses.BadRequest.content['application/problem+json'].schema.$ref")
                        .value("#/components/schemas/ApiProblem"))
                .andExpect(jsonPath("$.components.responses.Conflict.description")
                        .value("Revision or domain conflict"));
    }

    record ContractRequest(@NotBlank @Size(max = 100) String name) {
    }

    @RestController
    @RequestMapping("/api/v1/contract-test")
    static class ContractController {

        @PostMapping
        ContractRequest create(@Valid @RequestBody ContractRequest request) {
            return request;
        }

        @GetMapping("/query")
        String query(@RequestParam @Min(1) int count) {
            return "ok";
        }

        @GetMapping("/conflict")
        String conflict() {
            throw new ApiException(HttpStatus.CONFLICT, "REVISION_CONFLICT", "Revision is stale.");
        }

        @GetMapping("/failure")
        String failure() {
            throw new IllegalStateException("secret-internal-message");
        }
    }
}
