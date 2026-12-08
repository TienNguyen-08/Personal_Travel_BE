# Personal Travel Planner — Java backend

The first Spring Boot service skeleton is in [backend-java](backend-java). [BE_JAVA_MASTER_PLAN.md](docs/BE_JAVA_MASTER_PLAN.md) defines the remaining work, and [PROJECT_CONTEXT.md](docs/PROJECT_CONTEXT.md) summarizes the architecture and next task.

## Run the backend

Install JDK 21, set `JAVA_HOME` to it, and start Docker Desktop or another Docker daemon. The checked-in Gradle Wrapper downloads Gradle 8.14.6 on first use. PostgreSQL 16 and PostGIS run in Docker; the application runs on the host.

```sh
cd backend-java
cp .env.example .env
# Set DB_PASSWORD in .env to a unique secret (for example, generate one with: openssl rand -hex 24).
docker compose up -d --wait db
set -a; . ./.env; set +a
./gradlew clean check
./gradlew bootRun --args='--spring.profiles.active=local'
```

The health check is at `http://localhost:8080/actuator/health`. The `local` profile reads `DB_NAME`, `DB_USER`, `DB_PASSWORD`, and optional `DB_HOST`/`DB_PORT`. The `.env` file is ignored by Git. Docker Compose reads it automatically; the shell export above makes the same values available to Spring Boot. Flyway runs on startup, and Hibernate uses `ddl-auto=validate`. Stop the database with `docker compose down` (this retains the named data volume).

Verify BE-002 against a new, disposable database and volume with `bash scripts/check_fresh_db.sh` from `backend-java/`. The script starts Compose on a random local port, checks migration version 1, PostGIS, and JPA validation, then removes its database. This requires a running Docker daemon and JDK 21. The normal `./gradlew clean check` also requires Docker: its Testcontainers test starts a disposable PostGIS database, applies Flyway, validates Hibernate, and runs spatial queries. JaCoCo HTML and XML reports are written under `backend-java/build/reports/jacoco/test/`.

## Commands

```sh
codex -C .
python3 scripts/task_state.py list
bash scripts/quality_gate.sh
```

In VS Code, run **Tasks: Run Task** and select a `Codex:` or `Quality gate` task from [.vscode/tasks.json](.vscode/tasks.json). The Codex CLI is already available in the current environment; install or add it to `PATH` on any other machine before using those tasks. The VS Code `code` shell command is optional.

The repository skills are in [.agents/skills](.agents/skills). [AGENT_WORKFLOWS.md](docs/AGENT_WORKFLOWS.md) explains task state, worktrees, quality gates, and CI. The GitHub Actions workflow runs on pushes and pull requests once changes are pushed to GitHub. It uses JDK 21, runs `bash scripts/quality_gate.sh`, and uploads test and coverage reports. A local pass does not establish a hosted CI result.
