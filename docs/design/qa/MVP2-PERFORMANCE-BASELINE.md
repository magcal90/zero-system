# MVP2 Performance Baseline Pack

## Goal
Provide repeatable baseline evidence for INT-001 and roll-bet critical paths.

## Commands
1. `mvn -q -Dmaven.repo.local=/tmp/zero-system-m2 -pl tests/performance/pool-load -am test`
2. `./scripts/run_mvp2_readiness_gate.sh --strict`
3. `./scripts/generate_mvp2_baseline_snapshot.sh`

## KPI Baseline Targets
- INT-001 end-to-end runtime: enforce strict gate max budget from readiness policy.
- Event-info freshness lag: bounded by strict SLO lock.
- Outbox backlog and consumer lag: bounded by strict SLO lock.
- Pool load benchmark: maintain baseline throughput evidence from `tests/performance/pool-load` artifacts.

## Artifacts
- `/tmp/mvp2-readiness-summary.json`
- `/tmp/mvp2-evidence-*.tar.gz`
- `docs/generated/mvp2-baseline-lock-<date>.md`

## Notes
This baseline pack is evidence-oriented. Optimization work should compare against the locked baseline before changing thresholds.
