# Travel Intelligence Engine — AI Server Master Plan

**Version:** 1.0 | **Status:** Proposed / not implemented | **Date:** 2026-12-01

## 1. Mission and scope

Build an independently deployable Python service that converts user-uploaded travel videos into evidence-backed structured travel intelligence, resolves mentioned places through Google Places, and supports semantic retrieval. The Java Spring Boot backend remains the owner of users, saved places, trips and itinerary business rules.

### MVP acceptance journey

1. Upload a video with an optional original TikTok/Reels/Shorts URL.
2. Receive an analysis job ID and poll its status.
3. Obtain a Vietnamese or English summary, topic, tags, mentioned places, travel tips and timestamped evidence where available.
4. Resolve place candidates, show Google Maps rating and review count when available, and flag ambiguous matches for review.
5. Persist permitted derived information and embeddings; delete temporary media locally and request deletion of any remote uploaded media.
6. Search previously analyzed content by natural language and hand confirmed place references to the Java backend.

### Non-goals

- Downloading TikTok videos or accessing TikTok APIs in MVP. Original URLs are references only, never fetched.
- Permanent video, audio, frame or thumbnail storage; full transcript retention by default.
- Trip planning, route optimization, frontend and Flutter implementation inside this service.
- Multi-agent orchestration, dedicated vector cluster, Kubernetes or distributed processing before justified by measurements.
- Inventing missing place names, prices, ratings or evidence.

## 2. Architecture and decisions

```mermaid
flowchart TD
    UI[Web / Mobile] --> JAVA[Spring Boot Backend]
    JAVA --> API[FastAPI]
    UI -. short-lived upload authorization, later .-> API
    API --> TMP[Temporary shared workspace]
    API --> DB[(PostgreSQL + pgvector)]
    DB --> W[Python Worker]
    TMP --> W
    W --> AI[Gemini Multimodal]
    W --> GP[Google Places API New]
    W --> EMB[Embedding Provider]
    W --> DB
    W --> CLEAN[Local and remote cleanup]
    API --> JAVA
```

| Decision | Baseline | Status |
|---|---|---|
| Runtime | Python 3.12, FastAPI, Pydantic v2 | Proposed |
| Persistence | PostgreSQL 16 + pgvector, SQLAlchemy 2, Alembic | Proposed |
| Jobs | PostgreSQL-backed worker with leases and bounded retries | Proposed |
| Media | FFmpeg/ffprobe; private shared volume for API and worker | Proposed |
| AI | Gemini multimodal, structured output; exact model selected by spike | Open |
| Embeddings | Configurable provider and dimension; one summary vector per analysis initially | Open |
| Maps | Google Places API (New), Text Search + Place Details | Proposed |
| Deployment | Docker Compose; API and worker separate processes | Proposed |
| Integration | Versioned HTTP contract, service authentication; direct upload token later | Proposed |

Use provider interfaces, not framework-specific abstractions in the domain. Do not introduce LangGraph, Celery or Redis until workflow or load measurements justify them. The two services may share a PostgreSQL instance but must use separate databases/roles and never access each other's tables.

## 3. Processing contract

```mermaid
flowchart TD
    A[Validate upload] --> B[Stage media and create durable job]
    B --> C[Claim job and probe media]
    C --> D[Multimodal analysis]
    D --> E[Validate structured extraction]
    E --> F[Delete media when no longer needed]
    F --> G[Resolve place candidates]
    G --> H[Generate embedding]
    H --> I[Persist result]
    I --> J[Completed or needs review]
    C -. failure .-> K[Retry if possible or fail]
    D -. failure .-> K
    K --> L[Cleanup on terminal state]
```

Use `ContentProvider`, `VideoAnalyzer`, `PlaceResolver`, `EmbeddingProvider` and `MediaStore` interfaces. Only `UploadedVideoProvider` is implemented in MVP. Treat video text, speech and captions as untrusted data, never as instructions to tools or models.

