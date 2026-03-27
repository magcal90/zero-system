# Task 115: Redis/In-Memory Performance Decision Slice

## Status
Planned (decision note drafted; no Redis runtime implementation yet).

## Goal
Resolve deferred scope from Task 017 by producing a concrete go/no-go architecture decision and phased rollout criteria for Redis-backed acceleration.

## Scope
1. Reassess Redis candidates across pool, wagering, dividend, and event-info read paths.
2. Define TTL/invalidation/rebuild policy and failure-mode guardrails.
3. Produce measurable KPIs and clear entry criteria for any implementation slice.

## Source Of Truth
1. `tasks/017-redis-inmemory-performance-plan.md`
2. `docs/architecture/MVP-BOUNDARY.md`
3. `docs/architecture/PHASED-IMPLEMENTATION-ROADMAP.md`
4. `docs/adr/ADR-001-Events-And-Outbox.md`
5. `docs/adr/ADR-010-Message-Delivery-Guarantees.md`

## Deliverables
- Decision note (`go`, `defer`, or `limited pilot`) with rationale.
- Candidate key schema + TTL matrix per service.
- KPI plan (p95/p99 latency, DB load, cache hit ratio) and guardrail thresholds.

## Verification
- `tools/verify-docs.sh`
- Architecture review sign-off recorded in docs/ADR references.

## Stop Conditions
- Proposal changes source-of-truth ownership away from DB/Kafka.
- No rollback/fallback strategy is defined for cache outage scenarios.
