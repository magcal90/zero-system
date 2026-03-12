# Task 001: INT-001 Happy Path

## Status
Completed on 2026-03-12.

## Goal
Validate and improve the local happy-path workflow for the documented INT-001 bootstrap flow.

## Scope
- Documentation and scripts that support the local INT-001 developer path
- No contract or architecture changes
- No unrelated refactors

## Source Of Truth
1. `docs/deployment/INT-001-bootstrap.md`
2. `docs/RUNBOOK-DEBEZIUM.md`
3. `docs/contracts/events/event-catalog.yaml`
4. `docs/adr/ADR-001-Events-And-Outbox.md`

## Deliverables
- Bounded updates required to keep the INT-001 path runnable
- Kafka Connect included and verified as mandatory for a complete INT-001 run
- Tests or verifier updates if the slice changes executable behavior
- Slice summary with risks and next step

## Outcome
- `docs/deployment/INT-001-bootstrap.md` now documents the bounded minimum stack, startup order, Kafka Connect requirement, and one-command happy path.
- `scripts/run_int001_happy_path.sh` remains the canonical executable happy-path entry point for a clean local stack.
- The happy-path guidance is aligned with `docs/RUNBOOK-DEBEZIUM.md` and the active event catalog.

## Verification
- `tools/verify-docs.sh`
- `scripts/run_contract_tests.sh`

Latest recorded result on 2026-03-12:
- `tools/verify-docs.sh` passed
- `scripts/run_contract_tests.sh` passed

## Stop Conditions
- Missing local runtime prerequisites
- Contract conflict
- Approval-required action
- Unrepairable verification failure

## Residual Risks
- Full end-to-end runtime execution still depends on local Docker, Kafka, Kafka Connect, and service startup capacity.
- The happy path is bounded to the INT-001 service subset and does not validate orchestrator, notification, or event-info flows.

## Next Step
Proceed to `tasks/002-int002-runtime-stability.md` for bounded diagnostics, DLQ health checks, and stale-saga reporting around the same local workflow.