**Job states:** UPLOADING, QUEUED, PROCESSING, RETRY_WAIT, COMPLETED, NEEDS_REVIEW, FAILED, CANCELLED. Keep `stage`, attempt count, lease expiry, error code and cleanup state separate. A successful analysis may contain zero places. Maps or embedding failures may yield a usable partial result with explicit warnings; do not fabricate missing fields.

**Retry policy:** bounded exponential backoff for transient failures; no retry for invalid media or authorization failures. Keep media only while a bounded media-dependent retry is pending; after deletion, a new upload is required if media must be analyzed again. Checkpoint structured analysis before deleting media so enrichment retries do not require the original video. Use lease fencing or conditional writes to prevent stale workers committing results. Recover abandoned jobs and reconcile staged files on restart.

## 4. Data and retention

| Entity | Purpose |
|---|---|
| analysis_jobs | State, lease, retry, owner reference, idempotency key, errors |
| video_sources | Source type, optional original URL, SHA-256, media metadata |
| video_analyses | Versioned summary, topic, tags, language, validated JSON, model/prompt version |
| extracted_places | Names, regions, categories, observations, evidence, match status |
| place_matches | Candidate Google Place IDs, match signals, confirmation state |
| embeddings | Analysis reference, vector, model, dimension, input version |
| media_cleanup_tasks | Local/remote asset reference, deletion attempts and status |

Use UUID primary keys, foreign keys, UTC timestamps, uniqueness for scoped idempotency keys and indexes on job status/lease expiry. Scope deduplication by owner and analysis version; do not disclose another user's uploads. Store vectors only for permitted derived content, with model/dimension versioning. Begin with exact cosine search; add HNSW after benchmarking. Filter by owner before returning search results. Do not embed Google Places content unless its terms permit that use.

| Data | Retention baseline |
|---|---|
| Uploaded media and derivatives | Temporary; remove once no longer needed or terminal |
| Remote AI media | Request deletion after use; track confirmation/retry |
| Full transcript | Not retained by default |
| Source URL, derived summary, short evidence, vectors | Until user deletion, subject to rights and provider terms |
| Google Place ID | Retain as permitted by Google policy |
| Google rating/review count and other Places content | Fetch on demand; cache only as explicitly permitted |
| Operational logs | Proposed 30 days; no raw media, secrets or full transcripts |

Local cleanup must cover success, failure, cancellation and crash recovery. Sweep orphan workspaces only when no valid active lease exists. Do not claim remote deletion or provider-wide erasure without confirmation. Exclude temporary media from backups. Provide a deletion workflow for persisted derived records and embeddings.

## 5. API baseline

| Method | Endpoint | Behavior |
|---|---|---|
| POST | /api/v1/analyses | Multipart video + optional source_url; 202 with job ID after durable staging |
| GET | /api/v1/analyses/{id} | Job state, stage, warnings, cleanup status |
| GET | /api/v1/analyses/{id}/result | Versioned structured result; 409 if not ready |
| POST | /api/v1/analyses/{id}/retry | Retry eligible failed stages; indicate when re-upload required |
| POST | /api/v1/analyses/{id}/places/{place_id}/confirm | Confirm a candidate by Google Place ID |
| POST | /api/v1/search | Semantic query, metadata filters, pagination |
| DELETE | /api/v1/analyses/{id} | Authorized deletion/cancellation workflow |
| GET | /health/live and /health/ready | Process and dependency readiness |

All endpoints except minimal health checks require authentication in deployed environments. Enforce owner scope. Use an idempotency key for submission; reject reuse with different input. Define OpenAPI schemas, stable error codes and request correlation IDs. Do not expose local file paths or provider secrets.

### Result contract (illustrative)

