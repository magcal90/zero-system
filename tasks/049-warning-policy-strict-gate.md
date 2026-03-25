# Task 049: Warning Policy and Strict Gate Mode

## Status
Completed.

## Goal
Convert warning-only runtime checks into explicit policy modes to support demo and strict-release gate behavior.

## Delivered
1. Added `--warn-only|--strict` to:
   - `scripts/check_outbox_backlog.sh`
   - `scripts/check_consumer_lag_slo.sh`
2. Added `--warn-only|--strict` to:
   - `scripts/run_mvp2_readiness_gate.sh`
   - forwards policy mode to the two checks above.

## Verification
- `./scripts/check_outbox_backlog.sh --warn-only`
- `./scripts/check_outbox_backlog.sh --strict` (expected to fail when missing outbox tables)
- `./scripts/check_consumer_lag_slo.sh --warn-only`
- `./scripts/check_consumer_lag_slo.sh --strict` (expected to fail when missing groups)
