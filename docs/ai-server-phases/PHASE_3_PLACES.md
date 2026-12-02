# Phase 3 — Google Places resolution (P0)

**Goal:** Resolve extracted locations conservatively and let users confirm uncertainty. **Entry:** Phase 2 gate and Places policy ADR. **Exit:** match quality is measured; ambiguous candidates need review; no Google field is fabricated. All items remain TODO.

## AI-301 — Places API adapter

- **Depends on:** AI-004/202. **Deliver:** `PlaceResolver` adapter for Text Search and Place Details (New).
- **Steps:** configure request deadlines, quota budget and minimal field masks; handle non-2xx, throttling and transient errors; capture usage/cost counters without storing provider secrets or unnecessary response fields; follow attribution/retention ADR.
- **Accept:** mocked adapter maps success/error shapes; live opt-in test retrieves required fields with documented billing. **Tests:** contract fixtures, quota and timeout.

## AI-302 — Candidate generation and ranking

- **Depends on:** AI-301/203. **Deliver:** deterministic name/region normalization and explainable candidate scoring.
- **Steps:** build queries from evidence-backed name and region; compare normalized name, region, address and category signals; retain score components and top candidates; avoid automatic match when region is missing or a chain has plausible branches unless thresholds clearly pass.
- **Accept:** repeated runs rank identically; branch/duplicate-name cases expose uncertainty; threshold and test set are versioned. **Tests:** unit scoring fixtures and labeled examples.

## AI-303 — Outcomes and confirmation

- **Depends on:** AI-302/103. **Deliver:** MATCHED, AMBIGUOUS, NOT_FOUND, UNAVAILABLE outcomes and owner-scoped confirmation endpoint.
- **Steps:** define threshold and margin rules; treat provider outage as UNAVAILABLE rather than NOT_FOUND; persist candidate Google Place IDs and match signals; confirm only a candidate belonging to that analysis/place, transactionally and idempotently; update job result to COMPLETED or NEEDS_REVIEW as appropriate.
- **Accept:** uncertain cases never auto-confirm; duplicate confirmation is safe; another owner gets no access; zero-place result can complete. **Tests:** threshold boundaries, auth and concurrency.

## AI-304 — Display fields and policy

- **Depends on:** AI-301/303. **Deliver:** optional rating, userRatingCount, address and Maps URI in result contract.
- **Steps:** fetch Details only for needed candidates; map absent fields to null; distinguish Google average rating from video engagement; include required attribution; fetch/cache/store only as permitted in the policy ADR, with expiration or on-demand retrieval as applicable.
- **Accept:** response shows correct source and null unknowns; no stale cached field violates recorded policy. **Tests:** missing-field mapping and policy-focused review.

## AI-305 — Resolution evaluation

- **Depends on:** AI-302–304. **Deliver:** labeled regression suite and quality report.
- **Steps:** cover duplicate names, branch locations, conflicting on-screen/spoken evidence, multiple places, missing region, no candidates, quota errors and timeouts; measure auto-match precision and coverage separately; inspect every false match.
- **Accept:** no invented Google IDs/data; threshold meets agreed target on holdout or remains a blocker; all ambiguity is reviewable. **Evidence:** raw counts, confusion matrix and threshold version.

## Phase gate

Require human review of candidate errors and Google policy compliance. Do not tune thresholds on the holdout set.
