# Project context

## Source of truth

- [Java backend master plan](BE_JAVA_MASTER_PLAN.md): product scope, architecture, API, data, BE task acceptance gates, and OJT evidence.
- [Java implementation order](BE_JAVA_IMPLEMENTATION_TASKS.md): dependencies and milestones.
- [AI server master plan](AI_SERVER_MASTER_PLAN.md): separate, deferred service. It must not become a Java MVP runtime dependency.
- [Agent workflows](AGENT_WORKFLOWS.md): how to perform and verify work.

## Product and boundaries

Build a standalone personal travel planning backend. MVP users can authenticate, create and search places manually, plan trips and ordered itineraries, detect schedule conflicts, and view trip statistics. The initial workspace is single-user, but records must be owner-scoped. Google Places and expenses are optional. Python/AI ingestion, video, embeddings, route optimization, and mobile clients are deferred.

The implementation uses Java 21, Spring Boot 3.5.16, Spring MVC, and Gradle Wrapper 8.14.6 per [ADR 0001](../backend-java/docs/adr/0001-foundation-baseline.md). PostgreSQL 16/PostGIS, Flyway, and Docker Compose are configured per [ADR 0002](../backend-java/docs/adr/0002-postgis-and-migrations.md). Testcontainers checks PostGIS migrations during `clean check`. [Session authentication](../backend-java/docs/adr/0003-session-authentication.md) is designed but remains for BE-101/102 to implement. Package by feature: `auth`, `place`, `trip`, optional `expense`, and `shared`. The [architecture and planned ERD](../backend-java/docs/architecture.md) define ownership and module contracts; business tables are not yet migrated.

## Critical invariants

- Require authentication and owner scope for protected reads and writes.
- Validate trip date range, day ownership, place ownership, and itinerary schedule in the trip timezone.
- Apply the same trip revision check to every itinerary mutation; stale writes return 409 and invalid writes roll back.
- Archive a place referenced by itinerary history rather than silently deleting that history.
- Use Flyway for schema changes and Hibernate `ddl-auto=validate`; PostGIS radius search uses meters.
- Do not expose JPA entities as API responses. Use RFC 9457 Problem Details for errors.

## Current state and next step

The BE-001 skeleton, BE-002 local database setup, and BE-004 Testcontainers/JaCoCo gate are complete. BE-005 documents the architecture, ownership, and local runbook. BE-030 is next in the foundation dependency order after BE-005 is verified and recorded. No hosted CI run or deployment has been verified.
