# Agent workflows

The [master plan](BE_JAVA_MASTER_PLAN.md) defines BE task acceptance. `python3 scripts/task_state.py list` shows live status; `.agent-state/tasks.json` stores progress. Run `python3 scripts/task_state.py --help` for commands. `start` records active work, `block` requires a reason, and `done` requires a real commit, test command, result, and evidence path. `done` also checks the task box in the master plan. Never mark a task done based only on generated code.

## Feature development

1. Select the next dependency-ready BE task. Read its acceptance gate and relevant architecture/ADR documents. Use the requirement-analysis and system-design skills when a contract or design decision is open.
2. State the behavior, affected modules, ownership and concurrency constraints, and tests before editing. Record a new ADR for a baseline decision.
3. Implement the smallest complete vertical slice. Add unit tests for domain rules and integration tests for database, HTTP, security, or concurrency behavior that needs the real boundary.
4. Run the quality gate and task-specific tests. Review the diff for scope and secrets. Commit, record evidence, then mark the task done.

## Bug fixing

1. Record the observed behavior and expected behavior, with a reproducible case. Check whether the issue violates a master-plan rule or a later agreed contract.
2. Add a focused regression test at the boundary where the bug appears. Trace the cause across controller, application service, domain, and persistence as needed.
3. Fix the cause without changing unrelated behavior. Run the regression test and quality gate, review the diff, and record the result. Link any affected BE task; a bug fix alone does not automatically complete it.

## Refactoring

1. State the structural change and the behavior that must remain stable. Identify module boundaries and public API contracts before moving code.
2. Make incremental edits. Keep migrations and external contracts unchanged unless the task explicitly includes them.
3. Run relevant characterization or contract tests and the quality gate. Compare the API/schema diff and review for new coupling. Record a BE task only when its own acceptance gate is met.

## Parallel agents and worktrees

Use parallel agents only when authorized and the selected tasks have no unresolved dependency or shared-file conflict. The coordinator assigns one task, explicit file ownership, acceptance criteria, and a separate Git worktree to each agent. `codex --worktree -C .` or the VS Code worktree task can create an isolated Codex session after Git is initialized and has an initial commit. The agent reports changed files, tests, results, commit, and open issues. The coordinator reviews and integrates each branch serially, reruns the full gate, and updates task state. Avoid concurrent edits to `AGENTS.md`, shared migrations, build files, and `.agent-state/tasks.json`.

## Automated gates and CI/CD

`bash scripts/quality_gate.sh` validates agent files and task state. If `backend-java/gradlew` exists, it runs `./gradlew clean check`; a missing wrapper is reported as a skipped Java stage. The same command runs in GitHub Actions on pull requests and pushes. The workflow checks out source and installs JDK 21. It builds a Docker image only when a `backend-java/Dockerfile` exists; it does not push or deploy because no registry or deployment target has been selected. Add deployment only after a target, credentials, rollback process, and release gate are defined. A local pass is evidence for local tooling; a CI pass is evidence only after an actual GitHub run.
