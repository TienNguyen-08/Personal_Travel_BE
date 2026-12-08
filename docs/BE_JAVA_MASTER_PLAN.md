# Personal Travel Planner — Java Backend Master Plan

Version: 1.1 | Status: Implementation in progress | Task state: `python3 scripts/task_state.py list`

## 1. Objective and scope
Build an independently usable Java backend for personal travel planning and produce verifiable Phase 2 OJT evidence. Python Travel Intelligence Engine is deferred; no Python service, video upload, embeddings or AI credentials are required to run the MVP. Manual place creation is the primary ingestion path. Single-user workspace initially, with owner-scoped records to support future expansion.

MVP: authentication, place repository, spatial search, trips, trip days, ordered itinerary items, concurrency protection, automated tests, SOLID module design, practical design patterns, Java SE itinerary validation and statistics, and local deployment. Google Places enrichment and expense tracking are optional enhancements. Route optimization, offline sync, AI ingestion and mobile clients are deferred.

## 2. Technology baseline
Java 21 LTS, Spring Boot 3.x (select a supported compatible release at kickoff), Gradle Wrapper, Spring MVC, Spring Data JPA/Hibernate, PostgreSQL 16 + PostGIS, Flyway, Spring Security, Bean Validation, OpenAPI, Actuator, SLF4J/Logback, JUnit 5, Mockito, Testcontainers, JaCoCo, Docker Compose and GitHub Actions. WebClient is optional for external integrations; do not mix blocking JPA into a reactive event loop. SonarQube is optional if infrastructure is available. No Redis, Kafka or vector database in Java MVP.

## 3. Architecture
```mermaid
flowchart LR
  Client --> REST[Spring MVC REST API]
  REST --> Security[Spring Security]
  Security --> Auth
  Security --> Place
  Security --> Trip
  Trip --> Place
  Security --> Expense[Expense - optional]
  Expense --> Trip
  Auth --> DB[(PostgreSQL + PostGIS)]
  Place --> DB
  Trip --> DB
  Expense --> DB
  Place --> Maps[Map provider - optional]
  Place -. future .-> AI[Python AI service]
```

Use package-by-feature modular monolith. Each module owns its entities and repositories. Cross-module access through application interfaces, not another module's repository. Transactions belong in application services. Controllers use request/response DTOs; never expose JPA entities. Prefer simple composition over speculative abstractions.

```text
backend-java/
  src/main/java/com/travelplanner/
    auth/{api,application,domain,infrastructure}/
    place/{api,application,domain,infrastructure}/
    trip/{api,application,domain,infrastructure}/
    expense/                         # optional
    shared/{config,error,security,observability}/
  src/main/resources/db/migration/
  src/test/java/com/travelplanner/
  docs/{adr,ojt}/
  build.gradle
  settings.gradle
  compose.yaml
  Dockerfile
  .env.example
```

## 3.1 Mandatory SOLID, design patterns and Java SE requirements

| SOLID principle | Implementation rule | Verification |
|---|---|---|
| SRP | Separate place commands, search, mapping and validation when responsibilities differ | Focused unit tests and review |
| OCP | Extend supported search/sort behavior without modifying unrelated business logic | Add strategy and test existing behavior |
| LSP | Implementations honor documented result, error and ordering contracts | Shared contract tests |
| ISP | Expose focused read/write/search interfaces only where consumers need them | Dependency review |
| DIP | Application services depend on domain/application ports; infrastructure implements them | Constructor injection and architecture tests |

| Pattern | Scope | Task |
|---|---|---|
| Repository | JPA persistence boundary | BE-201, BE-301 |
| Strategy | Place sorting policies translated into database sort criteria | BE-032 |
| Specification | Composable dynamic filters with mandatory owner scope | BE-033 |
| Adapter | External map provider translation | BE-501, BE-034 (optional) |
| Builder | Complex immutable search criteria only if justified | BE-033 |
| State | Explicit enum transitions initially; polymorphic State only if complexity grows | BE-035 |
| Factory / Observer | Defer until provider selection or domain events require them | Future |

Java SE requirements: use collections and streams for bounded itinerary aggregation, records for immutable DTOs/value objects, generics for pagination, enums for category/status, Optional for appropriate lookup returns, domain exceptions for invalid operations, Comparator for bounded in-memory ordering, and java.time for schedule validation. Use BigDecimal and currency-aware totals in optional expenses. CompletableFuture and virtual threads are experiments only if measured I/O needs justify them; do not mix concurrency models unnecessarily.

