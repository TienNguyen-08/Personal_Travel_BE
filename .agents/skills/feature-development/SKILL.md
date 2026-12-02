---
name: feature-development
description: Execute an assigned Java backend feature task from acceptance criteria through implementation, tests, review, and evidence.
---

# Feature development

Follow the feature workflow in `docs/AGENT_WORKFLOWS.md`. Select a dependency-ready BE task and read its phase gate. Make the behavior and affected files explicit before editing. Use requirement, design, development, database, and testing skills only when their specific concerns apply. Implement a complete scoped slice, run `bash scripts/quality_gate.sh` and relevant tests, review the diff, and report evidence. `task_state.py done` requires an existing commit and evidence file; leave the task in progress if those are unavailable.
