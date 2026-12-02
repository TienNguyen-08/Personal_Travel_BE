---
name: bug-fixing
description: Reproduce and fix a Java backend defect with a focused regression test and verified outcome.
---

# Bug fixing

Follow `docs/AGENT_WORKFLOWS.md`. Capture observed versus expected behavior and reproduce it at the boundary where it fails. Add a regression test that fails before the fix when feasible. Trace the cause through the owning module, make the smallest correct change, and run the regression plus quality gate. Report the cause, changed behavior, and actual test results. Link the affected BE task without assuming the fix completes its full acceptance gate.
