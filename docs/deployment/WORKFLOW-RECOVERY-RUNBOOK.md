# Workflow Recovery Runbook (Roll-Bet Orchestrator)

## Scope
Diagnose and recover stuck or failing roll-bet workflows using existing runtime scripts, DB state, and Kafka DLQ evidence.

## Preconditions
- Docker compose stack is up.
- INT-001 or roll-bet proof has been executed at least once.
- Operator has access to `docker` and project scripts.

## Fast Diagnosis
1. Run end-to-end health and evidence check:
   - `./scripts/debug_system.sh --int001`
2. Check pipeline and DLQ state:
   - `./scripts/check_event_pipeline.sh --int001`
3. If roll-bet flow is affected, execute focused scenario:
   - `./scripts/run_rollbet_runtime_proof.sh`

## Identify The Stuck Workflow
Use one identifier from logs/artifacts (`workflowId`, `betId`, `requestId`) and trace it:
- `./scripts/db_debugger.sh <identifier>`

Expected workflow states in `orchestrator.workflow`:
- `IN_PROGRESS` or `WAITING_NEXT_LEG`: active workflow awaiting next leg event.
- `COMPLETED`: terminal success.
- `FAILED`: terminal failure with `failure_reason`.

If `orchestrator.workflow` has no matching row while upstream services have matching records, the start event was not processed or was dead-lettered.

## Recovery Actions
1. If message was dead-lettered, inspect and replay using DLQ tooling:
   - List/snapshot: `./scripts/dlq_replay.sh list --int001`
   - Replay targeted message after fix: `./scripts/dlq_replay.sh replay <topic> --to quarantine --match <correlation-or-request-id> --max-messages 5 --execute`
2. If workflow row exists but progression stalled, verify missing leg settlement:
   - Confirm `settlement_service.bet_settlement` has the expected leg outcome.
   - Confirm `zero.settlement.evt.v1` carries `leg.settled.v1` with matching `workflowId` + `betId`.
3. If no safe replay path exists, restart bounded runtime proof to rebuild clean evidence:
   - `./scripts/run_rollbet_runtime_proof.sh`

## Validation After Recovery
1. Re-run:
   - `./scripts/check_event_pipeline.sh --int001`
   - `./scripts/debug_system.sh --int001`
2. Confirm:
   - No new orchestrator DLQ growth for the recovered identifier.
   - `orchestrator.workflow` advanced to expected state.
   - Downstream effects (wallet/settlement artifacts) are consistent.

## Metric/Log Correlation Signals
- Metrics (`/actuator/metrics`):
  - `orchestrator.workflow.command.count`
  - `orchestrator.workflow.command.latency`
  - `orchestrator.workflow.event.consumed.count`
  - `orchestrator.workflow.event.deadletter.count`
  - `orchestrator.workflow.event.published.count`
- Logs:
  - Listener logs now include `topic`, `eventType`, `correlationId`, `workflowId`, `betId`, and `legNumber` when applicable.
