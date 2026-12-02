# Phase 1 — Upload and job lifecycle (P0)

**Goal:** Safely accept user media and run durable jobs through restart and failure. **Entry:** Phase 0 gate and schema baseline. **Exit:** upload-to-worker flow survives restart; no cross-owner access; temporary media is removed within the configured SLA. All items remain TODO.

## AI-101 — Streaming upload

- **Depends on:** AI-002/005. **Deliver:** `POST /api/v1/analyses` with multipart upload, optional reference-only `source_url`, idempotency key and 202 job response.
- **Steps:** enforce byte limit while streaming and at ingress, never trust Content-Length; write to private generated path with atomic staging, compute SHA-256, validate URL shape without fetching it, authenticate/authorize owner and obtain AI-processing consent. Commit job only after durable staging; remove partial files on failure.
- **Accept:** 100 MB proposed limit is configurable; oversized/partial upload leaves no accepted job or orphan; same owner/key/input returns same job, changed input conflicts; another owner cannot infer content. **Tests:** streaming boundary, URL, idempotency and auth cases.

## AI-102 — Media validation

- **Depends on:** AI-101. **Deliver:** signature/container and ffprobe validator with typed failure codes.
- **Steps:** inspect magic bytes rather than extension; run ffprobe without shell interpolation, with CPU/time/memory/network restrictions; allow only configured MP4/MOV/WebM and codecs; enforce proposed 180-second limit; record safe metadata. Reject corrupt, encrypted or unsupported media without invoking Gemini.
- **Accept:** invalid input gets stable 4xx/error code and cleanup; malicious filename never reaches a command; no duration/codec bypass. **Tests:** valid fixture matrix and malformed/truncated/renamed cases.

## AI-103 — Durable state machine and worker

- **Depends on:** AI-005/101. **Deliver:** QUEUED-to-terminal state transitions, polling endpoint, PostgreSQL claim/lease/heartbeat, bounded stage retry and restart recovery.
- **Steps:** define transition table and separate stage, attempt, lease, error and cleanup fields; claim atomically, fence writes by lease token/generation, heartbeat while active; recover expired leases and schedule exponential backoff only for transient errors; make result commits idempotent.
- **Accept:** two workers cannot commit the same lease; stale worker cannot overwrite a newer result; restart resumes or fails safely; polling is owner-scoped and never leaks local paths. **Tests:** concurrent claims, expired lease, stale writes, retries and DB restart.

## AI-104 — Cleanup and cancellation

- **Depends on:** AI-103. **Deliver:** local workspace cleanup, lease-aware orphan sweep, remote cleanup task states and `DELETE /api/v1/analyses/{id}` cancellation/deletion path.
- **Steps:** record cleanup intent transactionally; delete local media after media-dependent stage or terminal outcome; retry failed deletion; sweep only when no valid lease exists; track remote delete attempt/confirmation separately; cancel cooperatively and prevent late worker commits.
- **Accept:** success, failure, cancellation and crash recovery all remove local media within configured SLA; remote status is honest; deletion is owner-scoped. **Tests:** cleanup failure injection, lease race and orphan sweep.

## AI-105 — Lifecycle fault matrix

- **Depends on:** AI-101–104. **Deliver:** integration/failure-injection suite and operational evidence.
- **Steps:** exercise invalid media, size boundary, disk full, interrupted upload, duplicate submission, process kill, expired lease, transient provider error, cancellation and two-owner access; assert DB state and disk contents after each run.
- **Accept:** every valid accepted job reaches a recoverable or terminal state; no unauthorized access; no abandoned media beyond SLA. **Evidence:** test matrix with pass/fail, timings, logs and remaining defects.

## Phase gate

Demonstrate upload, poll, worker claim, restart, cancel and cleanup with actual file-system and database inspection. Keep initial limits configurable until measured.
