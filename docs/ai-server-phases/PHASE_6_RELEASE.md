# Phase 6 — Evaluation and release (P1)

**Goal:** Measure quality and operational safety, then make an evidence-based release decision. **Entry:** Phases 0–5 gates; agreed budget and owner. **Exit:** critical security/cleanup tests pass, owner accepts quality/cost, limitations and recovery steps are documented. All items remain TODO.

## AI-601 — Holdout evaluation dataset

- **Depends on:** AI-205/305/404. **Deliver:** 50 permitted, human-labeled videos split into tuning and holdout subsets.
- **Steps:** follow master-plan mix (15 cafe, 10 restaurant, 10 attraction, 5 multi-place, 5 no-place, 5 difficult/ambiguous); label place IDs, evidence timestamps, topic and uncertainty; freeze holdout and record provenance/rights; add separate synthetic invalid/security fixtures.
- **Accept:** no sample leaks across tuning/holdout; labels are reviewable; dataset manifest records rights and model/prompt versions. **Evidence:** manifest and annotation review.

## AI-602 — Quality, latency, cost and cleanup measurements

- **Depends on:** AI-601. **Deliver:** reproducible evaluation report with raw counts and confidence limitations.
- **Steps:** measure terminal-state coverage, extraction recall, auto-match precision/coverage, no-place false positives, semantic Recall@5, p50/p95 latency, tokens/Maps calls/cost per video, peak disk and local/remote cleanup status; report all-input and conditional denominators separately.
- **Accept:** compare to master-plan targets (>=95% terminal, >=90% correct auto-match, <=5% no-place false positive, 100% terminal local cleanup in SLA, zero successful unauthorized tests); agree missing targets with owner after baseline. **Evidence:** commands, dataset hash, raw outputs and report.

## AI-603 — Security and operations hardening

- **Depends on:** AI-602 and all prior security/cleanup paths. **Deliver:** quota/rate policy, log retention, backup/deletion controls and abuse tests.
- **Steps:** verify TLS and secrets, ingress/application byte caps, per-owner quotas, provider spend caps, FFmpeg isolation, redacted 30-day proposed log retention, raw-media backup exclusion, derived-record/vector deletion and cleanup reconciliation; test permission boundaries and failure injection.
- **Accept:** critical findings closed; owner isolation and deletion suite pass; backup/restore excludes media and preserves recoverable metadata. **Evidence:** security test matrix and configuration review.

## AI-604 — Deployment, recovery and go/no-go

- **Depends on:** AI-602/603. **Deliver:** deployment guide, runbook, recovery test and signed decision report.
- **Steps:** document env/secret setup, migrations, start/stop, readiness, scaling/concurrency, monitoring/alerts, stalled leases, provider outage, cleanup backlog, restore and rollback; rehearse worker crash/DB restore and verify idempotency/cleanup; list unresolved provider, policy, quality and cost limits.
- **Accept:** fresh deployment and recovery run succeed with recorded timings; owner records go/no-go against measured metrics and accepted blockers. **Evidence:** runbook, drill log and decision record.

## Phase gate

Release only after critical security and cleanup tests pass and the owner accepts measured quality/cost. Mark unverified provider deletion as pending/failed, never as complete.
