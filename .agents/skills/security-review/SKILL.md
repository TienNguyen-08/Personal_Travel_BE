---
name: security-review
description: Audit Java backend authentication, authorization, data exposure, secrets, and deployment settings when security review is requested or a security task is active.
---

# Security review

Trace each protected route through authentication to owner-scoped data access. Check session cookie flags, CSRF, CORS allowlist, password hashing/bootstrap, resource ID enumeration, logging redaction, Actuator exposure, and secret handling against `docs/BE_JAVA_MASTER_PLAN.md`. Validate important findings with a focused test or reproducible request where possible. Report severity, affected path, exploit precondition, and a concrete fix. Do not broaden a routine feature task into a full audit unless the task warrants it; do not claim a security pass without running the relevant checks.
