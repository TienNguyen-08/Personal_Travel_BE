# ADR 0003: Session authentication and owner identity

Status: Accepted for BE-005 (2026-12-08)

## Context

The MVP runs as a standalone Spring MVC service. It starts with one user but must isolate records by owner. BE-101 and BE-102 will implement authentication; no user table or security filter exists yet.

## Decision

- Use a server-side HTTP session. The authenticated principal supplies a user UUID; clients cannot choose an owner ID in request bodies or query parameters.
- Bootstrap the first account from explicitly supplied local or deployment configuration, hash its password, and provide no default password or public registration endpoint. BE-101 owns the exact bootstrap mechanism.
- Use an HttpOnly session cookie. Require `Secure` under TLS, with a documented loopback HTTP exception for local development. Set an explicit SameSite policy and protect state-changing requests with Spring Security CSRF tokens; SameSite alone is insufficient. Restrict credentialed CORS to configured origins rather than a wildcard.
- Require authentication for protected `/api/v1` routes. Return 401 for an absent session. Owner-scoped lookups return a non-disclosing 404 for another user's resource, using the same behavior as a missing resource. Reserve 403 for an authenticated action denied by a global rule. BE-003 and BE-102 implement the response contract.
- Resolve owner identity at the API/security boundary and pass the UUID to application services. Every resource read, search, update, and delete applies owner scope. Foreign keys alone do not establish authorization.

## Alternatives considered

- Bearer tokens would add token issuance, storage, expiry, and revocation concerns before a mobile client exists.
- Public registration would create an unaudited account creation path in the single-user MVP.

## Consequences and verification

BE-102 must define session lifetime and CSRF token delivery in its API contract. BE-104 must test missing session, valid owner, cross-owner access, CSRF rejection, and CORS behavior through HTTP. Review the deployment cookie settings when TLS is configured; this ADR does not claim those controls are implemented now.
