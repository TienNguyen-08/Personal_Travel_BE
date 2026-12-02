# Personal Travel Planner — agent workspace

The Java backend is planned in [BE_JAVA_MASTER_PLAN.md](docs/BE_JAVA_MASTER_PLAN.md). No application code exists yet. [PROJECT_CONTEXT.md](docs/PROJECT_CONTEXT.md) summarizes scope, architecture, decisions, and the next implementation task.

## Commands

```sh
codex -C .
python3 scripts/task_state.py list
bash scripts/quality_gate.sh
```

In VS Code, run **Tasks: Run Task** and select a `Codex:` or `Quality gate` task from [.vscode/tasks.json](.vscode/tasks.json). The Codex CLI is already available in the current environment; install or add it to `PATH` on any other machine before using those tasks. The VS Code `code` shell command is optional.

The repository skills are in [.agents/skills](.agents/skills). [AGENT_WORKFLOWS.md](docs/AGENT_WORKFLOWS.md) explains task state, worktrees, quality gates, and CI. Worktree execution requires at least one Git commit. The GitHub Actions workflow becomes active after this folder is hosted on GitHub; the Java build stage runs when `backend-java/gradlew` is added.
