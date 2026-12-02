# Repository instructions

## Project scope

This repository currently contains plans, not an implemented service. The active implementation target is the standalone Java backend described in [docs/BE_JAVA_MASTER_PLAN.md](docs/BE_JAVA_MASTER_PLAN.md). Use [docs/BE_JAVA_IMPLEMENTATION_TASKS.md](docs/BE_JAVA_IMPLEMENTATION_TASKS.md) for dependency order and [docs/PROJECT_CONTEXT.md](docs/PROJECT_CONTEXT.md) for the concise project map. The AI server plans are future, separate work; do not introduce AI dependencies into the Java MVP.

## Before changing a BE task

1. Read the task and its phase gate in the master plan, plus relevant ADRs when they exist.
2. Check task state with `python3 scripts/task_state.py show BE-NNN` and identify affected files, ownership rules, and acceptance tests.
3. Keep one BE task per change unless a dependency forces a small shared change. Record any decision that changes the baseline in an ADR.
4. Use the relevant repository skill under `.agents/skills/` when the task matches it.

## Implementation rules

- Java MVP: Java 21, Spring Boot 3.x, Gradle Wrapper, PostgreSQL 16/PostGIS, Flyway, package-by-feature modular monolith. Choose and record exact compatible versions during BE-001.
- Module repositories and entities remain private to their module. Cross-module calls use application interfaces. Controllers exchange DTOs. Application services own transactions.
- Every resource query is owner-scoped. All itinerary writes use one revision protocol. Preserve manual place creation without external APIs.
- Do not add a default password, committed secrets, speculative AI endpoints, Redis, Kafka, or a vector database to the Java MVP.
- Do not claim a BE task, OJT skill, benchmark, test, commit, or mentor approval without actual evidence.

## Verification and state

Run `bash scripts/quality_gate.sh` for the repository checks. Once `backend-java/gradlew` exists, this also runs `./gradlew clean check`. Add focused tests for changed behavior and report the command and outcome. Mark a task complete only after acceptance criteria pass and a commit exists; `task_state.py done` records that evidence. The master plan checklist is updated by that command.

## Collaboration

Use [docs/AGENT_WORKFLOWS.md](docs/AGENT_WORKFLOWS.md) for feature, bug, refactor, review, worktree, and handoff procedures. Delegate only independent tasks when the user or current instructions authorize parallel agents. Give each agent a separate worktree and file ownership; the coordinator verifies and integrates results. Do not automatically merge, push, deploy, or publish.
