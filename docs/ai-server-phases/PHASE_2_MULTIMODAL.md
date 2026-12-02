# Phase 2 — Multimodal intelligence (P0)

**Goal:** Produce trustworthy versioned extraction with evidence, then release media. **Entry:** Phase 1 gate and Gemini ADR. **Exit:** representative fixtures produce validated summaries/places and negative fixtures do not invent locations; cleanup is verified. All items remain TODO.

## AI-201 — Analyzer adapter and schemas

- **Depends on:** AI-003/103. **Deliver:** `VideoAnalyzer` port, Gemini adapter, versioned Pydantic input/output schemas and prompt/model registry.
- **Steps:** bind configured model and prompt versions to each job; request provider structured output; map transport/schema errors to stable internal codes; isolate provider payloads from domain DTOs; redact logs. Make provider adapter replaceable without coupling domain objects to SDK types.
- **Accept:** valid JSON maps deterministically; malformed/missing fields fail validation; every result records model, prompt and schema version. **Tests:** mocked provider contract and schema round trips.

## AI-202 — Extraction behavior

- **Depends on:** AI-201. **Deliver:** topic, short summary, language, tags, mentioned places, travel tips, prices and timestamped evidence.
- **Steps:** specify allowed taxonomy, concise evidence shape and distinction between observed facts and creator opinions; extract speech/visual/caption cues; require evidence for price plus currency; permit zero places and null unknowns; return warnings for unsupported fields.
- **Accept:** Vietnamese and English examples produce readable summaries; each place/tip/price claim points to available evidence; no invented rating or missing place. **Tests:** labeled positive and no-place clips.

## AI-203 — Untrusted output validation

- **Depends on:** AI-202/102. **Deliver:** validation and normalization before any persistence or tool use.
- **Steps:** bound text/list lengths and enum values, validate timestamps within probed duration, normalize empty to null, deduplicate repeated place mentions without losing evidence; ignore instructions embedded in video text or provider output; never use model text as a tool command or URL.
- **Accept:** invalid timestamps and malicious instructions are rejected or downgraded with warnings; multiple places and no-place cases remain valid. **Tests:** adversarial JSON, prompt-injection and edge-case fixtures.

## AI-204 — Timeout, checkpoint and remote deletion

- **Depends on:** AI-201–203/104. **Deliver:** deadline-aware retries, usage metrics, durable validated checkpoint and cleanup integration.
- **Steps:** classify retryable provider failures, cap attempts/deadline, record tokens/latency/cost estimate; atomically checkpoint validated extraction before local media deletion; enqueue remote deletion and track actual acknowledgement; resume Places/embedding work from checkpoint without media.
- **Accept:** enrichment retries do not reopen video; crash between checkpoint and cleanup recovers; remote deletion is confirmed or visibly pending/failed. **Tests:** timeout, invalid JSON, crash points and delete failure.

## AI-205 — Labeled evaluation fixtures

- **Depends on:** AI-202/203. **Deliver:** permitted fixture manifest and human labels with expected claims/evidence.
- **Steps:** include Vietnamese speech, English speech, on-screen signs, silent clips, multi-place clips, ambiguous names, no-place clips and misleading instructions; annotate timestamps, place names, language and known uncertainty; store only licensed/permitted samples and document rights.
- **Accept:** fixtures are reproducible without real user media in Git; evaluation script reports omissions and false positives per case. **Evidence:** manifest, labels and baseline report.

## Phase gate

Review actual output against labels; inspect checkpoint and local/remote cleanup records. Record model/prompt versions and known failures before moving to automated place resolution.
