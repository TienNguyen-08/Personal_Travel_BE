# AI Server — Implementation Task Plans

**Status:** Planned. Source of truth for scope, architecture and gates: [AI_SERVER_MASTER_PLAN.md](AI_SERVER_MASTER_PLAN.md). No task is marked complete by this document.

Execute one AI-xxx task at a time. Before each task, read the master plan, applicable ADRs and existing code. Record actual commands, results, commit and blockers in the progress log. Do not change provider, schema contract or retention policy silently. Live provider tests require permitted fixtures and an explicit cost budget.

| Phase | Plan | Exit gate |
|---|---|---|
| 0 — Foundation and feasibility | [Phase 0](ai-server-phases/PHASE_0_FOUNDATION.md) | Local stack works; real video spike and provider constraints documented |
| 1 — Upload and job lifecycle | [Phase 1](ai-server-phases/PHASE_1_UPLOAD_JOBS.md) | Restart-safe upload and worker flow; cleanup and ownership proven |
| 2 — Multimodal intelligence | [Phase 2](ai-server-phases/PHASE_2_MULTIMODAL.md) | Evidence-backed extraction and verified media cleanup |
| 3 — Google Places resolution | [Phase 3](ai-server-phases/PHASE_3_PLACES.md) | Candidate quality measured; ambiguity reviewed; no invented Maps data |
| 4 — Persistence and vector search | [Phase 4](ai-server-phases/PHASE_4_SEARCH.md) | Relevant owner-scoped retrieval and deletion |
| 5 — Java integration and OJT | [Phase 5](ai-server-phases/PHASE_5_INTEGRATION.md) | Cross-service submission, result and confirmed-place import |
| 6 — Evaluation and release | [Phase 6](ai-server-phases/PHASE_6_RELEASE.md) | Security, cleanup and quality gates with go/no-go evidence |

## Cross-phase rules

- Dependencies in each plan are minimum prerequisites. A phase gate must pass before declaring that phase complete; a documented spike may run early without implying completion.
- Every endpoint except minimal health checks requires deployed authentication and owner scope. Each database belongs to one service, even if the PostgreSQL instance is shared.
- Media, transcript and provider data handling follow the master plan's retention baseline. Delete local temporary media after media-dependent work; track remote deletion until confirmed or explicitly failed.
- A partial result is allowed only with explicit warnings and null missing fields. Job state, processing stage and cleanup state remain separate.
- Task completion evidence: implementation reference, relevant test output, contract/docs update, security and cleanup review, and reviewer approval. Record failures truthfully.

## Progress log

| Date | Task | Status | Commit / evidence | Tests and results | Blocker / next action |
|---|---|---|---|---|---|
| — | — | TODO | — | Not run | Start AI-001 and AI-003 |
