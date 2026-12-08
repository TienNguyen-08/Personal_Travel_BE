# ADR 0005: Trip lifecycle and one revision protocol

Status: Accepted for BE-005 (2026-12-08)

## Context

Itinerary order, dates, item edits, and status can be changed by competing requests. The master plan requires stale writes to fail instead of silently overwriting data, and terminal-state edit rules must be defined before trip implementation.

## Decision

- A trip starts in `DRAFT` at revision `0`. The complete transition table is:

  | Current state | Allowed next states |
  | --- | --- |
  | `DRAFT` | `PLANNED`, `CANCELLED` |
  | `PLANNED` | `IN_PROGRESS`, `CANCELLED` |
  | `IN_PROGRESS` | `COMPLETED`, `CANCELLED` |
  | `COMPLETED` | None |
  | `CANCELLED` | None |

  All transitions absent from the table, including self-transitions, are rejected. `COMPLETED` and `CANCELLED` are terminal.
- Title and itinerary edits are allowed in `DRAFT`, `PLANNED`, and `IN_PROGRESS`. Date changes and trip deletion are allowed only in `DRAFT` or `PLANNED`. No trip metadata, status, date, or itinerary writes are allowed in a terminal state; reads remain available. A rejected write does not increment revision.
- Each update of an existing trip, including status, metadata, dates, item add/edit/remove, reorder/move, and deletion, supplies the revision observed by the client. JSON command requests carry `expectedRevision`; DELETE requests use a strong `If-Match` value encoding the same revision so they need no body. The API adapter normalizes both into one application command value. Successful reads and writes expose the current revision. BE-303/BE-304 will fix the exact wire schema and document it in OpenAPI.
- An application service starts one database transaction, loads the owner-scoped trip row with a write lock, compares `expectedRevision`, checks lifecycle and all affected day/item/place IDs and ownership, then performs the full mutation and increments revision exactly once. A stale revision returns 409. Invalid or unauthorized input leaves all data and revision unchanged. No external provider call occurs inside this transaction.
- Reorder/move updates positions atomically without a transient unique `(trip_day_id, position)` collision, using temporary positions or a deferred constraint chosen with the migration. Date edits reject removal of a day containing items; new/empty days are created/removed in the same transaction. The trip timezone is an IANA zone and governs local itinerary dates and times.

## Alternatives considered

- Per-item optimistic versions cannot protect ordering across multiple items and days as one operation.
- Last-write-wins loses concurrent edits without a visible conflict.
- A full polymorphic State hierarchy adds classes before transitions have distinct complex behavior; an enum and explicit transition table suffice.

## Consequences and verification

BE-035 tests every allowed and forbidden transition. BE-303 through BE-305 test stale revisions, separate-transaction races, owner checks, invalid moves, date rollback, and terminal-state writes. BE-003 defines the shared 409 Problem Details shape. This ADR establishes the protocol; no trip API or schema is implemented yet.
