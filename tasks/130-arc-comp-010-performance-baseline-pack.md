# Task ARC-COMP-010: Performance Baseline Pack

## Status
Completed.

## Goal
Define repeatable baseline performance evidence for critical MVP flows.

## Scope
- Establish baseline KPIs for INT-001 and roll-bet paths (latency p95/p99, throughput, key error rates).
- Use existing performance modules/scripts where possible; keep runs reproducible.
- Store evidence artifacts and thresholds in docs/runbooks.

## Changes Applied
- Added consolidated baseline pack documentation with commands, KPI targets, and artifacts:
  - `docs/design/qa/MVP2-PERFORMANCE-BASELINE.md`
- Reused existing baseline snapshot generator:
  - `scripts/generate_mvp2_baseline_snapshot.sh`

## Acceptance Criteria
- Baseline KPIs and evidence artifacts exist and are reproducible.
- Known hotspots are identified with clear next actions.
- No regression in functional/runtime gates.

## Verification
- `mvn -q -Dmaven.repo.local=/tmp/zero-system-m2 -pl tests/performance/pool-load -am test`
- `./scripts/run_mvp2_readiness_gate.sh --strict`
