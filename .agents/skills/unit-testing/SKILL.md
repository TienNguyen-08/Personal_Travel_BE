---
name: unit-testing
description: Add focused JUnit tests for Java domain rules, validation, statistics, and schedule calculations without infrastructure.
---

# Unit testing

Test observable domain behavior, not method structure. Cover success, invalid input, and meaningful boundaries for the changed BE task. The master plan especially requires status transitions, trip date rules, empty and multi-day statistics, and half-open schedule intervals `[start,end)` in the trip timezone. Use Mockito only at true external boundaries; avoid mocking value objects or duplicating implementation branches in assertions. Run the specific test and report the command and outcome. Coverage is a diagnostic, not acceptance by itself.
