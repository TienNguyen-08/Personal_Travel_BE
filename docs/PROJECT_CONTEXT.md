# Project context

## Source of truth

- [Java backend master plan](BE_JAVA_MASTER_PLAN.md): product scope, architecture, API, data, BE task acceptance gates, and OJT evidence.
- [Java implementation order](BE_JAVA_IMPLEMENTATION_TASKS.md): dependencies and milestones.
- [AI server master plan](AI_SERVER_MASTER_PLAN.md): separate, deferred service. It must not become a Java MVP runtime dependency.
- [Agent workflows](AGENT_WORKFLOWS.md): how to perform and verify work.

## Product and boundaries

Build a standalone personal travel planning backend. MVP users can authenticate, create and search places manually, plan trips and ordered itineraries, detect schedule conflicts, and view trip statistics. The initial workspace is single-user, but records must be owner-scoped. Google Places and expenses are optional. Python/AI ingestion, video, embeddings, route optimization, and mobile clients are deferred.

The planned implementation is Java 21, Spring Boot 3.x, Spring MVC, Spring Security session authentication, Gradle Wrapper, PostgreSQL 16/PostGIS, Flyway, JUnit 5, Testcontainers, Docker Compose, and GitHub Actions. Exact Spring Boot/Gradle versions are open until BE-001 records a compatible choice. Package by feature: `auth`, `place`, `trip`, optional `expense`, and `shared`. Each module owns its entities and persistence; other modules use application interfaces.

## Critical invariants

- Require authentication and owner scope for protected reads and writes.
- Validate trip date range, day ownership, place ownership, and itinerary schedule in the trip timezone.
- Apply the same trip revision check to every itinerary mutation; stale writes return 409 and invalid writes roll back.
- Archive a place referenced by itinerary history rather than silently deleting that history.
- Use Flyway for schema changes and Hibernate `ddl-auto=validate`; PostGIS radius search uses meters.
- Do not expose JPA entities as API responses. Use RFC 9457 Problem Details for errors.

## Current state and next step

As of 2026-12-02, this repository contains plans, agent tooling, and local Git only. There is no `backend-java/`, Gradle Wrapper, CI run, or deployed service. BE-001 is the first implementation task: choose exact versions in an ADR, create the Spring Boot skeleton, and pass a clean context build. BE-002 follows with PostGIS/Flyway. No BE task is complete.
