---
name: code-review
description: Review Java backend changes for correctness, contract drift, module coupling, and missing verification before integration.
---

# Code review

Review the diff against its BE task and acceptance gate. Prioritize concrete defects: owner-scope bypass, stale revision handling, broken rollback, migration incompatibility, API contract drift, N+1 queries, and tests that cannot detect regressions. Check module ownership, transaction boundaries, secrets, and any changed public response. Report findings by severity with file/line and a reproducing scenario; distinguish confirmed defects from unverified risks. If there are no findings, state what was inspected and which gates ran. Do not mark a task complete solely from review.
