# Java backend architecture and planned ERD

Status: BE-005 design baseline. The running service currently has only Flyway V1 (PostGIS extension); the business tables below are **planned**, not migrated. BE-101, BE-201, and BE-301 own their schema migrations and must reconcile exact SQL types and constraints with this design.

## Module boundaries

| Module | Owns | Allowed cross-module contract |
| --- | --- | --- |
| `auth` | User account, credential hash, authenticated user ID | Supplies principal UUID; never exports its repository or entity |
| `place` | Place, source, archive, search | Exposes an owner-scoped place read/validation application contract to `trip` |
| `trip` | Trip, day, item, revision, lifecycle, schedule and statistics | Calls the `place` application contract with authenticated owner UUID |
| `shared` | API errors, request ID, configuration, security support | No business persistence or owner bypass |
| `expense` (optional) | Expense and currency totals | Deferred; consumes a trip application contract if implemented |

Feature code belongs under `api`, `application`, `domain`, and `infrastructure` as needed. An API controller maps DTOs and delegates; an application service owns transactions and owner checks; a module's infrastructure owns its JPA entities and repositories. Imports of another module's `infrastructure`, entity, or repository are forbidden. Cross-module contracts use IDs and immutable values. BE-030 will add architecture tests for these rules.

## Logical ERD for the MVP

```mermaid
erDiagram
    USERS ||--o{ PLACES : owns
    USERS ||--o{ TRIPS : owns
    PLACES ||--o{ PLACE_SOURCES : has
    TRIPS ||--o{ TRIP_DAYS : contains
    TRIP_DAYS ||--o{ TRIP_ITEMS : orders
    PLACES ||--o{ TRIP_ITEMS : referenced_by

    USERS {
        uuid id PK
        string login UK
        string password_hash
        timestamptz created_at
        timestamptz updated_at
    }
    PLACES {
        uuid id PK
        uuid owner_id FK
        string name
        string category
        string address
        geography point_4326 "nullable"
        string notes "nullable"
        bigint version
        timestamptz archived_at "nullable"
    }
    PLACE_SOURCES {
        uuid id PK
        uuid place_id FK
        string source_type
        string original_url "nullable"
    }
    TRIPS {
        uuid id PK
        uuid owner_id FK
        string title
        date start_date
        date end_date
        string timezone
        string status
        bigint revision
    }
    TRIP_DAYS {
        uuid id PK
        uuid trip_id FK
        date local_date
    }
    TRIP_ITEMS {
        uuid id PK
        uuid trip_day_id FK
        uuid place_id FK
        integer position
        time planned_start "nullable"
        integer duration_minutes "nullable"
        string notes "nullable"
    }
```

## Ownership and constraints to implement

| Rule | Planned enforcement and owner |
| --- | --- |
| Account identity | `users.login` unique; BE-101 stores a password hash and bootstraps without a default secret. |
| Place access | `places.owner_id` references `users.id`; every place query includes authenticated owner ID. `place_sources` inherit ownership through `places`. BE-201/202/205 own migration and behavior. |
| Trip access | `trips.owner_id` references `users.id`; every trip query includes authenticated owner ID. `trip_days` inherit ownership through `trips`. BE-301/302 own migration and behavior. |
| Item owner equality | An item can link only a place whose `owner_id` equals its trip's `owner_id`. The trip application service resolves both through owner-scoped contracts inside the write transaction. Simple FKs alone do not enforce this cross-table equality; the initial design uses application validation and BE-301/303 must test it. A redundant owner column plus composite FKs would require a separate ADR. |
| Dates and ordering | `trips.start_date <= end_date`; `trip_days` unique on `(trip_id, local_date)` and within the trip range; `trip_items` unique on `(trip_day_id, position)`, with nonnegative position and positive duration when supplied. Application validation handles the cross-row range and timezone rules. |
| Place history | Archive a referenced place with `archived_at`; do not cascade-delete trip history. Trip reads can still resolve the archived place's stored fields. |
| Search and scale | Index owner foreign keys and owner-scoped list queries. Use a GiST index on non-null place geography and `ST_DWithin` in meters. BE-204 verifies the spatial query on PostGIS. |

These are design requirements, not claims about existing SQL. Keep schema changes in Flyway and Hibernate at `ddl-auto=validate`. Optional expenses and provider data are outside the MVP ERD. [ADR 0003](adr/0003-session-authentication.md) defines principal identity; [ADR 0004](adr/0004-module-ownership.md) defines module boundaries; [ADR 0005](adr/0005-trip-lifecycle-and-revision.md) defines trip state and concurrency.