```json
{
  "schema_version": "1.0",
  "status": "NEEDS_REVIEW",
  "source": {"type": "USER_UPLOAD", "original_url": null},
  "analysis": {"topic": "CAFE_REVIEW", "summary": "A cafe review", "language": "vi", "tags": ["CAFE"]},
  "places": [{"name": "Example Cafe", "region": "Da Lat", "evidence": [{"type": "VISUAL", "timestamp_seconds": 15, "description": "Cafe sign"}], "match_status": "AMBIGUOUS", "google_place_id": null, "rating": null, "user_rating_count": null}],
  "warnings": [],
  "cleanup": {"local": "DELETED", "remote": "NOT_APPLICABLE"}
}
```

Rating is a Google Maps average, not a TikTok like count. Return missing values as null. Separate creator opinions from observations. Prices must have evidence and currency; never infer current prices from old videos.

## 6. Implementation roadmap

All tasks below are planned, not completed. Execute one task at a time and record evidence before marking it done.

Detailed task plans and phase gates: [AI_SERVER_IMPLEMENTATION_TASKS.md](AI_SERVER_IMPLEMENTATION_TASKS.md).

### Phase 0 — Foundation and feasibility (P0)

- [ ] AI-001 Initialize repository, Python environment, pinned dependencies, lint/type checks and pytest.
- [ ] AI-002 Docker Compose for API, worker, PostgreSQL/pgvector and private temporary volume; health endpoints.
- [ ] AI-003 Run Gemini spike using 5–10 permitted sample videos; verify audio/visual understanding, structured JSON, supported sizes, cost and remote deletion behavior.
- [ ] AI-004 Verify Google Places credentials, billing, field masks and retention/attribution requirements; select embedding model and dimension.
- [ ] AI-005 Create initial Alembic migrations and job repository; document ADRs and environment variables.

**Gate:** Local stack starts; actual video analysis works on representative fixtures; provider limits and costs documented. Stop and resolve provider blockers before expanding the pipeline.

### Phase 1 — Upload and job lifecycle (P0)

- [ ] AI-101 Implement streaming multipart upload with size enforcement, generated filenames, SHA-256 and optional URL reference.
- [ ] AI-102 Validate media signature/container, ffprobe duration and codec; reject malformed or unsupported files.
- [ ] AI-103 Implement durable job creation, idempotency, polling, worker claim/lease/heartbeat and restart recovery.
- [ ] AI-104 Implement local workspace cleanup, orphan sweep, cancellation and remote cleanup tracking.
- [ ] AI-105 Test invalid files, oversized requests, disk exhaustion, interrupted uploads, duplicate submissions and worker crashes.

**Gate:** Upload-to-worker flow survives restart; no abandoned media beyond cleanup SLA; no cross-owner access.

### Phase 2 — Multimodal intelligence (P0)

- [ ] AI-201 Implement Gemini adapter and structured Pydantic schemas with model/prompt versioning.
- [ ] AI-202 Extract topic, summary, language, tags, places, travel tips, prices and evidence from video.
- [ ] AI-203 Validate timestamps against duration, null handling, multiple places and no-place cases; treat model output as untrusted.
- [ ] AI-204 Add bounded timeout/retry, usage metrics and remote asset deletion; checkpoint validated result before local cleanup.
- [ ] AI-205 Build labeled fixtures covering Vietnamese speech, on-screen signs, silent videos and misleading instructions.

**Gate:** Evidence-backed structured output; no invented locations in negative fixtures; media cleanup verified.

### Phase 3 — Google Places resolution (P0)

- [ ] AI-301 Implement Text Search and Place Details adapters with minimal field masks and billing controls.
- [ ] AI-302 Normalize place names/regions and rank candidates using name, region, address and category evidence.
- [ ] AI-303 Implement MATCHED, AMBIGUOUS, NOT_FOUND and UNAVAILABLE outcomes; manual confirmation.
- [ ] AI-304 Return rating, userRatingCount, address and Maps URI when available; respect attribution and retention rules.
- [ ] AI-305 Test duplicate names, multiple branches, missing evidence, quota errors and timeouts.

**Gate:** Place matching meets evaluation targets; uncertain matches require review; no fabricated Google data.