Add GET /trips/{id}/statistics, GET /trips/{id}/itinerary/conflicts and PATCH /trips/{id}/status to the API contract. Status changes must enforce ownership and the trip revision protocol. Document permitted transitions and terminal-state edit rules before implementation. Statistics and conflicts are read-only and owner-scoped. Test schedule overlap using half-open intervals [start,end), valid positive durations and the trip timezone.

## 4. Domain and data design
```mermaid
erDiagram
  USERS ||--o{ PLACES : owns
  USERS ||--o{ TRIPS : owns
  PLACES ||--o{ PLACE_SOURCES : has
  TRIPS ||--o{ TRIP_DAYS : contains
  TRIP_DAYS ||--o{ TRIP_ITEMS : schedules
  PLACES ||--o{ TRIP_ITEMS : references
  TRIPS ||--o{ EXPENSES : records
```

| Entity | Essential fields / constraints |
|---|---|
| users | UUID, unique login, password hash, timestamps |
| places | UUID, owner_id, name, category, address, geography(Point,4326) nullable, notes, version, archived_at |
| place_sources | UUID, place_id, source_type, optional original_url; user-provided provenance |
| trips | UUID, owner_id, title, start_date, end_date, timezone, status, revision |
| trip_days | UUID, trip_id, local_date; unique(trip_id,local_date) |
| trip_items | UUID, trip_day_id, place_id, position, planned_start nullable, duration_minutes nullable, notes; unique(day,position) |
| expenses (optional) | UUID, trip_id, amount numeric, currency, category, incurred_at, note |

Rules: start_date <= end_date; days must belong to trip date range; reject date edits that would silently discard scheduled items; item place and trip must share owner; archive referenced places rather than silently deleting itinerary history. Store instants in UTC and itinerary dates/times in trip timezone. Use BigDecimal for money, never float. Index foreign keys, owner filters, and GiST on geography. Use ST_DWithin for radius in meters and validate coordinate bounds. Flyway owns schema; Hibernate ddl-auto=validate. Define database constraints and application validation together.

## 5. API baseline
All routes under /api/v1. JSON DTOs, pagination, validation and RFC 9457 Problem Details. Return 401 for missing credentials, 403 or consistent non-disclosing 404 for unauthorized resources, 409 for revision conflicts. Document all contracts in OpenAPI.

| Method | Route | Purpose |
|---|---|---|
| POST | /auth/login | Authenticate |
| POST | /auth/logout | End session |
| GET | /auth/me | Current user |
| POST/GET | /places | Create/list places |
| GET/PATCH/DELETE | /places/{id} | Read/update/archive |
| GET | /places/nearby | Radius search |
| POST/GET | /trips | Create/list trips |
| GET/PATCH/DELETE | /trips/{id} | Read/update/delete trip |
| GET | /trips/{id}/itinerary | Read itinerary with revision |
| POST | /trips/{id}/days/{dayId}/items | Add item |
| PATCH/DELETE | /trips/{id}/items/{itemId} | Edit/remove item |
| PUT | /trips/{id}/itinerary/order | Atomic reorder/move with expectedRevision |
| GET/POST | /trips/{id}/expenses | Optional expense list/create |
| GET | /places/provider-search | Optional map search |

Auth default proposal: server-side session with secure HttpOnly cookie, CSRF protection and restricted CORS; revisit token-based mobile authentication later. Bootstrap initial user through secure configuration; no default password or public registration required. Every resource query is owner-scoped.

## 6. Implementation roadmap
Total: 38 tasks (32 MVP, 6 optional). All are initially unchecked. New task IDs BE-030 through BE-038 are retained from the proposed skill expansion; execute by phase and dependencies, not numeric order.

Every task must produce code or documentation, tests where relevant, and a commit reference. Do not mark complete before acceptance criteria pass.

### Phase 0 — Foundation (6 tasks)
- [x] BE-001 Bootstrap Gradle/Spring Boot, Java toolchain, module packages. Gate: clean build and context test.
- [x] BE-002 Docker Compose PostgreSQL/PostGIS, profiles, secrets and Flyway. Gate: fresh DB migrates and Hibernate validates.
- [ ] BE-003 Standard API errors, validation, request ID, OpenAPI. Gate: invalid request has consistent error contract.
- [x] BE-004 CI build/test, JaCoCo report and Testcontainers setup. Gate: CI reproducible on clean checkout.
- [x] BE-005 ADRs, ERD, module boundary rules and local runbook. Gate: review architecture and ownership.

- [ ] BE-030 Apply SOLID to module architecture. Gate: dependency rules, focused services, constructor injection and architecture tests; document justified abstractions.

