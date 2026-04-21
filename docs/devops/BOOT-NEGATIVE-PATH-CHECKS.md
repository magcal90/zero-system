# Boot Readiness Negative-Path Checks

## Goal
Ensure startup/readiness failures are deterministic and diagnosable.

## Existing Negative-Path Checks in Gate
- Startup health timeout detection for service endpoints (`run_mvp2_readiness_gate.sh`).
- Race portal invalid compare request must return `400` (checked by `check_race_portal_runtime_smoke.sh`).
- OpenAPI/runtime smoke failures captured as strict-phase artifacts.

## Commands
1. `./scripts/run_mvp2_readiness_gate.sh --strict`
2. `./scripts/collect_ci_diagnostics.sh /tmp/arc-comp-008-diagnostics`

## Expected Evidence
- `/tmp/mvp2-readiness-summary.json`
- `/tmp/openapi-smoke-runtime.log`
- `/tmp/ci-diagnostics/*` (when collected)