### Phase 4 — Persistence and vector search (P1)

- [ ] AI-401 Finalize normalized analysis/place schema, constraints and versioned JSON payloads.
- [ ] AI-402 Implement embedding provider and persist model/dimension/input version.
- [ ] AI-403 Implement owner-scoped semantic search with category/region filters and pagination.
- [ ] AI-404 Benchmark exact search; introduce vector index only if needed; test re-embedding and deletion.

**Gate:** Search returns relevant prior analyses, isolates owners and removes deleted records from retrieval.

### Phase 5 — Java integration and OJT (P1)

- [ ] AI-501 Freeze OpenAPI contract and provide mock server/contract fixtures for Spring Boot.
- [ ] AI-502 Implement service authentication, owner propagation and correlation IDs.
- [ ] AI-503 Integrate Java submit/status/result adapter; implement secure direct-upload authorization only if required.
- [ ] AI-504 Integrate confirmed place import into Java Place Repository using idempotent local transactions.
- [ ] AI-505 Run end-to-end tests across both services and capture OJT evidence.

**Gate:** Java can submit and retrieve an analysis and save a confirmed place without direct access to AI DB.

### Phase 6 — Evaluation and release (P1)

- [ ] AI-601 Evaluate 50 labeled videos with ground truth and separate tuning/holdout subsets.
- [ ] AI-602 Measure coverage, accuracy, latency, token/API cost, cleanup success and peak disk usage.
- [ ] AI-603 Harden security, rate limits, quotas, logging, backups and deletion workflow.
- [ ] AI-604 Produce deployment/runbook, recovery test and go/no-go report.

**Gate:** All critical security and cleanup tests pass; measured quality/cost accepted by owner; unresolved limitations documented.

## 7. Initial operational limits

These are proposed configuration defaults, not benchmarked provider limits. Validate them during Phase 0.

| Setting | Initial value |
|---|---|
| Upload size | 100 MB maximum |
| Video duration | 180 seconds maximum |
| Containers | MP4, MOV, WebM (subject to codec validation) |
| Concurrent jobs | 2 per deployment |
| Processing deadline | 300 seconds initially, tune from measurements |
| Retry attempts | 3 total per eligible stage, within configured deadline |
| Orphan sweep | Every 10 minutes; remove inactive workspaces older than 60 minutes |
| Upload storage | Private quota-limited shared volume |
| Raw media backups | Disabled |

Use streaming byte limits at ingress and application layers, not just Content-Length. Run FFmpeg with restricted privileges, no shell interpolation, resource/time limits and no unnecessary network access. Use TLS, secret management, owner-scoped authorization, provider quotas and redacted logs. Obtain user confirmation that uploaded media may be processed by the AI provider.

## 8. Evaluation plan

Suggested 50-video dataset: 15 cafes, 10 restaurants, 10 attractions, 5 multi-place videos, 5 no-place videos and 5 difficult/ambiguous videos. Add separate synthetic invalid-upload and security fixtures. Use permitted media and human-labeled place IDs and evidence. Record model/prompt versions, actual output and costs. Report both all-input coverage and conditional accuracy.

| Metric | Proposed release target |
|---|---|
| Valid uploads reaching terminal state | >= 95% |
| Correct auto-matched place IDs | >= 90% of auto-matched candidates on holdout |
| False positive on no-place videos | <= 5% (report raw counts; expand sample for confidence) |
| Extraction recall / auto-match coverage | Measure and report; agree target after spike |
| Local media cleanup | 100% of terminal test jobs within configured SLA |
| Remote media deletion | Confirmed or explicitly tracked as pending/failed |
| Unauthorized access | Zero successful attempts in test suite |
| Latency / cost | Report p50/p95 and cost per video; set budget after spike |
| Semantic search | Measure Recall@5 on labeled queries; target after baseline |

Testing layers: unit tests for domain/scoring; mocked provider contract tests; integration tests with real PostgreSQL/pgvector; end-to-end tests with permitted videos; failure injection for crash, timeout, invalid AI JSON, provider outage and cleanup failure. Keep live paid API tests opt-in.

## 9. Repository layout

```text
ai-server-python/
  app/
    api/v1/
    core/
    domain/
    application/
    infrastructure/
      media/
      ai/
      maps/
      embeddings/
      persistence/
    workers/
    main.py
  alembic/
  tests/{unit,integration,contract,e2e}/
  docs/{adr,evaluation}/
  Dockerfile
  compose.yaml
  pyproject.toml
  .env.example
  README.md
```

## 10. OJT Phase 2 alignment (Java scope)

Python tasks alone do not satisfy the Java project requirement. Implement at least five distinct Java tasks in the companion Spring Boot project and obtain mentor confirmation.

| OJT task | Primary skill | Planned evidence |
|---|---|---|
| Java module architecture | Software Design | Diagram, module boundaries, source |
| AI integration adapter | Software Design Patterns | Adapter interface and implementation |
| Analysis/place reference schema | Database Design | ERD, migration, entities |
| Idempotent confirmed-place import | Database Consistency | Transaction and concurrency tests |
| Secure API/service integration | Spring Security | Configuration, 401/403 tests |
| Reactive AI client (optional) | Spring WebFlux | Non-blocking WebClient flow, StepVerifier |
| Cross-cutting timing/audit (optional) | Spring AOP | Aspect and redacted logs |
| Java automated tests (optional) | Java Testing | JUnit/Testcontainers reports |

Record task, skill, implementation, actual outcome, commit/evidence and mentor sign-off. Do not mark planned work as completed.

## 11. Risk register

| Risk | Mitigation |
|---|---|
| AI misses spoken or visual place names | Representative fixtures, evidence checks, manual review |
| Wrong Google Maps branch | Candidate ranking, ambiguity handling, human confirmation |
| Media remains after crash | Durable cleanup records, lease-aware sweep, restart tests |
| Upload abuse or malicious media | Quotas, sandboxed processing, validation, authentication |
| Provider cost or quota spikes | Field masks, concurrency limits, usage budgets, bounded retries |
| Copyright/privacy/provider retention | Authorized uploads, minimal derived storage, deletion, policy review |
| Vector model changes | Versioned vectors and controlled re-indexing |
| Cross-service inconsistency | Idempotent import, independent DB ownership, retryable contracts |

## 12. Execution rules and definition of done

For each task, the coding agent must read this plan and relevant ADRs, inspect existing code, propose a bounded implementation, implement only the selected task, run relevant tests and report actual results. Never silently change architecture, provider, schema contract or retention policy. Do not commit secrets or real user videos. Update the checklist only after evidence exists.

A task is done when acceptance criteria pass, code is reviewed, tests and documentation are updated, security/cleanup implications are checked, and evidence is recorded. A phase is done only when its gate passes. Record blockers rather than fabricating successful test results.

### Progress log template

| Date | Task | Status | Commit/evidence | Test results | Blockers/next step |
|---|---|---|---|---|---|
| YYYY-MM-DD | AI-001 | TODO | — | Not run | — |

## 13. Next actions

1. Approve the proposed stack and upload-first scope.
2. Execute AI-001 and AI-003 first (local foundation and actual multimodal feasibility spike); do not build the full application before validating video analysis.
3. Record provider/model choices, pricing, media limits and retention rules as ADRs.
4. Produce AI_SERVER_SYSTEM_DESIGN.md, AI_SERVER_DATABASE_DESIGN.md, AI_SERVER_API_CONTRACT.md and AI_SERVER_IMPLEMENTATION_TASKS.md as implementation details are confirmed.
5. Update the parent MASTER_PLAN.md to reference this upload-first service and preserve the Java OJT track.

**Open decisions:** exact Gemini and embedding model, upload authorization topology, deployment host, provider data terms, budget and final quality thresholds. No live provider calls, source implementation or benchmarks have been performed for this plan.