### Phase 1 — Authentication (4 tasks)
- [ ] BE-101 User schema, repository, secure bootstrap and password hashing.
- [ ] BE-102 Login/logout/me and session security, CSRF/CORS configuration.
- [ ] BE-103 Owner-scoped authorization conventions and service checks.
- [ ] BE-104 Security integration tests for unauthenticated, authorized and cross-owner requests.
Gate: no protected data accessible without valid credentials; no secrets in repository.

### Phase 2 — Place repository (8 tasks)
- [ ] BE-201 Place/source migrations, JPA mappings and repository.
- [ ] BE-202 Manual CRUD, category, notes, source URL and archive behavior.
- [ ] BE-203 Pagination, filtering and stable sort; Java SE mapping/validation utilities.
- [ ] BE-204 PostGIS radius search and GiST index; integration tests against real PostGIS.
- [ ] BE-205 Duplicate handling and owner isolation; document manual merge policy.
- [ ] BE-031 Define focused place read/search/write contracts where consumers differ; test substitutability and dependency inversion.
- [ ] BE-032 Implement place sorting strategy for supported sort modes; delegate paginated sorting to SQL, whitelist fields and add deterministic ID tie-breaker. Gate: sort and pagination tests.
- [ ] BE-033 Implement composable JPA Specifications for category, city/address and other stored filters. Gate: combined filters, empty filters and owner isolation tests. Rating filters remain optional until provider data is available and permitted.
Gate: user can create, search, update and archive places without external APIs.

### Phase 3 — Trips and itinerary (9 tasks)
- [ ] BE-301 Trip/day/item migrations, Hibernate mappings and constraints.
- [ ] BE-302 Trip CRUD and day generation in a single transaction.
- [ ] BE-303 Add/edit/remove itinerary items with ownership and date validation.
- [ ] BE-304 Atomic reorder and cross-day move using expectedRevision and parent row lock or equivalent optimistic concurrency strategy.
- [ ] BE-305 Trip date change and deletion rules; rollback and referential integrity tests.
- [ ] BE-306 Itinerary read DTO and query tuning to prevent N+1.
- [ ] BE-035 Implement trip lifecycle using enum and explicit transition rules (DRAFT, PLANNED, IN_PROGRESS, COMPLETED, CANCELLED). Gate: allowed/forbidden transitions tested; use full State Pattern only if behavior warrants it.
- [ ] BE-036 Implement trip statistics using Java SE collections, streams, records and grouping by day/category. Gate: empty trip and multi-day aggregation tests.
- [ ] BE-037 Implement schedule conflict detection using java.time, duration and half-open intervals; unscheduled items are excluded. Gate: overlap, adjacent intervals, invalid durations and timezone/date-boundary tests. Return warnings without silently modifying itinerary.
Gate: concurrent edits cannot silently overwrite each other; invalid moves leave data unchanged.

### Phase 4 — Quality and MVP release (5 tasks)
- [ ] BE-401 Spring AOP timing/logging annotation; redact secrets and payloads.
- [ ] BE-402 Unit and integration tests for core use cases; coverage report with meaningful assertions.
- [ ] BE-403 Performance profiling using EXPLAIN ANALYZE, query counts and reproducible seed data; report before/after.
- [ ] BE-404 Security review, Actuator exposure restrictions, backup/restore smoke test and Docker image.
- [ ] BE-405 End-to-end API smoke test, README, OJT evidence review and MVP release tag.
Gate: fresh deployment, all critical tests pass, restore verified, no AI dependency.

### Phase 5 — Optional enhancements (6 tasks)
- [ ] BE-501 Map provider interface and Google Places adapter; field masks, timeout, quota and policy review.
- [ ] BE-502 Provider candidate confirmation and place ID deduplication; never invent ratings.
- [ ] BE-503 Expense CRUD and totals grouped by currency; transaction and precision tests.
- [ ] BE-504 Optional reactive WebClient integration with StepVerifier; no blocking JPA on event loop.
- [ ] BE-034 Implement Map Provider Adapter contract tests and provider DTO translation; builds on BE-501, which owns the initial integration. Gate: mocked HTTP success, empty results, timeout and provider error mapping.
- [ ] BE-038 Implement expense calculation and budget summary with BigDecimal, explicit currency and rounding rules; builds on BE-503. Gate: precision, empty totals and mixed-currency tests; no implicit currency conversion.
Gate: enhancements do not break standalone manual workflows.

## 7. Transaction and concurrency design
For reorder, lock the trip row within a transaction, compare expectedRevision, validate all affected item IDs and ownership, update positions without transient unique-key collisions (two-stage temporary positions or deferred uniqueness), increment revision, commit. All itinerary mutations must participate in the same revision/locking protocol. Return 409 on stale revision. Never hold a database transaction open while calling external APIs. Test concurrent requests with independent transactions and verify rollback on invalid input.

