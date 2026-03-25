# Task 056: Roll-Bet Timeout Policy Hardening

## Status
Completed.

## Goal
Define and enforce deterministic timeout/retry behavior for roll-bet workflow progression.

## Scope
1. Specify timeout thresholds and retry/backoff policy.
2. Implement bounded timeout handling in orchestrator workflow transitions.
3. Emit observable timeout/recovery events and logs.

## Acceptance
1. Timed-out roll-bet workflow states are detectable and actionable.
2. Retry behavior is bounded and deterministic.
3. Normal roll-bet progression remains unaffected.

## Regression Gate
- `./scripts/run_rollbet_runtime_proof.sh`
- `./scripts/run_rollbet_recovery_proof.sh`

## Delivered
1. Added bounded timeout reconciliation support in orchestrator workflow repository and service:
   - `WorkflowRepository.findTimedOutCandidates(...)`
   - JPA query for stale active workflows (`IN_PROGRESS`, `WAITING_NEXT_LEG`) with bounded page size.
2. Added periodic timeout reconciliation job:
   - `WorkflowTimeoutReconciliationJob` with fixed-delay schedule and bounded batch size.
   - Configurable thresholds in `application.yml`:
     - `orchestrator.timeout-reconciliation.fixed-delay-ms`
     - `orchestrator.timeout-reconciliation.stale-after-ms`
     - `orchestrator.timeout-reconciliation.max-workflows`
3. Enabled scheduling in orchestrator application runtime.
4. Added deterministic unit coverage for stale timeout handling in `WorkflowServiceTest`.
5. Updated orchestrator messaging test repository stub to satisfy the expanded repository contract.

## Verification
- `mvn -pl orchestrator-service/orchestrator-application -am test -DskipITs` *(fails in this environment due existing Mockito inline-agent/JDK attach limitation in `WorkflowControllerTest`; orchestrator domain/data/messaging tests pass)*
- `./scripts/run_rollbet_runtime_proof.sh`
- `./scripts/run_rollbet_recovery_proof.sh`
