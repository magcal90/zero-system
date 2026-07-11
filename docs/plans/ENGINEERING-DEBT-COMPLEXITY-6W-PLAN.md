# Engineering Debt + System Complexity 6-Week Plan

Status: active
Date: 2026-04-25
Duration: 6 weeks

## Goal
Reduce accidental engineering debt while containing necessary distributed-system complexity, without disrupting MVP/runtime stability.

## Guardrails
- Keep architecture boundaries enforced (Clean/Hexagonal/DDD).
- No broad refactors; execute in small slices.
- Update docs/spec/contracts in the same change when behavior changes.
- Prefer deterministic verification scripts already in repo.

## Owners (RACI-aligned)
- SAA: architecture rules, exceptions, enforcement
- SDA: service/module implementation
- EWA: events/contracts/saga flow
- QTA: tests, gate quality, flake reduction
- DOA: CI/runtime/readiness/ops
- DEA/DSA: domain/data consistency

## Module Priority

These names reflect the current repository topology for debt tracking. Future service consolidation should follow
`docs/plans/service-modularization-and-event-strategy-plan.md`; do not harden current supporting-service names as
permanent target architecture.

1. wagering-service
2. wallet-service
3. orchestrator-service
4. settlement-service
5. pool-service
6. event-service
7. event-info-service
8. notification-service
9. online-sale-service
10. sale-terminal-service (planned scope until implemented)

Retired standalone service:
- `dividend-service` was removed on 2026-06-04. Resulting/dividend
  calculation is now tracked under `settlement-service`.

## Week-by-Week Slices

### Week 1: Baseline + Freeze
- W1-S1 (SAA/DOA/QTA): lock canonical quality gates
  - Scope: `scripts/run_local_pr_gate.sh`, `scripts/run_mvp2_readiness_gate.sh`, `.github/workflows/*`
  - Outcome: one canonical PR gate + one canonical strict readiness gate
  - Baseline: `scripts/run_local_pr_gate.sh` is the canonical local PR gate; `scripts/run_mvp2_readiness_gate.sh --strict` is the canonical strict runtime readiness gate.
- W1-S2 (SAA): architecture exception audit
  - Scope: `docs/architecture/ARCHITECTURE-ENFORCEMENT-EXCEPTIONS.md`
  - Outcome: every exception has owner + expiry
  - Baseline: active temporary exceptions are currently none; `sale-terminal-service` remains a deferred activation trigger, not an exception.
- W1-S3 (DOA): CI flake baseline
  - Outcome: top-10 failure signatures with owners
  - Baseline: `docs/generated/ci-flake-baseline-2026-04-25.md`

### Week 2: Core Runtime Reliability
- W2-S1 (SDA/QTA): stabilize wagering/wallet/orchestrator runtime critical path
- W2-S2 (EWA/DSA): contract drift cleanup for core event paths
- W2-S3 (DOA): harden OTLP correlation proof + evidence integrity
- W2-S4 (DOA/SAA): observability boundary alignment (Actuator lightweight + OTel/LGTM data plane)
  - Scope: `platform/zero-observability-starter`, service `application*.yml`, readiness scripts relying on Actuator
  - Outcome:
    - keep only lightweight Actuator surface for health/readiness/liveness
    - keep telemetry export on OTel -> LGTM as primary observability data plane
    - remove non-essential Actuator exposure where not required by ops/runbooks
  - Effort: baseline alignment 1-3 days; full hardening (scripts/docs/gates) 3-7 days

### Week 3: Settlement/Pool/Event Reliability
- W3-S1 (SDA): resolve compile/runtime blockers in settlement/pool/event/event-info
- W3-S2 (DEA/DSA): persistence/query consistency checks
- W3-S3 (QTA): targeted integration tests for payout/projection freshness

### Week 4: Debt Burn-down (Mechanical, Low Risk)
- W4-S1 (SDA): remove transitional/deprecated compatibility paths in `*-api`/adapters
- W4-S2 (DOA): script deduplication into shared helpers
- W4-S3 (QTA): static-analysis cleanup for touched modules

### Week 5: Complexity Containment
- W5-S1 (SAA): enforce no hidden orchestration in delivery adapters
- W5-S2 (EWA): enforce strict event ownership boundaries
- W5-S3 (DOA): tune path-based CI for fast PR checks (<20 min target)

### Week 6: Hardening + Demo Readiness
- W6-S1 (QTA/DOA): strict readiness burn (5 consecutive passes)
- W6-S2 (SDA/EWA): close high-priority exceptions
- W6-S3 (All): demo certification evidence pack + runbooks

## Weekly Exit Criteria
1. No new architecture exceptions without owner + expiry.
2. Changed modules pass compile + unit + architecture + contract checks.
3. Strict readiness passes for impacted flows.
4. Evidence artifacts are present and consistent.
5. Docs/spec/contracts updated in same PR when behavior changed.

## Verification Commands (Baseline)
- `./scripts/run_local_pr_gate.sh`
- `./scripts/run_architecture_enforcement_gate.sh`
- `./scripts/run_mvp2_readiness_gate.sh --strict`
- `./scripts/check_mvp2_readiness_summary_schema.sh /tmp/mvp2-readiness-summary.json`
- `./scripts/check_mvp2_readiness_artifact_consistency.sh /tmp/mvp2-readiness-summary.json`

## Week 1 Execution Notes - 2026-04-25
- Local PR gate: PASS using `./scripts/run_local_pr_gate.sh --skip-module-verify`.
- Architecture enforcement: PASS using `./scripts/run_architecture_enforcement_gate.sh`.
- Strict readiness: PASS using `./scripts/run_mvp2_readiness_gate.sh --strict`; summary `/tmp/mvp2-readiness-summary.json` reported `status=PASS`, `phaseCount=29`, and `totalDurationSeconds=1746`.
- Documentation hygiene: PASS using `git ls-files '*.md' | xargs scripts/trim_md_trailing_ws.sh --check` and `python3 scripts/lint_docs.py`.
- Targeted regression: PASS for `OutboxPublishingOnlineSaleEventPublisherTest` after replacing Mockito inline mocking with a recorder.
- Fixed follow-up: readiness now propagates Event-Info Projection Freshness retry failure, and artifact consistency rejects PASS phases whose JSON evidence reports `pass=false`.
- Added operational cleanup script: `scripts/purge_legacy_selection_rows.sh` to purge index-only settlement test rows (no `selection_key`, zero selection masks) once bridging fallback is removed; default dry-run, use `--apply` to execute.

## Planned Follow-up: Observability Boundary Alignment
- Keep lightweight Actuator endpoints for management health/readiness checks.
- Treat OTel + LGTM as the observability data plane for traces/metrics/logs.
- Update readiness and smoke scripts to avoid dependency on non-health Actuator surfaces unless explicitly required.
- Verify with:
  - `./scripts/run_mvp2_readiness_gate.sh --strict`
  - `./scripts/check_observability_metrics_smoke.sh`

## Tracking Template Per Slice
Use this for each executed slice in PR/plan updates:
- Slice ID:
- Scope:
- Files touched:
- Risks:
- Verification commands/results:
- Deferred follow-ups:
