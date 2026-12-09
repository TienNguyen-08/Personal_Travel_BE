#!/usr/bin/env python3
"""Validate repository agent configuration without third-party dependencies."""

import json
import re
import sys
from pathlib import Path

from task_review import validate_review

ROOT = Path(__file__).resolve().parents[1]
PLAN = ROOT / "docs/BE_JAVA_MASTER_PLAN.md"
SKILLS = ROOT / ".agents/skills"
TASKS = re.findall(r"^- \[([ x])\] (BE-\d{3}) ", PLAN.read_text(), re.MULTILINE)
ERRORS = []

for path in (ROOT / "AGENTS.md", ROOT / "docs/PROJECT_CONTEXT.md", ROOT / "docs/AGENT_WORKFLOWS.md", ROOT / ".vscode/tasks.json", ROOT / ".github/workflows/quality.yml"):
    if not path.is_file():
        ERRORS.append(f"Missing {path.relative_to(ROOT)}")

if len(TASKS) != 39 or len({task for _, task in TASKS}) != len(TASKS):
    ERRORS.append(f"Expected 39 unique BE tasks, found {len(TASKS)}")

state = json.loads((ROOT / ".agent-state/tasks.json").read_text())
if not isinstance(state, dict):
    ERRORS.append("Task state must be a JSON object")
else:
    for task_id, entry in state.items():
        if task_id not in {task for _, task in TASKS}:
            ERRORS.append(f"Unknown task in state: {task_id}")
        if entry.get("status") not in {"todo", "in_progress", "blocked", "done"}:
            ERRORS.append(f"Invalid status for {task_id}")
        if entry.get("status") == "done" and not all(entry.get(field) for field in ("commit", "tests", "result", "evidence")):
            ERRORS.append(f"Missing completion evidence for {task_id}")
        if entry.get("status") == "done":
            ERRORS.extend(validate_review(ROOT, task_id))

for checked, task_id in TASKS:
    if (checked == "x") != (state.get(task_id, {}).get("status") == "done"):
        ERRORS.append(f"Checklist and task state disagree: {task_id}")

config = json.loads((ROOT / ".vscode/tasks.json").read_text())
if config.get("version") != "2.0.0" or not config.get("tasks"):
    ERRORS.append("VS Code tasks configuration is incomplete")

expected = {
    "requirement-analysis", "system-design", "spring-boot-development", "database-design",
    "unit-testing", "integration-testing", "code-review", "security-review",
    "feature-development", "bug-fixing", "refactoring",
}
actual = {p.name for p in SKILLS.iterdir() if p.is_dir()} if SKILLS.exists() else set()
if actual != expected:
    ERRORS.append(f"Skill folders differ: missing={sorted(expected - actual)}, extra={sorted(actual - expected)}")
for name in actual:
    path = SKILLS / name / "SKILL.md"
    if not path.is_file():
        ERRORS.append(f"Missing {path.relative_to(ROOT)}")
        continue
    content = path.read_text()
    if not re.match(r"^---\nname: " + re.escape(name) + r"\ndescription: .+\n---\n", content):
        ERRORS.append(f"Invalid skill frontmatter: {name}")
    if "TODO" in content or "[INSERT" in content:
        ERRORS.append(f"Unfinished skill placeholder: {name}")

if ERRORS:
    for error in ERRORS:
        print(f"FAIL: {error}", file=sys.stderr)
    sys.exit(1)
print(f"Agent setup valid: {len(TASKS)} BE tasks, {len(actual)} skills, {len(config['tasks'])} VS Code tasks")