## 8. OJT Phase 2 evidence plan
Minimum: five implemented tasks demonstrating five distinct Phase 1 skills, plus mentor confirmation. Target eleven primary skills within MVP. No task is claimed completed.

| OJT ID | Primary skill | Implementation | Evidence / expected result |
|---|---|---|---|
| OJT-01 | Software Design | BE-005 modular architecture | ADR, diagram, package boundaries |
| OJT-02 | Database Design | BE-201 / BE-301 | ERD, migration, constraints, schema tests |
| OJT-03 | Spring Security | BE-102 / BE-104 | Security config and 401/403/ownership tests |
| OJT-04 | Java Hibernate | BE-301 / BE-306 | Entity mappings, query counts, integration tests |
| OJT-05 | Database Consistency | BE-304 / BE-305 | Transaction code, stale revision and rollback tests |
| OJT-06 | Spring AOP | BE-401 | Aspect, annotation, redacted timing logs |
| OJT-07 | Java Testing | BE-402 | JUnit/Mockito/Testcontainers reports |
| OJT-08 | Performance Profiling | BE-403 | Dataset, EXPLAIN plans and measured before/after |

| OJT-09 | SOLID Principles | BE-030 / BE-031 | Dependency diagram, focused interfaces, architecture and contract tests |
| OJT-10 | Software Design Patterns | BE-032 / BE-033 | Strategy and Specification diagrams, source and behavior tests |
| OJT-11 | Java SE | BE-035 / BE-036 / BE-037 | Enum, records, collections, streams, java.time and boundary tests |

Planned coverage: 11/13 skills in MVP; Spring WebFlux is optional through BE-504 only if implemented and tested reactively. Spring Batch is deferred. Optional Adapter and monetary calculation tasks reinforce existing skills. Do not claim skills solely from dependency inclusion.

Evidence template: task ID, skill, problem, implementation description, source paths, commit hash, test commands/results, screenshots or logs (redacted), actual outcome, mentor name/date/status. For self-created project provide source code as required by OJT.

## 9. Testing and release gates
Unit tests for validation and domain rules; MVC/security tests; Testcontainers PostgreSQL/PostGIS integration tests; concurrency tests with separate transactions; optional provider tests using mock HTTP server. Cover happy path, negative cases, owner isolation, duplicate input, date boundaries, rollback and stale revisions. CI runs ./gradlew clean check. Report coverage and investigate gaps in critical logic rather than treating coverage alone as correctness. No production data or API keys in fixtures.

## 10. Milestones and estimates
Foundation 2–4 days; authentication 2–3; places 4–5; trips 6–9; quality/release 3–4. Estimated MVP 17–25 developer working days (including added skill tasks), excluding mentor review and frontend. Optional enhancements 4–7 days. Estimates are provisional, not commitments.

## 11. Risks and decisions
- Scope creep: freeze MVP; expenses, maps and AI remain optional/deferred.
- Concurrent ordering: use one revision protocol and integration tests.
- Security: session/CSRF, owner checks, restricted CORS, secrets outside Git.
- Provider cost/terms: verify Google Places billing and retention before integration; store provider ID where permitted and fetch dynamic data as appropriate.
- Java/Spring compatibility: pin supported versions and verify Gradle/JDK compatibility during BE-001.
- OJT acceptance: mentor must validate evidence; plan alone is insufficient.

Accepted baselines: [Java/Gradle versions](../backend-java/docs/adr/0001-foundation-baseline.md), [local PostGIS](../backend-java/docs/adr/0002-postgis-and-migrations.md), [session authentication](../backend-java/docs/adr/0003-session-authentication.md), [module ownership](../backend-java/docs/adr/0004-module-ownership.md), and [trip lifecycle/revision](../backend-java/docs/adr/0005-trip-lifecycle-and-revision.md). Deployment target, map provider, expense scope, and eventual mobile authentication remain open. Python API contract is intentionally deferred. Do not add placeholder AI endpoints or pgvector dependencies just for future use.

## 12. AI coding agent execution rules
Read this plan and relevant ADRs. Execute one task at a time. Before coding, identify files, constraints and acceptance tests. Keep changes scoped; do not silently alter architecture or dependencies. Run tests and report actual results, failures and unresolved issues. Update checklist only after verification. Record commit and OJT evidence. Never fabricate logs, benchmarks or mentor approval.

## 13. Immediate next actions
1. Confirm Java 21, Gradle and session-auth baseline.
2. Start BE-001 and BE-002; establish runnable service and PostGIS database.
3. Complete Phase 0 before adding business features.
4. Review OJT task mapping with mentor early.
