# ADR 0001: Java backend foundation baseline

Status: Accepted for BE-001 (2026-12-02)

## Context

The standalone backend must build on Java 21 with Spring Boot 3.x and a checked-in Gradle Wrapper. The initial service has no database schema or user endpoints. Those arrive in later BE tasks.

## Decision

- Use Java 21 for the Gradle toolchain and runtime target.
- Pin Spring Boot to 3.5.16 and Gradle Wrapper to 8.14.6. Spring Boot 3.5 supports Gradle 8.4 or later; Gradle 8.14.6 supports Java 21 and contains the latest 8.14 fixes available at kickoff.
- Use the Spring MVC starter and Actuator health endpoint for the bootstrapped service. Use Gradle's native Spring Boot BOM support for managed dependency versions.
- Organize code under `com.travelplanner` with `auth`, `place`, `trip`, and `shared` packages. Each feature will own its entities and repositories when implemented; cross-feature calls will use application interfaces.
- Use server-side sessions with a secure HttpOnly cookie, CSRF protection, and restricted CORS when authentication is implemented in BE-102. No default account or password is added here. Token-based mobile authentication remains a later decision.
- Defer PostgreSQL/PostGIS, Flyway, and Hibernate validation to BE-002. Keep the context test independent of a database for BE-001.

## Verification

Run `bash scripts/quality_gate.sh` from the repository root and `./gradlew clean check` from `backend-java/` with JDK 21 available. The context test must start Spring Boot successfully.

## Sources

- [Spring Boot 3.5 system requirements](https://docs.spring.io/spring-boot/3.5/system-requirements.html)
- [Spring Boot Gradle plugin requirements](https://docs.spring.io/spring-boot/3.5/gradle-plugin/)
- [Gradle 8.14.6 release notes](https://docs.gradle.org/8.14.6/release-notes.html)
- [Gradle Java compatibility matrix](https://docs.gradle.org/current/userguide/compatibility.html)
