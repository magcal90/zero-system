# Redis / In-Memory Decision Note (Task 115)

## Decision
`DEFER` runtime Redis rollout for current MVP2.1 cutover scope; revisit as a bounded pilot after event-info completeness closure and production baseline measurement.

## Date
2026-03-27

## Rationale
1. Current MVP2.1 readiness is driven by correctness, recoverability, and contract/governance stability rather than read-latency bottlenecks.
2. Cache rollout would add failure modes (staleness, invalidation errors, split-brain assumptions) before enough baseline production telemetry is available.
3. Existing architecture requires DB/Kafka remain source-of-truth; introducing Redis now yields risk without clear near-term SLO gain.

## Candidate Pilot Targets (Post-Cutover)
1. `event-info-service` projection query acceleration.
2. `pool-service` read-path aggregation cache for hot pools.
3. Settlement resulting short-lived computation cache for repetitive derived reads.

## Guardrails
1. DB/Kafka remain authoritative; cache is read-through/read-behind optimization only.
2. TTLs must be explicit and short for mutable operational views.
3. Cache outage must degrade gracefully to DB reads without correctness drift.
4. Replay/rebuild flows must invalidate or bypass stale cache state deterministically.

## KPI Entry Criteria for Pilot
1. Baseline p95/p99 endpoint latency and DB query load captured for two consecutive readiness windows.
2. A specific bottleneck endpoint and success threshold identified (for example, p95 reduction target with unchanged correctness checks).
3. Rollback procedure validated before pilot promotion.

## Follow-up
- Keep Task 096 as active prerequisite for event-info projection completeness.
- Re-open implementation planning when KPI trigger conditions are met.
