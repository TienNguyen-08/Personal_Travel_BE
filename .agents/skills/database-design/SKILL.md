---
name: database-design
description: Design or change PostgreSQL/PostGIS schemas, Flyway migrations, constraints, and queries for the Java backend.
---

# Database design

Start from the domain table in `docs/BE_JAVA_MASTER_PLAN.md`. Define keys, foreign keys, owner filters, uniqueness, indexes, and deletion/archive behavior together with application validation. Use Flyway migrations as the schema source and verify Hibernate mappings with `ddl-auto=validate`. Use geography(Point,4326), coordinate bounds, GiST, and `ST_DWithin` in meters for radius search. For itinerary order updates, account for unique `(day, position)` during atomic moves. Test new migrations and nontrivial queries against PostgreSQL/PostGIS, including rollback and owner isolation where relevant. Never claim database behavior from an H2-only test.
