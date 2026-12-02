---
name: integration-testing
description: Verify Java backend database, HTTP, security, and concurrency contracts with real infrastructure boundaries.
---

# Integration testing

Choose the smallest test slice that exercises the real boundary. Use Testcontainers PostgreSQL/PostGIS for migrations, spatial SQL, constraints, and transaction behavior. Test Spring MVC/security for 401, owner isolation, CSRF/session behavior, validation, and Problem Details. Use independent transactions to test stale revision and rollback; do not rely on a single test transaction for concurrency. Check query counts when a task changes itinerary loading. Keep credentials and fixtures synthetic. Run the applicable suite and retain actual failure output for task evidence.
