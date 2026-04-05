# Observability Signal Quality Plan

## Goal
Improve observability signal quality so metrics and logs stay actionable under load, and regressions are caught early in CI/readiness gates.

## Scope
- Metrics label cardinality governance
- Structured logging contract quality
- Readiness-gate evidence quality
- Alert/query pack consistency

## Execution Rules
- Execute in small slices.
- Keep changes low-risk and mostly additive.
- Prefer automated guard scripts over manual review.
- Use `rg` when available, and `grep -E` fallback when `rg` is unavailable.

## Slice Backlog (Priority Order)

### OSQ-001 Metric Label Cardinality Guard
Status: Completed (2026-04-05)

Goal:
- Prevent high-cardinality IDs from entering Micrometer tag keys.

Deliverables:
- Add `scripts/check_metrics_label_cardinality.sh`.
- Wire into PR guardrails and readiness gate.
- Document guard command in observability QA doc.

Acceptance:
- Script fails when forbidden tag keys are introduced (for example `betId`, `ticketId`, `requestId`, `correlationId` as metric labels).
- Script passes on current baseline.

Verification:
- `bash -n scripts/check_metrics_label_cardinality.sh`
- `./scripts/check_metrics_label_cardinality.sh`

Execution notes:
- Added `scripts/check_metrics_label_cardinality.sh` with `rg`/`grep -E` fallback.
- Wired into:
  - `.github/workflows/pr-guardrails.yml` (`contracts-and-specs` job)
  - `scripts/run_mvp2_readiness_gate.sh` as phase `Metrics Label Cardinality Check`
- Updated observability QA doc with explicit cardinality policy and command.
- Local verification result: PASS.

### OSQ-002 Structured Log Contract Guard
Status: Completed (2026-04-05)

Goal:
- Ensure critical JSON log fields remain stable (`service`, `correlationId`, `requestId`, `eventType`, `topic`, `outcome`).

Deliverables:
- Add a lightweight static/log-snapshot guard script.
- Wire to PR guardrails.

Verification:
- `bash -n scripts/check_structured_logging_contract.sh`
- `./scripts/check_structured_logging_contract.sh`

Execution notes:
- Added `scripts/check_structured_logging_contract.sh` with `rg`/`grep -E` fallback.
- Guard validates:
  - structured JSON log encoder and required keys in `logback-spring.xml`
  - correlation/request ID injection points in web and kafka starters
- Wired into:
  - `.github/workflows/pr-guardrails.yml` (`contracts-and-specs` job)
  - `scripts/run_mvp2_readiness_gate.sh` as phase `Structured Logging Contract Check`
- Local verification result: PASS.

### OSQ-003 Metrics Coverage Floor
Status: Completed (2026-04-05)

Goal:
- Prevent accidental removal of key runtime metrics used by MVP2 gates.

Deliverables:
- Extend `check_observability_metrics_smoke.sh` with explicit floor checks and clearer diagnostics.

Verification:
- `bash -n scripts/check_observability_metrics_smoke.sh`
- `./scripts/check_observability_metrics_smoke.sh` (requires local stack/actuator endpoints)

Execution notes:
- Extended `scripts/check_observability_metrics_smoke.sh`:
  - added coverage floor checks:
    - `MIN_SCRAPED_ENDPOINTS` (default `5`)
    - `MIN_PATTERN_MATCHES` (default `1`)
  - added endpoint scrape success/failure diagnostics in output report
  - added JSON summary artifact output (`metrics-smoke.json`)
- Updated `scripts/run_demo_observability_stack.sh` to emit both:
  - `metrics-smoke.log`
  - `metrics-smoke.json`
- Updated observability QA docs with thresholds and new JSON artifact.

### OSQ-004 Readiness Evidence Consistency
Status: Completed (2026-04-05)

Goal:
- Ensure strict readiness failures always include phase artifact pointers and diagnostic bundle metadata.

Deliverables:
- Harden readiness summary/report validation for artifact presence and non-empty logs where required.

Verification:
- `bash -n scripts/check_mvp2_readiness_artifact_consistency.sh scripts/run_mvp2_readiness_gate.sh scripts/build_mvp2_evidence_bundle.sh`
- `./scripts/check_mvp2_readiness_artifact_consistency.sh /tmp/mvp2-readiness-summary.json` (when summary exists)

Execution notes:
- Added `scripts/check_mvp2_readiness_artifact_consistency.sh`.
- Readiness gate wiring:
  - on FAIL path: run schema + artifact consistency checks (non-blocking diagnostics)
  - on PASS path: run schema + artifact consistency checks as enforced gate checks
- Evidence bundle improvements:
  - `scripts/build_mvp2_evidence_bundle.sh` now includes:
    - `${OBS_DIR}/metrics-smoke.log`
    - `${OBS_DIR}/metrics-smoke.json`
  - emits `/tmp/mvp2-evidence-latest.json` for deterministic artifact pointer
  - readiness gate now records that pointer in `Evidence Bundle` phase artifacts.

### OSQ-005 Alert/Query Drift Guard
Status: Completed (2026-04-05)

Goal:
- Keep alert rules and query packs aligned with emitted metrics/log fields.

Deliverables:
- Add a static consistency checker for `ops/observability/{alerts,promql,logql}` references.

Verification:
- `bash -n scripts/check_observability_query_pack_consistency.sh`
- `./scripts/check_observability_query_pack_consistency.sh`

Execution notes:
- Added `scripts/check_observability_query_pack_consistency.sh`:
  - validates metric families are present across PromQL pack, alert rules, and metrics-smoke guard
  - validates alert metrics are represented in PromQL pack
  - supports `rg` with `grep -E` fallback
- Wired into `.github/workflows/pr-guardrails.yml` (`contracts-and-specs` job).
- Updated `ops/observability/README.md` usage with checker command.

### OSQ-006 Runtime Signal SLO Baseline
Status: Completed (2026-04-05)

Goal:
- Define and lock minimum observability signal SLO checks for strict mode.

Deliverables:
- Add explicit pass/fail thresholds and update runbook docs.

Verification:
- `bash -n scripts/check_runtime_signal_slo_baseline.sh`
- `./scripts/check_runtime_signal_slo_baseline.sh`

Execution notes:
- Added `scripts/check_runtime_signal_slo_baseline.sh`:
  - enforces monotonic threshold relationships (`warn <= fail`)
  - locks strict-mode baseline maximums to avoid accidental loosening
- Wired into:
  - `.github/workflows/pr-guardrails.yml` (`contracts-and-specs` job)
  - `scripts/run_mvp2_readiness_gate.sh` as phase `Runtime Signal SLO Baseline Lock`
- Updated observability QA doc with baseline threshold table.

## Current Batch
- OSQ-001 completed.
- OSQ-002 completed.
- OSQ-003 completed.
- OSQ-004 completed.
- OSQ-005 completed.
- OSQ-006 completed.
- Observability signal-quality slices are now in maintenance mode (monitor drift via guards).
