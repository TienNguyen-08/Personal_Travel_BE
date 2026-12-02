---
name: system-design
description: Design or revise Java backend module boundaries, API contracts, transactions, and concurrency behavior for a BE task.
---

# System design

Use the package-by-feature modular monolith in `docs/BE_JAVA_MASTER_PLAN.md` as the baseline. Map the request to modules, their owned entities/repositories, and application interfaces for cross-module calls. Put transaction boundaries in application services and DTO mapping at API boundaries. For itinerary writes, describe the shared trip revision protocol, locking, rollback, and 409 response. For a new architectural choice, write an ADR with decision, alternatives considered, consequences, and verification; keep speculative abstractions out. Validate the design against the task's phase gate before implementation.
