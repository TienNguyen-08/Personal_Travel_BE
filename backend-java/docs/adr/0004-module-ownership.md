# ADR 0004: Module ownership and cross-module contracts

Status: Accepted for BE-005 (2026-12-08)

## Context

The master plan chooses a package-by-feature modular monolith. Place data is referenced by trip items, while authentication owns user identity. Without explicit rules, repositories and entities could be accessed across features and bypass owner checks.

## Decision

- `auth` owns users, password hashes, account bootstrap, and authenticated identity. It exposes a principal/user ID contract to other application code, not its user repository.
- `place` owns places, place sources, spatial queries, and archive behavior. It exposes a narrow application read contract for `trip` to confirm that a place is active and owned by a supplied user ID. The contract returns a value/DTO, not a Place entity. Manual place creation remains independent of any provider.
- `trip` owns trips, days, items, lifecycle rules, revision checks, and itinerary/statistics reads. It may call the `place` application contract before linking an item; it must not import a place repository or entity. Place archival keeps historical trip references intact.
- `shared` owns only genuinely cross-cutting API errors, request correlation, configuration, and security helpers. It has no business entity, repository, or owner bypass. An optional `expense` module is deferred and will consume a trip application contract if added.
- Each feature keeps `api`, `application`, `domain`, and `infrastructure` packages when code arrives. Controllers exchange DTOs, application services own transaction boundaries, and infrastructure implements persistence behind module-owned contracts. Dependencies flow through constructors; introduce interfaces for real cross-module or replaceable boundaries, not every class.
- A request's authenticated user ID is mandatory at application entry. Module queries include owner scope, and the trip application service checks both trip and place ownership before linking records. Database foreign keys enforce structural references; owner equality across trip and place is an application invariant until a migration explicitly adds a database constraint.

## Alternatives considered

- A shared repository layer would let consumers bypass module validation and make owner scope optional.
- Direct JPA relationships between Place and TripItem would expose another module's entity and complicate ownership checks.
- Separate services would add distributed consistency work before the standalone MVP needs it.

## Consequences and verification

The [architecture and ERD](../architecture.md) map the planned tables to modules. BE-030 will enforce package dependencies with architecture tests. BE-104 and later place/trip integration tests must prove owner isolation and reject cross-owner item links. This ADR defines boundaries; no feature repositories exist yet.
