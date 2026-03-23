# Task 031: CDC/Connector Operational Hardening

## Status
Completed.

## Goal
Make Debezium connector health degradation visible quickly with actionable checks while preserving the standardized CDC outbox path.

## Scope
- Add connector lag checks with explicit warning/failure thresholds to runtime diagnostics.
- Keep connector state verification strict for INT-001.
- Document threshold usage and operational interpretation.

## Changes Delivered
1. `scripts/check_event_pipeline.sh`
   - Added Debezium slot lag checks per active connector (from `infra/debezium/connectors/manifest.yaml`).
   - Uses connector `slot.name` from each connector JSON and evaluates `pg_replication_slots` lag bytes.
   - Added configurable thresholds:
     - `CONNECTOR_LAG_WARN_BYTES` (default `16777216`)
     - `CONNECTOR_LAG_FAIL_BYTES` (default `67108864`)
   - Strict/INT-001 behavior now fails when:
     - connector state is not `RUNNING`
     - expected slot is missing
     - lag crosses fail threshold
2. `docs/RUNBOOK-DEBEZIUM.md`
   - Added threshold documentation and override examples.
   - Added pass/warn/fail interpretation for connector lag checks.

## Acceptance Check
- Connector runtime failures and lag spikes now surface through:
  - `./scripts/check_event_pipeline.sh --int001`
  - `./scripts/check_event_pipeline.sh --strict`
- Active emitters continue to be derived from:
  - `infra/debezium/connectors/manifest.yaml`

## Regression Gate
- `./scripts/check_event_pipeline.sh --int001`
- `./scripts/verify_runtime_mvp.sh`
