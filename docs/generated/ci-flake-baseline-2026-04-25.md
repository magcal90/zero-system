# CI Flake Baseline - 2026-04-25

## Purpose

Week 1 baseline for the engineering debt plan. This file captures known or recently observed failure signatures so
future stabilization work can distinguish deterministic regressions from recurring infrastructure or gate issues.

## Canonical Gates

| Gate | Canonical command | Owner |
|------|-------------------|-------|
| Local PR gate | `./scripts/run_local_pr_gate.sh` | QTA |
| Architecture enforcement | `./scripts/run_architecture_enforcement_gate.sh` | SAA |
| Strict runtime readiness | `./scripts/run_mvp2_readiness_gate.sh --strict` | DOA |
| Readiness summary schema | `./scripts/check_mvp2_readiness_summary_schema.sh /tmp/mvp2-readiness-summary.json` | QTA |
| Readiness artifact consistency | `./scripts/check_mvp2_readiness_artifact_consistency.sh /tmp/mvp2-readiness-summary.json` | QTA |

## Failure Signatures

| Rank | Signature | Current evidence | Owner | Next action |
|------|-----------|------------------|-------|-------------|
| 1 | Markdown trailing whitespace blocks doc lint | `python3 scripts/lint_docs.py` failed on `docs/plans/ENGINEERING-DEBT-COMPLEXITY-6W-PLAN.md` lines 3-4 before Week 1 cleanup | QTA | Keep docs lint in baseline verification |
| 2 | Readiness artifact consistency reports `failedPhase=unknown` | Prior strict readiness output: `failedPhase 'unknown' missing from phases list`; 2026-04-25 rerun produced `/tmp/mvp2-readiness-summary.json` with `status=PASS`, `failedPhase=null`, and artifact consistency PASS | DOA/QTA | Keep failed-phase attribution covered by summary schema and artifact consistency checks |
| 3 | Runtime helper lookup can fail with `ability_stack.sh: command not found` | Prior `run_mvp2_readiness_gate.sh --strict` local output | DOA | Confirm helper paths are root-relative and shell-safe |
| 4 | Grafana Explore Traces chunk load error | Browser error loading `grafana-exploretraces-app/535.js` from local Grafana | DOA | Verify local LGTM/Grafana image/cache provisioning before treating as app telemetry failure |
| 5 | Notification endpoints not configured | Runtime logs showed EMAIL/SMS/WEBHOOK dispatch endpoint errors | SDA/DOA | Keep local mock connector endpoints wired in compose and smoke proof |
| 6 | OTLP exporter socket warnings during tests | Test logs can print `localhost:4318` connection warnings in sandboxed runs | DOA | Treat as noisy unless test exit status fails; prefer test profile exporter disablement later |
| 7 | Strict readiness depends on Docker daemon and service image state | Readiness gate checks Docker and optional prebuilt images | DOA | Keep preflight failure messages deterministic |
| 8 | Event-info projection freshness can be slow after stack reset | 2026-04-25 strict readiness wrote `/tmp/event-info-freshness.json` with `freshnessLagSeconds=319`, `thresholdSeconds=240`, and `pass=false`, while the readiness summary still marked the phase PASS | EWA/QTA | Fixed gate propagation and added artifact consistency coverage so `pass=false` evidence cannot remain hidden by phase-level PASS |
| 9 | Contract/OpenAPI drift appears during service additions | Online-sale and settlement APIs changed recently | SDA/QTA | Keep `verify-docs.sh` and OpenAPI smoke pack in PR gate |
| 10 | Architecture coverage must track active module families | Online-sale is now active; sale-terminal is deferred | SAA | Keep exceptions audit and architecture package maps aligned |

## Week 1 Exit Snapshot

- Active architecture exceptions: none.
- Deferred architecture onboarding: `sale-terminal-service`.
- Supporting architecture direction: `docs/plans/service-modularization-and-event-strategy-plan.md`.
- Current debt execution plan: `docs/plans/ENGINEERING-DEBT-COMPLEXITY-6W-PLAN.md`.
- Local PR gate: PASS on 2026-04-25 after replacing one Mockito inline mock-maker dependent test with an in-memory recorder.
- Strict readiness gate: PASS on 2026-04-25 in strict mode, duration 1746 seconds, 29 phases.
- Readiness gap fixed: event-info freshness `pass=false` artifacts are now propagated by the phase retry loop and rejected by artifact consistency checks.
