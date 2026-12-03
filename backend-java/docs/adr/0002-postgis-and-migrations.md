# ADR 0002: Local PostGIS and migration baseline

Status: Accepted for BE-002 (2026-12-03)

## Context

BE-002 requires a reproducible PostgreSQL 16/PostGIS database, externalized credentials, Flyway migrations, and Hibernate schema validation. Domain tables belong to later tasks.

## Decision

- Use `postgis/postgis:16-3.7` in Docker Compose. The upstream image currently supports `amd64`; set `platform: linux/amd64` so Apple Silicon hosts can use Docker's emulation. The named volume persists local data between restarts.
- Bind PostgreSQL to `127.0.0.1` only. Read database name, user, password, and host port from an ignored `.env`; do not commit a usable password. The application `local` profile reads the same values from environment variables.
- Keep the BE-001 context test independent of Docker with a `test` profile. Run a separate database integration test against a fresh, disposable Compose project and volume for this task.
- Put schema changes in Flyway. Version 1 enables PostGIS idempotently because the image may already initialize the extension. Set Hibernate `ddl-auto=validate`; no entities or business tables are introduced by BE-002.

## Verification

Run `bash scripts/quality_gate.sh` from the repository root, then `bash scripts/check_fresh_db.sh` from `backend-java/`. The second command must report a successful Flyway version 1 migration, a working PostGIS function, and an open JPA entity manager factory configured for validation.

## Sources

- [PostGIS Docker image documentation](https://github.com/postgis/docker-postgis)
- [Spring Boot 3.5 database initialization documentation](https://docs.spring.io/spring-boot/3.5/how-to/data-initialization.html)
