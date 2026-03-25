# Task 041: Outbox Backlog Guardrail

## Status
Completed.

## Delivered
- Added `scripts/check_outbox_backlog.sh`:
  - checks per-service outbox row count and oldest message age,
  - applies warn/fail thresholds via env vars.

## Verification
- Included in `scripts/run_mvp2_readiness_gate.sh`.
