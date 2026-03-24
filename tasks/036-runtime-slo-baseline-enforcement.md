# Task 036: Runtime SLO Baseline Enforcement

## Status
Completed.

## Goal
Turn key runtime reliability expectations into executable pass/fail checks.

## Scope
- Define bounded local SLO thresholds for:
  - connector lag
  - DLQ growth/emptiness for required paths
  - critical flow latency evidence (INT-001)
- Add script-level SLO summary for operations and demo evidence.

## Deliverables
- Added machine-readable INT-001 latency evidence output:
  - `scripts/run_int001_happy_path.sh` now writes `/tmp/int001-latency.json` with:
    - `totalRuntimeSeconds`
    - `poolRegistrationSeconds`
    - `settlementProjectionSeconds`
    - `criticalFlowSeconds`
- Added executable SLO checker:
  - `scripts/check_runtime_slo.sh`
  - deterministic PASS/FAIL evaluation against bounded thresholds
  - writes summarized evidence to `/tmp/runtime-slo-summary.json`
- Integrated SLO enforcement into runtime verification:
  - `scripts/verify_runtime_mvp.sh` adds `Runtime SLO Baseline` step.
  - New option `--skip-slo` for bounded operator control.

## Acceptance
- SLO checks fail deterministically on threshold breach.
- SLO evidence is generated automatically by script output.

## Verification
- Passed:
  - `./scripts/check_event_pipeline.sh --int001`
  - `./scripts/debug_system.sh --int001`
  - `./scripts/verify_runtime_mvp.sh`
    - includes `Runtime SLO Baseline` pass and emits `/tmp/runtime-slo-summary.json`

## Regression Gate
- `./scripts/check_event_pipeline.sh --int001`
- `./scripts/verify_runtime_mvp.sh`
- `./scripts/debug_system.sh --int001`
