# ADR-014: Resilience and Error Handling Strategy

## Status

✅ **Accepted**

## Context

Zero Project operates under high load and bursty traffic (e.g., race jump) with mixed synchronous (gRPC) and asynchronous (Kafka) workflows. We must absorb partial failures (broker hiccups, DB slowness, network partitions) without losing money, duplicating effects, or degrading user experience, while preserving auditability and deterministic recovery.

## Decision

Adopt a **layered resilience strategy** covering timeouts, retries with backoff/jitter, circuit breaking, bulkheads, idempotent handlers, DLQs with replay, and well-defined compensation paths. Policies are **opinionated defaults** implemented via common libraries/starters and enforced consistently across services.

### 1) Timeouts & Budgets

* **Global request budget**: each synchronous call has a deadline; downstream budgets derive from upstream (context propagation).
* **Defaults** (initial): Gateway 3s, gRPC intra-service 500–800ms, DB queries p95 < 200ms (timeouts 1s), external partners 2–5s.
* **Cancellation**: honor deadlines; abort work early and tag spans/logs with `deadline.exceeded`.

### 2) Retries (With Backoff & Jitter)

* **When to retry**: transient network errors, 5xx/gRPC `UNAVAILABLE`, Kafka retriable exceptions, DB transient errors (e.g., serialization conflicts).
* **When *not* to retry**: 4xx client errors, validation failures, idempotency violations.
* **Policy**: exponential backoff with full jitter (e.g., 50ms → 2s, max 5 attempts). Cap total retry time by request budget.
* **Idempotency**: all mutating commands/events carry idempotency keys or natural keys (ADR-002/010). Handlers must be side-effect safe on duplicate delivery.

### 3) Circuit Breakers & Bulkheads

* **Circuit breaking**: open on rolling error ratio and slow calls; half-open probes after cool-off.
* **Bulkheads**: separate thread pools/connection pools per downstream (DB, Kafka, gRPC) to prevent resource exhaustion and cascading failure.
* **Load shedding**: prefer fast failures at the edge (Gateway) with clear error bodies over timeouts deep in the stack.

### 4) Kafka Consumer Resilience

* **At-least-once** consumers with **idempotent handlers** (ADR-010). Ack after successful commit of side effects.
* **Poison messages**: after `N` attempts (default 10, backoff increasing), route to **DLQ** topic `<topic>.dlq` with headers: `error.type`, `error.message`, `stack.hash`, `correlationId`, `traceparent`.
* **Replay tools**: operator CLI/Job to re-publish from DLQ to original topic (or a quarantine topic) after fix; maintain replay audit trail.
* **Outbox relay**: retried indefinitely; alert if lag > 5 minutes (ADR-001).

### 5) Compensation & Sagas

* **PlaceBet saga**: on pool rejection after wallet debit, issue `WalletRefundRequested` and mark bet rejected; ticket not issued. For stale `POOL_REQUESTED` timeouts after debit, use replay/trace reconciliation first and only compensate after acceptance has been ruled out.
* **Roll bet orchestration**: if next leg submission fails, retry with backoff; after max attempts, mark roll bet as **Paused** and alert operator; allow manual resume.
* **Idempotent compensation**: refunds and settlement credits keyed by `(walletId, referenceId)` to avoid double money movement.

### 6) Consistency Windows & Graceful Degradation

* **Race closing window**: Wagering stops accepting when race closure signals are received from active lifecycle contracts; `RaceClosingSoon/RaceClosed` are planned examples and non-canonical until cataloged.
* **Read models**: if projections lag, UIs display last-seen plus a freshness indicator; critical ops rely on authoritative services (Pool).

### 7) Error Semantics & UX

* **Error model**: standardized problem+json for REST, rich gRPC status with codes and metadata (`correlationId`, `retryable=true/false`).
* **Gateway responses**: throttle messages during surge; provide actionable user guidance (retry later vs contact support).

### 8) Chaos & Disaster Readiness

* **Chaos drills**: inject broker outages, DB slowness, and packet loss in staging; verify SLOs and compensation correctness.
* **Backups & Restore**: verified **point-in-time recovery** for DBs; documented Kafka topic retention, snapshotting, and rebuild-from-log procedures.
* **Runbooks**: operator playbooks for DLQ drain, outbox lag, and circuit stuck-open.

## Consequences

**Benefits**

* ✅ Predictable behavior under partial failures with minimal user impact and no double-spend.
* ✅ Faster recovery via DLQ replay and idempotent compensation.
* ✅ Reduced cascading failures through bulkheads and circuit breaking.

**Trade-offs**

* ⚠️ Increased complexity in policies and tooling; requires disciplined configuration and testing.
* ⚠️ Additional infra for DLQ dashboards, chaos tooling, and replay jobs.

## Implementation Notes

* Provide `zero-resilience-starter` (Resilience4j) for timeouts, retries, circuit breakers, bulkheads; standard YAML keys with sane defaults.
* Kafka consumer base class handles attempts, backoff, DLQ publish, and MDC correlation.
* Build DLQ/Replay admin CLI and dashboards; store replay decisions as immutable audit entries.
* Gateway integrates token bucket rate limiting (Redis) and short, consistent timeouts.

## Alternatives Considered

* **Best-effort retries only**: insufficient for money movement correctness and auditability.
* **Global EOS transactions**: rejected for complexity; we rely on Outbox + idempotency for logical exactly-once (ADR-001/010).

## Related ADRs

* ADR-000: Microservices with Event-Driven Architecture
* ADR-001: Events and Outbox Strategy
* ADR-002: Idempotency for PlaceBet API
* ADR-007: gRPC Service Contracts for Internal Calls
* ADR-008: Correlation & Tracking Identifiers
* ADR-010: Message Delivery Guarantees
* ADR-011: API Gateway and Unified Front-End Access
* ADR-012: Observability, Logging, and Distributed Tracing
* ADR-017: Compliance and Audit Policy *(proposed)*
