# Phase 0 — Foundation and feasibility (P0)

**Goal:** Prove the selected stack and paid-provider feasibility before building the full pipeline. **Entry:** master plan reviewed; repository location and permitted sample media identified. **Exit:** local stack starts, representative real video analysis succeeds, limits/costs/terms are recorded. All items remain TODO.

## AI-001 — Repository and quality baseline

- **Depends on:** none. **Deliver:** `ai-server-python/` layout from master plan, Python 3.12 project with pinned runtime/dev dependencies and lock strategy, README, `.env.example`, pytest, lint and type-check commands, CI job.
- **Steps:** create FastAPI app/worker entry points and domain/application/infrastructure packages; configure package imports, formatting, lint/type strictness and test discovery; add a minimal smoke test and reproducible setup commands. Keep secrets and video fixtures out of Git.
- **Accept:** fresh checkout installs using the documented command; lint, type check and smoke test pass; CI runs the same checks. **Evidence:** dependency lock, command output and CI run.

## AI-002 — Local deployment baseline

- **Depends on:** AI-001. **Deliver:** Dockerfile and Compose services for API, worker, PostgreSQL 16 with pgvector, private shared temporary volume and separate database role.
- **Steps:** add `/health/live` for process health and `/health/ready` for required dependency readiness; configure volume permissions, resource limits and environment injection; verify API and worker can access the same private workspace and database without exposing media publicly.
- **Accept:** `docker compose up` reaches healthy state from clean volume; stopping/restarting services preserves DB state; failed DB makes readiness fail. **Tests/evidence:** Compose smoke run, logs and health responses.

## AI-003 — Gemini multimodal spike

- **Depends on:** AI-001; sample rights and credentials. **Deliver:** opt-in spike script, 5–10 permitted short videos, measured results and ADR for model choice.
- **Steps:** test Vietnamese/English speech, visual text, silent and multi-place clips; request structured JSON; record upload method, supported formats/sizes, latency, token/media billing, failures and remote upload deletion behavior. Verify what deletion confirmation the API actually returns. Avoid logging raw content.
- **Accept:** at least one real video yields usable structured output; limits, cost per sample, failure modes and deletion semantics are written down. If infeasible, mark blocker and stop expansion. **Evidence:** redacted result samples, measurements, provider references and ADR.

## AI-004 — Maps and embedding feasibility

- **Depends on:** credentials, billing and policy review. **Deliver:** Places field-mask/attribution/retention decision and embedding model/dimension ADR.
- **Steps:** test Text Search and Place Details on permitted examples; record billed fields, quota/timeouts, Google Place ID handling and display attribution; test candidate embedding model on representative summaries; document dimension, normalization, model change strategy and whether third-party content can enter embeddings.
- **Accept:** account access works, required fields are obtainable, retention constraints are documented, one embedding baseline is selected. **Evidence:** redacted request/response, cost and policy notes.

## AI-005 — Initial data and job repository

- **Depends on:** AI-001/002; model decisions from AI-003/004 where relevant. **Deliver:** Alembic initial migration, SQLAlchemy models/repository, env documentation and ADRs.
- **Steps:** create UUID/UTC job, source and cleanup tables with owner-scoped idempotency uniqueness, status/lease indexes and FK constraints; add migration upgrade/downgrade and transactional repository methods; reserve versioned fields for later analyses and vectors without assuming unknown dimensions.
- **Accept:** clean DB migrates and rolls back in test; duplicate scoped idempotency is rejected; job/lease queries use indexes. **Evidence:** migration tests, schema dump/EXPLAIN and ADR links.

## Phase gate

Run from a clean checkout; record exact versions, commands, successful real sample result, provider costs/limits and open decisions. Proceed only when video feasibility and deletion behavior are understood. Never label a proposed default as a verified provider limit.
