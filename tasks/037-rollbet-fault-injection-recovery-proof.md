# Task 037: Roll-Bet Fault Injection Recovery Proof

## Status
Completed.

## Goal
Add a deterministic runtime proof that validates orchestrator workflow recovery after an injected service outage.

## Scope
- Build a dedicated proof runner that:
  - starts from a clean local Docker state,
  - creates roll-bet workflow context,
  - stops `orchestrator-service` before `leg.settled.v1`,
  - restarts `orchestrator-service`,
  - verifies workflow/event catch-up and continuation.
- Produce machine-inspectable artifacts for demo and operations evidence.

## Deliverables
1. New script: `scripts/run_rollbet_recovery_proof.sh`
2. Fault injection and recovery assertions:
   - no orchestrator event growth while service is stopped,
   - orchestrator event growth after restart,
   - `roll-bet.continued.v1` for the proof workflow is emitted,
   - workflow state reaches `WAITING_NEXT_LEG`.
3. Evidence artifacts:
   - `/tmp/rollbet-recovery-summary.json`
   - `/tmp/rollbet-recovery-orchestrator-events.log`
   - `/tmp/rollbet-recovery-workflow.json`
   - `/tmp/rollbet-recovery-orchestrator.log`

## Regression Gate
- `./scripts/run_rollbet_recovery_proof.sh`
- `./scripts/run_rollbet_runtime_proof.sh`
- `./scripts/verify_runtime_mvp.sh`

## Verification Snapshot (2026-03-25)
- Passed:
  - `./scripts/run_rollbet_recovery_proof.sh`
  - summary evidence confirms:
    - `orchestratorOffsetBeforeFailure = 1`
    - `orchestratorOffsetWhileDown = 1`
    - `orchestratorOffsetAfterRecovery = 2`
    - workflow `988c53e7-ae01-43b8-9317-b45c90d651c0` recovered and progressed.

## Notes
- The script intentionally resets local compose volumes to avoid stale connector offset/LSN drift in repeated local proof runs.
