---
name: refactoring
description: Restructure Java backend code while preserving observable behavior, schema, and public API contracts.
---

# Refactoring

Follow `docs/AGENT_WORKFLOWS.md`. State the structural goal and contracts to preserve. Keep feature module ownership and application interfaces intact; simplify code without adding speculative abstractions. Use characterization or contract tests where behavior is subtle, then run the applicable tests and quality gate. Review the diff for unintended migrations, API response changes, permission changes, and coupling. Record any intentional behavior change as a feature or bug fix rather than hiding it in the refactor.
