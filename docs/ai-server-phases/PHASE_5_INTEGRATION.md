# Phase 5 — Java integration and OJT (P1)

**Goal:** Connect services through versioned HTTP while each owns its database. **Entry:** stable AI result/place contracts and Java backend integration branch. **Exit:** Java submits, polls, retrieves and imports a confirmed place without querying AI tables. All items remain TODO.

## AI-501 — Freeze contract and mock fixtures

- **Depends on:** AI-101/103/303/403. **Deliver:** `AI_SERVER_API_CONTRACT.md`, OpenAPI document, example requests/responses and mock server fixtures.
- **Steps:** specify auth/owner propagation, idempotency key, 202 submission, polling states, 409 not-ready, partial warnings, confirmation, retry, delete, search, correlation ID and stable error codes; version schema and compatibility rules; review with Java owner.
- **Accept:** generated OpenAPI validates; Java consumer tests pass against mock; all nullable/partial cases represented. **Evidence:** contract review and fixtures.

## AI-502 — Service auth and tracing

- **Depends on:** AI-501. **Deliver:** authenticated service-to-service calls and owner-scoped authorization.
- **Steps:** choose documented token/mTLS topology; validate issuer/audience/expiry or certificate identity; trust owner only from authenticated Java service; propagate/generate correlation IDs and redact credentials/PII; protect all non-health endpoints and apply least-privilege scopes.
- **Accept:** unauthorized, wrong owner, expired credential and forged owner claims fail; trace ID links both logs without exposing secrets. **Tests:** 401/403 matrix.

## AI-503 — Java submit/status/result adapter

- **Depends on:** AI-501/502 and Java project readiness. **Deliver:** Java client adapter and integration path; direct-upload authorization only if upload topology requires it.
- **Steps:** map AI errors/states to Java DTOs; set deadlines and idempotent retries; forward user consent and owner context; support file streaming or short-lived direct upload token as approved; keep AI response version handling explicit.
- **Accept:** Java submits a permitted video and displays status/result; timeout/retry does not duplicate a job; cross-owner requests fail. **Tests:** mock contract and running-service integration.

## AI-504 — Confirmed-place import

- **Depends on:** AI-303/503 and Java Place Repository. **Deliver:** Java idempotent import using confirmed Google Place ID and source analysis reference.
- **Steps:** define import command and uniqueness key; validate confirmation and owner scope; transact Place/PlaceSource changes locally in Java; handle repeated delivery and missing/deleted AI analysis; never make cross-database transaction or direct AI table query.
- **Accept:** retry creates one place/reference; concurrent imports are consistent; unconfirmed candidate cannot import. **Tests:** Java transaction/concurrency integration tests.

## AI-505 — Cross-service end-to-end and OJT evidence

- **Depends on:** AI-501–504. **Deliver:** end-to-end report and mentor-ready OJT evidence.
- **Steps:** run submit → poll → result → review/confirm → Java import, plus timeout, duplicate, unauthorized and deletion cases; capture diagrams, code references, migrations, tests, commit IDs, actual outcome and mentor sign-off for at least five distinct Java tasks from master plan section 10.
- **Accept:** complete user path works without shared-table access; five Java skill tasks have evidence and mentor confirmation. **Evidence:** E2E run, OJT records and sign-off.

## Phase gate

Review contract compatibility and independent database ownership. If direct upload is chosen, document token lifetime, scope and single-use behavior before implementation.
