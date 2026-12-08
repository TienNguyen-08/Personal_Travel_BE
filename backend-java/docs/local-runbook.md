# Local backend runbook

This runbook covers the service that exists after BE-005: Spring Boot health, PostgreSQL 16/PostGIS, Flyway V1, and Hibernate validation. Auth, place, and trip endpoints are planned work.

## Prerequisites

- JDK 21 available to Gradle (`java -version` or `JAVA_HOME`).
- Docker daemon running and Docker Compose available. On Apple Silicon, the pinned PostGIS image uses amd64 emulation.
- Python 3 for the repository setup check; `openssl` for a local random database password.
- Free host ports 8080 and 5432, or set `DB_PORT` in the ignored `.env` to another free port.

## Start from a checkout

From the repository root:

```sh
cd backend-java
cp .env.example .env
chmod 600 .env
printf 'DB_PASSWORD=%s\n' "$(openssl rand -hex 24)" >> .env
docker compose up -d --wait db
set -a
. ./.env
set +a
./gradlew bootRun --args='--spring.profiles.active=local'
```

The shell export makes the same `DB_*` values available to Spring Boot; Compose reads `.env` itself. Leave the Gradle process running and, in another shell, run `curl -f http://localhost:8080/actuator/health`. A healthy response confirms startup. Flyway applies V1 on a new database and Hibernate validates the schema. The `.env` file is ignored by Git and contains a generated local secret. Do not paste it into issue reports.

## Verify and stop

From the repository root, with Docker running:

```sh
bash scripts/quality_gate.sh
```

This checks repository metadata and runs `./gradlew clean check`, including the Testcontainers PostGIS test and JaCoCo report. To test a **fresh disposable** Compose database independently, run `bash backend-java/scripts/check_fresh_db.sh`; it creates and removes its own container and volume.

Stop `bootRun` with Ctrl-C. From `backend-java`, run `docker compose down` to stop the local database while retaining its named volume. `docker compose down -v` deletes that local database volume; use it only when resetting disposable local data. If a local database was initialized with a different password, reuse its original `.env` or deliberately reset its volume.

## Current boundaries and troubleshooting

The `test` profile excludes database autoconfiguration for a Docker-independent context test. The `local` profile requires `DB_NAME`, `DB_USER`, and `DB_PASSWORD`; `DB_HOST` defaults to `localhost`, and `DB_PORT` defaults to 5432. Do not run the service without the `local` profile expecting a database-backed API. A failed Compose health check usually means Docker is unavailable, the port is occupied, or `.env` is missing a required value. A failed local app connection usually means the shell has not exported the `.env` values or the database volume has credentials from an older `.env`.
