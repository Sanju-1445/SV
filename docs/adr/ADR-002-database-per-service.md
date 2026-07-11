# ADR-002: Database-Per-Service with Flyway Migrations

**Status:** Accepted  
**Date:** 2026-07-10  
**Deciders:** SV Logics Platform Team

---

## Context

Microservices need a data isolation strategy. The options are shared DB, schema-per-service, or DB-per-service.

## Decision

Each microservice owns its own PostgreSQL database (database-per-service). No service reads another service's tables directly. Cross-service data needs are satisfied via:
- Synchronous REST calls (for request/response queries)
- Async Kafka events (Phase 2, for eventual consistency side-effects)

Schema migrations are managed with **Flyway**, versioned SQL files under `src/main/resources/db/migration/` in each service.

Locally, a single PostgreSQL container hosts all databases (created by `infra/postgres/init.sql`). In production, each service gets its own RDS instance.

## Consequences

**Positive:**
- True service autonomy — schema changes don't affect other services
- Independent scaling and deployment
- Clear data ownership boundaries

**Negative:**
- No cross-service JOINs — aggregations require multiple API calls
- More complex local setup (multiple DBs)
- Data consistency is eventual across services

## Alternatives Considered

| Option | Pros | Cons | Reason rejected |
|--------|------|------|-----------------|
| Shared database | Simple joins | Tight coupling, defeats microservice purpose | Rejected |
| Schema-per-service | One DB instance | Still shared infra, migration conflicts possible | Acceptable but DB-per-service is cleaner |
