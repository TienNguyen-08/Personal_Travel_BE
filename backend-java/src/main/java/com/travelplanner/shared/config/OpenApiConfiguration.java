package com.travelplanner.shared.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfiguration {

    @Bean
    OpenAPI travelPlannerOpenApi() {
        Components components = new Components()
                .addSchemas("ValidationIssue", new ObjectSchema()
                        .addProperty("field", new StringSchema())
                        .addProperty("message", new StringSchema()))
                .addSchemas("ApiProblem", new ObjectSchema()
                        .description("RFC 9457 Problem Details with stable application code and request ID")
                        .addProperty("type", new StringSchema().format("uri"))
                        .addProperty("title", new StringSchema())
                        .addProperty("status", new IntegerSchema())
                        .addProperty("detail", new StringSchema())
                        .addProperty("instance", new StringSchema().format("uri"))
                        .addProperty("code", new StringSchema())
                        .addProperty("requestId", new StringSchema())
                        .addProperty("violations", new ArraySchema().items(
                                new Schema<>().$ref("#/components/schemas/ValidationIssue"))))
                .addResponses("BadRequest", problemResponse("Invalid request or validation failure"))
                .addResponses("Unauthorized", problemResponse("Authentication required"))
                .addResponses("Forbidden", problemResponse("Authenticated action forbidden"))
                .addResponses("NotFound", problemResponse("Resource unavailable"))
                .addResponses("Conflict", problemResponse("Revision or domain conflict"))
                .addResponses("InternalError", problemResponse("Unexpected server error"));
        return new OpenAPI()
                .info(new Info().title("Personal Travel Planner API").version("v1")
                        .description("Application routes use /api/v1. Errors use application/problem+json; "
                                + "X-Request-ID is echoed or generated for correlation."))
                .components(components);
    }

    private ApiResponse problemResponse(String description) {
        return new ApiResponse().description(description).content(new Content().addMediaType(
                "application/problem+json", new io.swagger.v3.oas.models.media.MediaType()
                        .schema(new Schema<>().$ref("#/components/schemas/ApiProblem"))));
    }
}
