# Task 017: Redis / In-Memory Performance Plan

## Status
Planned (deferred from current MVP scope; no runtime Redis implementation yet).

## Goal
Define a safe, bounded plan to introduce Redis-backed in-memory acceleration for hot read paths and transient computation without changing source-of-truth ownership.

## Scope
- Architecture/design study only (no runtime implementation in this slice)
- Candidate components:
  - `pool-service` hot pool ledger/projection reads
  - `wagering-service` pool/race availability lookups
  - `dividend-service` short-lived result/pool computation caches
  - `event-info-service` high-frequency query read models
- Cache key strategy, TTLs, invalidation/rebuild strategy, and fallback behavior
- Operational guardrails: observability, cache failure modes, and replay/rebuild compatibility

## Out Of Scope
- No Redis deployment changes
- No service code changes to use Redis
- No change to outbox, Debezium, Kafka contracts, or database authority boundaries

## Source Of Truth
1. `docs/architecture/MVP-BOUNDARY.md`
2. `docs/architecture/PHASED-IMPLEMENTATION-ROADMAP.md`
3. `docs/architecture/ARCHITECTURE.md`
4. `docs/adr/ADR-001-Events-And-Outbox.md`
5. `docs/adr/ADR-010-Message-Delivery-Guarantees.md`

## Deliverables
- Decision note describing where Redis is useful vs not useful
- Candidate key schema + TTL matrix per targeted component
- Consistency model definition (DB/Kafka remains authoritative)
- Failure-mode and fallback design (cache miss/outage behavior)
- Incremental rollout plan with measurable performance KPIs (p95/p99 latency, DB load)

## Verification
- `tools/verify-docs.sh`
- Review sign-off that scope remains deferred (not part of current MVP completion criteria)

## Stop Conditions
- Any proposal that changes source-of-truth ownership from DB/Kafka to cache
- Missing architectural rule for consistency/idempotency
- Scope expansion into runtime implementation before explicit approval
