# ADR-003: Messaging Strategy — Kafka (Deferred to Phase 2)

**Status:** Accepted  
**Date:** 2026-07-10

---

## Context

Cross-service side effects (e.g., payment success → grant enrollment, send email) need a decoupled async channel to avoid tight REST coupling.

## Decision

**Apache Kafka** is the chosen event bus for production. However, for the **Phase 1 MVP**, Kafka is not wired up. The payment → enrollment flow uses a **synchronous internal REST call** (payment-service calls enrollment-service directly via RestTemplate/Feign with an `X-Internal-Secret` header).

**Phase 2** will replace the synchronous call with:
```
payment-service → publishes payment.success event → Kafka topic
enrollment-service → consumes payment.success → grants enrollment
notification-service → consumes payment.success → sends receipt email
```

**Event naming conventions (for Phase 2):**
- `payment.success` — order paid, published by payment-service
- `course.published` — course published, published by course-service
- `user.suspended` — user suspended, published by admin-service
- `enrollment.granted` — enrollment confirmed, published by enrollment-service

## Consequences

**Positive:**
- Clean async decoupling once wired
- Publisher and consumer evolve independently
- Enables fan-out (multiple consumers per event)

**Negative:**
- Operational overhead (Kafka cluster management)
- At-least-once delivery requires idempotent consumers
- MVP uses sync REST which is a temporary coupling

## Alternatives Considered

| Option | Pros | Cons | Reason rejected |
|--------|------|------|-----------------|
| RabbitMQ | Simpler ops | Less partition/replay capability | Kafka preferred for event sourcing potential |
| Redpanda | Kafka-compatible, lighter | Still adds infra in MVP | Recommended for local dev when Kafka is added |
| Stay synchronous | Simplest | Coupling, cascading failures | Only acceptable for Phase 1 MVP |
