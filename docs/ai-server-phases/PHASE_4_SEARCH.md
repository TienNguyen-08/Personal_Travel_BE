# Phase 4 — Persistence and vector search (P1)

**Goal:** Persist permitted derived intelligence and retrieve it by owner-scoped semantic search. **Entry:** Phase 2 checkpoint and Phase 3 outcome contracts; embedding ADR. **Exit:** search relevance measured, owners isolated and deleted analyses absent from retrieval. All items remain TODO.

## AI-401 — Final analysis schema

- **Depends on:** AI-005/203/303. **Deliver:** migrations for versioned analyses, extracted places, matches and constraints.
- **Steps:** model UUID FKs, UTC timestamps, source/version ownership, evidence JSON schema, uniqueness and indexes; keep job status and result/cleanup status distinct; backfill or migrate existing checkpoint rows safely; define deletion cascade and retention boundaries.
- **Accept:** migration works on empty and seeded DB; invalid FK/version/owner combinations fail; rollback path documented. **Tests:** migration and repository integration tests.

## AI-402 — Embedding provider

- **Depends on:** AI-004/401. **Deliver:** `EmbeddingProvider` port and one summary vector per analysis with model, dimension and input version.
- **Steps:** create embedding input from permitted derived summary/tags only; exclude Google Places content unless approved; validate dimension and finite values; make retry/idempotent upsert and model-change re-embedding job; warn on provider failure while preserving usable analysis.
- **Accept:** wrong dimension rejected; repeated run does not duplicate vectors; vectors identify input/model version. **Tests:** mocked provider, DB vector and failure cases.

## AI-403 — Owner-scoped search API

- **Depends on:** AI-402. **Deliver:** `POST /api/v1/search` with natural-language query, category/region filters and stable pagination.
- **Steps:** authenticate and bind owner before vector query; embed query with compatible model; use exact cosine search initially; define tie-break ordering, pagination token/offset behavior, result shape and no-vector fallback/warning; redact query in logs.
- **Accept:** another owner's rows never appear, including with filters/pagination; empty and malformed queries yield stable errors; results link to accessible analyses. **Tests:** multi-owner PostgreSQL/pgvector integration tests.

## AI-404 — Search benchmark, re-embedding and deletion

- **Depends on:** AI-403. **Deliver:** exact-search latency/Recall@5 baseline, index decision and deletion test.
- **Steps:** run labeled queries at representative corpus sizes; record query plan and p50/p95; add HNSW only if measured need and document build/recall tradeoff; re-embed with dual-version migration/atomic cutover; ensure analysis deletion removes vectors and search references.
- **Accept:** chosen query plan fits agreed latency target; re-embedding does not mix dimensions; deleted content is absent immediately after committed deletion. **Evidence:** benchmark dataset, query plans and deletion results.

## Phase gate

Review actual relevance, latency, model/dimension compatibility and permitted input content. Set release search threshold from measured baseline.
