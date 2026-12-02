---
name: spring-boot-development
description: Implement Spring Boot Java backend behavior for an approved BE task using the repository architecture and API conventions.
---

# Spring Boot development

Read `docs/BE_JAVA_MASTER_PLAN.md`, `docs/PROJECT_CONTEXT.md`, and relevant ADRs. Keep controllers on request/response DTOs with Bean Validation and RFC 9457 errors. Use constructor injection, application service transactions, module-owned repositories, and owner-scoped access. Follow the Spring MVC and blocking JPA baseline; keep external provider calls outside database transactions. Use Flyway for schema changes and `ddl-auto=validate`. Add focused tests for changed behavior, run `bash scripts/quality_gate.sh`, and report actual results. BE-001 chooses exact Spring Boot/Gradle versions and records them before feature work.
